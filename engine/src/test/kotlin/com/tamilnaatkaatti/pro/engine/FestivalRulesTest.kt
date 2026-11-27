package com.tamilnaatkaatti.pro.engine

import com.tamilnaatkaatti.pro.engine.calendar.EventKind
import com.tamilnaatkaatti.pro.engine.calendar.HolidayCatalog
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import com.tamilnaatkaatti.pro.engine.seed.GovtHolidays
import com.tamilnaatkaatti.pro.engine.seed.SeedBuilder
import com.tamilnaatkaatti.pro.engine.seed.buildSeed
import com.tamilnaatkaatti.pro.engine.seed.easter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class FestivalRulesTest {
    private val builder = SeedBuilder(PanchangamEngine(Locations.CHENNAI), LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31))
    private val festivals = builder.festivals()

    /**
     * The festival rules must land on the published Govt date. The one known exception is
     * Pongal 2026: Drik puts Thai 1 on 14 Jan (sankranti 3:13 PM), printed Vakya calendars
     * and the G.O. use 15 Jan.
     */
    @Test
    fun rulesReproduceGovtHinduHolidays() {
        val knownVakyaGap = setOf("pongal" to 2026, "thiruvalluvar" to 2026, "uzhavar" to 2026)
        val mismatches = GovtHolidays.ALL.filter { it.date != null }.mapNotNull { g ->
            val year = GovtHolidays.yearOf(g)
            val rule = festivals.filter { it.key == g.key && it.date.year == year }.map { it.date }
            if (rule.isEmpty() || (g.key to year) in knownVakyaGap) null
            else if (g.date !in rule) "${g.key} $year govt=${g.date} rule=$rule" else null
        }
        assertTrue("Mismatches: $mismatches", mismatches.isEmpty())
    }

    @Test
    fun virathamCountsArePlausible() {
        val byTag = builder.virathams().groupBy { it.tag }.mapValues { it.value.size }
        // Two years hold about 24 to 26 lunations.
        listOf("AMAVASAI", "POURNAMI", "SASTI", "SANKATAHARA_CHATHURTHI", "SIVARATHIRI", "KARTHIGAI").forEach {
            assertTrue("$it ${byTag[it]}", byTag[it] in 23..27)
        }
        assertTrue("ekadasi ${byTag["EKADASI"]}", byTag["EKADASI"] in 47..52)
        assertTrue("pradosham ${byTag["PRADOSHAM"]}", byTag["PRADOSHAM"] in 47..52)
    }

    @Test
    fun easterDates() {
        assertEquals(LocalDate.of(2026, 4, 5), easter(2026))
        assertEquals(LocalDate.of(2027, 3, 28), easter(2027))
    }

    @Test
    fun seedRoundTripsThroughTheCatalog() {
        val seed = buildSeed()
        val index = HolidayCatalog.parse(HolidayCatalog.encode(seed))
        assertEquals(seed.events.size, index.size)
        assertTrue(index.isHoliday(LocalDate.of(2026, 11, 8)))
        assertTrue(index.on(LocalDate.of(2026, 1, 15)).any { it.kind == EventKind.GOVT_HOLIDAY })
    }

    @Test
    fun shippedAssetParsesAndCoversBothYears() {
        val asset = File("../app/src/main/assets/holidays_2026_2027.json")
        assertTrue("asset missing at ${asset.absolutePath}", asset.exists())
        val index = HolidayCatalog.parse(asset.readText())
        val years = index.file.events.map { it.localDate.year }.toSet()
        assertEquals(setOf(2026, 2027), years)
        assertEquals(48, index.file.events.count { it.kind == EventKind.GOVT_HOLIDAY })
    }
}
