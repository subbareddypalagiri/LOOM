package com.chevi.app.learn

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.chevi.app.brain.LlmRequestContext
import com.chevi.app.brain.LlmStreamEvent
import com.chevi.app.brain.RoutingLlmClient
import com.chevi.app.data.SettingsStore
import com.chevi.app.data.UsageTracker
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

enum class LearnScreen {
    SYLLABUS,
    BLACKBOARD,
    DEEP_LEARN,
}

enum class BoardBlockKind {
    HEADING,
    POINT,
    CODE,
    WALKTHROUGH,
    DIAGRAM,
    TRANSCRIPT,
}

data class BoardRenderItem(
    val id: String,
    val kind: BoardBlockKind,
    val text: String,
    val index: Int = 0,
)

data class LearnChapter(
    val number: Int,
    val title: String,
    val keyTopics: String = "",
    val completed: Boolean = false,
    val defaultDiagramFlow: String = "",
    val defaultDiagramQuery: String = "",
)

data class StudentNote(
    val id: Long,
    val chapterNumber: Int,
    val chapterTitle: String,
    val text: String,
    val createdMs: Long,
)

enum class SketchKind {
    FLOW_PIPELINE,
    MEMORY_MAP,
    FLOW_BRANCH,
    ARRAY_TRACE,
    COMPARE_SPLIT,
    GRAPH_TREE,
}

data class SketchBox(
    val label: String,
    val detail: String = "",
    val zone: String = "main",
    val active: Boolean = false,
)

data class SketchArrow(
    val fromIndex: Int,
    val toIndex: Int,
    val label: String = "",
    val dashed: Boolean = false,
)

data class ChalkSketchSpec(
    val kind: SketchKind = SketchKind.FLOW_PIPELINE,
    val title: String = "",
    val leftHeader: String = "",
    val rightHeader: String = "",
    val boxes: List<SketchBox> = emptyList(),
    val arrows: List<SketchArrow> = emptyList(),
    val footerNote: String = "",
) {
    val isNotEmpty: Boolean get() = boxes.isNotEmpty()
}

data class DeepStep(
    val stepNumber: Int,
    val title: String,
    val headline: String,
    val intuition: String,
    val underTheHood: String = "",
    val watchOut: String = "",
    val codeTrace: String = "",
    val sketch: ChalkSketchSpec = ChalkSketchSpec(),
)

