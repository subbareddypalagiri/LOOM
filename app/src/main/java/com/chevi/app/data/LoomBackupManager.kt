package com.chevi.app.data

import android.content.Context
import android.net.Uri
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.interview.InterviewStore
import com.chevi.app.learn.LearnStore
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-Kotlin JSON backup codec + Android SAF exporter/importer for Loom user data.
 * Intentionally excludes API keys and secrets so backup files are safe to store in Drive/WhatsApp.
 */
object LoomBackupCodec {
    const val FORMAT_VERSION = 1

    fun buildBackupJson(
        facts: List<FriendFact>,
        tasks: List<UserTask>,
        people: List<PersonNote>,
        journals: List<JournalEntry>,
        notes: List<QuickNote>,
        reminders: List<LocalReminder>,
        learnStateJson: String,
        interviewCvJson: String,
        interviewHistoryJson: String,
        interviewRounds: Int,
        interviewLanguage: String,
        exportedAtMs: Long = System.currentTimeMillis(),
    ): String {
        val root = JSONObject()
            .put("app", "Loom")
            .put("version", FORMAT_VERSION)
            .put("exported_at_ms", exportedAtMs)

        val factsArr = JSONArray()
        facts.forEach { f ->
            factsArr.put(
                JSONObject()
                    .put("category", f.category)
                    .put("key", f.key)
                    .put("value", f.value),
            )
        }
        root.put("facts", factsArr)

        val tasksArr = JSONArray()
        tasks.forEach { t ->
            tasksArr.put(
                JSONObject()
                    .put("title", t.title)
                    .put("category", t.category)
                    .put("done", t.done),
            )
        }
        root.put("tasks", tasksArr)

        val peopleArr = JSONArray()
        people.forEach { p ->
            peopleArr.put(
                JSONObject()
                    .put("name", p.name)
                    .put("relation", p.relation)
                    .put("last_topic", p.lastTopic),
            )
        }
        root.put("people", peopleArr)

        val journalArr = JSONArray()
        journals.forEach { j ->
            journalArr.put(
                JSONObject()
                    .put("mood", j.mood)
                    .put("summary", j.summary),
            )
        }
        root.put("journals", journalArr)

        val notesArr = JSONArray()
        notes.forEach { n ->
            notesArr.put(JSONObject().put("content", n.content))
        }
        root.put("quick_notes", notesArr)

        val remArr = JSONArray()
        reminders.forEach { r ->
            val o = JSONObject()
                .put("title", r.title)
                .put("completed", r.completed)
            if (r.triggerAtMs != null) o.put("trigger_at_ms", r.triggerAtMs)
            if (!r.locationHint.isNullOrBlank()) o.put("location_hint", r.locationHint)
            remArr.put(o)
        }
        root.put("reminders", remArr)

        if (learnStateJson.isNotBlank()) root.put("learn_state_json", learnStateJson)
        if (interviewCvJson.isNotBlank()) root.put("interview_cv_json", interviewCvJson)
        if (interviewHistoryJson.isNotBlank()) root.put("interview_history_json", interviewHistoryJson)
        root.put("interview_total_rounds", interviewRounds)
        root.put("interview_language", interviewLanguage)
        return root.toString(2)
    }

    data class ParsedBackup(
        val version: Int,
        val facts: List<Triple<String, String, String>>,
        val tasks: List<Triple<String, String, Boolean>>,
        val people: List<Triple<String, String, String>>,
        val journals: List<Pair<String, String>>,
        val quickNotes: List<String>,
        val reminders: List<LocalReminder>,
        val learnStateJson: String,
        val interviewCvJson: String,
        val interviewHistoryJson: String,
        val interviewRounds: Int,
        val interviewLanguage: String,
    )

