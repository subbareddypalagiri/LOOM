package com.chevi.app.learn

object CoreLanguagesSubChaptersA {

    fun deepModules(templateId: String, chapterNumber: Int): List<DeepLearnSubModule>? = when (templateId) {
        "python" -> pythonModules(chapterNumber)
        "dsa" -> dsaModules(chapterNumber)
        "sql" -> sqlModules(chapterNumber)
        else -> null
    }

    private fun m(title: String, mins: Int, focus: String) =
        DeepLearnSubModule(0, title, mins, focus)

    private fun pythonModules(num: Int): List<DeepLearnSubModule>? = when (num) {
        1 -> listOf(
            m("1.1 Python Ecosystem, Implementations & Setup", 8, "CPython vs PyPy vs Jython vs MicroPython, Python 3 versioning, PATH setup, running scripts vs -c inline mode"),
            m("1.2 Lexing, Parsing & AST Compilation Pipeline", 10, "Source (.py) tokenization, PEG parser, Concrete Syntax Tree to AST, compile() and ast.dump() inspection"),
            m("1.3 Bytecode (.pyc) & CPython Virtual Machine", 11, "__pycache__ layout, dis.dis() disassembly, stack-based evaluation loop, LOAD_FAST vs LOAD_GLOBAL opcodes"),
            m("1.4 Interactive REPL, IPython & Execution Flow", 8, "Read-Eval-Print Loop, underscore (_) last result, help()/dir() introspection, shebang lines and exit codes"),
            m("1.5 Indentation, Off-Side Rule & Block Structure", 9, "PEP 8 four-space standard, IndentationError vs TabError, implicit line continuation, docstrings & comments"),
            m("1.6 GIL Overview, Memory Intro & Setup Debugging", 10, "Global Interpreter Lock intuition, single-threaded bytecode dispatch, common PATH/SyntaxError pitfalls, trace lab"),
        )
        2 -> listOf(
            m("2.1 Names, Bindings & PyObject Reference Model", 10, "Labels pointing to heap PyObjects, ob_refcnt/ob_type headers, dynamic typing vs static declarations, del semantics"),
            m("2.2 Arbitrary-Precision int, float & IEEE-754 Traps", 10, "Bignum digit arrays, small-int cache (-5..256), binary float rounding (0.1 + 0.2), math.isclose() & Decimal"),
            m("2.3 str, bool, None & Singleton Identity", 9, "Unicode code points, bool as subclass of int (True == 1), NoneType singleton, type() vs isinstance()"),
            m("2.4 id(), Interning & Aliasing Pitfalls", 10, "Memory identity via id(), string interning rules, aliasing vs copying, mutating shared references"),
            m("2.5 Explicit Type Conversion & Truth Coercion", 9, "int()/float()/str()/bool() constructors, ValueError on bad parses, base conversion (int('ff', 16))"),
            m("2.6 Variable Lifetime, Refcounting & Dry-Run Lab", 10, "sys.getrefcount() trace, cyclic garbage collector role, memory diagrams for rebinding & interview traps"),
        )
        3 -> listOf(
            m("3.1 Arithmetic, Floor Division & Modulo Rules", 9, "True div (/) vs floor div (//), negative modulo sign invariant, divmod(), pow(a, b, mod) fast exponentiation"),
            m("3.2 Assignment, Bitwise & Chained Comparisons", 10, "Augmented ops (+=), walrus operator (:=), bitwise masks (& | ^ ~ << >>), chained comparisons (a < b < c)"),
            m("3.3 String Immutability, Indexing & Encoding", 9, "UTF-8 bytes vs Unicode str, encode()/decode(), negative indexing, immutability cost of loop concatenation"),
            m("3.4 Sequence Slicing Mechanics [start:stop:step]", 11, "Half-open interval [start, stop), negative steps, reversal [::-1], out-of-bounds safety, slice() objects"),
            m("3.5 f-Strings, Format Spec Mini-Language & Escapes", 10, "Debug syntax (f'{x=}'), width/alignment/precision specs, raw strings (r''), multiline strings, str.format()"),
            m("3.6 Core String Methods & Parsing Practice Lab", 9, "split/rsplit/join/strip/replace/partition, find vs index, O(n) join pattern, log-line parsing exercises"),
        )
        4 -> listOf(
            m("4.1 if / elif / else Control Flow & Guard Clauses", 8, "Mutually exclusive branch evaluation, flattening nested ifs with early returns, ternary conditional expression"),
            m("4.2 Truthy/Falsy Protocol & Short-Circuit Logic", 10, "__bool__ vs __len__ fallback, falsy built-ins (0, '', [], {}, None), and/or returning operand values not bool"),
            m("4.3 Identity (is) vs Equality (==) Deep Dive", 10, "Pointer comparison vs __eq__ value check, why 'is None' is mandatory, caching bugs with 'is' on ints/strings"),
            m("4.4 Structural Pattern Matching (match / case)", 11, "Python 3.10+ literal/capture/wildcard patterns, sequence & mapping destructuring, guard clauses (if), class patterns"),
            m("4.5 De Morgan's Laws, Precedence & Branch Bugs", 9, "not > and > or precedence, rewriting negated conditions, floating-point checks, overlapping range defects"),
            m("4.6 State-Machine & Validation Branching Lab", 10, "CLI command router with match-case, input validation matrix, edge-case truth tables & dry-run quiz"),
        )
        5 -> listOf(
            m("5.1 for Loops, Iterables & Lazy range() Mechanics", 9, "Iterator protocol behind for-in, range(start, stop, step) O(1) memory, membership test cost in range"),
            m("5.2 while Loops, Sentinels & loop-else Semantics", 10, "Condition-driven iteration, infinite loop with break, rare for/while-else execution rule on normal exit"),
            m("5.3 enumerate(), zip() & Parallel Iteration Patterns", 10, "Index-value unpacking, zip truncation vs strict=True (3.10+), unzipping with zip(*pairs), itertools.zip_longest"),
            m("5.4 break, continue & Nested Loop Optimization", 9, "Control jumps, avoiding O(n²) scans via sets/dicts, mutating a list while iterating bug & safe copy iteration"),
            m("5.5 List, Dict & Set Comprehensions Mastery", 11, "Filter vs ternary placement, nested flattening order, comprehension scope isolation, readability limits"),
            m("5.6 Generator Expressions & Loop Trace Practice", 9, "Lazy (x for x in ...) vs eager [...], memory comparison, any()/all() short-circuiting, matrix exercises"),
        )
        6 -> listOf(
            m("6.1 Function Objects, Signatures & Call Semantics", 9, "def binds a function object, pass-by-object-reference (assignment), multiple return via tuple unpacking"),
            m("6.2 Default, Keyword-Only & Positional-Only Args", 10, "Parameters with / and *, mutable default argument trap (def f(x=[])), None sentinel fix pattern"),
            m("6.3 *args, **kwargs Packing & Unpacking Calls", 10, "Arbitrary positional/keyword capture, forwarding arguments through wrappers, parameter ordering rules"),
            m("6.4 LEGB Scope Resolution, global & nonlocal", 11, "Local/Enclosing/Global/Built-in lookup chain, UnboundLocalError trap, closures capturing cell references"),
            m("6.5 First-Class Functions, Lambdas & Higher-Order Ops", 9, "Functions as values, lambda single-expression limit, key= sorting callbacks, map()/filter() vs comprehensions"),
            m("6.6 Recursion, Call Stack Limits & Late-Binding Trap", 9, "sys.getrecursionlimit(), late-binding closure bug in loops, functools.partial & dry-run trace exercises"),
        )
        7 -> listOf(
            m("7.1 Dynamic Array Internals of Python list", 10, "Contiguous PyObject* pointer array, amortized O(1) append over-allocation, O(n) insert/pop(0) shift cost"),
            m("7.2 Tuples, Immutability & Record Semantics", 9, "Fixed pointer array, single-element trailing comma (1,), hashability rule, mutable items nested inside tuples"),
            m("7.3 Slicing, Slice Assignment & Copy Semantics", 10, "Shallow copy ([:], .copy()) vs reference alias vs copy.deepcopy(), nested list aliasing bug ([[0]*3]*3)"),
            m("7.4 Sorting with Timsort, key= & Stability", 10, "list.sort() in-place vs sorted() new list, stable multi-key sorting, operator.itemgetter & reverse=True"),
            m("7.5 Starred Unpacking, Swapping & Sequence Ops", 9, "a, *mid, b = seq, tuple swap without temp, namedtuple overview, collections.deque for O(1) ends"),
            m("7.6 Complexity Trade-Offs & List/Tuple Practice Lab", 10, "When to prefer tuple/deque over list, in-place deduping, matrix transpose, interview trace drills"),
        )
        8 -> listOf(
            m("8.1 Hash Table Internals & Compact Dict Layout", 11, "Open addressing with perturbation probing, hash(key) contract, split indices/entries table, insertion order guarantee"),
            m("8.2 Hashability Contract & Custom Key Rules", 9, "Immutable built-ins vs unhashable list/dict, equality-hash invariant (a == b implies hash(a) == hash(b)), PYTHONHASHSEED"),
            m("8.3 Dict API Mastery: Safe Access & Merging", 9, "get()/setdefault()/pop()/update(), dict views (keys/values/items) live reflection, union operator | and |="),
            m("8.4 Sets, frozenset & Mathematical Set Algebra", 10, "Unique hash-table membership O(1), union/intersection/difference/symmetric_difference, subset/disjoint checks"),
            m("8.5 Specialized Mappings: defaultdict & Counter", 9, "collections.defaultdict(list/int), Counter frequency & most_common(k), multiset arithmetic, grouping patterns"),
            m("8.6 Resizing Load Factor, O(1) Gotchas & Lab", 10, "2/3 load-factor rehash spikes, mutating dict during iteration RuntimeError, Two-Sum & anagram frequency labs"),
        )
        9 -> listOf(
            m("9.1 Import Machinery & sys.modules Caching", 10, "import vs from-import binding, sys.path search order, module singleton cache, circular import failures & fixes"),
            m("9.2 Packages, __init__.py & Relative Imports", 10, "Regular vs namespace packages (PEP 420), absolute vs dot-relative imports, __all__ public API control"),
            m("9.3 Execution Guard: __name__ == '__main__'", 9, "Script mode vs imported module, reusable CLI entry points, python -m pkg.module invocation differences"),
            m("9.4 Virtual Environments (venv) & Dependency Isolation", 9, "Creating/activating venv, site-packages isolation, sys.executable verification, avoiding global pollution"),
            m("9.5 pip, Wheels, pyproject.toml & Pinning", 10, "sdist vs wheel binaries, requirements.txt pinning, editable installs (pip install -e .), modern uv/poetry overview"),
            m("9.6 Project Layout, Debugging Imports & Lab", 10, "src/ layout best practices, ModuleNotFoundError vs ImportError diagnosis, structuring a multi-file CLI package"),
        )
        10 -> listOf(
            m("10.1 File Descriptors, Buffers & with Context Manager", 10, "OS file handles, buffered I/O flushing, open() encoding='utf-8', __enter__/__exit__ guaranteed cleanup"),
            m("10.2 Text vs Binary Modes & Streaming Large Files", 9, "r/w/a/x/rb/wb/+ modes, line-by-line iteration vs read()/readlines() OOM risk, seek()/tell() cursor control"),
            m("10.3 Modern Filesystem Ops with pathlib.Path", 9, "Cross-platform path joining (/), glob()/rglob(), mkdir(parents=True), atomic temp-write & rename pattern"),
            m("10.4 JSON Serialization, Schemas & Custom Hooks", 10, "json.load/loads/dump/dumps, Python-to-JSON type mapping, default= serializer & object_hook, ensure_ascii/indent"),
            m("10.5 CSV Parsing, Dialects & DictReader/DictWriter", 9, "newline='' requirement, quoting & escaped commas, header-mapped rows, handling malformed encodings safely"),
            m("10.6 Data-Pipeline File Lab & Error Scenarios", 11, "Streaming CSV-to-JSON converter, FileNotFoundError/UnicodeDecodeError/JSONDecodeError handling, atomic writes"),
        )
        11 -> listOf(
            m("11.1 Exception Hierarchy & Stack Unwinding", 9, "BaseException vs Exception vs KeyboardInterrupt, traceback frames, why bare 'except:' hides exit signals"),
            m("11.2 try / except / else / finally Exact Semantics", 10, "Specific-before-general ordering, multi-exception tuples, else runs only without error, finally & return traps"),
            m("11.3 Raising, Chaining & Custom Exception Classes", 10, "raise from err explicit chaining, suppress context with from None, domain exception hierarchies carrying metadata"),
            m("11.4 EAFP vs LBYL & Error Boundary Design", 9, "Pythonic EAFP style vs defensive checks, fail-fast invariants, contextlib.suppress vs swallowing bugs"),
            m("11.5 Structured Logging Architecture", 10, "logging levels (DEBUG..CRITICAL), Logger/Handler/Formatter pipeline, rotating file handlers, lazy % formatting"),
            m("11.6 Debugging Tracebacks & Production Logging Lab", 10, "logging.exception() stack capture, avoiding print() in libraries, custom retry wrapper with clean audit logs"),
        )
        12 -> listOf(
            m("12.1 Classes, Instances, __new__ vs __init__ & __dict__", 10, "Class vs instance namespace lookup, self binding via descriptor protocol, attribute resolution order"),
            m("12.2 Encapsulation, Name Mangling & @property", 9, "_protected vs __private mangling, getters/setters via @property with validation, computed read-only fields"),
            m("12.3 Inheritance, super(), MRO & Mixins", 11, "Single & multiple inheritance, C3 linearization (__mro__), cooperative super() calls, diamond problem resolution"),
            m("12.4 Class Methods, Static Methods & Composition", 9, "@classmethod alternate constructors, @staticmethod helpers, ABC abstract base classes & composition vs inheritance"),
            m("12.5 Dunder Methods & Python Data Model", 10, "__repr__ vs __str__, __eq__/__hash__/__lt__, __len__/__getitem__/__iter__, __slots__ memory optimization"),
            m("12.6 @dataclass Mastery & Domain Modeling Lab", 10, "Auto-generated init/repr/eq, frozen=True, slots=True, field(default_factory=...), __post_init__ validation"),
        )
        13 -> listOf(
            m("13.1 Iterator Protocol: Iterables vs Iterators", 9, "__iter__ returning iterator, __next__ raising StopIteration, single-pass exhaustion vs reusable iterables"),
            m("13.2 Generator Functions, yield & Frame Suspension", 11, "Saving instruction pointer & locals between next() calls, send()/throw()/close(), yield from sub-generator delegation"),
            m("13.3 Lazy Pipelines & itertools Mastery", 10, "Streaming O(1) memory pipelines, islice/chain/groupby/accumulate/tee, avoiding premature list() materialization"),
            m("13.4 Closures, Free Variables & Decorator Anatomy", 10, "Lexical cell objects (__closure__), wrapping functions with @decorator syntax, execution time (import vs call)"),
            m("13.5 functools.wraps, Parameterized & Class Decorators", 9, "Preserving __name__/__doc__/__annotations__, decorator factories (3-level nesting), stacking order & lru_cache"),
            m("13.6 Custom Context Managers & Decorator Lab", 9, "@contextmanager with try/yield/finally, timing/retry/auth decorators, building a lazy log-filter pipeline"),
        )
        14 -> listOf(
            m("14.1 Type Hints, Generics & Modern Union Syntax", 10, "PEP 484 annotations, X | Y unions, list[int]/dict[str, Any], Optional, TypeVar, Protocol structural typing"),
            m("14.2 Static Checking with mypy & Runtime Limits", 9, "Zero runtime enforcement myth, narrowing with isinstance/assert, TypedDict & Literal, catching None bugs early"),
            m("14.3 Testing with pytest: Assertions & Fixtures", 10, "Plain assert introspection, fixture scopes & teardown (yield), @pytest.mark.parametrize, pytest.raises()"),
            m("14.4 Mocking, Isolation & Coverage Discipline", 9, "unittest.mock patch target rule, monkeypatch for env/time, tmp_path filesystem tests, avoiding brittle mocks"),
            m("14.5 asyncio Event Loop, Coroutines & Concurrency", 11, "async def/await cooperative multitasking, Task scheduling, asyncio.gather/TaskGroup, blocking I/O pitfall"),
            m("14.6 Capstone Async API Fetcher & Test Suite Lab", 10, "Typed dataclass models, bounded concurrency with Semaphore, retries/timeouts & full mocked pytest suite"),
        )
        else -> null
    }

