package com.tamilnaatkaatti.pro.engine.panchangam

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class GeoLocation(
    val id: String,
    override val ta: String,
    override val en: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: ZoneId,
) : Bilingual

object Locations {
    private val IST: ZoneId = ZoneId.of("Asia/Kolkata")

    val CHENNAI = GeoLocation("chennai", "சென்னை", "Chennai", 13.0827, 80.2707, IST)

    val ALL: List<GeoLocation> = listOf(
        CHENNAI,
        GeoLocation("coimbatore", "கோயம்புத்தூர்", "Coimbatore", 11.0168, 76.9558, IST),
        GeoLocation("madurai", "மதுரை", "Madurai", 9.9252, 78.1198, IST),
        GeoLocation("trichy", "திருச்சிராப்பள்ளி", "Tiruchirappalli", 10.7905, 78.7047, IST),
        GeoLocation("salem", "சேலம்", "Salem", 11.6643, 78.1460, IST),
        GeoLocation("tirunelveli", "திருநெல்வேலி", "Tirunelveli", 8.7139, 77.7567, IST),
        GeoLocation("thanjavur", "தஞ்சாவூர்", "Thanjavur", 10.7870, 79.1378, IST),
        GeoLocation("kumbakonam", "கும்பகோணம்", "Kumbakonam", 10.9617, 79.3881, IST),
        GeoLocation("vellore", "வேலூர்", "Vellore", 12.9165, 79.1325, IST),
        GeoLocation("erode", "ஈரோடு", "Erode", 11.3410, 77.7172, IST),
        GeoLocation("tiruppur", "திருப்பூர்", "Tiruppur", 11.1085, 77.3411, IST),
        GeoLocation("dindigul", "திண்டுக்கல்", "Dindigul", 10.3673, 77.9803, IST),
        GeoLocation("karur", "கரூர்", "Karur", 10.9601, 78.0766, IST),
        GeoLocation("thoothukudi", "தூத்துக்குடி", "Thoothukudi", 8.7642, 78.1348, IST),
        GeoLocation("nagercoil", "நாகர்கோவில்", "Nagercoil", 8.1833, 77.4119, IST),
        GeoLocation("kanyakumari", "கன்னியாகுமரி", "Kanyakumari", 8.0883, 77.5385, IST),
        GeoLocation("rameswaram", "ராமேஸ்வரம்", "Rameswaram", 9.2876, 79.3129, IST),
        GeoLocation("hosur", "ஓசூர்", "Hosur", 12.7409, 77.8253, IST),
        GeoLocation("ooty", "உதகமண்டலம்", "Ooty", 11.4102, 76.6950, IST),
        GeoLocation("tiruvannamalai", "திருவண்ணாமலை", "Tiruvannamalai", 12.2253, 79.0747, IST),
        GeoLocation("puducherry", "புதுச்சேரி", "Puducherry", 11.9416, 79.8083, IST),
        GeoLocation("bengaluru", "பெங்களூரு", "Bengaluru", 12.9716, 77.5946, IST),
        GeoLocation("colombo", "கொழும்பு", "Colombo", 6.9271, 79.8612, ZoneId.of("Asia/Colombo")),
        GeoLocation("jaffna", "யாழ்ப்பாணம்", "Jaffna", 9.6615, 80.0255, ZoneId.of("Asia/Colombo")),
        GeoLocation("singapore", "சிங்கப்பூர்", "Singapore", 1.3521, 103.8198, ZoneId.of("Asia/Singapore")),
        GeoLocation("kualalumpur", "கோலாலம்பூர்", "Kuala Lumpur", 3.1390, 101.6869, ZoneId.of("Asia/Kuala_Lumpur")),
    )

    fun byId(id: String?): GeoLocation = ALL.firstOrNull { it.id == id } ?: CHENNAI
}

/**
 * TRADITIONAL uses the fixed 6 AM to 6 PM clock that printed Tamil daily sheets use.
 * SUNRISE_BASED splits the real sunrise-to-sunset span into 8 parts (Drik style).
 */
enum class KalamMode { TRADITIONAL, SUNRISE_BASED }

data class TimeSpan(val start: ZonedDateTime, val end: ZonedDateTime) {
    fun overlaps(other: TimeSpan): Boolean = start < other.end && other.start < end
    operator fun contains(t: ZonedDateTime): Boolean = t >= start && t < end
}

/** A panchangam element together with the time it starts and ends. */
data class Timed<T>(val value: T, val start: ZonedDateTime, val end: ZonedDateTime) {
    val span: TimeSpan get() = TimeSpan(start, end)
}

data class TamilDate(
    val yearIndex: Int,
    val month: TamilMonth,
    val day: Int,
    val monthStart: LocalDate,
) {
    val yearName: Label get() = TamilYearNames.label(yearIndex)
}

data class LunarMonth(val name: LunarMonthName, val adhika: Boolean)

data class GowriSlot(val type: GowriType, val span: TimeSpan)

data class Soolam(val direction: Direction, val parigaram: Label)

data class ChandrashtamamInfo(val natalRasi: Rasi, val natalNakshatras: List<Nakshatra>, val moonRasi: Rasi, val span: TimeSpan)

data class DayPanchangam(
    val date: LocalDate,
    val location: GeoLocation,
    val kalamMode: KalamMode,
    val weekday: TamilWeekday,
    val tamilDate: TamilDate,
    val lunarMonth: LunarMonth,
    val sunrise: ZonedDateTime,
    val sunset: ZonedDateTime,
    val nextSunrise: ZonedDateTime,
    val moonrise: ZonedDateTime?,
    val sankranti: ZonedDateTime?,
    val tithis: List<Timed<Tithi>>,
    val nakshatras: List<Timed<Nakshatra>>,
    val yogams: List<Timed<Yogam>>,
    val karanams: List<Timed<Karanam>>,
    val moonRasis: List<Timed<Rasi>>,
    val sunRasi: Rasi,
    val chandrashtamam: List<ChandrashtamamInfo>,
    val nokkuNaal: NokkuNaal,
    val rahuKalam: TimeSpan,
    val yamagandam: TimeSpan,
    val kuligai: TimeSpan,
    val gowriDay: List<GowriSlot>,
    val gowriNight: List<GowriSlot>,
    val nallaNeramMorning: List<TimeSpan>,
    val nallaNeramEvening: List<TimeSpan>,
    val gowriNallaNeram: List<GowriSlot>,
    val soolam: Soolam,
    val ayanamsaDeg: Double,
) {
    val tithiAtSunrise: Tithi get() = tithis.first().value
    val nakshatraAtSunrise: Nakshatra get() = nakshatras.first().value
    val paksha: Paksha get() = tithiAtSunrise.paksha
}

/** Light version for month grids. */
data class DaySummary(
    val date: LocalDate,
    val weekday: TamilWeekday,
    val tamilDate: TamilDate,
    val tithi: Tithi,
    val nakshatra: Nakshatra,
)
