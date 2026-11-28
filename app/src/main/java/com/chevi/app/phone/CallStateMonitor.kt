package com.chevi.app.phone

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.service.BudsService

/**
 * Listens for incoming phone ringing state while Chevi is running and asks
 * BudsService to announce the caller name in the user's earbuds.
 */
class CallStateMonitor : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        if (state == TelephonyManager.EXTRA_STATE_RINGING) {
            if (!BudsService.uiState.value.running) {
                CallCoPilotManager.onCallStateTransition(context, state, null)
                return
            }
            val pending = goAsync()
            // Dialer CATEGORY_CALL notifications often post 150-350ms after PHONE_STATE_RINGING.
            Handler(Looper.getMainLooper()).postDelayed(
                {
                    try {
                        val recentCaller = NotificationCache.lastCallerName
                            ?.takeIf { System.currentTimeMillis() - NotificationCache.lastCallerUpdatedMs < 12_000L }
                        val alreadyBusyOnCall = CallCoPilotManager.isExternalCallActive(context, loomHoldsCommAudio = false)
                        CallCoPilotManager.onCallStateTransition(context, state, recentCaller)
                        if (!alreadyBusyOnCall) {
                            val announcement = if (!recentCaller.isNullOrBlank()) {
                                "Incoming call from $recentCaller. Say answer call or reject call."
                            } else {
                                "Incoming phone call. Say answer call or reject call."
                            }
                            CheviLogger.i("CallStateMonitor", "Ringing -> announcing in earbuds: $announcement")
                            BudsService.announceInEarbuds(context, announcement)
                        }
                    } finally {
                        pending.finish()
                    }
                },
                350L,
            )
        } else if (state == TelephonyManager.EXTRA_STATE_OFFHOOK || state == TelephonyManager.EXTRA_STATE_IDLE) {
            val recentCaller = NotificationCache.lastCallerName
                ?.takeIf { System.currentTimeMillis() - NotificationCache.lastCallerUpdatedMs < 60_000L }
            CallCoPilotManager.onCallStateTransition(context, state, recentCaller)
        }
    }
}

object CallControlHelper {
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun answerCall(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return "Answering calls requires Android 8 or newer."
        }
        if (!hasAnswerPermission(context)) {
            return "permission_needed: Answer Phone Calls permission is needed. Enable it in Loom Settings."
        }
        val tm = context.getSystemService(TelecomManager::class.java) ?: return "Telecom unavailable"
        return try {
            tm.acceptRingingCall()
            "Call answered"
        } catch (e: Exception) {
            CheviLogger.e("CallControl", "Failed to answer call", e)
            "Could not answer call: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun rejectCall(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return "Rejecting calls requires Android 9 or newer."
        }
        if (!hasAnswerPermission(context)) {
            return "permission_needed: Answer Phone Calls permission is needed."
        }
        val tm = context.getSystemService(TelecomManager::class.java) ?: return "Telecom unavailable"
        return try {
            val ok = tm.endCall()
            if (ok) "Call ended" else "No active call to reject"
        } catch (e: Exception) {
            CheviLogger.e("CallControl", "Failed to reject call", e)
            "Could not reject call: ${e.message}"
        }
    }

    fun hasAnswerPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) ==
            PackageManager.PERMISSION_GRANTED
}
