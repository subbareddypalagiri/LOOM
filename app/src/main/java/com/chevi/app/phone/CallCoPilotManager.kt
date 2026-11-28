package com.chevi.app.phone

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.service.BudsService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CallSessionRecord(
    val callerName: String,
    val outcome: String, // "answered" or "missed"
    val startedMs: Long,
    val endedMs: Long,
    val durationSec: Long,
)

/**
 * Tracks both cellular calls (RINGING -> OFFHOOK -> IDLE) and VoIP calls (WhatsApp/Meet/Telegram via
 * AudioManager mode & ongoing call notifications) so Loom stays completely silent and pauses Wake Mic +
 * Double-Shake whenever the user is in a call.
 */
object CallCoPilotManager {
    @Volatile
    private var lastState: String = ""

    @Volatile
    private var currentCaller: String = ""

    @Volatile
    private var answeredAtMs: Long = 0L

    @Volatile
    private var ringingStartedMs: Long = 0L

    @Volatile
    var isTelephonyActive: Boolean = false
        private set

    private val voipCallKeys = mutableSetOf<String>()

    private val lock = Any()
    private val recentCalls = ArrayDeque<CallSessionRecord>(15)

    fun setVoipCallNotification(context: Context, key: String, active: Boolean) {
        val changed = synchronized(lock) {
            if (active) voipCallKeys.add(key) else voipCallKeys.remove(key)
        }
        if (changed) {
            CheviLogger.i("CallCoPilot", "VoIP call state changed active=$active")
            BudsService.notifyExternalCallChanged(context)
        }
    }

    fun hasActiveVoipNotification(): Boolean = synchronized(lock) { voipCallKeys.isNotEmpty() }

    fun isExternalCallAudioMode(audioMode: Int, loomHoldsCommAudio: Boolean): Boolean =
        audioMode == AudioManager.MODE_IN_CALL ||
            (audioMode == AudioManager.MODE_IN_COMMUNICATION && !loomHoldsCommAudio)

    fun isExternalCallActive(context: Context, loomHoldsCommAudio: Boolean): Boolean {
        if (isTelephonyActive || hasActiveVoipNotification()) return true
        val am = runCatching { context.getSystemService(AudioManager::class.java) }.getOrNull() ?: return false
        return isExternalCallAudioMode(am.mode, loomHoldsCommAudio)
    }

    fun onCallStateTransition(context: Context, newState: String, recentCallerHint: String?) {
        val now = System.currentTimeMillis()
        when (newState) {
            "RINGING" -> {
                ringingStartedMs = now
                if (!recentCallerHint.isNullOrBlank()) {
                    currentCaller = recentCallerHint
                }
            }
            "OFFHOOK" -> {
                isTelephonyActive = true
                answeredAtMs = now
                if (currentCaller.isBlank() && !recentCallerHint.isNullOrBlank()) {
                    currentCaller = recentCallerHint
                }
                BudsService.notifyExternalCallChanged(context)
            }
            "IDLE" -> {
                val wasTelephony = isTelephonyActive
                isTelephonyActive = false
                val caller = currentCaller.ifBlank { recentCallerHint.orEmpty() }.ifBlank { "Unknown caller" }
                val rec = when (lastState) {
                    "OFFHOOK" -> {
                        val dur = ((now - answeredAtMs) / 1000L).coerceAtLeast(1L)
                        CallSessionRecord(caller, "answered", answeredAtMs, now, dur)
                    }
                    "RINGING" -> {
                        CallSessionRecord(caller, "missed", ringingStartedMs, now, 0L)
                    }
                    else -> null
                }
                if (rec != null) {
                    recordCall(rec)
                }
                currentCaller = ""
                answeredAtMs = 0L
                ringingStartedMs = 0L
                if (wasTelephony) {
                    BudsService.notifyExternalCallChanged(context)
                }
            }
        }
        lastState = newState
    }

    fun recordCall(rec: CallSessionRecord) {
        synchronized(lock) {
            if (recentCalls.size >= 15) recentCalls.removeFirst()
            recentCalls.addLast(rec)
        }
    }

    fun lastCall(): CallSessionRecord? = synchronized(lock) { recentCalls.lastOrNull() }

    fun listRecentCalls(limit: Int = 5): List<CallSessionRecord> =
        synchronized(lock) { recentCalls.toList().asReversed().take(limit) }

    fun buildPostCallEarbudPrompt(rec: CallSessionRecord): String {
        return if (rec.outcome == "missed") {
            "You missed a call from ${rec.callerName}. Say 'draft reply' if you want me to prepare a WhatsApp message."
        } else if (rec.durationSec >= 20L) {
            "Call with ${rec.callerName} ended (${formatDuration(rec.durationSec)}). Want me to save any follow-up task or note?"
        } else {
            ""
        }
    }

    fun buildMissedCallReplyDraft(caller: String, reason: String = "in the middle of something, will call you back shortly"): String =
        "Hey $caller, just missed your call — $reason."

    fun openWhatsAppDraft(context: Context, message: String, launchOrNotify: (Context, Intent, String) -> String): String {
        val pm = context.packageManager
        val nativeUri = Uri.parse("whatsapp://send?text=${Uri.encode(message)}")
        val waPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(pkg).resolveActivity(pm) != null ||
                pm.getLaunchIntentForPackage(pkg) != null
        } ?: return "WhatsApp is not installed on this device."
        val direct = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, message)
            .setPackage(waPkg)
        val intent = if (direct.resolveActivity(pm) != null) {
            direct
        } else {
            Intent(Intent.ACTION_VIEW, nativeUri).setPackage(waPkg)
        }
        return launchOrNotify(context, intent, "Draft WhatsApp reply")
    }

    fun saveCallFollowUp(context: Context, note: String): String {
        val last = lastCall()
        val prefix = if (last != null) "[Call ${last.callerName}] " else ""
        val task = FriendMemoryDb.get(context).addTask("$prefix$note", category = "calls")
        return "Saved call follow-up task #${task.id}: ${task.title}"
    }

    fun formatCallSummaryLine(rec: CallSessionRecord): String {
        val time = SimpleDateFormat("h:mm a", Locale.US).format(Date(rec.endedMs))
        val detail = if (rec.outcome == "missed") "Missed" else formatDuration(rec.durationSec)
        return "${rec.callerName} ($detail at $time)"
    }

    private fun formatDuration(sec: Long): String =
        if (sec < 60L) "${sec}s" else "${sec / 60L}m ${sec % 60L}s"
}
