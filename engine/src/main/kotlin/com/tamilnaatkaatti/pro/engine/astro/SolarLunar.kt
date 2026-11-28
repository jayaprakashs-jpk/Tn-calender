package com.tamilnaatkaatti.pro.engine.astro

import com.tamilnaatkaatti.pro.engine.astro.AstroMath.cosDeg
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.norm360
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.sinDeg

/**
 * Sun position from the truncated VSOP87 Earth series (Meeus chapter 32 and Appendix III).
 * Accuracy is about 1 arc second, which is under half a minute of time for a sankranti.
 */
object Sun {
    /** Longitude referred to the mean equinox of date, aberration included. */
    fun meanEquinoxLongitude(t: Double): Double {
        val tau = t / 10.0
        val earth = Math.toDegrees(Vsop87Earth.longitude(tau))
        val geometric = earth + 180.0 - 0.09033 / 3600.0
        val aberration = -20.4898 / 3600.0 / Vsop87Earth.radius(tau)
        return norm360(geometric + aberration)
    }

    /** Lower precision version (Meeus chapter 25), kept as a cross check in tests. */
    fun lowPrecisionLongitude(t: Double): Double {
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = 357.52911 + 35999.05029 * t - 0.0001537 * t * t
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sinDeg(m) +
            (0.019993 - 0.000101 * t) * sinDeg(2 * m) +
            0.000289 * sinDeg(3 * m)
        return norm360(l0 + c - 0.00569)
    }

    /** Apparent longitude (true equinox of date). */
    fun apparentLongitude(t: Double): Double = norm360(meanEquinoxLongitude(t) + AstroMath.nutationLongitude(t))

    /** Apparent right ascension and declination in degrees. */
    fun equatorial(t: Double): Pair<Double, Double> =
        AstroMath.eclipticToEquatorial(apparentLongitude(t), 0.0, AstroMath.trueObliquity(t))
}

/**
 * Moon position from Meeus chapter 47 using the full longitude table (47.A),
 * the larger latitude terms (47.B) and the main distance terms.
 * Longitude accuracy is about 10 arc seconds, which is about 20 seconds of time for a tithi.
 */
object Moon {
    private class Args(t: Double) {
        val lp = norm360(218.3164477 + 481267.88123421 * t - 0.0015786 * t * t + t * t * t / 538841.0 - t * t * t * t / 65194000.0)
        val d = norm360(297.8501921 + 445267.1114034 * t - 0.0018819 * t * t + t * t * t / 545868.0 - t * t * t * t / 113065000.0)
        val m = norm360(357.5291092 + 35999.0502909 * t - 0.0001536 * t * t + t * t * t / 24490000.0)
        val mp = norm360(134.9633964 + 477198.8675055 * t + 0.0087414 * t * t + t * t * t / 69699.0 - t * t * t * t / 14712000.0)
        val f = norm360(93.2720950 + 483202.0175233 * t - 0.0036539 * t * t - t * t * t / 3526000.0 + t * t * t * t / 863310000.0)
        val e = 1.0 - 0.002516 * t - 0.0000074 * t * t
        val a1 = norm360(119.75 + 131.849 * t)
        val a2 = norm360(53.09 + 479264.290 * t)
        val a3 = norm360(313.45 + 481266.484 * t)
    }

    // Columns: D, M, M', F, coefficient (1e-6 degree). Meeus table 47.A, longitude.
    private val LON = intArrayOf(
        0, 0, 1, 0, 6288774, 2, 0, -1, 0, 1274027, 2, 0, 0, 0, 658314, 0, 0, 2, 0, 213618,
        0, 1, 0, 0, -185116, 0, 0, 0, 2, -114332, 2, 0, -2, 0, 58793, 2, -1, -1, 0, 57066,
        2, 0, 1, 0, 53322, 2, -1, 0, 0, 45758, 0, 1, -1, 0, -40923, 1, 0, 0, 0, -34720,
        0, 1, 1, 0, -30383, 2, 0, 0, -2, 15327, 0, 0, 1, 2, -12528, 0, 0, 1, -2, 10980,
        4, 0, -1, 0, 10675, 0, 0, 3, 0, 10034, 4, 0, -2, 0, 8548, 2, 1, -1, 0, -7888,
        2, 1, 0, 0, -6766, 1, 0, -1, 0, -5163, 1, 1, 0, 0, 4987, 2, -1, 1, 0, 4036,
        2, 0, 2, 0, 3994, 4, 0, 0, 0, 3861, 2, 0, -3, 0, 3665, 0, 1, -2, 0, -2689,
        2, 0, -1, 2, -2602, 2, -1, -2, 0, 2390, 1, 0, 1, 0, -2348, 2, -2, 0, 0, 2236,
        0, 1, 2, 0, -2120, 0, 2, 0, 0, -2069, 2, -2, -1, 0, 2048, 2, 0, 1, -2, -1773,
        2, 0, 0, 2, -1595, 4, -1, -1, 0, 1215, 0, 0, 2, 2, -1110, 3, 0, -1, 0, -892,
        2, 1, 1, 0, -810, 4, -1, -2, 0, 759, 0, 2, -1, 0, -713, 2, 2, -1, 0, -700,
        2, 1, -2, 0, 691, 2, -1, 0, -2, 596, 4, 0, 1, 0, 549, 0, 0, 4, 0, 537,
        4, -1, 0, 0, 520, 1, 0, -2, 0, -487, 2, 1, 0, -2, -399, 0, 0, 2, -2, -381,
        1, 1, 1, 0, 351, 3, 0, -2, 0, -340, 4, 0, -3, 0, 330, 2, -1, 2, 0, 327,
        0, 2, 1, 0, -323, 1, 1, -1, 0, 299, 2, 0, 3, 0, 294
    )

