package com.tamilnaatkaatti.pro.engine.tools

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

/** Rupee amounts kept as Long paise. Formatting uses Indian grouping: 12,34,567.50. */
object Money {
    fun format(paise: Long, withSymbol: Boolean = true): String {
        val negative = paise < 0
        val abs = kotlin.math.abs(paise)
        val rupees = abs / 100
        val fraction = abs % 100
        val digits = rupees.toString()
        val grouped = if (digits.length <= 3) {
            digits
        } else {
            val head = digits.dropLast(3)
            val tail = digits.takeLast(3)
            head.reversed().chunked(2).joinToString(",").reversed() + "," + tail
        }
        val body = if (fraction == 0L) grouped else grouped + "." + fraction.toString().padStart(2, '0')
        return (if (negative) "-" else "") + (if (withSymbol) "₹" else "") + body
    }

    /** Reads "1,000", "1000.5" or "₹ 250". Returns null for blank, negative or bad input. */
    fun parse(text: String): Long? {
        val cleaned = text.replace("₹", "").replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val value = cleaned.toBigDecimalOrNull() ?: return null
        if (value.signum() < 0) return null
        if (value > BigDecimal("100000000000")) return null
        return value.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
    }

    /** Plain number for edit fields: 1050 paise -> "10.5", 1000 -> "10". */
    fun toInput(paise: Long): String =
        BigDecimal.valueOf(paise).movePointLeft(2).stripTrailingZeros().toPlainString()
}

data class AgeResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val totalMonths: Long,
    val nextBirthday: LocalDate,
    val daysToNextBirthday: Long,
    val birthWeekday: DayOfWeek,
)

data class DateDifference(val years: Int, val months: Int, val days: Int, val totalDays: Long, val olderIsFirst: Boolean)

object AgeCalculator {
    /** Age on [on]. A 29 Feb birthday is kept on 28 Feb in common years. */
    fun age(birth: LocalDate, on: LocalDate): AgeResult {
        require(!birth.isAfter(on)) { "Birth date is after the target date" }
        val p = Period.between(birth, on)
        var next = birth.withYear(on.year)
        if (next.isBefore(on)) next = birth.withYear(on.year + 1)
        return AgeResult(
            years = p.years,
            months = p.months,
            days = p.days,
            totalDays = ChronoUnit.DAYS.between(birth, on),
            totalWeeks = ChronoUnit.WEEKS.between(birth, on),
            totalMonths = ChronoUnit.MONTHS.between(birth, on),
            nextBirthday = next,
            daysToNextBirthday = ChronoUnit.DAYS.between(on, next),
            birthWeekday = birth.dayOfWeek,
        )
    }

    fun difference(first: LocalDate, second: LocalDate): DateDifference {
        val olderFirst = !first.isAfter(second)
        val (a, b) = if (olderFirst) first to second else second to first
        val p = Period.between(a, b)
        return DateDifference(p.years, p.months, p.days, ChronoUnit.DAYS.between(a, b), olderFirst)
    }
}

/**
 * Auction chit (ஏலச் சீட்டு) arithmetic.
 * The winner of a month gives up [discountPaise] from the chit value. The foreman keeps a
 * commission (a percent of the chit value). What is left of the discount is shared equally
 * by all members as dividend, so each member pays the monthly due minus the dividend.
 */
data class ChitMonth(val commissionPaise: Long, val dividendPerMemberPaise: Long, val payablePaise: Long, val prizePaise: Long)

object ChitMath {
    fun month(chitValuePaise: Long, memberCount: Int, monthlyDuePaise: Long, commissionPercent: Double, discountPaise: Long): ChitMonth {
        require(memberCount > 0) { "Members must be more than zero" }
        val discount = discountPaise.coerceIn(0, chitValuePaise)
        val commission = (chitValuePaise * commissionPercent / 100.0).roundToLong()
        val pool = (discount - commission).coerceAtLeast(0)
        val dividend = pool / memberCount
        return ChitMonth(
            commissionPaise = commission,
            dividendPerMemberPaise = dividend,
            payablePaise = (monthlyDuePaise - dividend).coerceAtLeast(0),
            prizePaise = chitValuePaise - discount,
        )
    }
}

data class InvoiceLine(val description: String, val quantity: Double, val unitPricePaise: Long) {
    val amountPaise: Long get() = (quantity * unitPricePaise).roundToLong()
}

data class InvoiceTotals(val subtotalPaise: Long, val discountPaise: Long, val taxablePaise: Long, val taxPaise: Long, val totalPaise: Long)

object InvoiceMath {
    fun totals(lines: List<InvoiceLine>, discountPaise: Long, taxPercent: Double): InvoiceTotals {
        val subtotal = lines.sumOf { it.amountPaise }
        val discount = discountPaise.coerceIn(0, subtotal)
        val taxable = subtotal - discount
        val tax = (taxable * taxPercent.coerceIn(0.0, 100.0) / 100.0).roundToLong()
        return InvoiceTotals(subtotal, discount, taxable, tax, taxable + tax)
    }
}

/** CSV that Excel and Google Sheets open with Tamil text intact (UTF-8 with BOM). */
object Csv {
    private fun escape(field: String): String =
        if (field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + field.replace("\"", "\"\"") + "\"" else field

    fun write(header: List<String>, rows: List<List<String>>): String = buildString {
        append('﻿')
        append(header.joinToString(",") { escape(it) }).append("\r\n")
        rows.forEach { append(it.joinToString(",") { f -> escape(f) }).append("\r\n") }
    }
}
