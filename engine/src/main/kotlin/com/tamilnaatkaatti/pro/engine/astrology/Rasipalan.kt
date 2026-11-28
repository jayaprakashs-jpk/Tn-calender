package com.tamilnaatkaatti.pro.engine.astrology

import com.tamilnaatkaatti.pro.engine.panchangam.Bilingual
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime

/** Result text for a graha in one house from the natal rasi. score: 1 good, 0 mixed, -1 hard. */
@Serializable
data class HouseText(val house: Int, val score: Int, override val ta: String, override val en: String) : Bilingual

@Serializable
data class SummaryText(val score: Int, override val ta: String, override val en: String) : Bilingual

/** The editable rule file: assets/rasipalan_rules.json. */
@Serializable
data class RasipalanRules(
    val version: Int = 1,
    val notes: List<String> = emptyList(),
    val moon: List<HouseText>,
    val sun: List<HouseText>,
    val jupiter: List<HouseText>,
    val saturn: List<HouseText>,
    val rahu: List<HouseText>,
    val ketu: List<HouseText>,
    /** Overall line for a week, month or year, picked by the sign of the total score. */
    val summary: List<SummaryText>,
) {
    fun forGraha(g: Graha): List<HouseText> = when (g) {
        Graha.MOON -> moon
        Graha.SUN -> sun
        Graha.JUPITER -> jupiter
        Graha.SATURN -> saturn
        Graha.RAHU -> rahu
        Graha.KETU -> ketu
    }

    fun text(g: Graha, house: Int): HouseText = forGraha(g).first { it.house == house }

    fun summaryFor(total: Double): SummaryText {
        val sign = when {
            total > 0.25 -> 1
            total < -0.25 -> -1
            else -> 0
        }
        return summary.first { it.score == sign }
    }

    /** Problems that would break the app, listed in plain words. Empty means the file is fine. */
    fun validate(): List<String> {
        val problems = ArrayList<String>()
        Graha.entries.forEach { g ->
            val houses = forGraha(g).map { it.house }.sorted()
            if (houses != (1..12).toList()) problems += "${g.name.lowercase()} must have houses 1 to 12 exactly once, found $houses"
        }
        if (setOf(-1, 0, 1) != summary.map { it.score }.toSet()) problems += "summary must have scores -1, 0 and 1"
        return problems
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }
        fun parse(text: String): RasipalanRules = json.decodeFromString(serializer(), text)
    }
}

data class GrahaPosition(val graha: Graha, val rasi: Rasi, val house: Int, val text: HouseText, val from: ZonedDateTime, val to: ZonedDateTime)

data class DailyPalan(
    val natal: Rasi,
    val date: LocalDate,
    val moon: List<GrahaPosition>,
    val isChandrashtamam: Boolean,
) {
    /** The Moon's position at sunrise decides the day. */
    val main: GrahaPosition get() = moon.first()
}

data class DayScore(val date: LocalDate, val house: Int, val score: Int, val chandrashtamam: Boolean)

data class WeeklyPalan(val natal: Rasi, val start: LocalDate, val days: List<DayScore>, val summary: SummaryText) {
    val goodDays: List<LocalDate> get() = days.filter { it.score > 0 }.map { it.date }
    val cautionDays: List<LocalDate> get() = days.filter { it.score < 0 }.map { it.date }
}

data class MonthlyPalan(
    val natal: Rasi,
    val month: YearMonth,
    val sun: List<GrahaPosition>,
    val days: List<DayScore>,
    val summary: SummaryText,
) {
    val chandrashtamamDays: List<LocalDate> get() = days.filter { it.chandrashtamam }.map { it.date }
    val goodDayCount: Int get() = days.count { it.score > 0 }
}

/** Sade sati and related Saturn phases, worked out from the house Saturn is in. */
enum class SaniPhase(override val ta: String, override val en: String) : Bilingual {
    EZHARAI_FIRST("ஏழரைச் சனி (விரய சனி)", "Ezharai Sani, first phase"),
    EZHARAI_PEAK("ஏழரைச் சனி (ஜென்ம சனி)", "Ezharai Sani, peak (Janma Sani)"),
    EZHARAI_LAST("ஏழரைச் சனி (பாத சனி)", "Ezharai Sani, last phase"),
    ARDHASHTAMA("அர்த்தாஷ்டம சனி", "Ardhashtama Sani"),
    ASHTAMA("அஷ்டம சனி", "Ashtama Sani"),
    KANDAKA("கண்டச் சனி", "Kandaka Sani"),
    NONE("சனி தோஷம் இல்லை", "No major Sani phase");

