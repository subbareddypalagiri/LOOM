package com.chevi.app.learn

/**
 * Built-in B.Tech catalog covering Cloud/DevOps, Cybersecurity/Cryptography,
 * and Digital Electronics/Embedded Systems with deep sub-module breakdowns.
 */
object BTechCloudSecEceCatalog {

    private fun m(title: String, mins: Int, focus: String) =
        DeepLearnSubModule(0, title, mins, focus)

    val templates: List<MasterSyllabusTemplate> = listOf(
        MasterSyllabusTemplate(
            id = "cloud_devops",
            displayTitle = "Cloud, Docker & Kubernetes",
            aliases = setOf(
                "cloud computing",
                "devops",
                "docker",
                "kubernetes",
                "aws",
                "cloud",
            ),
            chapters = listOf(
                LearnChapter(
                    1,
                    "Cloud Fundamentals: IaaS, PaaS, SaaS & Shared Responsibility",
                    "NIST 5-4-3 Model, Virtualization Hypervisors, IaaS/PaaS/SaaS/FaaS, Public/Private/Hybrid/Multi-Cloud, Regions & Availability Zones, Shared Responsibility Matrix, CapEx vs OpEx, SLA/SLO/SLI",
                    false,
                    "Physical Data Center -> Type-1 Hypervisor -> IaaS (EC2/VPC) -> PaaS (App Platform) -> SaaS (Managed App) -> Shared Responsibility Boundary",
                    "IaaS PaaS SaaS shared responsibility model cloud diagram",
                ),
                LearnChapter(
                    2,
                    "Linux Shell, Networking & Permissions for DevOps",
                    "FHS Layout, POSIX Permissions (rwx/SUID/SGID/Sticky), systemd & journalctl, Signals & Processes, Pipelines/awk/sed/jq, TCP/UDP/DNS/TLS Tools (ip, ss, dig, curl), SSH Keys & Tunneling",
                    false,
                    "SSH Client -> sshd Auth -> Bash Pipeline (grep/awk/jq) -> systemd Service Unit -> Linux Socket/Netfilter -> journalctl Logs",
                    "Linux networking stack and systemd process architecture diagram",
                ),
                LearnChapter(
                    3,
                    "Git Branching, Rebasing & GitOps Workflows",
                    "Content-Addressable Object Graph (blob/tree/commit/tag), Three Trees, Merge vs Rebase vs Cherry-Pick, Reflog & Recovery, Trunk-Based vs GitFlow, Signed Commits, ArgoCD/Flux GitOps Reconciliation",
                    false,
                    "Developer PR -> Protected Main Branch -> CI Build & Push Immutable Tag -> GitOps Config Repo -> ArgoCD Sync Loop -> Target Cluster State",
                    "GitOps continuous delivery workflow ArgoCD architecture diagram",
                ),
                LearnChapter(
                    4,
                    "Docker Architecture: Namespaces, cgroups & Images",
                    "dockerd, containerd, runc & OCI Runtime Spec, Linux Namespaces (pid/net/mnt/ipc/uts/user), cgroups v2 Limits & OOM Killer, OverlayFS Union Layers, Image Digests & Content Trust, Rootless Containers",
                    false,
                    "Docker CLI -> dockerd Daemon -> containerd -> runc (OCI) -> Namespaces + cgroups v2 -> OverlayFS Lower/Upper/Merged Mount",
                    "Docker architecture containerd runc namespaces cgroups OverlayFS diagram",
                ),
                LearnChapter(
                    5,
                    "Multi-Stage Dockerfiles, Volumes & Compose",
                    "BuildKit Layer Caching, Multi-Stage Minimal/Distroless Images, ENTRYPOINT vs CMD & PID 1 Signals, Non-Root USER, Named Volumes vs Bind Mounts vs tmpfs, Bridge Networks, Docker Compose Dependencies & Healthchecks",
                    false,
                    "Builder Stage (SDK/Compile) -> Artifact COPY -> Distroless Runtime Stage -> Non-Root PID 1 (tini) -> Named Volume + User Bridge Network",
                    "Docker multi-stage build and Compose networking diagram",
                ),
                LearnChapter(
                    6,
                    "Kubernetes Core: Pods, ReplicaSets & Deployments",
                    "Control Plane (kube-apiserver/etcd/scheduler/controller-manager), Worker (kubelet/kube-proxy/CRI), Pod Pause Container, Readiness/Liveness/Startup Probes, ReplicaSets, Deployment RollingUpdate & Rollback",
                    false,
                    "kubectl Apply -> kube-apiserver -> etcd Persist -> Scheduler Bind Node -> kubelet + CRI Start Pod -> Deployment Controller Reconcile",
                    "Kubernetes control plane worker node Pod Deployment architecture diagram",
                ),
                LearnChapter(
                    7,
                    "K8s Services, Ingress, DNS, ConfigMaps & Secrets",
                    "ClusterIP/NodePort/LoadBalancer/Headless Services, kube-proxy iptables vs IPVS, CoreDNS Resolution, Ingress Controllers & Gateway API, ConfigMap/Secret Volume vs Env Injection, NetworkPolicies & RBAC",
                    false,
                    "External Client -> Ingress Controller (TLS) -> Service ClusterIP (kube-proxy) -> Endpoints Slice -> Ready Pod -> CoreDNS + Mounted Secret",
                    "Kubernetes Service Ingress CoreDNS traffic flow diagram",
                ),
                LearnChapter(
                    8,
                    "K8s StatefulSets, PV/PVC, HPA & Autoscaling",
                    "StatefulSet Ordinal Identity & Headless DNS, StorageClass Dynamic Provisioning, PV/PVC/Reclaim Policies & CSI, Taints/Tolerations/Affinity/PDB, HPA/VPA Metrics Pipeline, Cluster Autoscaler & Karpenter",
                    false,
                    "StatefulSet (web-0/1/2) -> volumeClaimTemplate (PVC) -> StorageClass (CSI) -> EBS/PD Volume -> Metrics Server -> HPA Replica Scale",
                    "Kubernetes StatefulSet PV PVC StorageClass HPA autoscaling diagram",
                ),
                LearnChapter(
                    9,
                    "Infrastructure as Code with Terraform",
                    "Declarative HCL, Providers/Resources/Data Sources/Outputs, Dependency DAG & Implicit/Explicit Ordering, Remote State & DynamoDB/GCS Locking, Plan/Apply Lifecycle, Modules & Workspaces, Drift Detection & State Surgery",
                    false,
                    "HCL Config & Modules -> terraform init (Providers) -> Lock Remote State -> terraform plan (DAG Diff) -> terraform apply -> Cloud Provider API",
                    "Terraform IaC execution workflow remote state locking diagram",
                ),
                LearnChapter(
                    10,
                    "CI/CD Pipelines: GitHub Actions, Blue-Green & Canary",
                    "GitHub Actions Workflows/Jobs/Steps/Runners, Matrix Builds & Caching, OIDC Federated Auth (Keyless Cloud Access), Artifact Signing & SBOM, Blue-Green Switchover, Canary Progressive Delivery & Automated Rollback",
                    false,
                    "Git Push/PR -> Runner (Lint/Unit/SAST) -> Build & Scan Image -> OIDC Auth -> Deploy Canary (5% -> 25% -> 100%) -> SLO Gate or Rollback",
                    "CI CD pipeline GitHub Actions blue green canary deployment diagram",
                ),
                LearnChapter(
                    11,
                    "Cloud Compute, Storage & VPC Networking (AWS/GCP)",
                    "EC2/GCE Instance Families & Spot/Preemptible, S3/GCS Object Storage Consistency & Lifecycle, EBS/Block vs EFS/NFS, VPC CIDR/Subnets/Route Tables/IGW/NAT, Security Groups vs NACLs, VPC Peering & Transit Gateway",
                    false,
                    "Internet Gateway -> Public Subnet (ALB + NAT GW) -> Private Subnet (EC2/ECS) -> Security Group Stateful Filter -> VPC Endpoint -> S3/RDS",
                    "AWS VPC public private subnet NAT gateway architecture diagram",
                ),
                LearnChapter(
                    12,
                    "Serverless, Managed Queues & FinOps Cost Control",
                    "Lambda/Cloud Functions Execution Environments, Cold Starts & SnapStart/Provisioned Concurrency, API Gateway Integration, SQS/SNS/Pub-Sub/EventBridge Patterns, DLQ & Idempotency, Tagging, Rightsizing & Reserved/Savings Plans",
                    false,
                    "Client -> API Gateway -> Lambda (Execution Sandbox) -> SQS Queue (Visibility Timeout) -> Worker Pool / DLQ -> CloudWatch & FinOps Cost Explorer",
                    "Serverless event driven architecture API Gateway Lambda SQS DLQ diagram",
                ),
                LearnChapter(
                    13,
                    "Observability: Prometheus, Grafana, OpenTelemetry & SRE",
                    "Three Pillars (Metrics/Logs/Traces), Prometheus Pull Model & PromQL, Histogram Quantiles vs Summaries, Grafana Dashboards & Alertmanager, OpenTelemetry SDK/Collector/W3C TraceContext, SLIs/SLOs/Error Budgets & Postmortems",
                    false,
                    "App (OTel SDK) -> OTel Collector -> Prometheus (Metrics) / Tempo (Traces) / Loki (Logs) -> Grafana Dashboard -> Alertmanager -> On-Call SLO Burn",
                    "Observability stack Prometheus Grafana OpenTelemetry architecture diagram",
                ),
            ),
        ),
        MasterSyllabusTemplate(
            id = "cyber_crypto",
            displayTitle = "Cybersecurity & Cryptography",
            aliases = setOf(
                "cybersecurity",
                "cyber security",
                "cryptography",
                "infosec",
                "network security",
                "ethical hacking",
            ),
            chapters = listOf(
                LearnChapter(
                    1,
                    "CIA Triad, Threat Modeling, STRIDE & Attack Surfaces",
                    "Confidentiality/Integrity/Availability, AAA Framework, Defense in Depth, Attack Trees & Kill Chain, MITRE ATT&CK Tactics, STRIDE Enumeration, DREAD/CVSS Risk Scoring, Trust Boundaries & Least Privilege",
                    false,
                    "System Data Flow Diagram -> Trust Boundaries -> STRIDE Threat Enumeration -> CVSS/Likelihood Scoring -> Mitigations -> Residual Risk Register",
                    "STRIDE threat modeling data flow diagram trust boundary",
                ),
                LearnChapter(
                    2,
                    "Classical Ciphers & Information-Theoretic Security",
                    "Substitution vs Transposition, Caesar/Affine/Vigenere/Playfair/Hill, Modular Arithmetic mod 26, Frequency Analysis & Kasiski Examination, Kerckhoffs's Principle, One-Time Pad (OTP), Shannon Perfect Secrecy & Entropy",
                    false,
                    "Plaintext -> Secret Key Stream -> Classical/OTP Transform -> Ciphertext -> Cryptanalysis (Frequency / Kasiski / Known-Plaintext) -> Keyspace Exhaustion",
                    "Shannon perfect secrecy one time pad encryption diagram",
                ),
                LearnChapter(
                    3,
                    "Symmetric Encryption: AES, ChaCha20 & GCM Modes",
                    "Confusion & Diffusion, SPN vs Feistel Networks, AES-128/192/256 Rounds (SubBytes/ShiftRows/MixColumns/AddRoundKey), ChaCha20 ARX Stream Cipher, ECB/CBC/CTR/GCM Modes, AEAD & Poly1305, IV/Nonce Reuse Disasters & Padding Oracles",
                    false,
                    "Plaintext + AAD + Unique Nonce -> AES-GCM (CTR Encrypt + GHASH) -> Ciphertext + Auth Tag -> Receiver Verify Tag First -> Plaintext",
                    "AES GCM authenticated encryption mode block diagram",
                ),
                LearnChapter(
                    4,
                    "Cryptographic Hashing, HMAC, Argon2 & Salting",
                    "Preimage/Second-Preimage/Collision Resistance, Birthday Paradox Bounds, Merkle-Damgard vs Sponge (SHA-256 vs SHA-3), Length Extension Attacks, HMAC Construction, Password KDFs (PBKDF2/scrypt/Argon2id), Per-User Salt & Pepper",
                    false,
                    "Password + Random Salt -> Argon2id (Memory-Hard Lanes & Iterations) -> Stored Hash String -> Login Constant-Time Verify (HMAC/Digest)",
                    "HMAC SHA-256 Merkle Damgard vs Argon2 password hashing diagram",
                ),
                LearnChapter(
                    5,
                    "Asymmetric Crypto: RSA, ECC & Diffie-Hellman",
                    "Trapdoor One-Way Functions, RSA Keygen/Euler Totient/CRT Speedup, RSA-OAEP vs Textbook RSA Vulnerabilities, Diffie-Hellman Key Exchange & MitM, Elliptic Curve Group Law & ECDHE (Curve25519), Quantum Threat (Shor/Grover)",
                    false,
                    "Alice Ephemeral (a, aG) <-> Public Channel <-> Bob Ephemeral (b, bG) -> Shared Secret (abG) -> HKDF -> Symmetric Session Keys",
                    "ECDH elliptic curve Diffie Hellman key exchange diagram",
                ),
                LearnChapter(
                    6,
                    "PKI, Digital Signatures, X.509 & TLS Handshake",
                    "RSA-PSS & EdDSA/ECDSA Nonce Risks, X.509 Certificate Fields & Chain of Trust, Root/Intermediate CAs, CRL/OCSP Stapling & CT Logs, TLS 1.3 1-RTT Handshake & Forward Secrecy, ALPN/SNI & mTLS Service Identity",
                    false,
                    "ClientHello (ECDHE Share) -> ServerHello + Cert Chain + CertVerify -> Verify CA/CT/OCSP -> HKDF Traffic Keys -> Encrypted HTTP/2 Application Data",
                    "TLS 1.3 handshake sequence diagram X.509 certificate chain",
                ),
                LearnChapter(
                    7,
                    "Authentication, Sessions, OAuth 2.0, OIDC & JWT",
                    "Stateful Session Cookies (HttpOnly/Secure/SameSite), MFA (TOTP/FIDO2/WebAuthn), OAuth 2.0 Authorization Code + PKCE Flow, OIDC ID Token & Discovery, JWT Header/Payload/Signature Attacks (alg none/kid/confusion), Refresh Token Rotation",
                    false,
                    "User Agent -> Auth Server (/authorize + PKCE S256) -> Auth Code -> Back-Channel /token (code_verifier) -> Access JWT + ID Token -> Resource API",
                    "OAuth 2.0 Authorization Code PKCE OpenID Connect flow diagram",
                ),
                LearnChapter(
                    8,
                    "Authorization: RBAC, ABAC & Zero Trust Architecture",
                    "AuthN vs AuthZ, DAC/MAC/Bell-LaPadula/Biba Models, RBAC Role Explosion & Hierarchies, ABAC Policies (OPA/Rego) & ReBAC (Zanzibar), Zero Trust Principles (Verify Explicitly/Least Privilege/Assume Breach), Micro-Segmentation & SPIFFE",
                    false,
                    "Workload Request (mTLS SPIFFE ID) -> Policy Enforcement Point (Envoy/Gateway) -> Policy Decision Point (OPA/RBAC+ABAC) -> Allow/Deny + Audit Log",
                    "Zero Trust architecture PEP PDP policy engine diagram",
                ),
                LearnChapter(
                    9,
                    "OWASP Top 10 I: Injection, XSS, CSRF & SSRF",
                    "SQLi (Union/Blind/Time-Based) & Parameterized Queries, Command/LDAP/SSTI Injection, Reflected/Stored/DOM XSS & CSP Nonces, CSRF Tokens & SameSite Defense, SSRF Cloud Metadata Exfiltration (IMDSv2), Output Encoding Contexts",
                    false,
                    "Untrusted HTTP Input -> Missing Validation/Encoding -> Sink (SQL/Shell/DOM/HTTP Client) -> Exploit Impact -> Fix (Prepared Stmt/CSP/Egress Allowlist)",
                    "OWASP XSS CSRF SSRF SQL injection attack and defense diagram",
                ),
                LearnChapter(
                    10,
                    "OWASP Top 10 II: Broken Auth, IDOR & Supply Chain",
                    "BOLA/IDOR Horizontal & Vertical Escalation, Mass Assignment & GraphQL Depth Attacks, Insecure Deserialization Gadget Chains, Security Misconfiguration & CORS Wildcards, Dependency Confusion/Typosquatting, SBOM/SLSA & Code Signing",
                    false,
                    "Attacker Modifies Object ID/Payload -> Missing Ownership Check or Unsafe Deserialize -> Privilege/Data Leak -> Defense (AuthZ Guard + Signed SBOM)",
                    "Broken object level authorization IDOR and software supply chain diagram",
                ),
                LearnChapter(
                    11,
                    "Network Security: Firewalls, IDS/IPS, VPN & DDoS",
                    "Stateless vs Stateful vs NGFW Inspection, DMZ & Bastion Host Architecture, Snort/Suricata Signature vs Anomaly IDS/IPS, IPsec (AH/ESP/IKEv2) vs WireGuard, Volumetric/Protocol/L7 DDoS & Anycast Scrubbing, DNSSEC & BGP RPKI",
                    false,
                    "External Traffic -> Anycast DDoS Scrubber -> Perimeter Firewall -> DMZ (Reverse Proxy/WAF) -> IDS/IPS Tap -> Internal Segmented VLAN / WireGuard VPN",
                    "Network security perimeter DMZ firewall IDS IPS VPN architecture diagram",
                ),
                LearnChapter(
                    12,
                    "Binary Exploitation, Buffer Overflows & Memory Safety",
                    "Process Memory Layout (Text/Data/Heap/Stack), x86-64 Calling Convention & Saved RIP, Stack Smashing & Shellcode, Format Strings/UAF/Integer Overflows, Defenses (ASLR/DEP-NX/Stack Canaries/RELRO/CFI), ROP Chains & Memory-Safe Rust",
                    false,
                    "Unbounded strcpy Input -> Overwrite Stack Buffer & Canary -> Hijack Saved RIP -> Bypass NX via ROP Gadgets -> Mitigate (ASLR/Canary/Safe Allocator)",
                    "Stack buffer overflow memory layout canary ASLR NX ROP diagram",
                ),
                LearnChapter(
                    13,
                    "Incident Response, Forensics, SIEM & Compliance",
                    "NIST SP 800-61 IR Lifecycle (Prep/Detect/Contain/Eradicate/Recover/Lessons), Log Collection & SIEM Correlation Rules (Sigma/KQL), SOAR Playbooks, Volatility Memory/Disk Forensics & Chain of Custody, SOC 2/ISO 27001/GDPR/DPDP Mapping",
                    false,
                    "Endpoint/Cloud Telemetry -> SIEM Ingestion & Correlation -> Alert Triage -> Containment & Forensics Image -> Eradication & Recovery -> Post-Incident Review",
                    "NIST incident response lifecycle and SIEM SOC architecture diagram",
                ),
            ),
        ),
        MasterSyllabusTemplate(
            id = "digital_embedded",
            displayTitle = "Digital Electronics & Embedded Systems",
            aliases = setOf(
                "digital electronics",
                "digital & embedded",
                "embedded systems",
                "microprocessors",
                "iot",
                "ece",
                "vlsi",
            ),
            chapters = listOf(
                LearnChapter(
                    1,
                    "Boolean Algebra, Logic Gates & De Morgan's Laws",
                    "Number Systems (Bin/Oct/Hex/BCD/Gray), Two's Complement Arithmetic, Boolean Postulates & Duality, Basic & Universal Gates (NAND/NOR Completeness), XOR/XNOR Properties, De Morgan's Theorems, CMOS Gate Delay/Noise Margin/Fan-Out",
                    false,
                    "Truth Table / Spec -> Boolean Expression -> De Morgan Transform -> Universal NAND/NOR Netlist -> CMOS Transistor Gate -> Timing & Power Check",
                    "Logic gates De Morgan theorem NAND universal gate diagram",
                ),
                LearnChapter(
                    2,
                    "K-Maps, SOP/POS Minimization & Don't-Cares",
                    "Canonical Minterms (SOP) & Maxterms (POS), 2/3/4-Variable Gray-Code K-Maps, Prime & Essential Prime Implicants, Don't-Care Conditions (X), Quine-McCluskey Tabular Method, Static-1/Static-0 Hazards & Consensus Terms",
                    false,
                    "Canonical Truth Table (Minterms + Don't-Cares) -> Gray-Code K-Map -> Group Powers of 2 -> Essential Prime Implicants -> Hazard-Free SOP/POS Circuit",
                    "4 variable Karnaugh map SOP POS grouping diagram",
                ),
                LearnChapter(
                    3,
                    "Combinational Circuits: Mux, Decoder, Adders & Comparators",
                    "Half/Full Adders & Ripple-Carry Delay, Carry-Lookahead Adder (CLA P/G Logic), Binary Subtractors & ALU Slice, Multiplexers (Shannon Expansion) & Demux, Decoders & Priority Encoders, Magnitude Comparators & Propagation Glitches",
                    false,
                    "Inputs A, B, Cin -> Generate/Propagate Logic (CLA) or Mux Select Tree -> Zero-State Combinational Path -> Stable Output after t_pd",
                    "Carry lookahead adder and multiplexer decoder block diagram",
                ),
                LearnChapter(
                    4,
                    "Sequential Logic: Latches & SR/JK/D/T Flip-Flops",
                    "Cross-Coupled NOR/NAND SR Latch, Level-Sensitive D Latch vs Edge-Triggered Flip-Flop, Master-Slave D-FF, SR/JK/D/T Characteristic & Excitation Tables, Setup/Hold/Clock-to-Q Timing, Metastability & MTBF Synchronizers",
                    false,
                    "Async Input D -> Setup Window (t_su) -> Rising Clock Edge -> Hold Window (t_h) -> Q Output Valid (t_cq) -> MTBF Double-FF Synchronizer",
                    "Edge triggered D flip flop setup hold timing diagram",
                ),
                LearnChapter(
                    5,
                    "Registers, Counters & FSM (Mealy & Moore Machines)",
                    "SISO/SIPO/PISO/PIPO Shift Registers, Ring & Johnson Counters, Ripple vs Synchronous Up/Down/Mod-N Counters, FSM State Diagrams & Tables, Mealy vs Moore Output Timing, State Minimization, One-Hot vs Binary Encoding & Verilog RTL",
                    false,
                    "Present State Register (D-FFs) -> Next-State Combinational Logic (+ Inputs) -> Clock Edge Update -> Output Logic (Moore: State / Mealy: State+Input)",
                    "Mealy vs Moore finite state machine block diagram",
                ),
                LearnChapter(
                    6,
                    "Memory Technologies: SRAM, DRAM, Flash & EEPROM",
                    "6T SRAM Cell & Cache Usage, 1T1C DRAM Capacitor Refresh & Row/Column Addressing (t_RAS/t_CAS), NOR vs NAND Flash (XIP vs Block Erase), Wear Leveling & FTL, EEPROM Byte-Write Endurance, Memory Address Decoding & Bus Timing",
                    false,
                    "CPU Address Bus -> Chip-Select Decoder -> SRAM (Fast 6T) / DRAM (Refresh Controller) / NOR Flash (XIP Code) / NAND Flash (Block Storage)",
                    "6T SRAM vs 1T1C DRAM cell and Flash memory architecture diagram",
                ),
                LearnChapter(
                    7,
                    "Microcontroller Architecture: ARM Cortex-M & 8051",
                    "Harvard vs Von Neumann Buses, 8051 Core (SFRs/Banks/Ports/External RAM), ARM Cortex-M3/M4 3-Stage Pipeline, Register File (R0-R12/SP/LR/PC/xPSR), Thread vs Handler Modes, NVIC Nested Interrupts, Memory Map & Boot Sequence",
                    false,
                    "Reset Vector (Flash 0x08000000) -> Vector Table Load MSP & PC -> ARM Cortex-M Core (AHB/APB) -> SRAM Stack + Peripherals + NVIC",
                    "ARM Cortex-M4 architecture NVIC bus matrix memory map diagram",
                ),
                LearnChapter(
                    8,
                    "Embedded C, volatile & Bitwise Register Programming",
                    "Memory-Mapped I/O Struct Overlays, Fixed-Width Types (stdint.h), Bitwise Mask/Set/Clear/Toggle Idioms, volatile & const volatile Semantics, Linker Scripts (.text/.rodata/.data/.bss) & Startup Code, Stack Overflow & Endianness",
                    false,
                    "C Source (volatile MMIO) -> Compiler (No Register Caching) -> Linker Script (.data Flash->SRAM Copy) -> Reset_Handler -> main() -> HW Register Write",
                    "Embedded C memory layout linker script Flash SRAM sections diagram",
                ),
                LearnChapter(
                    9,
                    "Timers, PWM, Interrupts & ADC/DAC Interfacing",
                    "Prescaler/ARR/Counter Math, Input Capture & Output Compare, Center/Edge-Aligned PWM & Dead-Time, ISR Latency/Stacking/Tail-Chaining & Debouncing, SAR vs Delta-Sigma ADC, Nyquist Aliasing, Quantization SNR & R-2R/PWM DAC",
                    false,
                    "System Clock -> Timer Prescaler -> ARR Counter -> PWM Compare Pin (Motor/LED) / Trigger ADC Sample-Hold -> SAR Conversion -> DMA/ISR Ring Buffer",
                    "Microcontroller timer PWM and SAR ADC interfacing block diagram",
                ),
                LearnChapter(
                    10,
                    "Serial Protocols: UART, SPI, I2C & CAN Bus",
                    "UART Async Framing/Baud Error/RS-485, SPI Full-Duplex (MOSI/MISO/SCLK/CS) & Modes 0-3, I2C Open-Drain Pull-Ups/7-Bit Addressing/ACK-NACK/Clock Stretching, CAN Differential Signaling/Arbitration/Bit Stuffing & CRC, Logic Analyzer Debug",
                    false,
                    "MCU Peripheral -> UART (TX/RX Async) | SPI (4-Wire Fast Sync) | I2C (SDA/SCL Multi-Drop) | CAN (CANH/CANL Differential Arbitration) -> Sensors/Actuators",
                    "UART SPI I2C CAN bus protocol wiring and timing diagram",
                ),
                LearnChapter(
                    11,
                    "Real-Time Operating Systems (RTOS): Scheduling & FreeRTOS",
                    "Hard/Soft/Firm Real-Time Constraints, Superloop vs Preemptive RTOS, TCB & PendSV Context Switch, RMS & EDF Schedulability Proofs, FreeRTOS Tasks/Queues/Semaphores/Mutexes, Priority Inversion & Inheritance, ISR-Safe FromISR APIs",
                    false,
                    "SysTick Timer Interrupt -> Scheduler (Priority Ready Lists) -> PendSV Context Switch (Save R4-R11) -> Active Task -> Queue/Mutex -> Blocked/Ready State",
                    "FreeRTOS task state machine PendSV context switch diagram",
                ),
                LearnChapter(
                    12,
                    "IoT Protocols: MQTT, BLE, Power Optimization & PCB Basics",
                    "MQTT Broker/Pub-Sub/QoS 0-1-2/LWT/Retain, CoAP vs HTTP vs LoRaWAN, BLE GAP/GATT Services & Characteristics, Deep-Sleep Current Budgets & Duty Cycling, Watchdog Timers & OTA Dual-Bank Updates, Decoupling Caps/Impedance/ESD & EMI PCB Rules",
                    false,
                    "Sensor Node (Sleep -> Wake -> Sample -> BLE/MQTT QoS 1) -> Gateway / Broker -> TLS Cloud Backend -> Dual-Bank Signed OTA Update -> Battery Budget",
                    "IoT MQTT BLE node architecture and PCB decoupling layout diagram",
                ),
            ),
        ),
    )

