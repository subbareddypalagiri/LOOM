package com.chevi.app.learn

object CoreLanguagesSubChaptersB {

    fun deepModules(templateId: String, chapterNumber: Int): List<DeepLearnSubModule>? =
        when (templateId) {
            "web_react" -> webReact(chapterNumber)
            "system_design" -> systemDesign(chapterNumber)
            "kotlin" -> kotlinAndroid(chapterNumber)
            else -> null
        }

    private fun m(title: String, mins: Int, focus: String) =
        DeepLearnSubModule(0, title, mins, focus)

    private fun webReact(chapter: Int): List<DeepLearnSubModule>? = when (chapter) {
        1 -> listOf(
            m("1.1 Client-Server Architecture & URL Anatomy", 9, "Scheme, authority, path, query, fragment, user-agent roles, origin triple (scheme + host + port)"),
            m("1.2 DNS Resolution Hierarchy & Caching", 10, "Recursive vs authoritative resolvers, root/TLD/NS chain, A/AAAA/CNAME records, TTL caching, DNS prefetch"),
            m("1.3 TCP Handshake, TLS 1.3 & Connection Reuse", 11, "Three-way SYN/SYN-ACK/ACK, TLS 1.3 1-RTT handshake, certificate chains, SNI, HTTP keep-alive & pooling"),
            m("1.4 HTTP Request/Response Wire Format & Verbs", 10, "GET/POST/PUT/PATCH/DELETE/OPTIONS, safe vs idempotent semantics, request line, headers, body framing"),
            m("1.5 Status Codes, Caching Headers & Content Negotiation", 9, "2xx/3xx/4xx/5xx families, ETag, Cache-Control, Vary, Accept-Encoding (gzip/Brotli), conditional 304"),
            m("1.6 HTTP/2 Multiplexing, HTTP/3 QUIC & CORS Preflight", 9, "Binary frames, head-of-line blocking, UDP/QUIC streams, same-origin policy, simple vs preflight OPTIONS"),
        )
        2 -> listOf(
            m("2.1 Document Skeleton, Metadata & Head Optimization", 8, "DOCTYPE html, lang attribute, charset/viewport meta, Open Graph tags, deferred vs module scripts"),
            m("2.2 HTML Parsing, DOM Tree & Critical Rendering Path", 10, "Tokenization, tree construction, parser-blocking scripts, defer/async scheduling, DOMContentLoaded vs load"),
            m("2.3 Semantic Landmarks & Heading Outline Discipline", 9, "header/nav/main/article/section/aside/footer, single h1 hierarchy, skip links, screen-reader landmarks"),
            m("2.4 Accessible Forms, Labels & Native Validation", 11, "label htmlFor binding, fieldset/legend, input types, autocomplete tokens, Constraint Validation API, aria-invalid"),
            m("2.5 ARIA Roles, States, Properties & Live Regions", 10, "First rule of ARIA, aria-label vs aria-labelledby, aria-expanded/selected/controls, polite vs assertive live regions"),
            m("2.6 Keyboard Navigation, Focus Management & Contrast", 10, "Tab order, roving tabindex, focus traps for modals, Escape dismissal, focus-visible outlines, WCAG AA ratios"),
        )
        3 -> listOf(
            m("3.1 CSS Cascade, Inheritance & Specificity Calculation", 10, "Origin layers, @layer ordering, inline/ID/class/element specificity tuples, :where vs :is, !important hazards"),
            m("3.2 Box Model, box-sizing & Margin Collapsing", 9, "Content/padding/border/margin boxes, border-box invariant, adjacent sibling/parent margin collapse, outline vs border"),
            m("3.3 Display Modes, Normal Flow & Formatting Contexts", 10, "Block vs inline vs inline-block, Block Formatting Context (BFC), flow-root, overflow clipping & positioning"),
            m("3.4 Positioning Schemes, Stacking Contexts & z-index", 10, "relative/absolute/fixed/sticky mechanics, containing blocks, transform/opacity creating stacking contexts, isolation"),
            m("3.5 CSS Units, Typography & Custom Properties", 9, "px/em/rem/ch/vw/svh/dvh units, clamp() fluid sizing, line-height inheritance, :root variables & runtime theming"),
            m("3.6 Pseudo-Classes, Combinators & Modern Selectors", 9, "Descendant/child/sibling combinators, :has() parent selector, :focus-within, ::before/::after, motion preferences"),
        )
        4 -> listOf(
            m("4.1 Flexbox Axis Model, Justification & Alignment", 10, "Main vs cross axis, flex-direction, justify-content, align-items vs align-content, gap & safe centering"),
            m("4.2 Flex Sizing Math: grow, shrink & basis", 10, "Hypothetical main size, flex-basis vs width, positive/negative free space distribution, min-width: 0 overflow fix"),
            m("4.3 CSS Grid Explicit Tracks, fr Units & minmax()", 10, "grid-template-columns/rows, fractional track sizing, repeat(auto-fit/auto-fill), intrinsic sizing keywords"),
            m("4.4 Grid Placement, Named Areas & Subgrid", 9, "Line-based spanning, grid-template-areas readability, dense auto-placement pitfalls, subgrid axis inheritance"),
            m("4.5 Mobile-First Media Queries & Container Queries", 10, "Breakpoint strategy, min-width progressive enhancement, hover/pointer feature queries, @container card layouts"),
            m("4.6 Responsive Media, Art Direction & Layout Shift", 9, "srcset/sizes, picture element, aspect-ratio reservation, object-fit, eliminating Cumulative Layout Shift (CLS)"),
        )
        5 -> listOf(
            m("5.1 Execution Contexts, Call Stack & Lexical Environment", 10, "Global vs function records, VariableEnvironment vs LexicalEnvironment, stack frame allocation & unwinding"),
            m("5.2 var/let/const, Hoisting & Temporal Dead Zone", 9, "Function vs block scoping, creation-phase bindings, TDZ ReferenceError mechanics, const reference immutability"),
            m("5.3 Closures, Capture Semantics & Memory Retention", 11, "Lexical outer reference preservation, private module state, loop-closure bugs with var, detached closure leaks"),
            m("5.4 Values, References, Equality & Coercion Rules", 10, "Primitives vs heap objects, Abstract vs Strict Equality (== vs ===), Object.is, truthy/falsy & ToPrimitive traps"),
            m("5.5 The this Keyword, call/apply/bind & Arrows", 10, "Default/implicit/explicit/new binding precedence, lexical this in arrow functions, bound callbacks & method extraction"),
            m("5.6 Prototypal Inheritance, Classes & Object Descriptors", 9, "[[Prototype]] lookup chain, Object.create, ES6 class desugaring, enumerable/writable/configurable, getters/setters"),
        )
        6 -> listOf(
            m("6.1 Browser Event Loop, Task Queue & Rendering Pipeline", 10, "Call stack drain, macrotask queue (setTimeout/I/O), style/layout/paint frames, requestAnimationFrame timing"),
            m("6.2 Microtask Queue Priority & Starvation Hazards", 9, "Promise reaction jobs, queueMicrotask, draining before next paint, recursive microtask UI freezes"),
            m("6.3 Promises: States, Chaining & Combinators", 10, "Pending/fulfilled/rejected immutability, then value forwarding, catch recovery, Promise.all/allSettled/race/any"),
            m("6.4 async/await Mechanics & Concurrent Fetch Patterns", 10, "Syntactic sugar over Promises, sequential vs Promise.all parallelism, try/catch boundaries, AbortController timeouts"),
            m("6.5 DOM Event Phases, Bubbling & Event Delegation", 10, "Capture/target/bubble propagation, target vs currentTarget, stopPropagation trade-offs, delegated list listeners"),
            m("6.6 Passive Listeners, Debouncing & Throttling", 9, "preventDefault scroll blocking, passive: true, trailing/leading debounce, frame-aligned throttle & cleanup"),
        )
        7 -> listOf(
            m("7.1 ES6 Destructuring, Rest/Spread & Shallow Cloning", 9, "Object/array destructuring with defaults, renaming, rest parameters, spread immutability vs nested mutation risk"),
            m("7.2 ES Modules: Named/Default Exports & Live Bindings", 10, "Static import graph, named vs default conventions, live read-only bindings, dynamic import(), circular dependencies"),
            m("7.3 TypeScript Structural Typing & Inference Rules", 10, "Duck-typed compatibility, contextual inference, widening vs literal narrowing, as const & unknown vs any"),
            m("7.4 Interfaces, Type Aliases, Unions & Narrowing", 10, "Discriminated unions, typeof/in/instanceof type guards, exhaustiveness checks with never, optional chaining"),
            m("7.5 Generics, Constraints & Built-in Utility Types", 10, "Type parameters, extends constraints, keyof/typeof indexing, Partial/Pick/Omit/Record/ReturnType compositions"),
            m("7.6 Strict Compiler Config, Declaration Files & Build", 9, "strictNullChecks, noImplicitAny, bundler vs NodeNext resolution, .d.ts typings, type-only imports & erasing types"),
        )
        8 -> listOf(
            m("8.1 Declarative UI Paradigm & Pure Render Functions", 9, "UI as pure projection of state, side-effect-free render phase, function component anatomy & composition"),
            m("8.2 JSX Transformation, Expressions & Fragment Semantics", 9, "jsx/jsxs automatic runtime, React.createElement output, conditional rendering pitfalls (0 leakage), Fragments"),
            m("8.3 Props Contract, Children & Unidirectional Data Flow", 10, "Read-only props, callback props for events, children slot composition, prop drilling vs component inversion"),
            m("8.4 React Fiber Tree & Virtual DOM Reconciliation", 11, "Element descriptors vs Fiber nodes, double-buffered workInProgress tree, heuristic O(n) diffing, type/key resets"),
            m("8.5 TypeScript Typing for React Components & Events", 9, "Props interfaces, ReactNode vs ReactElement, ChangeEvent/FormEvent typing, ComponentPropsWithoutRef wrappers"),
            m("8.6 Component Boundaries, Compound Patterns & Sandboxing", 9, "Container/presentational splits, slot props, headless primitives, avoiding premature abstraction & god components"),
        )
        9 -> listOf(
            m("9.1 useState Internals, Snapshots & Render Queueing", 10, "Per-Fiber hook linked list, rules of hooks, state snapshot per render, functional updaters vs stale closures"),
            m("9.2 State Batching, Flush Behavior & Immutability", 10, "Automatic React 18+ batching, spreading nested objects/arrays cleanly, structural sharing & mutation bugs"),
            m("9.3 Controlled vs Uncontrolled Inputs & Forms", 10, "Single source of truth value/onChange, FormData & defaultValue, refs for file inputs, submit handling"),
            m("9.4 Form Validation, Error State & Accessibility", 10, "Touched/dirty/submitting state modeling, field-level vs schema validation, aria-describedby error announcements"),
            m("9.5 Lifting State Up & Derived State Discipline", 9, "Lowest common ancestor ownership, computing totals/filters during render instead of duplicating in state"),
            m("9.6 Resetting Component State with key & Lazy Init", 9, "Initializer function for expensive defaults, key-based state reset on entity change vs effect resets"),
        )
        10 -> listOf(
            m("10.1 Array Rendering, Reconciliation & Stable Keys", 10, "Key identity across reorder/insert/delete, why array index breaks input state, composite IDs & duplicate warnings"),
            m("10.2 Filtering, Sorting & Immutable List Updates", 9, "Safe non-mutating sorting (toSorted/copy), pagination slices, optimistic toggles & inline edit state maps"),
            m("10.3 useEffect Lifecycle, Synchronization & Dependencies", 11, "Commit-phase scheduling, mental model of synchronizing external systems, Object.is dependency diffing, exhaustive-deps"),
            m("10.4 Data Fetching, Race Conditions & AbortController", 10, "Stale response overwrites, ignore flags vs AbortSignal cancellation, loading/error/empty discriminated states"),
            m("10.5 Cleanup Functions, Subscriptions & StrictMode Double-Run", 9, "Teardown before re-run and unmount, clearing timers/sockets/listeners, verifying idempotency in StrictMode"),
            m("10.6 When Not to Use Effects & useLayoutEffect", 9, "Replacing derived-state and event-response effects, pre-paint DOM measurement with useLayoutEffect, SSR caveats"),
        )
        11 -> listOf(
            m("11.1 History API, Hash vs BrowserRouter Mechanics", 9, "pushState/replaceState/popstate events, server SPA fallback rewrites, base paths & deep-link reload handling"),
            m("11.2 Route Matching, Ranking & Dynamic Params", 10, "Static vs dynamic vs splat segment specificity, useParams typed parsing, missing-entity 404 wildcard routes"),
            m("11.3 Nested Layouts, Outlet & Index Routes", 10, "Shared shell chrome, persistent sidebar state across child transitions, index defaults & relative Link resolution"),
            m("11.4 Query Strings, Search Params & URL-Driven State", 10, "useSearchParams for filters/sort/pagination, shareable URLs, replace vs push history hygiene, encoding safety"),
            m("11.5 Protected Routes, Auth Redirects & Location State", 9, "Guard wrapper components, preserving intended return URL, preventing redirect loops during auth hydration"),
            m("11.6 Scroll Restoration, Focus Shift & Route Preloading", 9, "Resetting scroll on navigation, preserving back-button scroll, announcing route changes to screen readers"),
        )
        12 -> listOf(
            m("12.1 Context API Architecture & Re-render Propagation", 10, "createContext/Provider/useContext mechanics, reference-identity value churn, splitting read/write contexts"),
            m("12.2 useReducer State Machines & Typed Discriminated Actions", 10, "Pure reducer invariants, exhaustive action unions, lazy init argument, modeling impossible states away"),
            m("12.3 Combining Context + useReducer for Domain Stores", 10, "StateContext + DispatchContext separation, provider scoping to subtrees, selector limitations vs external stores"),
            m("12.4 Designing Reusable Custom Hooks & Composition", 10, "use-prefix convention, stable return tuples/objects, callback refs, encapsulating timers/media/storage cleanly"),
            m("12.5 useRef, DOM Handles & Escape-Hatch Mutable Boxes", 9, "Persistent mutable current without re-renders, imperative focus/scroll APIs, forwardRef & useImperativeHandle"),
            m("12.6 External Store Sync & Server-State Separation", 9, "useSyncExternalStore tearing safety, separating UI client state from cached server state (stale/revalidate model)"),
        )
        13 -> listOf(
            m("13.1 Profiling Renders & React DevTools Flamegraphs", 10, "Commit reasons, wasted renders vs real DOM cost, React Profiler onRender metrics, Web Vitals (LCP/INP/CLS)"),
            m("13.2 React.memo, useMemo & useCallback Trade-offs", 10, "Shallow prop comparison cost, referential stability chains, measuring before memoizing, cache eviction realities"),
            m("13.3 Code Splitting, React.lazy & Suspense Boundaries", 10, "Route/feature dynamic chunks, fallback skeleton UX, nested Suspense waterfalls, prefetching on hover/intent"),
            m("13.4 Error Boundaries, Recovery UI & Logging Hooks", 9, "componentDidCatch/getDerivedStateFromError, reset keys, isolating widget crashes, async errors outside boundaries"),
            m("13.5 Scalable Styling: CSS Modules, Tailwind & Tokens", 9, "Scoped class hashing, zero-runtime utility styles, design token consistency, avoiding CSS-in-JS runtime overhead"),
            m("13.6 List Virtualization, Transitions & Concurrency", 9, "Windowed rendering for large datasets, useTransition/useDeferredValue input responsiveness, interruptible renders"),
        )
        14 -> listOf(
            m("14.1 Testing Pyramid: Unit, Component & E2E Strategy", 9, "Vitest unit coverage for pure logic, Testing Library user-centric queries, Playwright critical user journeys"),
            m("14.2 React Testing Library Queries, Events & Async", 11, "getByRole accessibility-first queries, userEvent vs fireEvent, findBy/waitFor, mocking HTTP with MSW"),
            m("14.3 Vite Build Pipeline, Rollup Bundling & Env Vars", 10, "Dev native ESM vs prod bundling, tree-shaking pure annotations, manualChunks splitting, VITE_ public exposure rules"),
            m("14.4 Asset Hashing, Cache-Control & Source Maps", 9, "Immutable content-hashed filenames, short-lived index.html caching, private source maps for production debugging"),
            m("14.5 CI/CD Workflows: Typecheck, Lint, Test & Preview", 10, "GitHub Actions matrix/caching, tsc --noEmit gate, ESLint/Prettier checks, automated PR preview deployments"),
            m("14.6 CDN Edge Hosting, Security Headers & Observability", 9, "SPA fallback rewrites, CSP/HSTS/X-Content-Type-Options headers, real-user monitoring & rollback drills"),
        )
        else -> null
    }

