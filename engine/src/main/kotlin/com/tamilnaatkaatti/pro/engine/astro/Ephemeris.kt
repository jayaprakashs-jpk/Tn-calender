package com.tamilnaatkaatti.pro.engine.astro

import com.tamilnaatkaatti.pro.engine.astro.AstroMath.asinDeg
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.cosDeg
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.norm360
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.sinDeg
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.wrap180
import kotlin.math.abs
import kotlin.math.floor

/** Positions as functions of a UT Julian day. All angles in degrees. */
object Ephemeris {
    fun sunTropical(jd: Double): Double = Sun.meanEquinoxLongitude(AstroMath.centuriesTT(jd))
    fun moonTropical(jd: Double): Double = Moon.meanEquinoxLongitude(AstroMath.centuriesTT(jd))
    fun ayanamsa(jd: Double): Double = Ayanamsa.lahiri(AstroMath.centuriesTT(jd))

    fun sunSidereal(jd: Double): Double {
        val t = AstroMath.centuriesTT(jd)
        return norm360(Sun.meanEquinoxLongitude(t) - Ayanamsa.lahiri(t))
    }

    fun moonSidereal(jd: Double): Double {
        val t = AstroMath.centuriesTT(jd)
        return norm360(Moon.meanEquinoxLongitude(t) - Ayanamsa.lahiri(t))
    }

    /** Moon minus Sun. Drives tithi and karana. Independent of ayanamsa. */
    fun elongation(jd: Double): Double {
        val t = AstroMath.centuriesTT(jd)
        return norm360(Moon.meanEquinoxLongitude(t) - Sun.meanEquinoxLongitude(t))
    }

    /** Sidereal Sun plus sidereal Moon. Drives the nithya yogam. */
    fun yogaAngle(jd: Double): Double {
        val t = AstroMath.centuriesTT(jd)
        val ay = Ayanamsa.lahiri(t)
        return norm360(Sun.meanEquinoxLongitude(t) + Moon.meanEquinoxLongitude(t) - 2 * ay)
    }
}

/**
 * Finds when a steadily increasing angle reaches a target value, using Newton steps
 * with a numerically measured rate. All panchangam angles only move forward.
 */
object AngleSolver {
    fun crossing(fn: (Double) -> Double, guessJd: Double, targetDeg: Double): Double {
        var jd = guessJd
        repeat(30) {
            val diff = wrap180(targetDeg - fn(jd))
            if (abs(diff) < 1e-6) return jd
            val h = 0.02
            val rate = wrap180(fn(jd + h) - fn(jd - h)) / (2 * h)
            val step = diff / (if (rate > 0.05) rate else 0.05)
            jd += step.coerceIn(-5.0, 5.0)
        }
        return jd
    }

    /** Start and end Julian days of the segment (of width [seg] degrees) holding [jd]. */
    fun segmentAround(fn: (Double) -> Double, jd: Double, seg: Double, approxRatePerDay: Double): Triple<Int, Double, Double> {
        val value = fn(jd)
        val index = floor(value / seg).toInt()
        val startTarget = index * seg
        val endTarget = (index + 1) * seg
        val start = crossing(fn, jd - (value - startTarget) / approxRatePerDay, startTarget)
        val end = crossing(fn, jd + (endTarget - value) / approxRatePerDay, norm360(endTarget))
        return Triple(index, minOf(start, jd), maxOf(end, jd))
    }
}

/** Rise and set times from altitude crossings. */
object RiseSet {
    /** Standard altitude for the Sun's upper limb with refraction. */
    const val SUN_ALTITUDE = -0.8333

    fun sunAltitude(jd: Double, latDeg: Double, lonDeg: Double): Double {
        val t = AstroMath.centuriesTT(jd)
        val (ra, dec) = Sun.equatorial(t)
        return altitude(jd, latDeg, lonDeg, ra, dec)
    }

    fun moonAltitudeMinusTarget(jd: Double, latDeg: Double, lonDeg: Double): Double {
        val t = AstroMath.centuriesTT(jd)
        val (ra, dec) = Moon.equatorial(t)
        val target = 0.7275 * Moon.parallax(t) - 0.5667
        return altitude(jd, latDeg, lonDeg, ra, dec) - target
    }

    private fun altitude(jd: Double, latDeg: Double, lonDeg: Double, ra: Double, dec: Double): Double {
        val hourAngle = AstroMath.gmstDeg(jd) + lonDeg - ra
        return asinDeg(sinDeg(latDeg) * sinDeg(dec) + cosDeg(latDeg) * cosDeg(dec) * cosDeg(hourAngle))
    }

    /**
     * First time in [fromJd, toJd] where [fn] crosses zero in the given direction.
     * Returns null when there is no such crossing (for example no moonrise that day).
     */
    fun findCrossing(fn: (Double) -> Double, fromJd: Double, toJd: Double, rising: Boolean, stepDays: Double = 1.0 / 72.0): Double? {
        var a = fromJd
        var fa = fn(a)
        while (a < toJd) {
            val b = minOf(a + stepDays, toJd)
            val fb = fn(b)
            val crossed = if (rising) fa < 0 && fb >= 0 else fa > 0 && fb <= 0
            if (crossed) {
                var lo = a
                var hi = b
                var flo = fa
                repeat(40) {
                    val mid = (lo + hi) / 2
                    val fm = fn(mid)
                    if ((fm < 0) == (flo < 0)) {
                        lo = mid; flo = fm
                    } else {
                        hi = mid
                    }
                }
                return (lo + hi) / 2
            }
            a = b
            fa = fb
        }
        return null
    }
}
