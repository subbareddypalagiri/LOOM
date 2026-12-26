package com.chevi.app.learn

/**
 * Exhaustive B.Tech Core CS & Systems syllabus catalog and deep sub-module breakdowns.
 * Covers C/C++ Systems, Operating Systems, Computer Networks, COA, and OOP/Software Engineering.
 */
object BTechCoreSystemsCatalog {

    val templates: List<MasterSyllabusTemplate> = listOf(
        MasterSyllabusTemplate(
            id = "c_cpp",
            displayTitle = "C & C++ Systems Programming",
            aliases = setOf("c programming", "cpp", "c++", "c and c++", "c/c++", "c & c++", "systems programming"),
            chapters = listOf(
                LearnChapter(1, "Compilation, Preprocessing & Linker Internals", "Preprocessor Macros, Translation Units, ELF Object Files, Symbol Tables, Static vs Dynamic Linking, Relocation", false, "Source (.c/.cpp) -> Preprocessor (.i) -> Compiler (.s) -> Assembler (.o) -> Linker (ELF Binary) -> Loader", "C compilation process linker"),
                LearnChapter(2, "Pointers, Arrays & Pointer Arithmetic", "Address-of & Dereference, Array Decay, Multilevel Pointers, Function Pointers, const Correctness, restrict", false, "Pointer Variable -> Memory Address -> Typed Stride (+sizeof(T)) -> Dereferenced Value -> Function Pointer Table", "C pointer arithmetic memory layout"),
                LearnChapter(3, "Stack, Heap, malloc/free & Memory Allocators", "Process Virtual Memory Map, Stack Frames, malloc/calloc/realloc, Free Lists, Fragmentation, Valgrind Leaks", false, "High Addr Stack -> Guard Page -> Heap (brk/mmap) -> BSS -> Data -> Text Segment", "Process memory layout stack heap"),
                LearnChapter(4, "Structs, Unions, Bitfields & Memory Layout", "Alignment Rules, Struct Padding, Flexible Array Members, Unions & Type Punning, Endianness, Bitfields", false, "Struct Fields -> Natural Alignment -> Padding Bytes -> offsetof Layout -> Network/Hardware Wire Format", "C struct padding memory alignment"),
                LearnChapter(5, "File I/O, Streams & Low-Level Error Handling", "FILE* Buffering, fopen/fread/fwrite/fseek, POSIX open/read/write, errno/perror, Binary Serialization, Signals", false, "User Buffer -> stdio FILE* Stream -> Kernel Page Cache -> System Call (read/write) -> Disk Controller", "POSIX file descriptor kernel buffer"),
                LearnChapter(6, "C++ Classes, RAII & Rule of 0/3/5", "Constructors/Destructors, Object Lifetime, Copy Constructor & Assignment, Move Ops, RAII Resource Guards, vtable", false, "Scope Entry -> Constructor Acquires Resource -> Object Operations -> Exception/Scope Exit -> Destructor Releases", "C++ RAII lifecycle rule of five"),
                LearnChapter(7, "Templates, Generic Programming & Move Semantics", "Function/Class Templates, Instantiation & Bloat, Value Categories (lvalue/rvalue/xvalue), std::move, Perfect Forwarding", false, "Template Definition -> Type Deduction -> Instantiation -> lvalue/rvalue Overload -> std::forward Dispatch", "C++ value categories move semantics"),
                LearnChapter(8, "Smart Pointers & Ownership Models", "std::unique_ptr, std::shared_ptr Control Block, Weak Reference Cycles, Custom Deleters, make_shared Optimization", false, "Raw Ownership -> unique_ptr (Exclusive) -> shared_ptr (Ref-Counted Block) -> weak_ptr (Non-Owning Break Cycle)", "C++ shared_ptr control block"),
                LearnChapter(9, "STL Container Internals & Complexity", "vector Growth & Invalidation, deque Chunks, list Nodes, map Red-Black Tree, unordered_map Buckets, Iterators", false, "Sequence (vector/deque/list) -> Associative (RB-Tree map/set) -> Unordered (Hash Buckets) -> Iterator Categories", "C++ STL container internals"),
                LearnChapter(10, "Memory Alignment, False Sharing & CPU Cache", "L1/L2/L3 Cache Lines, Spatial vs Temporal Locality, AoS vs SoA, False Sharing, alignas/prefetch, Branch Misprediction", false, "CPU Core -> L1d Cache (64B Line) -> L2 -> Shared L3 -> RAM; False Sharing -> Coherence Ping-Pong", "CPU cache line false sharing"),
                LearnChapter(11, "Concurrency, Threads, Mutexes & Atomics", "std::thread, Data Races vs Race Conditions, mutex/lock_guard/condition_variable, std::atomic, Memory Ordering", false, "Threads -> Critical Section -> Mutex/CV Wait -> Atomic RMW (CAS) -> Happens-Before Memory Order", "C++ atomic memory ordering"),
                LearnChapter(12, "Undefined Behavior, Sanitizers & Debugging", "Signed Overflow, Strict Aliasing, Use-After-Free, ASan/UBSan/TSan/MSan, GDB Core Dumps, Perf Flamegraphs", false, "Buggy C++ Code -> Compiler UB Assumption -> Sanitizer Instrumentation -> Shadow Memory Check -> Stack Trace", "AddressSanitizer shadow memory"),
                LearnChapter(13, "Build Systems: Make, CMake & Static/Dynamic Linking", "Makefiles & Dependency Graphs, Out-of-Source CMake, Targets & Visibility, lib*.a vs lib*.so, RPATH/LD_LIBRARY_PATH", false, "CMakeLists.txt -> Configure Graph -> Ninja/Make Build -> Object Archive (.a) / Shared Lib (.so) -> Runtime Linker", "CMake build pipeline shared library"),
                LearnChapter(14, "Capstone: Mini Systems Project (Arena Allocator & Reactor)", "Bump/Arena Allocator Design, Intrusive Free List, Non-Blocking Socket Ring Buffer, Benchmark vs malloc, Profiling", false, "mmap Slab -> Arena Bump Pointer -> Reset/Reclaim -> Event Loop Reactor -> Ring Buffer -> Throughput Benchmark", "Arena memory allocator design"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "operating_systems",
            displayTitle = "Operating Systems (OS)",
            aliases = setOf("operating systems", "operating system", "os concepts", "linux kernel", "btech os"),
            chapters = listOf(
                LearnChapter(1, "OS Architecture, Dual Mode & System Calls", "Kernel vs User Space, Rings/Privilege Modes, Trap/Interrupt Gate, Monolithic vs Microkernel, POSIX Syscall ABI", false, "User App -> libc Wrapper -> syscall/int Trap -> Kernel Mode Dispatch -> Driver/Subsystem -> sysret", "Operating system user kernel mode"),
                LearnChapter(2, "Processes, PCB, Context Switching & fork/exec", "Process State Diagram, PCB Contents, Context Switch Overhead, fork() Copy-on-Write, execve, wait/Zombie/Orphan", false, "NEW -> READY -> RUNNING -> WAITING -> TERMINATED; fork() CoW Clone -> execve Replace Image -> wait() Reap", "Process control block state transition"),
                LearnChapter(3, "CPU Scheduling: FCFS, SJF, RR & MLFQ", "Burst Time Metrics, FCFS Convoy, SJF/SRTF Optimality, Round Robin Quantum, Priority Aging, MLFQ & Linux CFS/EEVDF", false, "Ready Queue -> Scheduler Policy (SJF/RR/MLFQ/CFS) -> Timer Preemption -> Context Switch -> Turnaround/Wait Stats", "CPU scheduling MLFQ diagram"),
                LearnChapter(4, "Threads, User vs Kernel Models & Concurrency", "TCB vs PCB, Many-to-One/One-to-One/M:N Models, POSIX pthreads, Thread Pools, Signal Handling & Cancellation", false, "Process Address Space -> Shared Heap/Code/FDs -> Private Thread Stacks/Regs -> Kernel 1:1 Scheduler", "User level vs kernel level threads"),
                LearnChapter(5, "Synchronization: Mutexes, Semaphores & Monitors", "Critical Section Requirements, Peterson's & Hardware TAS/CAS, Spinlock vs Mutex, Counting/Binary Semaphores, Monitors", false, "Entry Protocol -> Atomic CAS/Test-and-Set -> Lock Acquired -> Critical Section -> Release & Wakeup Queue", "Mutex semaphore synchronization flow"),
                LearnChapter(6, "Classical Problems: Producer-Consumer, Dining Philosophers & Readers-Writers", "Bounded Buffer Semaphores, Readers-Writers Starvation, Dining Philosophers Deadlock Fixes, Sleeping Barber", false, "Producer -> empty/mutex -> Ring Buffer -> full/mutex -> Consumer; Asymmetric Fork Acquire Prevents Cycle", "Producer consumer bounded buffer"),
                LearnChapter(7, "Deadlocks: Conditions, Prevention & Banker's Algorithm", "Coffman's 4 Conditions, Resource Allocation Graph, Prevention/Avoidance, Banker's Safety Trace, Detection & Recovery", false, "Allocation + Max Matrices -> Compute Need -> Safety Check (Need <= Work) -> Safe Sequence / Deadlock Cycle", "Bankers algorithm deadlock RAG"),
                LearnChapter(8, "Contiguous Memory Allocation & Segmentation", "Base/Limit Registers, Fixed vs Dynamic Partitions, First/Best/Worst Fit, Internal/External Fragmentation, Segments", false, "Logical Addr (seg, offset) -> Segment Table Lookup -> Bounds Check -> Base + Offset -> Physical Addr", "Memory segmentation address translation"),
                LearnChapter(9, "Paging, TLB & Multi-Level Page Tables", "Frames vs Pages, Page Table Entry Flags, TLB Hit/Miss & EMAT, Hierarchical/Inverted Page Tables, Thrashing Intro", false, "Virtual Addr (VPN|Offset) -> TLB Lookup -> Miss: Multi-Level Walk (PML4->PDPT->PD->PT) -> Physical Frame + Offset", "Multi level page table TLB"),
                LearnChapter(10, "Virtual Memory, Page Faults & Replacement (LRU/Clock)", "Demand Paging, Page Fault Handler, Belady's Anomaly, Optimal/FIFO/LRU/Clock, Working Set Model & Thrashing", false, "CPU Access -> Invalid PTE -> Trap Page Fault -> Disk Read to Free Frame -> Update PTE & Restart Instruction", "Page fault handling virtual memory"),
                LearnChapter(11, "Disk Scheduling, SSD/NVMe & RAID Internals", "HDD Geometry & Seek Math, FCFS/SSTF/SCAN/C-SCAN/LOOK, SSD FTL/Wear Leveling/TRIM, RAID 0/1/5/6/10 Parity", false, "Block I/O Queue -> Elevator Scheduler (SCAN/C-SCAN) -> Controller -> NVMe Queues / RAID Stripe & Parity", "RAID levels striping parity"),
                LearnChapter(12, "File Systems: ext4, Inodes, VFS & Journaling", "VFS Abstraction, Superblock/Inode/Dentry, Direct/Indirect Blocks & Extents, Hard vs Soft Links, Journaling (WAL)", false, "open(/a/b) -> VFS Dentry Cache -> Directory Lookup -> Inode Direct/Extent Map -> Data Blocks -> Journal Commit", "Linux ext4 inode structure"),
                LearnChapter(13, "I/O Subsystem, Interrupts, DMA & Device Drivers", "Polling vs Interrupt-Driven I/O, Top/Bottom Halves (IRQ/Softirq), DMA Controller Cycle Stealing, Spooling, Buffering", false, "Device Request -> Driver Submission -> DMA Transfer to RAM -> IRQ Signal -> Top-Half Ack -> Bottom-Half Wakeup", "DMA interrupt driven IO architecture"),
                LearnChapter(14, "Linux Internals: Namespaces, cgroups & eBPF", "PID/NET/MNT Namespaces, cgroups v2 Resource Limits, Copy-on-Write OverlayFS, Containers vs VMs, eBPF Verifier", false, "Host Kernel -> Namespaces (Isolation) + cgroups v2 (Limits) + OverlayFS -> Container; eBPF Hook -> Verifier -> JIT", "Linux containers namespaces cgroups"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "computer_networks",
            displayTitle = "Computer Networks (CN)",
            aliases = setOf("computer networks", "computer network", "networking", "tcp ip", "btech cn"),
            chapters = listOf(
                LearnChapter(1, "OSI & TCP/IP Models, Layering & Encapsulation", "7-Layer OSI vs 4/5-Layer TCP/IP, PDU Naming, Header Encapsulation, Delay Components (Trans/Prop/Queue/Proc)", false, "App Data -> TCP Segment -> IP Packet -> Ethernet Frame -> Bits on Wire -> Reverse Decapsulation", "OSI TCP IP encapsulation model"),
                LearnChapter(2, "Physical Layer, Signal Encoding, Nyquist & Shannon", "Bandwidth vs Throughput, NRZ/Manchester/4B5B, Nyquist Noise-Free Limit, Shannon Capacity, Switching Circuit/Packet", false, "Digital Bits -> Line Encoder -> Modulated Signal -> Channel (Bandwidth/SNR) -> Decoder -> Recovered Bits", "Nyquist Shannon channel capacity"),
                LearnChapter(3, "Data Link Layer, Framing, CRC & Hamming Codes", "Byte/Bit Stuffing, Parity/Checksum/CRC Polynomial Division, Hamming Error Correction, Stop-and-Wait/GBN/SR ARQ", false, "Packet -> Frame Header/Stuffing -> CRC FCS Trailer -> Link -> Error Check -> ACK/NAK or Retransmit Window", "Sliding window ARQ CRC framing"),
                LearnChapter(4, "MAC Protocols, CSMA/CD, Ethernet, Switches & VLANs", "ALOHA Efficiency, CSMA/CD Exponential Backoff, Ethernet Frame Format, Learning Switch CAM Table, STP & 802.1Q VLAN", false, "NIC Frame -> Carrier Sense -> Collision Detect/Jam -> Backoff -> Switch MAC Table -> VLAN Trunk Tag", "Ethernet switch MAC table VLAN"),
                LearnChapter(5, "IPv4 Addressing, Subnetting, CIDR, NAT & IPv6", "IPv4 Header Fields, VLSM/CIDR Longest Prefix Match, Fragmentation (MTU/MF/Offset), ARP, NAT/PAT, IPv6 128-bit Header", false, "Destination IP -> Longest Prefix Match -> Subnet/Gateway -> ARP MAC Resolve -> NAT Translation Table -> Forward", "IPv4 header subnetting CIDR"),
                LearnChapter(6, "Routing Algorithms: Distance Vector, RIP, OSPF & BGP", "Bellman-Ford & Count-to-Infinity, Split Horizon/Poison Reverse, Dijkstra Link-State (OSPF Areas), BGP Path Vector & AS", false, "Topology Updates -> Intra-AS (RIP/OSPF SPF Tree) -> ASBR -> Inter-AS (BGP AS-PATH) -> FIB Forwarding Table", "OSPF BGP routing architecture"),
                LearnChapter(7, "Transport Layer: UDP, TCP Header & 3-Way Handshake", "Multiplexing/Demultiplexing Ports, UDP Checksum, TCP Header Flags/Seq/Ack, 3-Way Handshake, 4-Way FIN & TIME_WAIT", false, "Client SYN -> Server SYN+ACK -> Client ACK (ESTABLISHED) -> Data Stream -> FIN/ACK -> TIME_WAIT (2MSL)", "TCP 3 way handshake state diagram"),
                LearnChapter(8, "TCP Flow Control & Congestion Control (Reno/CUBIC/BBR)", "Sliding Window Advertised rwnd, Silly Window/Nagle, Slow Start/AIMD/Fast Retransmit, Reno vs CUBIC vs BBR", false, "Effective Window = min(rwnd, cwnd) -> Slow Start (exp) -> ssthresh -> Congestion Avoidance (AIMD) -> Loss Backoff", "TCP congestion control graph"),
                LearnChapter(9, "Application Layer: DNS, DHCP, SMTP & FTP", "DNS Hierarchy & Recursive/Iterative Lookup, Resource Records, DHCP DORA Broadcast, SMTP/IMAP/POP3, FTP Active/Passive", false, "Stub Resolver -> Local Cache -> Root NS -> TLD NS -> Auth NS -> A/AAAA Record; DHCP DORA Lease", "DNS recursive iterative lookup"),
                LearnChapter(10, "HTTP/1.1 vs HTTP/2 vs HTTP/3 & QUIC", "Stateless Semantics, Methods/Status/Caching, Keep-Alive/Pipelining, HTTP/2 Binary Framing & HoL Blocking, QUIC over UDP", false, "HTTP/1.1 Text/Conn -> HTTP/2 Multiplexed Streams over TCP -> HTTP/3 Independent Streams over QUIC/UDP", "HTTP2 HTTP3 QUIC multiplexing"),
                LearnChapter(11, "TLS 1.3, PKI & Network Security Fundamentals", "Symmetric vs Asymmetric Crypto, Diffie-Hellman/ECDHE, X.509 Certs & CA Chain, TLS 1.3 1-RTT Handshake, Firewalls/IDS", false, "ClientHello (KeyShare) -> ServerHello (Cert/Verify/Fin) -> Derived Session Keys -> AEAD Encrypted Records", "TLS 1.3 handshake diagram"),
                LearnChapter(12, "Socket Programming, Blocking vs Non-Blocking & epoll", "Berkeley Sockets API, Fork-per-Conn vs Thread Pool, C10K Problem, select/poll vs epoll/kqueue, Edge vs Level Trigger", false, "socket() -> bind() -> listen() -> epoll_create/ctl -> epoll_wait() Ready List -> non-blocking accept()/read()", "Linux epoll event loop architecture"),
                LearnChapter(13, "Wireless Networking: Wi-Fi 6 (802.11ax) & 5G Basics", "Hidden/Exposed Terminal, CSMA/CA RTS-CTS, OFDM/OFDMA & MU-MIMO, WPA3-SAE, 4G/5G Core & Radio Access Basics", false, "STA Carrier Sense -> RTS -> CTS (NAV Set) -> Data Frame -> SIFS -> ACK; OFDMA Resource Units", "CSMA CA RTS CTS hidden terminal"),
                LearnChapter(14, "Network Troubleshooting: Wireshark, tcpdump & traceroute", "ICMP Echo & TTL Expiration, Path MTU Discovery, DNS dig/nslookup, tcpdump BPF Filters, Wireshark TCP Stream Analysis", false, "ping/traceroute (TTL=1,2..) -> ss/netstat Sockets -> dig DNS Trace -> tcpdump Capture -> Wireshark Retransmit Debug", "traceroute ICMP TTL mechanism"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "coa",
            displayTitle = "Computer Organization & Architecture",
            aliases = setOf("coa", "computer architecture", "computer organization", "cao", "risc-v", "mips"),
            chapters = listOf(
                LearnChapter(1, "Number Systems, 2's Complement & IEEE-754 Floating Point", "Base Conversions, Sign-Magnitude vs 1's/2's Complement, Overflow Flag Detection, IEEE-754 Single/Double & Subnormals", false, "Sign Bit (S) | Biased Exponent (E) | Mantissa (M) -> (-1)^S * 1.M * 2^(E-Bias) -> Special NaN/Inf/Denorm", "IEEE 754 floating point format"),
                LearnChapter(2, "Combinational Logic, Fast Adders & ALU Design", "Boolean Minimization, MUX/Decoder, Half/Full/Ripple-Carry Adder, Carry Lookahead (CLA), Booth's Mult & Restoring Div", false, "Operands A,B -> Generate(G)/Propagate(P) CLA Tree -> Logic/Shift/Add Units -> MUX Select -> Result + NZCV Flags", "Carry lookahead adder ALU block diagram"),
                LearnChapter(3, "Instruction Set Architecture: RISC vs CISC & RISC-V", "Fixed vs Variable Length, Register-Register vs Memory Ops, RISC-V RV32I/RV64I Formats (R/I/S/B/U/J), Endianness", false, "Opcode[6:0] | rd | funct3 | rs1 | rs2 | funct7 -> Fixed 32-bit Decode -> 32 General-Purpose Registers", "RISC-V instruction formats"),
                LearnChapter(4, "Addressing Modes, Calling Conventions & Assembly Translation", "Immediate/Direct/Indirect/Indexed/PC-Relative, Stack Frame ABI, Caller/Callee-Saved Regs, C-to-Assembly Lowering", false, "High-Level Function -> Prologue (Save ra/s0) -> Addressing Mode Ops -> Return in a0 -> Epilogue & ret", "RISC-V stack frame calling convention"),
                LearnChapter(5, "Single-Cycle vs Multi-Cycle Datapath & Control Unit", "Critical Path Timing, Hardwired vs Microprogrammed Control, FSM State Sequencing, Single vs Multi-Cycle CPI Tradeoffs", false, "PC -> Instr Mem -> Control/RegFile -> ALU -> Data Mem -> Writeback MUX; Multi-Cycle Adds Inter-Stage Regs", "Single cycle MIPS RISC-V datapath"),
                LearnChapter(6, "Instruction Pipelining, Hazards, Stalling & Forwarding", "5-Stage IF/ID/EX/MEM/WB Pipeline, Speedup & Latch Overhead, Structural/Data/Control Hazards, Bypassing & Load-Use Stall", false, "IF -> ID -> EX -> MEM -> WB; Hazard Unit Detects RAW -> EX/MEM or MEM/WB Forward Path or 1-Cycle Bubble", "5 stage CPU pipeline forwarding"),
                LearnChapter(7, "Branch Prediction, Tomasulo's & Out-of-Order Execution", "Static vs Dynamic (1-bit/2-bit/BHT/BTB/Gshare), Scoreboarding, Tomasulo's Reservation Stations, ROB & Speculative Commit", false, "Fetch + BTB Predict -> Rename & Dispatch -> Reservation Stations -> Execute -> Common Data Bus -> In-Order ROB Commit", "Tomasulo algorithm ROB architecture"),
                LearnChapter(8, "Cache Memory: Direct, Associative, Replacement & Write Policies", "Memory Hierarchy, Tag/Index/Offset Split, Direct/Set/Fully Associative, LRU/PLRU, Write-Through/Back, AMAT & Miss Types", false, "Address [Tag|Index|Offset] -> Set Index Lookup -> Parallel Tag Compare -> Hit Data / Miss -> Lower Level Fill", "Cache memory set associative mapping"),
                LearnChapter(9, "Virtual Memory Hardware, Page Walk & TLB Integration", "Hardware Page Table Walker, VIPT vs PIPT Caches, Synonym/Homonym Aliasing, TLB Hit + Cache Miss Combinations, Huge Pages", false, "VA -> Split VIPT (Index to Cache || Tag to TLB) -> PA Tag Match -> TLB Miss Triggers Hardware PTW", "VIPT cache TLB architecture"),
                LearnChapter(10, "I/O Interfacing, Interrupts, DMA & Bus Arbitration", "Memory-Mapped vs Port-Mapped I/O, Daisy-Chain/Vectored Interrupts, Nested Priority, Cycle-Stealing/Burst DMA, PCIe Basics", false, "CPU -> Bus Arbiter -> Memory-Mapped Controller -> DMA Transfers Block to RAM -> Vectored IRQ -> ISR", "DMA bus arbitration architecture"),
                LearnChapter(11, "Superscalar, SIMD Vectorization & GPU Parallelism", "ILP Limits, Wide Issue Superscalar, Flynn's Taxonomy, SIMD/AVX/NEON/RVV, SIMT Warps, Roofline Model & Coherence (MESI)", false, "Scalar -> VLIW/Superscalar (Multiple Pipes) -> SIMD Vector Lanes -> GPU SIMT Warps -> MESI Cache Snooping", "MESI cache coherence state diagram"),
                LearnChapter(12, "Performance Metrics: CPI, Amdahl's Law & Power Wall", "CPU Time Equation, Weighted CPI, MIPS/FLOPS Fallacies, Amdahl's vs Gustafson's Law, SPEC Benchmarks, DVFS & Dark Silicon", false, "ExecTime = IC * CPI * CycleTime -> Amdahl Speedup Cap -> Dynamic Power (C*V^2*f) -> Multicore Shift", "Amdahl law speedup curve"),
            ),
        ),
        MasterSyllabusTemplate(
            id = "software_eng",
            displayTitle = "OOP & Software Engineering",
            aliases = setOf("software engineering", "oops", "object oriented design", "lld", "design patterns"),
            chapters = listOf(
                LearnChapter(1, "SDLC Models, Agile, Scrum & Kanban", "Waterfall, V-Model, Spiral Risk Analysis, Agile Manifesto, Scrum Roles/Ceremonies/Sprints, Kanban WIP Limits", false, "Backlog -> Sprint Planning -> Daily Standup -> Iterative Build -> Review/Retro -> Continuous Increment", "Agile Scrum Kanban workflow"),
                LearnChapter(2, "Requirements Engineering, SRS & User Stories", "Functional vs Non-Functional Requirements, IEEE SRS Structure, Elicitation Techniques, INVEST User Stories, Traceability", false, "Stakeholder Interviews -> Elicitation -> SRS Specification -> Acceptance Criteria -> Traceability Matrix", "Software requirements engineering process"),
                LearnChapter(3, "UML Diagrams: Class, Sequence, State & Activity", "Class Relationships (Association/Aggregation/Composition), Lifelines & Alt/Loop Fragments, State Guards, Swimlanes", false, "Use Case Scope -> Class Static Model -> Sequence Message Flow -> State Transitions -> Activity Workflow", "UML class sequence diagram"),
                LearnChapter(4, "OOP Mastery, Composition & SOLID Principles", "Encapsulation/Abstraction/Polymorphism, Composition vs Inheritance, SRP/OCP/LSP/ISP/DIP Violations & Refactors", false, "Problem Domain -> Identify Responsibilities -> Invert Dependencies to Interfaces -> Apply SRP/OCP/LSP/ISP/DIP", "SOLID principles object oriented design"),
                LearnChapter(5, "Creational Design Patterns: Factory, Builder, Singleton & Prototype", "Thread-Safe Singleton (DCL/Enum), Simple vs Factory Method vs Abstract Factory, Fluent Builder, Deep Clone Prototype", false, "Client Request -> Factory/Builder Abstraction -> Controlled Instantiation -> Immutable/Configured Product", "Factory builder singleton patterns"),
                LearnChapter(6, "Structural Design Patterns: Adapter, Decorator, Proxy & Facade", "Adapter vs Bridge, Recursive Decorator Chains, Virtual/Protection Proxy, Composite Trees, Facade, Flyweight Sharing", false, "Client -> Unified Interface -> Adapter/Facade/Proxy/Decorator Wrapper -> Underlying Service or Tree", "Decorator adapter proxy UML"),
                LearnChapter(7, "Behavioral Design Patterns: Strategy, Observer, Command & State", "Strategy vs State, Observer Push/Pull & Leaks, Command Undo/Redo, Chain of Responsibility, Template Method, Visitor", false, "Context -> Behavioral Interface -> Pluggable Strategy/State/Command -> Event Dispatch to Observers", "Observer strategy state pattern"),
                LearnChapter(8, "Low-Level Design Case Studies: Parking Lot, Splitwise & Rate Limiter", "Requirement Scoping, Core Entities & Enums, Concurrency/Thread Safety, Extensible Pricing/Split Strategies, API Design", false, "Clarify Scope -> Domain Entities -> Class Diagram -> Apply Patterns -> Concurrency Locks -> Clean Code", "Parking lot low level design UML"),
                LearnChapter(9, "Software Architecture: MVC, MVVM, Clean & Hexagonal", "Layered Monolith, MVC vs MVP vs MVVM Binding, Clean Architecture Dependency Rule, Ports & Adapters, Cohesion/Coupling", false, "UI/Adapters -> Controllers/Presenters -> Use Cases (App Layer) -> Pure Domain Entities (Zero Outer Deps)", "Clean hexagonal architecture diagram"),
                LearnChapter(10, "Software Testing: Unit, Integration, TDD & Mocking", "Testing Pyramid, Black-Box (BVA/Equivalence) vs White-Box (Branch/Path), Cyclomatic Complexity, TDD Cycle, Stubs vs Mocks", false, "Red (Failing Test) -> Green (Minimal Code) -> Refactor -> Unit + Integration + Contract + E2E Gate", "Software testing pyramid TDD cycle"),
                LearnChapter(11, "Code Quality, Refactoring, Code Reviews & Git Workflows", "Code Smells Catalog, Safe Refactoring, Static Analysis/Linters, Effective PR Reviews, Git Internals, Rebase vs Merge", false, "Feature Branch -> Small Atomic Commits -> Automated Lint/Test -> Peer Review -> Squash/Rebase Merge", "Git branching rebase merge workflow"),
                LearnChapter(12, "CI/CD Pipelines, COCOMO Estimation & Software Maintenance", "Build/Test/Deploy Stages, Blue-Green/Canary Rollouts, COCOMO I/II Effort Math, Function Points, Technical Debt & Lehman's Laws", false, "Commit Push -> CI Build & Tests -> Artifact Registry -> Staging -> Canary Rollout -> Monitoring & Feedback", "CICD pipeline canary deployment"),
            ),
        ),
    )

    fun deepModules(templateId: String, chapterNumber: Int): List<DeepLearnSubModule>? = when (templateId) {
        "c_cpp" -> cCppModules(chapterNumber)
        "operating_systems" -> osModules(chapterNumber)
        "computer_networks" -> cnModules(chapterNumber)
        "coa" -> coaModules(chapterNumber)
        "software_eng" -> softwareEngModules(chapterNumber)
        else -> null
    }

    private fun m(title: String, mins: Int, focus: String) =
        DeepLearnSubModule(0, title, mins, focus)

    private fun cCppModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. Preprocessor Internals & Translation Units", 9, "#include expansion, header guards vs #pragma once, object-like & function-like macro pitfalls (double evaluation), conditional compilation, token pasting (##) & stringification (#)"),
            m("2. Compiler Frontend to Backend Phases", 10, "Lexing, parsing, AST, semantic analysis, IR (LLVM IR/GIMPLE), optimization passes (-O0/-O2/-O3/-Os/-Ofast), register allocation, assembly emission (.s)"),
            m("3. Assembler Output & ELF Object File Anatomy", 10, "Relocatable .o format, .text/.data/.rodata/.bss sections, section headers, symbol table (.symtab/.strtab), readelf/objdump/nm inspection"),
            m("4. Static Linking, Relocation & Symbol Resolution", 11, "Strong vs weak symbols, multiple-definition traps, archive (.a) left-to-right scan order, relocation entries (R_X86_64_PC32/PLT32), linker scripts & entry point (_start)"),
            m("5. Dynamic Linking, GOT/PLT & Runtime Loader", 10, "Position-Independent Code (-fPIC), lazy binding via PLT/GOT, ld-linux.so startup, symbol interposition (LD_PRELOAD), ABI/C++ name mangling (extern \"C\")"),
            m("6. One Definition Rule (ODR) & GATE/Interview Traps", 8, "Inline/template/constexpr ODR exceptions, static vs extern linkage across translation units, tentative definitions (-fno-common), circular header traps"),
        )
        2 -> listOf(
            m("1. Pointer Fundamentals, Null & Void Pointers", 8, "Pointer representation (LP64 vs LLP64), dereference & indirection cost, NULL vs nullptr, generic void* limitations, dangling & wild pointer hazards"),
            m("2. Arrays vs Pointers & Array Decay Rules", 10, "Why sizeof(arr) differs from sizeof(ptr), array-to-pointer decay exceptions (&arr, sizeof, _Alignof), 2D array row-major layout vs array of pointers (int (*p)[N] vs int *p[N])"),
            m("3. Pointer Arithmetic, Scaling & UB Boundaries", 10, "Typed stride (+sizeof(T)), pointer subtraction (ptrdiff_t), one-past-the-end rule vs illegal dereference, comparing unrelated object pointers"),
            m("4. Multilevel Pointers & Out-Parameters", 9, "int** indirection traces, mutating caller pointers, dynamic 2D matrices, argv/envp layout, classic C pointer declaration spiral-rule decoding"),
            m("5. Function Pointers, Callbacks & Jump Tables", 10, "Signal/qsort callback signatures, dispatch tables replacing large switches, typedef/using readability, ABI indirect branch overhead & CFI"),
            m("6. const Correctness, restrict & Interview Traps", 9, "const int* vs int* const vs const int* const, top-level vs low-level const, restrict aliasing promise for auto-vectorization, overlapping memcpy UB"),
        )
        3 -> listOf(
            m("1. Process Virtual Address Space Layout", 9, "Text/rodata/data/bss/heap/mmap/stack segments, kernel space boundary, ASLR randomization, guard pages & stack-growth direction on x86-64/ARM64"),
            m("2. Stack Frames, Local Allocation & Stack Overflow", 9, "Function prologue/epilogue, RSP/RBP frames, VLA dangers (C99/C11 optional), alloca hazards, deep recursion guard & red zone (128B System V ABI)"),
            m("3. Heap API: malloc, calloc, realloc & free Internals", 11, "brk/sbrk vs mmap thresholds (128KB glibc), calloc zero-page demand paging, realloc shrinking/in-place/move trap (assigning back directly leaks), zero-size malloc behavior"),
            m("4. Allocator Design: Free Lists, Bins & Coalescing", 11, "Boundary tags & chunk headers, implicit vs explicit vs segregated free lists, first/best/next fit, splitting & coalescing adjacent blocks, tcache/arenas in ptmalloc2"),
            m("5. Fragmentation, Memory Leaks & Heap Corruption", 10, "Internal vs external fragmentation, double free, heap buffer overflow corrupting chunk metadata, use-after-free, Valgrind Memcheck & AddressSanitizer basics"),
            m("6. Allocator Traps, Custom Pools & GATE Questions", 8, "sizeof(*p) vs sizeof(p), uninitialized heap reads, mismatched new[]/delete, placement new basics, amortized slab allocation for hot paths"),
        )
        4 -> listOf(
            m("1. Natural Alignment Rules & Struct Padding", 10, "Scalar alignment requirements, internal vs trailing padding, sizeof vs sum of members, field reordering to minimize cache footprint, offsetof macro"),
            m("2. Unions, Type Punning & Tagged Unions", 9, "Shared storage size & max alignment, active member rule (C vs C++ strict aliasing trap), memcpy bit-casting vs std::bit_cast, implementing safe discriminated unions"),
            m("3. Bitfields, Signedness & Implementation Details", 9, "Bit-width packing order, unnamed padding bits, zero-width alignment reset, why signed 1-bit fields hold 0/-1, portability risks across compilers & ABIs"),
            m("4. Endianness, Wire Formats & Packed Structs", 9, "Little-endian vs big-endian byte inspection, htonl/ntohl conversion, __attribute__((packed)) unaligned access cost & ARM bus-fault traps"),
            m("5. Flexible Array Members & Intrusive Structs", 10, "C99 flexible array members (data[]) vs struct hack, single-allocation header+payload pattern, Linux kernel container_of macro via offsetof arithmetic"),
            m("6. Struct Layout Puzzles & Interview Traps", 8, "Nested struct alignment propagation, empty struct size (0 in C extension vs 1 in C++), memcmp padding-byte garbage bug, ABI breakage on reordering"),
        )
        5 -> listOf(
            m("1. Standard C stdio Buffering & FILE* Internals", 9, "Fully/line/unbuffered modes (_IOFBF/_IOLBF/_IONBF), stdout TTY vs pipe buffering surprise, fflush(NULL) vs UB on input streams, setvbuf tuning"),
            m("2. Formatted & Binary File Operations", 10, "fopen modes (\"rb\"/\"wb\"/\"a+\"), fread/fwrite partial-count checks, fseek/ftell/fsetpos for >2GB files (fseeko), switching read/write requires seek or flush"),
            m("3. POSIX Low-Level File Descriptors & Syscalls", 10, "fd table vs open file description vs inode, open/read/write/lseek/close, short reads/writes & EINTR retry loops, pread/pwrite thread-safe positional I/O"),
            m("4. Error Handling: errno, perror & Robust Cleanup", 9, "Thread-local errno, why errno is valid only immediately after failure, strerror_r vs strerror, goto-cleanup idiom in C, checking close() return on NFS"),
            m("5. Text vs Binary Serialization & Endian Portability", 9, "CSV/JSON vs fixed binary records, newline translation (CRLF/LF), framing length prefixes, checksums (CRC32) & schema versioning for on-disk formats"),
            m("6. EOF Traps, Signals & fsync Durability", 8, "while (!feof(f)) classic off-by-one bug, fgetc returning int (EOF vs 0xFF), async-signal-safe functions, fsync/fdatasync vs OS page cache crash loss"),
        )
        6 -> listOf(
            m("1. C++ Class Internals, this Pointer & Access Control", 9, "Member layout identical to C struct, hidden this parameter, const member functions, mutable cache fields, static members & initialization order fiasco"),
            m("2. Constructors, Destructors & Initialization Order", 10, "Member initializer list vs body assignment, exact initialization order (base -> declaration order), delegating ctors, explicit preventing implicit conversions, reverse destruction"),
            m("3. RAII Idiom & Exception-Safe Resource Management", 10, "Binding files/locks/sockets/memory to object lifetime, stack unwinding during throw, noexcept destructors (std::terminate trap), scope guards & strong exception guarantee"),
            m("4. Rule of Three, Rule of Five & Rule of Zero", 11, "When default copy causes double-free/shallow copy, copy-and-swap idiom, self-assignment safety, noexcept move ctor/assign enabling vector reallocation optimization, defaulting/deleting"),
            m("5. Inheritance, Virtual Dispatch & vtable/vptr Layout", 11, "Single/multiple/virtual inheritance memory layout, vptr overhead per object, virtual destructor requirement for polymorphic delete, object slicing, devirtualization & final"),
            m("6. Lifetime Edge Cases & Interview Traps", 8, "Calling virtual functions in ctor/dtor (base version invoked!), default argument static binding on virtual calls, covariant return types, pure virtual function with body"),
        )
        7 -> listOf(
            m("1. Function & Class Templates & Deduction Rules", 9, "Type/non-type/template-template parameters, class template argument deduction (CTAD), implicit instantiation, header-only requirement & explicit instantiation"),
            m("2. Template Specialization, Overloading & Code Bloat", 10, "Full vs partial specialization (functions cannot partially specialize), SFINAE basics, C++20 concepts/requires replacing verbose enable_if, icf & binary bloat mitigation"),
            m("3. Value Categories: lvalue, prvalue, xvalue, glvalue", 10, "Taxonomy of identity and movability, temporary materialization, lifetime extension by const lvalue ref, decltype((x)) vs decltype(x) parenthesization trap"),
            m("4. Rvalue References & std::move Mechanics", 10, "T&& binding rules, why named rvalue reference is an lvalue, std::move as static_cast (moves nothing itself!), moved-from valid-but-unspecified state, NRVO/copy elision"),
            m("5. Forwarding References & Perfect Forwarding", 10, "Universal/forwarding reference (T&& in deduced context), reference collapsing rules (& + && -> &), std::forward preserving value category, emplace_back internals"),
            m("6. Variadic Templates, Fold Expressions & Traps", 8, "Parameter pack expansion, C++17 fold expressions, constexpr if compile-time branching, returning std::move(local) defeating NRVO antipattern"),
        )
        8 -> listOf(
            m("1. Ownership Semantics & Problems with Raw Pointers", 8, "Owning vs non-owning pointers, ambiguous delete responsibility, exception leaks, std::auto_ptr deprecation history, Core Guidelines ownership model"),
            m("2. std::unique_ptr Internals & Zero-Cost Abstraction", 10, "Move-only semantics, sizeof(unique_ptr) == sizeof(T*) with empty stateless deleter (EBO), unique_ptr<T[]>, custom deleters for FILE*/C handles, make_unique safety"),
            m("3. std::shared_ptr Control Block Architecture", 11, "Two-pointer layout (object ptr + control block ptr), atomic strong/weak reference counts, type-erased deleter, thread safety of ref-count vs pointed-to object"),
            m("4. make_shared vs direct new & Memory Tradeoffs", 10, "Single allocation coalescing object + control block for cache locality, exception safety before C++17, weak_ptr delaying deallocation of entire combined block"),
            m("5. std::weak_ptr, Reference Cycles & lock()", 10, "Breaking parent-child/observer cycles, expired() TOCTOU race vs atomic lock(), std::enable_shared_from_this pitfalls (cannot call in ctor)"),
            m("6. Smart Pointer Interview Traps & Best Practices", 8, "Passing unique_ptr by value vs ref, aliasing constructor, double control-block creation from same raw pointer UB, never storing shared_ptr when unique_ptr suffices"),
        )
        9 -> listOf(
            m("1. std::vector Growth, Capacity & Invalidation", 10, "3-pointer layout (begin/end/end_cap), 1.5x vs 2x growth factor & memory reuse math, amortized O(1) push_back, reserve vs resize, iterator invalidation, vector<bool> proxy trap"),
            m("2. std::deque, std::list & std::forward_list Internals", 10, "Segmented chunk array map of deque, pointer stability rules, doubly vs singly linked cache-miss penalty, splice O(1) node relinking, std::list::size() O(1) since C++11"),
            m("3. std::map & std::set Red-Black Tree Internals", 10, "Balanced BST node overhead (color/parent/left/right = 32B extra), guaranteed O(log n) worst case, lower_bound/upper_bound, heterogeneous lookup (C++14), iterator stability"),
            m("4. std::unordered_map Hashing & Bucket Chains", 11, "Separate chaining (node-based pointer stability vs flat_hash_map open addressing), load factor & rehashing invalidation, hash flooding DoS, custom hash/equality functors"),
            m("5. Container Adapters, std::string & SSO", 9, "stack/queue/priority_queue binary heap (make_heap/push_heap), Small String Optimization (15-22B inline buffer), std::string_view dangling hazards"),
            m("6. Iterator Categories & Algorithm Complexity Traps", 8, "Input/Forward/Bidirectional/RandomAccess/Contiguous iterators, std::sort (Introsort) vs std::stable_sort, erase-remove idiom vs std::erase_if, map::operator[] accidental insert"),
        )
        10 -> listOf(
            m("1. CPU Cache Hierarchy & Cache Line Geometry", 10, "L1i/L1d/L2/L3 latency pyramid (1ns -> 4ns -> 12ns -> 80ns DRAM), 64-byte cache lines, spatial vs temporal locality, row-major vs column-major matrix traversal benchmark"),
            m("2. Data-Oriented Design: AoS vs SoA Layouts", 10, "Array of Structs vs Struct of Arrays memory access patterns, SIMD lane packing, hot/cold field splitting, cache miss rate reduction in real game/DB engines"),
            m("3. False Sharing & Cache Coherence Ping-Pong", 11, "MESI Modified/Invalid state bouncing across cores, two independent atomics sharing a 64B line, alignas(hardware_destructive_interference_size) padding fixes"),
            m("4. Alignment, Over-Aligned Allocations & Prefetching", 9, "alignas/alignof, C++17 over-aligned operator new, hardware stride prefetcher vs software __builtin_prefetch, huge pages (2MB/1GB) reducing TLB misses"),
            m("5. Branch Prediction & Branchless Coding", 9, "Pipeline flush penalty (~15-20 cycles), sorted vs unsorted array loop speed, cmov/bitwise branchless selection, [[likely]]/[[unlikely]] hints"),
            m("6. Measuring Cache Behavior & Interview Traps", 8, "perf stat (cache-misses, L1-dcache-load-misses, branch-misses), cache-oblivious blocking/tiling for matrix multiply, why linked lists lose to vector even for mid-inserts"),
        )
        11 -> listOf(
            m("1. std::thread, std::jthread & Thread Lifecycle", 9, "Spawning threads, join vs detach (destructor std::terminate trap), passing args by std::ref, hardware_concurrency, C++20 jthread & cooperative stop_token"),
            m("2. Data Races, Mutexes & Deadlock-Free Locking", 10, "C++ memory model data race = UB, std::mutex/recursive_mutex/shared_mutex, lock_guard/unique_lock, std::scoped_lock avoiding lock-order inversion deadlocks"),
            m("3. Condition Variables, Futures & Barriers", 10, "wait() predicate loop handling spurious wakeups & lost wakeups, notify_one vs notify_all, std::promise/std::future/async deferred vs async policy, C++20 latch/barrier"),
            m("4. std::atomic & Lock-Free CAS Primitives", 10, "Lock-free vs wait-free definitions, is_lock_free(), load/store/exchange/fetch_add, compare_exchange_weak vs strong (LL/SC spurious failure), ABA problem with tagged pointers"),
            m("5. Memory Ordering & Happens-Before Semantics", 11, "Compiler & CPU instruction reordering, memory_order_relaxed, acquire/release synchronization pairs, acq_rel, seq_cst total order cost on x86 (TSO) vs ARM (weakly ordered)"),
            m("6. Thread-Safe Singleton, False Sharing & Traps", 8, "Magic statics (C++11 guaranteed thread-safe local static), double-checked locking broken without acquire-release, holding mutex while calling user callbacks"),
        )
        12 -> listOf(
            m("1. Understanding Undefined, Unspecified & Impl-Defined", 10, "Exact C/C++ standard distinctions, time-travel optimization (compiler deleting null check after dereference!), evaluation order bugs (i = i++ + ++i)"),
            m("2. Classic C/C++ UB Catalog & Memory Bugs", 10, "Signed integer overflow, shift >= width, strict aliasing violations, dangling references, uninitialized reads, out-of-bounds & iterator invalidation UB"),
            m("3. AddressSanitizer (ASan) & LeakSanitizer (LSan)", 10, "Shadow memory mapping (1:8 ratio), redzones around stack/heap/global objects, quarantine detecting use-after-free, compile flags (-fsanitize=address -fno-omit-frame-pointer)"),
            m("4. UBSan, ThreadSanitizer (TSan) & MSan", 9, "UBSan catching overflow/alignment/shift/vptr mismatch, TSan vector clock happens-before race detector, MSan tracking uninitialized bit provenance (Clang)"),
            m("5. GDB, Core Dumps & Reverse Debugging", 9, "ulimit -c unlimited, bt full/frame/info locals/watchpoints, conditional breakpoints, debugging optimized binaries (-O2 -g), rr deterministic replay intro"),
            m("6. Profiling with perf, Flamegraphs & Fuzzing", 8, "perf record/report sampling stacks, flamegraph width reading, libFuzzer coverage-guided fuzzing to crash edge-case parsers before production"),
        )
        13 -> listOf(
            m("1. GNU Make Rules, Variables & Dependency Graphs", 9, "Target/prerequisite/recipe DAG, phony targets (.PHONY), automatic vars (target/first-dep/all-deps), pattern rules (%.o: %.c), header auto-deps (-MMD -MP), parallel make -j"),
            m("2. Modern Target-Based CMake Fundamentals", 10, "Out-of-source builds, cmake_minimum_required/project/add_executable/add_library, target_include_directories/link_libraries, generator selection (Ninja vs Make)"),
            m("3. CMake Visibility: PRIVATE, PUBLIC & INTERFACE", 10, "Transitive usage requirements, header-only INTERFACE targets, ALIAS targets, FetchContent vs find_package & pkg-config, exporting Config.cmake"),
            m("4. Static (.a) vs Shared (.so/.dll) Libraries", 10, "ar rcs archives, symbol visibility (-fvisibility=hidden), soname/realname/linker-name versioning, ABI stability (Pimpl idiom), binary size vs deploy simplicity"),
            m("5. Runtime Library Resolution: RPATH, RUNPATH & LDD", 9, "ldd & readelf -d dynamic section, DT_RPATH vs DT_RUNPATH precedence, ORIGIN relative paths, LD_LIBRARY_PATH pitfalls, static linking glibc tradeoffs"),
            m("6. Cross-Compilation, Hardening Flags & Traps", 8, "CMake toolchain files, -Wall -Wextra -Wpedantic -Werror, stack protector (-fstack-protector-strong), _FORTIFY_SOURCE, RELRO & PIE security hardening"),
        )
        14 -> listOf(
            m("1. Project Architecture & Memory Budget Planning", 9, "Designing a high-throughput arena allocator + non-blocking TCP echo/KV reactor in C/C++, module boundaries, zero-heap hot-path invariant, CMake scaffolding"),
            m("2. Building the Bump/Arena Allocator Core", 11, "mmap/aligned_alloc backing slab, power-of-two pointer alignment math, overflow-checked bump allocation, savepoint/rewind markers, O(1) bulk reset & poisoning in debug mode"),
            m("3. Intrusive Free-List Pool for Fixed Objects", 10, "Zero-overhead freelist embedded inside unused connection slots, fixed-size block recycling, preventing use-after-free via generation indices/handles"),
            m("4. Lock-Free/Single-Producer Ring Buffer I/O", 10, "Power-of-two circular buffer with bitmask wrap, read/write framing without copying, scatter-gather readv/writev integration, backpressure watermarks"),
            m("5. Non-Blocking Reactor Event Loop Integration", 10, "epoll/kqueue multiplexing, connection state machine per FD, partial read/write buffering, idle timeout wheel, graceful SIGINT/SIGTERM drain"),
            m("6. Benchmarking, Sanitizers & Portfolio Polish", 8, "Measuring p50/p99 latency & alloc ops/sec vs malloc, clean ASan/UBSan/TSan runs under stress fuzzing, flamegraph optimization pass & README benchmark report"),
        )
        else -> null
    }

    private fun osModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. Role of OS, Resource Manager & Boot Sequence", 9, "OS as extended machine & resource allocator, BIOS/UEFI -> Bootloader (GRUB) -> Kernel decompress -> PID 1 (init/systemd), real vs protected/long mode"),
            m("2. Dual-Mode Operation, Privilege Rings & Traps", 10, "x86 Rings 0–3 vs ARM EL0–EL3, mode bit, privileged instructions (cli/hlt/lgdt), hardware interrupts vs software traps vs CPU exceptions"),
            m("3. System Call ABI, libc Wrappers & vDSO", 10, "syscall/sysenter vs legacy int 0x80, register convention (rax syscall num), kernel_entry & MSR_LSTAR, user-pointer validation (copy_from_user), vDSO zero-trap gettimeofday"),
            m("4. Kernel Architectures: Monolithic, Micro & Hybrid", 10, "Linux monolithic + loadable modules (LKM), microkernel IPC overhead (seL4/Minix/Mach), exokernel & unikernels, fault isolation vs latency tradeoffs"),
            m("5. Virtualization, Hypervisors & Trap-and-Emulate", 9, "Type-1 bare-metal vs Type-2 hosted hypervisors, Popek-Goldberg requirements, binary translation vs hardware VT-x/AMD-V (VMX root/non-root), paravirtualization (virtio)"),
            m("6. Syscall Tracing & GATE/Interview Traps", 8, "strace overhead, library call (printf) vs syscall (write), why mode switch != full context switch, Meltdown/KPTI page-table isolation rationale"),
        )
        2 -> listOf(
            m("1. Process Memory Layout & Process Control Block", 9, "Text/data/bss/heap/stack segments, Linux task_struct (PID, mm_struct, files_struct, cred, state, kernel stack), process vs program distinction"),
            m("2. Process State Transition Diagram & Queues", 9, "New/Ready/Running/Waiting(Blocked)/Terminated, suspended ready/blocked (medium-term scheduler), long/medium/short-term scheduler frequencies & degree of multiprogramming"),
            m("3. Context Switching & Kernel Dispatcher Cost", 10, "Saving/restoring general + FP regs, PC, SP, CR3 page-table switch, direct cost vs indirect cost (TLB & cache cold misses), ASID/PCID optimization"),
            m("4. fork(), vfork(), clone() & Copy-on-Write (CoW)", 11, "fork() return value in parent/child, CoW read-only PTE page-fault cloning, why stdio buffers duplicate on fork() without fflush, clone() flags unifying threads & containers"),
            m("5. execve() Family, wait()/waitpid(), Zombies & Orphans", 10, "exec replacing address space while preserving PID & non-CLOEXEC FDs, exit status reaping, zombie (<defunct>) table exhaustion, orphan reparenting to PID 1/subreaper"),
            m("6. IPC Mechanisms & Classic fork() Counting Puzzles", 9, "Anonymous/named pipes (FIFO), System V vs POSIX shared memory & message queues, Unix domain sockets, solving GATE n-fork() tree & printf output puzzles"),
        )
        3 -> listOf(
            m("1. Scheduling Metrics, Preemption & Dispatch Latency", 9, "Arrival/Burst/Completion/Turnaround/Waiting/Response time formulas, CPU utilization & throughput, preemptive vs non-preemptive scheduling, CPU vs I/O-bound bursts"),
            m("2. FCFS, SJF & Shortest Remaining Time First (SRTF)", 10, "Convoy effect in FCFS, proof of SJF minimizing average waiting time, exponential smoothing burst prediction (tau_n+1 = alpha*t_n + (1-alpha)*tau_n), starvation risk"),
            m("3. Round Robin (RR) & Time Quantum Tuning", 9, "Ready queue FIFO slicing, response time guarantee, quantum too small (context-switch thrashing) vs too large (degenerates to FCFS), 80% burst rule of thumb"),
            m("4. Priority Scheduling, Inversion & Aging", 9, "Static vs dynamic priority, Mars Pathfinder priority inversion scenario, priority inheritance vs priority ceiling protocols, aging preventing indefinite blocking"),
            m("5. MLQ, MLFQ & Lottery/Stride Scheduling", 10, "Multi-level queue strict partitions, MLFQ 5 classic feedback rules (demotion on quantum exhaust, periodic priority boost), proportional-share lottery randomness vs stride determinism"),
            m("6. Linux CFS/EEVDF & Gantt Chart GATE Practice", 9, "vruntime & red-black tree fairness in CFS, sched_latency/min_granularity, nice-to-weight mapping, EEVDF deadline fairness, tricky SRTF/RR tie-breaking problems"),
        )
        4 -> listOf(
            m("1. Threads vs Processes & TCB Architecture", 9, "Shared code/data/heap/open FDs/signal handlers vs private stack/registers/PC/TLS/errno, faster creation & switch benefits, fault blast radius tradeoff"),
            m("2. Multithreading Models: Many-to-One, 1:1, M:N", 10, "User-level green threads (fast switch, blocking syscall stalls all), kernel-level 1:1 (Linux NPTL, true SMP parallelism), M:N hybrid scheduler activations & Go GMP/Tokio comparison"),
            m("3. Amdahl's Law, Multicore Scaling & Affinity", 9, "Serial fraction cap on speedup, cache-friendly CPU affinity/pinning (sched_setaffinity), NUMA local vs remote memory latency, symmetric vs asymmetric multiprocessing"),
            m("4. POSIX pthreads API & Thread Pools", 10, "pthread_create/join/detach/attr, work queue + fixed worker pool sizing (CPU-bound = cores, I/O-bound scaling), graceful shutdown poison-pill pattern"),
            m("5. Thread Cancellation, TLS & fork() + Threads Hazard", 9, "Deferred cancellation points vs async danger, __thread/thread_local TLS via FS/GS base register, pthread_atfork & why calling non-async-signal-safe functions after fork() deadlocks"),
            m("6. Signal Delivery in Multithreaded Processes & Traps", 8, "Process-wide dispositions vs per-thread signal masks, dedicated sigwait thread pattern, kernel threads (kthreadd) vs user threads, GATE sharing matrix questions"),
        )
        5 -> listOf(
            m("1. Race Conditions & Critical Section Requirements", 9, "Lost update interleaving trace, 3 mandatory conditions (Mutual Exclusion, Progress, Bounded Waiting), why disabling interrupts fails on multicore SMP"),
            m("2. Software Solutions: Dekker's, Peterson's & Bakery", 10, "Peterson's flag[] + turn trace proving all 3 criteria, why Peterson's breaks on modern OoO CPUs without memory barriers, Lamport's Bakery ticket algorithm for N processes"),
            m("3. Hardware Atomic Instructions: TAS, CAS & LL/SC", 10, "Test-and-Set, Swap, Compare-and-Swap (cmpxchg), Load-Linked/Store-Conditional, fetch-and-add ticket locks solving starvation/fairness, cache-line bouncing in spinlocks"),
            m("4. Spinlocks, Mutexes & Futex (Fast User-Space Mutex)", 10, "Busy-wait vs sleep-wait cost crossover (2x context switch), adaptive spin-then-sleep mutexes, Linux futex zero-syscall uncontended fast path & kernel wait queue contention path"),
            m("5. Semaphores: Binary vs Counting & Spin/Block Impl", 10, "Dijkstra's wait(P)/signal(V) atomicity, FIFO wait queue eliminating busy waiting, negative semaphore count meaning (blocked count), deadlock/starvation misuse bugs"),
            m("6. Monitors, Condition Variables & Mesa vs Hoare", 9, "Encapsulated state + lock + CV queues, Mesa semantics requiring while loop re-check vs Hoare immediate handoff, GATE semaphore counting & interleaving puzzles"),
        )
        6 -> listOf(
            m("1. Bounded-Buffer (Producer-Consumer) Deep Dive", 10, "empty=N, full=0, mutex=1 semaphores, why reversing wait(mutex) and wait(empty) causes guaranteed deadlock, lock-free single-producer ring buffer contrast"),
            m("2. Readers-Writers: Reader vs Writer Preference", 10, "First RW problem (readers-preference starving writers), second RW (writer-preference starving readers), third fair queue RW solution, Linux rwlock & RCU overview"),
            m("3. Dining Philosophers: Deadlock & Asymmetric Fixes", 10, "Circular wait proof, 3 classic fixes (at most N-1 seated via room semaphore, odd/even asymmetric fork order, atomic pick-both-forks monitor), starvation analysis"),
            m("4. Sleeping Barber & Cigarette Smokers Problems", 9, "Coordinating bounded waiting chairs with barber/customer semaphores, Cigarette Smokers agent-wakeup non-triviality demonstrating semaphore composition limits"),
            m("5. Classic Process Precedence Graph Synchronization", 10, "Encoding arbitrary DAG execution constraints (S1 -> S2, S3 -> S4) using zero-initialized signaling semaphores, minimal semaphore count reductions for GATE"),
            m("6. Debugging Sync Bugs & Interview Variations", 8, "H2O molecule barrier problem, FizzBuzz multithreaded, Dining Savages, detecting lost wakeups & priority inversion under real workloads"),
        )
        7 -> listOf(
            m("1. Deadlock vs Starvation & Coffman's 4 Conditions", 9, "Mutual Exclusion, Hold & Wait, No Preemption, Circular Wait — all 4 necessary simultaneously; livelock vs deadlock vs starvation examples"),
            m("2. Resource Allocation Graph (RAG) & Knot Analysis", 10, "Single-instance (cycle == deadlock) vs multi-instance (cycle necessary, NOT sufficient), matrix representation, wait-for graph reduction & edge direction conventions"),
            m("3. Deadlock Prevention: Breaking Each Condition", 9, "Spooling/virtualizing resources, all-or-nothing request, preemption/rollback (DB MVCC), strict global lock ordering breaking circular wait — cost of each"),
            m("4. Deadlock Avoidance & Banker's Algorithm Trace", 11, "Allocation/Max/Need/Available matrices, Safety Algorithm O(m*n^2) trace, Resource-Request validation (Request <= Need and <= Available -> tentative grant -> safety check), safe vs unsafe != deadlock"),
            m("5. Deadlock Detection, Recovery & Ostrich Algorithm", 9, "Periodic detection overhead, process termination order vs checkpoint rollback, victim selection minimizing starvation, why Linux/Windows use Ostrich approach for user locks"),
            m("6. Resource-Counting & GATE Numerical Mastery", 8, "Minimum resources preventing deadlock formula: R >= sum(Max_i - 1) + 1, multiple resource type edge cases, proof by pigeonhole principle"),
        )
        8 -> listOf(
            m("1. Address Binding, Logical vs Physical Addresses", 9, "Compile-time, load-time, and execution-time binding, MMU hardware translation, base (relocation) & limit registers, dynamic loading vs dynamic linking"),
            m("2. Fixed & Variable Partitioning Allocation Schemes", 9, "MVT vs MFT, internal fragmentation (fixed) vs external fragmentation (variable), 50-percent rule, memory compaction cost & requirement for execution-time binding"),
            m("3. Placement Strategies: First, Best, Worst & Next Fit", 10, "Tracing hole allocations across sequences, Best Fit tiny-unusable-slivers paradox, First Fit speed vs fragmentation, Buddy Allocator (Linux kernel power-of-2 splitting/coalescing)"),
            m("4. Segmentation Hardware & Protection Model", 10, "User-view logical segments (code/stack/heap/lib), Segment Table (base, limit, R/W/X bits), offset < limit trap check, sharing code segments cleanly"),
            m("5. Segmentation with Paging & Intel x86 History", 9, "Combining logical sharing with fixed-size frames to eliminate external fragmentation, x86 legacy GDT/LDT selectors & flat mode transition on x86-64"),
            m("6. Fragmentation Math & GATE Practice Traps", 8, "Swapping overhead math, comparing base+limit vs segment table extra memory access, computing max external fragmentation holes"),
        )
        9 -> listOf(
            m("1. Pure Paging Concepts, Pages & Frame Allocation", 9, "Eliminating external fragmentation, average internal fragmentation (page_size/2 per process), logical address split (p | d), free-frame list & zeroing"),
            m("2. Page Table Entry (PTE) Layout & Protection Bits", 10, "PFN, Present/Valid, Read/Write, User/Supervisor, Dirty (Modified), Accessed (Reference), NX (No-Execute), Global bit, CoW software bits"),
            m("3. TLB Architecture & Effective Memory Access Time", 11, "Associative fast lookup, parallel vs sequential TLB+RAM check, EMAT = h*(t+m) + (1-h)*(t+2m), ASID/PCID avoiding TLB flush on context switch, TLB reach"),
            m("4. Multi-Level (Hierarchical) Page Tables", 11, "Why flat 48-bit page tables explode (512GB!), x86-64 4-level (PML4/PDPT/PD/PT) & 5-level paging math, sparse address space savings, 4-memory-access TLB miss penalty"),
            m("5. Hashed, Inverted Page Tables & Huge Pages", 9, "One entry per physical frame (O(RAM) not O(VA*processes)), collision chains, 2MB/1GB huge pages boosting TLB reach for DBs/VMs (Transparent Huge Pages tradeoffs)"),
            m("6. Paging Numerical Drills & GATE Traps", 8, "Calculating optimal page size minimizing (table size + internal frag): sqrt(2*s*e), bit-width slicing, 2-level vs 3-level overhead & EMAT multi-level formulas"),
        )
        10 -> listOf(
            m("1. Demand Paging & Page Fault Handling Steps", 10, "Lazy allocation & exec mapping, 6-step hardware/OS page fault trap, minor (soft, already in RAM/cache) vs major (disk read) fault, restarting faulting instructions"),
            m("2. Copy-on-Write, Memory-Mapped Files (mmap) & Swap", 9, "Anonymous vs file-backed pages, mmap zero-copy IPC & page cache sharing, swap partitions vs zram/zswap compressed swap, OOM killer scoring"),
            m("3. Optimal, FIFO & Belady's Anomaly", 10, "Bélády's MIN oracle algorithm, FIFO queue trace, classic 1-2-3-4-1-2-5-1-2-3-4-5 anomaly increasing faults from 3 to 4 frames, stack property theorem explaining immunity"),
            m("4. LRU, MRU, LFU & Approximation Algorithms", 11, "True LRU (stack/counters cost), MRU beating LRU on cyclic scans, Second-Chance/Clock algorithm (R-bit circular hand), Enhanced Clock (R,M bits), Aging 8-bit shift register"),
            m("5. Frame Allocation, Working Set & Thrashing", 10, "Equal vs proportional allocation, local vs global replacement, Denning's Working Set (Delta window), thrashing CPU utilization collapse, Page-Fault Frequency (PFF) control"),
            m("6. Effective Access Time with Page Faults & GATE", 8, "EAT = (1-p)*ma + p*page_fault_service_time, showing why p must stay < 10^-6, fault-count traces comparing FIFO/LRU/Optimal/Clock"),
        )
        11 -> listOf(
            m("1. HDD Geometry, Seek/Rotational Latency & Math", 9, "Platters, tracks, cylinders, sectors, seek time + avg rotational delay (0.5/RPM) + transfer time, LBA mapping & Zoned Bit Recording"),
            m("2. Disk Scheduling: FCFS, SSTF, SCAN & C-SCAN", 10, "Total head movement traces, SSTF starvation, Elevator SCAN vs C-SCAN uniform wait time, LOOK/C-LOOK stopping at last request, direction reversal traps"),
            m("3. SSD Internals: NAND Flash, FTL & TRIM", 10, "Pages (4-16KB) vs erase blocks (MB), read-modify-write & write amplification, Flash Translation Layer (FTL), wear leveling, garbage collection, TRIM/discard command"),
            m("4. NVMe Protocol vs Legacy SATA/AHCI", 9, "AHCI single 32-depth queue vs NVMe 64K submission/completion queues over PCIe, MSI-X per-core interrupt steering, io_uring async Linux block I/O"),
            m("5. RAID Levels: 0, 1, 5, 6, 10 & Parity Math", 11, "Striping, mirroring, XOR parity recovery, RAID-5 write penalty (4 I/O RMW), RAID-6 dual P/Q parity, RAID-10 rebuild speed vs RAID-5 URE risk during rebuild"),
            m("6. Disk Reliability, MTBF & GATE Numericals", 8, "Mean Time To Failure vs rebuild window, calculating usable capacity & max fault tolerance across RAID configs, tricky C-SCAN jump distance convention"),
        )
        12 -> listOf(
            m("1. File Abstraction, Metadata & Open File Tables", 9, "Per-process FD table -> system-wide Open File Table (offset, flags, refcount) -> in-memory Inode table; dup()/dup2()/fork() offset sharing mechanics"),
            m("2. Virtual File System (VFS) & Linux Object Model", 10, "Superblock, Inode, Dentry (directory cache), File objects & ops function pointer tables enabling ext4/XFS/procfs/tmpfs uniformity"),
            m("3. Allocation Methods & Unix Inode Block Mapping", 11, "Contiguous, linked, FAT table, indexed, Unix classic 12 direct + single/double/triple indirect max file size formula, ext4 extent trees replacing indirect blocks"),
            m("4. Directories, Hard Links vs Soft (Symbolic) Links", 9, "Directory mapping name->inode, hard link link-count & same-FS limit, symlink inode storing target path (dangling risk), unlinking an open file while still readable"),
            m("5. Crash Consistency: Journaling, CoW & fsck", 10, "Writeback vs Ordered vs Data journaling in ext4, WAL commit block & replay, Copy-on-Write B-trees (ZFS/Btrfs) eliminating fsck, soft updates & write barriers"),
            m("6. Inode Math, Free-Space Management & GATE", 8, "Max file size from block size & pointer width, bitmaps vs free-block linked lists, inode exhaustion (df -i) with millions of tiny files"),
        )
        13 -> listOf(
            m("1. I/O Hardware: Controllers, Registers & Ports", 9, "Control/status/data registers, memory-mapped I/O (MMIO) vs port-mapped I/O (in/out), PCIe BARs, synchronous vs asynchronous & blocking vs non-blocking I/O"),
            m("2. Polling, Interrupt-Driven I/O & Vectored IRQs", 10, "Busy-wait cost for slow devices, interrupt controller (APIC/GIC), masking vs NMI, vectored dispatch & interrupt coalescing (NAPI) preventing livelock at 10Gbps+"),
            m("3. Linux Top-Half / Bottom-Half Interrupt Handling", 9, "Hard IRQ minimal ack + scheduling deferred work, softirqs, tasklets, workqueues (sleepable process context), threaded IRQs & real-time latency"),
            m("4. DMA Internals, Cycle Stealing & Cache Coherence", 10, "Burst vs cycle-stealing vs transparent DMA, scatter-gather descriptors, CPU vs DMA cache bounce buffers, IOMMU protection against rogue PCIe DMA writes"),
            m("5. Kernel I/O Subsystem: Buffering, Caching & Spooling", 9, "Single/double/circular buffering, OS page cache vs O_DIRECT bypass (databases), read-ahead heuristics, spooling for exclusive non-shareable devices"),
            m("6. Device Drivers, Character vs Block & Zero-Copy", 8, "char/block/net device classes, ioctl control plane, sendfile()/splice() zero-copy network serving avoiding user-space bounce copies, DMA cycle-stealing math"),
        )
        14 -> listOf(
            m("1. Containers vs VMs: Kernel-Level Isolation Model", 9, "Shared host kernel vs hypervisor guest kernel, image layers, startup latency (ms vs s), attack surface tradeoffs & Firecracker microVMs"),
            m("2. Linux Namespaces Deep Dive (PID/NET/MNT/USER)", 10, "PID 1 inside namespace, mount isolation & pivot_root, veth pairs + bridge + iptables in NET ns, UTS/IPC/CGROUP, unprivileged USER ns root mapping"),
            m("3. cgroups v2 Resource Control & Throttling", 10, "Unified single hierarchy vs v1 chaos, cpu.max CFS quota/period throttling, memory.max/high & PSI (Pressure Stall Information), io.max, pids.max fork-bomb defense"),
            m("4. OverlayFS & Container Image Layer Internals", 9, "lowerdir/upperdir/workdir/merged union mounts, Copy-up penalty on first write to large file, whiteout files for deletions, hard-linked image deduplication"),
            m("5. Seccomp-BPF, Capabilities & LSM Security", 9, "Dropping POSIX capabilities (CAP_NET_BIND_SERVICE vs CAP_SYS_ADMIN), seccomp syscall allowlists, AppArmor/SELinux mandatory access control"),
            m("6. eBPF Architecture, Verifier & Observability", 9, "Hook points (kprobe/tracepoint/XDP/tc), in-kernel bytecode verifier guaranteeing termination & memory safety, JIT compilation, BPF maps, Cilium/bpftrace use cases"),
        )
        else -> null
    }

    private fun cnModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. Network Topologies, Switching & Service Models", 8, "Point-to-point vs broadcast, star/mesh/tree reliability math, LAN/MAN/WAN, circuit vs datagram vs virtual-circuit packet switching, connection-oriented vs connectionless"),
            m("2. OSI 7-Layer Model Responsibilities & Boundaries", 10, "Physical through Application duties, why Presentation & Session rarely exist separately in practice, peer-to-peer virtual communication vs vertical service interfaces"),
            m("3. TCP/IP Stack, PDU Naming & Header Encapsulation", 10, "Data -> Segment/Datagram -> Packet -> Frame -> Bits, header/trailer overhead efficiency, reverse decapsulation across routers (L3) vs switches (L2) vs repeaters (L1)"),
            m("4. Delay Components & Bandwidth-Delay Product (BDP)", 10, "Processing, queuing (traffic intensity a = L*a/R), transmission (L/R), propagation (d/s), end-to-end store-and-forward math, pipe capacity BDP = Bandwidth * RTT"),
            m("5. Throughput, Bottleneck Links & Statistical Muxing", 9, "min(R_1, R_2, ..) bottleneck path throughput, bursty traffic sharing vs reserved circuit slots, pipelined packet latency vs unpipelined"),
            m("6. Layering Traps & GATE Numerical Drills", 9, "Which devices see which headers, router re-encapsulating L2 MAC while keeping L3 IP unchanged, efficiency calculation with multi-layer headers"),
        )
        2 -> listOf(
            m("1. Signals, Attenuation, Noise & Baud vs Bit Rate", 9, "Analog vs digital waveforms, Fourier bandwidth, signal-to-noise ratio (SNR in dB = 10*log10(S/N)), symbol/baud rate vs bit rate (bits/sec = baud * log2(L))"),
            m("2. Nyquist Theorem & Shannon-Hartley Capacity", 10, "Noiseless Nyquist max = 2*B*log2(L), noisy Shannon C = B*log2(1 + S/N), combining both to solve maximum allowable modulation levels L, dB conversion traps"),
            m("3. Line Coding: NRZ, Manchester, Diff-Manchester, 4B5B", 10, "DC component & baseline wander, clock recovery/self-synchronization, Manchester 2x baud overhead, 4B5B/8B10B run-length encoding for Gigabit Ethernet"),
            m("4. Digital Modulation & Multiplexing (FDM/TDM/WDM/CDM)", 9, "ASK/FSK/PSK/QAM constellation capacity, synchronous vs statistical TDM, optical WDM DWDM fiber channels, orthogonal CDMA Walsh codes"),
            m("5. Guided & Unguided Transmission Media", 9, "Cat5e/Cat6 twisted pair crosstalk, coaxial, single-mode vs multi-mode optical fiber total internal reflection, radio/microwave/satellite propagation delay"),
            m("6. Switching Delay & Physical Layer GATE Math", 8, "Circuit setup + transfer + teardown vs packet store-and-forward pipelining across K hops, dB SNR multiplication traps, baud rate puzzles"),
        )
        3 -> listOf(
            m("1. Framing: Character Count, Byte & Bit Stuffing", 9, "Framing boundary detection, character count corruption hazard, HDLC/PPP byte escaping (ESC/FLAG), bit stuffing (insert 0 after five 1s) & worst-case overhead"),
            m("2. Error Detection: Parity, 2D Parity & Checksum", 9, "Hamming distance d_min definitions: detect (d-1) errors, correct floor((d-1)/2) errors, Internet one's-complement checksum limitations on swapped blocks"),
            m("3. CRC Polynomial Division & Burst Error Proof", 11, "Modulo-2 XOR division, generator polynomial G(x) degree r, appending r zeros, guaranteed detection properties (single/double/odd errors, bursts <= r), CRC-32 Ethernet"),
            m("4. Hamming Codes & Single-Error Correction", 10, "Redundancy inequality 2^r >= m + r + 1, parity bit placement at powers of 2, syndrome bit decoding locating flipped index, SECDED extended Hamming"),
            m("5. Flow Control & ARQ: Stop-and-Wait, GBN & SR", 11, "Utilization U = 1/(1+2a) where a = T_p/T_t, Go-Back-N cumulative ACK (sender window 2^k - 1, receiver 1), Selective Repeat (2^(k-1) each) preventing wraparound ambiguity"),
            m("6. Sliding Window Efficiency & GATE Numericals", 8, "Minimum sequence number bits k for full link utilization, throughput under packet loss probability p, piggybacking & ACK timer selection"),
        )
        4 -> listOf(
            m("1. Random Access: Pure ALOHA & Slotted ALOHA", 9, "Vulnerable time 2*T_fr vs T_fr, Poisson derivation of S = G*e^(-2G) (18.4% max) and G*e^(-G) (36.8% max), backoff stability issues"),
            m("2. CSMA, 1/p/Non-Persistent & CSMA/CD", 11, "Why collision detection requires L >= 2*T_p*B (minimum Ethernet frame 64B = 512 bits!), jam signal, binary exponential backoff (k <= 10, drop at 16), capture effect"),
            m("3. Ethernet (IEEE 802.3) Frame & PHY Evolution", 9, "Preamble/SFD, Dst/Src MAC (OUI/NIC), EtherType vs Length, 46–1500B payload, CRC-32 FCS, 10Mbps half-duplex to 100/400GbE full-duplex switching (no collisions!)"),
            m("4. Learning Switches, Bridges & CAM Tables", 10, "Self-learning source MAC, flood unknown unicast/broadcast/multicast, collision vs broadcast domain separation (Hub vs Switch vs Router), store-and-forward vs cut-through"),
            m("5. Spanning Tree Protocol (STP/RSTP) & Loop Defense", 9, "Why L2 loops cause broadcast storms & MAC thrashing, Root Bridge election (Bridge ID), Root/Designated/Blocked ports, RSTP faster convergence"),
            m("6. VLANs (802.1Q Trunking) & CSMA/CD GATE Traps", 8, "4-byte 802.1Q VLAN tag (12-bit VID = 4094 VLANs), access vs trunk ports, inter-VLAN routing (router-on-a-stick/L3 switch), solving min frame size & backoff prob"),
        )
        5 -> listOf(
            m("1. IPv4 Header Format, TTL & Fragmentation", 10, "Version/IHL/ToS/TotalLen/ID/DF/MF/FragOffset(8B units!)/TTL/Protocol/HeaderChecksum/Src/Dst, MTU splitting math, why IPv4 checksum excludes payload & drops every hop"),
            m("2. Classful History, Subnetting & VLSM Math", 10, "Class A/B/C/D/E boundaries, network/broadcast/usable host count (2^h - 2), subnet mask & bitwise ANDing, Variable Length Subnet Mask allocation without overlap"),
            m("3. CIDR Supernetting & Longest Prefix Match", 10, "Aggregating contiguous prefixes (exact power-of-2 alignment rule), routing table shrinkage, LPM hardware TCAM lookup overriding shorter overlapping prefixes"),
            m("4. ARP, RARP, ICMP & Private Addressing", 9, "ARP Request broadcast / Reply unicast, ARP cache poisoning risk, Gratuitous ARP for IP conflict, RFC 1918 private blocks (10/8, 172.16/12, 192.168/16), ICMP error types"),
            m("5. NAT, PAT/NAPT & Symmetric NAT Traversal", 9, "IP:Port tuple mapping table, hairpinning & inbound connection problem, STUN/TURN/ICE hole punching for WebRTC/P2P, Carrier-Grade NAT (CGNAT)"),
            m("6. IPv6 Header, SLAAC & Fragmentation Shifts", 8, "Fixed 40B header, no header checksum/intermediate fragmentation, 128-bit hex compression rules, Neighbor Discovery (NDP) replacing ARP, dual-stack & tunneling transition"),
        )
        6 -> listOf(
            m("1. Control Plane vs Data Plane & Forwarding Tables", 9, "Router architecture (input ports, crossbar/bus fabric, output queuing), RIB vs FIB, static vs dynamic routing, Autonomous Systems (AS) hierarchy"),
            m("2. Distance Vector (Bellman-Ford) & Count-to-Infinity", 10, "D_x(y) = min_v {c(x,v) + D_v(y)}, link-cost decrease fast vs increase slow convergence, two-node/three-node bouncing loops, Split Horizon & Poison Reverse limits"),
            m("3. RIP v2 Internals & Convergence Bounds", 8, "Hop count metric (max 15, 16=infinity), UDP port 520, 30s periodic broadcasts, triggered updates, hold-down timers & small-network suitability"),
            m("4. Link-State Routing, Dijkstra & OSPF Areas", 11, "Flooding LSAs to build identical topology graph, Dijkstra SPF O(E log V), OSPF Areas (Backbone Area 0, ABR/ASBR), DR/BDR on broadcast LANs, hello/dead intervals"),
            m("5. Inter-AS Routing: BGP Path Vector & Policy", 11, "eBGP vs iBGP (TCP port 179), AS-PATH loop prevention, Gao-Rexford business relationships (valley-free routing), BGP attribute decision tie-breaker (LOCAL_PREF, AS_PATH, MED, hot-potato)"),
            m("6. Multicast, Anycast & Routing GATE Drills", 8, "IGMP/PIM overview, Reverse Path Forwarding (RPF), BGP Anycast for CDNs/DNS root, tracing poisoned Bellman-Ford & OSPF LSA floods"),
        )
        7 -> listOf(
            m("1. Multiplexing, Demultiplexing & Socket Tuples", 9, "UDP 2-tuple (dst IP, dst port) vs TCP 4-tuple (src IP/port, dst IP/port), ephemeral ports, well-known ports, byte-stream vs message-boundary abstraction"),
            m("2. UDP Header, Checksum & When to Choose UDP", 8, "8-byte fixed header, optional IPv4 pseudo-header checksum (mandatory in IPv6), zero-handshake low latency for DNS/QUIC/VoIP/gaming, reliability pushed to app layer"),
            m("3. TCP Header Anatomy, Seq/Ack & Flags", 10, "20B base + 40B options (MSS, SACK, Window Scale, Timestamps), byte-level sequence numbers, cumulative ACK = next expected byte, SYN/ACK/FIN/RST/PSH/URG bits"),
            m("4. TCP 3-Way Handshake & SYN Flood Defense", 10, "ISN randomization preventing spoofing/old-dup overlap, SYN/SYN-ACK/ACK state transitions, simultaneous open edge case, half-open backlog queue & stateless SYN cookies"),
            m("5. Connection Teardown: 4-Way FIN & TIME_WAIT", 10, "Half-close semantics (FIN closes one direction), why client enters TIME_WAIT for 2*MSL (reliable final ACK + drain stale packets), RST abort & port exhaustion"),
            m("6. TCP State Machine, Keepalive & GATE Puzzles", 9, "Full diagram (LISTEN/SYN_SENT/SYN_RCVD/ESTABLISHED/FIN_WAIT_1/2/CLOSE_WAIT/LAST_ACK/TIME_WAIT), debugging leaked CLOSE_WAIT sockets, wraparound time (PAWS) math"),
        )
        8 -> listOf(
            m("1. Flow Control: Advertised Window (rwnd) & Scale", 9, "Receiver buffer protection, zero-window probe timer preventing deadlock, RFC 7323 Window Scale option extending 16-bit 64KB cap to 1GB for high-BDP links"),
            m("2. Nagle's Algorithm, Delayed ACK & Silly Window", 9, "Tinygram overhead, Nagle batching vs 40–200ms Delayed ACK stall trap (TCP_NODELAY fix), Clark's/David's receiver/sender silly window syndrome prevention"),
            m("3. Congestion Control Core: Slow Start & AIMD", 10, "cwnd vs rwnd effective send window = min(cwnd, rwnd), Slow Start exponential (+1 MSS per ACK -> 2x per RTT), ssthresh crossover, Congestion Avoidance additive increase (+1 MSS/RTT)"),
            m("4. TCP Tahoe vs Reno vs NewReno & Fast Recovery", 11, "3 duplicate ACKs vs RTO timeout severity, Fast Retransmit without waiting for RTO, Tahoe drops to 1 MSS vs Reno halving (cwnd = ssthresh = cwnd/2), SACK fixing multi-loss recovery"),
            m("5. Modern Congestion Control: CUBIC & Google BBR", 10, "Why Reno fails on high-BDP 10Gbps fiber, Linux default CUBIC cubic growth function of time since loss, BBR bottleneck bandwidth & min-RTT pacing avoiding bufferbloat"),
            m("6. ECN, Fairness & Congestion Control GATE Math", 9, "Explicit Congestion Notification (CE/ECE/CWR bits) before drops, RED active queue management, AIMD sawtooth fairness convergence, computing cwnd after N RTTs"),
        )
        9 -> listOf(
            m("1. DNS Hierarchy, Zones & Resolution Modes", 10, "Root (13 logical anycast) -> TLD -> Authoritative nameservers, recursive stub-to-resolver vs iterative queries, glue records breaking circular NS delegation, negative caching"),
            m("2. DNS Records, TTL, Edns0 & DNSSEC Intro", 9, "A/AAAA/CNAME/MX/NS/TXT/PTR/SRV records, CNAME apex limitation, TTL trade-off (migration agility vs latency), UDP 512B cap & TCP fallback/EDNS0, DNSSEC signature chain"),
            m("3. DHCP DORA Lease Lifecycle & Relay Agents", 9, "Discover/Offer/Request/Ack broadcast on UDP 67/68, lease renewal at T1 (50%) & T2 (87.5%), IP conflict check, DHCP relay agent crossing L3 broadcast boundary"),
            m("4. Email Architecture: SMTP, IMAP & POP3", 9, "Push (SMTP port 25/587) vs pull (IMAP 143/993 sync vs POP3 110/995), MIME attachments, MX priority lookup, SPF/DKIM/DMARC anti-spoofing defenses"),
            m("5. FTP Active vs Passive Mode & NAT Breakage", 9, "Out-of-band control (21) vs data (20) connections, why Active mode breaks behind client NAT/firewalls, Passive (PASV) server-assigned high port, SFTP/FTPS distinction"),
            m("6. Persistent vs Non-Persistent HTTP & App Traps", 10, "RTT math for base HTML + N referenced objects (2*RTT non-persistent vs 1*RTT persistent/pipelined), parallel TCP connections, stateless vs cookie/session mapping"),
        )
        10 -> listOf(
            m("1. HTTP/1.1 Semantics, Headers & Caching Model", 9, "Safe/idempotent methods (GET/PUT/DELETE vs POST), status classes (1xx–5xx), Keep-Alive & head-of-line blocking, Cache-Control/ETag/304 conditional requests, chunked transfer"),
            m("2. HTTP/2 Binary Framing & Stream Multiplexing", 11, "Single TCP connection per origin, frames/messages/streams, prioritization & server push deprecation, HPACK header compression eliminating redundant Cookie/User-Agent bloat"),
            m("3. The TCP Head-of-Line Blocking Bottleneck", 9, "One dropped TCP packet stalls ALL multiplexed HTTP/2 streams at the OS kernel socket buffer despite independent app streams — motivation for UDP transport"),
            m("4. QUIC Transport Protocol Over UDP Internals", 11, "User-space transport evolution avoiding middlebox ossification, independent stream delivery, integrated TLS 1.3 (1-RTT/0-RTT), Connection ID enabling seamless Wi-Fi->5G migration"),
            m("5. HTTP/3, QPACK & Real-World Deployment", 9, "QPACK replacing HPACK for out-of-order stream safety, UDP throttling/firewall fallback (Alt-Svc header), BBR + QUIC performance gains on lossy mobile links"),
            m("6. REST, gRPC, WebSockets & SSE Comparison", 9, "Long-polling vs SSE one-way push vs WebSocket full-duplex upgrade, gRPC Protobuf over HTTP/2 bidirectional streaming, CORS preflight OPTIONS mechanics"),
        )
        11 -> listOf(
            m("1. Security Goals & Symmetric vs Asymmetric Crypto", 9, "CIA triad + authenticity/non-repudiation, AES-GCM authenticated encryption (AEAD), RSA/ECC key exchange cost vs bulk symmetric throughput, cryptographic hashes (SHA-256) & HMAC"),
            m("2. Diffie-Hellman, ECDHE & Forward Secrecy", 10, "Discrete log/elliptic curve key agreement over insecure wire, MITM vulnerability without authentication, ephemeral ECDHE giving Perfect Forward Secrecy if server key leaks later"),
            m("3. PKI, X.509 Certificates & Trust Chains", 9, "Root CA -> Intermediate CA -> Leaf cert signature chain, Subject Alternative Name (SAN), OS/browser trust store, CRL vs OCSP stapling revocation, Certificate Transparency"),
            m("4. TLS 1.3 Handshake vs TLS 1.2 Latency", 11, "TLS 1.2 2-RTT + legacy weak ciphers removed (RSA key transport, CBC, RC4, SHA-1); TLS 1.3 1-RTT full handshake with KeyShare guess, encrypted certs, 0-RTT replay risk"),
            m("5. Firewalls, Packet Filtering, IDS/IPS & VPNs", 9, "Stateless ACL vs stateful connection-tracking vs L7 WAF, IDS alert vs inline IPS block, IPsec tunnel/transport vs WireGuard modern minimal-surface VPN"),
            m("6. Common Network Attacks & Mitigations", 8, "SYN flood, DNS cache poisoning, BGP hijacking (RPKI), ARP spoofing, CSRF/MITM/downgrade attacks, why HTTPS protects confidentiality & integrity but not full URL destination IP (ECH)"),
        )
        12 -> listOf(
            m("1. Berkeley Sockets Lifecycle (TCP & UDP)", 9, "socket()/bind()/listen()/accept()/connect()/send()/recv()/close(), backlog queue (SYN vs accept queue), SO_REUSEADDR & SO_REUSEPORT load-balancing"),
            m("2. Blocking, Non-Blocking & I/O Models", 9, "5 Unix I/O models (blocking, non-blocking poll, I/O multiplexing, signal-driven, async io_uring), EAGAIN/EWOULDBLOCK handling, partial TCP stream framing (length prefix)"),
            m("3. Scaling Servers: Fork/Thread-per-Conn & C10K", 9, "Memory per thread stack, context-switch overhead at 10K+ idle sockets, thread pools vs event-driven reactor architecture (Nginx/Redis/Netty)"),
            m("4. select() vs poll() vs epoll()/kqueue()", 11, "select FD_SETSIZE=1024 & O(n) kernel copy/scan, poll array scan cost, epoll RB-tree interest list + O(1) ready-list wakeup, edge-triggered (EPOLLET) vs level-triggered draining rules"),
            m("5. Zero-Copy Networking & Kernel Bypass", 10, "sendfile(), splice(), MSG_ZEROCOPY avoiding kernel->user->kernel copies, SO_RCVBUF/SO_SNDBUF tuning, DPDK & XDP line-rate packet processing overview"),
            m("6. Socket Pitfalls & Production Debugging", 8, "SIGPIPE crash on closed peer (MSG_NOSIGNAL), Nagle+Delayed ACK latency spike, handling EINTR, graceful half-close shutdown(SHUT_WR), ss -tulpn inspection"),
        )
        13 -> listOf(
            m("1. Wireless Channel Challenges & Attenuation", 8, "Multipath fading, Doppler shift, free-space path loss (inverse square), signal-to-interference-plus-noise (SINR), unlicensed ISM 2.4/5/6GHz crowding"),
            m("2. Hidden/Exposed Terminal & CSMA/CA (RTS/CTS)", 10, "Why collision detection fails in radio (self-deafening), hidden station collision, exposed station wasted deferral, RTS/CTS virtual carrier sense (NAV timer), SIFS/DIFS IFS priority"),
            m("3. IEEE 802.11 Frame, Association & Power Save", 9, "4-address wireless frame format (DS bits), beacon/probe/auth/assoc flow, ACK after every unicast frame, DTIM sleep scheduling for mobile battery life"),
            m("4. Wi-Fi 6 (802.11ax): OFDMA, MU-MIMO & BSS Color", 10, "Subcarrier Resource Units (RUs) serving multiple clients simultaneously, spatial streams, BSS coloring reducing co-channel contention, Target Wake Time (TWT)"),
            m("5. Wireless Security: WEP to WPA2 to WPA3-SAE", 9, "Why WEP RC4/IV broke, WPA2 4-way handshake KRACK & offline dictionary attacks, WPA3 Dragonfly SAE forward secrecy & Protected Management Frames"),
            m("6. Cellular 4G/LTE & 5G Architecture Basics", 10, "eNodeB/gNodeB RAN, EPC/5GC core control-user plane separation (CUPS), handoff mechanics, eMBB/URLLC/mMTC slices, beamforming & mmWave tradeoffs"),
        )
        14 -> listOf(
            m("1. ICMP, ping & traceroute Internals", 9, "Echo Request/Reply, RTT/jitter/packet loss diagnostics, traceroute incrementing TTL=1,2,3 triggering ICMP Time Exceeded, UDP vs ICMP vs TCP traceroute & ECMP anomalies"),
            m("2. Path MTU Discovery (PMTUD) & Black Holes", 9, "DF=1 probing returning ICMP Fragmentation Needed, firewall-dropped ICMP causing silent TLS hangs, TCP MSS clamping workaround on VPN/PPPoE links"),
            m("3. Live Socket & Routing Table Inspection", 9, "ip addr/route/neigh replacing deprecated ifconfig/arp, ss -tanp state/send-q/recv-q analysis, dig +trace DNS chain debugging, curl -v --trace-time breakdown"),
            m("4. tcpdump & BPF Capture Filters", 10, "Kernel-space BPF filtering (host/port/net/tcp[tcpflags]), -nn -X -w pcap capture flags, avoiding packet drops with snaplen & ring buffers on high-throughput hosts"),
            m("5. Wireshark Analysis: Retransmits & Handshakes", 10, "Follow TCP Stream, IO graphs, spotting Duplicate ACKs/Fast Retransmit/Out-of-Order/Zero Window/RST storms, expert info coloring, TLS keylog decryption (SSLKEYLOGFILE)"),
            m("6. Systematic Latency Incident Playbook", 9, "Layer-by-layer isolation (L1 link/CRC -> L2 ARP/VLAN -> L3 route/MTU -> L4 handshake/loss -> L7 DNS/TLS/HTTP), distinguishing server app pause vs network drop"),
        )
        else -> null
    }