    private fun dsaModules(num: Int): List<DeepLearnSubModule>? = when (num) {
        1 -> listOf(
            m("1.1 RAM Model, Input Growth & Operation Counting", 9, "Primitive ops cost model, dominant term extraction, best/average/worst case inputs, loop counter derivations"),
            m("1.2 Formal Big-O, Big-Omega & Big-Theta Bounds", 10, "Asymptotic definitions with c and n0 constants, tight vs loose upper bounds, comparing growth classes visually"),
            m("1.3 Space Complexity & Auxiliary Stack Cost", 9, "Input vs auxiliary space, O(1) in-place algorithms, recursion call-stack depth, string/slice hidden allocations"),
            m("1.4 Recurrence Relations & Master Theorem", 11, "T(n) = aT(n/b) + f(n) three cases, recursion tree method, binary search/merge sort/Karatsuba derivations"),
            m("1.5 Amortized Analysis: Aggregate & Accounting", 10, "Dynamic array doubling O(1) amortized, hash-table resize spikes, monotonic stack single push/pop proof"),
            m("1.6 Constraints-to-Complexity Interview Cheat Lab", 9, "Estimating feasible algo from n <= 10^2/10^5/10^6 (~10^8 ops/sec), tricky nested-loop O(n log n) traces"),
        )
        2 -> listOf(
            m("2.1 Contiguous Memory, Prefix Sums & Difference Arrays", 10, "O(1) indexing & cache locality, 1D/2D prefix sums for O(1) range sums, range update difference array trick"),
            m("2.2 Opposite-Direction Two Pointers Pattern", 9, "Sorted Two Sum, Container With Most Water, valid proof of discarding impossible side, three-sum deduping"),
            m("2.3 Same-Direction Read/Write In-Place Pointers", 9, "Remove duplicates, Move Zeroes, Dutch National Flag 3-way partition, preserving relative order invariants"),
            m("2.4 Fixed-Size Sliding Window Technique", 9, "Add-right/remove-left incremental update, max sum subarray of size k, rolling window frequency comparisons"),
            m("2.5 Variable-Size Sliding Window (Expand & Shrink)", 11, "Shortest/longest subarray satisfying constraint, monotonicity requirement (why negatives break it), exact-k trick"),
            m("2.6 Kadane's Algorithm & Array Pattern Drill Lab", 10, "Maximum subarray DP intuition, circular subarray variant, off-by-one boundary audits & trace quiz"),
        )
        3 -> listOf(
            m("3.1 String Immutability, ASCII/Unicode & Builders", 8, "O(n²) naive concatenation trap, O(n) char-buffer building, fixed 26-array vs hash-map frequency counting"),
            m("3.2 Anagrams, Frequency Signatures & Bijections", 10, "Sliding window anagram search, Group Anagrams canonical keys, isomorphic strings dual-map check"),
            m("3.3 Palindromes & Expand-Around-Center Pattern", 10, "Two-pointer validation, odd/even center expansion O(n²)/O(1), Manacher's algorithm intuition & overview"),
            m("3.4 Rolling Hash & Rabin-Karp Substring Search", 10, "Polynomial hash function, modular arithmetic overflow safety, collision verification, multi-pattern matching"),
            m("3.5 KMP Prefix Function (LPS) Deep Dive", 11, "Longest Proper Prefix-Suffix table construction, avoiding backward text-pointer jumps, strict O(n + m) proof"),
            m("3.6 String Parsing, Edge Cases & Z-Function Lab", 9, "Empty/single/unicode inputs, Z-array intuition, atoi/decode-string state tracking & interview drills"),
        )
        4 -> listOf(
            m("4.1 Binary Search Invariants & Overflow-Safe Mid", 9, "Search space [l, r] closed vs half-open [l, r), lower_bound/upper_bound templates, preventing infinite loops"),
            m("4.2 Rotated Arrays & Binary Search on Answer", 11, "Sorted-half identification, monotonic predicate f(x), Koko Eating Bananas, Allocate Pages, Split Array Largest Sum"),
            m("4.3 Elementary Sorts & Stability Fundamentals", 8, "Bubble/Selection/Insertion sort mechanics, adaptive O(n) best case on nearly sorted data, stability definition"),
            m("4.4 Merge Sort & Divide-and-Conquer Patterns", 10, "Top-down/bottom-up split and O(n) merge, O(n log n) guaranteed, inversion count piggybacking, linked-list sort"),
            m("4.5 Quick Sort, Partitioning & Quickselect", 11, "Lomuto vs Hoare partition, random pivot against O(n²) worst case, O(n) expected kth-element Quickselect"),
            m("4.6 Non-Comparison Sorts & Algorithm Selection Lab", 9, "Counting/Radix/Bucket sort O(n + k), Timsort hybrid insight, choosing right sort under memory/stability limits"),
        )
        5 -> listOf(
            m("5.1 Recursion Mental Model & Call Tree Tracing", 9, "Base case, recursive leap of faith, pre-order vs post-order work, stack frame state & time/space calculation"),
            m("5.2 Choose-Explore-Unchoose Backtracking Template", 10, "Decision tree modeling, mutable path buffer with pop/undo vs immutable copy overhead, leaf result snapshotting"),
            m("5.3 Subsets, Combinations & Duplicate Pruning", 10, "Include/exclude vs loop-start branching, sorting + skip-same-level dedup (if i > start && a[i]==a[i-1])"),
            m("5.4 Permutations & Used-Set Tracking", 9, "n! state space, visited boolean array vs in-place swapping, handling duplicate elements cleanly"),
            m("5.5 Constraint Pruning: N-Queens & Sudoku Solver", 11, "O(1) row/col/diag lookup sets (r-c, r+c), early feasibility checks, MRV heuristic intuition for Sudoku"),
            m("5.6 Complexity Bounds & Backtracking Optimization Lab", 9, "Bounding exponential trees (2^n, n!, k^n), grid Word Search DFS, Palindrome Partitioning trace quiz"),
        )
        6 -> listOf(
            m("6.1 Pointer Mechanics: Singly, Doubly & Sentinel Nodes", 9, "Node memory layout, dummy head node removing null edge cases, tail pointer optimization for O(1) append"),
            m("6.2 Iterative & Recursive List Reversal Patterns", 10, "3-pointer (prev/curr/next) flip, reversing sublist [l..r], Reverse Nodes in k-Group, recursive unwinding"),
            m("6.3 Fast-Slow (Floyd's Tortoise & Hare) Technique", 11, "Finding middle node (lower vs upper mid), cycle detection proof, mathematical derivation of cycle entry node"),
            m("6.4 Merging, Partitioning & Palindrome List Checks", 9, "Merge Two Sorted Lists, Merge K Lists overview, split-reverse-compare O(1) space palindrome verification"),
            m("6.5 Random Pointer Cloning & Intersection Math", 9, "Hash-map vs interleaved O(1) space deep copy, two-pointer head-switch intersection discovery"),
            m("6.6 LRU Cache Design & Pointer-Bug Audit Lab", 10, "Doubly linked list + HashMap for O(1) get/put, evict-tail logic, dangling/null dereference checklist"),
        )
        7 -> listOf(
            m("7.1 Stack & Queue Implementations & Amortized Cost", 9, "Array-backed vs linked stack, circular ring-buffer queue, implementing Queue using two amortized O(1) Stacks"),
            m("7.2 Valid Parentheses, Expression Parsing & RPN", 9, "Bracket matching invariant, infix-to-postfix shunting yard intuition, postfix evaluation & nested calculator"),
            m("7.3 Auxiliary State Stacks: Min Stack & Max Stack", 9, "Storing running min pairs vs encoded delta trick, O(1) getMin/push/pop, undo/redo history modeling"),
            m("7.4 Monotonic Stack: Next Greater/Smaller Element", 11, "Increasing vs decreasing stack invariant, left/right boundary indices, O(n) amortized proof (each item pushed once)"),
            m("7.5 Histogram Area, Trapping Rain & Stock Span", 11, "Largest Rectangle in Histogram width formula, sentinel 0 trick, rain-water stack vs two-pointer comparison"),
            m("7.6 Monotonic Deque & Sliding Window Maximum Lab", 10, "Front expiry + back pop dominance maintenance, O(n) window max/min, Shortest Subarray with Sum >= K"),
        )
        8 -> listOf(
            m("8.1 Hash Function Design & Load Factor Math", 9, "Uniform distribution, prime table size, load factor alpha = n/m, rehashing cost & adversarial collision attacks"),
            m("8.2 Collision Resolution: Chaining vs Open Addressing", 10, "Separate chaining lists/trees, linear/quadratic probing, double hashing, tombstone deletion trap"),
            m("8.3 Complement Lookup & Subarray Prefix Hashing", 11, "Two Sum, Subarray Sum Equals K (prefix - k lookup), Longest Consecutive Sequence O(n) start-check trick"),
            m("8.4 Hashing Pairs, Windows & Canonical Signatures", 10, "Count subarrays with XOR k, modulo remainder grouping, canonicalizing strings/tuples/coordinates"),
            m("8.5 Probabilistic Filters: Bloom Filter Intuition", 8, "Multiple hash functions into bit array, zero false negatives vs tunable false positives, cache-miss shielding"),
            m("8.6 Designing Custom HashMap & Interview Drill Lab", 10, "Bucket array + resize threshold implementation, O(1) expected vs O(n) worst-case trade-offs, edge cases"),
        )
        9 -> listOf(
            m("9.1 Binary Tree Terminology, Properties & Views", 9, "Height vs depth, full/complete/perfect trees, node/leaf counts, array index formulas for complete trees"),
            m("9.2 Recursive DFS: Preorder, Inorder & Postorder", 10, "Visit order intuition, passing info top-down vs aggregating bottom-up, reconstructing tree from Pre+In"),
            m("9.3 Iterative DFS Traversals & Morris O(1) Space", 10, "Explicit stack simulation for Pre/In/Post, Morris inorder threaded temporary links without recursion stack"),
            m("9.4 BFS Level-Order, Zigzag & Boundary Views", 9, "Queue size snapshot per level, right-side view, vertical-order column indexing with BFS/DFS"),
            m("9.5 Structural Metrics: Height, Balance & Diameter", 10, "Avoiding O(n²) repeated height calls, single-pass bottom-up (-1 sentinel or pair return), max path sum"),
            m("9.6 Lowest Common Ancestor (LCA) & Serialization Lab", 10, "Postorder LCA bubbling rule, node-existence edge case, preorder+null marker serialize/deserialize"),
        )
        10 -> listOf(
            m("10.1 BST Invariant, Search, Insert & Delete Cases", 10, "Strict left < root < right property, inorder sorted guarantee, 3 delete cases (leaf/1 child/inorder successor)"),
            m("10.2 BST Validation, Kth Smallest & Balanced Build", 9, "Min/max range narrowing bug vs local check, sorted array midpoint construction, augmented subtree size"),
            m("10.3 Binary Heap Structure & Array Representation", 9, "Complete tree invariant, parent/left/right index arithmetic, sift-up & sift-down O(log n) procedures"),
            m("10.4 O(n) Bottom-Up Heapify & Heap Sort Proof", 10, "Why building a heap from n/2..0 is O(n) not O(n log n), geometric series proof, in-place heap sort"),
            m("10.5 Top-K, K-Way Merge & Priority Queue Patterns", 10, "Min-heap of size k for K largest (not max-heap!), merging K sorted lists O(N log k), custom comparators"),
            m("10.6 Two-Heap Running Median & Self-Balancing Intro", 10, "Max-heap lower + min-heap upper rebalance invariant, lazy deletion heap trick, AVL/Red-Black overview"),
        )
        11 -> listOf(
            m("11.1 Trie (Prefix Tree) Nodes, Insert & Search", 9, "26-child array vs HashMap children, isEndOfWord flag, O(L) lookup independent of dictionary size"),
            m("11.2 Prefix Autocomplete, Wildcards & Word Deletion", 10, "startsWith pruning, DFS collecting matches, wildcard '.' branching, safe recursive pruning on delete"),
            m("11.3 Bitwise Trie & Maximum XOR Pair Problem", 10, "0/1 binary edges from MSB to LSB, greedy opposite-bit traversal, O(n * 32) max XOR subarray/pair"),
            m("11.4 Disjoint Set Union (DSU) & Cycle Detection", 9, "Parent array forest, connected components merging, undirected graph cycle detection without full DFS"),
            m("11.5 Path Compression & Union by Rank/Size", 10, "Flattening parent pointers during find(), attaching smaller tree under larger, O(alpha(n)) inverse Ackermann"),
            m("11.6 Trie + Backtracking (Word Search II) & DSU Lab", 10, "Pruning grid DFS via Trie nodes, Accounts Merge, Number of Islands II online union practice"),
        )
        12 -> listOf(
            m("12.1 Graph Representations & Space/Time Trade-Offs", 9, "Adjacency list vs matrix vs edge list, directed/weighted/sparse vs dense analysis, implicit grid graphs"),
            m("12.2 BFS Shortest Unweighted Path & Multi-Source BFS", 10, "Queue layer distance guarantee, visited-on-enqueue rule (not dequeue!), Rotting Oranges & 01-Matrix"),
            m("12.3 DFS, Connected Components & Flood Fill", 9, "Recursion/stack traversal, counting islands, marking visited state, iterative DFS avoiding stack overflow"),
            m("12.4 Cycle Detection & Bipartite 2-Coloring", 10, "Undirected parent check vs directed 3-color (unvisited/visiting/done), odd-length cycle bipartite proof"),
            m("12.5 Topological Sort: Kahn's BFS & DFS Postorder", 11, "DAG requirement, indegree=0 queue peeling, cycle detection via processed count != V, Course Schedule I/II"),
            m("12.6 Graph Modeling Pitfalls & Interview Lab", 9, "Word Ladder BFS, Alien Dictionary edge extraction, disconnected graph loops & state-space BFS"),
        )
        13 -> listOf(
            m("13.1 Shortest Path Landscape & Edge Weight Rules", 8, "Unweighted BFS, non-negative Dijkstra, negative edges Bellman-Ford, DAG linear DP, all-pairs Floyd-Warshall"),
            m("13.2 Dijkstra's Algorithm with Min-Heap Deep Dive", 11, "Greedy relaxation proof, why negative edges break settled invariant, stale-entry skip, O((V+E) log V)"),
            m("13.3 Bellman-Ford & Negative Cycle Detection", 10, "V-1 full edge relaxations, Vth-pass decrease signaling negative cycle, k-stop constrained flight variant"),
            m("13.4 Floyd-Warshall All-Pairs & Transitive Closure", 9, "Intermediate vertex k outer loop order (mandatory!), O(V³) DP table, diagonal < 0 cycle check"),
            m("13.5 MST: Kruskal's (DSU) & Prim's (Heap)", 11, "Cut property intuition, sorting edges + Union-Find for Kruskal, greedy frontier growth for Prim"),
            m("13.6 Path Reconstruction, 0-1 BFS & Routing Lab", 9, "Deque 0-1 BFS O(V+E), parent array backtracking, Network Delay Time & Min Cost to Connect Points"),
        )
        14 -> listOf(
            m("14.1 Greedy Choice Property vs Dynamic Programming", 9, "Exchange argument proof, interval scheduling & jump game, classic counterexamples where greedy fails (coin change)"),
            m("14.2 DP Blueprint: State, Transition & Base Cases", 10, "Optimal substructure & overlapping subproblems, top-down memoization vs bottom-up tabulation trade-offs"),
            m("14.3 1D DP: Linear Choices, House Robber & Coin Change", 10, "Fibonacci -> Climbing Stairs -> Robber -> LIS O(n log n) patience sorting, rolling O(1) space optimization"),
            m("14.4 0/1 vs Unbounded Knapsack Loop Order Trap", 11, "Pick/skip state dp[i][w], reverse capacity loop for 0/1 vs forward for unbounded, Subset Sum & Partition Equal"),
            m("14.5 2D String & Grid DP: LCS, Edit Distance & Paths", 10, "Grid unique paths, prefix matching transitions, LCS/LIS table traceback to reconstruct actual answer"),
            m("14.6 Bitmask/Interval DP Intro & Problem-ID Lab", 10, "MCM/Burst Balloons split point intuition, TSP bitmask state overview, spotting DP triggers in interviews"),
        )
        15 -> listOf(
            m("15.1 Binary Representation, Two's Complement & Shifts", 9, "Signed bit encoding, arithmetic vs logical right shift, overflow boundary (INT_MIN), mask creation"),
            m("15.2 Core Bit Tricks: Set, Clear, Toggle & n & (n-1)", 10, "Brian Kernighan set-bit counting, power-of-two test, isolating lowest set bit (n & -n) for Fenwick trees"),
            m("15.3 XOR Properties & Single-Number Family", 10, "Self-cancellation (a ^ a = 0), commutativity, missing number, Single Number I/II (bit counts % 3) & III"),
            m("15.4 Bitmask Subset Enumeration & State Packing", 9, "Iterating 0..(1<<n)-1, submask iteration trick, compressing small visited/char sets into an integer"),
            m("15.5 Interview Problem-Solving Framework (UMPIRE)", 10, "Clarify constraints/edge cases, brute-force baseline, bottleneck-to-pattern mapping, clean dry-run testing"),
            m("15.6 Pattern Recognition & Complexity Audit Lab", 10, "Mapping prompt clues to Two Pointers/Heap/BS-on-Answer/DP/Graph, final mixed mock trace & pitfalls"),
        )
        else -> null
    }

