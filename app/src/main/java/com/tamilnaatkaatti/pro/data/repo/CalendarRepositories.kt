package com.tamilnaatkaatti.pro.data.repo

import android.content.Context
import android.util.Log
import android.util.LruCache
import com.tamilnaatkaatti.pro.engine.calendar.HolidayCatalog
import com.tamilnaatkaatti.pro.engine.calendar.HolidayFile
import com.tamilnaatkaatti.pro.engine.calendar.HolidayIndex
import com.tamilnaatkaatti.pro.engine.panchangam.DayPanchangam
import com.tamilnaatkaatti.pro.engine.panchangam.DaySummary
import com.tamilnaatkaatti.pro.engine.panchangam.KalamMode
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.engine.panchangam.PanchangamEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap

/** Wraps the offline engine with per-location instances and a small day cache. */
class PanchangamRepository {
    private val engines = ConcurrentHashMap<String, PanchangamEngine>()
    private val dayCache = LruCache<String, DayPanchangam>(48)
    private val monthCache = LruCache<String, List<DaySummary>>(12)

    fun engineFor(locationId: String): PanchangamEngine =
        engines.getOrPut(locationId) { PanchangamEngine(Locations.byId(locationId)) }

    suspend fun day(date: LocalDate, locationId: String, mode: KalamMode): DayPanchangam {
        val key = "$locationId|$mode|$date"
        dayCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            engineFor(locationId).day(date, mode).also { dayCache.put(key, it) }
        }
    }

    suspend fun month(month: YearMonth, locationId: String): List<DaySummary> {
        val key = "$locationId|$month"
        monthCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            val engine = engineFor(locationId)
            (1..month.lengthOfMonth()).map { engine.summary(month.atDay(it)) }.also { monthCache.put(key, it) }
        }
    }
}

/**
 * Loads assets/holidays_2026_2027.json once. A broken hand edit must never crash the
 * calendar, so a parse failure falls back to an empty index and keeps the error message.
 */
class HolidayRepository(private val context: Context) {
    private val mutex = Mutex()

    @Volatile
    private var cached: HolidayIndex? = null

    @Volatile
    var loadError: String? = null
        private set

    suspend fun index(): HolidayIndex {
        cached?.let { return it }
        return mutex.withLock {
            cached ?: withContext(Dispatchers.IO) {
                try {
                    val text = context.assets.open(FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
                    HolidayCatalog.parse(text)
                } catch (e: Exception) {
                    Log.e(TAG, "Could not read $FILE_NAME", e)
                    loadError = e.message ?: e.javaClass.simpleName
                    HolidayIndex(HolidayFile())
                }
            }.also { cached = it }
        }
    }

    companion object {
        const val FILE_NAME = "holidays_2026_2027.json"
        private const val TAG = "HolidayRepository"
    }
}

/** Dates the calendar screens cover. The engine itself works for any date. */
object CalendarRange {
    val FIRST: LocalDate = LocalDate.of(2026, 1, 1)
    val LAST: LocalDate = LocalDate.of(2027, 12, 31)
    val FIRST_MONTH: YearMonth = YearMonth.from(FIRST)

    val dayCount: Int = (LAST.toEpochDay() - FIRST.toEpochDay() + 1).toInt()
    val monthCount: Int = 24

    fun clamp(date: LocalDate): LocalDate = when {
        date.isBefore(FIRST) -> FIRST
        date.isAfter(LAST) -> LAST
        else -> date
    }

    fun dayIndex(date: LocalDate): Int = (clamp(date).toEpochDay() - FIRST.toEpochDay()).toInt()
    fun dateAt(index: Int): LocalDate = FIRST.plusDays(index.toLong())
    fun monthIndex(date: LocalDate): Int {
        val d = clamp(date)
        return (d.year - FIRST.year) * 12 + d.monthValue - 1
    }

    fun monthAt(index: Int): YearMonth = FIRST_MONTH.plusMonths(index.toLong())
}