    companion object {
        fun forHouse(house: Int): SaniPhase = when (house) {
            12 -> EZHARAI_FIRST
            1 -> EZHARAI_PEAK
            2 -> EZHARAI_LAST
            4 -> ARDHASHTAMA
            8 -> ASHTAMA
            7 -> KANDAKA
            else -> NONE
        }
    }
}

data class YearlyPalan(
    val natal: Rasi,
    val year: Int,
    val jupiter: List<GrahaPosition>,
    val saturn: List<GrahaPosition>,
    val rahu: List<GrahaPosition>,
    val ketu: List<GrahaPosition>,
    val summary: SummaryText,
) {
    val saniPhases: List<SaniPhase> get() = saturn.map { SaniPhase.forHouse(it.house) }.distinct()
}

/**
 * Gochara (transit) based rasipalan. Nothing here is random: each line comes from where a graha
 * actually is, counted from the user's birth rasi, mapped to the classical result for that house.
 */
class RasipalanEngine(private val engine: PanchangamEngine, private val rules: RasipalanRules) {

    private fun position(g: Graha, natal: Rasi, p: TransitPeriod): GrahaPosition {
        val house = Gochara.house(natal, p.rasi)
        return GrahaPosition(g, p.rasi, house, rules.text(g, house), engine.timeOf(p.startJd), engine.timeOf(p.endJd))
    }

    private fun positions(g: Graha, natal: Rasi, fromJd: Double, toJd: Double): List<GrahaPosition> =
        Gochara.periods(g, fromJd, toJd).map { position(g, natal, it) }

    fun daily(natal: Rasi, date: LocalDate): DailyPalan {
        val sr = engine.sunriseJd(date)
        val nsr = engine.sunriseJd(date.plusDays(1))
        val moon = positions(Graha.MOON, natal, sr, nsr)
        return DailyPalan(natal, date, moon, isChandrashtamam = moon.first().house == 8)
    }

    fun dayScore(natal: Rasi, date: LocalDate): DayScore {
        val house = Gochara.house(natal, Gochara.rasiOf(Graha.MOON, engine.sunriseJd(date)))
        return DayScore(date, house, rules.text(Graha.MOON, house).score, house == 8)
    }

    fun weekly(natal: Rasi, start: LocalDate): WeeklyPalan {
        val days = (0 until 7).map { dayScore(natal, start.plusDays(it.toLong())) }
        return WeeklyPalan(natal, start, days, rules.summaryFor(days.map { it.score }.average()))
    }

    fun monthly(natal: Rasi, month: YearMonth): MonthlyPalan {
        val from = engine.sunriseJd(month.atDay(1))
        val to = engine.sunriseJd(month.atEndOfMonth().plusDays(1))
        val sun = positions(Graha.SUN, natal, from, to)
        val days = (1..month.lengthOfMonth()).map { dayScore(natal, month.atDay(it)) }
        val sunScore = sun.map { it.text.score.toDouble() }.average()
        val total = 0.6 * sunScore + 0.4 * days.map { it.score }.average()
        return MonthlyPalan(natal, month, sun, days, rules.summaryFor(total))
    }

    fun yearly(natal: Rasi, year: Int): YearlyPalan {
        val from = engine.sunriseJd(LocalDate.of(year, 1, 1))
        val to = engine.sunriseJd(LocalDate.of(year + 1, 1, 1))
        val jupiter = positions(Graha.JUPITER, natal, from, to)
        val saturn = positions(Graha.SATURN, natal, from, to)
        val rahu = positions(Graha.RAHU, natal, from, to)
        val ketu = positions(Graha.KETU, natal, from, to)
        fun weighted(list: List<GrahaPosition>): Double {
            val span = list.sumOf { engine.jdOf(it.to) - engine.jdOf(it.from) }
            return list.sumOf { it.text.score * (engine.jdOf(it.to) - engine.jdOf(it.from)) } / span
        }
        val total = 0.4 * weighted(jupiter) + 0.35 * weighted(saturn) + 0.125 * weighted(rahu) + 0.125 * weighted(ketu)
        return YearlyPalan(natal, year, jupiter, saturn, rahu, ketu, rules.summaryFor(total))
    }

    /** Guru Peyarchi: every Jupiter rasi change in the range, with the result for [natal]. */
    fun guruPeyarchi(natal: Rasi, fromJd: Double, toJd: Double): List<Pair<Ingress, HouseText>> =
        Gochara.ingresses(Graha.JUPITER, fromJd, toJd).map { it to rules.text(Graha.JUPITER, Gochara.house(natal, it.to)) }
}
