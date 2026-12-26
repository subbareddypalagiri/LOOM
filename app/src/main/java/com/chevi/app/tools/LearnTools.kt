package com.chevi.app.tools

import com.chevi.app.learn.LearnStore

/**
 * Registers the "Learn Anything" student mentor & live Teacher Notepad tools:
 * 1) learn_start_course: sets up complete first-to-end chapters with zero skipped topics.
 * 2) teach_on_board: writes teacher bullet points, live code/examples, step-flow diagrams,
 *    and fetches real Wikimedia/Wikipedia diagrams onto Loom's built-in Teacher Notepad.
 * 3) learn_progress: advances chapter-by-chapter in order, pins notes, or fetches diagrams.
 */
object LearnTools {
    fun registerAll(register: (ToolDefinition) -> Unit) {
        register(
            ToolDefinition(
                name = "learn_start_course",
                description = "Start a complete first-to-end student learning course for any subject (e.g. Java, Python, DSA, SQL, Physics) in the user's preferred language and publish the full chapter roadmap to the Teacher Notepad.",
                properties = listOf(
                    ToolProp("subject", "string", "Subject name e.g. Java, Python OOP, Data Structures"),
                    ToolProp("preferred_language", "string", "Language to teach in e.g. Telugu, Tenglish, Hindi, English", required = false),
                    ToolProp("chapters", "string", "Ordered full syllabus from basics to advanced (numbered lines or JSON array, e.g. '1. Intro & JVM\\n2. Variables & Data Types\\n3. Loops & Control Flow...')"),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val subject = a.getString("subject")
                    val lang = a.optString("preferred_language", store.state.value.preferredLanguage)
                    val chaptersRaw = a.optString("chapters", "")
                    val state = store.startCourse(subject, lang, chaptersRaw)
                    val firstTitle = state.chapters.firstOrNull()?.title ?: "Chapter 1"
                    "Course '${state.courseTitle}' created with ${state.chapters.size} complete chapters in ${state.preferredLanguage}. Immediately call teach_on_board for Chapter 1 ($firstTitle) with clear points, a live example, diagram_flow, and diagram_search_query, then explain Chapter 1 clearly in ${state.preferredLanguage}."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "teach_on_board",
                description = "Write a live lesson onto Loom's in-built Teacher Notepad just like a classroom board: key points, live example code/problem, clear walkthrough, a box-and-arrow diagram_flow, and optional internet diagram fetch.",
                properties = listOf(
                    ToolProp("lesson_title", "string", "Heading for the Teacher Board e.g. 'Chapter 2: Variables & Memory'"),
                    ToolProp("board_points", "string", "Key teacher points separated by newlines or '|'"),
                    ToolProp("live_example", "string", "Concrete live code snippet or worked real-world numerical example", required = false),
                    ToolProp("example_walkthrough", "string", "Clear line-by-line or real-life analogy explaining the example", required = false),
                    ToolProp("diagram_title", "string", "Short diagram heading e.g. 'How Java Code Runs'", required = false),
                    ToolProp("diagram_flow", "string", "Box-and-arrow flow drawn directly on the Teacher Board, e.g. 'Source (.java) -> javac -> Bytecode (.class) -> JVM -> Output' (separate branches with ';')", required = false),
                    ToolProp("diagram_search_query", "string", "English search phrase to fetch a clean reference diagram & summary from Wikimedia/Wikipedia e.g. 'Java Virtual Machine architecture'", required = false),
                    ToolProp("chapter_number", "integer", "Current chapter number being taught", required = false),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val chNum = if (a.has("chapter_number")) a.optInt("chapter_number") else null
                    val updated = store.updateBoard(
                        chapterNumber = chNum,
                        lessonTitle = a.optString("lesson_title", ""),
                        boardPointsRaw = a.optString("board_points", ""),
                        liveExampleCode = a.optString("live_example", ""),
                        exampleWalkthrough = a.optString("example_walkthrough", ""),
                        diagramTitle = a.optString("diagram_title", ""),
                        diagramFlow = a.optString("diagram_flow", ""),
                        diagramSearchQuery = a.optString("diagram_search_query", ""),
                    )
                    "Teacher Board updated (${updated.lessonTitle}) with ${updated.boardPoints.size} board points, example, and visual diagram. Explain this clearly to the user in ${updated.preferredLanguage} and check if they want another example or next chapter."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "learn_progress",
                description = "Advance chapter-by-chapter through the Learn Anything syllabus in order, check remaining chapters, save student notes, or fetch a clearer diagram.",
                properties = listOf(
                    ToolProp("action", "string", "One of: status, complete_chapter, next_chapter, jump_to_chapter, save_note, fetch_diagram"),
                    ToolProp("chapter_number", "integer", "Chapter number for complete_chapter or jump_to_chapter", required = false),
                    ToolProp("note_text", "string", "Note text to save when action is save_note", required = false),
                    ToolProp("query", "string", "Topic query when action is fetch_diagram", required = false),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val cur = store.state.value
                    when (a.optString("action", "status").trim().lowercase()) {
                        "complete_chapter", "next_chapter" -> {
                            val ch = if (a.has("chapter_number")) a.optInt("chapter_number") else null
                            val (nextCh, all) = store.completeChapterAndNext(ch)
                            val doneCount = all.count { it.completed }
                            if (nextCh != null) {
                                "Marked chapter complete ($doneCount/${all.size}). Next in order is Chapter ${nextCh.number}: ${nextCh.title}. Call teach_on_board for Chapter ${nextCh.number} and teach it clearly."
                            } else {
                                "All ${all.size} chapters of ${cur.courseTitle} completed! Congratulate the student and offer a quick revision quiz."
                            }
                        }
                        "jump_to_chapter" -> {
                            val chNum = a.optInt("chapter_number", cur.currentChapterNumber)
                            val target = store.selectChapter(chNum)
                            if (target != null) {
                                "Switched to Chapter ${target.number}: ${target.title}. Call teach_on_board to show its notes and diagram."
                            } else {
                                "Chapter $chNum not found in ${cur.courseTitle}."
                            }
                        }
                        "save_note" -> {
                            val text = a.optString("note_text", "").trim()
                            val saved = if (text.isNotBlank()) store.addStudentNote(text) else store.pinCurrentBoardToNotes()
                            if (saved != null) "Saved to Student Notepad under ${saved.chapterTitle}." else "Nothing to save to Student Notepad."
                        }
                        "fetch_diagram" -> {
                            val q = a.optString("query", cur.lessonTitle.ifBlank { cur.courseTitle })
                            store.fetchDiagramAsync(q)
                            "Fetching visual diagram from Wikimedia/Wikipedia for '$q' onto the Teacher Notepad."
                        }
                        else -> {
                            if (cur.courseTitle.isBlank()) {
                                "No active course yet. Ask the user what subject and language they want to learn, then call learn_start_course."
                            } else {
                                val remaining = cur.chapters.filter { !it.completed }.joinToString(", ") { "Ch ${it.number}: ${it.title}" }
                                "Course '${cur.courseTitle}' (${cur.preferredLanguage}) at Chapter ${cur.currentChapterNumber}/${cur.chapters.size}. Remaining: $remaining"
                            }
                        }
                    }
                },
            ),
        )
    }
}
