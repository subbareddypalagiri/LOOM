package com.chevi.app.tools

import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.data.SettingsStore
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.phone.SafetyCallHelper
import java.net.URLEncoder

data class LauncherAppEntry(
    val label: String,
    val packageName: String,
)

/**
 * Everyday voice-first device, app launcher, search, volume, camera, clipboard,
 * system-panel, phone-finder, and persistent to-do task tools for Loom.
 */
object AppAndDeviceTools {
    private val APP_ALIASES = mapOf(
        "yt" to listOf("youtube"),
        "youtube" to listOf("youtube"),
        "yt music" to listOf("youtube music", "yt music"),
        "wa" to listOf("whatsapp"),
        "whatsapp" to listOf("whatsapp"),
        "insta" to listOf("instagram"),
        "ig" to listOf("instagram"),
        "gpay" to listOf("google pay", "gpay", "tez"),
        "phonepe" to listOf("phonepe"),
        "paytm" to listOf("paytm"),
        "calc" to listOf("calculator"),
        "cam" to listOf("camera"),
        "gal" to listOf("gallery", "photos"),
        "photos" to listOf("photos", "gallery"),
        "gmail" to listOf("gmail", "mail"),
        "chrome" to listOf("chrome", "browser"),
        "maps" to listOf("maps"),
        "playstore" to listOf("play store", "google play"),
        "files" to listOf("files", "file manager"),
    )

