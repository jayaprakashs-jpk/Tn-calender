package com.tamilnaatkaatti.pro.engine

import com.tamilnaatkaatti.pro.engine.astro.AngleSolver
import com.tamilnaatkaatti.pro.engine.astro.AstroMath
import com.tamilnaatkaatti.pro.engine.astro.Ephemeris
import com.tamilnaatkaatti.pro.engine.astro.Sun
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import com.tamilnaatkaatti.pro.engine.panchangam.TamilMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

/**
 * Checks the engine against published astronomical events. Reference times:
 * lunar phases and seasons from the US Naval Observatory 2026 tables,
 * sankranti moments from Drik Panchang 2026.
 */
class EngineAccuracyTest {
    private val engine = PanchangamEngine(Locations.CHENNAI)
    private val ist = ZoneId.of("Asia/Kolkata")

    private fun jd(utc: String) = AstroMath.jdFromInstant(Instant.parse(utc))

    private fun assertNear(expectedUtc: String, actualJd: Double, toleranceMinutes: Double) {
        val diff = abs(actualJd - jd(expectedUtc)) * 1440.0
        assertTrue("Expected $expectedUtc, got ${AstroMath.instantFromJd(actualJd)} (off by $diff min)", diff <= toleranceMinutes)
    }

    @Test
    fun newAndFullMoonsMatchPublishedTimes() {
        // Solar eclipse new moon, 12 Aug 2026 17:37 UTC.
        assertNear("2026-08-12T17:37:00Z", AngleSolver.crossing(Ephemeris::elongation, jd("2026-08-12T00:00:00Z"), 0.0), 2.0)
        // Annular eclipse new moon, 17 Feb 2026 12:01 UTC.
        assertNear("2026-02-17T12:01:00Z", AngleSolver.crossing(Ephemeris::elongation, jd("2026-02-17T00:00:00Z"), 0.0), 2.0)
        // Total lunar eclipse full moon, 3 Mar 2026 11:38 UTC.
        assertNear("2026-03-03T11:38:00Z", AngleSolver.crossing(Ephemeris::elongation, jd("2026-03-03T00:00:00Z"), 180.0), 2.0)
    }

    @Test
    fun equinoxAndSolsticeMatchPublishedTimes() {
        val apparent = { j: Double -> Sun.apparentLongitude(AstroMath.centuriesTT(j)) }
        assertNear("2026-03-20T14:46:00Z", AngleSolver.crossing(apparent, jd("2026-03-20T00:00:00Z"), 0.0), 2.0)
        assertNear("2026-12-21T20:50:00Z", AngleSolver.crossing(apparent, jd("2026-12-21T00:00:00Z"), 270.0), 2.0)
    }

    @Test
    fun sankrantiMomentsMatchDrikPanchang() {
        // Makara: 14 Jan 2026 15:13 IST. Mesha: 14 Apr 2026 09:39 IST.
        assertNear("2026-01-14T09:43:00Z", AngleSolver.crossing(Ephemeris::sunSidereal, jd("2026-01-14T00:00:00Z"), 270.0), 3.0)
        assertNear("2026-04-14T04:09:00Z", AngleSolver.crossing(Ephemeris::sunSidereal, jd("2026-04-14T00:00:00Z"), 0.0), 3.0)
    }

    @Test
    fun chennaiSunriseAndSunsetArePlausible() {
        val summer = LocalDate.of(2026, 6, 21)
        val sr = engine.sunrise(summer).toLocalTime()
        val ss = engine.sunset(summer).toLocalTime()
        assertTrue("sunrise $sr", sr.isAfter(LocalTime.of(5, 39)) && sr.isBefore(LocalTime.of(5, 48)))
        assertTrue("sunset $ss", ss.isAfter(LocalTime.of(18, 33)) && ss.isBefore(LocalTime.of(18, 42)))
        assertEquals(ist, engine.sunrise(summer).zone)
    }

    @Test
    fun tamilSolarDates() {
        fun check(date: String, month: TamilMonth, day: Int, year: String) {
            val t = engine.tamilDate(LocalDate.parse(date))
            assertEquals("$date month", month, t.month)
            assertEquals("$date day", day, t.day)
            assertEquals("$date year", year, t.yearName.en)
        }
        check("2026-04-14", TamilMonth.CHITHIRAI, 1, "Parabhava")
        check("2026-04-13", TamilMonth.PANGUNI, 30, "Visuvasu")
        check("2027-04-14", TamilMonth.CHITHIRAI, 1, "Plavanga")
        check("2027-01-15", TamilMonth.THAI, 1, "Parabhava")
        check("2027-01-14", TamilMonth.MARGAZHI, 30, "Parabhava")
        // Drik rule: Makara sankranti at 3:13 PM is before sunset, so Thai 1 is 14 Jan 2026.
        check("2026-01-14", TamilMonth.THAI, 1, "Visuvasu")
    }

    @Test
    fun dayElementsAreContiguousForTwoYears() {
        var d = LocalDate.of(2026, 1, 1)
        while (d.year < 2028) {
            val p = engine.day(d)
            for (list in listOf(p.tithis, p.nakshatras, p.yogams, p.karanams, p.moonRasis)) {
                assertTrue("$d first element must cover sunrise", !list.first().start.isAfter(p.sunrise) && list.first().end.isAfter(p.sunrise))
                assertTrue("$d last element must reach next sunrise", !list.last().end.isBefore(p.nextSunrise))
                list.zipWithNext().forEach { (a, b) -> assertEquals("$d gap", a.end, b.start) }
            }
            assertTrue("$d tamil day ${p.tamilDate.day}", p.tamilDate.day in 1..32)
            d = d.plusDays(1)
        }
    }
}