    private fun systemDesign(chapter: Int): List<DeepLearnSubModule>? = when (chapter) {
        1 -> listOf(
            m("1.1 Clarifying Functional & Non-Functional Requirements", 9, "Core user journeys, scope boundaries, latency/availability/durability SLAs, read-heavy vs write-heavy framing"),
            m("1.2 Latency Numbers Every Architect Should Know", 9, "L1/RAM/SSD/network RTT/cross-region budgets, powers-of-two byte sizes, p50 vs p95 vs p99 tail latency"),
            m("1.3 Traffic & QPS Estimation (Average vs Peak)", 10, "DAU/MAU conversion, seconds-per-day 86400 shortcut, read:write ratios, burst peak multipliers & headroom"),
            m("1.4 Storage Growth, Retention & Replication Math", 10, "Record payload sizing, metadata/index overhead, 5-year projection, replication factor 3x & cold tiering"),
            m("1.5 Bandwidth, Cache Memory & Connection Budgets", 10, "Ingress/egress Mbps/Gbps, Pareto 80/20 hot-set RAM sizing, ephemeral ports & max concurrent socket limits"),
            m("1.6 Bottleneck Identification & Constraint-Driven Architecture", 9, "Single-box vs distributed tipping points, defining API/data contracts early, iterative trade-off defense"),
        )
        2 -> listOf(
            m("2.1 Anycast DNS, GeoDNS & Traffic Routing", 9, "DNS load balancing limits, TTL propagation lag, latency-based routing, failover health checks & edge PoPs"),
            m("2.2 CDN Architecture: Pull vs Push & Edge Caching", 10, "Cache hit ratio math, cache keys & query normalization, invalidation vs versioned URLs, origin shielding"),
            m("2.3 L4 vs L7 Load Balancing & TLS Termination", 10, "TCP/UDP packet forwarding vs HTTP-aware routing, header/path dispatch, mTLS re-encryption, sticky session risks"),
            m("2.4 Balancing Algorithms & Active Health Checks", 9, "Round-robin, least connections, EWMA latency, IP hash, readiness vs liveness probes & graceful draining"),
            m("2.5 Consistent Hashing & Virtual Nodes", 11, "Hash ring partitioning, minimizing key remapping on node churn, virtual nodes for uniform skew smoothing"),
            m("2.6 Reverse Proxies, API Gateways & Zero-Downtime Rollouts", 9, "Ingress aggregation, connection pooling, blue-green/canary splits, shadow traffic & circuit edge limits"),
        )
        3 -> listOf(
            m("3.1 REST Resource Modeling, Verbs & Status Semantics", 9, "Hierarchical URIs, safe/idempotent contracts, PATCH merge vs JSON patch, HATEOAS limits & versioning strategies"),
            m("3.2 Pagination, Filtering & Idempotency Keys", 10, "Offset vs cursor/keyset pagination, stable sort tie-breakers, Idempotency-Key deduplication for retry-safe POST"),
            m("3.3 GraphQL Schemas, Resolvers & N+1 Mitigation", 10, "Client-driven selection sets, over/under-fetching trade-offs, DataLoader batching, query depth/cost limits"),
            m("3.4 gRPC, HTTP/2 & Protobuf Binary Contracts", 10, "IDL schema evolution & field numbers, unary vs bidirectional streaming, low-latency internal service meshes"),
            m("3.5 Real-Time Push: Polling, SSE & WebSockets", 10, "Short/long polling overhead, Server-Sent Events one-way streams, WebSocket upgrades, sticky routing & heartbeats"),
            m("3.6 Webhooks, Async Callbacks & API Evolution", 9, "Signature HMAC verification, exponential retry schedules, replay protection, deprecation headers & backward compat"),
        )
        4 -> listOf(
            m("4.1 Relational ACID vs NoSQL Data Models", 10, "Normalization & joins, document/key-value/wide-column/graph trade-offs, access-pattern-driven schema design"),
            m("4.2 B-Trees, LSM-Trees & Indexing Internals", 10, "Read-optimized B+Trees vs write-optimized WAL/MemTable/SSTable compaction, composite index leftmost prefix"),
            m("4.3 Leader-Follower Replication & Replication Lag", 10, "Sync vs semi-sync vs async trade-offs, read-your-writes, monotonic reads, failover promotion & split-brain"),
            m("4.4 Multi-Leader & Leaderless Replication Topologies", 9, "Cross-region writes, conflict detection with vector clocks/LWW, sloppy quorums & hinted handoff"),
            m("4.5 Horizontal Sharding & Partition Key Selection", 10, "Range vs hash vs directory partitioning, hotspot/celebrity keys, salt suffixes, cross-shard join/transaction pain"),
            m("4.6 Online Resharding, Backups & Schema Migrations", 9, "Dual-write expand-and-contract pattern, chunk backfill, point-in-time recovery (PITR), zero-lock DDL"),
        )
        5 -> listOf(
            m("5.1 Cache Placement & Locality Layers", 9, "Browser/CDN/reverse-proxy/in-process L1/distributed L2 Redis, network hop budgets & hit-rate math"),
            m("5.2 Cache Patterns: Cache-Aside, Read/Write-Through, Write-Back", 11, "Lazy load misses, DB-cache race conditions, write-behind durability risk, write-around for write-heavy logs"),
            m("5.3 Eviction Policies, Expiration & Memory Sizing", 9, "LRU/LFU/FIFO/TinyLFU mechanics, active vs lazy TTL expiry, Redis maxmemory fragmentation & big-key hazards"),
            m("5.4 Cache Stampede, Penetration & Avalanche Defense", 10, "Mutex/singleflight coalescing, probabilistic early refresh, Bloom filters for negative lookups, TTL jitter"),
            m("5.5 Redis Data Structures & Atomic Operations", 10, "Strings/Hashes/Lists/Sets/Sorted Sets/HyperLogLog/Bitmaps, Lua scripts, MULTI/EXEC & pub-sub semantics"),
            m("5.6 Redis Scaling: Sentinel, Cluster & Hot-Key Mitigation", 9, "16384 hash slots, gossip cluster routing, read replicas, local L1 caching & replicated hot-key prefixes"),
        )
        6 -> listOf(
            m("6.1 Queue vs Log Brokers: RabbitMQ vs Kafka", 10, "Smart-broker/dumb-consumer push acks vs immutable append-only log pull offsets, retention & replayability"),
            m("6.2 Topics, Partitions, Keys & Consumer Groups", 10, "Per-partition ordering guarantee, partition-to-consumer rebalancing, throughput scaling & hot partition skew"),
            m("6.3 Delivery Guarantees: At-Most, At-Least & Exactly-Once", 10, "Commit timing vs processing, idempotent consumers, transactional outbox pattern, Kafka EOS boundaries"),
            m("6.4 Pub-Sub Fanout, Routing & Event Schemas", 9, "Topic/header routing, competing consumers vs broadcast fanout, Avro/Protobuf schema registry evolution"),
            m("6.5 Retries, Exponential Backoff & Dead-Letter Queues", 9, "Transient vs poison-pill errors, delayed retry topics, DLQ inspection/redrive tooling & alert thresholds"),
            m("6.6 Backpressure, Consumer Lag & Flow Control", 9, "Bounded buffers, prefetch windows, reactive pull pacing, lag SLO monitoring & autoscaling workers"),
        )
        7 -> listOf(
            m("7.1 Network Partitions, CAP Theorem & PACELC", 10, "Realities of asynchronous networks, CP vs AP behavior under partition, latency vs consistency in normal mode"),
            m("7.2 Consistency Spectrum: Linearizable to Eventual", 10, "Strong linearizability, sequential/causal/session guarantees, stale reads & application-level compensation"),
            m("7.3 Quorum Reads/Writes (R + W > N) & Edge Cases", 10, "Dynamo-style tunability, overlap invariant, sloppy quorum caveats, read repair & Merkle-tree anti-entropy"),
            m("7.4 Consensus Protocols: Raft Intuition & Leader Election", 10, "Terms, heartbeats, randomized election timeouts, log replication commit rule, majority quorum safety"),
            m("7.5 Distributed Locks, Fencing Tokens & Lease Pitfalls", 9, "GC pause expiry bugs, monotonic fencing tokens checked by storage, Redlock debates & ZooKeeper/etcd leases"),
            m("7.6 Clocks, Ordering & Logical Time", 9, "NTP drift hazards, Lamport timestamps, vector clocks for causality, TrueTime uncertainty intervals"),
        )
        8 -> listOf(
            m("8.1 Three Pillars: Logs, Metrics & Traces", 9, "Signal strengths & cardinality trade-offs, unifying correlation via trace/request IDs, observability vs monitoring"),
            m("8.2 Structured Logging, Sampling & PII Hygiene", 9, "JSON log fields, severity discipline, tail/rate sampling for high QPS, redacting secrets/tokens & retention tiers"),
            m("8.3 Metrics Design: Counters, Gauges, Histograms", 10, "Prometheus pull model, RED (Rate/Errors/Duration) & USE methods, PromQL rates, quantile aggregation pitfalls"),
            m("8.4 Distributed Tracing, Context Propagation & OpenTelemetry", 10, "W3C traceparent headers, spans & parent-child DAGs, baggage overhead, head vs tail-based sampling"),
            m("8.5 SLIs, SLOs, Error Budgets & Burn-Rate Alerts", 10, "User-centric availability/latency SLIs, multi-window burn alerts, reducing alert fatigue & pager runbooks"),
            m("8.6 Profiling, Anomaly Detection & Postmortem Loops", 9, "Continuous CPU/heap flamegraphs, golden-signal dashboards, blameless incident reviews & action-item tracking"),
        )
        9 -> listOf(
            m("9.1 Authentication: Stateful Sessions vs Stateless JWT", 10, "Cookie security flags (HttpOnly/SameSite/Secure), access+refresh token rotation, revocation lists & JWKS"),
            m("9.2 OAuth 2.0, OIDC & Authorization Models", 10, "Auth Code + PKCE flow, ID vs access tokens, RBAC/ABAC/ReBAC policy checks, least-privilege scopes"),
            m("9.3 Rate Limiting Algorithms: Token & Leaky Bucket", 10, "Burst handling, smooth egress shaping, fixed vs sliding window log/counter trade-offs, 429 Retry-After headers"),
            m("9.4 Distributed Rate Limiting at Scale", 10, "Gateway local vs Redis Lua atomic checks, race conditions, eventual sync trade-offs, user/IP/API-key tiers"),
            m("9.5 Defense-in-Depth: Edge, Injection & SSRF", 9, "WAF/DDoS mitigation, parameterized queries, output encoding, SSRF allowlists, CSRF tokens & CORS hygiene"),
            m("9.6 Secrets, Encryption in Transit/Rest & Audit Trails", 9, "TLS everywhere, KMS envelope encryption, key rotation, password hashing (Argon2/bcrypt), immutable audit logs"),
        )
        10 -> listOf(
            m("10.1 Service Boundaries, Decomposition & Data Ownership", 9, "Bounded contexts, database-per-service rule, chatty call anti-patterns, modular monolith vs microservices"),
            m("10.2 Timeouts, Retries, Jitter & Retry Amplification", 10, "Connect/read deadlines, deadline propagation, exponential backoff with full jitter, retry budget caps"),
            m("10.3 Circuit Breakers & State Transitions", 10, "Closed/Open/Half-Open thresholds, sliding error windows, fast-fail fallback responses, probe recovery tuning"),
            m("10.4 Bulkheads, Load Shedding & Graceful Degradation", 9, "Thread/connection pool isolation, priority admission control, stale-cache fallbacks, feature-flag kill switches"),
            m("10.5 Distributed Transactions: 2PC vs Saga Pattern", 10, "2PC blocking/coordinator SPOF, choreography vs orchestration sagas, compensating actions & semantic locks"),
            m("10.6 Service Discovery, Sidecars & Chaos Engineering", 9, "DNS/registry discovery, Envoy mesh mTLS/observability, fault injection drills, game days & blast radius limits"),
        )
        11 -> listOf(
            m("11.1 URL Shortener: Requirements, Scale & Data Model", 9, "100:1 read/write ratio, short-code length math, 301 vs 302 analytics trade-offs, TTL expiration cleanup"),
            m("11.2 Base62 Encoding, Counter Ranges & Collision Control", 10, "62^7 capacity, Snowflake/Zookeeper range allocators, MD5/SHA truncation collisions, Bloom filter checks"),
            m("11.3 URL Shortener: Caching, Hot Links & Analytics", 9, "CDN/Redis redirect acceleration, async click-stream Kafka pipeline, rate limits & phishing/abuse checks"),
            m("11.4 Chat App: Connection Gateway & Message Lifecycle", 10, "Stateful WebSocket tier, session-to-gateway registry, ACK states (sent/delivered/read), offline push fanout"),
            m("11.5 Chat App: Group Fanout, Ordering & Storage", 11, "Small vs mega-group fanout, per-conversation monotonic sequence IDs, Cassandra/ScyllaDB partition keys"),
            m("11.6 Chat App: Presence, Sync & Multi-Device Consistency", 9, "Heartbeat TTLs, fanout throttling for online indicators, cursor-based sync on reconnect, E2EE key trade-offs"),
        )
        12 -> listOf(
            m("12.1 Video Streaming: Upload Pipeline & Chunked Ingestion", 9, "Presigned object-storage URLs, resumable multipart uploads, virus/metadata validation, raw source durability"),
            m("12.2 Video Transcoding DAG & Adaptive Bitrate (HLS/DASH)", 11, "Segment splitting, codec/resolution ladder (360p-4K), manifest playlists, parallel worker pool & GPU trade-offs"),
            m("12.3 Video Delivery: CDN Tiering & Playback Telemetry", 10, "Edge popularity caching, mid-tier origin shields, seek/buffer prefetching, ABR switching & QoE beacons"),
            m("12.4 News Feed: Graph Model, Ranking & Requirements", 9, "Follow graph storage, celebrity skew, chronological vs ML-ranked assembly, strict p99 feed latency target"),
            m("12.5 Fanout-on-Write vs Fanout-on-Read (Hybrid Model)", 11, "Push to follower inbox caches, pull for mega-accounts, bounding write amplification & cache eviction"),
            m("12.6 News Feed: Pagination, Deduplication & Media Integration", 9, "Cursor tokens across merged feeds, privacy/block filters at read time, CDN thumbnail hydration & cache warming"),
        )
        else -> null
    }

