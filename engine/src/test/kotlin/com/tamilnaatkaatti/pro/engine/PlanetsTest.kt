package com.tamilnaatkaatti.pro.engine

import com.tamilnaatkaatti.pro.engine.astro.AstroMath
import com.tamilnaatkaatti.pro.engine.astro.Ephemeris
import com.tamilnaatkaatti.pro.engine.astro.Planets
import com.tamilnaatkaatti.pro.engine.astrology.Gochara
import com.tamilnaatkaatti.pro.engine.astrology.Graha
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.math.abs

/**
 * Slow planets against published events: Jupiter opposition 10 Jan 2026 and Saturn opposition
 * 21 Sep 2025 (NASA / Sky at Night), Sani Peyarchi 29 Mar 2025, Drik Panchang Guru Peyarchi 2 Jun 2026 02:25 IST and
 * 31 Oct 2026, and Rahu entering Magaram 5 Dec 2026 22:32 IST (mean node, Lahiri).
 */
class PlanetsTest {
    private fun jd(utc: String) = AstroMath.jdFromInstant(Instant.parse(utc))

    private fun elongationFromSun(body: Planets.Body, utc: String): Double {
        val j = jd(utc)
        return AstroMath.wrap180(Planets.geocentricLongitude(body, j) - Ephemeris.sunTropical(j))
    }

    @Test
    fun oppositionsAreOppositeTheSun() {
        val jup = abs(elongationFromSun(Planets.Body.JUPITER, "2026-01-10T12:00:00Z"))
        val sat = abs(elongationFromSun(Planets.Body.SATURN, "2025-09-21T00:00:00Z"))
        println("Jupiter elongation at opposition: $jup, Saturn: $sat")
        assertTrue("Jupiter $jup", jup > 179.0)
        assertTrue("Saturn $sat", sat > 179.0)
    }

    private fun ingressNear(graha: Graha, to: Rasi, expectedUtc: String, toleranceHours: Double) {
        val e = jd(expectedUtc)
        val hits = Gochara.ingresses(graha, e - 20, e + 20).filter { it.to == to }
        assertTrue("no $graha ingress into $to near $expectedUtc", hits.isNotEmpty())
        val best = hits.minBy { abs(it.jd - e) }
        val diffH = (best.jd - e) * 24
        println("$graha -> $to at ${AstroMath.instantFromJd(best.jd)} (expected $expectedUtc, diff ${"%.1f".format(diffH)} h)")
        assertTrue("$graha off by $diffH h", abs(diffH) <= toleranceHours)
    }

    @Test
    fun guruPeyarchi2026MatchesDrik() {
        ingressNear(Graha.JUPITER, Rasi.KADAGAM, "2026-06-01T20:55:00Z", 3.0)
        ingressNear(Graha.JUPITER, Rasi.SIMMAM, "2026-10-31T06:00:00Z", 18.0)
    }

    @Test
    fun rahuEntersMagaramDec2026() {
        ingressNear(Graha.RAHU, Rasi.MAGARAM, "2026-12-05T17:02:00Z", 3.0)
    }

    @Test
    fun saniPeyarchi2025IntoMeenam() {
        // Thirukanitha Sani Peyarchi: 29 Mar 2025 (IST evening).
        ingressNear(Graha.SATURN, Rasi.MEENAM, "2025-03-29T12:00:00Z", 36.0)
    }

    @Test
    fun housesCountFromNatalRasi() {
        assertEquals(1, Gochara.house(Rasi.MESHAM, Rasi.MESHAM))
        assertEquals(8, Gochara.house(Rasi.KANNI, Rasi.MESHAM))
        assertEquals(12, Gochara.house(Rasi.RISHABAM, Rasi.MESHAM))
    }
}
