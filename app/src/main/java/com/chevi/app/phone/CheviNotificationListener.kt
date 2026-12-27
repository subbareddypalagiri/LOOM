package com.chevi.app.phone

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.chevi.app.diagnostics.CheviLogger

data class CapturedNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val sender: String,
    val message: String,
    val timestampMs: Long,
    val replyAction: Notification.Action? = null,
    val remoteInput: RemoteInput? = null,
)

/**
 * Thread-safe in-memory cache of recent messaging & call notifications with their
 * RemoteInput quick-reply actions so Chevi can read messages and reply hands-free
 * without Accessibility Service.
 */
object NotificationCache {
    private const val MAX_ITEMS = 30
    private const val PREFS_NAME = "loom_notif_cache"
    private const val KEY_ITEMS = "recent_items_json"
    private val lock = Any()
    private val items = ArrayDeque<CapturedNotification>(MAX_ITEMS)
    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var hydrated = false

    @Volatile
    var lastCallerName: String? = null
        private set

    @Volatile
    var lastCallerUpdatedMs: Long = 0L
        private set

    fun initPersistence(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (hydrated) return
        synchronized(lock) {
            if (hydrated) return
            hydrated = true
            val raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_ITEMS, "").orEmpty()
            val restored = deserializeItems(raw)
            if (items.isEmpty() && restored.isNotEmpty()) {
                restored.take(MAX_ITEMS).forEach { items.addLast(it) }
            }
        }
    }

    fun record(item: CapturedNotification) {
        val snapshot = synchronized(lock) {
            items.removeAll { it.key == item.key }
            if (items.size >= MAX_ITEMS) items.removeLast()
            items.addFirst(item)
            items.toList()
        }
        persistSnapshot(snapshot)
    }

    private fun persistSnapshot(snapshot: List<CapturedNotification>) {
        val ctx = appContext ?: return
        runCatching {
            val json = serializeItems(snapshot.take(MAX_ITEMS))
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_ITEMS, json).apply()
        }
    }

    fun serializeItems(list: List<CapturedNotification>): String {
        val arr = org.json.JSONArray()
        list.take(MAX_ITEMS).forEach { n ->
            arr.put(
                org.json.JSONObject()
                    .put("key", n.key)
                    .put("pkg", n.packageName)
                    .put("app", n.appLabel)
                    .put("sender", n.sender)
                    .put("msg", n.message.take(300))
                    .put("ts", n.timestampMs),
            )
        }
        return arr.toString()
    }

    fun deserializeItems(rawJson: String): List<CapturedNotification> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(rawJson)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val sender = o.optString("sender").trim()
                val msg = o.optString("msg").trim()
                if (sender.isBlank() && msg.isBlank()) return@mapNotNull null
                CapturedNotification(
                    key = o.optString("key"),
                    packageName = o.optString("pkg"),
                    appLabel = o.optString("app", "Message"),
                    sender = sender,
                    message = msg,
                    timestampMs = o.optLong("ts", 0L),
                    replyAction = null,
                    remoteInput = null,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun clearReplyAction(key: String) {
        synchronized(lock) {
            val idx = items.indexOfFirst { it.key == key }
            if (idx >= 0) {
                val existing = items.elementAt(idx)
                items.removeAt(idx)
                items.add(idx, existing.copy(replyAction = null, remoteInput = null))
            }
        }
    }

    fun recordCaller(name: String) {
        lastCallerName = name
        lastCallerUpdatedMs = System.currentTimeMillis()
    }

    fun recent(filter: String = "all", limit: Int = 5): List<CapturedNotification> {
        val f = filter.trim().lowercase()
        val snap = synchronized(lock) { items.toList() }
        val filtered = when (f) {
            "whatsapp" -> snap.filter { it.packageName.contains("whatsapp") }
            "telegram" -> snap.filter { it.packageName.contains("telegram") }
            "sms", "messages" -> snap.filter {
                it.packageName.contains("messaging") ||
                    it.packageName.contains("mms") ||
                    it.appLabel.equals("SMS", true)
            }
            else -> snap
        }
        return filtered.take(limit.coerceIn(1, 15))
    }

    fun findReplyTarget(senderOrApp: String): CapturedNotification? {
        val q = senderOrApp.trim().lowercase()
        val snap = synchronized(lock) { items.toList() }
        if (q.isBlank() || q == "last" || q == "latest" || q == "recent") {
            return snap.firstOrNull { it.replyAction != null && it.remoteInput != null }
        }
        return snap.firstOrNull {
            it.replyAction != null &&
                it.remoteInput != null &&
                (it.sender.lowercase().contains(q) || it.appLabel.lowercase().contains(q))
        }
    }

    fun sendQuickReply(context: Context, target: CapturedNotification, replyText: String): Boolean {
        val action = target.replyAction ?: return false
        val remote = target.remoteInput ?: return false
        return try {
            val intent = Intent()
            val bundle = Bundle()
            bundle.putCharSequence(remote.resultKey, replyText)
            RemoteInput.addResultsToIntent(arrayOf(remote), intent, bundle)
            action.actionIntent.send(context, 0, intent)
            CheviLogger.i("NotifCache", "Sent quick reply to ${target.sender} (${target.appLabel})")
            true
        } catch (e: PendingIntent.CanceledException) {
            CheviLogger.w("NotifCache", "Quick reply PendingIntent expired", e)
            false
        } catch (e: Exception) {
            CheviLogger.e("NotifCache", "Quick reply failed", e)
            false
        }
    }

    fun isListenerEnabled(context: Context): Boolean {
        val cn = ComponentName(context, CheviNotificationListener::class.java).flattenToString()
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        return flat.contains(cn)
    }

    fun openListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

/**
 * Listens to incoming messaging and dialer notifications to power voice read-aloud,
 * caller-name announcement, and hands-free quick replies.
 */
class CheviNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationCache.initPersistence(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        NotificationCache.initPersistence(this)
        val pkg = sbn.packageName.orEmpty()
        if (pkg == packageName) return
        val notif = sbn.notification ?: return
        val extras = notif.extras ?: return

        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        if (notif.category == Notification.CATEGORY_CALL) {
            if (rawTitle.isNotBlank()) {
                NotificationCache.recordCaller(rawTitle)
                CheviLogger.i("NotifListener", "Detected call notification caller=$rawTitle")
            }
            if (sbn.isOngoing) {
                CallCoPilotManager.setVoipCallNotification(this, sbn.key, active = true)
            }
            return
        }

        if (pkg !in SUPPORTED_MESSAGE_PACKAGES) return
        // Skip Android group summary notifications ("3 new messages from 2 chats")
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (sbn.isOngoing && notif.category != Notification.CATEGORY_MESSAGE) return

        val (sender, text) = extractSenderAndBody(extras, rawTitle)
        if (sender.isBlank() || text.isBlank()) return
        // Ignore outgoing self-reply notifications echoed by WhatsApp/Messages ("You" or "You (Group)")
        if (sender.equals("You", ignoreCase = true) || sender.startsWith("You (", ignoreCase = true)) return

        var replyAction: Notification.Action? = null
        var replyInput: RemoteInput? = null
        notif.actions?.forEach { action ->
            val ri = action.remoteInputs?.firstOrNull()
            if (ri != null && replyAction == null) {
                replyAction = action
                replyInput = ri
            }
        }

        val appLabel = when {
            pkg.contains("whatsapp") -> "WhatsApp"
            pkg.contains("telegram") -> "Telegram"
            else -> "SMS"
        }

        NotificationCache.record(
            CapturedNotification(
                key = sbn.key,
                packageName = pkg,
                appLabel = appLabel,
                sender = sender,
                message = text,
                timestampMs = sbn.postTime,
                replyAction = replyAction,
                remoteInput = replyInput,
            ),
        )
        CheviLogger.i("NotifListener", "Captured $appLabel from $sender")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        NotificationCache.clearReplyAction(key)
        CallCoPilotManager.setVoipCallNotification(this, key, active = false)
    }

    @Suppress("DEPRECATION")
    private fun extractSenderAndBody(extras: Bundle, fallbackTitle: String): Pair<String, String> {
        val rawMsgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (!rawMsgs.isNullOrEmpty()) {
            val lastBundle = rawMsgs.lastOrNull() as? Bundle
            if (lastBundle != null) {
                val msgText = lastBundle.getCharSequence("text")?.toString()?.trim().orEmpty()
                val msgSender = lastBundle.getCharSequence("sender")?.toString()?.trim().orEmpty()
                val senderLabel = when {
                    msgSender.isNotBlank() && fallbackTitle.isNotBlank() && !fallbackTitle.equals(msgSender, true) ->
                        "$msgSender ($fallbackTitle)"
                    msgSender.isNotBlank() -> msgSender
                    else -> fallbackTitle
                }
                if (senderLabel.isNotBlank() && msgText.isNotBlank()) {
                    return senderLabel to msgText
                }
            }
        }
        val body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        return fallbackTitle to body
    }

    companion object {
        private val SUPPORTED_MESSAGE_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.vivo.mms",
            "com.samsung.android.messaging",
            "org.telegram.messenger",
        )
    }
}
