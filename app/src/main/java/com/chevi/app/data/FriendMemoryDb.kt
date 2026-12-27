package com.chevi.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class FriendFact(
    val id: Long,
    val category: String,
    val key: String,
    val value: String,
    val updatedMs: Long,
)

data class JournalEntry(
    val id: Long,
    val mood: String,
    val summary: String,
    val createdMs: Long,
)

data class StudyCard(
    val id: Long,
    val topic: String,
    val question: String,
    val answer: String,
    val mastery: Int,
)

data class UserTask(
    val id: Long,
    val title: String,
    val category: String,
    val done: Boolean,
    val createdMs: Long,
)

data class PersonNote(
    val id: Long,
    val name: String,
    val relation: String,
    val lastTopic: String,
    val updatedMs: Long,
)

data class ExpenseEntry(
    val id: Long,
    val amount: Double,
    val category: String,
    val note: String,
    val splitWith: String,
    val createdMs: Long,
)

data class HabitStreak(
    val id: Long,
    val habitKey: String,
    val name: String,
    val streakCount: Int,
    val lastDay: String,
)

/**
 * Persistent Phase 3 SQLite memory store for Chevi's long-term AI friendship:
 * remembers personal facts, people, preferences, daily mood journals, flashcards,
 * context profile (commute/gym/study/sleep/normal), default city, and SOS contact.
 */
