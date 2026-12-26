package com.chevi.app.tools

import com.chevi.app.learn.LearnScreen
import com.chevi.app.learn.LearnStore

/**
 * Registers the "Learn Anything" student mentor & live Teacher Blackboard tools:
 * 1) learn_start_course: builds a complete zero-skip Chapter 1..N syllabus (master or custom >=10 ch).
 * 2) teach_on_board: writes headings, key points covering all chapter subtopics, live code/examples,
 *    box-arrow flow diagrams, and fetches Wikimedia/Wikipedia visual diagrams onto the Blackboard.
 * 3) learn_progress: advances strictly chapter-by-chapter, toggles syllabus/blackboard views, or saves notes.
 */
object LearnTools {
    fun registerAll(register: (ToolDefinition) -> Unit) {
        register(
            ToolDefinition(
                name = "learn_start_course",
                description = "Start or resume a complete first-to-end student course for any subject (e.g. Java, Python, DSA, SQL, Web/React, System Design) in the user's preferred language with zero skipped chapters.",
                properties = listOf(
                    ToolProp("subject", "string", "Subject name e.g. Java, Python, DSA, SQL, Physics"),
                    ToolProp("preferred_language", "string", "Language to teach in e.g. Telugu, Tenglish, Hindi, English", required = false),
                    ToolProp("chapters", "string", "Ordered full syllabus (>=10 chapters with subtopics e.g. '1. Intro & JVM: Bytecode, JDK\\n2. Variables & Data Types...'). Optional for built-in core subjects.", required = false),
                    ToolProp("fresh_start", "boolean", "Set true to reset completed chapter progress and start from Chapter 1", required = false),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val subject = a.getString("subject")
                    val lang = a.optString("preferred_language", store.state.value.preferredLanguage)
                    val chaptersRaw = a.optString("chapters", "")
                    val fresh = a.optBoolean("fresh_start", false)
                    val state = store.startCourse(subject, lang, chaptersRaw, freshStart = fresh)
                    store.markLessonTurnActive()

                    val chList = state.chapters.joinToString("\n") { ch ->
                        val status = if (ch.completed) "[DONE]" else if (ch.number == state.currentChapterNumber) "[NEXT]" else "[TODO]"
                        "$status Ch ${ch.number}: ${ch.title}" + if (ch.keyTopics.isNotBlank()) " (${ch.keyTopics})" else ""
                    }
                    val activeCh = state.chapters.firstOrNull { it.number == state.currentChapterNumber }
                    val activeLabel = activeCh?.let { "Chapter ${it.number}: ${it.title} [${it.keyTopics}]" } ?: "Chapter 1"
                    "Course '${state.courseTitle}' ready (${state.chapters.size} chapters, source=${state.syllabusSource}, lang=${state.preferredLanguage}). Full syllabus:\n$chList\n\nImmediately call teach_on_board for $activeLabel covering every listed subtopic with clear board_points, live_example, example_walkthrough, diagram_flow, and diagram_search_query, then explain cleanly in ${state.preferredLanguage}."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "teach_on_board",
                description = "Write a complete, rich, textbook-grade classroom lesson onto Loom's fullscreen Blackboard: 6 to 8 detailed board_points covering every chapter subtopic, a real-world analogy, a multi-line live code example with expected output, step-by-step walkthrough, flow diagram, internet diagram query, and a quick practice question.",
                properties = listOf(
                    ToolProp("lesson_title", "string", "Heading for the Blackboard e.g. 'Chapter 2: Variables, Data Types & Casting'"),
                    ToolProp("board_points", "string", "6 to 8 deep, thorough teaching points (definition, syntax, rules, edge cases, common pitfalls) covering EVERY subtopic, separated by newlines or '|'"),
                    ToolProp("analogy", "string", "Clear everyday real-world analogy helping the student visualize the concept", required = false),
                    ToolProp("live_example", "string", "Complete, well-commented multi-line runnable code or worked problem (6-18 lines)", required = false),
                    ToolProp("expected_output", "string", "Exact console output or final step result of the live_example", required = false),
                    ToolProp("example_walkthrough", "string", "Detailed line-by-line or step-by-step trace explaining how the live_example works", required = false),
                    ToolProp("practice_question", "string", "1 quick practice check or interview question on this chapter", required = false),
                    ToolProp("diagram_title", "string", "Short diagram heading e.g. 'JVM Execution Pipeline'", required = false),
                    ToolProp("diagram_flow", "string", "Box-and-arrow flow drawn directly on the Blackboard, e.g. 'Source (.java) -> javac -> Bytecode (.class) -> JVM -> Output' (separate branches with ';')", required = false),
                    ToolProp("diagram_search_query", "string", "English search phrase to fetch a clean reference diagram from Wikimedia/Wikipedia", required = false),
                    ToolProp("chapter_number", "integer", "Current chapter number being taught", required = false),
                    ToolProp("clear_previous", "boolean", "Clear previous chapter notes/diagrams if refining from scratch", required = false),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val chNum = if (a.has("chapter_number")) a.optInt("chapter_number") else null
                    store.beginLiveTeachingTurn(resetTranscript = true)
                    val updated = store.updateBoard(
                        chapterNumber = chNum,
                        lessonTitle = a.optString("lesson_title", ""),
                        boardPointsRaw = a.optString("board_points", ""),
                        analogy = a.optString("analogy", ""),
                        liveExampleCode = a.optString("live_example", ""),
                        expectedOutput = a.optString("expected_output", ""),
                        exampleWalkthrough = a.optString("example_walkthrough", ""),
                        practiceQuestion = a.optString("practice_question", ""),
                        diagramTitle = a.optString("diagram_title", ""),
                        diagramFlow = a.optString("diagram_flow", ""),
                        diagramSearchQuery = a.optString("diagram_search_query", ""),
                        clearPrevious = a.optBoolean("clear_previous", false),
                    )
                    val activeCh = updated.chapters.firstOrNull { it.number == updated.currentChapterNumber }
                    val subtopics = activeCh?.keyTopics?.takeIf { it.isNotBlank() }?.let { " | Required subtopics: $it" } ?: ""
                    val nextCh = updated.chapters.firstOrNull { !it.completed && it.number > updated.currentChapterNumber }
                    val nextHint = nextCh?.let { " | Next in order: Ch ${it.number} (${it.title})" } ?: ""
                    "Blackboard updated (rev=${updated.boardRevision}): '${updated.lessonTitle}' with ${updated.boardPoints.size} detailed chalk notes$subtopics$nextHint. Now explain this chapter warmly and clearly in ${updated.preferredLanguage} using the analogy and live example, then ask if they want another example or the next chapter."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "learn_progress",
                description = "Advance sequentially through the Learn Anything syllabus (never skipping chapters), switch between Syllabus and Blackboard views, save student notes, or fetch a clearer diagram.",
                properties = listOf(
                    ToolProp("action", "string", "One of: status, complete_chapter, next_chapter, jump_to_chapter, show_syllabus, show_board, save_note, fetch_diagram"),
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
                                store.markLessonTurnActive()
                                val topics = if (nextCh.keyTopics.isNotBlank()) " Subtopics to cover: ${nextCh.keyTopics}." else ""
                                val flow = if (nextCh.defaultDiagramFlow.isNotBlank()) " Suggested flow: ${nextCh.defaultDiagramFlow}." else ""
                                "Marked chapter complete ($doneCount/${all.size}). Next in order is Chapter ${nextCh.number}: ${nextCh.title}.$topics$flow Immediately call teach_on_board for Chapter ${nextCh.number} and teach it clearly in ${cur.preferredLanguage}."
                            } else {
                                "All ${all.size} chapters of ${cur.courseTitle} completed! Congratulate the student in ${cur.preferredLanguage} and offer a quick revision quiz."
                            }
                        }
                        "jump_to_chapter" -> {
                            val chNum = a.optInt("chapter_number", cur.currentChapterNumber)
                            val target = store.selectChapter(chNum, openBlackboard = true)
                            if (target != null) {
                                store.markLessonTurnActive()
                                val topics = if (target.keyTopics.isNotBlank()) " Subtopics: ${target.keyTopics}." else ""
                                "Switched to Chapter ${target.number}: ${target.title}.$topics Call teach_on_board for Chapter ${target.number} to display its chalk notes and visual diagram."
                            } else {
                                "Chapter $chNum not found in ${cur.courseTitle}."
                            }
                        }
                        "show_syllabus" -> {
                            store.setActiveScreen(LearnScreen.SYLLABUS)
                            val list = cur.chapters.joinToString("\n") {
                                val st = if (it.completed) "[DONE]" else if (it.number == cur.currentChapterNumber) "[CURRENT]" else "[TODO]"
                                "$st Ch ${it.number}: ${it.title} (${it.keyTopics})"
                            }
                            "Opened Subject Syllabus view for '${cur.courseTitle}':\n$list"
                        }
                        "show_board" -> {
                            store.setActiveScreen(LearnScreen.BLACKBOARD)
                            "Switched to Fullscreen Blackboard (${cur.lessonTitle.ifBlank { "Ch ${cur.currentChapterNumber}" }})."
                        }
                        "save_note" -> {
                            val text = a.optString("note_text", "").trim()
                            val saved = if (text.isNotBlank()) store.addStudentNote(text) else store.pinCurrentBoardToNotes()
                            if (saved != null) "Saved to Student Notepad under ${saved.chapterTitle}." else "Nothing to save to Student Notepad."
                        }
                        "fetch_diagram" -> {
                            val q = a.optString("query", cur.lessonTitle.ifBlank { cur.courseTitle })
                            store.fetchDiagramAsync(q, cur.currentChapterNumber)
                            "Fetching visual diagram from Wikimedia/Wikipedia for '$q' onto the Blackboard."
                        }
                        else -> {
                            if (cur.courseTitle.isBlank()) {
                                "No active course yet. Ask the user what subject and language they want to learn, then call learn_start_course."
                            } else {
                                val summaryList = cur.chapters.joinToString("\n") {
                                    val st = if (it.completed) "[DONE]" else if (it.number == cur.currentChapterNumber) "[CURRENT]" else "[TODO]"
                                    "$st Ch ${it.number}: ${it.title}" + if (it.keyTopics.isNotBlank()) " — ${it.keyTopics}" else ""
                                }
                                "Course '${cur.courseTitle}' (${cur.preferredLanguage}) at Chapter ${cur.currentChapterNumber}/${cur.chapters.size}:\n$summaryList"
                            }
                        }
                    }
                },
            ),
        )
    }
}
