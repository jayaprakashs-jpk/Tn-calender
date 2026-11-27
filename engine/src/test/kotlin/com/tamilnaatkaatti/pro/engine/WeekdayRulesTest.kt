package com.tamilnaatkaatti.pro.engine

import com.tamilnaatkaatti.pro.engine.panchangam.Direction
import com.tamilnaatkaatti.pro.engine.panchangam.GowriType
import com.tamilnaatkaatti.pro.engine.panchangam.KalamMode
import com.tamilnaatkaatti.pro.engine.panchangam.Karanam
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.engine.panchangam.Nakshatra
import com.tamilnaatkaatti.pro.engine.panchangam.NokkuNaal
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import com.tamilnaatkaatti.pro.engine.panchangam.WeekdayRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class WeekdayRulesTest {
    private val engine = PanchangamEngine(Locations.CHENNAI)

    private fun hm(h: Int, m: Int) = LocalTime.of(h, m)

    @Test
    fun traditionalKalamTimesForEveryWeekday() {
        // 2026-11-29 is a Sunday.
        val expected = listOf(
            Triple(hm(16, 30), hm(12, 0), hm(15, 0)),
            Triple(hm(7, 30), hm(10, 30), hm(13, 30)),
            Triple(hm(15, 0), hm(9, 0), hm(12, 0)),
            Triple(hm(12, 0), hm(7, 30), hm(10, 30)),
            Triple(hm(13, 30), hm(6, 0), hm(9, 0)),
            Triple(hm(10, 30), hm(15, 0), hm(7, 30)),
            Triple(hm(9, 0), hm(13, 30), hm(6, 0)),
        )
        expected.forEachIndexed { i, (rahu, yama, kuligai) ->
            val p = engine.day(LocalDate.of(2026, 11, 29).plusDays(i.toLong()), KalamMode.TRADITIONAL)
            assertEquals("rahu ${p.weekday}", rahu, p.rahuKalam.start.toLocalTime())
            assertEquals("yama ${p.weekday}", yama, p.yamagandam.start.toLocalTime())
            assertEquals("kuligai ${p.weekday}", kuligai, p.kuligai.start.toLocalTime())
            assertEquals(90, java.time.Duration.between(p.rahuKalam.start, p.rahuKalam.end).toMinutes())
        }
    }

    @Test
    fun sunriseModeStartsAtSunrise() {
        val p = engine.day(LocalDate.of(2026, 11, 30), KalamMode.SUNRISE_BASED)
        assertEquals(p.sunrise, p.gowriDay.first().span.start)
        assertTrue(kotlin.math.abs(p.sunset.toEpochSecond() - p.gowriDay.last().span.end.toEpochSecond()) <= 1)
    }

    @Test
    fun nallaNeramNeverOverlapsRahuOrYamagandam() {
        var d = LocalDate.of(2026, 1, 1)
        repeat(60) {
            for (mode in KalamMode.entries) {
                val p = engine.day(d, mode)
                (p.nallaNeramMorning + p.nallaNeramEvening).forEach {
                    assertFalse("$d rahu", it.overlaps(p.rahuKalam))
                    assertFalse("$d yama", it.overlaps(p.yamagandam))
                }
            }
            d = d.plusDays(1)
        }
    }

    @Test
    fun gowriRowsHoldEveryTypeOnce() {
        (WeekdayRules.GOWRI_DAY + WeekdayRules.GOWRI_NIGHT).forEach { row ->
            assertEquals(GowriType.entries.toSet(), row.toSet())
        }
    }

    @Test
    fun soolamTable() {
        assertEquals(Direction.WEST, WeekdayRules.SOOLAM[0].direction)
        assertEquals(Direction.EAST, WeekdayRules.SOOLAM[1].direction)
        assertEquals(Direction.SOUTH, WeekdayRules.SOOLAM[4].direction)
        assertEquals("Curd", WeekdayRules.SOOLAM[6].parigaram.en)
    }

    @Test
    fun nokkuNaalSetsCoverAllStarsOnce() {
        val counts = Nakshatra.entries.groupingBy { WeekdayRules.nokkuNaal(it) }.eachCount()
        assertEquals(9, counts[NokkuNaal.MEL])
        assertEquals(9, counts[NokkuNaal.KEEL])
        assertEquals(9, counts[NokkuNaal.SAMA])
        assertEquals(NokkuNaal.MEL, WeekdayRules.nokkuNaal(Nakshatra.ROHINI))
        assertEquals(NokkuNaal.KEEL, WeekdayRules.nokkuNaal(Nakshatra.BHARANI))
    }

    @Test
    fun chandrashtamamIsEighthRasi() {
        assertEquals(Rasi.KANNI, WeekdayRules.chandrashtamamRasi(Rasi.MESHAM))
        assertEquals(Rasi.MESHAM, WeekdayRules.chandrashtamamRasi(Rasi.VIRUCHIGAM))
        assertEquals(listOf(Nakshatra.ASWINI, Nakshatra.BHARANI, Nakshatra.KARTHIGAI), WeekdayRules.nakshatrasIn(Rasi.MESHAM))
        assertEquals(listOf(Nakshatra.POORATTATHI, Nakshatra.UTHIRATTATHI, Nakshatra.REVATHI), WeekdayRules.nakshatrasIn(Rasi.MEENAM))
        assertTrue(Rasi.entries.all { WeekdayRules.nakshatrasIn(it).size == 3 })
    }

    @Test
    fun karanamCycle() {
        assertEquals(Karanam.KIMSTUGHNA, Karanam.fromHalfTithi(0))
        assertEquals(Karanam.BAVA, Karanam.fromHalfTithi(1))
        assertEquals(Karanam.VISHTI, Karanam.fromHalfTithi(7))
        assertEquals(Karanam.VISHTI, Karanam.fromHalfTithi(56))
        assertEquals(Karanam.NAGAVA, Karanam.fromHalfTithi(59))
    }
}