    fun registerAll(
        register: (ToolDefinition) -> Unit,
        launchOrNotify: (Context, Intent, String) -> String,
    ) {
        register(
            ToolDefinition(
                name = "open_app",
                description = "Open any installed app on the phone by name (e.g. WhatsApp, Instagram, YouTube, PhonePe, Swiggy, Calculator, Camera, Chrome, Settings)",
                properties = listOf(
                    ToolProp("app_name", "string", "Human name or alias of the app to open"),
                ),
                executor = { ctx, a ->
                    launchAppByName(ctx, a.getString("app_name").trim(), launchOrNotify)
                },
            ),
        )

        register(
            ToolDefinition(
                name = "search_in_app",
                description = "Search for something inside a specific app or the web (YouTube, Amazon, Flipkart, Swiggy, Zomato, Play Store, or Google)",
                properties = listOf(
                    ToolProp("app", "string", "Target app: youtube, amazon, flipkart, swiggy, zomato, play_store, or google"),
                    ToolProp("query", "string", "What to search for"),
                ),
                executor = { ctx, a ->
                    val app = a.getString("app")
                    val query = a.getString("query")
                    val (uri, preferredPkg) = searchUriForApp(app, query)
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                    if (preferredPkg != null && isPkgAvailable(ctx, preferredPkg)) {
                        intent.setPackage(preferredPkg)
                    }
                    launchOrNotify(ctx, intent, "Search $query on $app")
                },
            ),
        )

        register(
            ToolDefinition(
                name = "manage_tasks",
                description = "Manage the user's persistent voice to-do list & daily tasks (add, list, complete, delete, clear_completed)",
                properties = listOf(
                    ToolProp("action", "string", "One of: add, list, complete, delete, clear_completed"),
                    ToolProp("title", "string", "Task description or keyword to match", required = false),
                    ToolProp("task_id", "integer", "Optional numeric task ID", required = false),
                    ToolProp("category", "string", "Optional tag like work, study, shopping, personal", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    val action = a.getString("action").trim().lowercase()
                    val title = a.optString("title", "").trim()
                    val id = if (a.has("task_id") && !a.isNull("task_id")) a.optLong("task_id", -1L) else -1L
                    when (action) {
                        "add" -> {
                            if (title.isBlank()) return@ToolDefinition "Tell me what task to add."
                            val saved = db.addTask(title, a.optString("category", "general"))
                            "Added task #${saved.id}: ${saved.title}"
                        }
                        "complete", "done" -> {
                            val done = db.completeTask(id.takeIf { it > 0 }, title)
                                ?: return@ToolDefinition "No matching pending task found."
                            "Completed task #${done.id}: ${done.title}"
                        }
                        "delete", "remove" -> {
                            val removed = db.deleteTask(id.takeIf { it > 0 }, title)
                                ?: return@ToolDefinition "No matching task found."
                            "Deleted task: ${removed.title}"
                        }
                        "clear_completed" -> {
                            val count = db.clearCompletedTasks()
                            "Cleared $count completed tasks."
                        }
                        else -> {
                            val pending = db.listTasks(includeCompleted = false, limit = 10)
                            if (pending.isEmpty()) {
                                "Your task list is completely clear!"
                            } else {
                                "Pending tasks (${pending.size}): " + pending.joinToString(" | ") { "#${it.id} ${it.title}" }
                            }
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "device_volume_and_sound",
                description = "Set or adjust media/ring/alarm/call volume percentages or switch phone ringer mode (silent, vibrate, normal)",
                properties = listOf(
                    ToolProp("target", "string", "One of: media, ring, alarm, call, ringer_mode"),
                    ToolProp("action", "string", "For volumes: up, down, mute, max, or set. For ringer_mode: silent, vibrate, or normal"),
                    ToolProp("level_percent", "integer", "0-100 when action is set", required = false),
                ),
                executor = { ctx, a ->
                    val am = ctx.getSystemService(AudioManager::class.java)
                    val target = a.getString("target").trim().lowercase()
                    val action = a.getString("action").trim().lowercase()

                    if (target == "ringer_mode" || action in setOf("silent", "vibrate", "normal")) {
                        val nm = ctx.getSystemService(NotificationManager::class.java)
                        return@ToolDefinition when (action) {
                            "silent" -> {
                                if (!nm.isNotificationPolicyAccessGranted) {
                                    "permission_needed: Grant DND access in Loom Audio tab to switch to silent mode."
                                } else {
                                    am.ringerMode = AudioManager.RINGER_MODE_SILENT
                                    "Phone switched to silent mode"
                                }
                            }
                            "vibrate" -> {
                                am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                                "Phone switched to vibrate mode"
                            }
                            else -> {
                                am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                                "Phone switched to normal ringer mode"
                            }
                        }
                    }

                    val stream = when (target) {
                        "ring" -> AudioManager.STREAM_RING
                        "alarm" -> AudioManager.STREAM_ALARM
                        "call" -> AudioManager.STREAM_VOICE_CALL
                        else -> AudioManager.STREAM_MUSIC
                    }
                    val maxVol = am.getStreamMaxVolume(stream).coerceAtLeast(1)
                    when (action) {
                        "mute" -> {
                            am.setStreamVolume(stream, 0, 0)
                            "Muted $target volume"
                        }
                        "max" -> {
                            am.setStreamVolume(stream, maxVol, 0)
                            "Set $target volume to 100%"
                        }
                        "up" -> {
                            am.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, 0)
                            "Raised $target volume"
                        }
                        "down" -> {
                            am.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, 0)
                            "Lowered $target volume"
                        }
                        else -> {
                            val pct = a.optInt("level_percent", 50).coerceIn(0, 100)
                            val steps = Math.round((pct / 100f) * maxVol).coerceIn(0, maxVol)
                            am.setStreamVolume(stream, steps, 0)
                            "Set $target volume to $pct%"
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "camera_action",
                description = "Open normal phone Camera app in photo, selfie (front camera), portrait, or video mode, and optionally take a snap/photo",
                properties = listOf(
                    ToolProp("mode", "string", "One of: photo, selfie, portrait, video", required = false),
                    ToolProp("capture", "boolean", "Set true ONLY if the user explicitly wants to take a photo/snap/start recording right now", required = false),
                ),
                executor = { ctx, a ->
                    val mode = a.optString("mode", "photo").trim().lowercase()
                    val capture = a.optBoolean("capture", false)
                    val svc = LoomAccessibilityService.instance

                    val alreadyInCamera = svc?.isCameraOpen() == true
                    val launchStatus = if (alreadyInCamera) {
                        "Camera ready ($mode)"
                    } else {
                        val stockCameraIntent = resolveNormalCameraIntent(ctx)
                            ?: Intent(
                                if (mode == "video") MediaStore.INTENT_ACTION_VIDEO_CAMERA else MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA,
                            )
                        launchOrNotify(ctx, stockCameraIntent, "Open camera ($mode)")
                    }
                    if (svc == null) {
                        return@ToolDefinition "$launchStatus (Enable 'Loom Screen Control' for automatic mode switching & capture)"
                    }

                    val cameraReady = if (alreadyInCamera) {
                        true
                    } else {
                        svc.waitForWindowPackageContains("camera", timeoutMs = 3500L)
                    }
                    var captured = false
                    if (cameraReady) {
                        if (!alreadyInCamera) runCatching { Thread.sleep(350L) }
                        when (mode) {
                            "video" -> svc.tapByQuery("Video")
                            "portrait" -> svc.tapByQuery("Portrait")
                            "photo" -> svc.tapByQuery("Photo")
                            "selfie", "front" -> svc.tapCameraSwitch()
                        }
                        if (capture) {
                            runCatching { Thread.sleep(if (alreadyInCamera) 300L else 700L) }
                            captured = svc.tapCameraShutter()
                        }
                    }
                    if (capture && captured) {
                        "Captured 1 photo in $mode mode. Done — do NOT tap Shutter or call camera_action again unless user asks for another photo."
                    } else if (capture) {
                        "Camera open ($mode) — shutter cooldown or button not ready yet. Tell user to say 'take a photo' if needed."
                    } else {
                        val screenInfo = svc.readScreenSummary(16)
                        "$launchStatus | $screenInfo"
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "open_system_screen",
                description = "Open useful Android phone screens like hotspot, battery, storage, display, alarms, timers, downloads, location, or app settings",
                properties = listOf(
                    ToolProp("screen", "string", "One of: wifi, bluetooth, hotspot, battery, storage, display, sound, alarms, timers, downloads, location, developer, app_settings"),
                ),
                executor = { ctx, a ->
                    val screen = a.getString("screen").trim().lowercase()
                    val intent = when (screen) {
                        "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                        "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        "hotspot" -> Intent("android.settings.TETHER_SETTINGS")
                        "battery" -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
                        "storage" -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                        "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
                        "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
                        "alarms" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
                        "timers" -> Intent("android.intent.action.SHOW_TIMERS")
                        "downloads" -> Intent("android.intent.action.VIEW_DOWNLOADS")
                        "location" -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                        "developer" -> Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                        else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.fromParts("package", ctx.packageName, null))
                    }
                    launchOrNotify(ctx, intent, "Open $screen")
                },
            ),
        )

        register(
            ToolDefinition(
                name = "clipboard_and_share",
                description = "Copy text to phone clipboard or open the Android share sheet for a text snippet",
                properties = listOf(
                    ToolProp("action", "string", "copy or share"),
                    ToolProp("text", "string", "Text content to copy or share"),
                ),
                executor = { ctx, a ->
                    val text = a.getString("text")
                    val action = a.optString("action", "copy").trim().lowercase()
                    if (action == "share") {
                        val send = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, text)
                        launchOrNotify(ctx, Intent.createChooser(send, "Share from Loom"), "Share text")
                    } else {
                        val cm = ctx.getSystemService(ClipboardManager::class.java)
                        cm.setPrimaryClip(ClipData.newPlainText("Loom", text))
                        "Copied to clipboard."
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "ring_my_phone",
                description = "Ring the phone loudly or stop ringing so the user can locate a misplaced phone while wearing earbuds",
                properties = listOf(
                    ToolProp("action", "string", "start or stop", required = false),
                ),
                executor = { ctx, a ->
                    val action = a.optString("action", "start").trim().lowercase()
                    if (action == "stop") {
                        SafetyCallHelper.stopFakeCall(ctx)
                        "Stopped phone ring."
                    } else {
                        SafetyCallHelper.triggerFakeCall(ctx, "Find My Phone", delaySeconds = 0)
                        "Ringing your phone now. Say stop anytime."
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "change_loom_setting",
                description = "Change Loom's own voice-controlled settings: default music app, fast mode, earbud mic SCO, or preferred speech language",
                properties = listOf(
                    ToolProp("setting", "string", "One of: music_app, fast_mode, earbud_mic, live_conversation, language"),
                    ToolProp("value", "string", "e.g. youtube_music/spotify/auto, on/off, or auto/te-in/hi-in/en-in"),
                ),
                executor = { ctx, a ->
                    val setting = a.getString("setting").trim().lowercase()
                    val value = a.getString("value").trim().lowercase()
                    val enabled = value in setOf("on", "true", "yes", "enable", "enabled")
                    val store = SettingsStore.get(ctx)
                    when (setting) {
                        "music_app" -> {
                            val norm = when {
                                "spotify" in value -> "spotify"
                                "jio" in value || "saavn" in value -> "jiosaavn"
                                "youtube" in value || "yt" in value -> "youtube_music"
                                else -> "auto"
                            }
                            store.update { it.copy(preferredMusicApp = norm) }
                            "Default music app set to $norm."
                        }
                        "fast_mode" -> {
                            store.update { it.copy(fastMode = enabled) }
                            "Fast Mode turned ${if (enabled) "on" else "off"}."
                        }
                        "earbud_mic", "sco" -> {
                            store.update { it.copy(preferBluetoothMic = enabled) }
                            "Earbud Mic SCO turned ${if (enabled) "on" else "off"}."
                        }
                        "live_conversation" -> {
                            store.update { it.copy(liveConversationMode = enabled) }
                            "Live Conversation Mode turned ${if (enabled) "on" else "off"}."
                        }
                        "language" -> {
                            val lang = when {
                                "te" in value || "telugu" in value -> "te-IN"
                                "hi" in value || "hindi" in value -> "hi-IN"
                                "en" in value || "english" in value -> "en-IN"
                                else -> "auto"
                            }
                            store.update { it.copy(preferredSpeechLang = lang) }
                            "Preferred speech language set to $lang."
                        }
                        else -> "Unknown Loom setting '$setting'."
                    }
                },
            ),
        )
    }

    private const val CACHE_TTL_MS = 180_000L

    @Volatile
    private var cachedLauncherApps: List<LauncherAppEntry> = emptyList()

    @Volatile
    private var cacheUpdatedMs: Long = 0L

    fun launchAppByName(
        ctx: Context,
        query: String,
        launchOrNotify: (Context, Intent, String) -> String,
    ): String {
        val clean = query.trim()
        val installed = listLauncherApps(ctx)
        val match = matchLauncherApp(clean, installed)
            ?: return "Could not find an installed app matching '$clean'."
        val launchIntent = ctx.packageManager.getLaunchIntentForPackage(match.packageName)
            ?: return "App ${match.label} cannot be launched directly."
        return launchOrNotify(ctx, launchIntent, "Open ${match.label}")
    }

    fun warmLauncherCache(ctx: Context) {
        listLauncherApps(ctx, forceRefresh = true)
    }

    private fun listLauncherApps(ctx: Context, forceRefresh: Boolean = false): List<LauncherAppEntry> {
        val now = System.currentTimeMillis()
        val snap = cachedLauncherApps
        if (!forceRefresh && snap.isNotEmpty() && now - cacheUpdatedMs < CACHE_TTL_MS) {
            return snap
        }
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val resolved = pm.queryIntentActivities(intent, 0)
        val fresh = resolved.mapNotNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
            val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isBlank()) null else LauncherAppEntry(label = label, packageName = pkg)
        }
        cachedLauncherApps = fresh
        cacheUpdatedMs = System.currentTimeMillis()
        return fresh
    }

    private fun isPkgAvailable(ctx: Context, pkg: String): Boolean =
        runCatching {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)

    private fun resolveNormalCameraIntent(ctx: Context): Intent? {
        val probe = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        @Suppress("DEPRECATION")
        val resolvedPkg = ctx.packageManager.resolveActivity(probe, 0)?.activityInfo?.packageName
        if (!resolvedPkg.isNullOrBlank()) {
            ctx.packageManager.getLaunchIntentForPackage(resolvedPkg)?.let { return it }
        }
        val entry = matchLauncherApp("camera", listLauncherApps(ctx)) ?: return null
        return ctx.packageManager.getLaunchIntentForPackage(entry.packageName)
    }

    fun matchLauncherApp(query: String, entries: List<LauncherAppEntry>): LauncherAppEntry? {
        val norm = query.trim().lowercase().replace(Regex("\\s+"), " ")
        if (norm.isBlank()) return null

        val aliasCandidates = APP_ALIASES[norm] ?: listOf(norm)
        for (target in aliasCandidates) {
            entries.firstOrNull { it.label.equals(target, ignoreCase = true) }?.let { return it }
        }
        for (target in aliasCandidates) {
            entries.firstOrNull { it.label.lowercase().startsWith(target) }?.let { return it }
        }
        for (target in aliasCandidates) {
            entries.firstOrNull { it.label.lowercase().contains(target) }?.let { return it }
        }
        return entries.firstOrNull { it.packageName.lowercase().contains(norm.replace(" ", "")) }
    }

    fun searchUriForApp(app: String, query: String): Pair<String, String?> {
        val norm = app.trim().lowercase()
        val enc = URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")
        return when {
            "youtube" in norm || norm == "yt" ->
                "https://www.youtube.com/results?search_query=$enc" to "com.google.android.youtube"
            "amazon" in norm ->
                "https://www.amazon.in/s?k=$enc" to "in.amazon.mShop.android.shopping"
            "flipkart" in norm ->
                "https://www.flipkart.com/search?q=$enc" to "com.flipkart.android"
            "swiggy" in norm ->
                "https://www.swiggy.com/search?query=$enc" to "in.swiggy.android"
            "zomato" in norm ->
                "https://www.zomato.com/search?q=$enc" to "com.application.zomato"
            "play" in norm ->
                "market://search?q=$enc&c=apps" to "com.android.vending"
            else ->
                "https://www.google.com/search?q=$enc" to "com.android.chrome"
        }
    }
}
