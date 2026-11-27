package com.tamilnaatkaatti.pro.engine.calendar

import com.tamilnaatkaatti.pro.engine.panchangam.Bilingual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth

@Serializable
enum class EventKind {
    @SerialName("GOVT_HOLIDAY") GOVT_HOLIDAY,
    @SerialName("FESTIVAL") FESTIVAL,
    @SerialName("VIRATHAM") VIRATHAM,
    @SerialName("MUHURTHAM") MUHURTHAM,
    @SerialName("VASTHU") VASTHU,
}

@Serializable
enum class Religion { HINDU, MUSLIM, CHRISTIAN, JAIN, NATIONAL, OTHER }

/** Viratham and festival tags the UI uses for icons and filters. */
object EventTags {
    const val AMAVASAI = "AMAVASAI"
    const val POURNAMI = "POURNAMI"
    const val EKADASI = "EKADASI"
    const val PRADOSHAM = "PRADOSHAM"
    const val SASTI = "SASTI"
    const val SANKATAHARA = "SANKATAHARA_CHATHURTHI"
    const val KARTHIGAI = "KARTHIGAI"
    const val SIVARATHIRI = "SIVARATHIRI"
    const val VALARPIRAI = "VALARPIRAI"
    const val THEIPIRAI = "THEIPIRAI"
}

@Serializable
data class CalendarEvent(
    /** ISO date, yyyy-MM-dd. */
    val date: String,
    val kind: EventKind,
    val religion: Religion = Religion.HINDU,
    override val ta: String,
    override val en: String,
    /** True when government offices are closed. */
    val holiday: Boolean = false,
    /** True when the date depends on moon sighting or is not yet confirmed by a G.O. */
    val tentative: Boolean = false,
    val tag: String? = null,
    val note: String? = null,
) : Bilingual {
    val localDate: LocalDate get() = LocalDate.parse(date)
}

@Serializable
data class HolidayFile(
    val version: Int = 1,
    val notes: List<String> = emptyList(),
    val events: List<CalendarEvent> = emptyList(),
)

/** Read-only lookup built from the asset file. */
class HolidayIndex(val file: HolidayFile) {
    private val byDate: Map<LocalDate, List<CalendarEvent>> =
        file.events.groupBy { it.localDate }.mapValues { (_, v) -> v.sortedWith(PRIORITY) }

    fun on(date: LocalDate): List<CalendarEvent> = byDate[date].orEmpty()

    fun inMonth(month: YearMonth): List<CalendarEvent> =
        file.events.filter { YearMonth.from(it.localDate) == month }.sortedWith(compareBy<CalendarEvent> { it.date }.then(PRIORITY))

    fun isHoliday(date: LocalDate): Boolean = on(date).any { it.holiday }

    val size: Int get() = file.events.size

    companion object {
        val PRIORITY: Comparator<CalendarEvent> = compareBy<CalendarEvent> { if (it.holiday) 0 else 1 }.thenBy { it.kind.ordinal }
    }
}

object HolidayCatalog {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
        explicitNulls = false
    }

    fun parse(text: String): HolidayIndex = HolidayIndex(json.decodeFromString(HolidayFile.serializer(), text))

    /** One event per line, so the file stays easy to edit by hand. */
    fun encode(file: HolidayFile): String = buildString {
        append("{\n")
        append("  \"version\": ").append(file.version).append(",\n")
        append("  \"notes\": [\n")
        file.notes.forEachIndexed { i, n ->
            append("    ").append(json.encodeToString(String.serializer(), n))
            append(if (i < file.notes.size - 1) ",\n" else "\n")
        }
        append("  ],\n")
        append("  \"events\": [\n")
        val sorted = file.events.sortedWith(compareBy<CalendarEvent> { it.date }.then(HolidayIndex.PRIORITY))
        sorted.forEachIndexed { i, e ->
            append("    ").append(json.encodeToString(CalendarEvent.serializer(), e))
            append(if (i < sorted.size - 1) ",\n" else "\n")
        }
        append("  ]\n")
        append("}\n")
    }
}
