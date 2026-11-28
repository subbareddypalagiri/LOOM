package com.chevi.app.phone

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.chevi.app.R
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.service.BudsService
import com.chevi.app.ui.MainActivity

/**
 * Fires timed Chevi reminders via notification and speaks them in earbuds if Chevi is active.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val title = intent?.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "Reminder"
        CheviLogger.i("ReminderReceiver", "Reminder fired: $title")

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Loom Reminders", NotificationManager.IMPORTANCE_HIGH),
        )
        val openPi = PendingIntent.getActivity(
            context,
            title.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chevi_mic)
            .setContentTitle("Loom Reminder")
            .setContentText(title)
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(title.hashCode(), notif)

        if (BudsService.uiState.value.running) {
            BudsService.announceInEarbuds(context, "Reminder: $title")
        }
    }

    companion object {
        private const val CHANNEL_ID = "chevi_reminders"
        private const val EXTRA_TITLE = "reminder_title"

        fun schedule(context: Context, title: String, triggerAtMs: Long) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_TITLE, title)
            val pi = PendingIntent.getBroadcast(
                context,
                (title + triggerAtMs).hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            // Use setAndAllowWhileIdle so no SCHEDULE_EXACT_ALARM special permission is needed on Android 14.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }
}
