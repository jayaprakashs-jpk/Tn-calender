package com.tamilnaatkaatti.pro.engine.seed

import com.tamilnaatkaatti.pro.engine.astro.AngleSolver
import com.tamilnaatkaatti.pro.engine.astro.Ephemeris
import com.tamilnaatkaatti.pro.engine.calendar.CalendarEvent
import com.tamilnaatkaatti.pro.engine.calendar.EventKind
import com.tamilnaatkaatti.pro.engine.calendar.EventTags
import com.tamilnaatkaatti.pro.engine.calendar.Religion
import com.tamilnaatkaatti.pro.engine.panchangam.Karanam
import com.tamilnaatkaatti.pro.engine.panchangam.LunarMonthName
import com.tamilnaatkaatti.pro.engine.panchangam.Nakshatra
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import com.tamilnaatkaatti.pro.engine.panchangam.TamilMonth
import com.tamilnaatkaatti.pro.engine.panchangam.TamilWeekday
import java.time.DayOfWeek
import java.time.LocalDate

/** How a festival picks its civil day once the tithi or natchathiram is known. */
enum class Observe { SUNRISE, SUNSET, MIDDAY, APARAHNA, NISHITA, ARUNODAYA, MOONRISE }

/**
 * Builds the computed part of the holiday file from the panchangam engine.
 * Every rule is listed here in plain words so it can be argued with and changed.
 */
class SeedBuilder(private val engine: PanchangamEngine, private val from: LocalDate, private val to: LocalDate) {

    data class Occurrence(val index: Int, val startJd: Double, val endJd: Double)

    private val fromJd = engine.sunriseJd(from.minusDays(3))
    private val toJd = engine.sunriseJd(to.plusDays(3))

    val tithiOccurrences: List<Occurrence> by lazy { occurrences(Ephemeris::elongation, 12.0, PanchangamEngine.ELONG_RATE) }
    val nakshatraOccurrences: List<Occurrence> by lazy { occurrences(Ephemeris::moonSidereal, PanchangamEngine.NAK, PanchangamEngine.MOON_RATE) }

    private fun occurrences(fn: (Double) -> Double, seg: Double, rate: Double): List<Occurrence> {
        val out = ArrayList<Occurrence>()
        var jd = fromJd
        while (jd < toJd) {
            val (idx, s, e) = AngleSolver.segmentAround(fn, jd, seg, rate)
            out += Occurrence(idx, s, e)
            jd = e + 1e-5
        }
        return out
    }

    fun observeJd(date: LocalDate, how: Observe): Double {
        val sr = engine.sunriseJd(date)
        val ss = engine.sunsetJd(date)
        return when (how) {
            Observe.SUNRISE -> sr
            Observe.SUNSET -> ss
            Observe.MIDDAY -> (sr + ss) / 2
            Observe.APARAHNA -> sr + (ss - sr) * 0.7
            Observe.NISHITA -> (ss + engine.sunriseJd(date.plusDays(1))) / 2
            Observe.ARUNODAYA -> sr - 96.0 / 1440.0
            Observe.MOONRISE -> engine.eveningMoonriseJd(date) ?: (ss + 0.125)
        }
    }

    /** The civil day an occurrence is kept on: first day whose observation time falls inside it. */
    fun pickDay(o: Occurrence, how: Observe): LocalDate {
        val first = engine.dateOf(o.startJd).minusDays(1)
        for (i in 0..3) {
            val d = first.plusDays(i.toLong())
            val t = observeJd(d, how)
            if (t >= o.startJd && t < o.endJd) return d
        }
        return engine.dateOf(o.startJd)
    }

    private fun inRange(d: LocalDate) = !d.isBefore(from) && !d.isAfter(to)

    // ---------------- vrathams ----------------

