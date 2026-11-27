package com.tamilnaatkaatti.pro.engine.seed

import com.tamilnaatkaatti.pro.engine.calendar.CalendarEvent
import com.tamilnaatkaatti.pro.engine.calendar.EventKind
import com.tamilnaatkaatti.pro.engine.calendar.HolidayCatalog
import com.tamilnaatkaatti.pro.engine.calendar.HolidayFile
import com.tamilnaatkaatti.pro.engine.calendar.Religion
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import java.io.File
import java.time.LocalDate

/**
 * Tamil Nadu Government public holidays.
 * 2026: G.O.(Ms.) No. 708, Public (Misc.) Dept, 11 Nov 2025.
 * 2027: G.O.(Ms.) No. 613, Public (Misc.) Dept, 6 Oct 2026.
 * A null date means "take the date from the festival rule with the same key" and is marked
 * tentative, because the published list could not be confirmed for that entry.
 */
data class GovtHoliday(
    val key: String,
    val date: LocalDate?,
    val ta: String,
    val en: String,
    val religion: Religion,
    val moonSighting: Boolean = false,
    val bankOnly: Boolean = false,
)

object GovtHolidays {
    private fun d(s: String) = LocalDate.parse(s)
    private val H = Religion.HINDU
    private val N = Religion.NATIONAL
    private val M = Religion.MUSLIM
    private val C = Religion.CHRISTIAN
    private val J = Religion.JAIN

    val Y2026 = listOf(
        GovtHoliday("new_year", d("2026-01-01"), "ஆங்கிலப் புத்தாண்டு", "New Year's Day", N),
        GovtHoliday("pongal", d("2026-01-15"), "தைப் பொங்கல்", "Thai Pongal", H),
        GovtHoliday("thiruvalluvar", d("2026-01-16"), "திருவள்ளுவர் தினம் / மாட்டுப் பொங்கல்", "Thiruvalluvar Day / Mattu Pongal", H),
        GovtHoliday("uzhavar", d("2026-01-17"), "உழவர் திருநாள் / காணும் பொங்கல்", "Uzhavar Thirunal / Kaanum Pongal", H),
        GovtHoliday("republic", d("2026-01-26"), "குடியரசு தினம்", "Republic Day", N),
        GovtHoliday("thaipoosam", d("2026-02-01"), "தைப்பூசம்", "Thai Poosam", H),
        GovtHoliday("ugadi", null, "தெலுங்கு வருடப் பிறப்பு (யுகாதி)", "Telugu New Year (Ugadi)", H),
        GovtHoliday("ramzan", d("2026-03-21"), "ரம்ஜான்", "Ramzan (Eid-ul-Fitr)", M, moonSighting = true),
        GovtHoliday("mahaveer", d("2026-03-31"), "மகாவீர் ஜெயந்தி", "Mahaveer Jayanthi", J),
        GovtHoliday("bank_closing", d("2026-04-01"), "வங்கி ஆண்டு கணக்கு முடிவு", "Bank Annual Closing (banks only)", Religion.OTHER, bankOnly = true),
        GovtHoliday("good_friday", d("2026-04-03"), "புனித வெள்ளி", "Good Friday", C),
        GovtHoliday("tamil_new_year", d("2026-04-14"), "தமிழ்ப் புத்தாண்டு / அம்பேத்கர் பிறந்தநாள்", "Tamil New Year / Dr. Ambedkar Jayanthi", H),
        GovtHoliday("may_day", d("2026-05-01"), "மே தினம்", "May Day", N),
        GovtHoliday("bakrid", d("2026-05-28"), "பக்ரீத்", "Bakrid (Eid-ul-Adha)", M, moonSighting = true),
        GovtHoliday("muharram", d("2026-06-26"), "மொகரம்", "Muharram", M, moonSighting = true),
        GovtHoliday("independence", d("2026-08-15"), "சுதந்திர தினம்", "Independence Day", N),
        GovtHoliday("milad", d("2026-08-26"), "மிலாது நபி", "Milad-un-Nabi", M, moonSighting = true),
        GovtHoliday("krishna_jayanthi", d("2026-09-04"), "கிருஷ்ண ஜெயந்தி", "Krishna Jayanthi", H),
        GovtHoliday("vinayagar", d("2026-09-14"), "விநாயகர் சதுர்த்தி", "Vinayagar Chathurthi", H),
        GovtHoliday("gandhi", d("2026-10-02"), "காந்தி ஜெயந்தி", "Gandhi Jayanthi", N),
        GovtHoliday("ayutha_pooja", d("2026-10-19"), "ஆயுத பூஜை / சரஸ்வதி பூஜை", "Ayutha Pooja / Saraswathi Pooja", H),
        GovtHoliday("vijayadasami", d("2026-10-20"), "விஜயதசமி", "Vijayadasami", H),
        GovtHoliday("deepavali", d("2026-11-08"), "தீபாவளி", "Deepavali", H),
        GovtHoliday("christmas", d("2026-12-25"), "கிறிஸ்துமஸ்", "Christmas", C),
    )

