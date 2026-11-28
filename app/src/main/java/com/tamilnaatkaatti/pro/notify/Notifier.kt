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
import com.tamilnaatkaatti.pro.R
import com.tamilnaatkaatti.pro.ui.MainActivity

/** One place for notification channels and posting. Each feature has its own channel. */
object Notifier {
    const val DAILY = "daily_panchangam"
    const val EXPIRY = "expiry_alerts"
    const val WATER = "water_reminder"
    const val NOTES = "note_reminders"

    private val channels = listOf(
        Triple(DAILY, "தினசரி பஞ்சாங்கம் / Daily Panchangam", "Today's Tamil date, Nalla Neram and festivals"),
        Triple(EXPIRY, "காலாவதி நினைவூட்டல் / Expiry alerts", "Medicines, documents and groceries close to expiry"),
        Triple(WATER, "தண்ணீர் நினைவூட்டல் / Water reminder", "Reminders to drink water"),
        Triple(NOTES, "குறிப்பு நினைவூட்டல் / Note reminders", "Reminders you set on notes and to-dos"),
    )

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        channels.forEach { (id, name, description) ->
            if (manager.getNotificationChannel(id) == null) {
                val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT)
                channel.description = description
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun post(context: Context, channel: String, id: Int, title: String, body: String) {
        if (!canPost(context)) return
        ensureChannels(context)
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // Permission was taken away between the check and the call. Nothing to show.
        }
    }
}