    fun virathams(): List<CalendarEvent> {
        val out = ArrayList<CalendarEvent>()
        for (o in tithiOccurrences) {
            val t = o.index + 1
            fun add(how: Observe, ta: String, en: String, tag: String) {
                val d = pickDay(o, how)
                if (inRange(d)) out += CalendarEvent(d.toString(), EventKind.VIRATHAM, Religion.HINDU, ta, en, tag = tag)
            }
            when (t) {
                30 -> add(Observe.SUNRISE, "அமாவாசை", "Amavasai", EventTags.AMAVASAI)
                15 -> add(Observe.SUNRISE, "பௌர்ணமி", "Pournami", EventTags.POURNAMI)
                11 -> add(Observe.SUNRISE, "ஏகாதசி (வளர்பிறை)", "Ekadasi (Valarpirai)", EventTags.EKADASI)
                26 -> add(Observe.SUNRISE, "ஏகாதசி (தேய்பிறை)", "Ekadasi (Theipirai)", EventTags.EKADASI)
                13 -> add(Observe.SUNSET, "பிரதோஷம் (வளர்பிறை)", "Pradosham (Valarpirai)", EventTags.PRADOSHAM)
                28 -> add(Observe.SUNSET, "பிரதோஷம் (தேய்பிறை)", "Pradosham (Theipirai)", EventTags.PRADOSHAM)
                6 -> add(Observe.SUNRISE, "சஷ்டி விரதம்", "Sasti Viratham", EventTags.SASTI)
                19 -> add(Observe.MOONRISE, "சங்கடஹர சதுர்த்தி", "Sankatahara Chathurthi", EventTags.SANKATAHARA)
                29 -> add(Observe.NISHITA, "மாத சிவராத்திரி", "Masa Sivarathiri", EventTags.SIVARATHIRI)
            }
        }
        for (o in nakshatraOccurrences) {
            if (o.index == Nakshatra.KARTHIGAI.ordinal) {
                val d = pickDay(o, Observe.SUNRISE)
                if (inRange(d)) out += CalendarEvent(d.toString(), EventKind.VIRATHAM, Religion.HINDU, "கிருத்திகை விரதம்", "Karthigai Viratham", tag = EventTags.KARTHIGAI)
            }
        }
        return out
    }

    // ---------------- festivals ----------------

    data class Festival(val key: String, val date: LocalDate, val ta: String, val en: String)

    private fun lunarTithi(key: String, ta: String, en: String, masa: LunarMonthName, tithi: Int, how: Observe): List<Festival> =
        tithiOccurrences.filter { it.index + 1 == tithi }.mapNotNull { o ->
            val lm = engine.lunarMonthAt(o.startJd + 0.01)
            if (lm.name != masa || lm.adhika) return@mapNotNull null
            val d = pickDay(o, how)
            if (inRange(d)) Festival(key, d, ta, en) else null
        }

    private fun solarTithi(key: String, ta: String, en: String, month: TamilMonth, tithi: Int, how: Observe): List<Festival> =
        tithiOccurrences.filter { it.index + 1 == tithi }.mapNotNull { o ->
            val d = pickDay(o, how)
            if (inRange(d) && engine.tamilDate(d).month == month) Festival(key, d, ta, en) else null
        }

    /**
     * A natchathiram inside a solar month. When the month holds the star twice, the first one
     * is skipped if it falls in the first two days of the month (it belongs to the old cycle).
     */
    private fun solarStar(key: String, ta: String, en: String, month: TamilMonth, star: Nakshatra, how: Observe): List<Festival> {
        val hits = nakshatraOccurrences.filter { it.index == star.ordinal }.mapNotNull { o ->
            val d = pickDay(o, how)
            val td = engine.tamilDate(d)
            if (inRange(d) && td.month == month) Triple(d, td.monthStart, td.day) else null
        }
        return hits.groupBy { it.second }.values.map { inMonth ->
            val chosen = if (inMonth.size > 1 && inMonth.first().third <= 2) inMonth[1] else inMonth.first()
            Festival(key, chosen.first, ta, en)
        }
    }