    val Y2027 = listOf(
        GovtHoliday("new_year", d("2027-01-01"), "ஆங்கிலப் புத்தாண்டு", "New Year's Day", N),
        GovtHoliday("pongal", d("2027-01-15"), "தைப் பொங்கல்", "Thai Pongal", H),
        GovtHoliday("thiruvalluvar", d("2027-01-16"), "திருவள்ளுவர் தினம் / மாட்டுப் பொங்கல்", "Thiruvalluvar Day / Mattu Pongal", H),
        GovtHoliday("uzhavar", d("2027-01-17"), "உழவர் திருநாள் / காணும் பொங்கல்", "Uzhavar Thirunal / Kaanum Pongal", H),
        GovtHoliday("thaipoosam", d("2027-01-22"), "தைப்பூசம்", "Thai Poosam", H),
        GovtHoliday("republic", d("2027-01-26"), "குடியரசு தினம்", "Republic Day", N),
        GovtHoliday("ramzan", d("2027-03-10"), "ரம்ஜான்", "Ramzan (Eid-ul-Fitr)", M, moonSighting = true),
        GovtHoliday("good_friday", d("2027-03-26"), "புனித வெள்ளி", "Good Friday", C),
        GovtHoliday("bank_closing", d("2027-04-01"), "வங்கி ஆண்டு கணக்கு முடிவு", "Bank Annual Closing (banks only)", Religion.OTHER, bankOnly = true),
        GovtHoliday("ugadi", null, "தெலுங்கு வருடப் பிறப்பு (யுகாதி)", "Telugu New Year (Ugadi)", H),
        GovtHoliday("tamil_new_year", d("2027-04-14"), "தமிழ்ப் புத்தாண்டு / அம்பேத்கர் பிறந்தநாள்", "Tamil New Year / Dr. Ambedkar Jayanthi", H),
        GovtHoliday("mahaveer", null, "மகாவீர் ஜெயந்தி", "Mahaveer Jayanthi", J),
        GovtHoliday("may_day", d("2027-05-01"), "மே தினம்", "May Day", N),
        GovtHoliday("bakrid", d("2027-05-17"), "பக்ரீத்", "Bakrid (Eid-ul-Adha)", M, moonSighting = true),
        GovtHoliday("muharram", d("2027-06-15"), "மொகரம்", "Muharram", M, moonSighting = true),
        GovtHoliday("independence", d("2027-08-15"), "சுதந்திர தினம்", "Independence Day", N),
        GovtHoliday("milad", d("2027-08-15"), "மிலாது நபி", "Milad-un-Nabi", M, moonSighting = true),
        GovtHoliday("krishna_jayanthi", null, "கிருஷ்ண ஜெயந்தி", "Krishna Jayanthi", H),
        GovtHoliday("vinayagar", null, "விநாயகர் சதுர்த்தி", "Vinayagar Chathurthi", H),
        GovtHoliday("gandhi", d("2027-10-02"), "காந்தி ஜெயந்தி", "Gandhi Jayanthi", N),
        GovtHoliday("ayutha_pooja", d("2027-10-08"), "ஆயுத பூஜை / சரஸ்வதி பூஜை", "Ayutha Pooja / Saraswathi Pooja", H),
        GovtHoliday("vijayadasami", d("2027-10-09"), "விஜயதசமி", "Vijayadasami", H),
        GovtHoliday("deepavali", d("2027-10-28"), "தீபாவளி", "Deepavali", H),
        GovtHoliday("christmas", d("2027-12-25"), "கிறிஸ்துமஸ்", "Christmas", C),
    )

    val ALL = Y2026 + Y2027

    fun yearOf(g: GovtHoliday): Int = if (g in Y2026) 2026 else 2027
}

