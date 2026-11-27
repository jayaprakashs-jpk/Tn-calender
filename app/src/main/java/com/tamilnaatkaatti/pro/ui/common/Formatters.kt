package com.tamilnaatkaatti.pro.ui.common

import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.engine.panchangam.TimeSpan
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor

/** Bilingual date and time text. Times show in the location's own time zone. */
object Fmt {
    private val enTime = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val taClock = DateTimeFormatter.ofPattern("hh:mm", Locale.ENGLISH)

    val TAMIL_GREGORIAN_MONTHS = listOf(
        "ஜனவரி", "பிப்ரவரி", "மார்ச்", "ஏப்ரல்", "மே", "ஜூன்",
        "ஜூலை", "ஆகஸ்ட்", "செப்டம்பர்", "அக்டோபர்", "நவம்பர்", "டிசம்பர்"
    )
    private val EN_MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    /** Tamil uses a period word in front: காலை 06:12, மாலை 04:30. */
    private fun tamilPeriod(hour: Int): String = when (hour) {
        in 0..3 -> "இரவு"
        in 4..5 -> "அதிகாலை"
        in 6..11 -> "காலை"
        in 12..15 -> "மதியம்"
        in 16..18 -> "மாலை"
        else -> "இரவு"
    }

    fun time(t: ZonedDateTime, lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> t.format(enTime)
        AppLanguage.TAMIL -> tamilPeriod(t.hour) + " " + t.format(taClock)
    }

    /** Time, with a "next day" marker when it falls after [day]. */
    fun timeOn(t: ZonedDateTime, day: LocalDate, lang: AppLanguage): String {
        val base = time(t, lang)
        return if (t.toLocalDate().isAfter(day)) {
            if (lang == AppLanguage.TAMIL) "மறுநாள் $base" else "$base (next day)"
        } else {
            base
        }
    }

    fun span(s: TimeSpan, lang: AppLanguage): String = time(s.start, lang) + " – " + time(s.end, lang)

    fun spans(list: List<TimeSpan>, lang: AppLanguage): String =
        if (list.isEmpty()) "—" else list.joinToString("\n") { span(it, lang) }

    fun monthName(month: Int, lang: AppLanguage): String =
        if (lang == AppLanguage.TAMIL) TAMIL_GREGORIAN_MONTHS[month - 1] else EN_MONTHS[month - 1]

    fun monthYear(ym: YearMonth, lang: AppLanguage): String = monthName(ym.monthValue, lang) + " " + ym.year

    fun longDate(d: LocalDate, lang: AppLanguage): String = "${d.dayOfMonth} ${monthName(d.monthValue, lang)} ${d.year}"

    fun shortDate(d: LocalDate, lang: AppLanguage): String =
        "${d.dayOfMonth} " + monthName(d.monthValue, lang).let { if (lang == AppLanguage.ENGLISH) it.take(3) else it }

    fun degrees(value: Double): String {
        val deg = floor(value).toInt()
        val minutesFull = (value - deg) * 60.0
        val min = floor(minutesFull).toInt()
        val sec = ((minutesFull - min) * 60.0).toInt()
        return "%d° %02d′ %02d″".format(Locale.ENGLISH, deg, min, sec)
    }
}