    private fun solarDay(key: String, ta: String, en: String, month: TamilMonth, day: Int): List<Festival> {
        val out = ArrayList<Festival>()
        var d = from
        while (!d.isAfter(to)) {
            val td = engine.tamilDate(d)
            if (td.month == month && td.day == day) out += Festival(key, d, ta, en)
            d = d.plusDays(1)
        }
        return out
    }

    fun festivals(): List<Festival> {
        val f = ArrayList<Festival>()
        f += solarDay("tamil_new_year", "தமிழ்ப் புத்தாண்டு", "Tamil New Year", TamilMonth.CHITHIRAI, 1)
        f += solarDay("pongal", "தைப் பொங்கல்", "Thai Pongal", TamilMonth.THAI, 1)
        f += solarDay("thiruvalluvar", "திருவள்ளுவர் தினம் / மாட்டுப் பொங்கல்", "Thiruvalluvar Day / Mattu Pongal", TamilMonth.THAI, 2)
        f += solarDay("uzhavar", "உழவர் திருநாள் / காணும் பொங்கல்", "Uzhavar Thirunal / Kaanum Pongal", TamilMonth.THAI, 3)
        f += solarDay("aadi_perukku", "ஆடிப் பெருக்கு", "Aadi Perukku", TamilMonth.AADI, 18)
        f += solarDay("karadaiyan_nombu", "காரடையான் நோன்பு", "Karadaiyan Nombu", TamilMonth.PANGUNI, 1)
        f += lunarTithi("ugadi", "தெலுங்கு வருடப் பிறப்பு (யுகாதி)", "Telugu New Year (Ugadi)", LunarMonthName.CHAITRA, 1, Observe.SUNRISE)
        f += lunarTithi("rama_navami", "ஸ்ரீ ராம நவமி", "Sri Rama Navami", LunarMonthName.CHAITRA, 9, Observe.MIDDAY)
        f += lunarTithi("mahaveer", "மகாவீர் ஜெயந்தி", "Mahaveer Jayanthi", LunarMonthName.CHAITRA, 13, Observe.SUNRISE)
        f += lunarTithi("akshaya_tritiya", "அட்சய திருதியை", "Akshaya Tritiya", LunarMonthName.VAISAKHA, 3, Observe.SUNRISE)
        f += lunarTithi("guru_purnima", "குரு பூர்ணிமா", "Guru Purnima", LunarMonthName.ASHADHA, 15, Observe.SUNRISE)
        f += lunarTithi("avani_avittam", "ஆவணி அவிட்டம் (உபாகர்மா)", "Avani Avittam (Upakarma)", LunarMonthName.SHRAVANA, 15, Observe.SUNRISE)
        f += lunarTithi("krishna_jayanthi", "கிருஷ்ண ஜெயந்தி", "Krishna Jayanthi", LunarMonthName.SHRAVANA, 23, Observe.NISHITA)
        f += lunarTithi("vinayagar", "விநாயகர் சதுர்த்தி", "Vinayagar Chathurthi", LunarMonthName.BHADRAPADA, 4, Observe.MIDDAY)
        f += lunarTithi("mahalaya_amavasai", "மகாளய அமாவாசை", "Mahalaya Amavasai", LunarMonthName.BHADRAPADA, 30, Observe.SUNRISE)
        f += lunarTithi("navarathri", "நவராத்திரி ஆரம்பம்", "Navarathri Begins", LunarMonthName.ASHVINA, 1, Observe.SUNRISE)
        val vijayadasami = lunarTithi("vijayadasami", "விஜயதசமி", "Vijayadasami", LunarMonthName.ASHVINA, 10, Observe.APARAHNA)
        f += vijayadasami
        // Tamil Nadu keeps Ayutha Pooja (Mahanavami) on the day before Vijayadasami.
        f += vijayadasami.map { Festival("ayutha_pooja", it.date.minusDays(1), "ஆயுத பூஜை / சரஸ்வதி பூஜை", "Ayutha Pooja / Saraswathi Pooja") }
        f += lunarTithi("deepavali", "தீபாவளி", "Deepavali", LunarMonthName.ASHVINA, 29, Observe.ARUNODAYA)
        f += lunarTithi("kanda_sashti", "கந்த சஷ்டி (சூரசம்ஹாரம்)", "Kanda Sashti (Soorasamharam)", LunarMonthName.KARTIKA, 6, Observe.SUNRISE)
        f += lunarTithi("ratha_saptami", "ரத சப்தமி", "Ratha Saptami", LunarMonthName.MAGHA, 7, Observe.SUNRISE)
        f += lunarTithi("maha_sivarathiri", "மகா சிவராத்திரி", "Maha Sivarathiri", LunarMonthName.MAGHA, 29, Observe.NISHITA)
        f += solarTithi("chithra_pournami", "சித்ரா பௌர்ணமி", "Chithra Pournami", TamilMonth.CHITHIRAI, 15, Observe.SUNRISE)
        f += solarTithi("aadi_amavasai", "ஆடி அமாவாசை", "Aadi Amavasai", TamilMonth.AADI, 30, Observe.SUNRISE)
        f += solarTithi("thai_amavasai", "தை அமாவாசை", "Thai Amavasai", TamilMonth.THAI, 30, Observe.SUNRISE)
        f += solarTithi("vaikunta_ekadasi", "வைகுண்ட ஏகாதசி", "Vaikunta Ekadasi", TamilMonth.MARGAZHI, 11, Observe.SUNRISE)
        f += solarTithi("hanuman_jayanthi", "அனுமன் ஜெயந்தி", "Hanuman Jayanthi", TamilMonth.MARGAZHI, 30, Observe.SUNRISE)
        f += solarStar("thaipoosam", "தைப்பூசம்", "Thai Poosam", TamilMonth.THAI, Nakshatra.POOSAM, Observe.MIDDAY)
        f += solarStar("maasi_magam", "மாசி மகம்", "Maasi Magam", TamilMonth.MAASI, Nakshatra.MAGAM, Observe.MIDDAY)
        f += solarStar("panguni_uthiram", "பங்குனி உத்திரம்", "Panguni Uthiram", TamilMonth.PANGUNI, Nakshatra.UTHIRAM, Observe.MIDDAY)
        f += solarStar("vaikasi_visakam", "வைகாசி விசாகம்", "Vaikasi Visakam", TamilMonth.VAIKASI, Nakshatra.VISAKAM, Observe.MIDDAY)
        f += solarStar("aadi_pooram", "ஆடிப் பூரம்", "Aadi Pooram", TamilMonth.AADI, Nakshatra.POORAM, Observe.MIDDAY)
        f += solarStar("karthigai_deepam", "கார்த்திகை தீபம்", "Karthigai Deepam", TamilMonth.KARTHIGAI, Nakshatra.KARTHIGAI, Observe.SUNSET)
        f += solarStar("arudra_darisanam", "ஆருத்ரா தரிசனம்", "Arudra Darisanam", TamilMonth.MARGAZHI, Nakshatra.THIRUVATHIRAI, Observe.SUNRISE)
        f += solarStar("onam", "ஓணம்", "Onam (Thiruvonam)", TamilMonth.AAVANI, Nakshatra.THIRUVONAM, Observe.SUNRISE)
        f += varalakshmi()
        // Bhogi is the day before Thai 1 by the Tamil calendar.
        f += f.filter { it.key == "pongal" }.map { Festival("bhogi", it.date.minusDays(1), "போகிப் பண்டிகை", "Bhogi") }
        return f
    }

