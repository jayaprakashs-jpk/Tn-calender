package com.tamilnaatkaatti.pro.engine.tools

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Builds devotional sounds from scratch as 16-bit mono PCM, so the app ships no audio files.
 */
object ToneSynth {
    const val SAMPLE_RATE = 44_100

    /**
     * Temple bell after Jean-Claude Risset's bell model: inharmonic partials, each with its own
     * decay. Higher partials die first, which gives the "clang then hum" of a brass bell.
     */
    fun bell(seconds: Double = 5.0, baseHz: Double = 280.0): ShortArray {
        val ratios = doubleArrayOf(0.56, 0.56, 0.92, 0.92, 1.19, 1.70, 2.00, 2.74, 3.00, 3.76, 4.07)
        val detune = doubleArrayOf(0.0, 1.0, 0.0, 1.7, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        val amps = doubleArrayOf(1.0, 0.67, 1.0, 1.8, 2.67, 1.67, 1.46, 1.33, 1.33, 1.0, 1.33)
        val life = doubleArrayOf(1.0, 0.9, 0.65, 0.55, 0.325, 0.35, 0.25, 0.2, 0.15, 0.1, 0.075)
        val n = (seconds * SAMPLE_RATE).toInt()
        val out = DoubleArray(n)
        for (k in ratios.indices) {
            val f = baseHz * ratios[k] + detune[k]
            val tau = seconds * life[k] / 4.6
            val w = 2 * PI * f / SAMPLE_RATE
            for (i in 0 until n) {
                val t = i.toDouble() / SAMPLE_RATE
                out[i] += amps[k] * exp(-t / tau) * sin(w * i)
            }
        }
        // 3 ms attack so the strike does not click.
        val attack = (0.003 * SAMPLE_RATE).toInt()
        for (i in 0 until minOf(attack, n)) out[i] *= i.toDouble() / attack
        return normalize(out, 0.85)
    }

    private data class Vowel(val f1: Double, val f2: Double, val f3: Double)

    private val A = Vowel(730.0, 1090.0, 2440.0)
    private val U = Vowel(300.0, 870.0, 2240.0)
    private val M = Vowel(250.0, 250.0, 250.0)

    private fun formantGain(freq: Double, v: Vowel, nasal: Boolean): Double {
        fun peak(center: Double, width: Double) = exp(-((freq - center) * (freq - center)) / (2 * width * width))
        return if (nasal) {
            // Closed lips: only the low hum survives.
            1.4 * peak(v.f1, 120.0) + 0.05
        } else {
            peak(v.f1, 90.0) + 0.6 * peak(v.f2, 120.0) + 0.2 * peak(v.f3, 180.0) + 0.02
        }
    }

    /**
     * "Om" as A-U-M on a steady low drone (136.1 Hz, the pitch most Om recordings use).
     * The vowel colour is made by weighting each harmonic with formant peaks that glide
     * from A to U to the closed M.
     */
    fun om(seconds: Double = 7.0, baseHz: Double = 136.1): ShortArray {
        val n = (seconds * SAMPLE_RATE).toInt()
        val out = DoubleArray(n)
        val harmonics = 24
        val phases = DoubleArray(harmonics)
        val attack = 0.35 * SAMPLE_RATE
        val release = 1.2 * SAMPLE_RATE
        val gains = DoubleArray(harmonics)
        for (i in 0 until n) {
            // Vowel weights change slowly, so they are worked out once per 256 samples.
            if (i % 256 == 0) {
                val x = i.toDouble() / n
                // 0..0.3 A, 0.3..0.55 glide to U, 0.55..0.7 glide to M, then M.
                val (from, to, mix, nasalMix) = when {
                    x < 0.3 -> Quad(A, A, 0.0, 0.0)
                    x < 0.55 -> Quad(A, U, (x - 0.3) / 0.25, 0.0)
                    x < 0.7 -> Quad(U, M, (x - 0.55) / 0.15, (x - 0.55) / 0.15)
                    else -> Quad(M, M, 0.0, 1.0)
                }
                for (h in 1..harmonics) {
                    val open = (1 - mix) * formantGain(baseHz * h, from, false) + mix * formantGain(baseHz * h, to, false)
                    val closed = formantGain(baseHz * h, M, true)
                    gains[h - 1] = ((1 - nasalMix) * open + nasalMix * closed) / h
                }
            }
            val vibrato = 1.0 + 0.004 * sin(2 * PI * 5.0 * i / SAMPLE_RATE)
            var s = 0.0
            for (h in 1..harmonics) {
                phases[h - 1] += 2 * PI * baseHz * h * vibrato / SAMPLE_RATE
                s += gains[h - 1] * sin(phases[h - 1])
            }
            val env = when {
                i < attack -> i / attack
                i > n - release -> (n - i) / release
                else -> 1.0
            }
            out[i] = s * env
        }
        return normalize(out, 0.8)
    }

    private data class Quad(val a: Vowel, val b: Vowel, val mix: Double, val nasal: Double)

    private fun normalize(samples: DoubleArray, peak: Double): ShortArray {
        val max = samples.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
        val scale = peak * Short.MAX_VALUE / max
        return ShortArray(samples.size) { (samples[it] * scale).toInt().coerceIn(-32767, 32767).toShort() }
    }

    fun rms(samples: ShortArray, from: Int, to: Int): Double {
        var sum = 0.0
        for (i in from until to) sum += samples[i].toDouble() * samples[i]
        return kotlin.math.sqrt(sum / (to - from))
    }
}
