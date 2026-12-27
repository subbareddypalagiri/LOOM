package com.chevi.app.phone

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chevi.app.data.LocalWorkspaceStore
import com.chevi.app.diagnostics.CheviLogger

/**
 * Re-registers future timed reminders with AlarmManager after device reboot or app update,
 * because Android clears AlarmManager schedules when the phone restarts.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val now = System.currentTimeMillis()
        val store = LocalWorkspaceStore.get(context)
        val pending = store.getReminders(includeCompleted = false)
            .filter { it.triggerAtMs != null && it.triggerAtMs > now }

        var restored = 0
        pending.forEach { rem ->
            val at = rem.triggerAtMs ?: return@forEach
            runCatching {
                ReminderReceiver.schedule(context, rem.title, at)
                restored++
            }.onFailure { err ->
                CheviLogger.w("BootReceiver", "Failed restoring reminder '${rem.title}'", err)
            }
        }
        CheviLogger.i("BootReceiver", "Handled $action: restored $restored reminder(s)")
    }
}
