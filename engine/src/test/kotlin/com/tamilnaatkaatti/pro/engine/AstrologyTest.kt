package com.tamilnaatkaatti.pro.engine

import com.tamilnaatkaatti.pro.engine.astrology.AstroGuide
import com.tamilnaatkaatti.pro.engine.astrology.Grade
import com.tamilnaatkaatti.pro.engine.astrology.PoruthamCalculator
import com.tamilnaatkaatti.pro.engine.astrology.PoruthamType
import com.tamilnaatkaatti.pro.engine.astrology.Rajju
import com.tamilnaatkaatti.pro.engine.astrology.RasipalanEngine
import com.tamilnaatkaatti.pro.engine.astrology.RasipalanRules
import com.tamilnaatkaatti.pro.engine.astrology.SaniPhase
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.engine.panchangam.Nakshatra
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import com.tamilnaatkaatti.pro.engine.panchangam.WeekdayRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

class AstrologyTest {
    private val rules = RasipalanRules.parse(File("../app/src/main/assets/rasipalan_rules.json").readText())
    private val engine = PanchangamEngine(Locations.CHENNAI)
    private val palan = RasipalanEngine(engine, rules)

    @Test
    fun shippedRuleFilesAreValid() {
        assertEquals(emptyList<String>(), rules.validate())
        val guide = AstroGuide.parse(File("../app/src/main/assets/astro_guide.json").readText())
        assertEquals(emptyList<String>(), guide.validate())
        assertTrue(guide.entries.size >= 30)
        assertTrue(guide.search("rajju").isNotEmpty())
        assertTrue(guide.search("ரஜ்ஜு").isNotEmpty())
        assertTrue(guide.search("rahu kalam").any { it.id == "rahu_kalam" })
        assertTrue(guide.search("zzzz-nothing").isEmpty())
    }

    @Test
    fun rajjuFollowsTheNineStarPattern() {
        assertEquals(Rajju.PAADHA, PoruthamCalculator.rajju(Nakshatra.ASWINI))
        assertEquals(Rajju.SIRO, PoruthamCalculator.rajju(Nakshatra.MIRUGASEERIDAM))
        assertEquals(Rajju.SIRO, PoruthamCalculator.rajju(Nakshatra.CHITHIRAI))
        assertEquals(Rajju.SIRO, PoruthamCalculator.rajju(Nakshatra.AVITTAM))
        assertEquals(Rajju.PAADHA, PoruthamCalculator.rajju(Nakshatra.REVATHI))
        assertEquals(6, Nakshatra.entries.count { PoruthamCalculator.rajju(it) == Rajju.KANTA })
    }

    @Test
    fun vedhaiPairsAreSymmetric() {
        assertTrue(PoruthamCalculator.isVedhai(Nakshatra.ASWINI, Nakshatra.KETTAI))
        assertTrue(PoruthamCalculator.isVedhai(Nakshatra.KETTAI, Nakshatra.ASWINI))
        assertTrue(PoruthamCalculator.isVedhai(Nakshatra.CHITHIRAI, Nakshatra.AVITTAM))
        assertFalse(PoruthamCalculator.isVedhai(Nakshatra.ASWINI, Nakshatra.BHARANI))
        // Every star has at least one vedhai partner.
        Nakshatra.entries.forEach { a -> assertTrue(a.name, Nakshatra.entries.any { PoruthamCalculator.isVedhai(a, it) }) }
    }

    @Test
    fun sameRajjuFailsAndIsReported() {
        // Aswini and Magam are both Paadha rajju.
        val r = PoruthamCalculator.calculate(Nakshatra.ASWINI, Rasi.MESHAM, Nakshatra.MAGAM, Rasi.SIMMAM)
        assertEquals(Grade.ILLAI, r.results.first { it.type == PoruthamType.RAJJU }.grade)
        assertEquals(listOf(PoruthamType.RAJJU), r.essentialFailed)
        assertEquals(10, r.results.size)
    }

    @Test
    fun dinamAndMahendramCounts() {
        // Girl Aswini, boy Bharani: count 2 -> Dinam good. Girl Aswini, boy Rohini: count 4 -> Mahendram good.
        val a = PoruthamCalculator.calculate(Nakshatra.ASWINI, Rasi.MESHAM, Nakshatra.BHARANI, Rasi.MESHAM)
        assertEquals(Grade.UTHAMAM, a.results.first { it.type == PoruthamType.DINAM }.grade)
        val b = PoruthamCalculator.calculate(Nakshatra.ASWINI, Rasi.MESHAM, Nakshatra.ROHINI, Rasi.RISHABAM)
        assertEquals(Grade.UTHAMAM, b.results.first { it.type == PoruthamType.MAHENDRAM }.grade)
        assertEquals(Grade.ILLAI, b.results.first { it.type == PoruthamType.STREE_DEERGHAM }.grade)
    }

    @Test
    fun starsSpanningTwoRasisOfferBoth() {
        assertEquals(listOf(Rasi.MESHAM, Rasi.RISHABAM), PoruthamCalculator.rasisOf(Nakshatra.KARTHIGAI))
        assertEquals(listOf(Rasi.MESHAM), PoruthamCalculator.rasisOf(Nakshatra.ASWINI))
        Nakshatra.entries.forEach { n -> assertTrue(PoruthamCalculator.rasisOf(n).all { n in WeekdayRules.nakshatrasIn(it) }) }
    }

    @Test
    fun dailyPalanFlagsChandrashtamam() {
        val date = LocalDate.of(2026, 11, 27)
        val moonRasi = engine.moonRasiAt(engine.sunriseJd(date))
        val natal = WeekdayRules.chandrashtamamRasi(moonRasi)
        val d = palan.daily(natal, date)
        assertEquals(8, d.main.house)
        assertTrue(d.isChandrashtamam)
        assertEquals(-1, d.main.text.score)
    }

    @Test
    fun weeklyMonthlyYearlyAreConsistent() {
        val w = palan.weekly(Rasi.MESHAM, LocalDate.of(2026, 11, 29))
        assertEquals(7, w.days.size)
        val m = palan.monthly(Rasi.MESHAM, YearMonth.of(2026, 12))
        assertEquals(31, m.days.size)
        assertTrue(m.chandrashtamamDays.size in 2..4)
        val y = palan.yearly(Rasi.MESHAM, 2026)
        // Jupiter spends 2026 in Mithunam, Kadagam and Simmam: three periods.
        assertEquals(listOf(Rasi.MITHUNAM, Rasi.KADAGAM, Rasi.SIMMAM), y.jupiter.map { it.rasi })
        // Saturn is in Meenam (12th from Mesham) all of 2026: Ezharai Sani first phase.
        assertEquals(listOf(SaniPhase.EZHARAI_FIRST), y.saniPhases)
    }
}
