package com.chevi.app.learn

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
        "DSA",
        "SQL",
        "Web / React",
        "System Design",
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
            aliases = setOf("web", "react", "web / react", "frontend", "javascript", "js", "html css"),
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
            aliases = setOf("system design", "hld", "architecture", "distributed systems"),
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
    )

    fun findTemplate(subject: String): MasterSyllabusTemplate? {
        val norm = subject.trim().lowercase().replace(Regex("\\s+"), " ")
        if (norm.isBlank()) return null

        // Exact alias match first
        templates.firstOrNull { t -> t.aliases.any { it == norm } }?.let { return it }

        // Word-boundary longest alias match so "javascript" never matches "java"
        var bestTemplate: MasterSyllabusTemplate? = null
        var bestAliasLen = 0
        for (template in templates) {
            for (alias in template.aliases) {
                val pattern = Regex("\\b${Regex.escape(alias)}\\b")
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
                boardPoints = if (sameCourse) cur.boardPoints else emptyList(),
                liveExampleCode = if (sameCourse) cur.liveExampleCode else "",
                exampleWalkthrough = if (sameCourse) cur.exampleWalkthrough else "",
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
                    if (reqSeq != activeDiagramRequestSeq) cur
                    else cur.copy(
                        isFetchingDiagram = false,
                        diagramStatus = if (hasImg) "ready" else "not_found",
                        diagramImagePath = localPath.ifBlank { cur.diagramImagePath },
                        diagramImageUrl = imageUrl.ifBlank { cur.diagramImageUrl },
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
            }.getOrDefault(LearnScreen.SYLLABUS)
            val state = LearnBoardState(
                courseTitle = root.optString("courseTitle"),
                preferredLanguage = root.optString("preferredLanguage", "Telugu"),
                activeScreen = screen,
                syllabusSource = root.optString("syllabusSource"),
                chapters = chapters,
                currentChapterNumber = root.optInt("currentChapterNumber", 1),
                lessonTitle = root.optString("lessonTitle"),
                boardPoints = points,
                analogy = root.optString("analogy"),
                liveExampleCode = root.optString("liveExampleCode"),
                expectedOutput = root.optString("expectedOutput"),
                exampleWalkthrough = root.optString("exampleWalkthrough"),
                practiceQuestion = root.optString("practiceQuestion"),
                diagramTitle = root.optString("diagramTitle"),
                diagramFlow = root.optString("diagramFlow"),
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
