package com.tamilnaatkaatti.pro.ui.astro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tamilnaatkaatti.pro.data.repo.CalendarRange
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.engine.astrology.AstroGuide
import com.tamilnaatkaatti.pro.engine.astrology.DailyPalan
import com.tamilnaatkaatti.pro.engine.astrology.Gochara
import com.tamilnaatkaatti.pro.engine.astrology.Graha
import com.tamilnaatkaatti.pro.engine.astrology.HouseText
import com.tamilnaatkaatti.pro.engine.astrology.Ingress
import com.tamilnaatkaatti.pro.engine.astrology.MonthlyPalan
import com.tamilnaatkaatti.pro.engine.astrology.PoruthamCalculator
import com.tamilnaatkaatti.pro.engine.astrology.PoruthamReport
import com.tamilnaatkaatti.pro.engine.astrology.WeeklyPalan
import com.tamilnaatkaatti.pro.engine.astrology.YearlyPalan
import com.tamilnaatkaatti.pro.engine.panchangam.Nakshatra
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime

data class GuruPeyarchiItem(val ingress: Ingress, val time: ZonedDateTime, val results: List<Pair<Rasi, HouseText>>)

class AstroViewModel(private val container: AppContainer) : ViewModel() {
    private val astrology get() = container.astrologyRepository

    suspend fun daily(rasi: Rasi, date: LocalDate, locationId: String): Result<DailyPalan> =
        astrology.rasipalan(locationId).mapCatching { e -> withContext(Dispatchers.Default) { e.daily(rasi, date) } }

    suspend fun weekly(rasi: Rasi, anyDay: LocalDate, locationId: String): Result<WeeklyPalan> {
        val start = anyDay.minusDays((anyDay.dayOfWeek.value % 7).toLong())
        return astrology.rasipalan(locationId).mapCatching { e -> withContext(Dispatchers.Default) { e.weekly(rasi, start) } }
    }

    suspend fun monthly(rasi: Rasi, month: YearMonth, locationId: String): Result<MonthlyPalan> =
        astrology.rasipalan(locationId).mapCatching { e -> withContext(Dispatchers.Default) { e.monthly(rasi, month) } }

    suspend fun yearly(rasi: Rasi, year: Int, locationId: String): Result<YearlyPalan> =
        astrology.rasipalan(locationId).mapCatching { e -> withContext(Dispatchers.Default) { e.yearly(rasi, year) } }

    /** Every Jupiter rasi change in the calendar range, with the result for all 12 rasis. */
    suspend fun guruPeyarchi(locationId: String): Result<List<GuruPeyarchiItem>> {
        val rules = astrology.rules().getOrElse { return Result.failure(it) }
        return runCatching {
            withContext(Dispatchers.Default) {
                val engine = container.panchangamRepository.engineFor(locationId)
                val from = engine.sunriseJd(CalendarRange.FIRST)
                val to = engine.sunriseJd(CalendarRange.LAST)
                Gochara.ingresses(Graha.JUPITER, from, to).map { ing ->
                    GuruPeyarchiItem(
                        ingress = ing,
                        time = engine.timeOf(ing.jd),
                        results = Rasi.entries.map { r -> r to rules.text(Graha.JUPITER, Gochara.house(r, ing.to)) },
                    )
                }
            }
        }
    }

    fun porutham(girlStar: Nakshatra, girlRasi: Rasi, boyStar: Nakshatra, boyRasi: Rasi): PoruthamReport =
        PoruthamCalculator.calculate(girlStar, girlRasi, boyStar, boyRasi)

    suspend fun guide(): Result<AstroGuide> = astrology.guide()

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { AstroViewModel(container) }
        }
    }
}
