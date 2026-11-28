package com.chevi.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class QuickNote(
    val id: String,
    val content: String,
    val createdAtMs: Long,
)

data class LocalReminder(
    val id: String,
    val title: String,
    val triggerAtMs: Long?,
    val locationHint: String?,
    val completed: Boolean = false,
)

data class RoutineStep(
    val toolName: String,
    val args: JSONObject,
)

data class CheviRoutine(
    val name: String,
    val description: String,
    val steps: List<RoutineStep>,
)

/**
 * Local persistent store for Phase 2 Quick Notes, Reminders (timed & location-based),
 * and multi-step Routines. Will migrate to Room in Phase 3.
 */
class LocalWorkspaceStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("chevi_workspace", Context.MODE_PRIVATE)

    init {
        ensureDefaultRoutines()
    }

    @Synchronized
    fun addNote(content: String): QuickNote {
        val note = QuickNote(UUID.randomUUID().toString(), content.trim(), System.currentTimeMillis())
        val list = getNotes().toMutableList()
        list.add(0, note)
        saveNotes(list.take(100))
        return note
    }

    @Synchronized
    fun searchNotes(query: String): List<QuickNote> {
        val q = query.trim().lowercase()
        val all = getNotes()
        if (q.isBlank()) return all.take(5)
        return all.filter { it.content.lowercase().contains(q) }.take(10)
    }

    @Synchronized
    fun getNotes(): List<QuickNote> {
        val raw = prefs.getString(KEY_NOTES, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            QuickNote(
                id = o.optString("id"),
                content = o.optString("content"),
                createdAtMs = o.optLong("createdAtMs"),
            )
        }
    }

    @Synchronized
    fun deleteAllNotes() {
        prefs.edit().putString(KEY_NOTES, "[]").apply()
    }

    private fun saveNotes(notes: List<QuickNote>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("content", n.content)
                    .put("createdAtMs", n.createdAtMs),
            )
        }
        prefs.edit().putString(KEY_NOTES, arr.toString()).apply()
    }

    @Synchronized
    fun addReminder(title: String, triggerAtMs: Long?, locationHint: String?): LocalReminder {
        val rem = LocalReminder(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            triggerAtMs = triggerAtMs,
            locationHint = locationHint?.trim()?.takeIf { it.isNotEmpty() },
        )
        val list = getReminders().toMutableList()
        list.add(0, rem)
        saveReminders(list.take(100))
        return rem
    }

    @Synchronized
    fun getReminders(includeCompleted: Boolean = false): List<LocalReminder> {
        val raw = prefs.getString(KEY_REMINDERS, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val all = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            LocalReminder(
                id = o.optString("id"),
                title = o.optString("title"),
                triggerAtMs = if (o.has("triggerAtMs") && !o.isNull("triggerAtMs")) o.getLong("triggerAtMs") else null,
                locationHint = o.optString("locationHint").takeIf { it.isNotBlank() },
                completed = o.optBoolean("completed", false),
            )
        }
        return if (includeCompleted) all else all.filter { !it.completed }
    }

    private fun saveReminders(list: List<LocalReminder>) {
        val arr = JSONArray()
        list.forEach { r ->
            val o = JSONObject()
                .put("id", r.id)
                .put("title", r.title)
                .put("completed", r.completed)
            if (r.triggerAtMs != null) o.put("triggerAtMs", r.triggerAtMs)
            if (!r.locationHint.isNullOrBlank()) o.put("locationHint", r.locationHint)
            arr.put(o)
        }
        prefs.edit().putString(KEY_REMINDERS, arr.toString()).apply()
    }

    @Synchronized
    fun saveRoutine(routine: CheviRoutine) {
        val list = getRoutines().filterNot { it.name.equals(routine.name, ignoreCase = true) }.toMutableList()
        list.add(0, routine)
        val arr = JSONArray()
        list.forEach { r ->
            val stepsArr = JSONArray()
            r.steps.forEach { st ->
                stepsArr.put(JSONObject().put("toolName", st.toolName).put("args", st.args))
            }
            arr.put(
                JSONObject()
                    .put("name", r.name)
                    .put("description", r.description)
                    .put("steps", stepsArr),
            )
        }
        prefs.edit().putString(KEY_ROUTINES, arr.toString()).apply()
    }

    @Synchronized
    fun findRoutine(name: String): CheviRoutine? {
        val q = name.trim().lowercase()
        val all = getRoutines()
        return all.firstOrNull { it.name.lowercase() == q }
            ?: all.firstOrNull { it.name.lowercase().contains(q) || q.contains(it.name.lowercase()) }
    }

    @Synchronized
    fun getRoutines(): List<CheviRoutine> {
        val raw = prefs.getString(KEY_ROUTINES, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val stepsArr = o.optJSONArray("steps") ?: JSONArray()
            val steps = buildList {
                for (j in 0 until stepsArr.length()) {
                    val s = stepsArr.optJSONObject(j) ?: continue
                    add(
                        RoutineStep(
                            toolName = s.optString("toolName"),
                            args = s.optJSONObject("args") ?: JSONObject(),
                        ),
                    )
                }
            }
            CheviRoutine(
                name = o.optString("name"),
                description = o.optString("description"),
                steps = steps,
            )
        }
    }

    private fun ensureDefaultRoutines() {
        if (prefs.contains(KEY_ROUTINES)) return
        saveRoutine(
            CheviRoutine(
                name = "sleep mode",
                description = "Turn on DND and set a 30 minute sleep timer",
                steps = listOf(
                    RoutineStep("device_settings_toggle", JSONObject().put("setting", "dnd").put("enabled", true)),
                    RoutineStep("set_timer", JSONObject().put("seconds", 1800).put("label", "Sleep")),
                ),
            ),
        )
        saveRoutine(
            CheviRoutine(
                name = "gym mode",
                description = "Play workout music and set a 45 minute timer",
                steps = listOf(
                    RoutineStep("play_music", JSONObject().put("query", "workout hype mix").put("app", "auto")),
                    RoutineStep("set_timer", JSONObject().put("seconds", 2700).put("label", "Workout")),
                ),
            ),
        )
        saveRoutine(
            CheviRoutine(
                name = "study mode",
                description = "Turn on DND, play lofi beats, and start a 25 minute Pomodoro timer",
                steps = listOf(
                    RoutineStep("device_settings_toggle", JSONObject().put("setting", "dnd").put("enabled", true)),
                    RoutineStep("play_music", JSONObject().put("query", "lofi study beats").put("app", "auto")),
                    RoutineStep("set_timer", JSONObject().put("seconds", 1500).put("label", "Study")),
                ),
            ),
        )
    }

    companion object {
        private const val KEY_NOTES = "notes_json"
        private const val KEY_REMINDERS = "reminders_json"
        private const val KEY_ROUTINES = "routines_json"

        @Volatile
        private var instance: LocalWorkspaceStore? = null

        fun get(context: Context): LocalWorkspaceStore =
            instance ?: synchronized(this) {
                instance ?: LocalWorkspaceStore(context).also { instance = it }
            }
    }
}