class FriendMemoryDb private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE friend_facts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                fact_key TEXT NOT NULL UNIQUE,
                fact_value TEXT NOT NULL,
                updated_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE journal_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                mood TEXT NOT NULL,
                summary TEXT NOT NULL,
                created_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE study_cards (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                topic TEXT NOT NULL,
                question TEXT NOT NULL,
                answer TEXT NOT NULL,
                mastery INTEGER NOT NULL DEFAULT 0,
                last_reviewed_ms INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE user_state (
                state_key TEXT PRIMARY KEY,
                state_value TEXT NOT NULL
            )
            """.trimIndent(),
        )
        createTasksTable(db)
        createPeopleTable(db)
        createExpensesAndHabitsTables(db)
        seedDefaultStudyCards(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createTasksTable(db)
        }
        if (oldVersion < 3) {
            createPeopleTable(db)
        }
        if (oldVersion < 4) {
            createExpensesAndHabitsTables(db)
        }
    }

    private fun createExpensesAndHabitsTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS expense_ledger (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount REAL NOT NULL,
                category TEXT NOT NULL DEFAULT 'general',
                note TEXT NOT NULL,
                split_with TEXT NOT NULL DEFAULT '',
                created_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS habit_streaks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                habit_key TEXT NOT NULL UNIQUE,
                habit_name TEXT NOT NULL,
                streak_count INTEGER NOT NULL DEFAULT 0,
                last_day TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
    }

    private fun createTasksTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'general',
                done INTEGER NOT NULL DEFAULT 0,
                created_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    private fun createPeopleTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS people_notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                person_key TEXT NOT NULL UNIQUE,
                display_name TEXT NOT NULL,
                relation TEXT NOT NULL DEFAULT 'friend',
                last_topic TEXT NOT NULL,
                updated_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    @Synchronized
    fun rememberFact(category: String, key: String, value: String) {
        val normKey = key.trim().lowercase().replace(Regex("\\s+"), "_")
        val normCat = category.trim().lowercase().ifBlank { "other" }
        val cv = ContentValues().apply {
            put("category", normCat)
            put("fact_key", normKey)
            put("fact_value", value.trim())
            put("updated_ms", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("friend_facts", null, cv, SQLiteDatabase.CONFLICT_REPLACE)

        // Convenience auto-sync if user mentions their city
        if (normKey.contains("city") || normKey == "location" || normKey == "hometown") {
            setState(STATE_DEFAULT_CITY, value.trim())
        }
    }

    @Synchronized
    fun searchFacts(query: String = "", limit: Int = 15): List<FriendFact> {
        val q = query.trim().lowercase()
        val sql: String
        val args: Array<String>?
        if (q.isBlank()) {
            sql = "SELECT id, category, fact_key, fact_value, updated_ms FROM friend_facts ORDER BY updated_ms DESC LIMIT ?"
            args = arrayOf(limit.toString())
        } else {
            sql = "SELECT id, category, fact_key, fact_value, updated_ms FROM friend_facts WHERE LOWER(fact_key) LIKE ? OR LOWER(fact_value) LIKE ? OR LOWER(category) LIKE ? ORDER BY updated_ms DESC LIMIT ?"
            val p = "%$q%"
            args = arrayOf(p, p, p, limit.toString())
        }
        val list = mutableListOf<FriendFact>()
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(FriendFact(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4)))
            }
        }
        return list
    }

    @Synchronized
    fun countFacts(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM friend_facts", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    @Synchronized
    fun deleteFactById(id: Long) {
        writableDatabase.delete("friend_facts", "id = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun clearAllMemories() {
        writableDatabase.delete("friend_facts", null, null)
        writableDatabase.delete("journal_entries", null, null)
    }

    @Synchronized
    fun addJournal(mood: String, summary: String) {
        val cv = ContentValues().apply {
            put("mood", mood.trim().ifBlank { "neutral" })
            put("summary", summary.trim())
            put("created_ms", System.currentTimeMillis())
        }
        writableDatabase.insert("journal_entries", null, cv)
    }

    @Synchronized
    fun recentJournal(limit: Int = 5): List<JournalEntry> {
        val list = mutableListOf<JournalEntry>()
        readableDatabase.rawQuery(
            "SELECT id, mood, summary, created_ms FROM journal_entries ORDER BY created_ms DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                list.add(JournalEntry(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)))
            }
        }
        return list
    }

    @Synchronized
    fun addStudyCard(topic: String, question: String, answer: String) {
        val cv = ContentValues().apply {
            put("topic", topic.trim().ifBlank { "General" })
            put("question", question.trim())
            put("answer", answer.trim())
            put("mastery", 0)
            put("last_reviewed_ms", 0L)
        }
        writableDatabase.insert("study_cards", null, cv)
    }

    @Synchronized
    fun nextStudyCard(topic: String = ""): StudyCard? {
        val q = topic.trim()
        val cursor = if (q.isBlank()) {
            readableDatabase.rawQuery(
                "SELECT id, topic, question, answer, mastery FROM study_cards ORDER BY mastery ASC, last_reviewed_ms ASC LIMIT 1",
                null,
            )
        } else {
            readableDatabase.rawQuery(
                "SELECT id, topic, question, answer, mastery FROM study_cards WHERE LOWER(topic) LIKE ? ORDER BY mastery ASC, last_reviewed_ms ASC LIMIT 1",
                arrayOf("%${q.lowercase()}%"),
            )
        }
        return cursor.use { c ->
            if (!c.moveToFirst()) null else StudyCard(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4))
        }
    }

    @Synchronized
    fun markCardReviewed(cardId: Long, correct: Boolean) {
        val delta = if (correct) 1 else 0
        writableDatabase.execSQL(
            "UPDATE study_cards SET mastery = MAX(0, mastery + ?), last_reviewed_ms = ? WHERE id = ?",
            arrayOf(delta, System.currentTimeMillis(), cardId),
        )
    }

    @Synchronized
    fun listStudyTopics(): List<String> {
        val topics = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT topic, COUNT(*) FROM study_cards GROUP BY topic ORDER BY COUNT(*) DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                topics.add("${c.getString(0)} (${c.getInt(1)})")
            }
        }
        return topics
    }

    @Synchronized
    fun countStudyCards(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM study_cards", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    @Synchronized
    fun setState(key: String, value: String) {
        val cv = ContentValues().apply {
            put("state_key", key)
            put("state_value", value)
        }
        writableDatabase.insertWithOnConflict("user_state", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    fun getState(key: String, default: String = ""): String =
        readableDatabase.rawQuery(
            "SELECT state_value FROM user_state WHERE state_key = ?",
            arrayOf(key),
        ).use { c -> if (c.moveToFirst()) c.getString(0) else default }

    fun getContextProfile(): String = getState(STATE_CONTEXT_PROFILE, "normal").ifBlank { "normal" }

    fun setContextProfile(profile: String) {
        setState(STATE_CONTEXT_PROFILE, profile.trim().lowercase().ifBlank { "normal" })
    }

    fun getSosContact(): Pair<String, String>? {
        val name = getState(STATE_SOS_NAME, "")
        val phone = getState(STATE_SOS_PHONE, "")
        return if (phone.isNotBlank()) (name.ifBlank { "Emergency Contact" } to phone) else null
    }

    fun setSosContact(name: String, phone: String) {
        setState(STATE_SOS_NAME, name.trim())
        setState(STATE_SOS_PHONE, phone.trim())
    }

    fun buildMemoryPromptContext(): String {
        val facts = searchFacts(limit = 12)
        val people = listPeopleNotes(limit = 6)
        val journals = recentJournal(limit = 2)
        val tasks = listTasks(includeCompleted = false, limit = 6)
        if (facts.isEmpty() && people.isEmpty() && journals.isEmpty() && tasks.isEmpty()) return ""
        return buildString {
            if (facts.isNotEmpty()) {
                append("Long-term memories about the user: ")
                append(facts.joinToString("; ") { "${it.key.replace('_', ' ')}: ${it.value}" })
                append(". ")
            }
            if (people.isNotEmpty()) {
                append("People notes: ")
                append(people.joinToString("; ") { "${it.name} (${it.relation}): ${it.lastTopic}" })
                append(". ")
            }
            if (tasks.isNotEmpty()) {
                append("Open tasks: ")
                append(tasks.joinToString("; ") { "#${it.id} ${it.title}" })
                append(". ")
            }
            if (journals.isNotEmpty()) {
                append("Recent check-in notes: ")
                append(journals.joinToString("; ") { "[${it.mood}] ${it.summary}" })
                append(". ")
            }
        }
    }

    @Synchronized
    fun addTask(title: String, category: String = "general"): UserTask {
        val cleanTitle = title.trim()
        val cleanCat = category.trim().lowercase().ifBlank { "general" }
        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("title", cleanTitle)
            put("category", cleanCat)
            put("done", 0)
            put("created_ms", now)
        }
        val id = writableDatabase.insert("user_tasks", null, cv)
        return UserTask(id, cleanTitle, cleanCat, false, now)
    }

    @Synchronized
    fun listTasks(includeCompleted: Boolean = false, limit: Int = 15): List<UserTask> {
        val sql = if (includeCompleted) {
            "SELECT id, title, category, done, created_ms FROM user_tasks ORDER BY done ASC, created_ms DESC LIMIT ?"
        } else {
            "SELECT id, title, category, done, created_ms FROM user_tasks WHERE done = 0 ORDER BY created_ms DESC LIMIT ?"
        }
        val out = mutableListOf<UserTask>()
        readableDatabase.rawQuery(sql, arrayOf(limit.toString())).use { c ->
            while (c.moveToNext()) {
                out.add(UserTask(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3) == 1, c.getLong(4)))
            }
        }
        return out
    }

    @Synchronized
    fun completeTask(taskId: Long? = null, titleQuery: String = ""): UserTask? {
        val match = findTask(taskId, titleQuery, onlyPending = true) ?: return null
        writableDatabase.execSQL("UPDATE user_tasks SET done = 1 WHERE id = ?", arrayOf(match.id))
        return match.copy(done = true)
    }

    @Synchronized
    fun deleteTask(taskId: Long? = null, titleQuery: String = ""): UserTask? {
        val match = findTask(taskId, titleQuery, onlyPending = false) ?: return null
        writableDatabase.delete("user_tasks", "id = ?", arrayOf(match.id.toString()))
        return match
    }

    @Synchronized
    fun clearCompletedTasks(): Int = writableDatabase.delete("user_tasks", "done = 1", null)

    private fun findTask(taskId: Long?, titleQuery: String, onlyPending: Boolean): UserTask? {
        val all = listTasks(includeCompleted = !onlyPending, limit = 30)
        if (taskId != null && taskId > 0L) {
            all.firstOrNull { it.id == taskId }?.let { return it }
        }
        val q = titleQuery.trim().lowercase()
        if (q.isBlank()) return all.firstOrNull()
        return all.firstOrNull { it.title.lowercase() == q }
            ?: all.firstOrNull { it.title.lowercase().contains(q) || q.contains(it.title.lowercase()) }
    }

    private fun seedDefaultStudyCards(db: SQLiteDatabase) {
        val defaults = listOf(
            Triple("Interview Prep", "What is the CAP theorem in distributed systems?", "A distributed system can guarantee at most two of Consistency, Availability, and Partition tolerance at once."),
            Triple("Interview Prep", "Difference between TCP and UDP?", "TCP is connection-oriented and guarantees ordered reliable delivery; UDP is connectionless, faster, and suited for real-time audio/video."),
            Triple("Interview Prep", "Explain HTTP idempotency with an example.", "An operation is idempotent if repeating it yields the same server state as calling it once, like GET, PUT, or DELETE, unlike POST."),
            Triple("Spoken English", "Give a natural polite way to disagree in a meeting.", "Say: 'I see your point, though from another angle we could also look at...'"),
            Triple("Spoken English", "Better way to say 'I am very tired today' naturally?", "You can say 'I am completely drained today' or 'It has been a long day, I am worn out.'"),
        )
        defaults.forEach { (topic, q, a) ->
            val cv = ContentValues().apply {
                put("topic", topic)
                put("question", q)
                put("answer", a)
                put("mastery", 0)
                put("last_reviewed_ms", 0L)
            }
            db.insert("study_cards", null, cv)
        }
    }

    @Synchronized
    fun upsertPersonNote(name: String, relation: String = "friend", lastTopic: String): PersonNote {
        val cleanName = name.trim()
        val key = cleanName.lowercase().replace(Regex("\\s+"), " ")
        val cleanRel = relation.trim().ifBlank { "friend" }
        val cleanTopic = lastTopic.trim()
        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("person_key", key)
            put("display_name", cleanName)
            put("relation", cleanRel)
            put("last_topic", cleanTopic)
            put("updated_ms", now)
        }
        writableDatabase.insertWithOnConflict("people_notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        return findPersonNote(cleanName) ?: PersonNote(0L, cleanName, cleanRel, cleanTopic, now)
    }

    @Synchronized
    fun findPersonNote(query: String): PersonNote? {
        val q = query.trim().lowercase()
        if (q.isBlank()) return null
        readableDatabase.rawQuery(
            "SELECT id, display_name, relation, last_topic, updated_ms FROM people_notes WHERE person_key = ? OR LOWER(display_name) LIKE ? ORDER BY updated_ms DESC LIMIT 1",
            arrayOf(q, "%$q%"),
        ).use { c ->
            return if (!c.moveToFirst()) null else PersonNote(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4))
        }
    }

    @Synchronized
    fun listPeopleNotes(limit: Int = 12): List<PersonNote> {
        val out = mutableListOf<PersonNote>()
        readableDatabase.rawQuery(
            "SELECT id, display_name, relation, last_topic, updated_ms FROM people_notes ORDER BY updated_ms DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                out.add(PersonNote(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4)))
            }
        }
        return out
    }

    @Synchronized
    fun addExpense(amount: Double, category: String, note: String, splitWith: String = ""): ExpenseEntry {
        val cleanCat = category.trim().lowercase().ifBlank { "general" }
        val cleanNote = note.trim().ifBlank { cleanCat }
        val cleanSplit = splitWith.trim()
        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("amount", amount)
            put("category", cleanCat)
            put("note", cleanNote)
            put("split_with", cleanSplit)
            put("created_ms", now)
        }
        val id = writableDatabase.insert("expense_ledger", null, cv)
        return ExpenseEntry(id, amount, cleanCat, cleanNote, cleanSplit, now)
    }

    @Synchronized
    fun listExpensesSince(sinceMs: Long, limit: Int = 50): List<ExpenseEntry> {
        val out = mutableListOf<ExpenseEntry>()
        readableDatabase.rawQuery(
            "SELECT id, amount, category, note, split_with, created_ms FROM expense_ledger WHERE created_ms >= ? ORDER BY created_ms DESC LIMIT ?",
            arrayOf(sinceMs.toString(), limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                out.add(ExpenseEntry(c.getLong(0), c.getDouble(1), c.getString(2), c.getString(3), c.getString(4), c.getLong(5)))
            }
        }
        return out
    }

    @Synchronized
    fun clearExpenses(): Int = writableDatabase.delete("expense_ledger", null, null)

    @Synchronized
    fun checkInHabit(name: String, todayKey: String, yesterdayKey: String): HabitStreak {
        val clean = name.trim()
        val key = clean.lowercase().replace(Regex("\\s+"), "_")
        val existing = readableDatabase.rawQuery(
            "SELECT id, habit_name, streak_count, last_day FROM habit_streaks WHERE habit_key = ? LIMIT 1",
            arrayOf(key),
        ).use { c ->
            if (c.moveToFirst()) HabitStreak(c.getLong(0), key, c.getString(1), c.getInt(2), c.getString(3)) else null
        }
        val nextStreak = computeNextStreak(
            lastDay = existing?.lastDay.orEmpty(),
            todayKey = todayKey,
            yesterdayKey = yesterdayKey,
            currentStreak = existing?.streakCount ?: 0,
        )
        val cv = ContentValues().apply {
            put("habit_key", key)
            put("habit_name", existing?.name ?: clean)
            put("streak_count", nextStreak)
            put("last_day", todayKey)
        }
        writableDatabase.insertWithOnConflict("habit_streaks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        return HabitStreak(existing?.id ?: 0L, key, existing?.name ?: clean, nextStreak, todayKey)
    }

    @Synchronized
    fun listHabitStreaks(limit: Int = 15): List<HabitStreak> {
        val out = mutableListOf<HabitStreak>()
        readableDatabase.rawQuery(
            "SELECT id, habit_key, habit_name, streak_count, last_day FROM habit_streaks ORDER BY streak_count DESC, habit_name ASC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                out.add(HabitStreak(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3), c.getString(4)))
            }
        }
        return out
    }

    companion object {
        private const val DB_NAME = "chevi_friend_memory.db"
        private const val DB_VERSION = 4
        const val STATE_CONTEXT_PROFILE = "context_profile"
        const val STATE_DEFAULT_CITY = "default_city"
        const val STATE_SOS_NAME = "sos_name"
        const val STATE_SOS_PHONE = "sos_phone"
        const val STATE_HOME_PLACE = "home_place"
        const val STATE_WALK_SESSION_START = "walk_session_start"
        const val STATE_PARK_SPOT = "park_spot"
        const val STATE_PARK_AT_MS = "park_at_ms"

        fun computeNextStreak(lastDay: String, todayKey: String, yesterdayKey: String, currentStreak: Int): Int =
            when (lastDay) {
                todayKey -> currentStreak.coerceAtLeast(1)
                yesterdayKey -> currentStreak + 1
                else -> 1
            }

        @Volatile
        private var instance: FriendMemoryDb? = null

        fun get(context: Context): FriendMemoryDb =
            instance ?: synchronized(this) {
                instance ?: FriendMemoryDb(context).also { instance = it }
            }
    }
}
