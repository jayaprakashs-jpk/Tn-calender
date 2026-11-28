package com.tamilnaatkaatti.pro.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.tamilnaatkaatti.pro.TamilNaatkaattiApp
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** Schedules the background reminders for the tools. All work survives reboots. */
object ToolScheduler {
    private const val EXPIRY_WORK = "expiry_check"
    private const val WATER_WORK = "water_reminder"
    private fun noteWork(id: Long) = "note_reminder_$id"

    /** Once a day, about 9 AM local time for the first run. */
    fun scheduleExpiryCheck(context: Context) {
        val now = java.time.ZonedDateTime.now()
        var first = now.toLocalDate().atTime(9, 0).atZone(now.zone)
        if (!first.isAfter(now)) first = first.plusDays(1)
        val delay = java.time.Duration.between(now, first).toMinutes()
        val request = PeriodicWorkRequestBuilder<ExpiryCheckWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(EXPIRY_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancelExpiryCheck(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(EXPIRY_WORK)

    /** Android runs periodic work at most every 15 minutes, so shorter intervals are raised to 15. */
    fun scheduleWater(context: Context, intervalMinutes: Int) {
        val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(intervalMinutes.coerceAtLeast(15).toLong(), TimeUnit.MINUTES)
            .setInitialDelay(intervalMinutes.coerceAtLeast(15).toLong(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WATER_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancelWater(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(WATER_WORK)

    fun scheduleNote(context: Context, noteId: Long, atMillis: Long) {
        val delay = atMillis - System.currentTimeMillis()
        if (delay <= 0) {
            cancelNote(context, noteId)
            return
        }
        val request = OneTimeWorkRequestBuilder<NoteReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(NoteReminderWorker.KEY_NOTE_ID to noteId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(noteWork(noteId), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelNote(context: Context, noteId: Long) = WorkManager.getInstance(context).cancelUniqueWork(noteWork(noteId))
}

class ExpiryCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as TamilNaatkaattiApp).container
        val settings = container.settingsRepository.settings.first()
        if (!settings.expiryAlerts) return Result.success()
        val today = LocalDate.now().toEpochDay()
        val due = container.database.expiryDao().dueForReminder(today)
        if (due.isEmpty()) return Result.success()
        val ta = settings.language == AppLanguage.TAMIL
        val lines = due.sortedBy { it.expiryEpochDay }.map { item ->
            val left = item.expiryEpochDay - today
            val status = when {
                left < 0 -> if (ta) "காலாவதியானது" else "expired"
                left == 0L -> if (ta) "இன்று காலாவதி" else "expires today"
                else -> if (ta) "$left நாளில் காலாவதி" else "expires in $left days"
            }
            "${item.name}: $status"
        }
        val title = if (ta) "காலாவதி நினைவூட்டல் (${due.size})" else "Expiry reminder (${due.size})"
        Notifier.post(applicationContext, Notifier.EXPIRY, 2001, title, lines.joinToString("\n"))
        return Result.success()
    }
}

class WaterReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as TamilNaatkaattiApp).container
        val s = container.settingsRepository.settings.first()
        if (!s.waterReminder) return Result.success()
        val hour = LocalTime.now().hour
        val inWindow = if (s.waterStartHour <= s.waterEndHour) hour in s.waterStartHour..s.waterEndHour
        else hour >= s.waterStartHour || hour <= s.waterEndHour
        if (!inWindow) return Result.success()
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val drunk = container.database.waterDao().totalBetween(start, System.currentTimeMillis())
        if (drunk >= s.waterGoalMl) return Result.success()
        val ta = s.language == AppLanguage.TAMIL
        val title = if (ta) "தண்ணீர் குடிக்கும் நேரம்" else "Time to drink water"
        val body = if (ta) "இன்று $drunk / ${s.waterGoalMl} மி.லி." else "Today $drunk of ${s.waterGoalMl} ml"
        Notifier.post(applicationContext, Notifier.WATER, 3001, title, body)
        return Result.success()
    }
}

class NoteReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(KEY_NOTE_ID, -1L)
        if (id < 0) return Result.success()
        val container = (applicationContext as TamilNaatkaattiApp).container
        val note = container.database.noteDao().get(id) ?: return Result.success()
        if (note.isDone) return Result.success()
        val body = note.body.ifBlank { LocalDate.ofEpochDay(note.epochDay).toString() }
        Notifier.post(applicationContext, Notifier.NOTES, (4000 + id % 100000).toInt(), note.title, body)
        return Result.success()
    }

    companion object {
        const val KEY_NOTE_ID = "note_id"
    }
}