    private fun sqlModules(num: Int): List<DeepLearnSubModule>? = when (num) {
        1 -> listOf(
            m("1.1 Relational Model: Tables, Rows & Key Concepts", 9, "Relations/tuples/attributes, candidate vs primary vs foreign vs surrogate keys, logical vs physical independence"),
            m("1.2 RDBMS Architecture: Parser, Optimizer & Storage", 10, "Query lifecycle from SQL string to execution plan, buffer pool pages, write-ahead log (WAL) intuition"),
            m("1.3 SQL Dialects & Sub-Language Taxonomy", 8, "ANSI SQL vs PostgreSQL/MySQL/SQLite quirks, DDL/DML/DQL/DCL/TCL classification & declarative mindset"),
            m("1.4 ACID Atomicity, Consistency & Durability", 10, "All-or-nothing commit/rollback, invariant preservation, crash recovery via redo/undo logs & fsync"),
            m("1.5 Isolation Intuition & Concurrency Anomalies", 11, "Dirty read, non-repeatable read, phantom read, lost update, preview of MVCC vs locking"),
            m("1.6 Schema Sketching & Transaction Boundary Lab", 10, "Bank-transfer ACID trace, choosing natural vs UUID/BIGINT keys, designing starter e-commerce schema"),
        )
        2 -> listOf(
            m("2.1 Data Types, Sizing & Precision Trade-Offs", 10, "INT/BIGINT vs NUMERIC/DECIMAL (never FLOAT for money!), VARCHAR/TEXT/CHAR, TIMESTAMPTZ vs TIMESTAMP, JSONB"),
            m("2.2 CREATE TABLE & Primary/Unique Key Design", 9, "Single & composite primary keys, auto-increment/IDENTITY/SERIAL, UNIQUE constraints & NULL uniqueness quirk"),
            m("2.3 Foreign Keys & Referential Integrity Actions", 10, "ON DELETE CASCADE/RESTRICT/SET NULL, orphan row prevention, indexing FK columns to stop lock/scan pain"),
            m("2.4 NOT NULL, DEFAULT & CHECK Constraints", 9, "Enforcing domain rules inside DB instead of app only, expression checks, immutable defaults vs dynamic"),
            m("2.5 ALTER TABLE, Safe Migrations & Zero-Downtime", 10, "Adding nullable vs default columns, backfilling in batches, expand-and-contract pattern, DROP/TRUNCATE risks"),
            m("2.6 Complete Production DDL Design Lab", 10, "Authoring normalized Orders/Users/OrderItems/Payments schema with named constraints & integrity audit"),
        )
        3 -> listOf(
            m("3.1 INSERT Patterns, Multi-Row Batches & Defaults", 9, "Explicit column lists, batching rows to reduce round-trips, INSERT INTO ... SELECT migrations"),
            m("3.2 Upserts & Conflict Handling Semantics", 10, "PostgreSQL ON CONFLICT DO UPDATE/NOTHING, MySQL ON DUPLICATE KEY, idempotent ingest pipelines"),
            m("3.3 Safe UPDATE Statements & RETURNING Clause", 10, "Mandatory WHERE dry-run SELECT check, atomic balance update (col = col - x), UPDATE ... FROM joins, RETURNING"),
            m("3.4 DELETE vs TRUNCATE vs DROP & Soft Deletes", 9, "Row-by-row WAL cost vs page deallocation, FK cascade traps, deleted_at soft-delete trade-offs with unique keys"),
            m("3.5 Locking Effects, Batching & Race Conditions", 10, "Row-level write locks during DML, chunking million-row deletes, optimistic version checks for stale updates"),
            m("3.6 Idempotent Write & Audit Mutation Lab", 10, "Safe bulk price update, transfer debit/credit in a transaction, recovering from missing-WHERE mistake"),
        )
        4 -> listOf(
            m("4.1 Logical Query Execution Order Deep Dive", 10, "FROM -> JOIN -> WHERE -> GROUP BY -> HAVING -> SELECT -> DISTINCT -> ORDER BY -> LIMIT (why alias fails in WHERE)"),
            m("4.2 WHERE Predicates, Precedence & SARGability", 10, "AND/OR parenthesizing, range checks (BETWEEN inclusive trap), keeping indexed columns unwrapped"),
            m("4.3 Pattern Matching: LIKE, ILIKE & Escaping", 8, "Wildcards (% and _), leading-wildcard '%foo' full-scan penalty, ESCAPE literal chars, regex (~) intro"),
            m("4.4 IN, NOT IN & Three-Valued NULL Trap", 10, "Why NOT IN (1, 2, NULL) returns ZERO rows, AND/OR truth table with UNKNOWN, safe alternatives"),
            m("4.5 Sorting, DISTINCT & Tie-Breaking Rules", 9, "Multi-column ORDER BY, NULLS FIRST/LAST across dialects, hidden sort/hash cost of DISTINCT"),
            m("4.6 Pagination: OFFSET/LIMIT vs Keyset Seek", 11, "Deep OFFSET O(N) discard slowdown, duplicate/skip bugs on live writes, deterministic cursor pagination"),
        )
        5 -> listOf(
            m("5.1 Three-Valued Logic & NULL Handling Mastery", 10, "IS NULL vs = NULL bug, COALESCE first-non-null fallback, NULLIF preventing division-by-zero errors"),
            m("5.2 String Manipulation & Formatting Functions", 9, "CONCAT vs || NULL propagation, SUBSTRING/POSITION/TRIM/REPLACE, LENGTH vs CHAR_LENGTH, regex extract"),
            m("5.3 Numeric, Casting & Rounding Edge Cases", 9, "Integer division truncation (5/2 = 2), CAST/:: syntax, ROUND banker's rounding vs FLOOR/CEIL/ABS"),
            m("5.4 Date, Time, Timezone & Interval Math", 11, "UTC storage rule, DATE_TRUNC bucketing, EXTRACT/AGE, half-open date ranges (>= start AND < next_day)"),
            m("5.5 Conditional Logic with CASE WHEN Expressions", 10, "Searched vs simple CASE, short-circuit top-down evaluation, pivoting flags into buckets, sorting custom order"),
            m("5.6 Data-Cleaning & Conditional Report Lab", 9, "Normalizing messy names/emails, safe margin % calculation, cohort bucketing with CASE & NULL guards"),
        )
        6 -> listOf(
            m("6.1 Core Aggregates & NULL-Ignoring Behavior", 9, "COUNT(*) vs COUNT(col) vs COUNT(DISTINCT col), SUM/AVG/MIN/MAX skipping NULLs, AVG denominator trap"),
            m("6.2 GROUP BY Mechanics & Functional Dependency", 10, "Hash vs Sort aggregation, every non-aggregated SELECT column rule, MySQL ONLY_FULL_GROUP_BY error"),
            m("6.3 WHERE vs HAVING: Filtering Order & Performance", 9, "Pre-aggregation row filtering (push down to WHERE) vs post-aggregation group filter (HAVING), cost impact"),
            m("6.4 Conditional Aggregation (FILTER / CASE)", 10, "SUM(CASE WHEN ... THEN 1 ELSE 0 END), PostgreSQL FILTER (WHERE ...), single-scan multi-metric pivots"),
            m("6.5 Multi-Level Grouping: ROLLUP, CUBE & Sets", 9, "Subtotals and grand totals, GROUPING SETS, distinguishing subtotal NULLs from real data NULLs via GROUPING()"),
            m("6.6 Analytics Summary & Cohort Metrics Lab", 10, "Monthly revenue + conversion %, active-user deduplication, spotting duplicate-counting before joins"),
        )
        7 -> listOf(
            m("7.1 Relational Join Theory & Cardinality Checks", 9, "1:1, 1:N, M:N join multiplication (fan-out bug), verifying key uniqueness before summing metrics"),
            m("7.2 INNER JOIN vs LEFT/RIGHT/FULL OUTER JOIN", 10, "Preserving unmatched rows, crucial ON vs WHERE filter trap turning LEFT JOIN into INNER JOIN silently"),
            m("7.3 Anti-Joins & Semi-Joins for Missing Data", 10, "LEFT JOIN ... WHERE right.id IS NULL, NOT EXISTS null-safety, finding users with zero orders cleanly"),
            m("7.4 SELF JOIN & Hierarchical / Pair Comparisons", 9, "Employee-manager chains, finding consecutive days or duplicate rows, avoiding mirror pairs (a.id < b.id)"),
            m("7.5 CROSS JOIN, Non-Equi & Multi-Table Chains", 9, "Cartesian calendar-spine filling missing dates, range/interval joins, chaining 4+ tables with clean aliases"),
            m("7.6 Physical Join Algorithms & Complex Join Lab", 10, "Nested Loop vs Hash Join vs Sort-Merge intuition, optimizer choice by table size & indexes, practice queries"),
        )
        8 -> listOf(
            m("8.1 Scalar, Row & Table Subqueries", 9, "Single-value subqueries in SELECT/WHERE, derived tables in FROM, cardinality runtime error if >1 row returned"),
            m("8.2 Correlated vs Non-Correlated Subqueries", 10, "Outer-row dependency per execution, O(N*M) risk vs optimizer decorrelation/semi-join rewrites"),
            m("8.3 EXISTS vs IN vs NOT EXISTS Deep Comparison", 10, "Short-circuiting boolean probe in EXISTS, NULL safety of NOT EXISTS vs NOT IN disaster, planner equivalence"),
            m("8.4 Readable Pipelines with CTEs (WITH Clause)", 9, "Breaking monolithic nested SQL into named steps, debugging intermediate CTEs, Postgres materialization rule"),
            m("8.5 Recursive CTEs for Trees & Graphs", 11, "Anchor + UNION ALL recursive term, org-chart depth traversal, date-series generation, cycle guard limits"),
            m("8.6 Refactoring Subqueries to Clean CTE Lab", 10, "Above-average-per-dept filter, bill-of-materials hierarchy, multi-step funnel query rewrite & comparison"),
        )
        9 -> listOf(
            m("9.1 Window Concept: Group Without Collapsing Rows", 9, "OVER () empty window vs GROUP BY collapse, logical placement right before DISTINCT/ORDER BY/LIMIT"),
            m("9.2 PARTITION BY, ORDER BY & Frame Clauses", 11, "ROWS vs RANGE default pitfall (ties!), BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW, rolling 7-day sums"),
            m("9.3 Ranking Trio: ROW_NUMBER, RANK & DENSE_RANK", 10, "Handling ties (1,2,3 vs 1,1,3 vs 1,1,2), NTILE(k) quartiles, deduplicating latest record per user"),
            m("9.4 Value Functions: LAG, LEAD, FIRST/LAST_VALUE", 10, "Period-over-period delta & % growth, default offsets, why LAST_VALUE needs UNBOUNDED FOLLOWING frame"),
            m("9.5 Running Totals, Moving Averages & Top-N/Group", 10, "Cumulative revenue curves, wrapping window output in CTE (cannot filter window inside WHERE!), percent_rank"),
            m("9.6 Gaps-and-Islands & Retention Window Lab", 10, "Consecutive login streaks (date - row_number trick), sessionization with LAG gap threshold, interview quiz"),
        )
        10 -> listOf(
            m("10.1 Update, Insert & Delete Anomalies Root Causes", 8, "Redundancy-driven inconsistency, losing data on delete, inability to insert partial entities without nulls"),
            m("10.2 Functional Dependencies & Armstrong's Axioms", 10, "X -> Y determinant notation, attribute closure X+, candidate key discovery, minimal canonical cover"),
            m("10.3 1NF, 2NF & 3NF Step-by-Step Decomposition", 10, "Atomic values (no CSV strings!), removing partial key dependencies, removing transitive non-key deps"),
            m("10.4 BCNF & Lossless / Dependency Preservation", 10, "Strict superkey determinant rule, why 3NF allows rare anomalies BCNF rejects, lossless join check"),
            m("10.5 ER Modeling: Entities, Crow's Foot & M:N", 9, "Weak entities, identifying vs non-identifying relations, junction tables with payload attributes, supertypes"),
            m("10.6 Pragmatic Denormalization & Schema Critique Lab", 9, "Read-heavy snapshots (order unit_price!), JSONB boundaries, normalizing a messy spreadsheet end-to-end"),
        )
        11 -> listOf(
            m("11.1 B-Tree Index Internals & Heap Lookups", 10, "Balanced page tree height (~3-4 levels for millions), leaf pointers to heap pages, covering index (Index-Only Scan)"),
            m("11.2 Composite Indexes & Leftmost Prefix Rule", 11, "Column order (equality before range!), why skipping leading column defeats seek, INCLUDE non-key columns"),
            m("11.3 Specialized Indexes & Write Amplification", 9, "Hash, GIN (JSONB/full-text), GiST/BRIN, partial indexes (WHERE active=true), insert/update maintenance cost"),
            m("11.4 Reading EXPLAIN ANALYZE Execution Plans", 10, "Seq Scan vs Index Scan vs Bitmap Heap Scan, estimated vs actual rows mismatch, buffers/cost/sort spills"),
            m("11.5 Isolation Levels & MVCC Snapshot Mechanics", 10, "Read Uncommitted/Committed, Repeatable Read, Serializable, row-version snapshots & lost-update prevention"),
            m("11.6 Deadlocks, Lock Contention & Query Tuning Lab", 10, "Consistent lock ordering, SELECT FOR UPDATE / SKIP LOCKED queues, rewriting slow non-SARGable queries"),
        )
        12 -> listOf(
            m("12.1 Views vs Materialized Views Trade-Offs", 9, "Virtual query macro vs precomputed disk snapshot, REFRESH CONCURRENTLY, security/reporting abstraction"),
            m("12.2 Stored Procedures, UDFs & Control Flow", 9, "PL/pgSQL / T-SQL pros & cons, transaction control in procedures, hidden business-logic maintenance risk"),
            m("12.3 Triggers: Audit Logs, Ordering & Pitfalls", 9, "BEFORE/AFTER row vs statement triggers, NEW/OLD record refs, cascading recursion & hidden latency bugs"),
            m("12.4 SQL Injection Mechanics & Complete Defense", 11, "String-concatenation breakout (' OR '1'='1), parameterized prepared statements, allow-listing dynamic ORDER BY"),
            m("12.5 Least-Privilege Roles, Row-Level Security & Audit", 9, "GRANT/REVOKE separation of duties, read-only analytics role, PostgreSQL RLS tenant isolation policies"),
            m("12.6 Classic Senior SQL Interview Challenge Lab", 11, "2nd highest salary (null-safe), 3 consecutive days, top-3 earners per dept, rolling 7-day active users"),
        )
        else -> null
    }
}
