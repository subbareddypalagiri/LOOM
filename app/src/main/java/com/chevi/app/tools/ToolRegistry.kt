package com.chevi.app.tools

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.Cursor
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.chevi.app.R
import com.chevi.app.audio.AudioRouter
import com.chevi.app.data.CheviRoutine
import com.chevi.app.data.LocalWorkspaceStore
import com.chevi.app.data.RoutineStep
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.phone.CallControlHelper
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.phone.MediaControlHelper
import com.chevi.app.phone.NotificationCache
import com.chevi.app.phone.ReminderReceiver
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ToolProp(
    val name: String,
    val type: String,
    val description: String,
    val required: Boolean = true,
)

data class ToolDefinition(
    val name: String,
    val description: String,
    val properties: List<ToolProp>,
    val needsConfirmation: Boolean = false,
    val shouldConfirm: (JSONObject) -> Boolean = { needsConfirmation },
    val confirmationPrompt: ((JSONObject) -> String)? = null,
    val executor: (Context, JSONObject) -> String,
)

/**
 * Central registry for all Phase 1 + Phase 2 phone-control agent tools.
 * Each tool declares its JSON schema, whether voice confirmation is required,
 * and an executor that respects Android 10-14 background launch and Play Store rules.
 */
class ToolRegistry {
    private val tools = linkedMapOf<String, ToolDefinition>()

    init {
        registerPhase1Tools()
        registerPhase2Tools()
        Phase3Tools.registerAll(::register, ::launchOrNotify)
        AppAndDeviceTools.registerAll(::register, ::launchOrNotify)
        ScreenControlTools.registerAll(::register)
        NextGenTools.registerAll(::register, ::launchOrNotify)
        VoicePowerTools.registerAll(::register)
        SuperpowerTools.registerAll(::register, ::launchOrNotify)
        LearnTools.registerAll(::register)
    }

    fun get(name: String): ToolDefinition? = tools[name]

    fun allTools(): List<ToolDefinition> = tools.values.toList()

    fun toAnthropicToolsJson(): JSONArray {
        val arr = JSONArray()
        tools.values.forEach { def ->
            val propsObj = JSONObject()
            val reqArr = JSONArray()
            def.properties.forEach { p ->
                propsObj.put(
                    p.name,
                    JSONObject()
                        .put("type", p.type)
                        .put("description", p.description),
                )
                if (p.required) reqArr.put(p.name)
            }
            val schema = JSONObject()
                .put("type", "object")
                .put("properties", propsObj)
                .put("required", reqArr)
            arr.put(
                JSONObject()
                    .put("name", def.name)
                    .put("description", def.description)
                    .put("input_schema", schema),
            )
        }
        return arr
    }

    fun execute(context: Context, name: String, input: JSONObject): String {
        val def = tools[name] ?: return "unknown tool: $name"
        return try {
            val res = def.executor(context, input)
            CheviLogger.i("ToolRegistry", "Executed $name -> ${res.take(140)}")
            res
        } catch (e: Exception) {
            CheviLogger.e("ToolRegistry", "Tool $name failed", e)
            "failed: ${e.message}"
        }
    }

