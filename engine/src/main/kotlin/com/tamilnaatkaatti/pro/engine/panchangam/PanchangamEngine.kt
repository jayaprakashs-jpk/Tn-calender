package com.tamilnaatkaatti.pro.engine.panchangam

import com.tamilnaatkaatti.pro.engine.astro.AngleSolver
import com.tamilnaatkaatti.pro.engine.astro.AstroMath
import com.tamilnaatkaatti.pro.engine.astro.Ephemeris
import com.tamilnaatkaatti.pro.engine.astro.RiseSet
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

/**
 * Offline panchangam for one place. Thread safe. Sunrise and sunset are cached per date.
 *
 * Conventions:
 *  - The panchangam day runs from sunrise to the next sunrise.
 *  - Tamil solar month: if the sankranti happens before sunset, that day is day 1,
 *    otherwise the next day is day 1 (Thirukanitha / Drik rule).
 *  - Lunar months are amanta (new moon to new moon), named from the Sun's rasi at the new moon.
 */
class PanchangamEngine(val location: GeoLocation) {
    private val zone = location.zoneId
    private val sunriseCache = ConcurrentHashMap<LocalDate, Double>()
    private val sunsetCache = ConcurrentHashMap<LocalDate, Double>()

    // ---------- time conversion ----------

    fun jdOf(t: ZonedDateTime): Double = AstroMath.jdFromInstant(t.toInstant())
    fun timeOf(jd: Double): ZonedDateTime = AstroMath.instantFromJd(jd).atZone(zone)
    fun dateOf(jd: Double): LocalDate = timeOf(jd).toLocalDate()
    private fun midnightJd(date: LocalDate): Double = jdOf(date.atStartOfDay(zone))

    // ---------- sun and moon events ----------

    private fun sunAltFn(jd: Double) = RiseSet.sunAltitude(jd, location.latitude, location.longitude) - RiseSet.SUN_ALTITUDE
    private fun moonAltFn(jd: Double) = RiseSet.moonAltitudeMinusTarget(jd, location.latitude, location.longitude)

    fun sunriseJd(date: LocalDate): Double = sunriseCache.getOrPut(date) {
        val m = midnightJd(date)
        RiseSet.findCrossing(::sunAltFn, m, m + 0.6, rising = true) ?: (m + 0.25)
    }

    fun sunsetJd(date: LocalDate): Double = sunsetCache.getOrPut(date) {
        val m = midnightJd(date)
        RiseSet.findCrossing(::sunAltFn, m + 0.4, m + 1.0, rising = false) ?: (m + 0.75)
    }

    /** Moonrise during the civil date, or null if the Moon does not rise that day. */
    fun moonriseJd(date: LocalDate): Double? {
        val m = midnightJd(date)
        return RiseSet.findCrossing(::moonAltFn, m, m + 1.0, rising = true, stepDays = 1.0 / 48.0)
    }

    /** First moonrise after local noon of [date] (used for Sankatahara Chathurthi). */
    fun eveningMoonriseJd(date: LocalDate): Double? {
        val m = midnightJd(date)
        return RiseSet.findCrossing(::moonAltFn, m + 0.5, m + 1.5, rising = true, stepDays = 1.0 / 48.0)
    }

    fun sunrise(date: LocalDate): ZonedDateTime = timeOf(sunriseJd(date))
    fun sunset(date: LocalDate): ZonedDateTime = timeOf(sunsetJd(date))

    // ---------- instantaneous elements ----------

    fun tithiAt(jd: Double): Tithi = Tithi(floor(Ephemeris.elongation(jd) / 12.0).toInt().coerceIn(0, 29) + 1)
    fun nakshatraAt(jd: Double): Nakshatra = Nakshatra.entries[floor(Ephemeris.moonSidereal(jd) / NAK).toInt().coerceIn(0, 26)]
    fun yogamAt(jd: Double): Yogam = Yogam.entries[floor(Ephemeris.yogaAngle(jd) / NAK).toInt().coerceIn(0, 26)]
    fun karanamAt(jd: Double): Karanam = Karanam.fromHalfTithi(floor(Ephemeris.elongation(jd) / 6.0).toInt().coerceIn(0, 59))
    fun moonRasiAt(jd: Double): Rasi = Rasi.entries[floor(Ephemeris.moonSidereal(jd) / 30.0).toInt().coerceIn(0, 11)]
    fun sunRasiAt(jd: Double): Rasi = Rasi.entries[floor(Ephemeris.sunSidereal(jd) / 30.0).toInt().coerceIn(0, 11)]

