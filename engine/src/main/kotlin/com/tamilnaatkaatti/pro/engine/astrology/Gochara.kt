package com.tamilnaatkaatti.pro.engine.astrology

import com.tamilnaatkaatti.pro.engine.astro.AstroMath
import com.tamilnaatkaatti.pro.engine.astro.Ephemeris
import com.tamilnaatkaatti.pro.engine.astro.Planets
import com.tamilnaatkaatti.pro.engine.panchangam.Bilingual
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import kotlin.math.floor

enum class Graha(override val ta: String, override val en: String) : Bilingual {
    SUN("சூரியன்", "Sun"),
    MOON("சந்திரன்", "Moon"),
    JUPITER("குரு", "Jupiter (Guru)"),
    SATURN("சனி", "Saturn (Sani)"),
    RAHU("ராகு", "Rahu"),
    KETU("கேது", "Ketu"),
}

/** A graha moving into a new rasi. */
data class Ingress(val graha: Graha, val from: Rasi, val to: Rasi, val jd: Double, val retrograde: Boolean)

/** A stretch of time the graha spends in one rasi. [startJd] or [endJd] may lie outside the asked range. */
data class TransitPeriod(val graha: Graha, val rasi: Rasi, val startJd: Double, val endJd: Double)

object Gochara {
    fun siderealLongitude(graha: Graha, jd: Double): Double = when (graha) {
        Graha.SUN -> Ephemeris.sunSidereal(jd)
        Graha.MOON -> Ephemeris.moonSidereal(jd)
        Graha.JUPITER -> Planets.siderealLongitude(Planets.Body.JUPITER, jd)
        Graha.SATURN -> Planets.siderealLongitude(Planets.Body.SATURN, jd)
        Graha.RAHU -> Planets.rahuSidereal(jd)
        Graha.KETU -> Planets.ketuSidereal(jd)
    }

    fun rasiOf(graha: Graha, jd: Double): Rasi =
        Rasi.entries[floor(siderealLongitude(graha, jd) / 30.0).toInt().coerceIn(0, 11)]

    /** House (1..12) of [transit] counted from the natal rasi, the natal rasi itself being 1. */
    fun house(natal: Rasi, transit: Rasi): Int = Math.floorMod(transit.ordinal - natal.ordinal, 12) + 1

    private fun stepFor(graha: Graha) = when (graha) {
        Graha.MOON -> 0.1
        Graha.SUN -> 0.5
        else -> 1.0
    }

    /** Every rasi change between the two Julian days, timed to about a minute. */
    fun ingresses(graha: Graha, fromJd: Double, toJd: Double): List<Ingress> {
        val out = ArrayList<Ingress>()
        val step = stepFor(graha)
        var a = fromJd
        var ra = rasiOf(graha, a)
        while (a < toJd) {
            val b = minOf(a + step, toJd)
            val rb = rasiOf(graha, b)
            if (rb != ra) {
                var lo = a
                var hi = b
                while (hi - lo > 1.0 / 1440.0) {
                    val mid = (lo + hi) / 2
                    if (rasiOf(graha, mid) == ra) lo = mid else hi = mid
                }
                val moving = AstroMath.wrap180(siderealLongitude(graha, hi + 0.5) - siderealLongitude(graha, hi - 0.5))
                val retro = graha != Graha.RAHU && graha != Graha.KETU && moving < 0
                out += Ingress(graha, ra, rb, hi, retro)
            }
            a = b
            ra = rb
        }
        return out
    }

    /** Rasi periods covering [fromJd, toJd]. The first and last periods are clipped to the range. */
    fun periods(graha: Graha, fromJd: Double, toJd: Double): List<TransitPeriod> {
        val list = ingresses(graha, fromJd, toJd)
        val out = ArrayList<TransitPeriod>()
        var start = fromJd
        var rasi = rasiOf(graha, fromJd)
        for (ing in list) {
            out += TransitPeriod(graha, rasi, start, ing.jd)
            start = ing.jd
            rasi = ing.to
        }
        out += TransitPeriod(graha, rasi, start, toJd)
        return out
    }
}