    fun parseBackupJson(raw: String): ParsedBackup? = runCatching {
        val root = JSONObject(raw)
        if (!root.has("app") && !root.has("facts") && !root.has("learn_state_json")) return null

        val facts = buildList {
            val arr = root.optJSONArray("facts") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val k = o.optString("key").trim()
                val v = o.optString("value").trim()
                if (k.isNotBlank() && v.isNotBlank()) add(Triple(o.optString("category", "note"), k, v))
            }
        }
        val tasks = buildList {
            val arr = root.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isNotBlank()) add(Triple(title, o.optString("category", "general"), o.optBoolean("done", false)))
            }
        }
        val people = buildList {
            val arr = root.optJSONArray("people") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name").trim()
                val topic = o.optString("last_topic").trim()
                if (name.isNotBlank()) add(Triple(name, o.optString("relation", "friend"), topic))
            }
        }
        val journals = buildList {
            val arr = root.optJSONArray("journals") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val summary = o.optString("summary").trim()
                if (summary.isNotBlank()) add(o.optString("mood", "neutral") to summary)
            }
        }
        val quickNotes = buildList {
            val arr = root.optJSONArray("quick_notes") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i)?.optString("content")?.trim().orEmpty()
                if (c.isNotBlank()) add(c)
            }
        }
        val reminders = buildList {
            val arr = root.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isBlank()) continue
                add(
                    LocalReminder(
                        id = "",
                        title = title,
                        triggerAtMs = if (o.has("trigger_at_ms") && !o.isNull("trigger_at_ms")) o.getLong("trigger_at_ms") else null,
                        locationHint = o.optString("location_hint").takeIf { it.isNotBlank() },
                        completed = o.optBoolean("completed", false),
                    ),
                )
            }
        }
        ParsedBackup(
            version = root.optInt("version", 1),
            facts = facts,
            tasks = tasks,
            people = people,
            journals = journals,
            quickNotes = quickNotes,
            reminders = reminders,
            learnStateJson = root.optString("learn_state_json", ""),
            interviewCvJson = root.optString("interview_cv_json", ""),
            interviewHistoryJson = root.optString("interview_history_json", ""),
            interviewRounds = root.optInt("interview_total_rounds", 6).coerceIn(3, 12),
            interviewLanguage = root.optString("interview_language", "English").ifBlank { "English" },
        )
    }.getOrNull()
}

data class BackupSummary(val success: Boolean, val message: String)

object LoomBackupManager {
    fun exportToUri(context: Context, uri: Uri): BackupSummary = runCatching {
        val memDb = FriendMemoryDb.get(context)
        val workspace = LocalWorkspaceStore.get(context)
        val learnPrefs = context.getSharedPreferences("loom_learn_store", Context.MODE_PRIVATE)
        val intPrefs = context.getSharedPreferences("loom_interview_store", Context.MODE_PRIVATE)

        val facts = memDb.searchFacts("", limit = 500)
        val tasks = memDb.listTasks(includeCompleted = true, limit = 200)
        val people = memDb.listPeopleNotes(limit = 100)
        val journals = memDb.recentJournal(limit = 100)
        val notes = workspace.getNotes()
        val reminders = workspace.getReminders(includeCompleted = true)

        val json = LoomBackupCodec.buildBackupJson(
            facts = facts,
            tasks = tasks,
            people = people,
            journals = journals,
            notes = notes,
            reminders = reminders,
            learnStateJson = learnPrefs.getString("learn_board_state_v1", "").orEmpty(),
            interviewCvJson = intPrefs.getString("cv_profile_json", "").orEmpty(),
            interviewHistoryJson = intPrefs.getString("interview_history_json", "").orEmpty(),
            interviewRounds = intPrefs.getInt("interview_total_rounds", 6),
            interviewLanguage = intPrefs.getString("interview_language", "English").orEmpty().ifBlank { "English" },
        )
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: return BackupSummary(false, "Could not open destination file.")

        CheviLogger.i("Backup", "Exported backup (${facts.size} facts, ${tasks.size} tasks, ${notes.size} notes)")
        BackupSummary(true, "Backup saved (${facts.size} memories, ${tasks.size} tasks, ${notes.size} notes). API keys excluded for safety.")
    }.getOrElse { err ->
        CheviLogger.e("Backup", "Backup export failed", err)
        BackupSummary(false, "Backup failed: ${err.message ?: "unknown error"}")
    }

