package com.tamilnaatkaatti.pro

import android.app.Application
import com.tamilnaatkaatti.pro.di.AppContainer
import com.tamilnaatkaatti.pro.notify.DailyNotifier
import com.tamilnaatkaatti.pro.notify.ToolScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TamilNaatkaattiApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DailyNotifier.ensureChannel(this)
        // If the user turned the morning notification on, make sure a run is queued.
        // KEEP leaves an already queued run alone.
        appScope.launch {
            val s = container.settingsRepository.settings.first()
            if (s.dailyNotification) {
                DailyNotifier.schedule(this@TamilNaatkaattiApp, s.notificationHour, s.notificationMinute, s.locationId, replace = false)
            }
            if (s.expiryAlerts) ToolScheduler.scheduleExpiryCheck(this@TamilNaatkaattiApp)
            if (s.waterReminder) ToolScheduler.scheduleWater(this@TamilNaatkaattiApp, s.waterIntervalMinutes)
        }
    }
}
