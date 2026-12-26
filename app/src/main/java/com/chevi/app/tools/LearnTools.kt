package com.chevi.app.tools

import com.chevi.app.learn.LearnAnythingParser
import com.chevi.app.learn.LearnRevisionStore
import com.chevi.app.learn.LearnScreen
import com.chevi.app.learn.LearnSearchIndex
import com.chevi.app.learn.LearnStore

/**
 * Registers the "Learn Anything" student mentor & live Teacher Blackboard tools:
 * 1) learn_start_course: builds a complete zero-skip Chapter 1..N syllabus (master or custom >=10 ch).
 * 2) teach_on_board: writes structured notes, expert step-by-step Deep Explanation sketches,
 *    interactive visual Canvas diagrams (memory/branch/trace/compare/tree), live examples, and quizzes.
 * 3) learn_quiz: populates & opens the interactive Blackboard Quiz Lab with conceptual + trace MCQs.
 * 4) learn_progress: advances strictly chapter-by-chapter, toggles syllabus/blackboard views, or saves notes.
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
                description = "Write a clear, deep, master-teacher lesson onto Loom's Blackboard: structured key points, analogy, live code example + trace, main visual Canvas sketch, step-by-step Deep Explanation sketches, and chapter MCQs.",
                properties = listOf(
                    ToolProp("lesson_title", "string", "Clear heading e.g. 'Chapter 2: Variables & Memory Model'"),
                    ToolProp("board_points", "string", "4-6 clear structured teaching points explaining WHAT & WHY cleanly (zero jargon walls), separated by newlines or '|'"),
                    ToolProp("analogy", "string", "Crystal-clear real-world mental model comparison", required = false),
                    ToolProp("live_example", "string", "Clean practical code snippet or worked trace example", required = false),
                    ToolProp("expected_output", "string", "Exact output of the example", required = false),
                    ToolProp("example_walkthrough", "string", "Step-by-step line-by-line explanation of how the example runs internally", required = false),
                    ToolProp("practice_question", "string", "Optional quick reflection question", required = false),
                    ToolProp("diagram_title", "string", "Short diagram heading e.g. 'Stack vs Heap Memory Layout'", required = false),
                    ToolProp("diagram_flow", "string", "Clean step flow drawn on the Blackboard, e.g. 'Declare -> Allocate -> Assign -> Execute'", required = false),
                    ToolProp("sketch_json", "string", "JSON object for Canvas sketch: {kind:'MEMORY_MAP|FLOW_BRANCH|ARRAY_TRACE|COMPARE_SPLIT|GRAPH_TREE|FLOW_PIPELINE',title,left_header,right_header,boxes:[{label,detail,zone,active}],arrows:[{from,to,label,dashed}],footer}", required = false),
                    ToolProp("deep_steps", "string", "JSON array of 3-5 progressive expert teaching steps: [{step,title,headline,intuition,under_the_hood,watch_out,code_trace,sketch:{kind,title,left_header,right_header,boxes,arrows,footer}}]", required = false),
                    ToolProp("quiz_json", "string", "JSON array of 3-4 chapter MCQs: [{question,code_snippet,options:[4 strings],correct_index:0,explanation}]", required = false),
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
                        sketchJson = a.optString("sketch_json", ""),
                        deepStepsJson = a.optString("deep_steps", ""),
                        quizJson = a.optString("quiz_json", ""),
                    )
                    val nextCh = updated.chapters.firstOrNull { !it.completed && it.number > updated.currentChapterNumber }
                    val nextHint = nextCh?.let { " Next chapter: Ch ${it.number} (${it.title})." } ?: ""
                    "Blackboard updated (${updated.lessonTitle}) with ${updated.deepSteps.size} visual deep steps and ${updated.quizQuestions.size} quiz questions. Teach the concept warmly and thoroughly in ${updated.preferredLanguage} like an expert mentor — explain WHY it works, trace memory/flow internally, and guide them through the sketches without rushing.$nextHint"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "learn_deep_module",
                description = "Open Loom's full 45-65 min Deep Learn Chapter Masterclass (every single sub-lesson, rule, code trace, mistake & interview Q&A) for a specific chapter and optional sub-lesson index.",
                properties = listOf(
                    ToolProp("chapter_number", "integer", "Chapter number to open in Deep Learn mode", required = false),
                    ToolProp("sub_lesson_index", "integer", "0-based sub-lesson index inside the chapter", required = false),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val cur = store.state.value
                    val chNum = a.optInt("chapter_number", cur.currentChapterNumber).coerceAtLeast(1)
                    store.openDeepLearnChapter(chNum, autoStartFirst = true)
                    if (a.has("sub_lesson_index")) {
                        store.selectDeepLearnSubModule(a.optInt("sub_lesson_index", 0))
                    }
                    val dl = store.state.value.deepLearn
                    val activeSub = dl.subModules.getOrNull(dl.activeSubModuleIndex)
                    "Opened Deep Learn Masterclass for Chapter ${dl.chapterNumber}: '${dl.chapterTitle}' (~${dl.totalMinutes} min across ${dl.subModules.size} full sub-lessons). Active: '${activeSub?.title ?: "Lesson 1"}' (~${activeSub?.estimatedMinutes ?: 8}m). Teach this exact sub-lesson patiently and thoroughly in ${cur.preferredLanguage} with zero skipped details."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "learn_search",
                description = "Search instantaneously across all 19 B.Tech subjects, 251 chapters, and ~1,500 sub-chapters and optionally jump directly to the best matching sub-chapter.",
                properties = listOf(
                    ToolProp("query", "string", "Keyword or topic e.g. 'HashMap collision', 'Banker algorithm', 'K-Map', 'Transformer attention'"),
                    ToolProp("open_top", "boolean", "If true, immediately opens the top matching sub-chapter in Deep Learn mode", required = false),
                ),
                executor = { ctx, a ->
                    val q = a.getString("query")
                    val hits = LearnSearchIndex.search(q, maxResults = 5)
                    if (hits.isEmpty()) {
                        "No exact sub-chapter match found for '$q'."
                    } else {
                        val openTop = a.optBoolean("open_top", true)
                        if (openTop) {
                            val top = hits.first()
                            val store = LearnStore.get(ctx)
                            store.loadMasterSyllabusForSubject(top.courseTitle, store.state.value.preferredLanguage)
                            store.openDeepLearnChapter(top.chapterNumber, autoStartFirst = true, initialSubIndex = top.subIndex)
                        }
                        val summary = hits.take(3).joinToString("; ") { "${it.courseTitle} -> ${it.title}" }
                        if (openTop) "Opened top match '${hits.first().title}' in ${hits.first().courseTitle}. Other hits: $summary"
                        else "Top matches for '$q': $summary"
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "learn_cheat_sheet",
                description = "Generate a crisp one-page exam revision cheat sheet for the active or requested chapter.",
                properties = listOf(
                    ToolProp("chapter_number", "integer", "Optional chapter number", required = false),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val s = store.state.value
                    val chNum = a.optInt("chapter_number", s.currentChapterNumber)
                    val ch = s.chapters.firstOrNull { it.number == chNum }
                    LearnRevisionStore.get(ctx).generateCheatSheetAsync(
                        courseTitle = s.courseTitle.ifBlank { "Java Programming" },
                        chapterNumber = chNum,
                        chapterTitle = ch?.title ?: s.lessonTitle.ifBlank { "Chapter $chNum" },
                        keyTopics = ch?.keyTopics.orEmpty(),
                        language = s.preferredLanguage,
                    )
                    "Generating a 1-page exam Cheat Sheet for Chapter $chNum (${ch?.title ?: s.lessonTitle}). Open 'Cheat Sheet' in the Learn tab to view or export PDF."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "learn_quiz",
                description = "Populate and open the interactive Blackboard Quiz Lab with concept and code-trace MCQs for the current chapter.",
                properties = listOf(
                    ToolProp("questions_json", "string", "Optional JSON array of 3-5 MCQs: [{question,code_snippet,options:[4 items],correct_index:0,explanation}]. If omitted, auto-generates for the active chapter.", required = false),
                ),
                executor = { ctx, a ->
                    val store = LearnStore.get(ctx)
                    val raw = a.optString("questions_json", "")
                    val parsed = LearnAnythingParser.parseQuizQuestions(raw)
                    if (parsed.isNotEmpty()) {
                        store.setQuizQuestions(parsed, openPanel = true)
                        "Opened Blackboard Quiz Lab with ${parsed.size} interactive questions! Let the student tap through the options or answer out loud."
                    } else {
                        store.generateQuizAsync(forceRefresh = true)
                        "Generating interactive Blackboard Quiz questions for '${store.state.value.lessonTitle.ifBlank { store.state.value.courseTitle }}' and opening the Quiz Lab."
                    }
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