    /** Start and end Julian days of the tithi running at [jd]. */
    fun tithiBounds(jd: Double): Pair<Double, Double> {
        val (_, s, e) = AngleSolver.segmentAround(Ephemeris::elongation, jd, 12.0, ELONG_RATE)
        return s to e
    }

    /** Start and end Julian days of the natchathiram running at [jd]. */
    fun nakshatraBounds(jd: Double): Pair<Double, Double> {
        val (_, s, e) = AngleSolver.segmentAround(Ephemeris::moonSidereal, jd, NAK, MOON_RATE)
        return s to e
    }

    // ---------- calendars ----------

    fun tamilDate(date: LocalDate): TamilDate {
        val ss = sunsetJd(date)
        val sid = Ephemeris.sunSidereal(ss)
        val rasi = floor(sid / 30.0).toInt().coerceIn(0, 11)
        val sankranti = sankrantiJd(rasi, ss)
        val sDate = dateOf(sankranti)
        val dayOne = if (sankranti < sunsetJd(sDate)) sDate else sDate.plusDays(1)
        val day = ChronoUnit.DAYS.between(dayOne, date).toInt() + 1
        val month = TamilMonth.entries[rasi]
        val startYear = if (month.ordinal >= TamilMonth.MARGAZHI.ordinal && date.monthValue <= 4) date.year - 1 else date.year
        return TamilDate(Math.floorMod(startYear - 1987, 60), month, day, dayOne)
    }

    /** Moment the sidereal Sun entered [rasi], searching back from [beforeJd]. */
    private fun sankrantiJd(rasi: Int, beforeJd: Double): Double {
        val sid = Ephemeris.sunSidereal(beforeJd)
        val target = rasi * 30.0
        val back = AstroMath.norm360(sid - target)
        return AngleSolver.crossing(Ephemeris::sunSidereal, beforeJd - back / SUN_RATE, target)
    }

    fun lunarMonthAt(jd: Double): LunarMonth {
        val e = Ephemeris.elongation(jd)
        val prevNew = AngleSolver.crossing(Ephemeris::elongation, jd - e / ELONG_RATE, 0.0)
        val nextNew = AngleSolver.crossing(Ephemeris::elongation, prevNew + 29.53, 0.0)
        val r1 = floor(Ephemeris.sunSidereal(prevNew) / 30.0).toInt()
        val r2 = floor(Ephemeris.sunSidereal(nextNew) / 30.0).toInt()
        return LunarMonth(LunarMonthName.entries[(r1 + 1) % 12], adhika = r1 == r2)
    }

    // ---------- the full day ----------

    fun summary(date: LocalDate): DaySummary {
        val sr = sunriseJd(date)
        return DaySummary(date, TamilWeekday.of(date), tamilDate(date), tithiAt(sr), nakshatraAt(sr))
    }

