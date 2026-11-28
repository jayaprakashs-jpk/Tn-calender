package com.tamilnaatkaatti.pro.engine.astro

import java.time.Instant
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin

/** Small angle and time helpers shared by the solar and lunar models. */
object AstroMath {
    const val J2000 = 2451545.0
    private const val UNIX_EPOCH_JD = 2440587.5
    private const val MILLIS_PER_DAY = 86_400_000.0

    fun norm360(x: Double): Double {
        val r = x - 360.0 * floor(x / 360.0)
        return if (r >= 360.0) r - 360.0 else r
    }

    /** Wraps an angle into the range (-180, 180]. */
    fun wrap180(x: Double): Double {
        val r = norm360(x)
        return if (r > 180.0) r - 360.0 else r
    }

    fun sinDeg(d: Double): Double = sin(Math.toRadians(d))
    fun cosDeg(d: Double): Double = cos(Math.toRadians(d))
    fun asinDeg(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    fun atan2Deg(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))

    fun jdFromEpochMillis(ms: Long): Double = ms / MILLIS_PER_DAY + UNIX_EPOCH_JD
    fun epochMillisFromJd(jd: Double): Long = ((jd - UNIX_EPOCH_JD) * MILLIS_PER_DAY).roundToLong()
    fun jdFromInstant(i: Instant): Double = jdFromEpochMillis(i.toEpochMilli())
    fun instantFromJd(jd: Double): Instant = Instant.ofEpochMilli(epochMillisFromJd(jd))

    /**
     * Delta T (TT - UT) in seconds. Observed values to 2025, then a gentle linear
     * extrapolation. One minute of error here moves the Moon by only ~30 arc seconds.
     */
    fun deltaTSeconds(jdUt: Double): Double {
        val year = 2000.0 + (jdUt - J2000) / 365.25
        val years = doubleArrayOf(1990.0, 1995.0, 2000.0, 2005.0, 2010.0, 2015.0, 2020.0, 2025.0)
        val values = doubleArrayOf(56.9, 60.8, 63.8, 64.7, 66.1, 67.6, 69.4, 69.2)
        if (year <= years.first()) return values.first()
        if (year >= years.last()) return values.last() + 0.25 * (year - years.last())
        for (i in 0 until years.size - 1) {
            if (year < years[i + 1]) {
                val f = (year - years[i]) / (years[i + 1] - years[i])
                return values[i] + f * (values[i + 1] - values[i])
            }
        }
        return values.last()
    }

    /** Julian centuries of Terrestrial Time since J2000, from a UT Julian day. */
    fun centuriesTT(jdUt: Double): Double = (jdUt + deltaTSeconds(jdUt) / 86400.0 - J2000) / 36525.0

    /** Greenwich mean sidereal time in degrees (Meeus 12.4). */
    fun gmstDeg(jdUt: Double): Double {
        val t = (jdUt - J2000) / 36525.0
        return norm360(
            280.46061837 + 360.98564736629 * (jdUt - J2000) +
                0.000387933 * t * t - t * t * t / 38710000.0
        )
    }

    /** Nutation in longitude (degrees), low precision form of Meeus ch. 22. */
    fun nutationLongitude(t: Double): Double {
        val omega = 125.04452 - 1934.136261 * t
        val l = 280.4665 + 36000.7698 * t
        val lp = 218.3165 + 481267.8813 * t
        val arcsec = -17.20 * sinDeg(omega) - 1.32 * sinDeg(2 * l) - 0.23 * sinDeg(2 * lp) + 0.21 * sinDeg(2 * omega)
        return arcsec / 3600.0
    }

    /** True obliquity of the ecliptic (degrees). */
    fun trueObliquity(t: Double): Double {
        val omega = 125.04452 - 1934.136261 * t
        val l = 280.4665 + 36000.7698 * t
        val lp = 218.3165 + 481267.8813 * t
        val mean = 23.0 + 26.0 / 60.0 + 21.448 / 3600.0 -
            (46.8150 * t + 0.00059 * t * t - 0.001813 * t * t * t) / 3600.0
        val deps = (9.20 * cosDeg(omega) + 0.57 * cosDeg(2 * l) + 0.10 * cosDeg(2 * lp) - 0.09 * cosDeg(2 * omega)) / 3600.0
        return mean + deps
    }

    /** Ecliptic (lon, lat) to equatorial (right ascension, declination), all degrees. */
    fun eclipticToEquatorial(lon: Double, lat: Double, obliquity: Double): Pair<Double, Double> {
        val ra = atan2Deg(
            sinDeg(lon) * cosDeg(obliquity) - kotlin.math.tan(Math.toRadians(lat)) * sinDeg(obliquity),
            cosDeg(lon)
        )
        val dec = asinDeg(sinDeg(lat) * cosDeg(obliquity) + cosDeg(lat) * sinDeg(obliquity) * sinDeg(lon))
        return norm360(ra) to dec
    }
}
