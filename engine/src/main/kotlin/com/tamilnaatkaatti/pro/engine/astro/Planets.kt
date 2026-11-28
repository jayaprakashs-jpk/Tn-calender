package com.tamilnaatkaatti.pro.engine.astro

import com.tamilnaatkaatti.pro.engine.astro.AstroMath.atan2Deg
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.cosDeg
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.norm360
import com.tamilnaatkaatti.pro.engine.astro.AstroMath.sinDeg
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Slow planets for gochara (transit) work: Jupiter, Saturn and the lunar nodes.
 *
 * Jupiter and Saturn use Keplerian elements referred to the equinox of date with the main
 * Jupiter-Saturn perturbations (the form popularised by Paul Schlyter's "How to compute
 * planetary positions"). Accuracy is about 1 to 2 arc minutes, which moves a rasi ingress by
 * well under a day for Jupiter and about a day for Saturn. The Earth comes from VSOP87.
 */
object Planets {
    enum class Body { JUPITER, SATURN }

    /** Days since 2000 Jan 0.0 TT, the epoch of these elements. */
    private fun dayNumber(jdUt: Double): Double = jdUt + AstroMath.deltaTSeconds(jdUt) / 86400.0 - 2451543.5

    private class Elements(val n: Double, val i: Double, val w: Double, val a: Double, val e: Double, val m: Double)

    private fun jupiter(d: Double) = Elements(
        n = 100.4542 + 2.76854e-5 * d, i = 1.3030 - 1.557e-7 * d, w = 273.8777 + 1.64505e-5 * d,
        a = 5.20256, e = 0.048498 + 4.469e-9 * d, m = norm360(19.8950 + 0.0830853001 * d),
    )

    private fun saturn(d: Double) = Elements(
        n = 113.6634 + 2.38980e-5 * d, i = 2.4886 - 1.081e-7 * d, w = 339.3939 + 2.97661e-5 * d,
        a = 9.55475, e = 0.055546 - 9.499e-9 * d, m = norm360(316.9670 + 0.0334442282 * d),
    )

    private fun eccentricAnomaly(mDeg: Double, e: Double): Double {
        val m = Math.toRadians(mDeg)
        var ea = m + e * kotlin.math.sin(m) * (1.0 + e * kotlin.math.cos(m))
        repeat(10) {
            val delta = (ea - e * kotlin.math.sin(ea) - m) / (1 - e * kotlin.math.cos(ea))
            ea -= delta
            if (abs(delta) < 1e-12) return Math.toDegrees(ea)
        }
        return Math.toDegrees(ea)
    }

    /** Heliocentric ecliptic (lon, lat, distance AU), equinox of date, perturbations applied. */
    private fun heliocentric(body: Body, d: Double): Triple<Double, Double, Double> {
        val el = if (body == Body.JUPITER) jupiter(d) else saturn(d)
        val ea = eccentricAnomaly(el.m, el.e)
        val xv = el.a * (cosDeg(ea) - el.e)
        val yv = el.a * sqrt(1.0 - el.e * el.e) * sinDeg(ea)
        val v = atan2Deg(yv, xv)
        val r = sqrt(xv * xv + yv * yv)
        val vw = v + el.w
        val xh = r * (cosDeg(el.n) * cosDeg(vw) - sinDeg(el.n) * sinDeg(vw) * cosDeg(el.i))
        val yh = r * (sinDeg(el.n) * cosDeg(vw) + cosDeg(el.n) * sinDeg(vw) * cosDeg(el.i))
        val zh = r * (sinDeg(vw) * sinDeg(el.i))
        var lon = atan2Deg(yh, xh)
        var lat = atan2Deg(zh, sqrt(xh * xh + yh * yh))

        val mj = jupiter(d).m
        val ms = saturn(d).m
        if (body == Body.JUPITER) {
            lon += -0.332 * sinDeg(2 * mj - 5 * ms - 67.6) - 0.056 * sinDeg(2 * mj - 2 * ms + 21) +
                0.042 * sinDeg(3 * mj - 5 * ms + 21) - 0.036 * sinDeg(mj - 2 * ms) +
                0.022 * cosDeg(mj - ms) + 0.023 * sinDeg(2 * mj - 3 * ms + 52) - 0.016 * sinDeg(mj - 5 * ms - 69)
        } else {
            lon += 0.812 * sinDeg(2 * mj - 5 * ms - 67.6) - 0.229 * cosDeg(2 * mj - 4 * ms - 2) +
                0.119 * sinDeg(mj - 2 * ms - 3) + 0.046 * sinDeg(2 * mj - 6 * ms - 69) + 0.014 * sinDeg(mj - 3 * ms + 32)
            lat += -0.020 * cosDeg(2 * mj - 4 * ms - 2) + 0.018 * sinDeg(2 * mj - 6 * ms - 49)
        }
        return Triple(norm360(lon), lat, r)
    }

    /** Geocentric ecliptic longitude, mean equinox of date (degrees). */
    fun geocentricLongitude(body: Body, jdUt: Double): Double {
        val d = dayNumber(jdUt)
        val (lon, lat, r) = heliocentric(body, d)
        val xp = r * cosDeg(lon) * cosDeg(lat)
        val yp = r * sinDeg(lon) * cosDeg(lat)
        // Geocentric Sun from VSOP87 gives the Earth's place; light time (under 0.01 degree) is ignored.
        val t = AstroMath.centuriesTT(jdUt)
        val sunLon = Sun.meanEquinoxLongitude(t) + 20.4898 / 3600.0
        val sunR = Vsop87Earth.radius(t / 10.0)
        val xg = xp + sunR * cosDeg(sunLon)
        val yg = yp + sunR * sinDeg(sunLon)
        return norm360(atan2Deg(yg, xg))
    }

    fun siderealLongitude(body: Body, jdUt: Double): Double =
        norm360(geocentricLongitude(body, jdUt) - Ephemeris.ayanamsa(jdUt))

    /** Mean ascending node of the Moon (Rahu), mean equinox of date. Ketu is opposite. */
    fun meanRahuTropical(jdUt: Double): Double {
        val t = AstroMath.centuriesTT(jdUt)
        return norm360(125.0445479 - 1934.1362891 * t + 0.0020754 * t * t + t * t * t / 467441.0)
    }

    fun rahuSidereal(jdUt: Double): Double = norm360(meanRahuTropical(jdUt) - Ephemeris.ayanamsa(jdUt))
    fun ketuSidereal(jdUt: Double): Double = norm360(rahuSidereal(jdUt) + 180.0)
}
