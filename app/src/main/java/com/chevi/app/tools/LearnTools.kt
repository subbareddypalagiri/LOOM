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
                description = "Write a clean, super simple, beginner-friendly lesson onto Loom's Blackboard: 3 to 5 short clear bullet points in easy words, 1 tiny everyday analogy, 1 short live example (4-8 lines) with output, and 1 clean diagram.",
                properties = listOf(
                    ToolProp("lesson_title", "string", "Short clear heading e.g. 'Chapter 2: Variables & Data Types'"),
                    ToolProp("board_points", "string", "3 to 5 short, crystal-clear bullet points (max 15 words each, beginner-friendly simple words, zero jargon), separated by newlines or '|'"),
                    ToolProp("analogy", "string", "One short everyday real-life comparison (1 simple sentence)", required = false),
                    ToolProp("live_example", "string", "Short, simple, clean code snippet or worked example (4-8 lines max)", required = false),
                    ToolProp("expected_output", "string", "Short output of the example (1 line)", required = false),
                    ToolProp("example_walkthrough", "string", "Simple 1-2 sentence explanation of how the example works", required = false),
                    ToolProp("practice_question", "string", "Optional 1 quick check question (only when quizzing)", required = false),
                    ToolProp("diagram_title", "string", "Short diagram heading e.g. 'How Variables Work'", required = false),
                    ToolProp("diagram_flow", "string", "Clean 3-5 step flow drawn on the Blackboard, e.g. 'Write Code -> Compile -> Run -> Result'", required = false),
                    ToolProp("diagram_search_query", "string", "Simple English phrase to fetch 1 clean reference diagram image", required = false),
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
                    val nextCh = updated.chapters.firstOrNull { !it.completed && it.number > updated.currentChapterNumber }
                    val nextHint = nextCh?.let { " Next chapter: Ch ${it.number} (${it.title})." } ?: ""
                    "Blackboard updated (${updated.lessonTitle}). Explain the main idea + example simply in 2-3 natural ${updated.preferredLanguage} sentences like talking to a friend (no heavy jargon).$nextHint Ask simply if they want to go to the next topic."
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