    fun importFromUri(context: Context, uri: Uri): BackupSummary = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: return BackupSummary(false, "Could not read selected file.")
        val parsed = LoomBackupCodec.parseBackupJson(raw)
            ?: return BackupSummary(false, "Invalid Loom backup file.")

        val memDb = FriendMemoryDb.get(context)
        val workspace = LocalWorkspaceStore.get(context)
        val existingTaskTitles = memDb.listTasks(includeCompleted = true, limit = 500).map { it.title.lowercase() }.toMutableSet()
        val existingNotes = workspace.getNotes().map { it.content.lowercase() }.toMutableSet()
        val existingRemTitles = workspace.getReminders(includeCompleted = true).map { "${it.title.lowercase()}:${it.triggerAtMs}" }.toMutableSet()
        val existingJournals = memDb.recentJournal(limit = 200).map { it.summary.lowercase() }.toMutableSet()

        parsed.facts.forEach { (cat, key, value) -> memDb.rememberFact(cat, key, value) }
        parsed.people.forEach { (name, rel, topic) -> memDb.upsertPersonNote(name, rel, topic) }

        var addedTasks = 0
        parsed.tasks.forEach { (title, cat, done) ->
            if (existingTaskTitles.add(title.lowercase())) {
                val created = memDb.addTask(title, cat)
                if (done) memDb.completeTask(created.id)
                addedTasks++
            }
        }
        parsed.journals.forEach { (mood, summary) ->
            if (existingJournals.add(summary.lowercase())) memDb.addJournal(mood, summary)
        }
        var addedNotes = 0
        parsed.quickNotes.forEach { content ->
            if (existingNotes.add(content.lowercase())) {
                workspace.addNote(content)
                addedNotes++
            }
        }
        val now = System.currentTimeMillis()
        parsed.reminders.forEach { rem ->
            val key = "${rem.title.lowercase()}:${rem.triggerAtMs}"
            if (existingRemTitles.add(key)) {
                workspace.addReminder(rem.title, rem.triggerAtMs, rem.locationHint)
                if (!rem.completed && rem.triggerAtMs != null && rem.triggerAtMs > now) {
                    runCatching { com.chevi.app.phone.ReminderReceiver.schedule(context, rem.title, rem.triggerAtMs) }
                }
            }
        }

        if (parsed.learnStateJson.isNotBlank()) {
            context.getSharedPreferences("loom_learn_store", Context.MODE_PRIVATE)
                .edit().putString("learn_board_state_v1", parsed.learnStateJson).commit()
            runCatching { LearnStore.get(context).reloadFromPrefs() }
        }
        val intPrefs = context.getSharedPreferences("loom_interview_store", Context.MODE_PRIVATE).edit()
        if (parsed.interviewCvJson.isNotBlank()) intPrefs.putString("cv_profile_json", parsed.interviewCvJson)
        if (parsed.interviewHistoryJson.isNotBlank()) intPrefs.putString("interview_history_json", parsed.interviewHistoryJson)
        intPrefs.putInt("interview_total_rounds", parsed.interviewRounds)
        intPrefs.putString("interview_language", parsed.interviewLanguage)
        intPrefs.commit()
        runCatching { InterviewStore.get(context).reloadFromPrefs() }

        CheviLogger.i("Backup", "Imported backup (${parsed.facts.size} facts, $addedTasks tasks, $addedNotes notes)")
        BackupSummary(true, "Restored ${parsed.facts.size} memories, $addedTasks tasks, $addedNotes notes, plus Learn & Interview data.")
    }.getOrElse { err ->
        CheviLogger.e("Backup", "Backup restore failed", err)
        BackupSummary(false, "Restore failed: ${err.message ?: "unknown error"}")
    }
}
