package com.chevi.app.phone

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.chevi.app.R
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.ui.MainActivity

/**
 * Triggers a realistic simulated incoming call (ringtone + incoming-call notification)
 * so the user can step out of awkward meetings/situations hands-free.
 */
object SafetyCallHelper {
    private const val CHANNEL_ID = "chevi_fake_call"
    private const val NOTIF_ID = 9402
    private val main = Handler(Looper.getMainLooper())
    @Volatile
    private var activeRingtone: Ringtone? = null
    private var pendingStart: Runnable? = null
    private var pendingAutoStop: Runnable? = null

    fun triggerFakeCall(context: Context, callerName: String, delaySeconds: Int): String {
        val appCtx = context.applicationContext
        val cleanName = callerName.trim().ifBlank { "Amma" }
        val delayMs = delaySeconds.coerceIn(0, 120) * 1000L

        stopFakeCall(appCtx)

        val startTask = Runnable {
            startRinging(appCtx, cleanName)
        }
        pendingStart = startTask
        if (delayMs == 0L) {
            main.post(startTask)
        } else {
            main.postDelayed(startTask, delayMs)
        }

        return if (delaySeconds <= 0) {
            "Ringing fake call from $cleanName now. Say stop or pick up anytime."
        } else {
            "Scheduled fake incoming call from $cleanName in $delaySeconds seconds."
        }
    }

    fun stopFakeCall(context: Context): String {
        pendingStart?.let { main.removeCallbacks(it) }
        pendingAutoStop?.let { main.removeCallbacks(it) }
        pendingStart = null
        pendingAutoStop = null
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching {
            context.applicationContext.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
        }
        return "Stopped fake call ringtone."
    }

    private fun startRinging(appCtx: Context, callerName: String) {
        try {
            val nm = appCtx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Simulated Incoming Calls", NotificationManager.IMPORTANCE_HIGH),
            )
            val openIntent = PendingIntent.getActivity(
                appCtx,
                NOTIF_ID,
                Intent(appCtx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(appCtx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_chevi_mic)
                .setContentTitle("Incoming call: $callerName")
                .setContentText("Loom rescue call active — tap to dismiss")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .build()
            nm.notify(NOTIF_ID, notif)

            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringtone = RingtoneManager.getRingtone(appCtx, uri)
            ringtone?.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            activeRingtone = ringtone
            ringtone?.play()

            val autoStop = Runnable { stopFakeCall(appCtx) }
            pendingAutoStop = autoStop
            main.postDelayed(autoStop, 22_000L)
            CheviLogger.i("SafetyCall", "Started simulated call from $callerName")
        } catch (e: Exception) {
            CheviLogger.w("SafetyCall", "Failed to start fake ringtone", e)
        }
    }
}