    /** Varalakshmi Viratham: the Friday just before the full moon of lunar Shravana. */
    private fun varalakshmi(): List<Festival> =
        tithiOccurrences.filter { it.index + 1 == 15 }.mapNotNull { o ->
            val lm = engine.lunarMonthAt(o.startJd - 1.0)
            if (lm.name != LunarMonthName.SHRAVANA || lm.adhika) return@mapNotNull null
            var d = pickDay(o, Observe.SUNRISE).minusDays(1)
            while (d.dayOfWeek != DayOfWeek.FRIDAY) d = d.minusDays(1)
            if (inRange(d)) Festival("varalakshmi", d, "வரலட்சுமி விரதம்", "Varalakshmi Viratham") else null
        }

    // ---------------- muhurtham and vasthu ----------------

    private val muhurthamStars = setOf(
        Nakshatra.ROHINI, Nakshatra.MIRUGASEERIDAM, Nakshatra.MAGAM, Nakshatra.UTHIRAM, Nakshatra.HASTHAM,
        Nakshatra.SWATHI, Nakshatra.ANUSHAM, Nakshatra.MOOLAM, Nakshatra.UTHIRADAM, Nakshatra.UTHIRATTATHI, Nakshatra.REVATHI
    )
    private val muhurthamTithis = setOf(2, 3, 5, 7, 10, 11, 13, 17, 18, 20, 22, 25)
    private val avoidMonths = setOf(TamilMonth.AADI, TamilMonth.PURATTASI, TamilMonth.MARGAZHI)
    private val avoidDays = setOf(TamilWeekday.TUESDAY, TamilWeekday.SATURDAY)