    fun day(date: LocalDate, mode: KalamMode = KalamMode.TRADITIONAL): DayPanchangam {
        val sr = sunriseJd(date)
        val ss = sunsetJd(date)
        val nsr = sunriseJd(date.plusDays(1))
        val weekday = TamilWeekday.of(date)
        val w = weekday.ordinal

        val tithis = spans(Ephemeris::elongation, 12.0, ELONG_RATE, sr, nsr) { Tithi(it + 1) }
        val nakshatras = spans(Ephemeris::moonSidereal, NAK, MOON_RATE, sr, nsr) { Nakshatra.entries[it] }
        val yogams = spans(Ephemeris::yogaAngle, NAK, YOGA_RATE, sr, nsr) { Yogam.entries[it] }
        val karanams = spans(Ephemeris::elongation, 6.0, ELONG_RATE, sr, nsr) { Karanam.fromHalfTithi(it) }
        val moonRasis = spans(Ephemeris::moonSidereal, 30.0, MOON_RATE, sr, nsr) { Rasi.entries[it] }

        val daySlots = slots(date, sr, ss, night = false, mode = mode)
        val nightSlots = slots(date, ss, nsr, night = true, mode = mode)

        val rahuIdx = WeekdayRules.RAHU_PART[w] - 1
        val yamaIdx = WeekdayRules.YAMAGANDAM_PART[w] - 1
        val kuligaiIdx = WeekdayRules.KULIGAI_PART[w] - 1

        val gowriDay = daySlots.mapIndexed { i, s -> GowriSlot(WeekdayRules.GOWRI_DAY[w][i], s) }
        val gowriNight = nightSlots.mapIndexed { i, s -> GowriSlot(WeekdayRules.GOWRI_NIGHT[w][i], s) }

        // Nalla Neram: good Gowri slots that are not Rahu Kalam or Yamagandam.
        val nallaIdx = (0 until 8).filter { i -> gowriDay[i].type.isGood && i != rahuIdx && i != yamaIdx }
        val morning = merge(nallaIdx.filter { it < 4 }.map { daySlots[it] })
        val evening = merge(nallaIdx.filter { it >= 4 }.map { daySlots[it] })

        val tamil = tamilDate(date)
        val sankranti = if (tamil.day == 1) timeOf(sankrantiJd(tamil.month.ordinal, ss)) else null
        val nakAtSunrise = nakshatras.first().value

        val chandrashtamam = moonRasis.map { rasiSpan ->
            val natal = WeekdayRules.chandrashtamamRasi(rasiSpan.value)
            ChandrashtamamInfo(natal, WeekdayRules.nakshatrasIn(natal), rasiSpan.value, rasiSpan.span)
        }

        val soolamRule = WeekdayRules.SOOLAM[w]
        val moonrise = moonriseJd(date)?.let(::timeOf)

        return DayPanchangam(
            date = date,
            location = location,
            kalamMode = mode,
            weekday = weekday,
            tamilDate = tamil,
            lunarMonth = lunarMonthAt(sr),
            sunrise = timeOf(sr),
            sunset = timeOf(ss),
            nextSunrise = timeOf(nsr),
            moonrise = moonrise,
            sankranti = sankranti,
            tithis = tithis,
            nakshatras = nakshatras,
            yogams = yogams,
            karanams = karanams,
            moonRasis = moonRasis,
            sunRasi = sunRasiAt(sr),
            chandrashtamam = chandrashtamam,
            nokkuNaal = WeekdayRules.nokkuNaal(nakAtSunrise),
            rahuKalam = daySlots[rahuIdx],
            yamagandam = daySlots[yamaIdx],
            kuligai = daySlots[kuligaiIdx],
            gowriDay = gowriDay,
            gowriNight = gowriNight,
            nallaNeramMorning = morning,
            nallaNeramEvening = evening,
            gowriNallaNeram = gowriDay.filter { it.type.isGood },
            soolam = Soolam(soolamRule.direction, soolamRule.parigaram),
            ayanamsaDeg = Ephemeris.ayanamsa(sr),
        )
    }

    /** Elements whose time range touches [fromJd, toJd). */
    private fun <T> spans(fn: (Double) -> Double, seg: Double, rate: Double, fromJd: Double, toJd: Double, map: (Int) -> T): List<Timed<T>> {
        val out = ArrayList<Timed<T>>(4)
        var jd = fromJd
        var previousEnd: ZonedDateTime? = null
        while (out.size < 6) {
            val (idx, s, e) = AngleSolver.segmentAround(fn, jd, seg, rate)
            val end = timeOf(e)
            // Reuse the boundary already solved so neighbouring elements share it exactly.
            out += Timed(map(idx), previousEnd ?: timeOf(s), end)
            previousEnd = end
            if (e >= toJd) break
            jd = e + 1e-5
        }
        return out
    }

    /** Eight equal parts of daytime (or night time). */
    private fun slots(date: LocalDate, fromJd: Double, toJd: Double, night: Boolean, mode: KalamMode): List<TimeSpan> {
        val start: ZonedDateTime
        val length: Duration
        when (mode) {
            KalamMode.TRADITIONAL -> {
                start = date.atTime(if (night) LocalTime.of(18, 0) else LocalTime.of(6, 0)).atZone(zone)
                length = Duration.ofMinutes(90)
            }
            KalamMode.SUNRISE_BASED -> {
                start = timeOf(fromJd)
                length = Duration.ofMillis(((toJd - fromJd) * 86_400_000.0 / 8.0).toLong())
            }
        }
        return (0 until 8).map { i -> TimeSpan(start.plus(length.multipliedBy(i.toLong())), start.plus(length.multipliedBy(i + 1L))) }
    }

    private fun merge(spans: List<TimeSpan>): List<TimeSpan> {
        val out = ArrayList<TimeSpan>()
        for (s in spans.sortedBy { it.start }) {
            val last = out.lastOrNull()
            if (last != null && !last.end.isBefore(s.start)) out[out.size - 1] = TimeSpan(last.start, maxOf(last.end, s.end))
            else out += s
        }
        return out
    }

    companion object {
        const val NAK = 360.0 / 27.0
        const val ELONG_RATE = 12.19
        const val MOON_RATE = 13.18
        const val YOGA_RATE = 14.17
        const val SUN_RATE = 0.9856
    }
}