    fun deepModules(templateId: String, chapterNumber: Int): List<DeepLearnSubModule>? =
        when (templateId) {
            "cloud_devops" -> cloudDevopsModules(chapterNumber)
            "cyber_crypto" -> cyberCryptoModules(chapterNumber)
            "digital_embedded" -> digitalEmbeddedModules(chapterNumber)
            else -> null
        }

    // ─────────────────────────────────────────────────────────────────────────
    // 1. CLOUD, DOCKER & KUBERNETES (13 chapters x 6 sub-modules = 78)
    // ─────────────────────────────────────────────────────────────────────────
    private fun cloudDevopsModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. NIST Cloud Model & Essential Characteristics", 8, "On-demand self-service, broad network access, resource pooling, rapid elasticity, measured service; horizontal vs vertical scaling math"),
            m("2. Hypervisors, Virtualization & Cloud Internals", 10, "Type-1 bare-metal (KVM/Nitro/Hyper-V) vs Type-2, hardware VT-x/AMD-V, SR-IOV networking, noisy neighbor isolation & burst credits"),
            m("3. IaaS vs PaaS vs SaaS vs FaaS Trade-Off Matrix", 10, "Control vs operational overhead across EC2/GCE, App Runner/Cloud Run, SaaS APIs, and Lambda; real migration decision traces"),
            m("4. Regions, Availability Zones & Fault Domains", 9, "AZ fiber latency (<2ms), multi-AZ vs multi-region RTO/RPO, control-plane vs data-plane blast radius, split-brain & egress pricing"),
            m("5. Shared Responsibility Model & Security Failures", 10, "Exact AWS/GCP vs customer boundary per service type; root-cause walkthrough of public S3 buckets, unpatched AMI kernels, and overly broad IAM"),
            m("6. SLA/SLO/SLI Math, CapEx vs OpEx & Exam Q&A", 9, "Composite availability (99.9% x 99.9% = 99.8%), downtime budgets, FinOps unit economics, and 6 B.Tech/cloud architect interview Q&As"),
        )
        2 -> listOf(
            m("1. Linux FHS, Inodes, Hard/Soft Links & Permissions", 10, "Directory tree roles (/etc, /var, /proc, /sys), inode exhaustion vs disk-full traps, chmod octal/symbolic bits, SUID/SGID/sticky bit risks"),
            m("2. Processes, Signals, /proc & Memory Pressure", 10, "fork/exec lifecycle, SIGTERM vs SIGKILL vs SIGHUP graceful reloads, zombie/orphan processes, load average math, /proc/PID/fd & oom_score_adj"),
            m("3. systemd Units, Dependencies & journalctl Traces", 9, "Anatomy of a .service unit (ExecStart, Restart, After/Requires, LimitNOFILE), socket activation, systemctl status debugging, structured journald queries"),
            m("4. Shell Pipelines, Exit Codes & Defensive Bash", 9, "set -euo pipefail, IFS/quoting bugs, stdout/stderr redirection order, high-signal grep/sed/awk/xargs/jq log slicing one-liners"),
            m("5. Linux Networking Stack & Diagnostic Toolkit", 11, "ip addr/route, ss -tulnp, dig +trace, curl -v timing breakdown, tcpdump BPF filters, MTU black-hole/fragmentation & conntrack table exhaustion"),
            m("6. SSH Hardening, Tunneling, Failure Drills & Q&A", 9, "Ed25519 keys, ssh-agent forwarding risks, local/remote/dynamic SOCKS tunnels, troubleshooting Permission Denied (publickey) & 6 interview Q&As"),
        )
        3 -> listOf(
            m("1. Git Object Model: Blobs, Trees, Commits & DAG", 10, "SHA-1/SHA-256 content-addressable store, .git/objects layout, HEAD/branches/tags as lightweight refs, inspecting commits with git cat-file"),
            m("2. Three Trees, Staging & Surgical Diffing", 8, "Working tree vs index vs HEAD, git add -p, restore vs reset (--soft/--mixed/--hard), stash stack internals & untracked file cleanup"),
            m("3. Merge Strategies, Rebase, Cherry-Pick & Conflicts", 11, "Fast-forward vs 3-way merge vs squash vs rebase-onto, rerere, why rebasing shared branches breaks teammates, real conflict resolution trace"),
            m("4. Reflog, Bisect, Worktrees & Disaster Recovery", 9, "Recovering force-pushed or reset commits via reflog, binary search bugs with git bisect run, parallel worktrees, preventing giant binary blobs (LFS)"),
            m("5. Branching Models, Trunk-Based Dev & Signed Commits", 9, "GitFlow vs GitHub Flow vs Trunk-Based + feature flags, branch protection rules, GPG/SSH commit signing, CODEOWNERS & monorepo tradeoffs"),
            m("6. GitOps Reconciliation (ArgoCD/Flux) & Q&A", 10, "Pull vs push CD, desired-vs-live drift loop, app-of-apps & Helm/Kustomize overlays, handling GitOps secrets (SOPS/ESO) & 6 interview Q&As"),
        )
        4 -> listOf(
            m("1. Container Runtime Stack: dockerd, containerd, runc", 10, "CLI REST/gRPC flow over /var/run/docker.sock, OCI image/runtime spec, containerd-shim surviving daemon restarts, why Docker is not a VM"),
            m("2. Linux Namespaces: Isolation Under the Hood", 11, "pid, net, mnt, ipc, uts, user & cgroup namespaces, unshare/nsenter live inspection, veth pairs + docker0 bridge NAT packet path"),
            m("3. cgroups v2, CPU Throttling & OOM Killer Traps", 11, "cpu.max CFS quota vs shares, memory.max/memory.high, exit code 137 forensics, JVM/Node heap sizing pitfalls inside constrained containers"),
            m("4. OverlayFS Union Filesystem & Image Digests", 10, "lowerdir/upperdir/workdir/merged copy-up cost, layer SHA256 diff_id vs manifest digest, why deleting a file in a later RUN does not shrink an image"),
            m("5. Security Model, Capabilities & Rootless Docker", 9, "Dropping Linux capabilities (--cap-drop=ALL), seccomp/AppArmor profiles, user namespace remapping, socket-mount escape risk & image signing (Cosign)"),
            m("6. Real Failure Modes, Benchmarks & Interview Q&A", 8, "Overlay2 disk leak cleanup, DNS resolution timeouts inside containers, cold-start latency comparisons & 6 deep Docker internals Q&As"),
        )
        5 -> listOf(
            m("1. BuildKit Architecture & Optimal Layer Caching", 10, "DAG parallel stage builds, --mount=type=cache for npm/maven/pip, .dockerignore hygiene, cache busting traps with COPY . . before dependency install"),
            m("2. Multi-Stage Builds, Alpine vs Slim vs Distroless", 10, "Separating compiler SDK from runtime, musl vs glibc DNS/performance bugs, scratch/distroless attack surface reduction, reading image layers with dive"),
            m("3. ENTRYPOINT, CMD, PID 1 & Graceful Shutdown", 10, "Exec form vs shell form (/bin/sh -c eats SIGTERM), zombie reaping with tini/--init, signal propagation trace & avoiding 10-second SIGKILL delays"),
            m("4. Volumes, Bind Mounts, tmpfs & Permissions", 9, "Copy-up behavior of named volumes, host UID/GID mismatch fixes, read-only root filesystems, ephemeral tmpfs for secrets & backup/restore commands"),
            m("5. Docker Compose Specs, Networks & Healthchecks", 10, "User-defined bridge embedded DNS (127.0.0.11), depends_on condition service_healthy, Compose profiles/secrets, override files for dev vs prod parity"),
            m("6. Production Dockerfile Audit & Interview Q&A", 9, "Hardening a bloated 1.4GB app Dockerfile down to <60MB non-root, debugging unhealthy Compose stacks & 6 practical exam/interview Q&As"),
        )
        6 -> listOf(
            m("1. Control Plane Internals: API Server & etcd", 11, "kube-apiserver authn/authz/admission pipeline, watch/list resourceVersion semantics, etcd Raft consensus, compaction/defrag & split-brain backups"),
            m("2. Scheduler, Controller Manager & Worker Node", 10, "Control-loop reconciliation pattern, scheduler filter/score/bind phases, kubelet PLEG loop, CRI/CNI/CSI plugin interfaces & kube-proxy role"),
            m("3. Pod Anatomy: Pause Container & Shared Namespaces", 9, "Why pause container holds net/ipc namespace, init containers vs sidecars/ephemeral debug containers, multi-container Pod anti-patterns"),
            m("4. Probes, QoS Classes & Pod Lifecycle States", 10, "Startup vs readiness vs liveness probe misconfiguration loops (cascading restarts), Guaranteed/Burstable/BestEffort QoS & eviction order"),
            m("5. ReplicaSets, Deployments & RollingUpdate Math", 10, "Label selector matching, maxSurge & maxUnavailable calculations, revisionHistoryLimit, zero-downtime preStop sleep + terminationGracePeriodSeconds"),
            m("6. Debugging CrashLoopBackOff, Pending & Q&A", 9, "Systematic kubectl describe/logs/events playbook for ImagePullBackOff, OOMKilled, FailedScheduling & 6 SRE/K8s interview Q&As"),
        )
        7 -> listOf(
            m("1. Service Types: ClusterIP, NodePort, LB & Headless", 10, "Virtual IP allocation, EndpointSlices vs legacy Endpoints, externalTrafficPolicy Local vs Cluster (source IP preservation), sessionAffinity"),
            m("2. kube-proxy Modes: iptables vs IPVS vs eBPF (Cilium)", 10, "DNAT rule chains, O(n) iptables scale cliff at thousands of services, IPVS hash tables, conntrack race conditions & eBPF kube-proxy replacement"),
            m("3. CoreDNS Resolution & ndots:5 Latency Trap", 9, "FQDN search path expansion in /etc/resolv.conf, why external API calls trigger 5x DNS lookups, NodeLocal DNSCache & stubDomains tuning"),
            m("4. Ingress Controllers, Gateway API & TLS Termination", 10, "Path/host routing rules, NGINX/ALB/Envoy Ingress annotations vs Gateway API (HTTPRoute/Role separation), cert-manager ACME DNS-01/HTTP-01 flows"),
            m("5. ConfigMaps, Secrets, KMS Encryption & RBAC", 9, "SubPath mount preventing hot reloads, Secrets are base64 not encrypted unless etcd EncryptionConfiguration enabled, Role/ClusterRole/ServiceAccount binding"),
            m("6. NetworkPolicies, Packet Trace & Interview Q&A", 9, "Default-allow vs default-deny ingress/egress policies, DNS UDP 53 lockout mistake, end-to-end client-to-Pod packet trace & 6 K8s networking Q&As"),
        )
        8 -> listOf(
            m("1. StatefulSets, Stable Network IDs & Ordered Rollouts", 10, "Headless Service DNS (pod-0.svc.ns.svc.cluster.local), OrderedReady vs Parallel pod management, why deleting a Pod preserves its PVC"),
            m("2. PV, PVC, StorageClass & CSI Driver Flow", 10, "Static vs dynamic provisioning, VolumeBindingMode WaitForFirstConsumer for AZ pinning, ReadWriteOnce vs ReadWriteMany, ReclaimPolicy Retain vs Delete"),
            m("3. Scheduling Controls: Affinity, Taints & PDB", 10, "nodeSelector vs nodeAffinity vs podAntiAffinity, topologySpreadConstraints, taints/tolerations, PodDisruptionBudget math during node drains"),
            m("4. HPA, VPA & Metrics Pipeline Mechanics", 10, "Desired replicas formula (current * currentMetric/target), stabilizationWindowSeconds to stop thrashing, custom/external metrics via KEDA, HPA+VPA conflict"),
            m("5. Cluster Autoscaler, Karpenter & Spot Resilience", 9, "Pending-pod bin-packing triggers, consolidation & scale-down delay, Karpenter NodePools vs ASG node groups, graceful spot interruption handling"),
            m("6. Stateful Failure Drills & Interview Q&A", 9, "Resolving Multi-Attach volume errors, PVC stuck Terminating finalizers, resizing live volumes safely & 6 K8s scaling/storage Q&As"),
        )
        9 -> listOf(
            m("1. HCL Language, Providers & Resource Graph", 9, "Providers/version constraints, resources vs data sources, variables/locals/outputs, dynamic blocks, for_each vs count index shift destruction trap"),
            m("2. Dependency DAG & Refresh/Plan/Apply Lifecycle", 10, "Implicit reference edges vs depends_on, terraform graph inspection, parallel API walk, taint/replace, lifecycle (create_before_destroy, prevent_destroy)"),
            m("3. Remote State Backends, Locking & Encryption", 10, "S3/GCS/Terraform Cloud backends, DynamoDB lock contention & force-unlock danger, sensitive output illusion (secrets still sit plaintext in tfstate)"),
            m("4. Module Design, Composition & Workspaces", 9, "Reusable versioned modules, root vs child boundaries, workspaces vs directory-per-environment isolation, Terragrunt/OpenTofu overview"),
            m("5. Drift Detection, Import Blocks & State Surgery", 10, "Declarative import/moved blocks (zero-downtime refactors), state rm/mv carefully, console-click drift reconciliation in CI, policy-as-code (OPA/Checkov)"),
            m("6. Multi-Team CI Workflow & Interview Q&A", 9, "PR-based terraform plan commenting, blast-radius reduction, handling partial apply corruption & 6 IaC architect interview Q&As"),
        )
        10 -> listOf(
            m("1. GitHub Actions Internals: Runners & DAG Jobs", 10, "Workflow triggers/concurrency groups, self-hosted vs ephemeral runners, job needs DAG, matrix builds, action SHA pinning against supply-chain hijack"),
            m("2. Fast Deterministic Builds, Caching & Tests", 9, "Dependency caching keys, Docker Buildx GHA cache, test sharding/parallelism, isolating flaky integration tests via Testcontainers"),
            m("3. Keyless Cloud Auth (OIDC) & Secret Hygiene", 10, "Eliminating long-lived AWS/GCP keys with GitHub OIDC JWT exchange, IAM trust policy sub/aud conditions, environment approvals & secret masking traps"),
            m("4. Shift-Left Security: SAST, SCA, DAST & SBOM", 9, "Trivy/Grype CVE gates, Semgrep/CodeQL SAST, Syft SBOM generation, SLSA provenance levels & failing fast without blocking hotfixes"),
            m("5. Deployment Strategies: Blue-Green & Canary", 11, "Recreate vs Rolling vs Blue-Green instant cutover vs Canary weighted traffic (Argo Rollouts/Flagger), database expand-and-contract backward compatibility"),
            m("6. Automated Rollback, Pipeline Failure Drills & Q&A", 9, "Metric analysis templates triggering auto-abort, DORA metrics (lead time, CFR, MTTR), debugging broken YAML expressions & 6 CI/CD interview Q&As"),
        )
        11 -> listOf(
            m("1. Compute Families, Auto Scaling & Spot Math", 9, "General/Compute/Memory/GPU instance classes, Nitro bare-metal overhead, burstable T-series CPU credits, Auto Scaling warmup & mixed instance policies"),
            m("2. Object, Block & File Storage Internals", 10, "S3 strong read-after-write consistency, prefix scaling/multipart uploads/lifecycle tiers, EBS gp3 IOPS/throughput sizing vs EFS/Filestore POSIX latency"),
            m("3. VPC Design: CIDR, Subnets, Routes & Gateways", 11, "RFC1918 supernetting without overlap, reserved IPs per subnet, IGW vs NAT Gateway egress billing trap, Gateway vs Interface VPC Endpoints"),
            m("4. Security Groups vs NACLs & Defense in Depth", 9, "Stateful SG return traffic vs stateless NACL ephemeral ports (1024-65535), prefix lists, bastion replacement via SSM Session Manager / IAP"),
            m("5. Multi-VPC Connectivity: Peering, TGW & PrivateLink", 10, "Non-transitive VPC peering mesh vs Transit Gateway hub-and-spoke, PrivateLink one-way service exposure, Direct Connect/Cloud Interconnect hybrid links"),
            m("6. Real Outage Traces, Cost Traps & Interview Q&A", 9, "Cross-AZ transfer bill explosions, NAT port exhaustion, asymmetric routing drops, diagnosing timeout via VPC Flow Logs & 6 cloud network Q&As"),
        )
        12 -> listOf(
            m("1. Serverless Execution Model & Cold Start Anatomy", 10, "MicroVM Firecracker isolation, Init vs Invoke phases, warm container reuse (global DB pool caution), SnapStart/Provisioned Concurrency tradeoffs"),
            m("2. API Gateway, Limits & Sync vs Async Invocations", 9, "REST vs HTTP API vs Lambda URLs, 29s/15m timeout boundaries, payload limits, throttling bursts & partial batch failure reporting"),
            m("3. Queues, Pub/Sub & Event-Driven Reliability", 11, "SQS Standard (at-least-once) vs FIFO, visibility timeout vs processing time formula, SNS fan-out, EventBridge schema routing & DLQ redrive drives"),
            m("4. Idempotency, Backpressure & Saga Orchestration", 9, "Deterministic idempotency keys in DynamoDB/Redis, poison-pill message isolation, Step Functions/Temporal retries vs runaway Lambda loops"),
            m("5. FinOps Framework: Unit Cost, Tagging & Commitments", 10, "Inform/Optimize/Operate lifecycle, cost allocation tags & Kubecost, rightsizing idle GPUs/NAT/snapshots, Reserved Instances vs Savings Plans vs Spot"),
            m("6. Runaway Bill Postmortems & Interview Q&A", 8, "Recursive S3-to-Lambda infinite trigger disaster, CloudWatch Logs ingestion shock, serverless vs containers breakeven math & 6 FinOps/serverless Q&As"),
        )
        13 -> listOf(
            m("1. Observability Pillars, RED/USE & Cardinality", 10, "Metrics vs structured logs vs distributed traces, RED (services) vs USE (resources), high-cardinality label explosion (user_id in Prometheus!)"),
            m("2. Prometheus Internals, Pull Model & PromQL", 11, "TSDB head blocks/WAL/compaction, Counter/Gauge/Histogram/Summary types, rate() vs irate(), histogram_quantile() bucket traps & recording rules"),
            m("3. Grafana Dashboards, Alertmanager & Noise Reduction", 9, "Actionable symptom-based alerts vs noisy CPU alerts, Alertmanager grouping/inhibition/silencing, multi-channel routing & dashboard-as-code"),
            m("4. OpenTelemetry SDK, Collector & Trace Context", 10, "W3C traceparent propagation across HTTP/gRPC/Kafka, Collector receivers/processors/exporters, head vs tail-based sampling & exemplars linking metrics->traces"),
            m("5. SRE Foundations: SLIs, SLOs & Error Budget Burn", 10, "Designing availability/latency SLIs at the load balancer, fast-burn (14.4x) vs slow-burn multi-window alerts, error budget policies & toil reduction"),
            m("6. Blameless Postmortems, Drills & Interview Q&A", 8, "Incident command roles (IC/Comms/Scribe), 5-Whys without blame, MTTR reduction playbooks, debugging missing spans & 6 SRE/observability Q&As"),
        )
        else -> null
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. CYBERSECURITY & CRYPTOGRAPHY (13 chapters x 6 sub-modules = 78)
    // ─────────────────────────────────────────────────────────────────────────
    private fun cyberCryptoModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. CIA Triad, AAA & Security Engineering Principles", 9, "Confidentiality/Integrity/Availability trade-offs, non-repudiation, Saltzer & Schroeder principles (least privilege, fail-safe defaults, complete mediation)"),
            m("2. Attack Surfaces, Threat Actors & Trust Boundaries", 9, "External/internal/supply-chain/human surfaces, script kiddies vs APTs vs insiders, mapping DFDs and spotting implicit trust assumptions"),
            m("3. STRIDE Threat Modeling Walkthrough", 11, "Spoofing, Tampering, Repudiation, Information Disclosure, DoS, Elevation of Privilege applied step-by-step to a live web + payment microservice"),
            m("4. Kill Chain, MITRE ATT&CK & Diamond Model", 9, "Recon to exfiltration chain, mapping attacker TTPs to detections across ATT&CK matrix, prioritizing choke points where defense breaks multiple paths"),
            m("5. Risk Quantification: CVSS v3/v4, EPSS & DREAD", 9, "Base/Temporal/Environmental CVSS vector decoding, why CVSS 9.8 internal-only may trail CVSS 7.5 internet-facing KEV, residual risk sign-off"),
            m("6. Real Breach Case Studies & Interview Q&A", 9, "Tracing Equifax/SolarWinds/Target failures back to missed trust boundaries, threat-model checklist & 6 AppSec/InfoSec interview Q&As"),
        )
        2 -> listOf(
            m("1. Modular Arithmetic & Number Theory Primer", 10, "Modulo equivalence, gcd/Euclidean algorithm, modular multiplicative inverse, Euler totient phi(n), ring Z_26 arithmetic drills"),
            m("2. Monoalphabetic & Polyalphabetic Substitution", 10, "Caesar, Affine (invertibility condition gcd(a,26)=1), Vigenere, Playfair digraphs & Hill matrix cipher (invertibility mod 26)"),
            m("3. Transposition Ciphers & Product Ciphers", 8, "Rail fence, columnar transposition, permutation matrices, why combining substitution + transposition previews modern SPN block ciphers"),
            m("4. Classical Cryptanalysis: Frequency & Kasiski", 10, "English letter/digram frequency attack, Index of Coincidence (IoC) to detect key length, Kasiski repeat-distance factoring & known-plaintext attack"),
            m("5. Kerckhoffs's Principle & Security Models", 8, "Security through obscurity failures, COA/KPA/CPA/CCA adversary game definitions, computational vs information-theoretic security"),
            m("6. One-Time Pad, Shannon Entropy & Exam Q&A", 10, "Formal proof of Shannon perfect secrecy (P(M|C)=P(M)), key length/randomness/reuse disaster (two-time pad XOR crib dragging) & 6 exam Q&As"),
        )
        3 -> listOf(
            m("1. Block Cipher Design: Confusion, Diffusion & Feistel", 9, "Shannon properties, Feistel structure (DES invertibility without inverse F-function), SPN structure, avalanche effect & key-schedule goals"),
            m("2. AES Internals: GF(2^8) & Round Transformations", 12, "State 4x4 matrix, SubBytes (S-box inverse in GF(2^8)), ShiftRows, MixColumns, AddRoundKey, 10/12/14 rounds, AES-NI hardware acceleration"),
            m("3. ChaCha20-Poly1305 & Modern Stream Ciphers", 9, "ARX (Add-Rotate-XOR) quarter-round design, constant-time software safety against cache timing, why RC4 was broken, mobile/TLS speed benefits"),
            m("4. Modes of Operation: ECB, CBC, CTR & OFB", 11, "Why ECB leaks penguin silhouettes, CBC chaining/IV unpredictability/error propagation, CTR parallel stream mode & malleability without MAC"),
            m("5. AEAD & AES-GCM Under the Hood", 10, "CTR encryption + GHASH polynomial MAC over GF(2^128), Associated Data (AAD), AES-GCM-SIV nonce-misuse resistance, Encrypt-then-MAC rule"),
            m("6. Padding Oracle, Nonce Reuse & Interview Q&A", 9, "Bit-by-bit CBC padding oracle trace (Vaudenay), GCM nonce reuse recovering H key (Forbidden Attack) & 6 cryptography exam/interview Q&As"),
        )
        4 -> listOf(
            m("1. Security Properties & Birthday Paradox Bounds", 10, "Preimage (2^n), second-preimage (2^n), collision resistance (2^(n/2)), birthday math for SHA-1 (broken) vs SHA-256 (2^128 work factor)"),
            m("2. Merkle-Damgard (SHA-256) vs Sponge (SHA-3)", 10, "Padding, compression function, Merkle-Damgard chaining vs Keccak absorb/squeeze capacity/rate, BLAKE3 Merkle-tree parallelism"),
            m("3. Length Extension Attacks & Why H(k||m) Fails", 9, "Reconstructing internal SHA-256 state from digest to append attacker payloads without knowing k; real-world API signature bypass example"),
            m("4. HMAC Construction & Constant-Time Comparison", 9, "ipad/opad nested structure proof against extension, HKDF extract-and-expand key derivation, timing side-channel leak in == vs hmac.compare_digest"),
            m("5. Password Hashing: PBKDF2, bcrypt, scrypt & Argon2id", 11, "Why fast hashes fail against GPU/ASIC cracking, memory-hard cost parameters (m, t, p), per-user CSPRNG salt vs app-wide pepper, PHC string format"),
            m("6. Rainbow Tables, Real Breaches & Exam Q&A", 8, "Time-memory tradeoff defeated by salts, migrating legacy MD5/SHA-1 hashes on login without downtime & 6 hashing interview/exam Q&As"),
        )
        5 -> listOf(
            m("1. Trapdoor Functions & RSA Mathematics", 11, "Key generation (p,q,n,phi,e,d), extended Euclid for d, square-and-multiply modular exponentiation, CRT 4x speedup & Bellcore fault attack"),
            m("2. Textbook RSA Attacks & Safe Padding (OAEP)", 10, "Malleability, small-exponent e=3 cube-root attack, common modulus & Wiener small-d attacks, OAEP Feistel masking for CCA2 security"),
            m("3. Diffie-Hellman Key Exchange & MitM Vulnerability", 9, "Discrete logarithm problem over Z_p*, generator selection, active MitM swap without authentication, safe primes vs small-subgroup attacks"),
            m("4. Elliptic Curve Cryptography (ECC) & Curve25519", 11, "Weierstrass & Montgomery curve equations, point addition/doubling geometry, scalar multiplication ECDLP, 256-bit ECC ~ 3072-bit RSA equivalence"),
            m("5. ECDHE, Forward Secrecy & Hybrid Encryption", 9, "Why static RSA key transport fails retroactive decryption, ephemeral ECDHE per session, KEM+DEM hybrid model (e.g., ECIES/HPKE)"),
            m("6. Post-Quantum Threat (Shor/Grover) & Exam Q&A", 8, "Shor breaking RSA/ECC vs Grover halving AES/SHA strength, NIST PQC (ML-KEM/ML-DSA) overview & 6 asymmetric crypto exam Q&As"),
        )
        6 -> listOf(
            m("1. Digital Signatures: RSA-PSS, ECDSA & Ed25519", 10, "Hash-then-sign mechanics, probabilistic PSS vs PKCS#1 v1.5, catastrophic ECDSA k-nonce reuse (Sony PS3 hack), deterministic EdDSA advantages"),
            m("2. X.509 Certificates, ASN.1 & Chain of Trust", 10, "TBS fields (SAN vs CN, validity, BasicConstraints, KeyUsage, EKU), Root -> Intermediate -> Leaf verification path & openssl x509 inspection trace"),
            m("3. PKI Revocation: CRL, OCSP Stapling & CT Logs", 9, "Soft-fail revocation problem, OCSP privacy leak fixed by stapling, short-lived certificates, Certificate Transparency Merkle logs catching rogue CAs"),
            m("4. TLS 1.3 Handshake Packet-by-Packet Trace", 12, "Comparing TLS 1.2 (2-RTT/weak ciphers) vs TLS 1.3 (1-RTT, removed RSA/CBC/SHA-1), KeyShare/HKDF schedule, 0-RTT replay risk & encrypted Cert"),
            m("5. SNI, ALPN, HSTS, Pinning Risks & mTLS", 9, "Multi-tenant cert selection via SNI, HTTP/2 negotiation via ALPN, HSTS preload, why static HPKP bricked sites, mutual TLS workload identity"),
            m("6. TLS Outages, Debug Traces & Interview Q&A", 8, "Fixing ERR_CERT_AUTHORITY_INVALID, missing intermediate chain, clock skew failures using openssl s_client & 6 PKI/TLS interview Q&As"),
        )
        7 -> listOf(
            m("1. Stateful Sessions, Cookies & Security Attributes", 9, "CSPRNG 128-bit+ session IDs, session fixation regeneration, HttpOnly/Secure/SameSite (Lax/Strict/None), CSRF interaction & revocation latency"),
            m("2. Multi-Factor Auth: TOTP, Push Fatigue & WebAuthn", 10, "HOTP/TOTP RFC 6238 HMAC time-step trace, SMS SIM-swap limits, FIDO2/Passkeys asymmetric origin-bound challenge defeating phishing"),
            m("3. OAuth 2.0 Grant Flows & PKCE Internals", 11, "Roles (RO/Client/AS/RS), why Implicit & ROPC are deprecated, Authorization Code + PKCE code_verifier/S256 challenge stopping interception"),
            m("4. OpenID Connect (OIDC), Discovery & ID Tokens", 9, "Authentication layer atop OAuth 2.0, /.well-known/openid-configuration, JWKS rotation, nonce/at_hash binding, UserInfo vs ID Token claims"),
            m("5. JWT Internals, Verification Bugs & Key Attacks", 11, "Header.Payload.Signature Base64URL, alg:none, RS256->HS256 key confusion, kid path traversal/SQLi, jku spoofing, aud/iss/exp check checklist"),
            m("6. Refresh Token Rotation, BFF Pattern & Q&A", 8, "Reuse detection revoking token families, Backend-for-Frontend keeping tokens off browser localStorage & 6 AuthN/OAuth interview Q&As"),
        )
        8 -> listOf(
            m("1. AuthN vs AuthZ & Classical Access Models", 9, "DAC/MAC/RBAC/ABAC overview, Bell-LaPadula (no read up, no write down) for confidentiality vs Biba for integrity, confused deputy problem"),
            m("2. RBAC Architecture & Avoiding Role Explosion", 9, "Users->Roles->Permissions indirection, hierarchical RBAC, separation of duties (SoD), multi-tenant org-scoped role binding traps"),
            m("3. ABAC, Policy-as-Code (OPA/Rego) & ReBAC", 11, "Attribute rules (resource.owner, ip, time, clearance), decoupling policy via OPA/Cedar, Zanzibar-style relationship tuples for doc sharing at scale"),
            m("4. Zero Trust Architecture (NIST SP 800-207)", 10, "Eliminating castle-and-moat implicit LAN trust, continuous verification per request, PEP/PDP split, device posture + user + workload identity"),
            m("5. Workload Identity, SPIFFE/SPIRE & Segmentation", 9, "Replacing static DB passwords with short-lived X.509 SVIDs, east-west micro-segmentation, Envoy ext_authz enforcement flow"),
            m("6. Access Control Audit Failures & Interview Q&A", 8, "Stale admin privilege creep, missing deny-by-default fallbacks, testing AuthZ matrices automatically & 6 Zero Trust/AuthZ Q&As"),
        )
        9 -> listOf(
            m("1. SQL Injection Mechanics & Parameterized Queries", 11, "Error/UNION/Boolean-Blind/Time-Blind SQLi traces, second-order SQLi, prepared statement wire separation, ORM raw() traps & dynamic ORDER BY allowlisting"),
            m("2. Command, LDAP, NoSQL & Template Injection (SSTI)", 9, "Shell metacharacter breaks vs execve arg arrays, MongoDB \$ne/\$where operator injection, Jinja2/Freemarker SSTI RCE chains"),
            m("3. XSS: Reflected, Stored, DOM & Context Encoding", 11, "HTML/Attribute/JS/URL encoding contexts, DOM sinks (innerHTML/eval/location), Content-Security-Policy nonces & Trusted Types defense"),
            m("4. CSRF Attacks, Synchronizer Tokens & SameSite", 9, "Ambient cookie browser mechanics, state-changing GET anti-pattern, anti-CSRF double-submit/synchronizer tokens, CORS preflight misconceptions"),
            m("5. SSRF Mechanics & Cloud Metadata Exfiltration", 10, "Internal port scanning, DNS rebinding & redirect bypasses of naive URL blacklists, AWS IMDSv1 -> IMDSv2 session token defense, egress proxy allowlists"),
            m("6. Injection Labs, WAF Limits & Interview Q&A", 8, "Why blacklists/regexes/WAFs never replace structural fixes, reading vulnerable code diffs & 6 OWASP AppSec interview Q&As"),
        )
        10 -> listOf(
            m("1. Broken Access Control: IDOR / BOLA & BFLA", 10, "Horizontal vs vertical privilege escalation, predictable IDs vs UUID illusion (UUIDs are not AuthZ!), GraphQL batching/nested field leaks"),
            m("2. Mass Assignment, Race Conditions & Business Logic", 9, "Binding raw JSON onto ORM models (role=admin), TOCTOU double-spend coupon/balance races, atomic DB conditional updates & idempotency"),
            m("3. Insecure Deserialization & Gadget Chains", 10, "Java ObjectInputStream, Python pickle, PHP unserialize executing magic methods on untrusted bytes, safe JSON schema validation alternatives"),
            m("4. Misconfigurations: CORS, Headers & Open Buckets", 9, "Reflecting Origin with Access-Control-Allow-Credentials: true, HSTS/X-Frame-Options/Referrer-Policy, exposed .git/actuator/debug endpoints"),
            m("5. Software Supply Chain: Dependencies & CI/CD", 11, "Typosquatting, dependency confusion (private vs public registry precedence), malicious postinstall scripts, lockfile integrity, SBOM & SLSA provenance"),
            m("6. OWASP Remediation Playbook & Interview Q&A", 8, "Triaging real bug-bounty reports, prioritizing root-cause fixes across a monorepo & 6 AppSec/OWASP II interview Q&As"),
        )
        11 -> listOf(
            m("1. Firewalls: Stateless, Stateful, NGFW & WAF", 10, "Packet filter 5-tuple vs connection tracking state table, L7 DPI/NGFW, WAF positive vs negative rules, DMZ dual-firewall placement"),
            m("2. IDS/IPS Internals: Snort/Suricata & Evasion", 10, "TAP/SPAN passive IDS vs inline IPS, signature/anomaly/protocol-analysis engines, false-positive tuning, TCP segmentation & TLS blind-spot challenges"),
            m("3. VPN Protocols: IPsec (IKEv2/ESP) vs WireGuard", 11, "AH vs ESP, transport vs tunnel mode, IKEv2 SA negotiation overhead, WireGuard Noise_IK minimal codebase & cryptokey routing table"),
            m("4. DDoS Taxonomy & Mitigation Architectures", 10, "Volumetric (UDP/DNS/NTP amplification), Protocol (SYN flood + SYN cookies), L7 HTTP floods; Anycast scrubbing, rate-limiting & BGP Blackholing"),
            m("5. Internet Routing & DNS Security (DNSSEC/RPKI)", 9, "DNS cache poisoning (Kaminsky) vs DNSSEC signing chain, DoH/DoT privacy, BGP hijacking incidents & RPKI Route Origin Validation (ROV)"),
            m("6. Packet Capture Forensics & Interview Q&A", 8, "Spotting port scans, C2 beaconing & ARP spoofing in Wireshark, designing segmented enterprise topologies & 6 network security Q&As"),
        )
        12 -> listOf(
            m("1. Process Memory Layout & x86-64 Stack Frames", 10, "Text/rodata/data/bss/heap/stack virtual address space, RBP/RSP/RIP calling convention (SysV AMD64), stack growth direction & endianness"),
            m("2. Classic Stack Buffer Overflow & Control Hijack", 11, "Unbounded gets/strcpy overwriting local vars -> saved RBP -> saved RIP, NOP sled & shellcode constraints (null bytes), reading crash registers in gdb"),
            m("3. Heap Bugs, UAF, Format Strings & Integer Math", 10, "Use-After-Free dangling pointers, double-free tcache/freelist corruption, printf %x/%n arbitrary read/write, signed/unsigned wraparound bypassing bounds checks"),
            m("4. OS & Compiler Mitigations: Canary, NX, ASLR, RELRO", 10, "Stack canary placement & leak bypass, DEP/W^X non-executable stack, PIE+ASLR entropy, Full RELRO GOT freeze & Control-Flow Integrity (CFI)"),
            m("5. Return-Oriented Programming (ROP) Concepts", 9, "Chaining existing executable code gadgets ending in ret to invoke mprotect/execve despite NX, ret2libc trace & why ASLR/info-leak pairing matters"),
            m("6. Memory Safety, Fuzzing (AFL++) & Interview Q&A", 8, "AddressSanitizer (ASan), coverage-guided fuzzing, Rust borrow checker eliminating UAF/data races at compile time & 6 binary-sec interview Q&As"),
        )
        13 -> listOf(
            m("1. NIST SP 800-61 Incident Response Lifecycle", 9, "Preparation, Detection & Analysis, Containment/Eradication/Recovery, Post-Incident Activity; short-term isolation vs destroying volatile evidence"),
            m("2. Telemetry, Log Architecture & SIEM Internals", 10, "Collecting EDR/Sysmon/CloudTrail/VPC/Auth logs, parsing/normalization, cold vs hot tier retention, correlation rules & alert fatigue reduction"),
            m("3. Threat Hunting, Sigma Rules & SOAR Playbooks", 9, "Hypothesis-driven hunting, vendor-agnostic Sigma detections compiled to KQL/SPL, automated containment playbooks with human-in-the-loop gates"),
            m("4. Digital Forensics: Order of Volatility & Custody", 10, "RFC 3227 acquisition order (RAM before disk!), write blockers, SHA-256 chain of custody, Volatility process/injected-DLL triage & timeline reconstruction"),
            m("5. Compliance Frameworks: SOC 2, ISO 27001, GDPR/DPDP", 9, "Trust Services Criteria (Type I vs II), ISO Annex A ISMS loop, data minimization/breach-notification SLAs (72h), PCI-DSS scoping reduction"),
            m("6. Ransomware Tabletop Exercise & Interview Q&A", 8, "Live ransomware kill-switch/immutable-backup restore walkthrough, MTTD/MTTR KPIs & 6 SOC/IR/GRC interview Q&As"),
        )
        else -> null
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. DIGITAL ELECTRONICS & EMBEDDED SYSTEMS (12 chapters x 6 sub-modules = 72)
    // ─────────────────────────────────────────────────────────────────────────
    private fun digitalEmbeddedModules(ch: Int): List<DeepLearnSubModule>? = when (ch) {
        1 -> listOf(
            m("1. Number Systems, BCD, Gray Code & Two's Complement", 10, "Radix conversions (bin/oct/hex), signed-magnitude vs 1's vs 2's complement range, overflow detection (Cout != Cin_msb), Gray code single-bit adjacency"),
            m("2. Boolean Axioms, Duality & Simplification Laws", 9, "Identity, complement, absorption, consensus theorem (AB + A'C + BC = AB + A'C), algebraic proof drills & dual vs complement traps"),
            m("3. De Morgan's Laws & Bubble-Pushing Intuition", 9, "NAND/NOR conversions, algebraic negation of multi-level expressions, graphical bubble pushing for fast schematic reading"),
            m("4. Logic Gates & Universal Gate Synthesis", 10, "AND/OR/NOT/XOR/XNOR truth tables, XOR parity/controlled-inverter tricks, realizing every gate using minimum NAND-only or NOR-only counts"),
            m("5. CMOS Logic Implementation & Electrical Specs", 10, "Pull-up PMOS / pull-down NMOS networks, noise margins (NM_H/NM_L), fan-in/fan-out, propagation delay (t_pLH/t_pHL) & dynamic power (C * V^2 * f)"),
            m("6. Logic Synthesis Drills & GATE/Interview Q&A", 8, "Minimum NAND count proofs, glitchy XOR cascade puzzles, TTL vs CMOS interfacing & 6 core B.Tech ECE exam Q&As"),
        )
        2 -> listOf(
            m("1. Canonical Forms: Minterms (SOP) & Maxterms (POS)", 9, "Truth-table to Sigma-m / Pi-M conversion, complement rule between SOP and POS, Shannon cofactoring overview"),
            m("2. Gray-Code K-Maps (2, 3 & 4 Variable Mastery)", 11, "Toroidal wrap-around adjacency, grouping 1s for SOP vs 0s for POS, identifying redundant groups & covering every minterm cleanly"),
            m("3. Prime Implicants & Essential Prime Implicants", 10, "Formal PI vs EPI definitions, cyclic K-maps with multiple minimal solutions, cost metric (gate count + literal count)"),
            m("4. Don't-Care Conditions & Partial Functions", 9, "Exploiting invalid BCD/sensor states (X) to enlarge groups without ever being forced to cover X, common exam over-grouping errors"),
            m("5. 5-Variable K-Maps & Quine-McCluskey Method", 10, "Layered 5-variable overlay, tabular hamming-weight grouping & Petrick's method for algorithmic CAD minimization beyond 4 variables"),
            m("6. Static/Dynamic Hazards & Exam Problem Lab", 9, "Spotting adjacent uncovered 1-groups creating static-1 glitches, adding consensus term fixes & 6 GATE/university K-Map Q&As"),
        )
        3 -> listOf(
            m("1. Half/Full Adders, Subtractors & Ripple-Carry", 9, "Sum/Carry equations, building full adder from 2 half adders, 2's complement adder-subtractor with XOR control, worst-case RCA delay 2n*t_pd"),
            m("2. Carry-Lookahead (CLA) & Fast Adder Trees", 10, "Generate G_i = A_i*B_i & Propagate P_i = A_i^B_i, recursive carry expansion, fan-in limit & hierarchical 16-bit CLA / Brent-Kung intuition"),
            m("3. Multiplexers, Demux & Universal Function Realization", 10, "2:1/4:1/8:1 mux equations, implementing any n-variable function using a 2^(n-1):1 mux + residue folding, building larger mux trees"),
            m("4. Decoders, Priority Encoders & Seven-Segment", 9, "Active-low enable decoders as minterm generators, BCD-to-7-segment logic, priority encoder valid bit & cascade expansion"),
            m("5. Magnitude Comparators, Parity & ALU Slice", 9, "1-bit to 4-bit cascaded comparator logic (A>B/A=B/A<B), even/odd parity trees, combining mux + adder + logic into a 1-bit ALU slice"),
            m("6. Timing Analysis, Glitches & Interview Q&A", 8, "Critical path tracing through combinational DAGs, decoding active-low enable bugs & 6 GATE/RTL design interview Q&As"),
        )
        4 -> listOf(
            m("1. Feedback & Bistability: SR Latch Internals", 9, "Cross-coupled NOR (active-high) vs NAND (active-low) latches, forbidden state (S=R=1 / 0) race condition, gated level-sensitive D latch"),
            m("2. Level-Sensitive Latch vs Edge-Triggered Flip-Flop", 10, "Transparency problem in latches, master-slave positive/negative edge triggering, avoiding race-around conditions in JK structures"),
            m("3. SR, JK, D & T Flip-Flop Characteristic Tables", 10, "Next-state equations, excitation tables for synthesis, converting one FF type into another (e.g., D->JK, JK->T) step by step"),
            m("4. Async Preset/Clear & Multi-Bit Timing Diagrams", 9, "Asynchronous vs synchronous reset trade-offs (recovery/removal time), drawing exact waveform traces for clocked inputs & glitches"),
            m("5. Setup, Hold, Clock-to-Q & Max Frequency Math", 11, "f_max = 1 / (t_cq + t_comb_max + t_su - t_skew), hold constraint (t_cq + t_comb_min >= t_h + t_skew), why hold violations cannot be fixed by slowing the clock"),
            m("6. Metastability, MTBF Synchronizers & Exam Q&A", 9, "Aperture violation physics, exponential MTBF improvement with 2-FF synchronizer chains, CDC rules & 6 sequential timing interview Q&As"),
        )
        5 -> listOf(
            m("1. Shift Registers: SISO, SIPO, PISO, PIPO & Universal", 9, "Serial/parallel data movement, clock cycles for load/shift-out, bidirectional universal shift register using 4:1 muxes, LFSR pseudo-random generators"),
            m("2. Asynchronous (Ripple) vs Synchronous Counters", 10, "Divide-by-2 ripple chain delay & decoding glitches vs parallel clocked synchronous design, truncated Mod-N reset logic & self-starting check"),
            m("3. Ring, Johnson (Twisted Ring) & Mod-N Synthesis", 9, "States count (N vs 2N), unused lock-out state recovery, designing Mod-6/Mod-10 synchronous counters using JK/T/D excitation tables"),
            m("4. FSM Design: Mealy vs Moore Architecture", 11, "State diagram to state table, Moore (output depends only on state, 1-cycle safer) vs Mealy (fewer states, immediate glitchy path), sequence detector 1011"),
            m("5. State Minimization & Encoding Strategies", 9, "Implication chart partition equivalence reduction, binary vs Gray (low power/glitch) vs one-hot (fast FPGA decode) encodings"),
            m("6. Synthesizable FSM Patterns & Interview Q&A", 8, "Avoiding unintended inferred latches in HDL, default recovery states for cosmic-ray upsets & 6 RTL/GATE FSM exam Q&As"),
        )
        6 -> listOf(
            m("1. 6T SRAM Cell Internals & Read/Write Stability", 10, "Cross-coupled inverter pair + access transistors, bitline precharge/sense amplifier, SNM read disturb vs writability sizing ratio, zero refresh"),
            m("2. 1T1C DRAM Physics, Destructive Read & Refresh", 10, "Charge storage capacitor leakage, row/column multiplexed RAS/CAS addressing, t_RCD/t_CL latency, refresh overhead & DDR burst prefetch"),
            m("3. ROM, OTP, EPROM, EEPROM & Floating-Gate Cells", 9, "Fowler-Nordheim tunneling & hot-electron injection, byte-erase flexibility of EEPROM (100k-1M cycles) vs cost & retention decay at high temp"),
            m("4. NOR Flash vs NAND Flash Architecture", 10, "Parallel NOR (fast random read, Execute-In-Place XIP firmware) vs series NAND (high density, page read/block erase, ECC & bad-block management)"),
            m("5. Wear Leveling, FTL & Memory Interfacing", 9, "Static/dynamic wear leveling, write amplification, chip-select/address decoding math (mapping 8x8KB chips to 16-bit CPU bus) & wait states"),
            m("6. Cache/Memory Hierarchy Trade-Offs & Exam Q&A", 8, "Power/density/endurance/speed comparison table, debugging bit-flips in brownout conditions & 6 memory-interfacing exam Q&As"),
        )
        7 -> listOf(
            m("1. Von Neumann vs Harvard & Pipeline Basics", 9, "Unified vs split instruction/data buses, modified Harvard (I-Code/D-Code), RISC vs CISC tradeoffs & structural/data/control pipeline hazards"),
            m("2. Classic 8051 Architecture & SFR Programming", 9, "4 register banks, bit-addressable RAM (0x20-0x2F), PSW/SP/DPTR, Ports P0-P3 (open-drain P0 pull-up trap), external memory MOVX/MOVC timing"),
            m("3. ARM Cortex-M3/M4 Core & Register File", 11, "3-stage Thumb-2 pipeline, R0-R12, banked MSP/PSP stack pointers, LR (EXC_RETURN magic values), PC & xPSR flags, Thread vs Handler mode"),
            m("4. Cortex-M Memory Map & AHB/APB Bus Matrix", 10, "Fixed 4GB map (Code 0x00000000, SRAM 0x20000000, Peripherals 0x40000000, PPB 0xE0000000), bit-banding atomic ops, bus fault debugging"),
            m("5. NVIC Nested Interrupt Controller & Exceptions", 10, "Vector table layout, preempt vs sub-priority grouping, automatic hardware stacking of 8 regs (R0-R3,R12,LR,PC,xPSR), tail-chaining latency"),
            m("6. Reset-to-main() Boot Trace & Interview Q&A", 8, "MSP/PC vector fetch from Flash, clock tree PLL init, FPU enable, HardFault CFSR/HFSR forensics & 6 microcontroller interview Q&As"),
        )
        8 -> listOf(
            m("1. Fixed-Width Types, Alignment & Endianness", 9, "stdint.h portability (uint8_t..int32_t), struct padding vs __packed performance/unaligned faults, little vs big endian network serialization"),
            m("2. Bitwise Register Manipulation Idioms", 10, "Set (|=), clear (&= ~), toggle (^=), field mask-and-shift patterns, atomic BSRR set/reset registers vs read-modify-write ISR race"),
            m("3. volatile, const volatile & Compiler Barriers", 11, "Stopping -O2 register caching of MMIO/ISR flags, why volatile is NOT atomic or a thread mutex, const volatile read-only status registers"),
            m("4. Memory-Mapped I/O Struct Overlays & Bare-Metal", 9, "Casting base addresses to volatile peripheral typedef structs, CMSIS headers, GPIO mode/pull/speed/alternate-function configuration trace"),
            m("5. Linker Scripts, Sections & Startup Code", 11, ".text, .rodata, .data (LMA in Flash -> VMA in SRAM copy), .bss zero-fill, stack/heap sizing, Reset_Handler executing before main()"),
            m("6. Stack Overflows, UB Traps & Interview Q&A", 8, "Static stack usage analysis, stack watermark painting, integer promotion pitfalls in C shifts & 6 embedded C interview Q&As"),
        )
        9 -> listOf(
            m("1. Hardware Timers: Prescaler, ARR & Overflow Math", 10, "Computing exact tick periods from f_clk/(PSC+1)/(ARR+1), 16-bit vs 32-bit wraparound, input capture frequency/pulse measurement"),
            m("2. PWM Generation, Duty Cycle & Dead-Time", 10, "Edge-aligned vs center-aligned PWM, CCR compare math, motor H-bridge shoot-through dead-time insertion, RC low-pass filtering PWM to DC"),
            m("3. Interrupts, Latency, Debouncing & DMA", 10, "Keeping ISRs short (flag/ring-buffer defer pattern), mechanical switch bounce hardware/timer fix, DMA circular buffers freeing CPU"),
            m("4. ADC Internals: Sample-Hold, SAR & Delta-Sigma", 10, "Nyquist-Shannon sampling & anti-aliasing RC filter, ENOB/quantization SNR (6.02N + 1.76 dB), SAR binary search vs Delta-Sigma oversampling"),
            m("5. DAC Architectures & Signal Conditioning", 9, "Binary-weighted vs R-2R ladder DAC, settling time/glitch energy, op-amp buffering, Vref noise & impedance matching with sensor sources"),
            m("6. Real Interfacing Bugs & Exam/Interview Q&A", 8, "Fixing noisy ADC readings (ground loops, acquisition time), missed timer ticks under high ISR load & 6 peripheral interfacing Q&As"),
        )
        10 -> listOf(
            m("1. UART Asynchronous Framing & RS-232/RS-485", 9, "Start/data/parity/stop bits, baud-rate mismatch drift (<2% rule), DMA idle-line detection for variable packets, RS-485 differential half-duplex"),
            m("2. SPI Full-Duplex Protocol & Clock Modes 0-3", 10, "MOSI/MISO/SCLK/CS topology, CPOL/CPHA edge sampling table, high-MHz PCB trace limits, daisy-chaining vs independent chip selects"),
            m("3. I2C Open-Drain Bus, Pull-Ups & Clock Stretching", 11, "Wired-AND arbitration, 7-bit address + R/W byte, ACK/NACK, rise-time vs pull-up resistor math (R_p), bus hang recovery (9 clock pulses)"),
            m("4. CAN Bus Differential Signaling & Arbitration", 11, "Dominant (0) vs recessive (1) wired-AND, non-destructive CSMA/CD bitwise ID arbitration, bit stuffing, CRC-15, error frames & bus-off state"),
            m("5. Protocol Selection Matrix & Logic Analyzer Debug", 8, "Distance/speed/wire-count/topology trade-off table, decoding real SPI/I2C captures in Saleae/PulseView, spotting missing ACK or wrong CPHA"),
            m("6. Bus Failure Postmortems & Interview Q&A", 8, "Missing I2C pull-ups, floating CS lines causing SPI contention, 120-ohm CAN termination reflections & 6 serial protocol Q&As"),
        )
        11 -> listOf(
            m("1. Real-Time Systems: Superloop vs Preemptive RTOS", 9, "Hard/firm/soft deadlines, worst-case execution time (WCET), jitter & response bounds, when a cooperative superloop beats an RTOS"),
            m("2. Scheduling Algorithms: RMS, EDF & CPU Bounds", 10, "Rate-Monotonic fixed-priority proof (U <= n*(2^(1/n)-1)), Earliest Deadline First (U <= 1), harmonic periods & response-time analysis"),
            m("3. FreeRTOS Tasks, TCB & PendSV Context Switch", 11, "Running/Ready/Blocked/Suspended states, per-task stack & TCB, SysTick preemption, PendSV lowest-priority hardware+software register save"),
            m("4. Inter-Task Comms: Queues, Semaphores & Mutexes", 10, "Copy-by-value FreeRTOS queues, binary/counting semaphores vs ownership mutexes, event groups, task notifications for lower RAM overhead"),
            m("5. Priority Inversion, Deadlocks & ISR-Safe APIs", 10, "Mars Pathfinder inversion trace, priority inheritance vs priority ceiling protocol, xQueueSendFromISR & portYIELD_FROM_ISR, configMAX_SYSCALL priority"),
            m("6. RTOS Debugging, Tracealyzer & Interview Q&A", 8, "Stack overflow hooks, tickless idle, catching heap fragmentation (heap_4 vs heap_5) & 6 FreeRTOS/RTOS interview Q&As"),
        )
        12 -> listOf(
            m("1. MQTT Internals: Topics, QoS 0/1/2 & LWT", 10, "Broker pub-sub decoupling, wildcard (+/#) rules, QoS handshake packet counts (PUBACK/PUBREC/PUBREL/PUBCOMP), Retained messages, Keep-Alive & LWT"),
            m("2. CoAP, HTTP, LoRaWAN & Choosing Wireless Links", 9, "UDP constrained CoAP/DTLS, LoRaWAN chirp spread spectrum link budget & duty-cycle limits, range vs bandwidth vs power envelope"),
            m("3. BLE Stack: GAP Advertising & GATT Profiles", 10, "Central/Peripheral roles, advertising intervals, GATT Services/Characteristics/CCCD notifications, MTU negotiation & connection interval energy cost"),
            m("4. Ultra-Low-Power Design & Battery Budget Math", 10, "Active/Sleep/Stop/Standby current states, average current formula across duty cycles, RTC wake sources, turning off floating GPIOs & leak paths"),
            m("5. Reliability: Watchdogs & Dual-Bank Signed OTA", 9, "Independent vs Window Watchdog (IWDG/WWDG), A/B flash partitioning, ECDSA image verification, boot-counter automatic rollback on failed boot"),
            m("6. PCB Layout Basics, EMI/ESD & Interview Q&A", 9, "0.1uF/10uF decoupling cap placement, continuous ground plane & return paths, TVS ESD diodes, star grounding analog/digital & 6 IoT/ECE Q&As"),
        )
        else -> null
    }
}