/** Western Easter (Anonymous Gregorian algorithm). */
fun easter(year: Int): LocalDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val d = b / 4
    val e = b % 4
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - d - g + 15) % 30
    val i = c / 4
    val k = c % 4
    val l = (32 + 2 * e + 2 * i - h - k) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val month = (h + l - 7 * m + 114) / 31
    val day = ((h + l - 7 * m + 114) % 31) + 1
    return LocalDate.of(year, month, day)
}

val SEED_NOTES = listOf(
    "Tamil Naatkaatti Pro holiday file. Edit freely. One event per line.",
    "Fields: date (yyyy-MM-dd), kind (GOVT_HOLIDAY, FESTIVAL, VIRATHAM, MUHURTHAM, VASTHU), religion, ta, en, holiday (offices closed), tentative (moon sighting or not confirmed), tag, note.",
    "Govt holidays: 2026 from G.O.(Ms.) No. 708 (11 Nov 2025), 2027 from G.O.(Ms.) No. 613 (6 Oct 2026). Entries marked tentative were computed and should be checked against the G.O.",
    "Muslim festival dates depend on moon sighting and may move by one day.",
    "Festivals, virathams, muhurtham and vasthu days were computed for Chennai with the app's Drik (Thirukanitha) engine. Printed Vakya panchangams can differ by one day, for example Thai 1 2026 is 14 Jan by Drik rule while the Govt Pongal holiday is 15 Jan.",
    "Subha Muhurtham days are rule-based (tithi, natchathiram, weekday, karanam, month). They are a shortlist, not a replacement for an astrologer.",
    "Running ./gradlew :engine:generateHolidaySeed regenerates this file and overwrites manual edits.",
)

fun buildSeed(): HolidayFile {
    val engine = PanchangamEngine(Locations.CHENNAI)
    val builder = SeedBuilder(engine, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31))
    val festivals = builder.festivals()
    val events = ArrayList<CalendarEvent>()

    for (g in GovtHolidays.ALL) {
        val year = GovtHolidays.yearOf(g)
        val date = g.date ?: festivals.firstOrNull { it.key == g.key && it.date.year == year }?.date
            ?: error("No rule date for ${g.key} $year")
        events += CalendarEvent(
            date.toString(), EventKind.GOVT_HOLIDAY, g.religion, g.ta, g.en,
            holiday = !g.bankOnly,
            tentative = g.moonSighting || g.date == null,
            note = when {
                g.moonSighting -> "Subject to moon sighting."
                g.date == null -> "Computed date. Confirm with the Tamil Nadu Govt G.O."
                g.bankOnly -> "Banks only. Government offices work."
                else -> null
            },
        )
    }

    // A festival rule is skipped in any year where the Govt list already has the same key.
    for (f in festivals) {
        val coveredByGovt = GovtHolidays.ALL.any { it.key == f.key && GovtHolidays.yearOf(it) == f.date.year }
        if (coveredByGovt) continue
        events += CalendarEvent(f.date.toString(), EventKind.FESTIVAL, Religion.HINDU, f.ta, f.en)
    }

    for (year in 2026..2027) {
        val e = easter(year)
        events += CalendarEvent(e.minusDays(46).toString(), EventKind.FESTIVAL, Religion.CHRISTIAN, "சாம்பல் புதன்", "Ash Wednesday")
        events += CalendarEvent(e.minusDays(7).toString(), EventKind.FESTIVAL, Religion.CHRISTIAN, "குருத்தோலை ஞாயிறு", "Palm Sunday")
        events += CalendarEvent(e.toString(), EventKind.FESTIVAL, Religion.CHRISTIAN, "ஈஸ்டர்", "Easter Sunday")
        events += CalendarEvent("$year-09-08", EventKind.FESTIVAL, Religion.CHRISTIAN, "வேளாங்கண்ணி மாதா திருவிழா", "Velankanni Feast")
        events += CalendarEvent("$year-12-24", EventKind.FESTIVAL, Religion.CHRISTIAN, "கிறிஸ்துமஸ் ஈவ்", "Christmas Eve")
    }

    events += builder.virathams()
    events += builder.muhurthamDays()
    events += builder.vasthuDays()
    return HolidayFile(version = 1, notes = SEED_NOTES, events = events)
}

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "holidays_2026_2027.json")
    val file = buildSeed()
    out.parentFile?.mkdirs()
    out.writeText(HolidayCatalog.encode(file))
    println("Wrote ${file.events.size} events to ${out.absolutePath}")
}
