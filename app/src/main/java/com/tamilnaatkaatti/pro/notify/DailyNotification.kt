package com.tamilnaatkaatti.pro.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tamilnaatkaatti.pro.R
import com.tamilnaatkaatti.pro.TamilNaatkaattiApp
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.engine.calendar.CalendarEvent
import com.tamilnaatkaatti.pro.engine.panchangam.DayPanchangam
import com.tamilnaatkaatti.pro.engine.panchangam.Locations
import com.tamilnaatkaatti.pro.ui.MainActivity
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.text
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Short text for one day, shared by the notification and the share message. */
object DayText {
    fun title(p: DayPanchangam, lang: AppLanguage): String =
        "${p.tamilDate.month.text(lang)} ${p.tamilDate.day} · ${p.weekday.text(lang)} · ${Fmt.longDate(p.date, lang)}"

    fun body(p: DayPanchangam, events: List<CalendarEvent>, lang: AppLanguage): String = buildString {
        append(S.thithi.text(lang)).append(": ").append(p.tithiAtSunrise.text(lang))
        append(" · ").append(S.natchathiram.text(lang)).append(": ").append(p.nakshatraAtSunrise.text(lang)).append('\n')
        val nalla = (p.nallaNeramMorning + p.nallaNeramEvening).joinToString(", ") { Fmt.span(it, lang) }
        append(S.nallaNeram.text(lang)).append(": ").append(nalla.ifEmpty { "—" }).append('\n')
        append(S.rahuKalam.text(lang)).append(": ").append(Fmt.span(p.rahuKalam, lang)).append('\n')
        append(S.yamagandam.text(lang)).append(": ").append(Fmt.span(p.yamagandam, lang))
        if (events.isNotEmpty()) {
            append('\n').append(events.joinToString(" · ") { it.text(lang) })
        }
    }
}

object DailyNotifier {
    const val CHANNEL_ID = "daily_panchangam"
    private const val WORK_NAME = "daily_panchangam_notification"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(CHANNEL_ID, "தினசரி பஞ்சாங்கம் / Daily Panchangam", NotificationManager.IMPORTANCE_DEFAULT)
                channel.description = "Today's Tamil date, Nalla Neram and festivals"
                manager.createNotificationChannel(channel)
            }
        }
    }

    /** Time until the next [hour]:[minute] in [zone], never less than one minute away. */
    fun delayUntil(hour: Int, minute: Int, now: ZonedDateTime): Duration {
        var next = now.toLocalDate().atTime(hour, minute).atZone(now.zone)
        if (!next.isAfter(now.plusMinutes(1))) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    /**
     * Schedules the next run. WorkManager keeps it across reboots. Android may delay it a few
     * minutes in battery saver (Doze); that is the trade-off for not needing exact-alarm permission.
     */
    fun schedule(context: Context, hour: Int, minute: Int, locationId: String, replace: Boolean) {
        val zone = Locations.byId(locationId).zoneId
        val delay = delayUntil(hour, minute, ZonedDateTime.now(zone))
        val request = OneTimeWorkRequestBuilder<DailyNotificationWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun post(context: Context, title: String, body: String) {
        if (!canPost(context)) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle(title)
            .setContentText(body.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call. Nothing to show.
        }
    }
}

class DailyNotificationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as TamilNaatkaattiApp).container
        val settings = container.settingsRepository.settings.first()
        if (!settings.dailyNotification) return Result.success()

        val zone = Locations.byId(settings.locationId).zoneId
        val today = LocalDate.now(zone)
        val p = container.panchangamRepository.day(today, settings.locationId, settings.kalamMode)
        val events = container.holidayRepository.index().on(today)
        DailyNotifier.post(applicationContext, DayText.title(p, settings.language), DayText.body(p, events, settings.language))

        DailyNotifier.schedule(applicationContext, settings.notificationHour, settings.notificationMinute, settings.locationId, replace = true)
        return Result.success()
    }
}
