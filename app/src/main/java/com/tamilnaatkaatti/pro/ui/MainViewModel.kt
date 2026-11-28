package com.tamilnaatkaatti.pro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.data.prefs.AppSettings
import com.tamilnaatkaatti.pro.data.prefs.ThemeChoice
import com.tamilnaatkaatti.pro.data.repo.CalendarRange
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.engine.calendar.CalendarEvent
import com.tamilnaatkaatti.pro.engine.panchangam.DayPanchangam
import com.tamilnaatkaatti.pro.engine.panchangam.DaySummary
import com.tamilnaatkaatti.pro.engine.panchangam.KalamMode
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import com.tamilnaatkaatti.pro.notify.DailyNotifier
import com.tamilnaatkaatti.pro.data.db.NoteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class DayData(val panchangam: DayPanchangam, val events: List<CalendarEvent>)

data class MonthData(
    val month: YearMonth,
    val days: List<DaySummary>,
    val eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    val events: List<CalendarEvent>,
)

data class HolidayFileInfo(val eventCount: Int, val error: String?)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    /** Null until DataStore has been read once, so the first frame never flashes the wrong theme. */
    val settings: StateFlow<AppSettings?> = container.settingsRepository.settings
        .map<AppSettings, AppSettings?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _selectedDate = MutableStateFlow(CalendarRange.clamp(LocalDate.now()))
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _holidayInfo = MutableStateFlow(HolidayFileInfo(0, null))
    val holidayInfo: StateFlow<HolidayFileInfo> = _holidayInfo.asStateFlow()

    val isProUnlocked: Boolean get() = container.entitlementManager.isProUnlocked

    init {
        viewModelScope.launch {
            val index = container.holidayRepository.index()
            _holidayInfo.value = HolidayFileInfo(index.size, container.holidayRepository.loadError)
        }
    }

    fun today(): LocalDate {
        val zone = Locations.byId(settings.value?.locationId).zoneId
        return CalendarRange.clamp(LocalDate.now(zone))
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = CalendarRange.clamp(date)
    }

    fun goToToday() = selectDate(today())

    suspend fun loadDay(date: LocalDate, locationId: String, mode: KalamMode): DayData {
        val panchangam = container.panchangamRepository.day(date, locationId, mode)
        val events = container.holidayRepository.index().on(date)
        return DayData(panchangam, events)
    }

    suspend fun loadMonth(month: YearMonth, locationId: String): MonthData {
        val days = container.panchangamRepository.month(month, locationId)
        val index = container.holidayRepository.index()
        val events = index.inMonth(month)
        return MonthData(month, days, events.groupBy { it.localDate }, events)
    }

    fun notesFor(date: LocalDate): Flow<List<NoteEntity>> = container.database.noteDao().observeForDay(date.toEpochDay())

    fun noteDays(month: YearMonth): Flow<Set<LocalDate>> =
        container.database.noteDao().observeDaysWithNotes(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
            .map { days -> days.map { LocalDate.ofEpochDay(it) }.toSet() }

    fun setLanguage(value: AppLanguage) = viewModelScope.launch { container.settingsRepository.setLanguage(value) }
    fun setTheme(value: ThemeChoice) = viewModelScope.launch { container.settingsRepository.setTheme(value) }
    fun setLocation(id: String) = viewModelScope.launch {
        container.settingsRepository.setLocation(id)
        val s = settings.value
        if (s != null && s.dailyNotification) {
            DailyNotifier.schedule(container.appContext, s.notificationHour, s.notificationMinute, id, replace = true)
        }
    }
    fun setMyRasi(value: Rasi) = viewModelScope.launch { container.settingsRepository.setMyRasi(value) }

    fun setDailyNotification(enabled: Boolean, hour: Int, minute: Int) = viewModelScope.launch {
        container.settingsRepository.setDailyNotification(enabled, hour, minute)
        if (enabled) {
            DailyNotifier.ensureChannel(container.appContext)
            DailyNotifier.schedule(container.appContext, hour, minute, settings.value?.locationId ?: "chennai", replace = true)
        } else {
            DailyNotifier.cancel(container.appContext)
        }
    }

    /** Loads a day with the current settings, for the share card. */
    suspend fun dayForShare(date: LocalDate): DayData? {
        val s = settings.value ?: return null
        return loadDay(date, s.locationId, s.kalamMode)
    }
    fun setKalamMode(value: KalamMode) = viewModelScope.launch { container.settingsRepository.setKalamMode(value) }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(container) }
        }
    }
}