    private fun coaModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. Positional Systems, Binary/Hex & Fixed-Point", 8, "Fast binary-octal-hex grouping, fractional radix conversions, fixed-point Q-format scaling precision & dynamic range limits, BCD arithmetic"),
            m("2. Signed Integers: Sign-Mag, 1's & 2's Complement", 10, "Unique zero & asymmetric range (-2^(n-1) to 2^(n-1)-1), sign extension, subtracting via two's complement addition, modulo 2^n ring intuition"),
            m("3. Arithmetic Overflow, Carry & Flag Generation", 9, "Unsigned carry-out (C) vs signed overflow (V = C_in XOR C_out into MSB), N/Z/C/V ALU flags, INT_MIN negation & division overflow traps"),
            m("4. IEEE-754 Single & Double Precision Format", 11, "Sign | Biased Exponent (127/1023) | Mantissa (23/52 implicit leading 1), special encodings (E=0 subnormal/gradual underflow, E=all 1s Inf/NaN), machine epsilon"),
            m("5. Floating-Point Arithmetic, Rounding & Pitfalls", 10, "Aligning exponents, Guard/Round/Sticky bits for round-to-nearest-even, catastrophic cancellation, non-associativity ((a+b)+c != a+(b+c)), FMA instructions"),
            m("6. Bit Representation & GATE Numerical Drills", 8, "Hex-to-IEEE-754 decimal decoding, max consecutive representable integers (2^24 in float), ULP spacing & tricky signed/unsigned comparison promotions"),
        )
        2 -> listOf(
            m("1. Boolean Algebra, K-Maps & Universal Gates", 8, "De Morgan's laws, Sum-of-Products/Product-of-Sums minimization, don't-care conditions, NAND/NOR universality, propagation delay & fan-in/fan-out"),
            m("2. Core Building Blocks: MUX, Decoder & Shifter", 9, "2^n:1 MUX implementing arbitrary Boolean functions, priority encoders, tri-state buffers, logarithmic barrel shifter shifting N bits in O(log N) gate delay"),
            m("3. Half/Full Adders & Ripple-Carry Delay Analysis", 9, "Gate-level sum/carry equations, cascading N full adders, critical path delay 2*N*tau, adder-subtractor using XOR inversion + Cin=1"),
            m("4. Carry Lookahead Adder (CLA) & Prefix Adders", 11, "Generate (G_i = A_i*B_i) & Propagate (P_i = A_i XOR B_i), parallel carry equations eliminating ripple wait, hierarchical 16/64-bit CLA, Kogge-Stone/Brent-Kung tree delay O(log N)"),
            m("5. ALU Design & Fast Hardware Multiplication", 10, "Combining add/sub/AND/OR/SLT/shift behind MUX + NZCV flag logic, shift-and-add multiplier, Booth's signed recoding (skipping runs of 1s), Wallace tree partial product reduction"),
            m("6. Hardware Division & Gate-Delay GATE Math", 9, "Restoring vs non-restoring integer division traces, SRT radix-4 divider overview, comparing gate counts & critical-path delays (RCA vs CLA vs Carry-Select)"),
        )
        3 -> listOf(
            m("1. ISA Abstraction, RISC vs CISC Philosophy", 9, "Hardware-software contract, fixed-length load-store RISC vs variable-length microcoded CISC, x86 internal uop decoding blurring the boundary, code density vs decode power"),
            m("2. Registers, Memory Model & Endianness", 9, "General-purpose vs special-purpose registers (PC, SP, x0 hardwired zero), alignment requirements, little-endian vs big-endian byte placement of 32/64-bit words"),
            m("3. RISC-V RV32I/RV64I Instruction Formats", 11, "R, I, S, B, U, J 32-bit layouts, keeping opcode/rs1/rs2/rd at fixed bit positions for parallel decode, scrambled immediate bits optimizing hardware sign-extension"),
            m("4. Core Instruction Classes & Pseudo-Instructions", 9, "Arithmetic/logic/shifts, lw/sw byte/half/word sign vs zero load, beq/bne/blt/bltu, jal/jalr, assembler pseudo-ops (mv, li, nop, ret, call)"),
            m("5. Instruction Encoding & Branch Range Math", 10, "12-bit signed immediate (-2048..2047), B-type ±4KB & J-type ±1MB PC-relative targets (LSB implicit 0), lui+addi synthesizing arbitrary 32-bit constants"),
            m("6. Extensions, Compression & GATE Encoding Traps", 8, "RISC-V modular ISA (IMAFDC/V), 16-bit compressed RVC cutting code size ~25%, opcode width vs max registers/instructions trade-off math"),
        )
        4 -> listOf(
            m("1. Addressing Modes Taxonomy & Effective Address", 10, "Immediate, Register, Direct, Indirect, Register Indirect, Displacement/Base+Offset, Indexed, Auto-Increment/Decrement, PC-Relative for PIC code"),
            m("2. Translating C Control Flow & Loops to Assembly", 9, "if/else inverted branch lowering, switch jump tables vs binary branch trees, for/while loop inversion reducing unconditional jumps"),
            m("3. Arrays, Structs & Pointer Scaling in Assembly", 9, "Row-major address calculation base + (i*cols + j)*sizeof(T), shift-left scaling replacing multiply, struct member constant offsets, zero-cost bounds in C"),
            m("4. Calling Conventions, ABI & Stack Frame Layout", 11, "RISC-V/x86-64 arg registers (a0-a7), return regs, caller-saved (t0-t6) vs callee-saved (s0-s11), ra/fp prologue & epilogue, leaf function stack optimization"),
            m("5. Recursion, Tail Calls & Buffer Overflow Basics", 9, "Stack frame growth per recursive call, tail-call optimization (TCO) converting call to jump, classic stack smashing overwriting saved return address & canary/NX defenses"),
            m("6. Addressing & Instruction-Format GATE Drills", 8, "Computing effective address across indirect/auto-inc modes, counting memory references per instruction, 3/2/1/0-address machine encodings"),
        )
        5 -> listOf(
            m("1. Datapath Building Blocks & Register File Timing", 9, "Instruction Memory, Data Memory (Harvard split), dual-read/single-write Register File, Sign-Extender, ALU, PC+4/Branch target adders, synchronous state edge rules"),
            m("2. Single-Cycle Datapath Execution Trace", 10, "Tracing R-type, lw, sw, beq, jal through MUXes & control signals (RegWrite, ALUSrc, MemRead, MemWrite, MemToReg, Branch, ALUOp)"),
            m("3. Single-Cycle Critical Path & CPI Limitation", 9, "Longest instruction (lw: IF+ID+EX+MEM+WB) forces slow clock cycle for ALL instructions even fast R-type/branches; CPI = 1 but poor clock frequency"),
            m("4. Multi-Cycle Datapath & Shared Hardware", 10, "Reusing unified memory & single ALU across steps, inter-cycle non-architectural registers (IR, MDR, A, B, ALUOut), variable CPI (3–5 cycles) & faster clock"),
            m("5. Hardwired Control vs Microprogrammed Control", 10, "Hardwired combinational/FSM decoder speed vs microcode ROM flexibility (CISC), horizontal (wide, fast, no decode) vs vertical (encoded, compact) microinstructions"),
            m("6. Datapath Delay & Control Signal GATE Drills", 8, "Computing cycle time from component latencies (t_pcq, t_mem, t_rf, t_alu, t_mux), comparing single-cycle vs multi-cycle speedup across instruction mix"),
        )
        6 -> listOf(
            m("1. Classic 5-Stage Pipeline & Throughput Math", 10, "IF/ID/EX/MEM/WB overlap, pipeline register overhead (max stage + latch delay), ideal speedup k vs real speedup accounting for fill/drain & imbalance"),
            m("2. Structural Hazards & Resolution Techniques", 8, "Unified memory conflict (IF vs MEM) solved by split I$/D$ Harvard caches, register file read/write conflict solved by write-first-half/read-second-half cycle split"),
            m("3. Data Hazards: RAW, WAR, WAW & Scoreboard Check", 10, "True dependency (RAW) vs name dependencies (WAR/WAW in out-of-order), hazard detection equations comparing ID/EX, EX/MEM, MEM/WB destination rd"),
            m("4. Operand Forwarding (Bypassing) & Load-Use Stall", 11, "EX->EX & MEM->EX forwarding MUX paths, forwarding priority (EX/MEM newer than MEM/WB!), unavoidable 1-cycle load-use bubble unless compiler schedules independent op"),
            m("5. Control Hazards, Flush Penalty & Delayed Branch", 9, "Resolving branch in MEM (3 bubbles) vs ID (1 bubble + extra forwarding), static predict-not-taken, classic MIPS branch delay slot tradeoffs on deep pipelines"),
            m("6. Deep Pipeline Numericals & GATE Mastery", 8, "Calculating exact stall cycles & CPI with forwarding vs without forwarding, branch frequency penalty CPI = 1 + freq*penalty, optimal pipeline depth limits"),
        )
        7 -> listOf(
            m("1. Dynamic Branch Prediction: 1-bit, 2-bit & BHT", 10, "1-bit double mispredict on loops, 2-bit saturating counter hysteresis (SNT/WNT/WT/ST), Branch History Table aliasing, Branch Target Buffer (BTB) predicting target in IF"),
            m("2. Correlating, Gshare & Modern TAGE Predictors", 9, "Local vs global branch history register (GHR), XOR indexing in Gshare eliminating interference, return address stack (RAS) for indirect returns, TAGE intuition"),
            m("3. Eliminating False Dependencies: Register Renaming", 10, "Architectural vs physical register file (PRF), mapping table (RAT) breaking WAR/WAW false hazards so independent chains fly in parallel"),
            m("4. Tomasulo's Algorithm & Reservation Stations", 11, "Issue/Execute/Write-Result phases, Reservation Stations buffering operands or waiting tags (Qj/Qk), Common Data Bus (CDB) wakeup broadcast replacing centralized scoreboard stalls"),
            m("5. Reorder Buffer (ROB) & Speculative Execution", 10, "In-order commit enabling precise exceptions & clean branch-mispredict recovery, Store Buffer keeping speculative stores out of memory until commit, Meltdown/Spectre side-channel note"),
            m("6. OOO Latency, IPC & Misprediction Cost Drills", 8, "Effective CPI with BTB hit/miss & mispredict rate, tracing Tomasulo tag updates across back-to-back WAR/WAW/RAW sequences, memory-level parallelism (MLP)"),
        )
        8 -> listOf(
            m("1. Memory Hierarchy & Locality Principles", 8, "SRAM vs DRAM vs Flash vs Disk cost/speed/density pyramid, temporal (loops/vars) vs spatial (arrays/cache lines) locality, inclusive vs exclusive vs NINE L2/L3 hierarchies"),
            m("2. Direct-Mapped, Set-Associative & Fully Associative", 11, "Address bit split [Tag | Index | Block Offset], conflict misses vs hardware tag-comparator cost, 2^k sets math, tag directory size calculation including valid/dirty/LRU bits"),
            m("3. Replacement Policies: LRU, PLRU, FIFO & Random", 9, "True LRU tracking bits cost (log2(k!) or matrix), Pseudo-LRU binary tree approximation, thrashing under working-set > cache size, Belady/RRIP scan resistance"),
            m("4. Write Policies: Write-Through, Back & Allocate", 10, "Write-Through + Write Buffer vs Write-Back + Dirty bit reducing DRAM bandwidth, Write-Allocate vs No-Write-Allocate pairings, write-combining buffers"),
            m("5. The 3 Cs of Misses & Cache Optimization Knobs", 9, "Compulsory (cold), Capacity, Conflict misses (plus Coherence in SMP), victim cache, loop tiling/blocking, critical-word-first, non-blocking MSHRs"),
            m("6. AMAT Math, Multi-Level Caches & GATE Drills", 9, "AMAT = HitTime + MissRate * MissPenalty, recursive L1/L2/L3 AMAT, local vs global miss rate traps, exact total cache memory bit calculations"),
        )
        9 -> listOf(
            m("1. Integrating TLB, Page Table & Cache Lookup", 10, "Sequential translation cost vs overlapping lookup, all 4 (TLB Hit/Miss x Page Hit/Miss x Cache Hit/Miss) matrix combinations — impossible state: TLB hit + Page fault!"),
            m("2. PIPT, VIVT & VIPT Cache Architectures", 11, "PIPT slow serial latency, VIVT homonym/synonym aliasing bugs requiring flush on switch, VIPT gold standard: parallel cache index + TLB tag translate"),
            m("3. The VIPT Size Constraint & Page Coloring", 10, "Why Set Index + Block Offset <= Page Offset (e.g., 4KB page -> max 4KB per way -> 32KB 8-way L1!), OS page coloring relaxing aliasing for larger caches"),
            m("4. Hardware Page Table Walker (PTW) & Caching", 9, "x86-64/ARM hardware FSM walking CR3/TTBR on TLB miss without trapping OS, MMU paging-structure caches (PML4/PDPT/PD caches) cutting 4-step walk down to 1–2"),
            m("5. TLB Shootdowns, ASID/PCID & Huge Pages", 9, "IPI shootdowns flushing remote-core TLBs after munmap/CoW, PCID avoiding flush on context switch, 2MB/1GB huge pages drastically lowering miss rates"),
            m("6. Virtual-Physical Cache Numericals & GATE", 8, "Computing max associativity/size for alias-free VIPT, split tag width changes between VA and PA, effective memory access time combining TLB + multi-level cache"),
        )
        10 -> listOf(
            m("1. I/O Interfacing, Tri-State Buffers & Bus Types", 9, "Address/Data/Control buses, synchronous vs asynchronous handshaking (strobe/ack), memory-mapped vs isolated I/O decode logic, fan-out & signal skew limits"),
            m("2. Interrupt Handling Hardware & Priority Schemes", 10, "Software polling vs hardware IRQ, vectored vs non-vectored interrupts, daisy-chaining priority, parallel mask register/PIC/APIC, nested interrupt stack discipline"),
            m("3. DMA Controller Architecture & Transfer Modes", 10, "Registers (MAR, WC, CR), Burst mode (CPU halted), Cycle Stealing (1 word/bus cycle), Transparent DMA, comparing CPU % stall math between polling, IRQ, and DMA"),
            m("4. Bus Arbitration: Centralized & Distributed", 9, "Daisy-chain (starvation risk), Polling/Rotating priority, Independent Request (fairness vs pin count), split-transaction buses boosting utilization"),
            m("5. Modern Interconnects: PCIe, CXL & Crossbars", 9, "Why shared parallel buses hit clock limits -> point-to-point serial packet lanes (PCIe Gen4/5/6), full-duplex 8b/10b/128b/130b encoding, CXL cache-coherent memory pooling"),
            m("6. Interrupt Overhead & DMA GATE Numericals", 8, "Calculating CPU cycles wasted in interrupt-driven vs programmed vs DMA transfers, max sustainable data rate & bus bandwidth bottlenecks"),
        )
        11 -> listOf(
            m("1. ILP Limits, Superscalar & VLIW Architectures", 9, "Fetching/issuing W > 1 instructions/cycle, O(W^2) wakeup/bypass wire complexity, superscalar dynamic scheduling vs VLIW compiler-packed bundles (Itanium lessons)"),
            m("2. Flynn's Taxonomy & SIMD Vector Processing", 10, "SISD/SIMD/MISD/MIMD, sub-word SIMD (SSE/AVX-512/NEON) vs scalable vector (RISC-V RVV strip-mining), masked lanes & horizontal reduction cost"),
            m("3. GPU Architecture & SIMT Execution Model", 10, "High-throughput latency-hiding SMs/CUs, warps (32 threads) lockstep execution, branch divergence serialization penalty, coalesced global memory vs shared SRAM banks"),
            m("4. Shared-Memory Coherence & Snooping (MESI)", 11, "Coherence (same address) vs Consistency (ordering across addresses), snooping bus invalidation vs update, MESI/MOESI state transitions, false sharing overhead"),
            m("5. Directory-Based Coherence & Memory Consistency", 9, "Scaling beyond snooping broadcast limits (NUMA), home-node bit-vector directory, Sequential Consistency (SC) vs TSO (x86) vs Weak/Relaxed (ARM/RISC-V fences)"),
            m("6. Roofline Model & Arithmetic Intensity Analysis", 8, "FLOPs/byte arithmetic intensity distinguishing memory-bound vs compute-bound kernels, hardware peak ceiling & optimization priority guidance"),
        )
        12 -> listOf(
            m("1. Classic CPU Performance Equation & CPI", 9, "ExecTime = IC * CPI * CycleTime, weighted average CPI across instruction classes, CPI = BaseCPI + StallCPI, why optimizing IC alone can worsen clock"),
            m("2. MIPS, FLOPS & Why Clock Speed Lies", 9, "MIPS fallacy (fails across ISAs & compiler flags), MHz myth (Pentium 4 deep pipeline heat trap), SPEC CPU geometric mean scoring & benchmark gaming risks"),
            m("3. Amdahl's Law & Gustafson's Law", 11, "Speedup = 1 / ((1-f) + f/s), diminishing returns of infinite cores for serial bottlenecks, Gustafson's scaled-problem-size perspective for HPC workloads"),
            m("4. Power Wall, Dennard Scaling & DVFS", 10, "Dynamic power P = alpha * C * V^2 * f, cubic-ish power drop from lowering V/f, leakage static power exploding under 10nm, end of Dennard scaling -> dark silicon & chiplets"),
            m("5. Thermal Design Power (TDP), Turbo & Accelerators", 9, "Thermal throttling, race-to-idle energy efficiency, domain-specific architectures (TPU/NPU/ISP) achieving 100x perf/watt over general-purpose CPUs"),
            m("6. Performance Speedup & GATE Numerical Drills", 8, "Comparing two ISA/compiler designs, multi-enhancement Amdahl composition, memory stall CPI contribution & dynamic power ratio calculations"),
        )
        else -> null
    }

    private fun softwareEngModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. Classical SDLC: Waterfall, Prototyping & V-Model", 9, "Phase-gate linearity, cost-of-change curve (Boehm), V-Model mapping dev phases to test levels, when strict upfront specs fit (avionics/medical/embedded)"),
            m("2. Incremental, Evolutionary & Spiral Risk Model", 9, "Boehm's 4-quadrant Spiral (objectives, risk analysis, engineering, evaluation), iterative vs incremental distinction, managing high technical uncertainty"),
            m("3. Agile Manifesto, Values & Principles", 8, "4 core values & 12 principles, empiricism vs predictive planning, common Agile anti-patterns (Agile-in-name-only / Water-Scrum-Fall)"),
            m("4. Scrum Framework: Roles, Artifacts & Ceremonies", 10, "Product Owner/Scrum Master/Developers, Product & Sprint Backlog, Definition of Done (DoD) vs Ready, Planning/Daily/Review/Retro timeboxes, Velocity & Burndown"),
            m("5. Kanban Flow, WIP Limits & Cycle Time", 9, "Pull-based continuous flow vs fixed sprints, Cumulative Flow Diagram, Little's Law (Cycle Time = WIP / Throughput), Scrumban hybrid"),
            m("6. Process Comparison & Exam/Interview Traps", 9, "Choosing Waterfall vs Spiral vs Scrum vs Kanban from project volatility/safety/team-size cues, why velocity shouldn't compare two teams"),
        )
        2 -> listOf(
            m("1. Functional vs Non-Functional Requirements", 9, "Behavioral features vs quality attributes (latency, throughput, availability, security, maintainability, compliance), writing measurable quantitative SLAs/SLOs"),
            m("2. Requirements Elicitation & Conflict Resolution", 9, "Interviews, JAD workshops, prototyping, ethnography, questionnaires, discovering implicit stakeholder needs & prioritizing via MoSCoW/RICE"),
            m("3. IEEE 830 / 29148 SRS Document Structure", 9, "Scope, external interfaces, functional breakdown, assumptions/constraints, quality characteristics (correct, unambiguous, complete, verifiable, traceable)"),
            m("4. User Stories, INVEST & Acceptance Criteria", 10, "As a / I want / So that, INVEST checklist, vertical slicing vs horizontal layer stories, Gherkin Given-When-Then BDD scenarios, Story Mapping"),
            m("5. Validation, Feasibility & Traceability Matrix", 9, "Verification ('building the product right') vs Validation ('building the right product'), Requirements Traceability Matrix (RTM) preventing orphaned code/tests"),
            m("6. Ambiguity Traps & Domain Modeling Practice", 8, "Refactoring vague words ('fast', 'user-friendly', 'secure') into testable criteria, identifying scope creep & gold-plating early"),
        )
        3 -> listOf(
            m("1. UML Class Diagrams & Relationships Mastery", 11, "Visibility (+/-/#), Association vs Aggregation (hollow diamond, independent lifetime) vs Composition (filled diamond, owned lifetime), Dependency, Generalization vs Realization, multiplicity"),
            m("2. Sequence Diagrams & Control Fragments", 10, "Actors, lifelines, activation bars, sync/async/return messages, alt/opt/loop/par/break combined fragments, modeling API & payment failure flows"),
            m("3. State Machine Diagrams & Lifecycle Guards", 9, "States, entry/exit actions, events, [guard] conditions, composite/nested states, modeling Order/Elevator/TCP connection lifecycles cleanly"),
            m("4. Activity Diagrams, Swimlanes & Fork/Join", 9, "Parallel concurrency bars, decision/merge diamonds, partition swimlanes assigning ownership across microservices/users, modeling checkout pipelines"),
            m("5. Use Case, Component & Deployment Diagrams", 8, "<<include>> (mandatory reuse) vs <<extend>> (optional hook) trap, package dependencies, physical node/container deployment topology"),
            m("6. UML-to-Code Mapping & LLD Interview Drills", 9, "Converting class/sequence diagrams directly into clean interfaces & typed DTOs, avoiding diagram over-engineering when code clarifies faster"),
        )
        4 -> listOf(
            m("1. Deep OOP Pillars & Dynamic Dispatch Nuances", 9, "True encapsulation (invariant protection, not blind getters/setters), abstraction boundaries, subtype polymorphism, compile-time overloading vs runtime overriding"),
            m("2. Composition Over Inheritance & Mixins", 10, "Fragile base class problem, combinatorial subclass explosion (Coffee + Milk + Sugar), delegating behavior to composed strategy/component interfaces"),
            m("3. SRP & OCP: Single Responsibility & Open-Closed", 10, "SRP = 'one reason/actor to change' (NOT one method!), OCP extending behavior via interfaces/polymorphism without editing battle-tested switch blocks"),
            m("4. LSP: Liskov Substitution & Contract Violations", 10, "Square-extends-Rectangle classic failure, preconditions cannot strengthen & postconditions cannot weaken, throwing UnsupportedOperationException as an LSP red flag"),
            m("5. ISP & DIP: Segregated Interfaces & Inversion", 10, "Splitting fat God interfaces into role-specific contracts, DIP high-level policy & low-level details both depending on abstractions, Dependency Injection (ctor vs setter)"),
            m("6. Law of Demeter, Tell-Don't-Ask & Refactor Lab", 8, "Avoiding train-wreck calls (a.getB().getC().doX()), anemic domain model vs rich behavior objects, identifying all 5 SOLID bugs in a legacy service"),
        )
        5 -> listOf(
            m("1. Singleton Pattern & Thread-Safe Implementations", 9, "Lazy vs eager init, Double-Checked Locking with volatile/acquire-release, Holder idiom, Enum singleton resisting reflection & serialization — why Singleton hurts unit testing"),
            m("2. Simple Factory vs Factory Method Pattern", 9, "Centralizing new() coupling, subclass hook overriding product creation (OCP), real-world examples (Calendar, JDBC Driver, parser dispatch)"),
            m("3. Abstract Factory for Product Families", 10, "Creating cohesive families (LightUI/DarkUI Button+Checkbox, Cloud AWS/GCP Storage+Queue) guaranteeing cross-product compatibility without concrete imports"),
            m("4. Builder Pattern & Telescoping Constructor Fix", 10, "Fluent method chaining, mandatory params in constructor + optional setters, immutable final product validation in build(), Director orchestration"),
            m("5. Prototype Pattern & Deep vs Shallow Cloning", 8, "Cloning expensive pre-initialized prototypes, circular-reference deep copy hazards, copy constructors preferred over fragile Java Cloneable"),
            m("6. Pattern Selection Matrix & LLD Traps", 9, "Comparing Factory Method vs Abstract Factory vs Builder, combining DI containers with factory lifetimes (Singleton/Scoped/Transient)"),
        )
        6 -> listOf(
            m("1. Adapter Pattern: Bridging Incompatible APIs", 9, "Object adapter (composition) vs Class adapter (multiple inheritance), wrapping third-party SDKs/legacy SOAP services behind clean domain ports"),
            m("2. Decorator Pattern & Composable Middleware", 10, "Recursive wrapping implementing same interface, replacing subclass explosion (Java InputStream, HTTP logging/retry/auth middleware), order-dependency bugs"),
            m("3. Proxy Pattern: Virtual, Protection & Caching", 9, "Same interface surrogate controlling access — lazy-loading heavy objects, RBAC checks, remote RPC stubs, read-through caching, dynamic proxies"),
            m("4. Facade vs Adapter & Composite Tree Structures", 9, "Facade simplifying a complex subsystem (not translating 1:1!), Composite treating leaf & branch uniformly (File/Folder, UI View hierarchy, Org tree)"),
            m("5. Bridge & Flyweight Patterns", 10, "Bridge decoupling two orthogonal variation axes (Shape x Renderer) to stop M*N subclasses; Flyweight separating intrinsic shared vs extrinsic state (glyphs, tiles)"),
            m("6. Structural Pattern Disambiguation Drills", 8, "Interview favorite: Adapter vs Decorator vs Proxy vs Facade exact intent & UML differences, avoiding over-abstracted wrapper soup"),
        )
        7 -> listOf(
            m("1. Strategy Pattern: Swappable Algorithms at Runtime", 9, "Eliminating growing if-else chains for pricing/sorting/compression/auth, injecting strategy interface, combining with Registry/Factory lookup"),
            m("2. State Pattern vs Strategy Comparison", 10, "Identical UML, opposite intent: Strategy client-chosen stateless algorithm vs State internal self-transitions driven by lifecycle (Vending Machine, Order, Player)"),
            m("3. Observer Pattern & Pub-Sub Event Decoupling", 10, "Push vs pull notification models, memory leaks from forgotten unsubscribe (weak listeners), re-entrancy & exception isolation, in-process Observer vs broker Pub/Sub"),
            m("4. Command Pattern, Undo/Redo & Job Queues", 9, "Encapsulating requests as objects with execute()/undo(), maintaining undo/redo stacks, macro commands, transaction journaling & async worker serialization"),
            m("5. Chain of Responsibility & Template Method", 9, "Sequential pipeline handlers with short-circuit or pass-through (Servlet/Express filters, ATM cash dispenser), Template Method Hollywood principle skeleton hooks"),
            m("6. Visitor, Iterator, Mediator & Pattern Combos", 9, "Double dispatch in Visitor (easy new ops, hard new element types), Iterator uniform traversal, Mediator stopping N^2 peer coupling (chat room/air traffic)"),
        )
        8 -> listOf(
            m("1. LLD Blueprint: Structured 45-Min Approach", 8, "Clarify functional/non-functional scope -> list core entities & enums -> sketch UML -> pick patterns -> handle concurrency -> write clean extensible APIs"),
            m("2. Case Study 1: Multi-Floor Parking Lot System", 10, "Vehicle/Spot/Floor/Ticket/Gate entities, Strategy for SpotAssignment (nearest/ev) & Pricing (hourly/surge), preventing double-booking with atomic spot lock"),
            m("3. Case Study 2: Splitwise Expense Sharing", 10, "User/Group/Expense/Split hierarchy (Equal/Exact/Percent validation invariants), balance sheet ledger, min-cash-flow debt simplification greedy/heap algorithm"),
            m("4. Case Study 3: Rate Limiter (Token/Sliding Window)", 10, "Fixed Window burst trap, Sliding Window Log vs Counter, Token Bucket vs Leaky Bucket comparison, per-user thread-safe state & distributed Redis Lua atomicity"),
            m("5. Case Study 4: LRU Cache & Logging Framework", 10, "HashMap + Doubly Linked List O(1) LRU with thread safety/TTL; Async Logger using Chain of Responsibility levels, Strategy appenders & lock-free ring queue"),
            m("6. Case Study 5: Vending Machine / Elevator Design", 9, "Modeling Vending Machine with State pattern (Idle/HasMoney/Dispensing), Elevator SCAN/LOOK scheduling Strategy & button dispatch concurrency safety"),
        )
        9 -> listOf(
            m("1. Coupling, Cohesion & Modularity Metrics", 9, "High cohesion (functional > logical > coincidental) & low coupling (data < stamp < control < common < content), fan-in/fan-out, connascence & package stability"),
            m("2. Layered Architecture & Presentation Patterns", 10, "MVC request flow, MVP passive view testability, MVVM reactive StateFlow/LiveData binding eliminating view leaks, layer-skipping violations"),
            m("3. Clean Architecture & The Dependency Rule", 10, "Concentric rings (Entities -> Use Cases -> Interface Adapters -> Frameworks/DB/UI), source-code dependencies always pointing strictly inward via interfaces"),
            m("4. Hexagonal (Ports & Adapters) Architecture", 9, "Driving (primary HTTP/CLI) vs Driven (secondary DB/Email/Queue) adapters, swapping Postgres for in-memory fake in fast millisecond tests"),
            m("5. Modular Monolith, Microservices & Bounded Contexts", 10, "DDD Bounded Contexts & Aggregates, avoiding distributed monoliths, transactional outbox, saga orchestration vs choreography, Conway's Law team alignment"),
            m("6. Architecture Decision Records & Tradeoffs", 8, "Writing lightweight ADRs (Context/Decision/Consequences), evaluating simplicity vs extensibility, avoiding speculative YAGNI over-architecture"),
        )
        10 -> listOf(
            m("1. Testing Pyramid, Levels & Fault Economics", 9, "Unit (fast/isolated) -> Integration -> Contract -> E2E/UI, ice-cream cone antipattern, regression/smoke/sanity/soak/mutation testing definitions"),
            m("2. Black-Box Testing: Equivalence & Boundary Value", 10, "Equivalence Partitioning classes, Boundary Value Analysis (min-1, min, nom, max, max+1), Decision Tables, Cause-Effect graphing & Pairwise testing"),
            m("3. White-Box Testing & Cyclomatic Complexity", 10, "Statement vs Branch vs Condition vs Path coverage, McCabe Cyclomatic Complexity V(G) = E - N + 2P = predicates + 1, basis path set calculation (classic exam favorite)"),
            m("4. Test Doubles: Dummy, Fake, Stub, Spy & Mock", 9, "State verification (Stub/Fake) vs Behavior/Interaction verification (Mock), why over-mocking internals makes tests brittle during safe refactoring"),
            m("5. TDD Red-Green-Refactor & Testable Design", 9, "Writing failing test first forcing cohesive small interfaces, AAA (Arrange-Act-Assert) structure, determinism (injecting Clock/Random/ID generator)"),
            m("6. Flaky Tests, Property-Based & Integration Tests", 8, "Testcontainers spinning real Postgres/Redis in CI, fuzz/property-based invariants, diagnosing race-condition/time-dependent flakes & coverage metric myths"),
        )
        11 -> listOf(
            m("1. Code Smells Catalog & Readability Principles", 9, "Long method, God class, Feature Envy, Primitive Obsession, Shotgun Surgery vs Divergent Change, Data Clumps — naming, early returns, shallow nesting"),
            m("2. Safe Refactoring & Characterization Tests", 9, "Preserving observable behavior while improving structure, Strangler Fig & Branch by Abstraction for legacy systems, pinning legacy outputs before editing"),
            m("3. Effective Code Reviews & Static Analysis", 9, "Checking correctness/edge cases/concurrency/security/API contracts over bike-shedding style, automated formatters/linters/SonarQube/SAST in CI, constructive feedback"),
            m("4. Git Internals: Blobs, Trees, Commits & DAG", 10, "Content-addressable SHA-1/256 object store, HEAD/branches as lightweight pointers, index/staging area, reflog recovery after accidental reset --hard"),
            m("5. Branching Strategies: Rebase, Merge & Trunk-Based", 10, "Merge commit vs fast-forward vs squash vs interactive rebase (fixup/reword), never rebase shared public branches, GitFlow vs GitHub Flow vs Trunk-Based + feature flags"),
            m("6. Semantic Versioning, Changelogs & Hygiene", 8, "SemVer MAJOR.MINOR.PATCH compatibility contracts, atomic bisectable commits (git bisect finding exact regression commit), conventional commits"),
        )
        12 -> listOf(
            m("1. CI/CD Pipeline Design & Artifact Promotion", 10, "Build once deploy everywhere, stages (lint/compile/unit/SAST/integration/package/deploy), Docker immutable digests, environment promotion gates & rollback speed"),
            m("2. Deployment Strategies: Blue-Green, Canary & Rolling", 9, "Zero-downtime rollout mechanics, expand-contract DB schema migrations preventing app version mismatch, shadow traffic, automated metric-driven canary abort"),
            m("3. Software Sizing: LOC, Function Points & Story Points", 9, "Unadjusted/Adjusted Function Points (EI/EO/EQ/ILF/EIF), why raw LOC rewards verbose code, Planning Poker relative sizing vs calendar hours"),
            m("4. COCOMO I & II Effort Estimation Math", 11, "Basic COCOMO: Effort = a*(KLOC)^b, DevTime = c*(Effort)^d across Organic/Semi-Detached/Embedded modes, Intermediate EAF cost drivers, Rayleigh-Norden staffing curve"),
            m("5. Software Maintenance Types & Lehman's Laws", 9, "Corrective, Adaptive, Perfective, Preventive maintenance (60–80% of lifecycle cost!), reverse/re-engineering, entropy increase & technical debt interest"),
            m("6. Reliability, MTBF/MTTR & Exam Numerical Drills", 8, "Availability = MTBF / (MTBF + MTTR), 'five nines' (5.26 min/year!), serial vs parallel system reliability math, Function Point & COCOMO practice problems"),
        )
        else -> null
    }
}
