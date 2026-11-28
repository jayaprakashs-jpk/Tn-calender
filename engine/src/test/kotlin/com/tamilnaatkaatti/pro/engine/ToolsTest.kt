package com.tamilnaatkaatti.pro.engine

import com.tamilnaatkaatti.pro.engine.backup.BackupCodec
import com.tamilnaatkaatti.pro.engine.backup.BackupException
import com.tamilnaatkaatti.pro.engine.backup.BackupFile
import com.tamilnaatkaatti.pro.engine.backup.MoiEntryDto
import com.tamilnaatkaatti.pro.engine.backup.MoiFunctionDto
import com.tamilnaatkaatti.pro.engine.backup.NoteDto
import com.tamilnaatkaatti.pro.engine.tools.AgeCalculator
import com.tamilnaatkaatti.pro.engine.tools.ChitMath
import com.tamilnaatkaatti.pro.engine.tools.Csv
import com.tamilnaatkaatti.pro.engine.tools.InvoiceLine
import com.tamilnaatkaatti.pro.engine.tools.InvoiceMath
import com.tamilnaatkaatti.pro.engine.tools.Money
import com.tamilnaatkaatti.pro.engine.tools.ToneSynth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ToolsTest {
    @Test
    fun moneyUsesIndianGrouping() {
        assertEquals("₹0", Money.format(0))
        assertEquals("₹501", Money.format(50100))
        assertEquals("₹1,001", Money.format(100100))
        assertEquals("₹1,00,000", Money.format(10_000_000))
        assertEquals("₹12,34,567.50", Money.format(123_456_750))
        assertEquals("-₹250.05", Money.format(-25005))
        assertEquals("1,000", Money.format(100000, withSymbol = false))
    }

    @Test
    fun moneyParsing() {
        assertEquals(100050L, Money.parse("1,000.50"))
        assertEquals(25000L, Money.parse("₹ 250"))
        assertEquals(1L, Money.parse("0.005"))
        assertNull(Money.parse(""))
        assertNull(Money.parse("-5"))
        assertNull(Money.parse("abc"))
        assertEquals("10.5", Money.toInput(1050))
        assertEquals("10", Money.toInput(1000))
    }

    @Test
    fun ageAndLeapBirthdays() {
        val a = AgeCalculator.age(LocalDate.of(1990, 8, 15), LocalDate.of(2026, 11, 28))
        assertEquals(36, a.years); assertEquals(3, a.months); assertEquals(13, a.days)
        assertEquals(LocalDate.of(2027, 8, 15), a.nextBirthday)
        assertEquals(DayOfWeek.WEDNESDAY, a.birthWeekday)
        val leap = AgeCalculator.age(LocalDate.of(2000, 2, 29), LocalDate.of(2026, 1, 1))
        assertEquals(LocalDate.of(2026, 2, 28), leap.nextBirthday)
        val today = AgeCalculator.age(LocalDate.of(2000, 1, 1), LocalDate.of(2026, 1, 1))
        assertEquals(0L, today.daysToNextBirthday)
        val d = AgeCalculator.difference(LocalDate.of(1995, 6, 1), LocalDate.of(1990, 1, 1))
        assertEquals(5, d.years); assertEquals(5, d.months); assertEquals(false, d.olderIsFirst)
    }

    @Test
    fun chitDividend() {
        // 1 lakh chit, 20 members, 5,000 a month, 5% commission, 20,000 discount.
        val m = ChitMath.month(10_000_000, 20, 500_000, 5.0, 2_000_000)
        assertEquals(500_000L, m.commissionPaise)
        assertEquals(75_000L, m.dividendPerMemberPaise)
        assertEquals(425_000L, m.payablePaise)
        assertEquals(8_000_000L, m.prizePaise)
        // A discount smaller than the commission gives no dividend.
        assertEquals(0L, ChitMath.month(10_000_000, 20, 500_000, 5.0, 100_000).dividendPerMemberPaise)
    }

    @Test
    fun invoiceTotals() {
        val t = InvoiceMath.totals(listOf(InvoiceLine("Rice", 2.5, 6000), InvoiceLine("Oil", 1.0, 18000)), 1000, 5.0)
        assertEquals(33000L, t.subtotalPaise)
        assertEquals(32000L, t.taxablePaise)
        assertEquals(1600L, t.taxPaise)
        assertEquals(33600L, t.totalPaise)
        assertEquals(0L, InvoiceMath.totals(emptyList(), 500, 18.0).totalPaise)
    }

    @Test
    fun csvEscapesAndKeepsTamil() {
        val text = Csv.write(listOf("பெயர்", "ஊர்"), listOf(listOf("முருகன், சு", "say \"hi\"")))
        assertTrue(text.startsWith("﻿"))
        assertTrue(text.contains("\"முருகன், சு\",\"say \"\"hi\"\"\""))
    }

    @Test
    fun synthesisedSoundsAreAudibleAndBounded() {
        val bell = ToneSynth.bell(3.0)
        assertEquals(3 * ToneSynth.SAMPLE_RATE, bell.size)
        val start = ToneSynth.rms(bell, 0, 4410)
        val end = ToneSynth.rms(bell, bell.size - 4410, bell.size)
        assertTrue("bell must ring then fade ($start -> $end)", start > 2000 && end < start / 5)
        val om = ToneSynth.om(4.0)
        assertTrue(ToneSynth.rms(om, om.size / 2, om.size / 2 + 4410) > 1000)
        assertTrue(om.all { it in -32767..32767 })
    }

    @Test
    fun backupRoundTripAndChecks() {
        val file = BackupFile(
            createdAtMillis = 1,
            moiFunctions = listOf(MoiFunctionDto(1, "கல்யாணம்", 20000)),
            moiEntries = listOf(MoiEntryDto(5, 1, "ராமு", "மதுரை", 50100)),
            notes = listOf(NoteDto(2, 20000, "Pay EB bill", isTodo = true)),
        )
        val back = BackupCodec.decode(BackupCodec.encode(file))
        assertEquals(file, back)
        assertEquals(3, back.totalRecords)
        try {
            BackupCodec.decode(BackupCodec.encode(file.copy(moiEntries = listOf(MoiEntryDto(5, 99, "x", amountPaise = 1)))))
            fail("orphan entry must be rejected")
        } catch (e: BackupException) {
            assertTrue(e.message!!.contains("missing function"))
        }
        try {
            BackupCodec.decode("{ not json")
            fail("garbage must be rejected")
        } catch (e: BackupException) {
            assertTrue(e.message!!.startsWith("Not a valid backup"))
        }
    }
}