    private fun registerPhase1Tools() {
        register(
            ToolDefinition(
                name = "set_alarm",
                description = "Set an alarm on the phone clock app",
                properties = listOf(
                    ToolProp("hour", "integer", "Hour in 24h format (0-23)"),
                    ToolProp("minute", "integer", "Minute (0-59)"),
                    ToolProp("label", "string", "Short alarm label", required = false),
                ),
                executor = { ctx, a ->
                    val intent = Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, a.getInt("hour"))
                        .putExtra(AlarmClock.EXTRA_MINUTES, a.getInt("minute"))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, a.optString("label"))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    launchOrNotify(ctx, intent, "Set alarm")
                },
            ),
        )

        register(
            ToolDefinition(
                name = "set_timer",
                description = "Start a countdown timer",
                properties = listOf(
                    ToolProp("seconds", "integer", "Duration in seconds"),
                    ToolProp("label", "string", "Timer label", required = false),
                ),
                executor = { ctx, a ->
                    val intent = Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, a.getInt("seconds"))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, a.optString("label"))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    launchOrNotify(ctx, intent, "Start timer")
                },
            ),
        )

        register(
            ToolDefinition(
                name = "call_contact",
                description = "Call a saved contact by name or dial a phone number",
                properties = listOf(
                    ToolProp("name", "string", "Contact name or phone number to call"),
                ),
                needsConfirmation = true,
                confirmationPrompt = { a -> "Call ${a.optString("name", "this contact")}? Say yes or no." },
                executor = { ctx, a -> placePhoneCall(ctx, a.getString("name")) },
            ),
        )

        register(
            ToolDefinition(
                name = "play_music",
                description = "Play a song, artist, or mood cleanly on the best available player (YouTube Music, Spotify, JioSaavn, or active player)",
                properties = listOf(
                    ToolProp("query", "string", "Song, artist, or mood query"),
                    ToolProp("app", "string", "Optional: auto, youtube_music, spotify, jiosaavn, or local", required = false),
                ),
                executor = { ctx, a -> playMusicInApp(ctx, a.getString("query"), a.optString("app", "auto")) },
            ),
        )

        register(
            ToolDefinition(
                name = "media_control",
                description = "Control Spotify/YouTube Music playback, check what song is playing, or adjust volume",
                properties = listOf(
                    ToolProp("action", "string", "One of: play_pause, play, pause, next, previous, stop, now_playing, volume_up, volume_down"),
                ),
                executor = { ctx, a -> MediaControlHelper.control(ctx, a.getString("action")) },
            ),
        )

        register(
            ToolDefinition(
                name = "open_maps",
                description = "Navigate or search a place in Google Maps with optional travel mode",
                properties = listOf(
                    ToolProp("query", "string", "Destination or place name"),
                    ToolProp("mode", "string", "Optional: search, driving, walking, or transit", required = false),
                ),
                executor = { ctx, a -> openMapsWithMode(ctx, a.getString("query"), a.optString("mode", "search")) },
            ),
        )
    }

    private fun registerPhase2Tools() {
        register(
            ToolDefinition(
                name = "answer_call",
                description = "Answer an incoming ringing phone call hands-free",
                properties = emptyList(),
                executor = { ctx, _ -> CallControlHelper.answerCall(ctx) },
            ),
        )

        register(
            ToolDefinition(
                name = "reject_call",
                description = "Reject an incoming call or end the active cellular call",
                properties = emptyList(),
                executor = { ctx, _ -> CallControlHelper.rejectCall(ctx) },
            ),
        )

        register(
            ToolDefinition(
                name = "read_notifications",
                description = "Read recent WhatsApp, SMS, or Telegram notifications aloud",
                properties = listOf(
                    ToolProp("filter", "string", "all, whatsapp, or sms", required = false),
                    ToolProp("limit", "integer", "Max messages to return (1-10)", required = false),
                ),
                executor = { ctx, a ->
                    if (!NotificationCache.isListenerEnabled(ctx)) {
                        return@ToolDefinition "permission_needed: Notification Access is off. Open Loom Settings and enable Notification Access to read WhatsApp and SMS messages."
                    }
                    val filter = a.optString("filter", "all")
                    val limit = a.optInt("limit", 5)
                    val items = NotificationCache.recent(filter, limit)
                    if (items.isEmpty()) {
                        "No recent $filter messages."
                    } else {
                        items.joinToString(" | ") { "${it.appLabel} from ${it.sender}: ${it.message}" }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "reply_notification",
                description = "Reply directly to a recent WhatsApp or SMS notification. NEVER call with empty or placeholder message — ask what to say first.",
                properties = listOf(
                    ToolProp("sender_or_app", "string", "Sender name or app (e.g. Amma or WhatsApp)"),
                    ToolProp("message", "string", "Actual reply text from the user"),
                ),
                needsConfirmation = true,
                shouldConfirm = { a -> !isMissingOrPlaceholderMessage(a.optString("message")) },
                confirmationPrompt = { a ->
                    "Reply to ${a.optString("sender_or_app")} saying '${a.optString("message")}'? Say yes or no."
                },
                executor = { ctx, a ->
                    if (!NotificationCache.isListenerEnabled(ctx)) {
                        return@ToolDefinition "permission_needed: Enable Notification Access in Loom Home or Audio tab first."
                    }
                    val message = a.optString("message").trim()
                    if (isMissingOrPlaceholderMessage(message)) {
                        return@ToolDefinition "MESSAGE_MISSING: Ask the user what message they want to send to ${a.optString("sender_or_app")} first."
                    }
                    val target = NotificationCache.findReplyTarget(a.getString("sender_or_app"))
                        ?: return@ToolDefinition "No active replyable notification found for ${a.getString("sender_or_app")}"
                    val ok = NotificationCache.sendQuickReply(ctx, target, message)
                    if (ok) "Sent quick reply to ${target.sender} on ${target.appLabel}" else "Quick reply failed"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "send_whatsapp",
                description = "Send a WhatsApp message to a contact. NEVER call with placeholder or blank text — always wait until the user tells you what message to send.",
                properties = listOf(
                    ToolProp("recipient", "string", "Contact name or phone number"),
                    ToolProp("message", "string", "Actual message text from the user"),
                ),
                needsConfirmation = true,
                shouldConfirm = { a -> !isMissingOrPlaceholderMessage(a.optString("message")) },
                confirmationPrompt = { a ->
                    "Send WhatsApp to ${a.optString("recipient")}: '${a.optString("message")}'? Say yes or no."
                },
                executor = { ctx, a ->
                    val recipient = a.getString("recipient")
                    val message = a.optString("message").trim()
                    if (isMissingOrPlaceholderMessage(message)) {
                        return@ToolDefinition "MESSAGE_MISSING: Ask the user what exact message they want to send to $recipient before calling send_whatsapp."
                    }
                    val quickTarget = NotificationCache.findReplyTarget(recipient)
                    if (quickTarget != null && quickTarget.appLabel == "WhatsApp") {
                        if (NotificationCache.sendQuickReply(ctx, quickTarget, message)) {
                            return@ToolDefinition "Sent WhatsApp reply to ${quickTarget.sender}"
                        }
                    }
                    val (_, number) = resolveContactNumber(ctx, recipient)
                        ?: return@ToolDefinition "Could not find phone number for $recipient (check Contacts permission)"
                    val cleanDigits = formatWhatsAppPhoneDigits(number)
                    val waIntent = resolveWhatsAppSendIntent(ctx, cleanDigits, message)
                        ?: return@ToolDefinition "WhatsApp is not installed on this device. Say 'send SMS' if you want me to send a text message instead."
                    launchOrNotify(ctx, waIntent, "WhatsApp $recipient")
                },
            ),
        )

        register(
            ToolDefinition(
                name = "send_sms",
                description = "Send an SMS text message. NEVER call with placeholder or empty text — ask what to say first.",
                properties = listOf(
                    ToolProp("recipient", "string", "Contact name or phone number"),
                    ToolProp("message", "string", "Actual SMS text body from user"),
                ),
                needsConfirmation = true,
                shouldConfirm = { a -> !isMissingOrPlaceholderMessage(a.optString("message")) },
                confirmationPrompt = { a ->
                    "Send SMS to ${a.optString("recipient")}: '${a.optString("message")}'? Say yes or no."
                },
                executor = { ctx, a ->
                    val recipient = a.getString("recipient")
                    val message = a.optString("message").trim()
                    if (isMissingOrPlaceholderMessage(message)) {
                        return@ToolDefinition "MESSAGE_MISSING: Ask the user what SMS text they want to send to $recipient."
                    }
                    val quickTarget = NotificationCache.findReplyTarget(recipient)
                    if (quickTarget != null && quickTarget.appLabel == "SMS") {
                        if (NotificationCache.sendQuickReply(ctx, quickTarget, message)) {
                            return@ToolDefinition "Sent SMS quick reply to ${quickTarget.sender}"
                        }
                    }
                    val (_, number) = resolveContactNumber(ctx, recipient)
                        ?: return@ToolDefinition "Could not find phone number for $recipient"
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}"))
                        .putExtra("sms_body", message)
                    launchOrNotify(ctx, intent, "SMS $recipient")
                },
            ),
        )

        register(
            ToolDefinition(
                name = "set_reminder",
                description = "Save a timed or location-based reminder",
                properties = listOf(
                    ToolProp("title", "string", "What to remind about"),
                    ToolProp("minutes_from_now", "integer", "Optional minutes until reminder fires", required = false),
                    ToolProp("location_trigger", "string", "Optional place name for location reminder", required = false),
                ),
                executor = { ctx, a ->
                    val title = a.getString("title")
                    val mins = if (a.has("minutes_from_now") && !a.isNull("minutes_from_now")) a.optInt("minutes_from_now", 0) else 0
                    val loc = a.optString("location_trigger", "").takeIf { it.isNotBlank() }
                    val triggerMs = if (mins > 0) System.currentTimeMillis() + mins * 60_000L else null
                    LocalWorkspaceStore.get(ctx).addReminder(title, triggerMs, loc)
                    if (triggerMs != null) {
                        ReminderReceiver.schedule(ctx, title, triggerMs)
                    }
                    buildString {
                        append("Reminder saved: $title")
                        if (mins > 0) append(" in $mins minutes")
                        if (loc != null) append(" (at $loc)")
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "list_reminders",
                description = "List saved timed and location-based reminders",
                properties = emptyList(),
                executor = { ctx, _ ->
                    val list = LocalWorkspaceStore.get(ctx).getReminders()
                    if (list.isEmpty()) {
                        "No active reminders."
                    } else {
                        val fmt = SimpleDateFormat("h:mm a", Locale.US)
                        list.take(8).joinToString(" | ") { r ->
                            val timePart = r.triggerAtMs?.let { " at ${fmt.format(Date(it))}" }.orEmpty()
                            val locPart = r.locationHint?.let { " (place: $it)" }.orEmpty()
                            "${r.title}$timePart$locPart"
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "add_calendar_event",
                description = "Create a calendar event with optional time and location",
                properties = listOf(
                    ToolProp("title", "string", "Event title"),
                    ToolProp("minutes_from_now", "integer", "Minutes from now when event starts", required = false),
                    ToolProp("duration_minutes", "integer", "Event duration in minutes (default 30)", required = false),
                    ToolProp("location", "string", "Optional event location", required = false),
                ),
                executor = { ctx, a ->
                    val startMs = System.currentTimeMillis() + a.optInt("minutes_from_now", 60) * 60_000L
                    val durMs = a.optInt("duration_minutes", 30).coerceAtLeast(5) * 60_000L
                    val intent = Intent(Intent.ACTION_INSERT)
                        .setData(CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.Events.TITLE, a.getString("title"))
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + durMs)
                        .putExtra(CalendarContract.Events.EVENT_LOCATION, a.optString("location"))
                    launchOrNotify(ctx, intent, "Add calendar event")
                },
            ),
        )

        register(
            ToolDefinition(
                name = "toggle_flashlight",
                description = "Turn the phone camera flashlight torch on or off",
                properties = listOf(
                    ToolProp("enabled", "boolean", "true to turn flashlight on, false to turn off"),
                ),
                executor = { ctx, a ->
                    val enabled = a.getBoolean("enabled")
                    val cm = ctx.getSystemService(CameraManager::class.java)
                    val torchId = cm.cameraIdList.firstOrNull { id ->
                        val chars = cm.getCameraCharacteristics(id)
                        chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                            chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                    } ?: cm.cameraIdList.firstOrNull()
                    if (torchId == null) {
                        "No flashlight available on this device"
                    } else {
                        cm.setTorchMode(torchId, enabled)
                        if (enabled) "Flashlight turned on" else "Flashlight turned off"
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "device_settings_toggle",
                description = "Toggle Do Not Disturb (DND) or open Wi-Fi / Bluetooth quick panels",
                properties = listOf(
                    ToolProp("setting", "string", "One of: dnd, wifi, bluetooth"),
                    ToolProp("enabled", "boolean", "Desired state (true/false)"),
                ),
                executor = { ctx, a ->
                    val setting = a.getString("setting").lowercase()
                    val enabled = a.getBoolean("enabled")
                    when (setting) {
                        "dnd" -> {
                            val nm = ctx.getSystemService(NotificationManager::class.java)
                            if (!nm.isNotificationPolicyAccessGranted) {
                                launchOrNotify(
                                    ctx,
                                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                                    "Allow DND Access",
                                )
                                "permission_needed: Do Not Disturb access is needed. Posted settings prompt."
                            } else {
                                nm.setInterruptionFilter(
                                    if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL,
                                )
                                if (enabled) "Do Not Disturb turned on" else "Do Not Disturb turned off"
                            }
                        }
                        "wifi" -> {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                Intent(Settings.Panel.ACTION_WIFI)
                            } else {
                                Intent(Settings.ACTION_WIFI_SETTINGS)
                            }
                            launchOrNotify(ctx, intent, "Wi-Fi Panel")
                            "Android restricts silent Wi-Fi toggle; opened Wi-Fi panel."
                        }
                        "bluetooth" -> {
                            launchOrNotify(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth Settings")
                            "Opened Bluetooth settings."
                        }
                        else -> "Unsupported setting: $setting"
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "get_device_status",
                description = "Get current time, date, battery percentage, charging state, DND, and earbuds status",
                properties = emptyList(),
                executor = { ctx, _ ->
                    val now = SimpleDateFormat("EEE, MMM d, h:mm a", Locale.US).format(Date())
                    val bm = ctx.getSystemService(BatteryManager::class.java)
                    val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
                    val bIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    val status = bIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                    val nm = ctx.getSystemService(NotificationManager::class.java)
                    val dndOn = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
                    val buds = AudioRouter(ctx).getDiagnostics()
                    "Time: $now | Battery: $pct%${if (charging) " (charging)" else ""} | DND: ${if (dndOn) "on" else "off"} | Earbuds: ${buds.connectedBudsName ?: "not connected"}"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "run_routine",
                description = "Run a multi-step saved routine such as 'study mode', 'gym mode', or 'sleep mode'",
                properties = listOf(
                    ToolProp("name", "string", "Routine name (e.g. study mode)"),
                ),
                executor = { ctx, a ->
                    val name = a.getString("name")
                    val routine = LocalWorkspaceStore.get(ctx).findRoutine(name)
                        ?: return@ToolDefinition "Routine '$name' not found. Available: ${LocalWorkspaceStore.get(ctx).getRoutines().joinToString { it.name }}"
                    val outputs = routine.steps.map { step ->
                        "${step.toolName}: ${execute(ctx, step.toolName, step.args)}"
                    }
                    "Ran ${routine.name}: ${outputs.joinToString("; ")}"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "save_routine",
                description = "Save a custom multi-step voice routine",
                properties = listOf(
                    ToolProp("name", "string", "Short routine name (e.g. morning mode)"),
                    ToolProp("description", "string", "What the routine does"),
                    ToolProp("steps_json", "string", "JSON array of {toolName, args} objects"),
                ),
                executor = { ctx, a ->
                    val arr = JSONArray(a.getString("steps_json"))
                    val steps = (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        RoutineStep(o.getString("toolName"), o.optJSONObject("args") ?: JSONObject())
                    }
                    if (steps.isEmpty()) return@ToolDefinition "No valid steps provided"
                    val routine = CheviRoutine(a.getString("name"), a.getString("description"), steps)
                    LocalWorkspaceStore.get(ctx).saveRoutine(routine)
                    "Saved routine '${routine.name}' with ${steps.size} steps"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "save_note",
                description = "Save a quick note locally by voice",
                properties = listOf(
                    ToolProp("content", "string", "Note text to remember"),
                ),
                executor = { ctx, a ->
                    val note = LocalWorkspaceStore.get(ctx).addNote(a.getString("content"))
                    "Saved note: ${note.content}"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "search_notes",
                description = "Search or list saved quick notes",
                properties = listOf(
                    ToolProp("query", "string", "Keyword to search (empty returns recent notes)", required = false),
                ),
                executor = { ctx, a ->
                    val matches = LocalWorkspaceStore.get(ctx).searchNotes(a.optString("query", ""))
                    if (matches.isEmpty()) "No matching notes found." else matches.joinToString(" | ") { it.content }
                },
            ),
        )
    }

    private fun placePhoneCall(ctx: Context, target: String): String {
        val hasCall = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasCall) {
            return "permission_needed: Call Phone permission is required. Open Loom Settings and allow Calling & Contacts."
        }
        val match = resolveContactNumber(ctx, target)
            ?: return "contact not found for $target (check Contacts permission)"
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(match.second)}"))
        return launchOrNotify(ctx, intent, "Call ${match.first}")
    }

    private fun resolveContactNumber(ctx: Context, query: String): Pair<String, String>? {
        val trimmed = query.trim()
        val digitsOnly = trimmed.replace(Regex("[\\s\\-()]"), "")
        if (digitsOnly.matches(Regex("\\+?\\d{7,15}"))) {
            return trimmed to digitsOnly
        }
        val hasContacts = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasContacts) return null
        val q: Cursor? = ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
        )
        val normQuery = trimmed.lowercase().replace(Regex("\\s+"), "")
        return q?.use { cursor ->
            var partialMatch: Pair<String, String>? = null
            while (cursor.moveToNext()) {
                val name = cursor.getString(0) ?: continue
                val num = cursor.getString(1) ?: continue
                if (name.equals(trimmed, ignoreCase = true)) {
                    return@use name to num
                }
                val normName = name.lowercase().replace(Regex("\\s+"), "")
                if (partialMatch == null && (normName.contains(normQuery) || normQuery.contains(normName))) {
                    partialMatch = name to num
                }
            }
            partialMatch
        }
    }

    private fun playMusicInApp(ctx: Context, query: String, app: String): String =
        MediaControlHelper.playSearch(ctx, query, app) { intent, label -> launchOrNotify(ctx, intent, label) }

    private fun openMapsWithMode(ctx: Context, query: String, mode: String): String {
        val m = mode.trim().lowercase()
        val uri = when (m) {
            "walking" -> Uri.parse("google.navigation:q=${Uri.encode(query)}&mode=w")
            "driving" -> Uri.parse("google.navigation:q=${Uri.encode(query)}&mode=d")
            "transit" -> Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(query)}&travelmode=transit")
            else -> Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
        val finalIntent = if (intent.resolveActivity(ctx.packageManager) != null) intent else Intent(Intent.ACTION_VIEW, uri)
        return launchOrNotify(ctx, finalIntent, "Open Maps ($m)")
    }

    private fun register(def: ToolDefinition) {
        tools[def.name] = def
    }

    private fun isMissingOrPlaceholderMessage(raw: String): Boolean {
        val norm = raw.trim().lowercase()
        return norm.isBlank() ||
            norm in setOf("placeholder", "<message>", "message", "...", "none", "tbd", "insert message here")
    }

    private fun dispatchMediaKey(am: AudioManager, code: Int) {
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    /**
     * Android 10-14 restricts startActivity() from a background/foreground service when
     * no Activity is visible (BAL). We attempt startActivity first and fall back to a
     * tap-to-open notification with PendingIntent if Android blocks background launch.
     */
    private fun launchOrNotify(ctx: Context, intent: Intent, actionLabel: String): String {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val screenSvc = LoomAccessibilityService.instance
        val canLaunchDirectly = Settings.canDrawOverlays(ctx) || screenSvc != null || isAppInForeground(ctx)
        val launchCtx: Context = screenSvc ?: ctx
        if (!canLaunchDirectly) {
            postLaunchNotification(ctx, intent, actionLabel)
            return try {
                launchCtx.startActivity(intent)
                "$actionLabel requested (allow 'Display over other apps' or 'Loom Screen Control' for reliable switching from any app)"
            } catch (e: Exception) {
                CheviLogger.w("ToolRegistry", "Background startActivity blocked for $actionLabel", e)
                "Android blocked opening $actionLabel from background; posted a notification to tap (or allow Screen Control / Display over apps in Loom)."
            }
        }
        return try {
            launchCtx.startActivity(intent)
            "$actionLabel started"
        } catch (e: Exception) {
            CheviLogger.w("ToolRegistry", "startActivity failed for $actionLabel; posting notification", e)
            postLaunchNotification(ctx, intent, actionLabel)
            "Could not launch $actionLabel directly; posted a notification to tap."
        }
    }

    private fun isAppInForeground(ctx: Context): Boolean {
        val am = ctx.getSystemService(ActivityManager::class.java) ?: return true
        val procs = am.runningAppProcesses ?: return false
        return procs.any {
            it.processName == ctx.packageName &&
                it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        }
    }

    private fun postLaunchNotification(ctx: Context, intent: Intent, actionLabel: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("chevi_actions", "Loom Actions", NotificationManager.IMPORTANCE_HIGH),
        )
        val pi = PendingIntent.getActivity(
            ctx,
            actionLabel.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(ctx, "chevi_actions")
            .setSmallIcon(R.drawable.ic_chevi_mic)
            .setContentTitle(actionLabel)
            .setContentText("Tap to open $actionLabel")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(actionLabel.hashCode(), notif)
    }

    companion object {
        private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

        /**
         * Normalizes contact numbers into international digit-only form (without '+')
         * expected by WhatsApp's `whatsapp://send?phone=...` scheme.
         */
        fun formatWhatsAppPhoneDigits(rawNumber: String): String {
            val cleaned = rawNumber.replace(Regex("[^0-9+]"), "")
            return when {
                cleaned.startsWith("+") -> cleaned.drop(1)
                cleaned.length == 11 && cleaned.startsWith("0") -> "91${cleaned.drop(1)}"
                cleaned.length == 10 -> "91$cleaned"
                else -> cleaned
            }
        }

        fun buildWhatsAppSendUri(phoneDigits: String, message: String): String {
            val encodedPhone = java.net.URLEncoder.encode(phoneDigits, "UTF-8").replace("+", "%20")
            val encodedMsg = java.net.URLEncoder.encode(message, "UTF-8").replace("+", "%20")
            return "whatsapp://send?phone=$encodedPhone&text=$encodedMsg"
        }

        /**
         * Builds an Intent that opens WhatsApp / WhatsApp Business directly, never falling
         * back to an unscoped https:// URL that launches Chrome.
         */
        fun resolveWhatsAppSendIntent(ctx: Context, phoneDigits: String, message: String): Intent? {
            val pm = ctx.packageManager
            val nativeUri = Uri.parse(buildWhatsAppSendUri(phoneDigits, message))
            for (pkg in WHATSAPP_PACKAGES) {
                val candidate = Intent(Intent.ACTION_VIEW, nativeUri).setPackage(pkg)
                if (candidate.resolveActivity(pm) != null) return candidate
            }
            val nativeSchemeOnly = Intent(Intent.ACTION_VIEW, nativeUri)
            if (nativeSchemeOnly.resolveActivity(pm) != null) return nativeSchemeOnly

            val httpsUri = Uri.parse("https://api.whatsapp.com/send?phone=${Uri.encode(phoneDigits)}&text=${Uri.encode(message)}")
            for (pkg in WHATSAPP_PACKAGES) {
                val candidate = Intent(Intent.ACTION_VIEW, httpsUri).setPackage(pkg)
                if (candidate.resolveActivity(pm) != null) return candidate
            }

            val installedPkg = WHATSAPP_PACKAGES.firstOrNull { pm.getLaunchIntentForPackage(it) != null }
            return installedPkg?.let { Intent(Intent.ACTION_VIEW, nativeUri).setPackage(it) }
        }
    }
}