    // Meeus table 47.B, latitude, terms larger than 800e-6 degree.
    private val LAT = intArrayOf(
        0, 0, 0, 1, 5128122, 0, 0, 1, 1, 280602, 0, 0, 1, -1, 277693, 2, 0, 0, -1, 173237,
        2, 0, -1, 1, 55413, 2, 0, -1, -1, 46271, 2, 0, 0, 1, 32573, 0, 0, 2, 1, 17198,
        2, 0, 1, -1, 9266, 0, 0, 2, -1, 8822, 2, -1, 0, -1, 8216, 2, 0, -2, -1, 4324,
        2, 0, 1, 1, 4200, 2, 1, 0, -1, -3359, 2, -1, -1, 1, 2463, 2, -1, 0, 1, 2211,
        2, -1, -1, -1, 2065, 0, 1, -1, -1, -1870, 4, 0, -1, -1, 1828, 0, 1, 0, 1, -1794,
        0, 0, 0, 3, -1749, 0, 1, -1, 1, -1565, 1, 0, 0, 1, -1491, 0, 1, 1, 1, -1475,
        0, 1, 1, -1, -1410, 0, 1, 0, -1, -1344, 1, 0, 0, -1, -1335, 0, 0, 3, 1, 1107,
        4, 0, 0, -1, 1021, 4, 0, -1, 1, 833
    )

    // Main distance terms (cosine, 1e-3 km).
    private val DIST = intArrayOf(
        0, 0, 1, 0, -20905355, 2, 0, -1, 0, -3699111, 2, 0, 0, 0, -2955968, 0, 0, 2, 0, -569925,
        0, 1, 0, 0, 48888, 2, 0, -2, 0, 246158, 2, -1, -1, 0, -152138, 2, 0, 1, 0, -170733,
        2, -1, 0, 0, -204586, 0, 1, -1, 0, -129620, 1, 0, 0, 0, 108743, 0, 1, 1, 0, 104755,
        0, 0, 1, -2, 79661, 4, 0, -1, 0, -34782, 0, 0, 3, 0, -23210, 2, 1, 0, 0, 30824
    )

    private inline fun series(table: IntArray, a: Args, useCos: Boolean): Double {
        var sum = 0.0
        var i = 0
        while (i < table.size) {
            val cd = table[i]
            val cm = table[i + 1]
            val cmp = table[i + 2]
            val cf = table[i + 3]
            var coef = table[i + 4].toDouble()
            when (kotlin.math.abs(cm)) {
                1 -> coef *= a.e
                2 -> coef *= a.e * a.e
            }
            val arg = cd * a.d + cm * a.m + cmp * a.mp + cf * a.f
            sum += coef * if (useCos) cosDeg(arg) else sinDeg(arg)
            i += 5
        }
        return sum
    }

    /** Geocentric longitude, mean equinox of date (degrees). */
    fun meanEquinoxLongitude(t: Double): Double {
        val a = Args(t)
        var sl = series(LON, a, useCos = false)
        sl += 3958 * sinDeg(a.a1) + 1962 * sinDeg(a.lp - a.f) + 318 * sinDeg(a.a2)
        return norm360(a.lp + sl / 1_000_000.0)
    }

    /** Geocentric latitude (degrees). */
    fun latitude(t: Double): Double {
        val a = Args(t)
        var sb = series(LAT, a, useCos = false)
        sb += -2235 * sinDeg(a.lp) + 382 * sinDeg(a.a3) + 175 * sinDeg(a.a1 - a.f) +
            175 * sinDeg(a.a1 + a.f) + 127 * sinDeg(a.lp - a.mp) - 115 * sinDeg(a.lp + a.mp)
        return sb / 1_000_000.0
    }

    /** Earth-Moon distance in km. */
    fun distanceKm(t: Double): Double = 385000.56 + series(DIST, Args(t), useCos = true) / 1000.0

    /** Apparent right ascension and declination in degrees. */
    fun equatorial(t: Double): Pair<Double, Double> {
        val lon = norm360(meanEquinoxLongitude(t) + AstroMath.nutationLongitude(t))
        return AstroMath.eclipticToEquatorial(lon, latitude(t), AstroMath.trueObliquity(t))
    }

    /** Horizontal parallax in degrees. */
    fun parallax(t: Double): Double = AstroMath.asinDeg(6378.14 / distanceKm(t))
}

/**
 * Lahiri (Chitrapaksha) ayanamsa, advanced with the IAU general precession in longitude.
 *
 * The J2000 value (23.8613 deg, about 23 deg 51' 41") is calibrated so that the 2026 Makara and
 * Mesha sankranti moments match the times Drik Panchang publishes (3:13 PM on 14 Jan and
 * 9:39 AM on 14 Apr 2026 IST) to about a minute. The plain Swiss Ephemeris anchor
 * (23.8571 deg) gives sankranti moments about 6 minutes earlier.
 */
object Ayanamsa {
    const val J2000_VALUE = 23.8613
    fun lahiri(t: Double): Double = J2000_VALUE + (5028.796195 * t + 1.1054348 * t * t) / 3600.0
}