    /**
     * Rule-based Subha Muhurtham days. Classical vivaha checks only: good tithi, good
     * natchathiram, weekday and karanam at sunrise, outside Aadi, Purattasi and Margazhi.
     * A family astrologer still checks lagnam and individual charts.
     */
    fun muhurthamDays(): List<CalendarEvent> {
        val out = ArrayList<CalendarEvent>()
        var d = from
        while (!d.isAfter(to)) {
            val sr = engine.sunriseJd(d)
            val tithi = engine.tithiAt(sr)
            val ok = engine.tamilDate(d).month !in avoidMonths &&
                TamilWeekday.of(d) !in avoidDays &&
                tithi.number in muhurthamTithis &&
                engine.nakshatraAt(sr) in muhurthamStars &&
                engine.karanamAt(sr) != Karanam.VISHTI
            if (ok) {
                val valar = tithi.number <= 15
                out += CalendarEvent(
                    d.toString(), EventKind.MUHURTHAM, Religion.HINDU,
                    if (valar) "சுப முகூர்த்தம் (வளர்பிறை)" else "சுப முகூர்த்தம் (தேய்பிறை)",
                    if (valar) "Subha Muhurtham (Valarpirai)" else "Subha Muhurtham (Theipirai)",
                    tag = if (valar) EventTags.VALARPIRAI else EventTags.THEIPIRAI,
                    note = "Rule-based. Confirm lagnam timing with your astrologer.",
                )
            }
            d = d.plusDays(1)
        }
        return out
    }

    private val vasthuDays = listOf(
        TamilMonth.CHITHIRAI to 10, TamilMonth.VAIKASI to 21, TamilMonth.AADI to 11, TamilMonth.AAVANI to 6,
        TamilMonth.AIPPASI to 11, TamilMonth.KARTHIGAI to 8, TamilMonth.THAI to 12, TamilMonth.MAASI to 22,
    )

    fun vasthuDays(): List<CalendarEvent> {
        val out = ArrayList<CalendarEvent>()
        var d = from
        while (!d.isAfter(to)) {
            val td = engine.tamilDate(d)
            if (vasthuDays.any { it.first == td.month && it.second == td.day }) {
                out += CalendarEvent(
                    d.toString(), EventKind.VASTHU, Religion.HINDU, "வாஸ்து நாள்", "Vasthu Naal",
                    note = "Vasthu pooja window is about 1.5 hours in the morning; check the time in your panchangam.",
                )
            }
            d = d.plusDays(1)
        }
        return out
    }
}