data class LearnQuizQuestion(
    val question: String,
    val codeSnippet: String = "",
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

data class DeepLearnSubModule(
    val index: Int,
    val title: String,
    val estimatedMinutes: Int,
    val focusAreas: String,
    val completed: Boolean = false,
)

data class DeepLearnRule(
    val term: String,
    val detail: String,
)

data class DeepLearnExample(
    val label: String,
    val code: String,
    val output: String,
    val trace: String,
)

data class DeepLearnDetail(
    val subModuleIndex: Int,
    val title: String,
    val estimatedMinutes: Int,
    val whyItMatters: String,
    val fullExplanation: String,
    val rules: List<DeepLearnRule> = emptyList(),
    val examples: List<DeepLearnExample> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val interviewQa: List<Pair<String, String>> = emptyList(),
    val sketch: ChalkSketchSpec = ChalkSketchSpec(),
    val source: String = "starter",
)

data class DeepLearnChapterState(
    val chapterNumber: Int = 1,
    val chapterTitle: String = "",
    val totalMinutes: Int = 55,
    val subModules: List<DeepLearnSubModule> = emptyList(),
    val activeSubModuleIndex: Int = 0,
    val detailsByIndex: Map<Int, DeepLearnDetail> = emptyMap(),
    val loadingSubModuleIndex: Int? = null,
    val error: String = "",
)

data class MasterSyllabusTemplate(
    val id: String,
    val displayTitle: String,
    val aliases: Set<String>,
    val chapters: List<LearnChapter>,
)

data class LearnBoardState(
    val courseTitle: String = "",
    val preferredLanguage: String = "Telugu",
    val activeScreen: LearnScreen = LearnScreen.SYLLABUS,
    val syllabusSource: String = "",
    val chapters: List<LearnChapter> = emptyList(),
    val currentChapterNumber: Int = 1,
    val lessonTitle: String = "",
    val boardPoints: List<String> = emptyList(),
    val analogy: String = "",
    val liveExampleCode: String = "",
    val expectedOutput: String = "",
    val exampleWalkthrough: String = "",
    val practiceQuestion: String = "",
    val diagramTitle: String = "",
    val diagramFlow: String = "",
    val mainSketch: ChalkSketchSpec = ChalkSketchSpec(),
    val deepSteps: List<DeepStep> = emptyList(),
    val activeDeepStepIndex: Int = 0,
    val isGeneratingDeep: Boolean = false,
    val quizQuestions: List<LearnQuizQuestion> = emptyList(),
    val quizCurrentIndex: Int = 0,
    val quizSelectedAnswers: Map<Int, Int> = emptyMap(),
    val isGeneratingQuiz: Boolean = false,
    val isQuizOpen: Boolean = false,
    val deepLearn: DeepLearnChapterState = DeepLearnChapterState(),
    val completedDeepSubKeys: Set<String> = emptySet(),
    val diagramImagePath: String = "",
    val diagramImageUrl: String = "",
    val diagramCaption: String = "",
    val internetSummary: String = "",
    val diagramStatus: String = "",
    val isFetchingDiagram: Boolean = false,
    val boardRevision: Long = 0L,
    val liveBoardTranscript: String = "",
    val boardQueue: List<BoardRenderItem> = emptyList(),
    val isTeachingLive: Boolean = false,
    val lastBoardError: String = "",
    val studentNotes: List<StudentNote> = emptyList(),
    val updatedAtMs: Long = 0L,
)

data class FetchedDiagramInfo(
    val imageUrl: String,
    val caption: String,
    val summary: String,
)

/**
 * Built-in verified full-coverage syllabi so students never face missing chapters
 * across major subjects, plus a structured 10-chapter template for custom topics.
 */
object MasterSyllabusCatalog {
    val featuredPresets: List<String> = listOf(
        "Java",
        "Python",
        "C & C++",
        "DSA",
        "Operating Systems",
        "Computer Networks",
        "SQL",
        "COA",
        "Discrete Math & TOC",
        "Compiler Design",
        "AI & ML",
        "Deep Learning & GenAI",
        "Web / React",
        "System Design",
        "Software Engineering",
        "Cloud & Kubernetes",
        "Cybersecurity",
        "Kotlin & Android",
        "Digital & Embedded",
    )

    private val templates: List<MasterSyllabusTemplate> = listOf(
        MasterSyllabusTemplate(
            id = "java",
            displayTitle = "Java Programming",
            aliases = setOf("java", "core java", "java programming", "java complete", "java full course"),
            chapters = listOf(
                LearnChapter(1, "Intro, JDK/JRE & JVM Architecture", "Compilation, Bytecode, JVM, Platform Independence", false, "Source (.java) -> javac Compiler -> Bytecode (.class) -> JVM ClassLoader -> Execution", "Java virtual machine architecture"),
                LearnChapter(2, "Variables, Data Types & Type Casting", "Primitives, Wrapper Classes, Implicit & Explicit Casting", false, "byte/short/int/long -> float/double -> char/boolean -> Heap References", "Java primitive data types"),
                LearnChapter(3, "Operators & Expressions", "Arithmetic, Relational, Logical, Bitwise, Ternary, Precedence", false, "Operands -> Unary/Binary Operators -> Precedence Rules -> Evaluated Result", "Operator precedence"),
                LearnChapter(4, "Input/Output & Control Flow", "Scanner I/O, if-else-if, nested if, switch expressions", false, "Input (Scanner) -> Condition Check -> True Branch / False Branch -> Switch Match", "Control flow flowchart"),
                LearnChapter(5, "Loops & Jump Statements", "for, while, do-while, enhanced for-each, break, continue", false, "Init Counter -> Loop Condition -> Body Execution -> Update -> Repeat/Break", "For loop flowchart"),
                LearnChapter(6, "Methods, Parameters & Recursion", "Method Signatures, Overloading, Call Stack, Recursion Base Case", false, "Caller Frame -> Push Arguments -> Stack Execution -> Return Value -> Pop Frame", "Call stack recursion"),
                LearnChapter(7, "Arrays & 2D Matrices", "1D Arrays, Memory Layout, 2D Matrices, Arrays Utility", false, "Array Reference -> Contiguous Heap Slots [0..n-1] -> Indexed O(1) Access", "Array data structure"),
                LearnChapter(8, "Strings, String Pool & StringBuilder", "Immutability, String Constant Pool, StringBuilder, Common Methods", false, "String Literal -> String Pool Reuse; new String() -> Heap Object; StringBuilder -> Mutable Buffer", "String interning"),
                LearnChapter(9, "OOP: Classes, Objects & Constructors", "Fields, Methods, this Keyword, Constructor Overloading, Encapsulation", false, "Class Blueprint -> new Constructor() -> Heap Object State -> Getters/Setters", "Object oriented programming"),
                LearnChapter(10, "Inheritance & Polymorphism", "extends, super, Method Overriding, Runtime Dynamic Dispatch", false, "Parent Class -> Child extends Parent -> @Override Method -> Runtime JVM Dispatch", "Inheritance object oriented programming"),
                LearnChapter(11, "Abstraction, Interfaces & Enums", "Abstract Classes, Interfaces, Default Methods, Records, Enums", false, "Interface Contract -> Concrete Implements -> Polymorphic Service Swap", "Interface computing"),
                LearnChapter(12, "Exception Handling & Try-With-Resources", "Checked vs Unchecked, try-catch-finally, throw/throws, Custom Exceptions", false, "try Block -> Exception Thrown -> catch Handler -> finally / AutoCloseable", "Exception handling"),
                LearnChapter(13, "Collections Framework & Generics", "List, Set, Map, Queue, ArrayList vs LinkedList, HashMap Internals", false, "Collection<T> -> List (ArrayList) / Set (HashSet) / Map (HashMap Buckets)", "Java collections framework"),
                LearnChapter(14, "File I/O, Lambdas & Streams API", "Files/BufferedReader, Functional Interfaces, map/filter/reduce, Optional", false, "Source Collection -> stream() -> filter() -> map() -> collect(Result)", "Stream pipeline"),
                LearnChapter(15, "Multithreading, Concurrency & Capstone", "Thread Lifecycle, Runnable, synchronized, ExecutorService, Mini Project", false, "NEW -> RUNNABLE -> RUNNING -> BLOCKED/WAITING -> TERMINATED", "Thread lifecycle state"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "python",
            displayTitle = "Python Programming",
            aliases = setOf("python", "core python", "python programming", "python full course"),
            chapters = listOf(
                LearnChapter(1, "Python Setup, Interpreter & Bytecode", "CPython VM, REPL, Scripts, Indentation Rules", false, "Source (.py) -> Parser/Compiler -> Bytecode (.pyc) -> PVM Execution", "Python programming interpreter"),
                LearnChapter(2, "Variables, Dynamic Typing & Primitives", "int, float, str, bool, None, type(), id()", false, "Variable Name -> Reference Pointer -> PyObject (Type + Value)", "Dynamic typing memory model"),
                LearnChapter(3, "Operators, Strings & Formatting", "Arithmetic, Slicing, f-strings, String Methods", false, "String[start:stop:step] -> Slice Extraction -> f-string Output", "String slicing"),
                LearnChapter(4, "Conditionals & Truthy/Falsy Logic", "if/elif/else, match-case, Logical Operators, Identity vs Equality", false, "Input -> if Condition -> elif Check -> else Fallback", "Conditional flowchart"),
                LearnChapter(5, "Loops & Comprehensions", "for/range, while, enumerate, zip, List/Dict Comprehensions", false, "Iterable -> Loop Variable -> Optional Filter -> Transformed List", "Iteration flowchart"),
                LearnChapter(6, "Functions, Scope & Lambdas", "def, *args/**kwargs, LEGB Scope, lambda, map/filter", false, "Arguments -> Local Scope -> Return / Yield -> Enclosing/Global Lookup", "Function call stack"),
                LearnChapter(7, "Lists & Tuples", "Mutable vs Immutable, Slicing, Sorting, Unpacking", false, "List [Mutable Dynamic Array] vs Tuple (Immutable Fixed Record)", "Dynamic array data structure"),
                LearnChapter(8, "Dictionaries & Sets", "Hash Tables, O(1) Lookup, Dict Methods, Set Algebra", false, "Key -> hash(key) -> Bucket Index -> Value O(1) Lookup", "Hash table diagram"),
                LearnChapter(9, "Modules, Packages & Virtual Environments", "import, __name__ == '__main__', pip, venv", false, "Project -> venv Isolated Deps -> Import Module Cache (sys.modules)", "Modular programming"),
                LearnChapter(10, "File I/O, JSON & CSV Handling", "with open(), Read/Write Modes, json, csv", false, "Open Context Manager -> Read/Parse Buffer -> Auto Close File", "JSON data interchange"),
                LearnChapter(11, "Exceptions & Logging", "try/except/else/finally, raise, Custom Errors, logging module", false, "try Block -> except SpecificError -> finally Cleanup", "Exception handling"),
                LearnChapter(12, "OOP & Dataclasses", "class, __init__, self, Inheritance, @dataclass, dunder methods", false, "Class Blueprint -> __init__(self) -> Instance Methods & Inheritance", "Object oriented programming"),
                LearnChapter(13, "Iterators, Generators & Decorators", "yield, Lazy Evaluation, Closures, @decorator Wrapping", false, "Wrapper(@fn) -> Before Hook -> Original fn() -> After Hook", "Coroutine generator yield"),
                LearnChapter(14, "Type Hints, Testing & Async Basics", "typing, pytest assertions, async/await Event Loop, Mini Project", false, "Event Loop -> await I/O Coroutine -> Suspend & Resume Tasks", "Event loop asynchronous"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "dsa",
            displayTitle = "Data Structures & Algorithms",
            aliases = setOf("dsa", "data structures", "algorithms", "data structures and algorithms"),
            chapters = listOf(
                LearnChapter(1, "Asymptotic Analysis & Big-O", "Time & Space Complexity, Big-O, Omega, Amortized Cost", false, "Input Size n -> Growth Rate O(1) < O(log n) < O(n) < O(n log n) < O(n^2)", "Time complexity Big O notation"),
                LearnChapter(2, "Arrays, Two Pointers & Sliding Window", "Prefix Sums, Two Pointers, Fixed/Variable Sliding Window", false, "Left Pointer -> [Active Window] <- Right Pointer -> Shrink/Expand", "Sliding window algorithm"),
                LearnChapter(3, "Strings & Pattern Matching", "Frequency Maps, Anagrams, Palindromes, KMP Intuition", false, "Pattern -> Prefix/LPS Table -> Linear Scan Without Re-comparing", "Knuth Morris Pratt algorithm"),
                LearnChapter(4, "Searching & Sorting Algorithms", "Binary Search on Answer, Merge Sort, Quick Sort, Stability", false, "Sorted Array -> Compare Mid -> Discard Half Space -> O(log n)", "Binary search algorithm"),
                LearnChapter(5, "Recursion & Backtracking", "Recursion Trees, Subsets, Permutations, N-Queens Constraint Pruning", false, "Choose Candidate -> Explore Recurse -> Prune/Unchoose Backtrack", "Backtracking search tree"),
                LearnChapter(6, "Linked Lists & Fast-Slow Pointers", "Singly/Doubly Lists, Reversal, Cycle Detection, Merge Lists", false, "Head -> [Data|Next] -> [Data|Next] -> Null; Slow 1x vs Fast 2x", "Linked list diagram"),
                LearnChapter(7, "Stacks, Queues & Monotonic Patterns", "LIFO/FIFO, Deque, Next Greater Element, Min Stack", false, "Push onto Stack -> Pop While Violating Monotonic Order -> Answer", "Stack queue data structure"),
                LearnChapter(8, "Hashing, Maps & Sets", "Collision Resolution, Two Sum, Subarray Sum = K", false, "Key -> Hash Function -> Bucket Slot -> Constant-Time Lookup", "Hash table collision"),
                LearnChapter(9, "Binary Trees & Traversals", "DFS (Pre/In/Post), BFS Level Order, Diameter & LCA", false, "Root -> Left Subtree / Right Subtree -> Queue for BFS Level Order", "Binary tree traversal"),
                LearnChapter(10, "BST, Heaps & Priority Queues", "BST Invariant, Min/Max Heap, Heapify, Top-K Elements", false, "Parent Node -> Smaller/Equal Child Heap -> O(log n) Extract Top", "Binary heap tree"),
                LearnChapter(11, "Tries & Disjoint Set (Union-Find)", "Prefix Tree Autocomplete, Path Compression, Union by Rank", false, "Root -> Character Edges -> Word End Flag; Find() with Path Compression", "Trie data structure"),
                LearnChapter(12, "Graphs: BFS, DFS & Topological Sort", "Adjacency Lists, Connected Components, Cycle Detection, Kahn's", false, "Source Vertex -> Visited Set -> Queue (BFS) / Stack (DFS) -> Neighbors", "Breadth first search graph"),
                LearnChapter(13, "Shortest Paths & Minimum Spanning Tree", "Dijkstra Priority Queue, Bellman-Ford, Kruskal/Prim MST", false, "Source (dist=0) -> Min-Heap Edge Relax -> Shortest Path Tree", "Dijkstra algorithm"),
                LearnChapter(14, "Greedy & Dynamic Programming", "Greedy Choice vs 1D/2D DP, Memoization vs Tabulation, Knapsack/LCS", false, "Overlapping Subproblems -> Memo Cache Table -> Optimal Substructure", "Dynamic programming table"),
                LearnChapter(15, "Bit Manipulation & Interview Strategy", "XOR Tricks, Bitmasks, Pattern Recognition Framework", false, "Bitmask State -> AND/OR/XOR Transition -> O(1) Bit Ops", "Bitwise operation"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "sql",
            displayTitle = "SQL & Databases",
            aliases = setOf("sql", "dbms", "databases", "mysql", "postgresql", "database"),
            chapters = listOf(
                LearnChapter(1, "RDBMS Fundamentals & ACID", "Tables, Keys, Schema, Atomicity, Consistency, Isolation, Durability", false, "Entities -> Tables & Primary/Foreign Keys -> ACID Transactions", "Relational database diagram"),
                LearnChapter(2, "DDL & Table Constraints", "CREATE, ALTER, DROP, PRIMARY/FOREIGN KEY, UNIQUE, CHECK", false, "Schema Blueprint -> DDL Constraints -> Referential Integrity", "Database schema keys"),
                LearnChapter(3, "DML: INSERT, UPDATE & DELETE", "Safe Mutations, Batch Inserts, Returning, Soft Deletes", false, "Write Query -> Constraint Check -> WAL Log -> Updated Row", "SQL database workflow"),
                LearnChapter(4, "SELECT Filtering, Sorting & Pagination", "WHERE, LIKE, IN, BETWEEN, ORDER BY, LIMIT/OFFSET", false, "FROM -> WHERE -> SELECT -> ORDER BY -> LIMIT Execution Order", "SQL query execution"),
                LearnChapter(5, "Scalar Functions, NULL & CASE", "COALESCE, NULL Semantics, String/Date Math, CASE WHEN", false, "Raw Column -> NULL Guard (COALESCE) -> Conditional CASE Transform", "SQL data transformation"),
                LearnChapter(6, "Aggregations, GROUP BY & HAVING", "COUNT/SUM/AVG/MIN/MAX, Grouping Buckets, HAVING vs WHERE", false, "Filtered Rows -> GROUP BY Buckets -> Aggregate -> HAVING Filter", "SQL aggregation group by"),
                LearnChapter(7, "JOINs Mastery (INNER, LEFT, SELF, CROSS)", "Visual Venn Relationships, Multi-Table Joins, Anti-Joins", false, "Left Table + Right Table -> ON Match Condition -> Joined Result Rows", "SQL joins Venn diagram"),
                LearnChapter(8, "Subqueries & CTEs (WITH)", "Scalar/Correlated Subqueries, EXISTS vs IN, Readable CTEs", false, "WITH BaseCTE AS (...) -> Outer Query Reads Clean Virtual Table", "Common table expression SQL"),
                LearnChapter(9, "Window Functions (RANK, LAG, LEAD)", "OVER (PARTITION BY ... ORDER BY ...), Running Totals, Top-N per Group", false, "Partition Slice -> Sort Window -> Compute Rank / Running Sum", "SQL window function"),
                LearnChapter(10, "Normalization & ER Modeling", "1NF, 2NF, 3NF, BCNF, Avoiding Redundancy & Anomalies", false, "Unnormalized Table -> 1NF Atomic -> 2NF Full Key -> 3NF Transitive-Free", "Database normalization"),
                LearnChapter(11, "Indexes, EXPLAIN Plans & Transactions", "B-Tree Indexes, Composite Index Order, Locks & Isolation Levels", false, "Query -> Optimizer Cost -> Index Seek (B-Tree) vs Full Table Scan", "B-tree database index"),
                LearnChapter(12, "Views, Stored Procedures & Interview Queries", "Views, Triggers, SQL Injection Prevention, Real Interview Practice", false, "App Query -> Parameterized Prepared Statement -> Safe DB Plan", "Prepared statement SQL injection"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "web_react",
            displayTitle = "Web & React Development",
            aliases = setOf("web", "react", "web / react", "frontend", "javascript", "js", "html css", "html", "css"),
            chapters = listOf(
                LearnChapter(1, "How the Web Works, DNS & HTTP", "Client-Server, DNS Lookup, HTTP Verbs, Status Codes, Headers", false, "Browser -> DNS Resolve -> TCP/TLS -> HTTP Request -> Server JSON/HTML", "HTTP client server architecture"),
                LearnChapter(2, "Semantic HTML5 & Accessibility", "DOM Tree, Landmarks, Forms, ARIA Roles & Keyboard Nav", false, "Document -> Header / Main / Nav / Section -> Accessible DOM Nodes", "Document Object Model"),
                LearnChapter(3, "Modern CSS3 & Box Model", "Content, Padding, Border, Margin, Specificity & Units", false, "Content -> Padding -> Border -> Margin (box-sizing: border-box)", "CSS box model"),
                LearnChapter(4, "Flexbox, Grid & Responsive Design", "1D Flex Alignment, 2D CSS Grid, Media Queries", false, "Container -> Main/Cross Axis Flex or 2D Grid Tracks -> Mobile Breakpoints", "CSS grid layout"),
                LearnChapter(5, "JavaScript Core, Scope & Closures", "let/const, Hoisting, Lexically Scoped Closures, this", false, "Outer Function Frame -> Returned Inner Function Retains Closure Scope", "Closure computer programming"),
                LearnChapter(6, "Async JS, Event Loop & DOM Events", "Callbacks, Promises, async/await, Microtasks vs Macrotasks", false, "Call Stack -> Web APIs -> Microtask Queue (Promises) -> Render Loop", "JavaScript event loop"),
                LearnChapter(7, "ES6+ Modules & TypeScript Basics", "Destructuring, Spread, ESM Imports, Interfaces & Union Types", false, "Typed Source (.ts) -> Type Checker -> Clean JS Bundle", "TypeScript workflow"),
                LearnChapter(8, "React Components, JSX & Props", "Declarative UI, Virtual DOM Diffing, Unidirectional Props", false, "Props Data Down -> Component Render -> Reconciled UI Update", "React virtual DOM"),
                LearnChapter(9, "State Management with useState & Forms", "Immutable State Updates, Controlled Inputs, Lifting State", false, "User Input -> Event Handler -> setState(next) -> Re-render UI", "Unidirectional data flow"),
                LearnChapter(10, "Lists, Keys & Side Effects (useEffect)", "Stable List Keys, Fetching Data, Cleanup Functions", false, "Mount -> Render -> Effect Subscribe/Fetch -> Cleanup on Unmount", "React component lifecycle"),
                LearnChapter(11, "Routing & Multi-Page Navigation", "Routes, Dynamic Params, Nested Layouts, Protected Routes", false, "URL Change -> Router Match -> Render Active Page + Outlet", "Single page application routing"),
                LearnChapter(12, "Context, useReducer & Custom Hooks", "Shared App State, Reducer Actions, Reusable Hook Logic", false, "Dispatch(Action) -> Reducer(State, Action) -> Updated Context Consumers", "Flux unidirectional architecture"),
                LearnChapter(13, "Performance, Styling & Error Boundaries", "Memoization, Code Splitting, Lazy Routes, Fallback Boundaries", false, "Route Split -> Suspense Lazy Chunk -> Memoized Render Tree", "Web performance optimization"),
                LearnChapter(14, "Testing, Build & Deployment Capstone", "Component Tests, Vite Production Build, Hosting & CI", false, "Write Tests -> Vite Bundle & Minify -> CDN Edge Deploy", "Continuous deployment pipeline"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "system_design",
            displayTitle = "System Design",
            aliases = setOf("system design", "hld", "system architecture", "software architecture", "distributed systems"),
            chapters = listOf(
                LearnChapter(1, "Requirements, Scale & Back-of-Envelope Math", "Functional vs Non-Functional, QPS, Storage, Bandwidth Estimation", false, "Users/DAU -> Peak QPS Estimate -> Storage & Bandwidth Budgets", "System architecture diagram"),
                LearnChapter(2, "Networking, DNS, CDN & Load Balancing", "L4 vs L7 Load Balancers, Health Checks, Consistent Hashing", false, "Client -> DNS/CDN Edge -> L7 Load Balancer -> App Server Pool", "Load balancing network"),
                LearnChapter(3, "API Design & Communication Protocols", "REST, GraphQL, gRPC, WebSockets, Pagination & Idempotency", false, "Client -> API Gateway -> REST Sync vs WebSocket Duplex Stream", "Microservices API gateway"),
                LearnChapter(4, "SQL vs NoSQL, Replication & Sharding", "Leader-Follower Replication, Read Replicas, Partitioning Keys", false, "Write -> Primary DB -> Async Replication -> Read Replicas / Shards", "Database sharding replication"),
                LearnChapter(5, "Caching Strategies & Redis", "Cache-Aside, Write-Through, Eviction Policies, Cache Stampede", false, "App -> Check Redis Cache -> Hit (1ms) / Miss -> Query DB -> Populate Cache", "Cache aside pattern"),
                LearnChapter(6, "Message Queues & Event-Driven Systems", "Kafka/RabbitMQ, Pub-Sub, Dead-Letter Queues, Backpressure", false, "Producer -> Message Broker Partition -> Consumer Group -> DLQ Retry", "Publish subscribe pattern"),
                LearnChapter(7, "Consistency, CAP Theorem & Consensus", "CAP/PACELC, Strong vs Eventual Consistency, Quorum R+W>N", false, "Network Partition -> Choose Consistency (CP) vs Availability (AP)", "CAP theorem diagram"),
                LearnChapter(8, "Observability: Logs, Metrics & Tracing", "Structured Logging, Prometheus Metrics, Distributed Trace IDs", false, "Request Trace ID -> App Metrics & Logs -> Alerting Dashboard", "Distributed tracing observability"),
                LearnChapter(9, "Auth, Rate Limiting & Security", "JWT vs Sessions, Token Bucket / Sliding Window Rate Limiter", false, "Incoming Request -> Token Bucket Check -> Allow (200) or Throttle (429)", "Rate limiting token bucket"),
                LearnChapter(10, "Microservices, Circuit Breakers & Resilience", "Sagas, Timeouts, Exponential Backoff, Bulkheads", false, "Healthy Closed -> Failure Threshold -> Open Fast-Fail -> Half-Open Probe", "Circuit breaker pattern"),
                LearnChapter(11, "Case Study I: URL Shortener & Chat App", "Base62 IDs, Read-Heavy Cache, WebSocket Presence & Message Sync", false, "Sender -> Chat Gateway -> Kafka Fanout -> Push + Message Store", "Instant messaging architecture"),
                LearnChapter(12, "Case Study II: Video Streaming & News Feed", "Transcoding Pipeline, CDN Chunk Delivery, Fanout-on-Write vs Read", false, "Upload Raw Video -> Transcode HLS Chunks -> CDN -> Adaptive Playback", "Content delivery network"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "kotlin",
            displayTitle = "Kotlin & Android Modern Dev",
            aliases = setOf("kotlin", "android kotlin", "jetpack compose"),
            chapters = listOf(
                LearnChapter(1, "Kotlin Basics, Type Inference & Null Safety", "val/var, Nullable Types ?, ?., ?:, !!, Smart Casts", false, "Nullable Type String? -> Safe Call (?.) -> Elvis Fallback (?:)", "Null safety Kotlin"),
                LearnChapter(2, "Control Flow & Expressions", "if-as-expression, when matching, Ranges & Loops", false, "Input Value -> when Branch Exhaustive Check -> Evaluated Expression", "Control flow flowchart"),
                LearnChapter(3, "Functions, Defaults & Extension Functions", "Default/Named Args, Extensions, Infix, Inline Lambdas", false, "Receiver Type.extension() -> Adds Capability Without Inheritance", "Lambda calculus higher order"),
                LearnChapter(4, "Classes, Data Classes, Sealed & Objects", "data class, sealed interface, object Singleton, companion", false, "Sealed Result -> Success(data) / Loading / Error(msg)", "State machine pattern"),
                LearnChapter(5, "Collections, Sequences & Scope Functions", "map/filter/groupBy, Lazy Sequences, let/apply/also/run", false, "List -> asSequence() -> Lazy Filter/Map -> Terminal Collect", "Functional programming pipeline"),
                LearnChapter(6, "Generics, Variance & Delegation", "in/out Variance, reified Types, by lazy Delegation", false, "Producer<out T> / Consumer<in T> -> Type-Safe Variance", "Generic programming"),
                LearnChapter(7, "Coroutines & Structured Concurrency", "suspend fun, CoroutineScope, Dispatchers, async/await", false, "Main Scope -> withContext(IO) Offload -> Resume UI Safely", "Coroutines concurrency"),
                LearnChapter(8, "StateFlow, SharedFlow & Cold Flows", "Reactive Streams, Cold vs Hot Flows, Operators & Debounce", false, "Upstream Flow -> map/debounce -> StateFlow -> Compose Collect", "Reactive streams flow"),
                LearnChapter(9, "Jetpack Compose Fundamentals", "Declarative UI, State Hoisting, Recomposition, Modifiers", false, "State Change -> Recomposition -> Minimal Diff Layout/Draw", "Declarative user interface"),
                LearnChapter(10, "Layouts, Material 3 & Navigation", "Row/Column/LazyColumn, Scaffold, Screen State Architecture", false, "UDF: State Flows Down -> UI Events Bubble Up to Store", "Model view viewmodel"),
                LearnChapter(11, "Networking, Persistence & Background Work", "OkHttp, Room/SQLite, SharedPreferences, WorkManager/Services", false, "UI -> Repository -> Local Cache + Network Sync", "Repository software pattern"),
                LearnChapter(12, "Testing, Debugging & Release Polish", "JUnit Unit Tests, Coroutine Testing, Signing & Optimization", false, "Pure Domain Helpers -> JUnit Assertions -> Green CI Build", "Unit testing cycle"),
            ),
        ),
    ) + BTechCoreSystemsCatalog.templates + BTechAiTheoryCatalog.templates + BTechCloudSecEceCatalog.templates

    fun allTemplates(): List<MasterSyllabusTemplate> = templates

    fun findTemplate(subject: String): MasterSyllabusTemplate? {
        val norm = subject.trim().lowercase().replace(Regex("\\s+"), " ")
        if (norm.isBlank()) return null

        // Exact alias match first
        templates.firstOrNull { t -> t.aliases.any { it == norm } }?.let { return it }

        // Boundary-aware longest alias match so "javascript" never matches "java" and "c++" matches cleanly
        var bestTemplate: MasterSyllabusTemplate? = null
        var bestAliasLen = 0
        for (template in templates) {
            for (alias in template.aliases) {
                val startBoundary = if (alias.first().isLetterOrDigit()) "\\b" else "(?<![a-z0-9])"
                val endBoundary = if (alias.last().isLetterOrDigit()) "\\b" else "(?![a-z0-9])"
                val pattern = Regex("$startBoundary${Regex.escape(alias)}$endBoundary")
                if (pattern.containsMatchIn(norm) && alias.length > bestAliasLen) {
                    bestAliasLen = alias.length
                    bestTemplate = template
                }
            }
        }
        return bestTemplate
    }

    fun buildCustomBaseline(subject: String): List<LearnChapter> {
        val s = subject.trim().ifBlank { "Core Subject" }
        return listOf(
            LearnChapter(1, "$s Foundations & Big Picture", "Purpose, Real-World Use Cases, Mental Model", false, "Problem -> $s Core Concept -> Real-World Impact", "$s overview diagram"),
            LearnChapter(2, "Core Terminology & Setup", "Key Vocabulary, Environment, First Hello Example", false, "Setup -> Basic Syntax / Rules -> First Output", "$s architecture"),
            LearnChapter(3, "Fundamental Building Blocks", "Core Components, Types, Primary Properties", false, "Input Elements -> Core Structure -> Valid Output", s),
            LearnChapter(4, "Rules, Logic & Flow Control", "Decision Making, Ordering, Conditional Behavior", false, "Condition -> True Path vs False Path -> Outcome", "Flowchart"),
            LearnChapter(5, "Composition & Working Patterns", "Combining Blocks, Modular Design, Reusability", false, "Small Module A + Module B -> Combined Workflow", "Modular design"),
            LearnChapter(6, "Worked Live Examples & Walkthroughs", "Step-by-Step Practical Cases & Tracing", false, "Input Case -> Step Trace -> Verified Solution", s),
            LearnChapter(7, "Data Handling & Organization", "Structuring Information, Storage, Retrieval", false, "Raw Input -> Organized Structure -> Fast Lookup", "Data organization"),
            LearnChapter(8, "Common Pitfalls, Errors & Debugging", "Mistakes to Avoid, Troubleshooting Checklist", false, "Symptom -> Root Cause Check -> Fix & Verify", "Debugging process"),
            LearnChapter(9, "Optimization & Best Practices", "Clean Style, Performance Trade-offs, Scaling", false, "Naive Approach -> Bottleneck Check -> Clean Optimized Design", "Optimization"),
            LearnChapter(10, "Capstone Project & Mastery Quiz", "End-to-End Scenario & Rapid Revision", false, "Requirements -> End-to-End Solution -> Review", s),
        )
    }

    /**
     * Produces a zero-skip ordered syllabus (>= 10 chapters for custom subjects, full canonical
     * chapters for known subjects), preserving AI keyTopics/additions when richer.
     */
    fun mergeWithSyllabus(
        subject: String,
        parsed: List<LearnChapter>,
        minChapters: Int = 10,
    ): Pair<List<LearnChapter>, String> {
        val template = findTemplate(subject)
        if (template != null) {
            if (parsed.isEmpty()) {
                return template.chapters.mapIndexed { i, c -> c.copy(number = i + 1) } to "master"
            }
            val usedParsed = mutableSetOf<Int>()
            val merged = template.chapters.mapIndexed { idx, base ->
                val matchIdx = parsed.indices.firstOrNull { pIdx ->
                    if (pIdx in usedParsed) false else titlesOverlap(base.title, parsed[pIdx].title)
                }
                if (matchIdx != null) {
                    usedParsed.add(matchIdx)
                    val p = parsed[matchIdx]
                    base.copy(
                        number = idx + 1,
                        keyTopics = p.keyTopics.ifBlank { base.keyTopics },
                    )
                } else {
                    base.copy(number = idx + 1)
                }
            }.toMutableList()
            parsed.forEachIndexed { pIdx, extra ->
                if (pIdx !in usedParsed && merged.none { titlesOverlap(it.title, extra.title) }) {
                    merged.add(extra.copy(number = merged.size + 1))
                }
            }
            val source = if (parsed.size >= template.chapters.size) "merged" else "master"
            return merged.mapIndexed { i, c -> c.copy(number = i + 1) } to source
        }

        if (parsed.size >= minChapters) {
            return parsed.mapIndexed { i, c -> c.copy(number = i + 1) } to "ai"
        }
        val baseline = buildCustomBaseline(subject)
        if (parsed.isEmpty()) {
            return baseline to "fallback"
        }
        val out = parsed.toMutableList()
        for (pad in baseline) {
            if (out.size >= minChapters) break
            if (out.none { titlesOverlap(it.title, pad.title) }) {
                out.add(pad)
            }
        }
        return out.mapIndexed { i, c -> c.copy(number = i + 1) } to "merged"
    }

    private fun titlesOverlap(a: String, b: String): Boolean {
        val ta = tokenizeTitle(a)
        val tb = tokenizeTitle(b)
        if (ta.isEmpty() || tb.isEmpty()) return false
        val shared = ta.intersect(tb).size
        return shared >= 1 && (shared * 2 >= minOf(ta.size, tb.size) || a.equals(b, ignoreCase = true))
    }

    private fun tokenizeTitle(raw: String): Set<String> =
        raw.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .toSet()

    private val STOP_WORDS = setOf("and", "the", "with", "for", "from", "into", "basics", "intro", "introduction", "overview")
}

/**
 * Parses chapter syllabi, box-and-arrow diagrams, and Wikimedia Commons / Wikipedia
 * visual diagrams for Loom's "Learn Anything" student mentor & Teacher Blackboard.
 */
object LearnAnythingParser {

    fun parseChapterList(raw: String): List<LearnChapter> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()

        if (trimmed.startsWith("[")) {
            val parsed = runCatching {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).mapNotNull { i ->
                    when (val el = arr.get(i)) {
                        is JSONObject -> {
                            val title = stripChapterPrefix(
                                el.optString("title")
                                    .ifBlank { el.optString("name") }
                                    .ifBlank { el.optString("chapter") }
                                    .ifBlank { el.optString("heading") },
                            )
                            if (title.isBlank()) null
                            else {
                                val topicsRaw = el.opt("topics")
                                    ?: el.opt("key_topics")
                                    ?: el.opt("keyTopics")
                                    ?: el.opt("subtopics")
                                    ?: el.opt("description")
                                val topics = when (topicsRaw) {
                                    is JSONArray -> (0 until topicsRaw.length())
                                        .mapNotNull { idx -> topicsRaw.optString(idx).trim().takeIf { it.isNotBlank() } }
                                        .joinToString(", ")
                                    null -> ""
                                    else -> topicsRaw.toString().trim()
                                }
                                LearnChapter(
                                    number = el.optInt("number", i + 1),
                                    title = title,
                                    keyTopics = topics,
                                )
                            }
                        }
                        else -> {
                            val title = stripChapterPrefix(el.toString())
                            if (title.isBlank()) null
                            else splitColonTitleTopics(i + 1, title)
                        }
                    }
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return deduplicateAndNumber(parsed)
        }

        val delimiter = when {
            "\n" in trimmed -> Regex("\\r?\\n")
            "|" in trimmed -> Regex("\\|")
            ";" in trimmed -> Regex(";")
            else -> Regex(",\\s*(?=(?:chapter|ch|module|unit|lesson|\\d+[.)]))", RegexOption.IGNORE_CASE)
        }
        val items = trimmed.split(delimiter)
            .map { stripChapterPrefix(it) }
            .filter { it.isNotBlank() }
        val chapters = items.mapIndexed { idx, line -> splitColonTitleTopics(idx + 1, line) }
        return deduplicateAndNumber(chapters)
    }

    private fun splitColonTitleTopics(number: Int, cleanedLine: String): LearnChapter {
        val parts = cleanedLine.split(":", limit = 2)
        return if (parts.size == 2 && parts[0].trim().length in 2..64 && parts[1].trim().length >= 3) {
            LearnChapter(number = number, title = parts[0].trim(), keyTopics = parts[1].trim())
        } else {
            LearnChapter(number = number, title = cleanedLine)
        }
    }

    private fun deduplicateAndNumber(chapters: List<LearnChapter>): List<LearnChapter> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<LearnChapter>()
        for (ch in chapters) {
            val key = ch.title.lowercase().replace(Regex("\\s+"), " ").trim()
            if (key.isNotBlank() && seen.add(key)) {
                out.add(ch.copy(number = out.size + 1))
            }
        }
        return out
    }

    private fun stripChapterPrefix(raw: String): String =
        raw.trim()
            .replace(Regex("^[-*•]+\\s*"), "")
            .replace(Regex("^(?:chapter|ch|module|unit|lesson)\\s*\\d+\\s*[:.\\-]?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^\\d+\\s*[).:\\-]+\\s*"), "")
            .trim()

    fun parseBoardPoints(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()
        if (trimmed.startsWith("[")) {
            val arrList = runCatching {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).mapNotNull { i -> arr.optString(i).trim().takeIf { it.isNotBlank() } }
            }.getOrNull()
            if (!arrList.isNullOrEmpty()) return arrList
        }
        val sep = if ("\n" in trimmed) Regex("\\r?\\n") else Regex("\\s*\\|\\s*")
        return trimmed.split(sep)
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
            .filter { it.isNotBlank() }
    }

    /**
     * Turns LLM diagram strings like:
     *   "Java File (.java) -> javac Compiler -> Bytecode (.class) -> JVM -> Output"
     * into crisp step chains for Canvas drawing while preserving `main(String[] args)` parens.
     */
    fun parseDiagramFlows(raw: String): List<List<String>> {
        val clean = raw.trim()
        if (clean.isBlank()) return emptyList()
        val lines = clean.split(Regex("\\r?\\n|;"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val explicitArrow = Regex("\\s*(?:-->|->|=>|→)\\s*")
        val pipeArrow = Regex("\\s*\\|\\s*")
        return lines.mapNotNull { line ->
            val splitter = if (explicitArrow.containsMatchIn(line)) explicitArrow else pipeArrow
            val nodes = line.split(splitter)
                .map { token ->
                    var s = token.trim()
                    if (s.startsWith("[") && s.endsWith("]")) {
                        s = s.substring(1, s.length - 1).trim()
                    } else if (s.startsWith("(") && s.endsWith(")") && s.count { it == '(' } == 1) {
                        s = s.substring(1, s.length - 1).trim()
                    }
                    s
                }
                .filter { it.isNotBlank() }
            nodes.takeIf { it.isNotEmpty() }
        }.take(16)
    }

    fun parseSketchSpec(
        rawJson: String,
        fallbackFlow: String = "",
        fallbackTitle: String = "",
        topicHint: String = "",
    ): ChalkSketchSpec {
        val trimmed = stripJsonFence(rawJson)
        if (trimmed.startsWith("{")) {
            val parsed = runCatching { parseSketchObject(JSONObject(trimmed), fallbackTitle) }.getOrNull()
            if (parsed != null && parsed.boxes.isNotEmpty()) return parsed
        }
        return buildSmartSketchForTopic(topicHint.ifBlank { fallbackTitle }, fallbackFlow, fallbackTitle)
    }

    private fun parseSketchObject(obj: JSONObject, defaultTitle: String): ChalkSketchSpec? {
        val kindRaw = obj.optString("kind", obj.optString("sketch_type", obj.optString("type", "")))
            .trim()
            .uppercase()
        val kind = when {
            "MEM" in kindRaw || "STACK" in kindRaw || "HEAP" in kindRaw || "POINTER" in kindRaw -> SketchKind.MEMORY_MAP
            "BRANCH" in kindRaw || "DECISION" in kindRaw || "IF" in kindRaw || "LOOP" in kindRaw -> SketchKind.FLOW_BRANCH
            "ARRAY" in kindRaw || "TRACE" in kindRaw || "CELL" in kindRaw || "INDEX" in kindRaw -> SketchKind.ARRAY_TRACE
            "COMPARE" in kindRaw || "VS" in kindRaw || "SPLIT" in kindRaw || "DIFF" in kindRaw -> SketchKind.COMPARE_SPLIT
            "GRAPH" in kindRaw || "TREE" in kindRaw || "NODE" in kindRaw || "LINKED" in kindRaw -> SketchKind.GRAPH_TREE
            else -> SketchKind.FLOW_PIPELINE
        }
        val title = obj.optString("title", defaultTitle).trim()
        val leftHeader = obj.optString("left_header", obj.optString("leftHeader", "")).trim()
        val rightHeader = obj.optString("right_header", obj.optString("rightHeader", "")).trim()
        val footer = obj.optString("footer", obj.optString("footerNote", "")).trim()

        val boxesArr = obj.optJSONArray("boxes") ?: obj.optJSONArray("nodes") ?: JSONArray()
        val boxes = (0 until boxesArr.length()).mapNotNull { i ->
            when (val el = boxesArr.get(i)) {
                is JSONObject -> {
                    val lbl = el.optString("label", el.optString("name", el.optString("title", ""))).trim()
                    if (lbl.isBlank()) null
                    else SketchBox(
                        label = lbl,
                        detail = el.optString("detail", el.optString("value", el.optString("sub", ""))).trim(),
                        zone = el.optString("zone", el.optString("side", "main")).trim().lowercase(),
                        active = el.optBoolean("active", false),
                    )
                }
                else -> {
                    val lbl = el.toString().trim()
                    if (lbl.isBlank()) null else SketchBox(label = lbl)
                }
            }
        }
        if (boxes.isEmpty()) return null

        val arrowsArr = obj.optJSONArray("arrows") ?: obj.optJSONArray("edges") ?: JSONArray()
        val arrows = (0 until arrowsArr.length()).mapNotNull { i ->
            val a = arrowsArr.optJSONObject(i) ?: return@mapNotNull null
            val from = a.optInt("from", a.optInt("fromIndex", -1))
            val to = a.optInt("to", a.optInt("toIndex", -1))
            if (from in boxes.indices && to in boxes.indices) {
                SketchArrow(
                    fromIndex = from,
                    toIndex = to,
                    label = a.optString("label", "").trim(),
                    dashed = a.optBoolean("dashed", false),
                )
            } else null
        }

        return ChalkSketchSpec(
            kind = kind,
            title = title,
            leftHeader = leftHeader,
            rightHeader = rightHeader,
            boxes = boxes,
            arrows = arrows,
            footerNote = footer,
        )
    }

    fun buildSmartSketchForTopic(
        topic: String,
        flow: String,
        title: String = "",
    ): ChalkSketchSpec {
        val low = "$topic $title $flow".lowercase()
        val nodes = parseDiagramFlows(flow).flatten().distinct()

        if (("stack" in low && "heap" in low) || "variable" in low || "reference" in low || "string pool" in low || "memory" in low || "object" in low) {
            val leftBoxes = mutableListOf<SketchBox>()
            val rightBoxes = mutableListOf<SketchBox>()
            if ("string" in low) {
                leftBoxes += SketchBox("s1 = \"Hi\"", "Stack Ref", "left", true)
                leftBoxes += SketchBox("s2 = \"Hi\"", "Reuses Pool", "left", true)
                leftBoxes += SketchBox("s3 = new()", "New Ref", "left", false)
                rightBoxes += SketchBox("Pool: \"Hi\"", "Immutable", "right", true)
                rightBoxes += SketchBox("Heap: \"Hi\"", "Separate Copy", "right", false)
                return ChalkSketchSpec(
                    kind = SketchKind.MEMORY_MAP,
                    title = title.ifBlank { "String Pool vs Heap Memory Sketch" },
                    leftHeader = "STACK FRAMES",
                    rightHeader = "HEAP & STRING POOL",
                    boxes = leftBoxes + rightBoxes,
                    arrows = listOf(SketchArrow(0, 3, "points"), SketchArrow(1, 3, "reuses"), SketchArrow(2, 4, "allocates", dashed = true)),
                    footerNote = "Literals reuse the shared String Pool; new String() forces a new Heap object.",
                )
            }
            leftBoxes += SketchBox(nodes.getOrElse(0) { "int x = 10" }, "Primitive value", "left", true)
            leftBoxes += SketchBox(nodes.getOrElse(1) { "User obj" }, "0x4A2F addr", "left", true)
            rightBoxes += SketchBox(nodes.getOrElse(2) { "Object Data" }, "Heap @ 0x4A2F", "right", true)
            rightBoxes += SketchBox(nodes.getOrElse(3) { "Garbage / Free" }, "Unreferenced", "right", false)
            return ChalkSketchSpec(
                kind = SketchKind.MEMORY_MAP,
                title = title.ifBlank { "Stack vs Heap Memory Sketch" },
                leftHeader = "STACK (FAST)",
                rightHeader = "HEAP (OBJECTS)",
                boxes = leftBoxes + rightBoxes,
                arrows = listOf(SketchArrow(1, 2, "reference pointer")),
                footerNote = "Primitives live directly in Stack; Objects live in Heap while Stack holds their address.",
            )
        }

        if ("if" in low || "switch" in low || "condition" in low || "control flow" in low || "loop" in low || "for" in low || "while" in low || "exception" in low || "try" in low) {
            val cond = if ("loop" in low || "for" in low || "while" in low) "i < n ?" else if ("try" in low || "exception" in low) "Error thrown?" else "Condition true?"
            val tBranch = if ("loop" in low || "for" in low || "while" in low) "Run Loop Body -> i++" else if ("try" in low) "catch (e) Handle" else "Run TRUE Block"
            val fBranch = if ("loop" in low || "for" in low || "while" in low) "Exit Loop -> Next Line" else if ("try" in low) "Continue try -> finally" else "Run ELSE Block"
            return ChalkSketchSpec(
                kind = SketchKind.FLOW_BRANCH,
                title = title.ifBlank { "Execution Branch Sketch" },
                boxes = listOf(
                    SketchBox(nodes.firstOrNull() ?: "Start / Input", "Entry state", "top", true),
                    SketchBox(cond, "Decision check", "decision", true),
                    SketchBox(tBranch, "TRUE path", "true", true),
                    SketchBox(fBranch, "FALSE path", "false", false),
                    SketchBox(nodes.lastOrNull() ?: "Next Statement", "Merge / Done", "bottom", false),
                ),
                footerNote = if ("loop" in low) "After loop body finishes, pointer loops back to test condition again." else "Only ONE branch executes per check; then control merges forward.",
            )
        }

        if ("array" in low || "matrix" in low || "binary search" in low || "two pointer" in low || "sliding window" in low || "sort" in low) {
            return ChalkSketchSpec(
                kind = SketchKind.ARRAY_TRACE,
                title = title.ifBlank { "Contiguous Memory & Pointer Trace" },
                boxes = listOf(
                    SketchBox("10", "idx 0 · L", "cell", true),
                    SketchBox("24", "idx 1", "cell", false),
                    SketchBox("38", "idx 2 · mid", "cell", true),
                    SketchBox("51", "idx 3", "cell", false),
                    SketchBox("72", "idx 4 · R", "cell", true),
                ),
                footerNote = "addr(i) = base + i × size  ->  Instant O(1) jump to any cell!",
            )
        }

        if ("join" in low || "vs" in low || "abstract" in low || "polymorphism" in low || "inheritance" in low || "overload" in low || "list vs" in low) {
            val leftTitle = if ("join" in low) "INNER JOIN" else if ("list" in low) "ArrayList" else "Left Concept"
            val rightTitle = if ("join" in low) "LEFT JOIN" else if ("list" in low) "LinkedList" else "Right Concept"
            return ChalkSketchSpec(
                kind = SketchKind.COMPARE_SPLIT,
                title = title.ifBlank { "Side-by-Side Comparison Sketch" },
                leftHeader = leftTitle,
                rightHeader = rightTitle,
                boxes = listOf(
                    SketchBox(nodes.getOrElse(0) { "$leftTitle Core" }, "Only matched / Direct O(1)", "left", true),
                    SketchBox(nodes.getOrElse(1) { "Shared / Fast Read" }, "Low memory overhead", "left", false),
                    SketchBox(nodes.getOrElse(2) { "$rightTitle Core" }, "Keep all left + NULLs / Pointers", "right", true),
                    SketchBox(nodes.getOrElse(3) { "Flexible / Safer Match" }, "Extra structure / node links", "right", false),
                ),
                footerNote = "Pick the side whose trade-off matches your read vs write pattern.",
            )
        }

        if ("tree" in low || "linked list" in low || "graph" in low || "bst" in low || "heap" in low || "trie" in low || "recursion" in low || "call stack" in low || "thread" in low) {
            val labels = if (nodes.size >= 3) nodes.take(5) else listOf("Head / Root", "Node A", "Node B", "Node C", "Null / Base")
            return ChalkSketchSpec(
                kind = SketchKind.GRAPH_TREE,
                title = title.ifBlank { "Connected Nodes Sketch" },
                boxes = labels.mapIndexed { idx, lbl ->
                    SketchBox(lbl, if (idx == 0) "Entry" else "Step ${idx + 1}", "node", idx <= 2)
                },
                footerNote = "Trace each pointer/edge carefully before changing references.",
            )
        }

        val pipelineNodes = if (nodes.isNotEmpty()) nodes.take(6) else listOf("Input", "Process", "Transform", "Output")
        return ChalkSketchSpec(
            kind = SketchKind.FLOW_PIPELINE,
            title = title.ifBlank { "Concept Architecture Sketch" },
            boxes = pipelineNodes.mapIndexed { idx, n ->
                SketchBox(n, "Stage ${idx + 1}", "main", idx == 0)
            },
            footerNote = if (flow.isNotBlank()) "Data/control flows left to right across each stage." else "",
        )
    }

    fun parseDeepSteps(rawJson: String): List<DeepStep> {
        val trimmed = stripJsonFence(rawJson)
        if (trimmed.isBlank()) return emptyList()
        val arr = runCatching {
            when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("deep_steps")
                        ?: obj.optJSONArray("steps")
                        ?: JSONArray().put(obj)
                }
                else -> null
            }
        }.getOrNull() ?: return emptyList()

        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = obj.optString("title", obj.optString("step_title", "")).trim()
            val intuition = obj.optString("intuition", obj.optString("explanation", obj.optString("detail", ""))).trim()
            if (title.isBlank() && intuition.isBlank()) return@mapNotNull null
            val headline = obj.optString("headline", obj.optString("takeaway", title)).trim()
            val underHood = obj.optString("under_the_hood", obj.optString("underTheHood", obj.optString("internals", ""))).trim()
            val watchOut = obj.optString("watch_out", obj.optString("watchOut", obj.optString("mistake", ""))).trim()
            val codeTrace = obj.optString("code_trace", obj.optString("codeTrace", obj.optString("code", ""))).trim()

            val sketchRaw = obj.opt("sketch")
            val sketchSpec = when (sketchRaw) {
                is JSONObject -> parseSketchObject(sketchRaw, title) ?: buildSmartSketchForTopic(title, headline, title)
                is String -> parseSketchSpec(sketchRaw, headline, title, title)
                else -> {
                    val skType = obj.optString("sketch_type", "")
                    val skFlow = obj.optString("diagram_flow", obj.optString("flow", ""))
                    if (skType.isNotBlank() || skFlow.isNotBlank()) {
                        buildSmartSketchForTopic("$skType $title", skFlow, title)
                    } else {
                        buildSmartSketchForTopic("$title $intuition", headline, title)
                    }
                }
            }

            DeepStep(
                stepNumber = obj.optInt("step", obj.optInt("stepNumber", i + 1)),
                title = title.ifBlank { "Step ${i + 1}" },
                headline = headline,
                intuition = intuition,
                underTheHood = underHood,
                watchOut = watchOut,
                codeTrace = codeTrace,
                sketch = sketchSpec,
            )
        }.mapIndexed { idx, s -> s.copy(stepNumber = idx + 1) }
    }

    fun parseQuizQuestions(rawJson: String): List<LearnQuizQuestion> {
        val trimmed = stripJsonFence(rawJson)
        if (trimmed.isBlank()) return emptyList()
        val arr = runCatching {
            when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("questions")
                        ?: obj.optJSONArray("quiz")
                        ?: JSONArray().put(obj)
                }
                else -> null
            }
        }.getOrNull() ?: return emptyList()

        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = obj.optString("question", obj.optString("q", "")).trim()
            val optArr = obj.optJSONArray("options") ?: obj.optJSONArray("choices") ?: return@mapNotNull null
            val opts = (0 until optArr.length()).mapNotNull { idx ->
                optArr.optString(idx).trim().takeIf { it.isNotBlank() }
            }
            if (q.isBlank() || opts.size < 2) return@mapNotNull null
            val rawCorrect = obj.optInt(
                "correct_index",
                obj.optInt("correctIndex", obj.optInt("answer_index", -1)),
            )
            val correctIdx = if (rawCorrect in opts.indices) {
                rawCorrect
            } else {
                val ansStr = obj.optString("answer", obj.optString("correct_answer", "")).trim()
                val byLetter = when (ansStr.uppercase()) {
                    "A" -> 0
                    "B" -> 1
                    "C" -> 2
                    "D" -> 3
                    else -> -1
                }
                if (byLetter in opts.indices) byLetter
                else opts.indexOfFirst { it.equals(ansStr, ignoreCase = true) }.takeIf { it >= 0 } ?: 0
            }
            LearnQuizQuestion(
                question = q,
                codeSnippet = obj.optString("code_snippet", obj.optString("codeSnippet", obj.optString("code", ""))).trim(),
                options = opts.take(4),
                correctIndex = correctIdx.coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = obj.optString("explanation", obj.optString("reason", "Check the core rule in this chapter.")).trim(),
            )
        }
    }

    fun parseDeepLearnDetail(
        rawJson: String,
        subModule: DeepLearnSubModule,
        courseTitle: String,
        chapterTitle: String,
    ): DeepLearnDetail? {
        val trimmed = stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)
            val why = obj.optString("why_it_matters", obj.optString("why", "")).trim()
            val fullExp = obj.optString("full_explanation", obj.optString("explanation", "")).trim()
            if (why.isBlank() && fullExp.isBlank()) return@runCatching null

            val rulesArr = obj.optJSONArray("rules") ?: obj.optJSONArray("key_details") ?: JSONArray()
            val rules = (0 until rulesArr.length()).mapNotNull { i ->
                when (val el = rulesArr.get(i)) {
                    is JSONObject -> {
                        val term = el.optString("term", el.optString("title", el.optString("keyword", ""))).trim()
                        val det = el.optString("detail", el.optString("meaning", el.optString("explanation", ""))).trim()
                        if (term.isBlank() && det.isBlank()) null else DeepLearnRule(term.ifBlank { "Rule ${i + 1}" }, det)
                    }
                    else -> {
                        val s = el.toString().trim()
                        if (s.isBlank()) null
                        else {
                            val parts = s.split(":", limit = 2)
                            if (parts.size == 2) DeepLearnRule(parts[0].trim(), parts[1].trim())
                            else DeepLearnRule("Detail ${i + 1}", s)
                        }
                    }
                }
            }

            val exArr = obj.optJSONArray("examples") ?: JSONArray()
            val examples = (0 until exArr.length()).mapNotNull { i ->
                val e = exArr.optJSONObject(i) ?: return@mapNotNull null
                val code = e.optString("code", "").trim()
                val trace = e.optString("trace", e.optString("walkthrough", "")).trim()
                if (code.isBlank() && trace.isBlank()) null
                else DeepLearnExample(
                    label = e.optString("label", "Example ${i + 1}").trim(),
                    code = code,
                    output = e.optString("output", "").trim(),
                    trace = trace,
                )
            }

            val mistakesArr = obj.optJSONArray("common_mistakes") ?: obj.optJSONArray("pitfalls") ?: JSONArray()
            val mistakes = (0 until mistakesArr.length()).mapNotNull { i ->
                mistakesArr.optString(i).trim().takeIf { it.isNotBlank() }
            }

            val qaArr = obj.optJSONArray("interview_qa") ?: obj.optJSONArray("qa") ?: JSONArray()
            val qas = (0 until qaArr.length()).mapNotNull { i ->
                val qObj = qaArr.optJSONObject(i) ?: return@mapNotNull null
                val q = qObj.optString("q", qObj.optString("question", "")).trim()
                val a = qObj.optString("a", qObj.optString("answer", "")).trim()
                if (q.isBlank() || a.isBlank()) null else q to a
            }

            val sketchObj = obj.optJSONObject("sketch")
            val sketchSpec = if (sketchObj != null) {
                parseSketchObject(sketchObj, subModule.title)
                    ?: buildSmartSketchForTopic("$courseTitle $chapterTitle ${subModule.title}", subModule.focusAreas, subModule.title)
            } else {
                buildSmartSketchForTopic("$courseTitle $chapterTitle ${subModule.title}", subModule.focusAreas, subModule.title)
            }

            DeepLearnDetail(
                subModuleIndex = subModule.index,
                title = obj.optString("title", subModule.title).trim().ifBlank { subModule.title },
                estimatedMinutes = subModule.estimatedMinutes,
                whyItMatters = why,
                fullExplanation = fullExp,
                rules = rules,
                examples = examples,
                commonMistakes = mistakes,
                interviewQa = qas,
                sketch = sketchSpec,
                source = "ai",
            )
        }.getOrNull()
    }

    fun stripJsonFence(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```")) {
            s = s.removePrefix("```json").removePrefix("```JSON").removePrefix("```").trim()
            val endFence = s.lastIndexOf("```")
            if (endFence >= 0) s = s.substring(0, endFence).trim()
        }
        val firstBrace = s.indexOf('{')
        val firstBracket = s.indexOf('[')
        val start = when {
            firstBracket >= 0 && (firstBrace < 0 || firstBracket < firstBrace) -> firstBracket
            firstBrace >= 0 -> firstBrace
            else -> 0
        }
        val lastBrace = s.lastIndexOf('}')
        val lastBracket = s.lastIndexOf(']')
        val end = maxOf(lastBrace, lastBracket)
        if (start > 0 || (end in (start + 1) until s.length - 1)) {
            if (end > start) s = s.substring(start, end + 1)
        }
        return s.trim()
    }

    fun parseWikimediaDiagramJson(rawJson: String): FetchedDiagramInfo? {
        return runCatching {
            val pages = JSONObject(rawJson).optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            var best: FetchedDiagramInfo? = null
            var bestScore = -100
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title").removePrefix("File:").trim()
                val ii = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val mime = ii.optString("mime").lowercase()
                val thumbUrl = ii.optString("thumburl").trim()
                val rawUrl = ii.optString("url").trim()
                val chosenUrl = thumbUrl.ifBlank { rawUrl }
                if (chosenUrl.isBlank()) continue

                val urlLower = chosenUrl.lowercase()
                val isRasterMime = mime in setOf("image/png", "image/jpeg", "image/jpg", "image/webp", "image/gif")
                // Wikimedia keeps original mime="image/svg+xml" even when thumburl is rasterized PNG/JPG!
                val isRasterizedSvg = mime == "image/svg+xml" && thumbUrl.isNotBlank() && !urlLower.endsWith(".svg")
                if (!isRasterMime && !isRasterizedSvg) continue

                val low = "$title $urlLower".lowercase()
                var score = 0
                if ("diagram" in low || "architecture" in low || "flowchart" in low) score += 12
                if ("lifecycle" in low || "memory" in low || "pipeline" in low || "schema" in low || "structure" in low) score += 6
                if ("png" in urlLower || "jpg" in urlLower || "jpeg" in urlLower) score += 4
                if ("logo" in low || "icon" in low || "flag" in low || "portrait" in low || "building" in low) score -= 25
                if (score > bestScore && score >= 0) {
                    bestScore = score
                    best = FetchedDiagramInfo(
                        imageUrl = chosenUrl,
                        caption = title.substringBeforeLast('.').replace('_', ' ').take(90),
                        summary = "",
                    )
                }
            }
            best
        }.getOrNull()
    }

    fun parseWikipediaExtractJson(rawJson: String): FetchedDiagramInfo? {
        return runCatching {
            val pages = JSONObject(rawJson).optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            var bestExtract = ""
            var bestTitle = ""
            var bestThumb = ""
            var bestScore = -1
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title").trim()
                val extract = page.optString("extract").trim()
                val thumb = page.optJSONObject("thumbnail")?.optString("source").orEmpty().trim()
                val validThumb = thumb.takeIf { it.isNotBlank() && !it.lowercase().endsWith(".svg") }.orEmpty()
                val score = (if (validThumb.isNotBlank()) 10 else 0) + (if (extract.length > 40) 5 else 0)
                if (score > bestScore) {
                    bestScore = score
                    bestTitle = title
                    bestExtract = extract
                    bestThumb = validThumb
                }
            }
            if (bestTitle.isBlank() && bestExtract.isBlank()) return null
            val conciseSummary = bestExtract
                .split(Regex("(?<=[.!?])\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(" ")
                .take(360)
            FetchedDiagramInfo(
                imageUrl = bestThumb,
                caption = bestTitle,
                summary = conciseSummary,
            )
        }.getOrNull()
    }
}

object DiagramFetcher {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun sanitizeQuery(raw: String): String =
        raw.replace(Regex("^(?:chapter|ch|module|unit|lesson)\\s*\\d+\\s*[:.\\-]?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("[^a-zA-Z0-9\\s+/#-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)

    fun decodeSampledBitmap(path: String, reqWidth: Int = 900, reqHeight: Int = 600): Bitmap? {
        val file = File(path)
        if (!file.exists() || file.length() <= 64L) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
            var inSample = 1
            while ((opts.outWidth / inSample) > reqWidth * 2 || (opts.outHeight / inSample) > reqHeight * 2) {
                inSample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
            BitmapFactory.decodeFile(path, decodeOpts)
        }.getOrNull()
    }

    suspend fun fetchAndCacheSuspend(
        context: Context,
        query: String,
        courseHint: String = "",
    ): Triple<String, String, FetchedDiagramInfo?> = coroutineScope {
        val clean = sanitizeQuery(query).ifBlank { sanitizeQuery(courseHint) }
        if (clean.isBlank()) return@coroutineScope Triple("", "", null)

        val commonsQueries = listOfNotNull(
            "$clean diagram",
            clean.takeIf { it.split(" ").size >= 2 },
            sanitizeQuery(courseHint).takeIf { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }?.let { "$it diagram" },
        ).distinct()

        val wikiDeferred = async(Dispatchers.IO) {
            val encWiki = URLEncoder.encode(clean, "UTF-8")
            val wikiUrl = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encWiki&gsrlimit=4&prop=pageimages|extracts&piprop=thumbnail&pithumbsize=900&exintro=1&explaintext=1&format=json"
            getString(wikiUrl)?.let { LearnAnythingParser.parseWikipediaExtractJson(it) }
        }
        val commonsDeferred = async(Dispatchers.IO) {
            var found: FetchedDiagramInfo? = null
            for (cq in commonsQueries) {
                val enc = URLEncoder.encode(cq, "UTF-8")
                val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$enc&gsrlimit=6&prop=imageinfo&iiprop=url|mime&iiurlwidth=900&format=json"
                found = getString(url)?.let { LearnAnythingParser.parseWikimediaDiagramJson(it) }
                if (found != null) break
            }
            found
        }

        val commonsInfo = commonsDeferred.await()
        val wikiInfo = wikiDeferred.await()

        val chosenImageUrl = commonsInfo?.imageUrl?.takeIf { it.isNotBlank() }
            ?: wikiInfo?.imageUrl.orEmpty()
        val chosenCaption = commonsInfo?.caption?.takeIf { it.isNotBlank() }
            ?: wikiInfo?.caption.orEmpty()
        val summary = wikiInfo?.summary.orEmpty()

        val localPath = if (chosenImageUrl.isNotBlank()) {
            async(Dispatchers.IO) { downloadToCache(context, chosenImageUrl) }.await()
        } else {
            ""
        }

        Triple(
            localPath,
            chosenImageUrl,
            FetchedDiagramInfo(chosenImageUrl, chosenCaption, summary),
        )
    }

    fun fetchAndCache(context: Context, query: String): Triple<String, String, FetchedDiagramInfo?> {
        val cleanQuery = sanitizeQuery(query)
        if (cleanQuery.isBlank()) return Triple("", "", null)
        val encWiki = URLEncoder.encode(cleanQuery, "UTF-8")
        val encCommons = URLEncoder.encode("$cleanQuery diagram", "UTF-8")

        val wikiUrl = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encWiki&gsrlimit=4&prop=pageimages|extracts&piprop=thumbnail&pithumbsize=900&exintro=1&explaintext=1&format=json"
        val commonsUrl = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$encCommons&gsrlimit=6&prop=imageinfo&iiprop=url|mime&iiurlwidth=900&format=json"

        val commonsInfo = getString(commonsUrl)?.let { LearnAnythingParser.parseWikimediaDiagramJson(it) }
        val wikiInfo = getString(wikiUrl)?.let { LearnAnythingParser.parseWikipediaExtractJson(it) }

        val chosenImageUrl = commonsInfo?.imageUrl?.takeIf { it.isNotBlank() }
            ?: wikiInfo?.imageUrl.orEmpty()
        val chosenCaption = commonsInfo?.caption?.takeIf { it.isNotBlank() }
            ?: wikiInfo?.caption.orEmpty()
        val summary = wikiInfo?.summary.orEmpty()

        val localPath = if (chosenImageUrl.isNotBlank()) {
            downloadToCache(context, chosenImageUrl)
        } else {
            ""
        }
        return Triple(
            localPath,
            chosenImageUrl,
            FetchedDiagramInfo(chosenImageUrl, chosenCaption, summary),
        )
    }

    private fun getString(url: String): String? {
        for (attempt in 0..1) {
            val res = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "LoomStudentMentor/1.0 (https://github.com/subbareddypalagiri/LOOM)")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.string()
                }
            }.onFailure { e ->
                if (attempt == 1) CheviLogger.w("DiagramFetcher", "Query failed for $url", e)
            }.getOrNull()
            if (res != null) return res
        }
        return null
    }

    private fun downloadToCache(context: Context, imageUrl: String): String {
        return runCatching {
            val dir = File(context.filesDir, "learn_diagrams").apply { mkdirs() }
            val hash = MessageDigest.getInstance("SHA-256")
                .digest(imageUrl.toByteArray())
                .joinToString("") { "%02x".format(it) }
                .take(20)
            val dest = File(dir, "$hash.img")
            if (dest.exists() && dest.length() > 512L) {
                val existingBytes = dest.inputStream().use { inp ->
                    val hdr = ByteArray(12)
                    val n = inp.read(hdr)
                    hdr to n
                }
                if (hasValidImageMagic(existingBytes.first, existingBytes.second)) {
                    return dest.absolutePath
                } else {
                    dest.delete()
                }
            }

            val req = Request.Builder()
                .url(imageUrl)
                .header("User-Agent", "LoomStudentMentor/1.0 (https://github.com/subbareddypalagiri/LOOM)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return ""
                val ct = resp.header("Content-Type").orEmpty().lowercase()
                if (ct.isNotBlank() && !ct.startsWith("image/") && "octet-stream" !in ct) return ""
                val bytes = resp.body?.bytes() ?: return ""
                if (bytes.size < 256 || bytes.size > 5 * 1024 * 1024) return ""
                if (!hasValidImageMagic(bytes, bytes.size)) return ""
                val tmp = File(dir, "$hash.tmp")
                tmp.writeBytes(bytes)
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                dest.absolutePath
            }
        }.onFailure { e ->
            CheviLogger.w("DiagramFetcher", "Image download failed for $imageUrl", e)
        }.getOrDefault("")
    }

    private fun hasValidImageMagic(bytes: ByteArray, len: Int): Boolean {
        if (len < 6) return false
        val isPng = (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte())
        val isJpg = (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte())
        val isGif = (bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte())
        val isWebp = len >= 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte()
        return isPng || isJpg || isGif || isWebp
    }
}

/**
 * Generates clean starter deep-dive sketch steps and fallback chapter quizzes so interactive
 * Deep Explanation & Quiz work reliably on tap even before AI tools stream.
 */
object MasterDeepSketchFactory {
    fun buildStarterDeepSteps(
        courseTitle: String,
        chapterTitle: String,
        flow: String,
        liveCode: String = "",
    ): List<DeepStep> {
        val cleanCh = chapterTitle.replace(Regex("^Chapter\\s*\\d+\\s*[:.\\-]?\\s*", RegexOption.IGNORE_CASE), "").trim()
        val mainSketch = LearnAnythingParser.buildSmartSketchForTopic("$courseTitle $cleanCh", flow, cleanCh)
        val traceSketch = ChalkSketchSpec(
            kind = when (mainSketch.kind) {
                SketchKind.MEMORY_MAP -> SketchKind.ARRAY_TRACE
                SketchKind.FLOW_BRANCH -> SketchKind.FLOW_BRANCH
                else -> SketchKind.MEMORY_MAP
            },
            title = "$cleanCh — Inside Memory & Runtime",
            leftHeader = "PROGRAM CODE / STACK",
            rightHeader = "INTERNAL EXECUTION",
            boxes = listOf(
                SketchBox("Input / Call", "Triggers rule", "left", true),
                SketchBox("State Update", "Allocated / Checked", "left", true),
                SketchBox("Engine Action", "Core work runs", "right", true),
                SketchBox("Final Result", "Returned cleanly", "right", false),
            ),
            arrows = listOf(SketchArrow(0, 2, "dispatches"), SketchArrow(1, 3, "produces")),
            footerNote = "Step through each state change slowly to lock in the mental model.",
        )
        val pitfallSketch = ChalkSketchSpec(
            kind = SketchKind.COMPARE_SPLIT,
            title = "Expert vs Beginner Mistake",
            leftHeader = "COMMON TRAP",
            rightHeader = "EXPERT HABIT",
            boxes = listOf(
                SketchBox("Memorizing Syntax", "Breaks on edge cases", "left", false),
                SketchBox("Skipping Trace", "Hard-to-spot bugs", "left", false),
                SketchBox("Trace State Step-by-Step", "Predicts exact output", "right", true),
                SketchBox("Verify Edge Inputs", "Null, 0, empty, bounds", "right", true),
            ),
            footerNote = "Great engineers always trace what happens at step 1, middle, and boundary.",
        )
        return listOf(
            DeepStep(
                stepNumber = 1,
                title = "Big Picture & Mental Model",
                headline = "Understand WHY $cleanCh exists before syntax",
                intuition = "Every feature in $courseTitle solves one real problem cleanly. Instead of memorizing rules, picture the data moving across the sketch above from start to finish.",
                underTheHood = "At runtime, each stage transforms your input step by step with predictable state — nothing happens magically.",
                watchOut = "Don't jump straight to coding before picturing what goes in and what comes out.",
                codeTrace = liveCode.lines().take(5).joinToString("\n"),
                sketch = mainSketch,
            ),
            DeepStep(
                stepNumber = 2,
                title = "Under the Hood: Step-by-Step Execution",
                headline = "How memory, pointers, or control flow actually move",
                intuition = "Watch what happens inside memory when $cleanCh runs: each instruction either reads an existing value, opens a new frame/slot, or routes execution down a branch.",
                underTheHood = "Understanding this internal transition lets you trace ANY tricky interview or real-world problem by hand.",
                watchOut = "Forgetting initial values or mutating shared state causes 80% of beginner bugs here.",
                codeTrace = liveCode.lines().drop(1).take(6).joinToString("\n"),
                sketch = traceSketch,
            ),
            DeepStep(
                stepNumber = 3,
                title = "Expert Edge Cases & Pro Habit",
                headline = "What separates an expert from guessing",
                intuition = "Once the normal flow makes sense, experts immediately ask: What breaks when input is empty, huge, null, or repeated?",
                underTheHood = "Checking boundary behavior protects both correctness and performance in real projects.",
                watchOut = "Tap 'Generate Deep Sketches' below to get AI custom deep-dive diagrams tailored to your exact question!",
                sketch = pitfallSketch,
            ),
        )
    }

    fun buildFallbackQuiz(
        courseTitle: String,
        chapterTitle: String,
        preferredLanguage: String,
    ): List<LearnQuizQuestion> {
        val topic = chapterTitle.replace(Regex("^Chapter\\s*\\d+\\s*[:.\\-]?\\s*", RegexOption.IGNORE_CASE), "").trim()
            .ifBlank { courseTitle.ifBlank { "Core Programming" } }
        val langNote = if (preferredLanguage.equals("Telugu", ignoreCase = true) || preferredLanguage.equals("Tenglish", ignoreCase = true)) {
            "Concept clear ga ardam cheskovali — logic & execution flow main."
        } else {
            "Focus on core behavior and step-by-step execution."
        }
        return listOf(
            LearnQuizQuestion(
                question = "In '$topic', what is the best way to predict exact program behavior before running code?",
                options = listOf(
                    "Trace inputs -> state/memory updates -> output step-by-step",
                    "Memorize keywords without checking data flow",
                    "Guess based on variable names alone",
                    "Ignore edge cases and compile repeatedly",
                ),
                correctIndex = 0,
                explanation = "Step-by-step state & flow tracing guarantees you understand why an output happens. $langNote",
            ),
            LearnQuizQuestion(
                question = "When learning '$topic' in ${courseTitle.ifBlank { "this subject" }}, what should you check FIRST when debugging unexpected output?",
                options = listOf(
                    "Change random lines until errors vanish",
                    "Inspect initial inputs, loop/branch conditions, and intermediate state",
                    "Delete comments and rename files",
                    "Skip testing boundary inputs",
                ),
                correctIndex = 1,
                explanation = "Almost every bug in '$topic' comes from wrong initial assumptions, boundary conditions, or uninspected intermediate state.",
            ),
            LearnQuizQuestion(
                question = "Why do experts draw diagrams / memory sketches for '$topic'?",
                options = listOf(
                    "To make notes look decorative",
                    "Because code cannot be tested on a computer",
                    "To visualize references, branches, and state changes unambiguously",
                    "To avoid writing examples",
                ),
                correctIndex = 2,
                explanation = "Visual sketches expose hidden pointers, data ownership, and branch transitions immediately.",
            ),
        )
    }
}

/**
 * Full 45–65 minute chapter breakdown into ordered micro-lessons so no chapter
 * is ever compressed into a shallow 10-minute summary.
 */
object MasterDeepLearnCatalog {
    fun buildSubModules(
        courseTitle: String,
        chapter: LearnChapter,
        completedKeys: Set<String> = emptySet(),
    ): List<DeepLearnSubModule> {
        val matchedTemplate = MasterSyllabusCatalog.findTemplate(courseTitle)
        val raw = when {
            matchedTemplate?.id == "java" ||
                (matchedTemplate == null && courseTitle.contains("java", ignoreCase = true) && !courseTitle.contains("javascript", ignoreCase = true)) ->
                javaChapterModules(chapter.number, chapter)
            matchedTemplate != null ->
                CoreLanguagesSubChaptersA.deepModules(matchedTemplate.id, chapter.number)
                    ?: CoreLanguagesSubChaptersB.deepModules(matchedTemplate.id, chapter.number)
                    ?: BTechCoreSystemsCatalog.deepModules(matchedTemplate.id, chapter.number)
                    ?: BTechAiTheoryCatalog.deepModules(matchedTemplate.id, chapter.number)
                    ?: BTechCloudSecEceCatalog.deepModules(matchedTemplate.id, chapter.number)
                    ?: genericMasterModules(courseTitle, chapter)
            else -> genericMasterModules(courseTitle, chapter)
        }
        return raw.mapIndexed { idx, spec ->
            val key = subKey(courseTitle, chapter.number, idx)
            spec.copy(
                index = idx,
                completed = key in completedKeys,
            )
        }
    }

    fun subKey(courseTitle: String, chapterNumber: Int, subIndex: Int): String =
        "${courseTitle.trim().lowercase()}|ch$chapterNumber|sub$subIndex"

    private fun m(title: String, mins: Int, focus: String) =
        DeepLearnSubModule(index = 0, title = title, estimatedMinutes = mins, focusAreas = focus)

    private fun javaChapterModules(num: Int, ch: LearnChapter): List<DeepLearnSubModule> = when (num) {
        1 -> listOf(
            m("1. Why Java? History & Real-World Usage", 6, "Platform independence (WORA), Enterprise/Android/Backend, Java editions (SE/EE/ME)"),
            m("2. Setting Up JDK & Writing Your First .java File", 7, "File naming rule, class declaration, javac & java CLI commands, package basics"),
            m("3. Compilation Pipeline: .java → Bytecode (.class)", 8, "javac compiler phases, syntax checking, bytecode format, why not direct machine code"),
            m("4. JDK vs JRE vs JVM Deep Comparison", 9, "Exact tools inside JDK, libraries in JRE, runtime responsibilities of JVM"),
            m("5. Inside JVM Architecture", 12, "ClassLoader (Loading/Linking/Init), Memory Areas (Method/Heap/Stack/PC), JIT & Garbage Collector"),
            m("6. Decoding public static void main(String[] args)", 8, "Every single keyword decoded, valid overload signatures, command line arguments"),
            m("7. Common Setup Errors, Comments & Practice Lab", 8, "ClassNotFoundException, NoSuchMethodError, single/multi/javadoc comments, 3 mini exercises"),
        )
        2 -> listOf(
            m("1. How Variables Work in Stack Memory", 7, "Declaration vs initialization, naming rules, scope, uninitialized local variable error"),
            m("2. All 8 Primitive Data Types & Exact Byte Sizes", 10, "byte, short, int, long, float, double, char (Unicode), boolean + ranges & defaults"),
            m("3. Literals, Number Systems & Suffixes", 7, "Binary/Hex/Octal, underscore separators, L/F/D suffixes, scientific notation"),
            m("4. Implicit Widening vs Explicit Narrowing Casting", 9, "Safe promotion, manual cast syntax, overflow/wraparound & precision loss"),
            m("5. Wrapper Classes, Autoboxing & Unboxing", 9, "Integer/Double/Boolean, Integer Cache (-128..127), NullPointerException trap"),
            m("6. var Inference, Constants (final) & Practice", 8, "Local var rules, final immutability, interview trick questions & dry-run trace"),
        )
        3 -> listOf(
            m("1. Arithmetic, Unary & Compound Assignment", 9, "Integer vs float division, modulo sign rule, ++x vs x++ trace"),
            m("2. Relational & Logical Short-Circuit Operators", 9, "&& vs &, || vs |, short-circuit safety with null checks"),
            m("3. Bitwise & Shift Operators Deep Dive", 11, "AND/OR/XOR/NOT, <<, >>, >>>, even/odd & bitmask tricks"),
            m("4. Ternary, instanceof & Assignment Chaining", 7, "Nested ternary readability, pattern matching instanceof"),
            m("5. Operator Precedence, Associativity & Traps", 11, "Full precedence table, left-to-right evaluation, expression dry runs"),
        )
        4 -> listOf(
            m("1. Console Output & Formatting (printf)", 8, "print vs println vs printf format specifiers, escape sequences"),
            m("2. Scanner Input & The nextLine() Buffer Trap", 9, "Reading int/double/String safely, closing resources, BufferedReader contrast"),
            m("3. if, else-if Ladders & Nested Conditions", 9, "Branch flowcharts, dangling-else trap, clean guard clauses"),
            m("4. Classic switch vs Modern Switch Expressions", 10, "Fall-through bug, break, arrow syntax (->), yield, enum/String switches"),
            m("5. Real-World Menu & Validation Practice Lab", 10, "ATM/Calculator branching trace, boundary conditions & interview Qs"),
        )
        5 -> listOf(
            m("1. Anatomy of for Loops & Dry-Run Tracing", 8, "Init, condition, body, update, infinite loops, multiple loop vars"),
            m("2. while vs do-while & Entry/Exit Checks", 7, "Menu retries, unknown iteration counts, off-by-one bugs"),
            m("3. Enhanced for-each & Its Limitations", 6, "Clean read-only iteration, why modifying index/elements fails"),
            m("4. Nested Loops & Pattern Logic", 12, "Row/column thinking, star/number patterns, O(n²) cost"),
            m("5. break, continue & Labeled Jumps", 8, "Skipping iterations, breaking nested loops cleanly"),
            m("6. Classic Loop Problems & Dry-Run Quiz", 9, "Prime check, digit reverse, Fibonacci, GCD edge cases"),
        )
        6 -> listOf(
            m("1. Why Methods? Signatures & Clean Decomposition", 7, "Return types, parameters vs arguments, pass-by-value truth in Java"),
            m("2. Method Overloading & Compile-Time Resolution", 9, "Parameter count/type/order, widening vs boxing vs varargs priority"),
            m("3. Varargs & Helper Utility Methods", 6, "Syntax rules, array backing, ambiguity pitfalls"),
            m("4. JVM Call Stack & Frame Lifecycle", 10, "Push/pop frames, local variable isolation, StackOverflowError"),
            m("5. Recursion Mental Model: Base Case & Tree", 12, "Factorial, Fibonacci, call tree tracing, recursion vs iteration"),
            m("6. Stack Trace Debugging & Practice Lab", 8, "Reading real exception traces, recursion dry-run exercises"),
        )
        7 -> listOf(
            m("1. Contiguous Heap Layout & Indexing Math", 8, "Base + i×size O(1) lookup, default zero/null values, length field"),
            m("2. Creating, Initializing & Traversing 1D Arrays", 7, "Array literals, new keyword, shallow copy vs deep copy"),
            m("3. Reference Passing & Array Mutation Bugs", 8, "Aliasing two refs, ArrayIndexOutOfBoundsException prevention"),
            m("4. 2D Matrices & Jagged Arrays in Memory", 10, "Array of array references, row/col traversal, transpose & diagonals"),
            m("5. java.util.Arrays Utility & Sorting/Searching", 7, "sort, binarySearch, copyOf, equals, deepToString"),
            m("6. Classic Interview Array Patterns", 10, "Max/min, reverse in-place, prefix sum, two-pointer intro"),
        )
        8 -> listOf(
            m("1. Why Strings Are Immutable in Java", 9, "Security, thread-safety, hashcode caching, pool sharing"),
            m("2. String Constant Pool vs Heap Allocation", 10, "Literals vs new String(), intern(), == vs .equals()"),
            m("3. Essential String APIs & Edge Cases", 9, "substring, split, trim/strip, compareTo, indexOf, regex traps"),
            m("4. StringBuilder & StringBuffer Internals", 10, "Mutable char/byte buffer, capacity doubling, loop concat O(n²) vs O(n)"),
            m("5. Character Encoding, Immutability Lab & Qs", 9, "Anagram/palindrome trace, compact strings, top interview Qs"),
        )
        9 -> listOf(
            m("1. Classes as Blueprints & Objects on Heap", 8, "State + behavior, reference variables, null references"),
            m("2. Constructors, Overloading & this() Chaining", 10, "Default constructor rule, parameterized constructors, this keyword"),
            m("3. Encapsulation & Access Modifiers Table", 9, "private/default/protected/public visibility, getters/setters validation"),
            m("4. static Fields, Methods & Init Blocks", 9, "Class-level memory vs instance memory, static execution order"),
            m("5. Object Lifecycle, Garbage Collection & Design Lab", 9, "Eligible for GC, clean domain class walkthrough, common OOP traps"),
        )
        10 -> listOf(
            m("1. IS-A Relationships & extends Mechanics", 8, "Single/multilevel/hierarchical inheritance, why no multiple class inheritance"),
            m("2. super Keyword & Constructor Chaining Order", 9, "Parent constructor runs first, shadowing fields vs calling methods"),
            m("3. Method Overriding vs Hiding & @Override", 9, "Covariant returns, access narrowing rules, static method hiding"),
            m("4. Runtime Polymorphism & Dynamic Dispatch", 11, "Parent ref = Child obj, vtable lookup, compile-time vs runtime types"),
            m("5. Upcasting, Downcasting & ClassCastException", 8, "Safe instanceof checks, final classes/methods, interview puzzles"),
        )
        11 -> listOf(
            m("1. Abstraction Mindset: Hiding Implementation", 8, "Abstract classes vs concrete classes, partial contracts"),
            m("2. Interfaces, Contracts & Multiple Implementation", 10, "public static final fields, default/static/private interface methods"),
            m("3. Abstract Class vs Interface (When to Pick What)", 10, "Side-by-side matrix, diamond problem resolution in Java 8+"),
            m("4. Enums, Constructors & Constant-Specific Logic", 9, "Type-safe constants, values(), EnumSet/EnumMap"),
            m("5. Records, Sealed Classes & Modern Modeling", 9, "Immutable DTO records, exhaustive switch with sealed hierarchies"),
        )
        12 -> listOf(
            m("1. Throwable Hierarchy: Error vs Exception", 9, "Checked vs unchecked exceptions, runtime bugs vs recoverable failures"),
            m("2. try-catch Control Flow & Multi-Catch Ordering", 10, "Specific before general, exception propagation up call stack"),
            m("3. finally Block Guarantees & Return Traps", 9, "What happens when finally has return or throws"),
            m("4. throw vs throws & Custom Domain Exceptions", 9, "Checked vs unchecked custom exceptions, preserving root cause"),
            m("5. try-with-Resources & Suppressed Exceptions", 9, "AutoCloseable, reverse closing order, best practices"),
        )
        13 -> listOf(
            m("1. Collections Architecture & Generics Basics", 9, "Iterable/Collection/Map, type safety, wildcards (? extends / ? super)"),
            m("2. ArrayList vs LinkedList Internals", 10, "Dynamic resize 1.5×, doubly-linked nodes, O(1) vs O(n) matrix"),
            m("3. HashSet, LinkedHashSet & TreeSet", 8, "Uniqueness, ordering guarantees, Comparable vs Comparator"),
            m("4. HashMap Deep Internals (Buckets, Hashing, Treeify)", 12, "hashCode() + equals() contract, collisions, load factor 0.75, Java 8 red-black tree"),
            m("5. Queue, Deque, PriorityQueue & Iteration Traps", 9, "ArrayDeque, heap priority queue, ConcurrentModificationException"),
        )
        14 -> listOf(
            m("1. Modern File I/O (java.nio.file.Files)", 9, "Path, BufferedReader/Writer, reading/writing safely with UTF-8"),
            m("2. Functional Interfaces & Lambda Expressions", 9, "Predicate, Function, Consumer, Supplier, method references (::)"),
            m("3. Streams Pipeline: Lazy Intermediate vs Terminal", 11, "filter/map/flatMap/sorted vs collect/reduce/count, single-use rule"),
            m("4. Collectors, groupingBy & Parallel Stream Risks", 9, "Real-world aggregation pipelines, when parallel hurts"),
            m("5. Optional<T> Best Practices & Anti-Patterns", 8, "orElse vs orElseGet, avoiding .get() & null field anti-pattern"),
        )
        15 -> listOf(
            m("1. Processes vs Threads & OS Scheduling", 8, "Shared heap vs per-thread stack, why concurrency is hard"),
            m("2. Thread Lifecycle States & Creation Ways", 9, "NEW/RUNNABLE/BLOCKED/WAITING/TIMED_WAITING/TERMINATED, Runnable/Callable"),
            m("3. Race Conditions, synchronized & volatile", 11, "Monitor locks, visibility vs atomicity, deadlock 4 conditions"),
            m("4. ExecutorService, Thread Pools & CompletableFuture", 10, "Fixed/cached pools, Future, async pipelines, graceful shutdown"),
            m("5. End-to-End Java Mini Project Architecture", 10, "Putting OOP, Collections, Streams, Exceptions & Threads together"),
        )
        else -> genericMasterModules("Java Programming", ch)
    }

    private fun genericMasterModules(courseTitle: String, ch: LearnChapter): List<DeepLearnSubModule> {
        val topics = ch.keyTopics.split(Regex("[,·;]")).map { it.trim() }.filter { it.isNotBlank() }
        val list = mutableListOf(
            m(
                "1. Why ${ch.title} Exists & Big Picture",
                8,
                "Real-world problem it solves, core mental model, where it fits in $courseTitle",
            ),
        )
        topics.take(4).forEachIndexed { idx, t ->
            list += m(
                "${idx + 2}. Deep Dive: $t",
                9 + (idx % 2) * 2,
                "Complete rules, exact syntax/mechanics, internal flow, and worked example for $t",
            )
        }
        val nextNum = list.size + 1
        list += m(
            "$nextNum. Complete Worked Examples & Line-by-Line Trace",
            10,
            "Real end-to-end example(s), memory/output tracing, and modifying inputs",
        )
        list += m(
            "${nextNum + 1}. Edge Cases, Common Bugs & Interview Q&A",
            9,
            "Subtle traps beginners hit, performance trade-offs, and top interview questions",
        )
        return list
    }
}

/**
 * Reactive, thread-safe persistent store backing Loom's Learn Anything classroom & Live Blackboard.
 */
class LearnStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("loom_learn_store", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateLock = Any()

    @Volatile
    private var activeDiagramRequestSeq = 0L

    @Volatile
    private var boardRevisionSeq = 0L

    @Volatile
    private var lessonTurnActive = false

    private val _state = MutableStateFlow(load().also {
        boardRevisionSeq = it.boardRevision
    })
    val state: StateFlow<LearnBoardState> = _state.asStateFlow()

    fun reloadFromPrefs() {
        synchronized(stateLock) {
            val loaded = load()
            boardRevisionSeq = loaded.boardRevision
            _state.value = loaded
        }
    }

    fun setPreferredLanguage(lang: String) {
        val clean = lang.trim().ifBlank { "Telugu" }
        updateAndSave { it.copy(preferredLanguage = clean) }
    }

    fun setActiveScreen(screen: LearnScreen) {
        updateAndSave { it.copy(activeScreen = screen) }
    }

    fun markLessonTurnActive() {
        lessonTurnActive = true
    }

    fun isLessonTurnActive(): Boolean = lessonTurnActive || _state.value.isTeachingLive

    /**
     * Immediately loads a verified Master Syllabus into the Syllabus screen on chip tap
     * with zero network/LLM latency.
     */
    fun loadMasterSyllabusForSubject(
        subject: String,
        preferredLanguage: String? = null,
    ): LearnBoardState {
        val template = MasterSyllabusCatalog.findTemplate(subject)
        val cleanSubject = template?.displayTitle ?: subject.trim().ifBlank { "Core Subject" }
        val chapters = template?.chapters ?: MasterSyllabusCatalog.buildCustomBaseline(cleanSubject)
        val source = if (template != null) "master" else "fallback"
        val now = System.currentTimeMillis()
        val rev = ++boardRevisionSeq
        ++activeDiagramRequestSeq
        return updateAndSave { cur ->
            val lang = preferredLanguage?.trim()?.takeIf { it.isNotBlank() } ?: cur.preferredLanguage
            val sameCourse = cur.courseTitle.equals(cleanSubject, ignoreCase = true)
            val completedMap = if (sameCourse) cur.chapters.associate { it.title to it.completed } else emptyMap()
            val mergedChapters = chapters.map { ch -> ch.copy(completed = completedMap[ch.title] == true) }
            val activeNum = if (sameCourse) cur.currentChapterNumber.coerceIn(1, mergedChapters.size) else 1
            cur.copy(
                courseTitle = cleanSubject,
                preferredLanguage = lang,
                activeScreen = LearnScreen.SYLLABUS,
                syllabusSource = source,
                chapters = mergedChapters,
                currentChapterNumber = activeNum,
                lessonTitle = if (sameCourse) cur.lessonTitle else "",
                analogy = if (sameCourse) cur.analogy else "",
                boardPoints = if (sameCourse) cur.boardPoints else emptyList(),
                liveExampleCode = if (sameCourse) cur.liveExampleCode else "",
                exampleWalkthrough = if (sameCourse) cur.exampleWalkthrough else "",
                expectedOutput = if (sameCourse) cur.expectedOutput else "",
                practiceQuestion = if (sameCourse) cur.practiceQuestion else "",
                mainSketch = if (sameCourse) cur.mainSketch else ChalkSketchSpec(),
                deepSteps = if (sameCourse) cur.deepSteps else emptyList(),
                activeDeepStepIndex = if (sameCourse) cur.activeDeepStepIndex else 0,
                quizQuestions = if (sameCourse) cur.quizQuestions else emptyList(),
                quizCurrentIndex = if (sameCourse) cur.quizCurrentIndex else 0,
                quizSelectedAnswers = if (sameCourse) cur.quizSelectedAnswers else emptyMap(),
                isQuizOpen = false,
                deepLearn = if (sameCourse) cur.deepLearn else DeepLearnChapterState(),
                diagramTitle = if (sameCourse) cur.diagramTitle else "",
                diagramFlow = if (sameCourse) cur.diagramFlow else "",
                diagramImagePath = if (sameCourse) cur.diagramImagePath else "",
                diagramImageUrl = if (sameCourse) cur.diagramImageUrl else "",
                diagramCaption = if (sameCourse) cur.diagramCaption else "",
                internetSummary = if (sameCourse) cur.internetSummary else "",
                diagramStatus = if (sameCourse) cur.diagramStatus else "",
                isFetchingDiagram = false,
                boardRevision = rev,
                liveBoardTranscript = "",
                isTeachingLive = false,
                lastBoardError = "",
                updatedAtMs = now,
            )
        }
    }

    fun startCourse(
        subject: String,
        preferredLanguage: String,
        rawChapters: String,
        freshStart: Boolean = false,
    ): LearnBoardState {
        val template = MasterSyllabusCatalog.findTemplate(subject)
        val cleanSubject = template?.displayTitle ?: subject.trim().ifBlank { "General Subject" }
        val parsed = LearnAnythingParser.parseChapterList(rawChapters)
        val (mergedChapters, source) = MasterSyllabusCatalog.mergeWithSyllabus(cleanSubject, parsed, minChapters = 10)
        val now = System.currentTimeMillis()
        val rev = ++boardRevisionSeq
        ++activeDiagramRequestSeq
        lessonTurnActive = true

        return updateAndSave { cur ->
            val lang = preferredLanguage.trim().ifBlank { cur.preferredLanguage.ifBlank { "Telugu" } }
            computeStartCourseState(
                current = cur,
                cleanSubject = cleanSubject,
                preferredLanguage = lang,
                chapters = mergedChapters,
                syllabusSource = source,
                freshStart = freshStart,
                boardRevision = rev,
                nowMs = now,
            )
        }
    }

    fun updateBoard(
        chapterNumber: Int?,
        lessonTitle: String,
        boardPointsRaw: String,
        analogy: String = "",
        liveExampleCode: String,
        expectedOutput: String = "",
        exampleWalkthrough: String,
        practiceQuestion: String = "",
        diagramTitle: String,
        diagramFlow: String,
        diagramSearchQuery: String,
        clearPrevious: Boolean = false,
        sketchJson: String = "",
        deepStepsJson: String = "",
        quizJson: String = "",
    ): LearnBoardState {
        val reqSeq = ++activeDiagramRequestSeq
        val rev = ++boardRevisionSeq
        lessonTurnActive = true
        val now = System.currentTimeMillis()

        val next = updateAndSave { cur ->
            computeUpdatedBoardState(
                current = cur,
                chapterNumber = chapterNumber,
                lessonTitle = lessonTitle,
                boardPointsRaw = boardPointsRaw,
                analogy = analogy,
                liveExampleCode = liveExampleCode,
                expectedOutput = expectedOutput,
                exampleWalkthrough = exampleWalkthrough,
                practiceQuestion = practiceQuestion,
                diagramTitle = diagramTitle,
                diagramFlow = diagramFlow,
                boardRevision = rev,
                nowMs = now,
                clearPrevious = clearPrevious,
                sketchJson = sketchJson,
                deepStepsJson = deepStepsJson,
                quizJson = quizJson,
            )
        }

        val chObj = next.chapters.firstOrNull { it.number == next.currentChapterNumber }
        val queryToFetch = diagramSearchQuery.trim()
            .ifBlank { chObj?.defaultDiagramQuery.orEmpty() }
            .ifBlank {
                val baseTitle = chObj?.title ?: next.lessonTitle
                if (next.courseTitle.isNotBlank() && baseTitle.isNotBlank()) "${next.courseTitle} $baseTitle"
                else baseTitle
            }
        if (queryToFetch.isNotBlank()) {
            fetchDiagramAsync(queryToFetch, next.currentChapterNumber, reqSeq)
        }
        return next
    }

    fun setActiveDeepStep(index: Int) {
        updateAndSave { cur ->
            if (cur.deepSteps.isEmpty()) cur
            else cur.copy(activeDeepStepIndex = index.coerceIn(0, cur.deepSteps.lastIndex))
        }
    }

    fun advanceDeepStep(): Boolean {
        var moved = false
        updateAndSave { cur ->
            if (cur.deepSteps.isNotEmpty() && cur.activeDeepStepIndex < cur.deepSteps.lastIndex) {
                moved = true
                cur.copy(activeDeepStepIndex = cur.activeDeepStepIndex + 1)
            } else {
                cur
            }
        }
        return moved
    }

    fun generateDeepExplanationAsync() {
        val snap = _state.value
        val topicTitle = snap.lessonTitle.ifBlank {
            snap.chapters.firstOrNull { it.number == snap.currentChapterNumber }?.title
                ?: snap.courseTitle.ifBlank { "Concept" }
        }
        val subject = snap.courseTitle.ifBlank { topicTitle }
        val lang = snap.preferredLanguage.ifBlank { "Telugu" }
        val targetChapter = snap.currentChapterNumber
        updateLiveOnly { it.copy(isGeneratingDeep = true, lastBoardError = "") }

        scope.launch {
            val llmPrompt = buildString {
                append("Create a 4-step DEEP EXPERT teaching sequence with visual blackboard sketches for '$topicTitle' in '$subject' tailored for a student learning in '$lang'.\n")
                append("Do NOT rush through short summary bullets. Teach like a master senior engineer drawing step-by-step on a chalkboard: explain WHY, HOW memory/flow moves step-by-step, and common pitfalls.\n")
                append("Output ONLY valid JSON array of 4 objects. Each object schema:\n")
                append("{\n")
                append("  \"step\": 1,\n")
                append("  \"title\": \"Step 1: short clear phase title\",\n")
                append("  \"headline\": \"1-line crisp mental model\",\n")
                append("  \"intuition\": \"2-4 simple, clear, deep sentences explaining the idea like an expert talking to a friend (no clumsy walls of jargon)\",\n")
                append("  \"under_the_hood\": \"2 sentences showing internal memory, pointers, stack/heap, or runtime mechanics\",\n")
                append("  \"watch_out\": \"1 common beginner mistake + how to avoid it\",\n")
                append("  \"code_trace\": \"short 3-6 line snippet illustrating THIS step\",\n")
                append("  \"sketch\": {\n")
                append("    \"kind\": \"ONE OF: MEMORY_MAP | FLOW_BRANCH | ARRAY_TRACE | COMPARE_SPLIT | GRAPH_TREE | FLOW_PIPELINE\",\n")
                append("    \"title\": \"Short sketch title\",\n")
                append("    \"left_header\": \"Left zone header (for MEMORY_MAP / COMPARE_SPLIT)\",\n")
                append("    \"right_header\": \"Right zone header (for MEMORY_MAP / COMPARE_SPLIT)\",\n")
                append("    \"boxes\": [{\"label\":\"short box label\",\"detail\":\"2-4 word subtext\",\"zone\":\"left|right|top|decision|true|false|bottom|cell|node|main\",\"active\":true}],\n")
                append("    \"arrows\": [{\"from\":0,\"to\":2,\"label\":\"pointer/flow\",\"dashed\":false}],\n")
                append("    \"footer\": \"1-line chalk takeaway under the sketch\"\n")
                append("  }\n")
                append("}")
            }

            val aiSteps = runCatching {
                val raw = callStructuredLlm(
                    systemPrompt = "You are a master Computer Science & Engineering blackboard educator. Return ONLY valid JSON (no markdown fences).",
                    userPrompt = llmPrompt,
                )
                LearnAnythingParser.parseDeepSteps(raw)
            }.getOrDefault(emptyList())

            val finalSteps = if (aiSteps.size >= 2) {
                aiSteps
            } else {
                MasterDeepSketchFactory.buildStarterDeepSteps(
                    courseTitle = subject,
                    chapterTitle = topicTitle,
                    flow = snap.diagramFlow,
                    liveCode = snap.liveExampleCode,
                )
            }

            updateAndSave { cur ->
                if (cur.currentChapterNumber != targetChapter) cur.copy(isGeneratingDeep = false)
                else cur.copy(
                    isGeneratingDeep = false,
                    deepSteps = finalSteps,
                    activeDeepStepIndex = 0,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }
        }
    }

    fun openQuizPanel() {
        val snap = _state.value
        updateLiveOnly { it.copy(isQuizOpen = true) }
        if (snap.quizQuestions.isEmpty()) {
            generateQuizAsync(forceRefresh = true)
        }
    }

    fun closeQuizPanel() {
        updateLiveOnly { it.copy(isQuizOpen = false) }
    }

    fun selectQuizOption(questionIndex: Int, optionIndex: Int) {
        val snap = _state.value
        val q = snap.quizQuestions.getOrNull(questionIndex)
        if (q != null && optionIndex != q.correctIndex) {
            LearnRevisionStore.get(appContext).addWeakCard(
                courseTitle = snap.courseTitle.ifBlank { "Study" },
                chapterNumber = snap.currentChapterNumber,
                topicTitle = snap.lessonTitle.ifBlank { "Ch ${snap.currentChapterNumber}" },
                prompt = if (q.codeSnippet.isNotBlank()) "${q.question}\n\n${q.codeSnippet}" else q.question,
                answer = "Correct: ${q.options.getOrElse(q.correctIndex) { "" }}\nWhy: ${q.explanation}",
            )
        }
        updateAndSave { cur ->
            if (questionIndex !in cur.quizQuestions.indices) cur
            else cur.copy(
                quizSelectedAnswers = cur.quizSelectedAnswers + (questionIndex to optionIndex),
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    fun nextQuizQuestion() {
        updateAndSave { cur ->
            if (cur.quizQuestions.isEmpty()) cur
            else cur.copy(
                quizCurrentIndex = (cur.quizCurrentIndex + 1).coerceAtMost(cur.quizQuestions.size),
            )
        }
    }

    fun retryQuiz() {
        updateAndSave { cur ->
            cur.copy(
                quizCurrentIndex = 0,
                quizSelectedAnswers = emptyMap(),
            )
        }
    }

    fun setQuizQuestions(questions: List<LearnQuizQuestion>, openPanel: Boolean = true) {
        if (questions.isEmpty()) return
        updateAndSave { cur ->
            cur.copy(
                quizQuestions = questions,
                quizCurrentIndex = 0,
                quizSelectedAnswers = emptyMap(),
                isGeneratingQuiz = false,
                isQuizOpen = openPanel || cur.isQuizOpen,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    fun generateQuizAsync(forceRefresh: Boolean = false) {
        val cur = _state.value
        if (cur.isGeneratingQuiz && !forceRefresh) return
        val topicTitle = cur.lessonTitle.ifBlank {
            cur.chapters.firstOrNull { it.number == cur.currentChapterNumber }?.title
                ?: cur.courseTitle.ifBlank { "Core Programming" }
        }
        val subject = cur.courseTitle.ifBlank { topicTitle }
        val lang = cur.preferredLanguage.ifBlank { "Telugu" }
        val targetChapter = cur.currentChapterNumber

        updateLiveOnly {
            it.copy(
                isQuizOpen = true,
                isGeneratingQuiz = true,
                quizCurrentIndex = 0,
                quizSelectedAnswers = emptyMap(),
            )
        }

        scope.launch {
            val notesHint = cur.boardPoints.take(5).joinToString(" | ")
            val prompt = buildString {
                append("Create 4 crisp multiple-choice quiz questions testing real understanding (not rote memorization) of '$topicTitle' in '$subject' for a learner in '$lang'.\n")
                if (notesHint.isNotBlank()) append("Chapter notes: $notesHint\n")
                append("Include at least 2 code-trace / output or bug-spotting questions if applicable.\n")
                append("Return ONLY a JSON array of 4 objects with schema:\n")
                append("[{\"question\":\"...\",\"code_snippet\":\"optional short 2-5 line code or empty\",\"options\":[\"A text\",\"B text\",\"C text\",\"D text\"],\"correct_index\":0,\"explanation\":\"clear 2-sentence expert explanation why\"}]")
            }

            val parsed = runCatching {
                val raw = callStructuredLlm(
                    systemPrompt = "You are an expert technical instructor. Output ONLY valid JSON array with 4 quiz objects (no markdown fences).",
                    userPrompt = prompt,
                )
                LearnAnythingParser.parseQuizQuestions(raw)
            }.getOrDefault(emptyList())

            val finalQuiz = if (parsed.isNotEmpty()) {
                parsed
            } else {
                MasterDeepSketchFactory.buildFallbackQuiz(subject, topicTitle, lang)
            }

            updateAndSave { st ->
                if (st.currentChapterNumber != targetChapter) st.copy(isGeneratingQuiz = false)
                else st.copy(
                    quizQuestions = finalQuiz,
                    quizCurrentIndex = 0,
                    quizSelectedAnswers = emptyMap(),
                    isGeneratingQuiz = false,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }
        }
    }

    private suspend fun callStructuredLlm(
        systemPrompt: String,
        userPrompt: String,
    ): String {
        val settings = SettingsStore.get(appContext).current()
        val usage = UsageTracker.get(appContext).usage.value
        val reqCtx = LlmRequestContext(
            clientId = usage.clientId,
            dailyVoiceSeconds = usage.voiceSeconds,
            dailyRequests = usage.requests,
        )
        val messages = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("content", userPrompt),
        )
        val sb = StringBuilder()
        RoutingLlmClient().streamTurn(
            messages = messages,
            systemPrompt = systemPrompt,
            tools = JSONArray(),
            settings = settings,
            requestContext = reqCtx,
        ).collect { ev ->
            if (ev is LlmStreamEvent.TextDelta) {
                sb.append(ev.text)
            }
        }
        return sb.toString()
    }

    fun openDeepLearnChapter(
        chapterNumber: Int,
        autoStartFirst: Boolean = true,
        initialSubIndex: Int? = null,
    ) {
        val cur = _state.value
        val ch = cur.chapters.firstOrNull { it.number == chapterNumber }
            ?: cur.chapters.firstOrNull()
            ?: LearnChapter(number = chapterNumber, title = cur.lessonTitle.ifBlank { cur.courseTitle.ifBlank { "Chapter $chapterNumber" } })
        val course = cur.courseTitle.ifBlank { "Core Subject" }
        val lang = cur.preferredLanguage.ifBlank { "Telugu" }
        val subs = MasterDeepLearnCatalog.buildSubModules(course, ch, cur.completedDeepSubKeys)
        val cachedDetails = mutableMapOf<Int, DeepLearnDetail>()
        subs.forEach { sub ->
            loadCachedDeepDetail(course, ch.number, sub.index, lang, ch.title, sub)?.let { cachedDetails[sub.index] = it }
        }
        val startIndex = initialSubIndex?.coerceIn(0, (subs.size - 1).coerceAtLeast(0))
            ?: subs.firstOrNull { !it.completed }?.index
            ?: 0
        val totalMins = subs.sumOf { it.estimatedMinutes }

        updateAndSave { st ->
            st.copy(
                activeScreen = LearnScreen.DEEP_LEARN,
                currentChapterNumber = ch.number,
                deepLearn = DeepLearnChapterState(
                    chapterNumber = ch.number,
                    chapterTitle = ch.title,
                    totalMinutes = totalMins,
                    subModules = subs,
                    activeSubModuleIndex = startIndex,
                    detailsByIndex = cachedDetails,
                    loadingSubModuleIndex = null,
                    error = "",
                ),
                updatedAtMs = System.currentTimeMillis(),
            )
        }
        if (autoStartFirst && startIndex !in cachedDetails) {
            generateDeepLearnDetailAsync(ch.number, startIndex)
        }
    }

    fun selectDeepLearnSubModule(subIndex: Int) {
        val dl = _state.value.deepLearn
        if (subIndex !in dl.subModules.indices) return
        val hasCached = dl.detailsByIndex.containsKey(subIndex)
        updateLiveOnly { st ->
            st.copy(
                deepLearn = st.deepLearn.copy(
                    activeSubModuleIndex = subIndex,
                    error = "",
                ),
            )
        }
        if (!hasCached) {
            generateDeepLearnDetailAsync(dl.chapterNumber, subIndex)
        }
    }

    fun markDeepLearnSubComplete(subIndex: Int, advanceNext: Boolean = true) {
        val st = _state.value
        val dl = st.deepLearn
        if (subIndex !in dl.subModules.indices) return
        val key = MasterDeepLearnCatalog.subKey(st.courseTitle.ifBlank { "Core Subject" }, dl.chapterNumber, subIndex)
        val nextKeys = st.completedDeepSubKeys + key
        val updatedSubs = dl.subModules.map { if (it.index == subIndex) it.copy(completed = true) else it }
        val targetNextIdx = if (advanceNext) {
            (subIndex + 1).takeIf { it < updatedSubs.size } ?: subIndex
        } else {
            subIndex
        }
        val allSubsDone = updatedSubs.isNotEmpty() && updatedSubs.all { it.completed }
        val alreadyDone = key in st.completedDeepSubKeys
        val completedMins = updatedSubs.firstOrNull { it.index == subIndex }?.estimatedMinutes ?: 6
        if (!alreadyDone) {
            LearnRevisionStore.get(appContext).recordStudyActivity(minutes = completedMins)
        }
        updateAndSave { cur ->
            val updatedChapters = if (allSubsDone) {
                cur.chapters.map { if (it.number == dl.chapterNumber) it.copy(completed = true) else it }
            } else {
                cur.chapters
            }
            cur.copy(
                chapters = updatedChapters,
                completedDeepSubKeys = nextKeys,
                deepLearn = cur.deepLearn.copy(
                    subModules = updatedSubs,
                    activeSubModuleIndex = targetNextIdx,
                ),
                updatedAtMs = System.currentTimeMillis(),
            )
        }
        if (advanceNext && targetNextIdx != subIndex && !dl.detailsByIndex.containsKey(targetNextIdx)) {
            generateDeepLearnDetailAsync(dl.chapterNumber, targetNextIdx)
        }
    }

    fun generateDeepLearnDetailAsync(
        chapterNumber: Int,
        subIndex: Int,
        forceRefresh: Boolean = false,
    ) {
        val snap = _state.value
        val dl = snap.deepLearn
        if (dl.chapterNumber != chapterNumber) return
        val sub = dl.subModules.getOrNull(subIndex) ?: return
        val course = snap.courseTitle.ifBlank { "Core Subject" }
        val lang = snap.preferredLanguage.ifBlank { "Telugu" }

        if (!forceRefresh && dl.detailsByIndex.containsKey(subIndex)) return

        updateLiveOnly { st ->
            st.copy(
                deepLearn = st.deepLearn.copy(
                    loadingSubModuleIndex = subIndex,
                    error = "",
                ),
            )
        }

        scope.launch {
            val prompt = buildString {
                append("You are teaching ONE complete, unhurried, university-grade deep sub-lesson of a 1-hour masterclass.\n")
                append("Subject: '$course'\n")
                append("Chapter ${dl.chapterNumber}: '${dl.chapterTitle}'\n")
                append("Sub-lesson ${sub.index + 1}/${dl.subModules.size}: '${sub.title}' (target depth: ~${sub.estimatedMinutes} minutes of real teaching)\n")
                append("Must cover EVERY detail of: ${sub.focusAreas}\n")
                append("Language for explanation: $lang (keep code & technical keywords in English; explain clearly like a great senior professor talking in simple everyday $lang — NO rushed bullets, NO skipped details!).\n")
                append("Return ONLY valid JSON object (no markdown fences) with schema:\n")
                append("{\n")
                append("  \"title\": \"${sub.title}\",\n")
                append("  \"why_it_matters\": \"2-3 crystal clear sentences on why this exact concept matters in real software/exams\",\n")
                append("  \"full_explanation\": \"Detailed 2-3 short readable paragraphs (newline separated) explaining every mechanism, step-by-step, with an everyday analogy so a beginner becomes confident\",\n")
                append("  \"rules\": [{\"term\":\"exact keyword/concept/step\",\"detail\":\"clear complete explanation with no skipped nuance\"}],  // 5 to 8 thorough items\n")
                append("  \"examples\": [{\"label\":\"Example title\",\"code\":\"complete clean 6-14 line snippet\",\"output\":\"exact output\",\"trace\":\"line-by-line dry-run trace\"}],  // 1 to 2 worked examples\n")
                append("  \"common_mistakes\": [\"mistake + exact reason why it happens and how to fix\"],  // 3 to 4 traps\n")
                append("  \"interview_qa\": [{\"q\":\"realistic interview or exam question\",\"a\":\"crisp authoritative answer\"}],  // 2 to 3 Q&As\n")
                append("  \"sketch\": {\"kind\":\"MEMORY_MAP|FLOW_BRANCH|ARRAY_TRACE|COMPARE_SPLIT|GRAPH_TREE|FLOW_PIPELINE\",\"title\":\"short title\",\"left_header\":\"\",\"right_header\":\"\",\"boxes\":[{\"label\":\"...\",\"detail\":\"...\",\"zone\":\"left|right|top|decision|true|false|bottom|cell|node|main\",\"active\":true}],\"arrows\":[{\"from\":0,\"to\":1,\"label\":\"\",\"dashed\":false}],\"footer\":\"1-line takeaway\"}\n")
                append("}")
            }

            val parsed = runCatching {
                val raw = callStructuredLlm(
                    systemPrompt = "You are a world-class Computer Science professor creating exhaustive, crystal-clear visual lessons. Return ONLY valid JSON (no markdown fences).",
                    userPrompt = prompt,
                )
                LearnAnythingParser.parseDeepLearnDetail(raw, sub, course, dl.chapterTitle)
            }.getOrNull()

            val detail = parsed ?: buildFallbackDeepDetail(course, dl.chapterTitle, sub, lang)
            saveCachedDeepDetail(course, dl.chapterNumber, sub.index, lang, detail)

            updateLiveOnly { st ->
                if (st.deepLearn.chapterNumber != chapterNumber || !st.courseTitle.equals(course, ignoreCase = true)) st
                else st.copy(
                    deepLearn = st.deepLearn.copy(
                        detailsByIndex = st.deepLearn.detailsByIndex + (subIndex to detail),
                        loadingSubModuleIndex = if (st.deepLearn.loadingSubModuleIndex == subIndex) null else st.deepLearn.loadingSubModuleIndex,
                        error = if (parsed == null) "Loaded offline blueprint — tap Regenerate when online for full AI masterclass." else "",
                    ),
                )
            }
        }
    }

    private fun buildFallbackDeepDetail(
        course: String,
        chapterTitle: String,
        sub: DeepLearnSubModule,
        lang: String,
    ): DeepLearnDetail {
        val parts = sub.focusAreas.split(Regex("[,·;]")).map { it.trim() }.filter { it.isNotBlank() }
        val rules = parts.mapIndexed { i, p ->
            DeepLearnRule(
                term = "${i + 1}. $p",
                detail = "Essential part of '${sub.title}'. Understand what it does, its exact syntax/rule, and trace one concrete case before moving on.",
            )
        }.ifEmpty {
            listOf(DeepLearnRule("Core Concept", sub.focusAreas.ifBlank { sub.title }))
        }
        return DeepLearnDetail(
            subModuleIndex = sub.index,
            title = sub.title,
            estimatedMinutes = sub.estimatedMinutes,
            whyItMatters = "This ~${sub.estimatedMinutes}-min lesson builds complete mastery over '${sub.title}' inside '$chapterTitle' ($course) so nothing gets skipped.",
            fullExplanation = "Offline study blueprint loaded in $lang. Focus areas to cover thoroughly: ${sub.focusAreas}.\n\nTap 'Teach on Buds' to hear a live step-by-step lecture or tap 'Regenerate AI' to pull the complete detailed lesson with worked examples and interview Q&A.",
            rules = rules,
            commonMistakes = listOf(
                "Skipping directly to syntax before understanding why '${sub.title}' exists.",
                "Not dry-running examples line by line with edge inputs.",
            ),
            sketch = LearnAnythingParser.buildSmartSketchForTopic("$course $chapterTitle ${sub.title}", sub.focusAreas, sub.title),
            source = "offline",
        )
    }

    private fun deepCacheFile(course: String, chapterNum: Int, subIndex: Int, language: String): File {
        val dir = File(appContext.filesDir, "learn_deep_cache").apply { mkdirs() }
        return File(dir, buildDeepCacheFileName(course, chapterNum, subIndex, language))
    }

    private fun saveCachedDeepDetail(course: String, chapterNum: Int, subIndex: Int, language: String, d: DeepLearnDetail) {
        if (d.source == "offline") return
        runCatching {
            val rulesArr = JSONArray().apply {
                d.rules.forEach { put(JSONObject().put("term", it.term).put("detail", it.detail)) }
            }
            val exArr = JSONArray().apply {
                d.examples.forEach {
                    put(JSONObject().put("label", it.label).put("code", it.code).put("output", it.output).put("trace", it.trace))
                }
            }
            val qaArr = JSONArray().apply {
                d.interviewQa.forEach { (q, a) -> put(JSONObject().put("q", q).put("a", a)) }
            }
            val root = JSONObject()
                .put("title", d.title)
                .put("why_it_matters", d.whyItMatters)
                .put("full_explanation", d.fullExplanation)
                .put("rules", rulesArr)
                .put("examples", exArr)
                .put("common_mistakes", JSONArray(d.commonMistakes))
                .put("interview_qa", qaArr)
                .put("sketch", serializeSketch(d.sketch))
            deepCacheFile(course, chapterNum, subIndex, language).writeText(root.toString())
        }
    }

    private fun loadCachedDeepDetail(
        course: String,
        chapterNum: Int,
        subIndex: Int,
        language: String,
        chapterTitle: String = "Chapter $chapterNum",
        sub: DeepLearnSubModule = DeepLearnSubModule(subIndex, "", 8, ""),
    ): DeepLearnDetail? {
        val file = deepCacheFile(course, chapterNum, subIndex, language)
        if (!file.exists()) return null
        return runCatching {
            val raw = file.readText()
            LearnAnythingParser.parseDeepLearnDetail(raw, sub, course, chapterTitle)
        }.getOrNull()
    }

    fun beginLiveTeachingTurn(resetTranscript: Boolean = true) {
        lessonTurnActive = true
        updateLiveOnly { cur ->
            cur.copy(
                isTeachingLive = true,
                liveBoardTranscript = if (resetTranscript) "" else cur.liveBoardTranscript,
            )
        }
    }

    fun appendLiveTranscript(chunk: String, replaceAll: Boolean = false) {
        val raw = chunk
        if (raw.isBlank() && !replaceAll) return
        updateLiveOnly { cur ->
            val combined = if (replaceAll) {
                raw.trim()
            } else {
                val sep = if (cur.liveBoardTranscript.isBlank() || cur.liveBoardTranscript.endsWith(" ") || raw.startsWith(" ") || raw.startsWith(".") || raw.startsWith(",")) "" else ""
                (cur.liveBoardTranscript + sep + raw).trimStart()
            }
            cur.copy(
                isTeachingLive = true,
                liveBoardTranscript = combined.takeLast(2000),
            )
        }
    }

    fun finalizeLiveTranscript(interrupted: Boolean = false) {
        lessonTurnActive = false
        val current = _state.value
        if (!current.isTeachingLive && !interrupted) return
        updateAndSave { cur ->
            cur.copy(
                isTeachingLive = false,
                updatedAtMs = if (cur.liveBoardTranscript.isNotBlank()) System.currentTimeMillis() else cur.updatedAtMs,
            )
        }
    }

    fun fetchDiagramAsync(
        query: String,
        expectedChapter: Int = _state.value.currentChapterNumber,
        explicitSeq: Long? = null,
    ) {
        val clean = DiagramFetcher.sanitizeQuery(query)
        if (clean.isBlank()) return
        val reqSeq = explicitSeq ?: ++activeDiagramRequestSeq
        val courseHint = _state.value.courseTitle
        updateLiveOnly { it.copy(isFetchingDiagram = true, diagramStatus = "fetching") }
        scope.launch {
            val result = runCatching { DiagramFetcher.fetchAndCacheSuspend(appContext, clean, courseHint) }
            synchronized(stateLock) {
                if (reqSeq != activeDiagramRequestSeq) return@launch
            }
            result.onFailure { e ->
                updateAndSave { cur ->
                    if (reqSeq != activeDiagramRequestSeq || cur.currentChapterNumber != expectedChapter) cur
                    else cur.copy(isFetchingDiagram = false, diagramStatus = "error", lastBoardError = e.message ?: "Diagram fetch failed")
                }
            }.onSuccess { (localPath, imageUrl, info) ->
                val hasImg = localPath.isNotBlank() || imageUrl.isNotBlank()
                updateAndSave { cur ->
                    if (reqSeq != activeDiagramRequestSeq || cur.currentChapterNumber != expectedChapter) cur
                    else cur.copy(
                        isFetchingDiagram = false,
                        diagramStatus = if (hasImg) "ready" else "not_found",
                        diagramImagePath = if (hasImg) localPath else "",
                        diagramImageUrl = if (hasImg) imageUrl else "",
                        diagramCaption = info?.caption?.takeIf { it.isNotBlank() } ?: cur.diagramCaption,
                        internetSummary = info?.summary?.takeIf { it.isNotBlank() } ?: cur.internetSummary,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    fun completeChapterAndNext(chapterNumber: Int?): Pair<LearnChapter?, List<LearnChapter>> {
        val targetNum = chapterNumber ?: _state.value.currentChapterNumber
        var nextCh: LearnChapter? = null
        var updatedList: List<LearnChapter> = emptyList()
        updateAndSave { state ->
            val updated = state.chapters.map { ch ->
                if (ch.number == targetNum) ch.copy(completed = true) else ch
            }
            nextCh = updated.firstOrNull { !it.completed && it.number > targetNum }
                ?: updated.firstOrNull { !it.completed }
            updatedList = updated
            state.copy(
                chapters = updated,
                currentChapterNumber = nextCh?.number ?: targetNum,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
        return nextCh to updatedList
    }

    fun selectChapter(chapterNumber: Int, openBlackboard: Boolean = false): LearnChapter? {
        val ch = _state.value.chapters.firstOrNull { it.number == chapterNumber } ?: return null
        val reqSeq = if (openBlackboard) ++activeDiagramRequestSeq else activeDiagramRequestSeq
        val rev = if (openBlackboard) ++boardRevisionSeq else _state.value.boardRevision
        val updated = updateAndSave { cur ->
            val switchToNewChapter = chapterNumber != cur.currentChapterNumber || (cur.boardPoints.isEmpty() && cur.liveExampleCode.isBlank())
            if (!openBlackboard) {
                cur.copy(currentChapterNumber = chapterNumber)
            } else if (switchToNewChapter) {
                val subtopics = ch.keyTopics
                    .split(Regex("[,·]"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                val starterPoints = if (subtopics.isNotEmpty()) {
                    subtopics.map { "Core Subtopic — $it: Preparing detailed explanation, rules & examples..." }
                } else {
                    listOf("Topic Overview — ${ch.title}: Preparing complete classroom breakdown...")
                }
                val starterSketch = LearnAnythingParser.buildSmartSketchForTopic(
                    "${cur.courseTitle} ${ch.title}",
                    ch.defaultDiagramFlow,
                    ch.title,
                )
                val starterDeep = MasterDeepSketchFactory.buildStarterDeepSteps(
                    courseTitle = cur.courseTitle.ifBlank { ch.title },
                    chapterTitle = ch.title,
                    flow = ch.defaultDiagramFlow,
                )
                cur.copy(
                    currentChapterNumber = chapterNumber,
                    activeScreen = LearnScreen.BLACKBOARD,
                    lessonTitle = "Chapter ${ch.number}: ${ch.title}",
                    boardPoints = starterPoints,
                    analogy = "",
                    liveExampleCode = "",
                    expectedOutput = "",
                    exampleWalkthrough = "Teacher is preparing detailed ${cur.preferredLanguage} notes, analogy & live code example...",
                    practiceQuestion = "",
                    diagramTitle = ch.title,
                    diagramFlow = ch.defaultDiagramFlow,
                    mainSketch = starterSketch,
                    deepSteps = starterDeep,
                    activeDeepStepIndex = 0,
                    isGeneratingDeep = false,
                    quizQuestions = emptyList(),
                    quizCurrentIndex = 0,
                    quizSelectedAnswers = emptyMap(),
                    isGeneratingQuiz = false,
                    isQuizOpen = false,
                    diagramImagePath = "",
                    diagramImageUrl = "",
                    diagramCaption = "",
                    internetSummary = "",
                    diagramStatus = "",
                    boardRevision = rev,
                    liveBoardTranscript = "",
                    updatedAtMs = System.currentTimeMillis(),
                )
            } else {
                cur.copy(
                    currentChapterNumber = chapterNumber,
                    activeScreen = LearnScreen.BLACKBOARD,
                )
            }
        }
        if (openBlackboard) {
            val q = ch.defaultDiagramQuery.ifBlank { "${updated.courseTitle} ${ch.title}" }.trim()
            if (q.isNotBlank() && updated.diagramImagePath.isBlank()) {
                fetchDiagramAsync(q, chapterNumber, reqSeq)
            }
        }
        return ch
    }

    fun addStudentNote(rawText: String): StudentNote? {
        val clean = rawText.trim()
        if (clean.isBlank()) return null
        var created: StudentNote? = null
        updateAndSave { state ->
            val note = StudentNote(
                id = System.currentTimeMillis(),
                chapterNumber = state.currentChapterNumber,
                chapterTitle = state.lessonTitle.ifBlank { state.courseTitle.ifBlank { "Study Note" } },
                text = clean,
                createdMs = System.currentTimeMillis(),
            )
            created = note
            state.copy(studentNotes = (listOf(note) + state.studentNotes).take(50))
        }
        return created
    }

    fun pinCurrentBoardToNotes(): StudentNote? {
        val cur = _state.value
        if (cur.boardPoints.isEmpty() && cur.liveExampleCode.isBlank()) return null
        val summary = buildString {
            if (cur.boardPoints.isNotEmpty()) {
                append(cur.boardPoints.joinToString("\n• ", prefix = "• ").take(1200))
            }
            if (cur.liveExampleCode.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append("Example:\n${cur.liveExampleCode.take(650)}")
            }
        }
        return addStudentNote(summary)
    }

    fun deleteStudentNote(id: Long) {
        updateAndSave { state ->
            state.copy(studentNotes = state.studentNotes.filterNot { it.id == id })
        }
    }

    fun clearCourse() {
        ++activeDiagramRequestSeq
        lessonTurnActive = false
        runCatching { LearnAudioPlayer.get(appContext).stop() }
        updateAndSave { cur ->
            LearnBoardState(
                preferredLanguage = cur.preferredLanguage,
                activeScreen = LearnScreen.SYLLABUS,
                studentNotes = cur.studentNotes,
            )
        }
    }

    fun buildPromptContext(): String {
        val s = _state.value
        if (s.courseTitle.isBlank()) return ""
        val doneCount = s.chapters.count { it.completed }
        val active = s.chapters.firstOrNull { it.number == s.currentChapterNumber }
        val next = s.chapters.firstOrNull { !it.completed && it.number > s.currentChapterNumber }
        val idxStr = s.chapters.joinToString(", ") {
            val mark = if (it.completed) "done" else if (it.number == s.currentChapterNumber) "now" else "todo"
            "${it.number}:${it.title}($mark)"
        }.take(450)
        return buildString {
            append("Active Learn Course: '${s.courseTitle}' (${s.preferredLanguage}, screen=${s.activeScreen.name}, ")
            append("progress $doneCount/${s.chapters.size} chapters). ")
            if (active != null) {
                append("Current Ch ${active.number}: ${active.title}")
                if (active.keyTopics.isNotBlank()) append(" [Key Topics: ${active.keyTopics}]")
                append(". ")
            }
            if (s.activeScreen == LearnScreen.DEEP_LEARN && s.deepLearn.subModules.isNotEmpty()) {
                val activeSub = s.deepLearn.subModules.getOrNull(s.deepLearn.activeSubModuleIndex)
                append("DEEP LEARN MODE ACTIVE (~${s.deepLearn.totalMinutes} min chapter masterclass): ")
                if (activeSub != null) {
                    append("Studying Sub-lesson ${activeSub.index + 1}/${s.deepLearn.subModules.size} '${activeSub.title}' (~${activeSub.estimatedMinutes}m, focus: ${activeSub.focusAreas}). Teach thoroughly with every detail and zero rushing! ")
                }
            }
            if (next != null) append("Next Ch ${next.number}: ${next.title}. ")
            append("Chapters: [$idxStr]. ")
        }
    }

    private fun updateLiveOnly(transform: (LearnBoardState) -> LearnBoardState): LearnBoardState {
        return synchronized(stateLock) {
            val next = transform(_state.value)
            _state.value = next
            next
        }
    }

    private fun updateAndSave(transform: (LearnBoardState) -> LearnBoardState): LearnBoardState {
        val next = synchronized(stateLock) {
            val updated = transform(_state.value)
            _state.value = updated
            updated
        }
        save(next)
        return next
    }

    private fun save(state: LearnBoardState) {
        val root = JSONObject()
            .put("courseTitle", state.courseTitle)
            .put("preferredLanguage", state.preferredLanguage)
            .put("activeScreen", state.activeScreen.name)
            .put("syllabusSource", state.syllabusSource)
            .put("currentChapterNumber", state.currentChapterNumber)
            .put("lessonTitle", state.lessonTitle)
            .put("boardPoints", JSONArray(state.boardPoints))
            .put("analogy", state.analogy)
            .put("liveExampleCode", state.liveExampleCode)
            .put("expectedOutput", state.expectedOutput)
            .put("exampleWalkthrough", state.exampleWalkthrough)
            .put("practiceQuestion", state.practiceQuestion)
            .put("diagramTitle", state.diagramTitle)
            .put("diagramFlow", state.diagramFlow)
            .put("diagramImagePath", state.diagramImagePath)
            .put("diagramImageUrl", state.diagramImageUrl)
            .put("diagramCaption", state.diagramCaption)
            .put("internetSummary", state.internetSummary)
            .put("diagramStatus", state.diagramStatus)
            .put("boardRevision", state.boardRevision)
            .put("liveBoardTranscript", state.liveBoardTranscript)
            .put("mainSketch", serializeSketch(state.mainSketch))
            .put("deepSteps", serializeDeepSteps(state.deepSteps))
            .put("activeDeepStepIndex", state.activeDeepStepIndex)
            .put("quizQuestions", serializeQuiz(state.quizQuestions))
            .put("completedDeepSubKeys", JSONArray(state.completedDeepSubKeys.toList()))
            .put("updatedAtMs", state.updatedAtMs)

        val chArr = JSONArray()
        state.chapters.forEach { ch ->
            chArr.put(
                JSONObject()
                    .put("number", ch.number)
                    .put("title", ch.title)
                    .put("keyTopics", ch.keyTopics)
                    .put("completed", ch.completed)
                    .put("defaultDiagramFlow", ch.defaultDiagramFlow)
                    .put("defaultDiagramQuery", ch.defaultDiagramQuery),
            )
        }
        root.put("chapters", chArr)

        val notesArr = JSONArray()
        state.studentNotes.forEach { n ->
            notesArr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("chapterNumber", n.chapterNumber)
                    .put("chapterTitle", n.chapterTitle)
                    .put("text", n.text)
                    .put("createdMs", n.createdMs),
            )
        }
        root.put("studentNotes", notesArr)
        prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply()
    }

    private fun load(): LearnBoardState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return LearnBoardState()
        return runCatching {
            val root = JSONObject(raw)
            val chArr = root.optJSONArray("chapters") ?: JSONArray()
            val chapters = (0 until chArr.length()).mapNotNull { i ->
                val o = chArr.optJSONObject(i) ?: return@mapNotNull null
                LearnChapter(
                    number = o.optInt("number", i + 1),
                    title = o.optString("title"),
                    keyTopics = o.optString("keyTopics"),
                    completed = o.optBoolean("completed", false),
                    defaultDiagramFlow = o.optString("defaultDiagramFlow"),
                    defaultDiagramQuery = o.optString("defaultDiagramQuery"),
                )
            }
            val bpArr = root.optJSONArray("boardPoints") ?: JSONArray()
            val points = (0 until bpArr.length()).mapNotNull { i -> bpArr.optString(i).takeIf { it.isNotBlank() } }

            val nArr = root.optJSONArray("studentNotes") ?: JSONArray()
            val notes = (0 until nArr.length()).mapNotNull { i ->
                val o = nArr.optJSONObject(i) ?: return@mapNotNull null
                StudentNote(
                    id = o.optLong("id", i.toLong()),
                    chapterNumber = o.optInt("chapterNumber", 1),
                    chapterTitle = o.optString("chapterTitle", "Note"),
                    text = o.optString("text"),
                    createdMs = o.optLong("createdMs", 0L),
                )
            }
            val screen = runCatching {
                LearnScreen.valueOf(root.optString("activeScreen", LearnScreen.SYLLABUS.name))
            }.getOrDefault(LearnScreen.SYLLABUS).let {
                // Restore cleanly to Syllabus if app was killed while inside transient Deep Learn loader
                if (it == LearnScreen.DEEP_LEARN) LearnScreen.SYLLABUS else it
            }
            val deepKeysArr = root.optJSONArray("completedDeepSubKeys") ?: JSONArray()
            val completedDeepKeys = (0 until deepKeysArr.length()).mapNotNull { i ->
                deepKeysArr.optString(i).takeIf { it.isNotBlank() }
            }.toSet()
            val loadedCourse = root.optString("courseTitle")
            val loadedTitle = root.optString("lessonTitle")
            val loadedFlow = root.optString("diagramFlow")
            val rawMainSketch = root.optJSONObject("mainSketch")?.toString().orEmpty()
            val mainSketch = if (rawMainSketch.isNotBlank()) {
                LearnAnythingParser.parseSketchSpec(rawMainSketch, loadedFlow, loadedTitle, "$loadedCourse $loadedTitle")
            } else if (loadedFlow.isNotBlank()) {
                LearnAnythingParser.buildSmartSketchForTopic("$loadedCourse $loadedTitle", loadedFlow, loadedTitle)
            } else {
                ChalkSketchSpec()
            }
            val deepArrRaw = root.optJSONArray("deepSteps")?.toString().orEmpty()
            val loadedDeep = if (deepArrRaw.isNotBlank()) LearnAnythingParser.parseDeepSteps(deepArrRaw) else emptyList()
            val quizArrRaw = root.optJSONArray("quizQuestions")?.toString().orEmpty()
            val loadedQuiz = if (quizArrRaw.isNotBlank()) LearnAnythingParser.parseQuizQuestions(quizArrRaw) else emptyList()

            val state = LearnBoardState(
                courseTitle = loadedCourse,
                preferredLanguage = root.optString("preferredLanguage", "Telugu"),
                activeScreen = screen,
                syllabusSource = root.optString("syllabusSource"),
                chapters = chapters,
                currentChapterNumber = root.optInt("currentChapterNumber", 1),
                lessonTitle = loadedTitle,
                boardPoints = points,
                analogy = root.optString("analogy"),
                liveExampleCode = root.optString("liveExampleCode"),
                expectedOutput = root.optString("expectedOutput"),
                exampleWalkthrough = root.optString("exampleWalkthrough"),
                practiceQuestion = root.optString("practiceQuestion"),
                diagramTitle = root.optString("diagramTitle"),
                diagramFlow = loadedFlow,
                mainSketch = mainSketch,
                deepSteps = loadedDeep,
                activeDeepStepIndex = root.optInt("activeDeepStepIndex", 0).coerceIn(0, (loadedDeep.size - 1).coerceAtLeast(0)),
                quizQuestions = loadedQuiz,
                completedDeepSubKeys = completedDeepKeys,
                diagramImagePath = root.optString("diagramImagePath"),
                diagramImageUrl = root.optString("diagramImageUrl"),
                diagramCaption = root.optString("diagramCaption"),
                internetSummary = root.optString("internetSummary"),
                diagramStatus = root.optString("diagramStatus"),
                isFetchingDiagram = false,
                boardRevision = root.optLong("boardRevision", 0L),
                liveBoardTranscript = root.optString("liveBoardTranscript"),
                isTeachingLive = false,
                studentNotes = notes,
                updatedAtMs = root.optLong("updatedAtMs", 0L),
            )
            state.copy(boardQueue = buildBoardQueue(state))
        }.getOrDefault(LearnBoardState())
    }

    companion object {
        private const val KEY_STATE_JSON = "learn_board_state_v1"

        @Volatile
        private var instance: LearnStore? = null

        fun get(context: Context): LearnStore =
            instance ?: synchronized(this) {
                instance ?: LearnStore(context).also { instance = it }
            }

        fun serializeSketch(sketch: ChalkSketchSpec): JSONObject {
            val boxArr = JSONArray()
            sketch.boxes.forEach { b ->
                boxArr.put(
                    JSONObject()
                        .put("label", b.label)
                        .put("detail", b.detail)
                        .put("zone", b.zone)
                        .put("active", b.active),
                )
            }
            val arrArr = JSONArray()
            sketch.arrows.forEach { a ->
                arrArr.put(
                    JSONObject()
                        .put("from", a.fromIndex)
                        .put("to", a.toIndex)
                        .put("label", a.label)
                        .put("dashed", a.dashed),
                )
            }
            return JSONObject()
                .put("kind", sketch.kind.name)
                .put("title", sketch.title)
                .put("left_header", sketch.leftHeader)
                .put("right_header", sketch.rightHeader)
                .put("boxes", boxArr)
                .put("arrows", arrArr)
                .put("footer", sketch.footerNote)
        }

        fun serializeDeepSteps(steps: List<DeepStep>): JSONArray {
            val arr = JSONArray()
            steps.forEach { st ->
                arr.put(
                    JSONObject()
                        .put("step", st.stepNumber)
                        .put("title", st.title)
                        .put("headline", st.headline)
                        .put("intuition", st.intuition)
                        .put("under_the_hood", st.underTheHood)
                        .put("watch_out", st.watchOut)
                        .put("code_trace", st.codeTrace)
                        .put("sketch", serializeSketch(st.sketch)),
                )
            }
            return arr
        }

        fun serializeQuiz(questions: List<LearnQuizQuestion>): JSONArray {
            val arr = JSONArray()
            questions.forEach { q ->
                arr.put(
                    JSONObject()
                        .put("question", q.question)
                        .put("code_snippet", q.codeSnippet)
                        .put("options", JSONArray(q.options))
                        .put("correct_index", q.correctIndex)
                        .put("explanation", q.explanation),
                )
            }
            return arr
        }

        /**
         * Pure transition helper for starting/merging a course without dumping roadmap lines
         * into the Blackboard or silently slicing past chapter 5.
         */
        fun computeStartCourseState(
            current: LearnBoardState,
            cleanSubject: String,
            preferredLanguage: String,
            chapters: List<LearnChapter>,
            syllabusSource: String,
            freshStart: Boolean,
            boardRevision: Long,
            nowMs: Long,
        ): LearnBoardState {
            val sameCourse = !freshStart && current.courseTitle.equals(cleanSubject, ignoreCase = true)
            val completedTitles = if (sameCourse) {
                current.chapters.filter { it.completed }.map { it.title.lowercase() }.toSet()
            } else {
                emptySet()
            }
            val finalChapters = chapters.map { ch ->
                ch.copy(completed = ch.title.lowercase() in completedTitles)
            }
            val activeChapterNum = if (sameCourse) {
                val firstIncomplete = finalChapters.firstOrNull { !it.completed }?.number
                current.currentChapterNumber.coerceIn(1, finalChapters.size).takeIf { num ->
                    finalChapters.firstOrNull { it.number == num }?.completed == false
                } ?: firstIncomplete ?: 1
            } else {
                1
            }
            val fullRoadmapFlow = finalChapters.chunked(4)
                .joinToString("; ") { row -> row.joinToString(" -> ") { "Ch${it.number}: ${it.title}" } }

            return current.copy(
                courseTitle = cleanSubject,
                preferredLanguage = preferredLanguage,
                activeScreen = LearnScreen.SYLLABUS,
                syllabusSource = syllabusSource,
                chapters = finalChapters,
                currentChapterNumber = activeChapterNum,
                lessonTitle = "",
                boardPoints = emptyList(),
                analogy = "",
                liveExampleCode = "",
                expectedOutput = "",
                exampleWalkthrough = "",
                practiceQuestion = "",
                diagramTitle = "$cleanSubject Complete Syllabus (${finalChapters.size} Chapters)",
                diagramFlow = fullRoadmapFlow,
                diagramImagePath = "",
                diagramImageUrl = "",
                diagramCaption = "",
                internetSummary = "",
                diagramStatus = "",
                isFetchingDiagram = false,
                boardRevision = boardRevision,
                liveBoardTranscript = "",
                boardQueue = emptyList(),
                isTeachingLive = false,
                lastBoardError = "",
                updatedAtMs = nowMs,
            )
        }

        /**
         * Pure transition helper for updating the active Blackboard: clears stale previous-chapter
         * artifacts when moving chapters or switching from Syllabus, and increments revision cleanly.
         */
        fun computeUpdatedBoardState(
            current: LearnBoardState,
            chapterNumber: Int?,
            lessonTitle: String,
            boardPointsRaw: String,
            analogy: String = "",
            liveExampleCode: String,
            expectedOutput: String = "",
            exampleWalkthrough: String,
            practiceQuestion: String = "",
            diagramTitle: String,
            diagramFlow: String,
            boardRevision: Long,
            nowMs: Long,
            clearPrevious: Boolean = false,
            sketchJson: String = "",
            deepStepsJson: String = "",
            quizJson: String = "",
        ): LearnBoardState {
            val chNum = (chapterNumber ?: current.currentChapterNumber).coerceAtLeast(1)
            val chapterChanged = chNum != current.currentChapterNumber
            val shouldResetPrev = clearPrevious || chapterChanged || current.activeScreen == LearnScreen.SYLLABUS

            val chObj = current.chapters.firstOrNull { it.number == chNum }
            val parsedPoints = LearnAnythingParser.parseBoardPoints(boardPointsRaw)
            val finalTitle = lessonTitle.trim().ifBlank {
                chObj?.let { "Chapter ${it.number}: ${it.title}" } ?: current.courseTitle.ifBlank { "Teacher Board" }
            }
            val finalPoints = when {
                parsedPoints.isNotEmpty() -> parsedPoints
                !shouldResetPrev -> current.boardPoints
                else -> emptyList()
            }
            val finalAnalogy = when {
                analogy.isNotBlank() -> analogy.trim()
                !shouldResetPrev -> current.analogy
                else -> ""
            }
            val finalCode = when {
                liveExampleCode.isNotBlank() -> liveExampleCode.trim()
                !shouldResetPrev -> current.liveExampleCode
                else -> ""
            }
            val finalOutput = when {
                expectedOutput.isNotBlank() -> expectedOutput.trim()
                !shouldResetPrev -> current.expectedOutput
                else -> ""
            }
            val finalWalkthrough = when {
                exampleWalkthrough.isNotBlank() -> exampleWalkthrough.trim()
                !shouldResetPrev -> current.exampleWalkthrough
                else -> ""
            }
            val finalPractice = when {
                practiceQuestion.isNotBlank() -> practiceQuestion.trim()
                !shouldResetPrev -> current.practiceQuestion
                else -> ""
            }
            val finalDiagramFlow = when {
                diagramFlow.isNotBlank() -> diagramFlow.trim()
                !shouldResetPrev && current.diagramFlow.isNotBlank() -> current.diagramFlow
                else -> chObj?.defaultDiagramFlow.orEmpty()
            }
            val finalDiagramTitle = when {
                diagramTitle.isNotBlank() -> diagramTitle.trim()
                !shouldResetPrev && current.diagramTitle.isNotBlank() -> current.diagramTitle
                else -> chObj?.title ?: finalTitle
            }
            val topicHint = "${current.courseTitle} ${chObj?.title ?: finalTitle}"
            val finalSketch = when {
                sketchJson.isNotBlank() -> LearnAnythingParser.parseSketchSpec(sketchJson, finalDiagramFlow, finalDiagramTitle, topicHint)
                !shouldResetPrev && current.mainSketch.isNotEmpty && diagramFlow.isBlank() -> current.mainSketch
                else -> LearnAnythingParser.buildSmartSketchForTopic(topicHint, finalDiagramFlow, finalDiagramTitle)
            }
            val parsedDeep = if (deepStepsJson.isNotBlank()) LearnAnythingParser.parseDeepSteps(deepStepsJson) else emptyList()
            val finalDeep = when {
                parsedDeep.isNotEmpty() -> parsedDeep
                !shouldResetPrev && current.deepSteps.isNotEmpty() -> current.deepSteps
                else -> MasterDeepSketchFactory.buildStarterDeepSteps(
                    courseTitle = current.courseTitle.ifBlank { finalTitle },
                    chapterTitle = finalTitle,
                    flow = finalDiagramFlow,
                    liveCode = finalCode,
                )
            }
            val parsedQuiz = if (quizJson.isNotBlank()) LearnAnythingParser.parseQuizQuestions(quizJson) else emptyList()
            val finalQuiz = when {
                parsedQuiz.isNotEmpty() -> parsedQuiz
                !shouldResetPrev -> current.quizQuestions
                else -> emptyList()
            }

            val updated = current.copy(
                activeScreen = LearnScreen.BLACKBOARD,
                currentChapterNumber = chNum,
                lessonTitle = finalTitle,
                boardPoints = finalPoints,
                analogy = finalAnalogy,
                liveExampleCode = finalCode,
                expectedOutput = finalOutput,
                exampleWalkthrough = finalWalkthrough,
                practiceQuestion = finalPractice,
                diagramTitle = finalDiagramTitle,
                diagramFlow = finalDiagramFlow,
                mainSketch = finalSketch,
                deepSteps = finalDeep,
                activeDeepStepIndex = if (shouldResetPrev || parsedDeep.isNotEmpty()) 0 else current.activeDeepStepIndex,
                isGeneratingDeep = false,
                quizQuestions = finalQuiz,
                quizCurrentIndex = if (shouldResetPrev || parsedQuiz.isNotEmpty()) 0 else current.quizCurrentIndex,
                quizSelectedAnswers = if (shouldResetPrev || parsedQuiz.isNotEmpty()) emptyMap() else current.quizSelectedAnswers,
                isGeneratingQuiz = false,
                diagramImagePath = if (shouldResetPrev) "" else current.diagramImagePath,
                diagramImageUrl = if (shouldResetPrev) "" else current.diagramImageUrl,
                diagramCaption = if (shouldResetPrev) "" else current.diagramCaption,
                internetSummary = if (shouldResetPrev) "" else current.internetSummary,
                diagramStatus = if (shouldResetPrev) "" else current.diagramStatus,
                boardRevision = boardRevision,
                liveBoardTranscript = if (shouldResetPrev) "" else current.liveBoardTranscript,
                isTeachingLive = true,
                lastBoardError = "",
                updatedAtMs = nowMs,
            )
            return updated.copy(boardQueue = buildBoardQueue(updated))
        }

        fun buildDeepCacheFileName(course: String, chapterNum: Int, subIndex: Int, language: String): String {
            val slug = course.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(32).ifBlank { "course" }
            val langSlug = language.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(12).ifBlank { "en" }
            return "${slug}_${langSlug}_ch${chapterNum}_sub${subIndex}.json"
        }

        fun buildBoardQueue(state: LearnBoardState): List<BoardRenderItem> {
            val out = mutableListOf<BoardRenderItem>()
            if (state.lessonTitle.isNotBlank()) {
                out.add(BoardRenderItem("heading_${state.boardRevision}", BoardBlockKind.HEADING, state.lessonTitle, 0))
            }
            if (state.diagramFlow.isNotBlank()) {
                out.add(BoardRenderItem("diagram_${state.boardRevision}", BoardBlockKind.DIAGRAM, state.diagramFlow, 0))
            }
            state.boardPoints.forEachIndexed { idx, pt ->
                out.add(BoardRenderItem("pt_${state.boardRevision}_$idx", BoardBlockKind.POINT, pt, idx))
            }
            if (state.liveExampleCode.isNotBlank()) {
                out.add(BoardRenderItem("code_${state.boardRevision}", BoardBlockKind.CODE, state.liveExampleCode, 0))
            }
            if (state.exampleWalkthrough.isNotBlank()) {
                out.add(BoardRenderItem("walk_${state.boardRevision}", BoardBlockKind.WALKTHROUGH, state.exampleWalkthrough, 0))
            }
            return out
        }
    }
}