    private fun kotlinAndroid(chapter: Int): List<DeepLearnSubModule>? = when (chapter) {
        1 -> listOf(
            m("1.1 Kotlin Compilation Pipeline, JVM Interop & Entry", 8, "kotlinc to JVM bytecode, top-level main/functions, Java interop annotations, Kotlin stdlib & expression style"),
            m("1.2 val vs var, Immutability & Type Inference", 9, "Read-only references vs immutable objects, compile-time const val, literal types, numeric explicit conversions"),
            m("1.3 Nullability Type System: Nullable vs Non-Null Types", 10, "Compile-time null safety, platform types (T!) from Java, avoiding NPEs at API boundaries"),
            m("1.4 Safe Calls (?.), Elvis (?:) & Guard Idioms", 10, "Chained safe navigation, default fallback & early return/throw with Elvis, let for scoped non-null work"),
            m("1.5 Not-Null Assertion (!!), lateinit & Safe Casts", 10, "Why !! is a smell, lateinit lifecycle checks, is/!is vs as/as? safe casts, class cast pitfalls"),
            m("1.6 Smart Casts, Strings & Structural Equality", 10, "Compiler flow-sensitive smart casts, mutable-property limits, == (equals) vs === (identity), raw strings & templates"),
        )
        2 -> listOf(
            m("2.1 if as an Expression & Branch Exhaustiveness", 9, "Value-returning if/else replacing ternary, block last-expression return, common supertype inference"),
            m("2.2 when Expressions, Pattern Checks & Guarded Matching", 11, "Multi-value branches, in/is range & type checks, argument-less when, exhaustive matching over enums/sealed"),
            m("2.3 Ranges, Progressions & Membership Operators", 9, "Inclusive .., half-open ..< / until, downTo, step progressions, IntRange vs CharRange & performance"),
            m("2.4 Iteration Idioms: for, withIndex, while & Labels", 10, "Destructuring loops, indices vs withIndex, labeled break/continue, do-while semantics"),
            m("2.5 Exceptions as Expressions & Nothing Type", 9, "try/catch/finally returning values, unchecked exception philosophy, Nothing return for fail/error() helpers"),
            m("2.6 Boolean Logic, Short-Circuiting & Early Returns", 9, "Lazy &&/|| evaluation, guard clauses reducing nesting, check/require preconditions & readable validation"),
        )
        3 -> listOf(
            m("3.1 Function Signatures, Default & Named Arguments", 10, "Single-expression functions, avoiding Java overload explosion, @JvmOverloads, named args at call sites"),
            m("3.2 Top-Level, Local Functions & Varargs", 9, "File-level utility hygiene, encapsulating helpers with local functions, vararg & spread (*) operator"),
            m("3.3 Extension Functions & Extension Properties", 11, "Static dispatch on declared receiver type, bytecode static methods, nullable receivers, shadowing member rules"),
            m("3.4 Higher-Order Functions, Lambdas & Function Types", 10, "Trailing lambda syntax, implicit it parameter, callable references (::fn), non-mutating functional APIs"),
            m("3.5 inline, noinline, crossinline & Return Semantics", 10, "Eliminating lambda object allocation, non-local returns from inline blocks, crossinline constraints"),
            m("3.6 Infix Functions, Operator Overloading & DSL Basics", 9, "Single-parameter infix readability, plus/get/invoke conventions, lambdas with receiver (T.() -> Unit)"),
        )
        4 -> listOf(
            m("4.1 Classes, Primary/Secondary Constructors & init Blocks", 10, "Property-in-constructor syntax, initialization order, custom getters/setters, backing field keyword & visibility"),
            m("4.2 Inheritance, Interfaces & Abstract Classes", 10, "Closed-by-default final classes, open/override discipline, interface default methods, diamond resolution"),
            m("4.3 Data Classes: Copy, Equality & Destructuring", 10, "Auto-generated equals/hashCode/toString/copy/componentN, shallow copy pitfalls, body-property exclusion"),
            m("4.4 Sealed Classes, Sealed Interfaces & State Modeling", 11, "Restricted compile-time hierarchies, exhaustive when UI/Result states, multi-hierarchy sealed interfaces"),
            m("4.5 object Singletons, Companion Objects & Anonymous", 9, "Thread-safe class-loader singleton, companion factories/constants, object expressions for callbacks"),
            m("4.6 Enum Classes, Value Classes & Nested vs Inner", 9, "Enums with properties/methods, @JvmInline value class type safety, inner implicit outer reference leak risk"),
        )
        5 -> listOf(
            m("5.1 Read-Only vs Mutable Collections & Creation APIs", 9, "List/Set/Map interface contracts, mutable exposure pitfalls, buildList/buildMap & defensive copying"),
            m("5.2 Core Transformations: map, filter, flatMap & fold", 10, "Chaining purity, mapNotNull/filterIsInstance, fold vs reduce empty-collection safety, associate/partition"),
            m("5.3 Grouping, Sorting & Aggregate Queries", 9, "groupBy vs groupingBy().eachCount(), compareBy multi-key comparators, zip/windowed/chunked"),
            m("5.4 Eager Collections vs Lazy Sequences", 10, "Intermediate list allocations, horizontal vs vertical evaluation, terminal triggers, when Sequence beats List"),
            m("5.5 Scope Functions: let, run, with, apply & also", 11, "Receiver (this) vs argument (it), return object vs lambda result, canonical selection matrix"),
            m("5.6 Avoiding Scope Nesting & Destructuring Idioms", 9, "Readability thresholds, shadowing this/it bugs, Pair/Triple vs named data classes, takeIf/takeUnless"),
        )
        6 -> listOf(
            m("6.1 Generic Classes, Functions & Type Bounds", 9, "Invariant defaults, upper bounds (T : Comparable<T>), multiple where constraints, recursive generics"),
            m("6.2 Declaration-Site Variance: out (Covariant) & in", 11, "PECS mapped to Kotlin Producer<out T> / Consumer<in T>, why List<out E> accepts subtypes, variance safety rules"),
            m("6.3 Use-Site Variance & Star Projections (*)", 9, "Copying MutableList<out T> to MutableList<in T>, star projection unknown bounds, raw-type safety"),
            m("6.4 Type Erasure & Inline reified Type Parameters", 10, "JVM runtime erasure limits, inline reified enabling T::class and safe is T checks, startActivity/JSON helpers"),
            m("6.5 Property Delegation: lazy, observable & vetoable", 10, "ReadOnlyProperty/ReadWriteProperty contract, lazy thread-safety modes (SYNCHRONIZED/NONE), map delegation"),
            m("6.6 Class Delegation (by) & Custom Delegates", 9, "Composition over inheritance forwarding, decorator wrappers, operator getValue/setValue & KProperty metadata"),
        )
        7 -> listOf(
            m("7.1 Suspend Functions & Continuation-Passing Intuition", 10, "Non-blocking suspension vs thread blocking, CPS state-machine compilation, main-safe suspend contracts"),
            m("7.2 Coroutine Builders: launch, async & withContext", 10, "Fire-and-forget Job vs Deferred<T>, sequential vs parallel async decomposition, switching contexts cleanly"),
            m("7.3 Dispatchers & Threading Hygiene", 9, "Main/IO/Default/Unconfined pools, CPU vs blocking I/O sizing, never blocking Main, dispatcher injection for tests"),
            m("7.4 Structured Concurrency: Scopes & Job Trees", 11, "CoroutineScope lifetime ownership, parent waits for children, cancellation propagation, avoiding GlobalScope leaks"),
            m("7.5 Cooperative Cancellation & Non-Cancellable Cleanup", 10, "CancellationException rules, ensureActive/yield checkpoints, try/finally withContext(NonCancellable), timeouts"),
            m("7.6 Exception Handling & SupervisorJob Semantics", 9, "Child failure bubbling, SupervisorJob/supervisorScope isolation, CoroutineExceptionHandler boundaries"),
        )
        8 -> listOf(
            m("8.1 Cold Flows: Builders, Collection & Cancellation", 10, "Lazy execution per collector, flow { emit() } contract, context preservation, flowOn upstream switching"),
            m("8.2 Intermediate & Terminal Flow Operators", 10, "map/filter/transform/distinctUntilChanged, combine vs zip vs flatMapLatest, catch/onCompletion/retry"),
            m("8.3 Backpressure & Timing: debounce, buffer & conflate", 10, "Search input debounce, dropping stale intermediates with conflate/collectLatest, buffer capacity strategies"),
            m("8.4 Hot Streams: StateFlow vs SharedFlow Internals", 11, "Conflated current value replay=1, one-shot event buffering, extraBufferCapacity & DROP_OLDEST overflow"),
            m("8.5 Bridging Cold to Hot with stateIn & shareIn", 9, "SharingStarted.WhileSubscribed(5000), Eagerly vs Lazily trade-offs, surviving configuration changes"),
            m("8.6 Lifecycle-Aware Collection in Android & Compose", 9, "repeatOnLifecycle(STARTED), collectAsStateWithLifecycle, one-off UI events & preventing duplicate execution"),
        )
        9 -> listOf(
            m("9.1 Declarative Mental Model & @Composable Functions", 9, "UI = f(state), Compose compiler plugin transformation, Composer slot table, idempotent composable rules"),
            m("9.2 State, remember & rememberSaveable", 10, "MutableState snapshot tracking, surviving recomposition vs config change/process death, derivedStateOf"),
            m("9.3 State Hoisting & Unidirectional Data Flow (UDF)", 10, "Stateless reusable components, state down/events up, ViewModel/store ownership & single source of truth"),
            m("9.4 Recomposition Scopes, Stability & Skipping", 11, "Strong skipping & parameter stability (@Immutable/@Stable), positional memoization, key() in loops"),
            m("9.5 Modifiers: Chaining Order, Sizing & Custom Draws", 10, "Sequential wrapper constraints, padding/background/clickable order, Modifier.Node basics & intrinsic sizing"),
            m("9.6 Side-Effect APIs in Compose", 9, "LaunchedEffect, DisposableEffect, SideEffect, rememberUpdatedState, rememberCoroutineScope & pitfalls"),
        )
        10 -> listOf(
            m("10.1 Core Layout Primitives: Row, Column & Box", 9, "Arrangement vs Alignment, weight modifiers, BoxScope overlays, avoiding deep unnecessary nesting"),
            m("10.2 LazyColumn, LazyRow & Recycling Performance", 10, "On-demand item composition, stable key/contentType params, stickyHeader, LazyListState programmatic scroll"),
            m("10.3 Material 3 Design System, Themes & Typography", 10, "ColorScheme roles, dynamic color, Typography scale, Shapes, surface tonal elevation & dark mode parity"),
            m("10.4 Scaffold, TopAppBar, Sheets & Responsive Insets", 10, "innerPadding contract, edge-to-edge WindowInsets/imePadding, Snackbars, ModalBottomSheet & adaptive panes"),
            m("10.5 Navigation Compose & Type-Safe Route Arguments", 10, "NavHost/NavController graph, back-stack popUpTo/launchSingleTop, nested graphs, deep links & state scoping"),
            m("10.6 Screen State Architecture, Animations & Accessibility", 9, "Sealed UiState modeling, AnimatedVisibility/animateContentSize, semantics/contentDescription & touch targets"),
        )
        11 -> listOf(
            m("11.1 OkHttp Client Architecture, Interceptors & Timeouts", 10, "Connection pool reuse, auth/logging interceptors, retry policies, suspend enqueue bridges & cancellation"),
            m("11.2 JSON Parsing, Retrofit/Ktor & Error Modeling", 10, "kotlinx.serialization/org.json type safety, DTO-to-domain mapping, sealed network Result & HTTP status mapping"),
            m("11.3 Room / SQLite Persistence & Migrations", 11, "Entities/DAOs/Database singletons, Flow reactive queries, indexes/foreign keys, schema exports & safe migrations"),
            m("11.4 DataStore vs SharedPreferences & Secure Storage", 9, "Async corruption-safe DataStore, blocking prefs ANR risks, EncryptedSharedPreferences/Keystore basics"),
            m("11.5 Offline-First Repository Pattern & Sync Policies", 10, "Single source of truth local DB, cache-then-network freshness, optimistic writes & conflict resolution"),
            m("11.6 WorkManager, Foreground Services & Battery Limits", 9, "Deferrable guaranteed work constraints, exponential backoff, periodic minimums, Doze & Android 14+ service types"),
        )
        12 -> listOf(
            m("12.1 Unit Testing Pure Domain Logic with JUnit", 9, "Arrange-Act-Assert structure, parameterized tests, boundary/null edge coverage, deterministic fakes vs mocks"),
            m("12.2 Testing Coroutines & Flows with Turbine/TestScheduler", 11, "runTest virtual time, StandardTestDispatcher vs Unconfined, advanceUntilIdle, testing StateFlow emissions"),
            m("12.3 Compose UI Testing & Screenshot Verification", 9, "createComposeRule semantic assertions, testTag restraint, idling resources, verifying dark/font-scale layouts"),
            m("12.4 Debugging, Layout Inspector & StrictMode Diagnostics", 10, "Conditional breakpoints, recomposition counts, Memory Profiler leak hunting (LeakCanary), main-thread I/O traps"),
            m("12.5 Build Flavors, R8 Shrinking & ProGuard Keep Rules", 10, "Debug vs release variants, BuildConfig flags, R8 minification/resource shrinking, reflection keep rules & mapping"),
            m("12.6 App Signing, Play Release Tracks & Crash Observability", 9, "Keystore/AAB signing security, baseline profiles startup speed, staged rollouts, ANR/crash symbolication"),
        )
        else -> null
    }
}
