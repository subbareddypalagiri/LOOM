package com.chevi.app.learn

/**
 * Exhaustive B.Tech Computer Science theory, compiler construction, machine learning,
 * and deep learning / generative AI syllabus catalog with per-chapter deep-learn tracks.
 */
object BTechAiTheoryCatalog {

    val templates: List<MasterSyllabusTemplate> = listOf(
        MasterSyllabusTemplate(
            id = "discrete_toc",
            displayTitle = "Discrete Math & Theory of Computation",
            aliases = setOf(
                "discrete math",
                "discrete mathematics",
                "toc",
                "theory of computation",
                "automata",
                "automata theory",
            ),
            chapters = listOf(
                LearnChapter(
                    1,
                    "Propositional & Predicate Logic",
                    "Truth Tables, Logical Equivalences, CNF/DNF, Normal Forms, First-Order Quantifiers, Rules of Inference, Resolution Proofs",
                    false,
                    "Premises -> Logical Connectives & Quantifiers -> Equivalences/CNF -> Inference Rules (Modus Ponens/Resolution) -> Valid Conclusion",
                    "Propositional logic truth table inference",
                ),
                LearnChapter(
                    2,
                    "Sets, Relations, Functions & Equivalence",
                    "Set Algebra, Cartesian Products, Reflexive/Symmetric/Transitive Properties, Equivalence Classes, Posets, Hasse Diagrams, Bijections",
                    false,
                    "Universe Set -> Relation R on A x A -> Property Checks (Refl/Sym/Trans) -> Equivalence Classes / Poset Hasse Diagram",
                    "Equivalence relation partition diagram",
                ),
                LearnChapter(
                    3,
                    "Combinatorics, Pigeonhole & Generating Functions",
                    "Permutations, Combinations, Inclusion-Exclusion, Pigeonhole Principle, Recurrence Relations, Characteristic Equations, Ordinary Generating Functions",
                    false,
                    "Counting Constraint -> Model (Perm/Comb/PIE) -> Recurrence T(n) -> Generating Function / Closed Form -> Exact Count",
                    "Pigeonhole principle inclusion exclusion",
                ),
                LearnChapter(
                    4,
                    "Graph Theory, Trees, Planarity & Coloring",
                    "Handshake Lemma, Euler & Hamiltonian Paths, Spanning Trees, Planar Graphs, Euler Formula V-E+F=2, Kuratowski, Chromatic Number",
                    false,
                    "Graph G=(V,E) -> Degree & Connectivity -> Euler/Hamilton Check -> Planarity (V-E+F=2) -> Proper Vertex Coloring",
                    "Planar graph Euler formula coloring",
                ),
                LearnChapter(
                    5,
                    "Number Theory, Modular Arithmetic & Groups",
                    "GCD, Extended Euclidean Algorithm, Modular Inverse, Fermat Little & Euler Totient Theorems, CRT, Groups, Rings & Fields",
                    false,
                    "Integers (a,m) -> Extended Euclid GCD -> Modular Inverse & CRT -> Group/Ring/Field Axioms -> RSA Crypto Intuition",
                    "Modular arithmetic Euler totient group",
                ),
                LearnChapter(
                    6,
                    "Regular Expressions & Regular Languages",
                    "Alphabet, Kleene Star, Regular Operators, Algebraic Laws, Arden's Lemma, Closure Properties, Regular Grammars",
                    false,
                    "Alphabet Σ -> Regex Operators (Union/Concat/Kleene *) -> Language L(R) -> Equivalence to Right-Linear Grammar",
                    "Regular expression Kleene algebra",
                ),
                LearnChapter(
                    7,
                    "DFA & NFA Design + Subset Construction",
                    "Formal 5-Tuple Definition, Extended Transition δ*, Epsilon-NFA, Epsilon-Closure, Powerset/Subset Construction, Equivalence Proofs",
                    false,
                    "Problem Spec -> Design NFA/ε-NFA -> Compute ε-Closure -> Subset Construction (2^Q States) -> Deterministic DFA",
                    "NFA to DFA subset construction",
                ),
                LearnChapter(
                    8,
                    "DFA Minimization & Pumping Lemma",
                    "Unreachable State Removal, Myhill-Nerode Equivalence Classes, Table-Filling Algorithm, Pumping Lemma for Regular Languages, Non-Regular Proofs",
                    false,
                    "DFA -> Remove Unreachable States -> Partition Equivalence Classes -> Minimal DFA -> Pumping Lemma Contradiction Proof",
                    "DFA minimization Myhill Nerode table filling",
                ),
                LearnChapter(
                    9,
                    "Context-Free Grammars & Ambiguity",
                    "CFG 4-Tuple, Leftmost/Rightmost Derivations, Parse Trees, Inherent Ambiguity, Simplification, Chomsky (CNF) & Greibach (GNF) Normal Forms",
                    false,
                    "CFG Rules -> Derivation & Parse Tree -> Ambiguity Check -> Eliminate ε/Unit/Useless Rules -> CNF / GNF Conversion",
                    "Context free grammar parse tree ambiguity",
                ),
                LearnChapter(
                    10,
                    "Pushdown Automata (PDA)",
                    "Formal 7-Tuple, Stack Transitions, Acceptance by Final State vs Empty Stack, DPDA vs NPDA, CFG-to-PDA Construction, CFL Closure Properties",
                    false,
                    "Input Tape + Finite Control -> Transition δ(q,a,X) -> Push/Pop Stack Symbol -> Empty Stack / Final State Acceptance",
                    "Pushdown automaton stack diagram",
                ),
                LearnChapter(
                    11,
                    "Turing Machines & Church-Turing Thesis",
                    "Infinite Tape, Transition Function, Instantaneous Descriptions, Multi-Tape & Nondeterministic TMs, Universal TM, Enumerators, Church-Turing Thesis",
                    false,
                    "Read/Write Head on Infinite Tape -> Control State q -> Write Symbol + Move L/R -> Accept / Reject / Loop",
                    "Turing machine tape head architecture",
                ),
                LearnChapter(
                    12,
                    "Decidability, Halting Problem & Reductions",
                    "Recursive vs Recursively Enumerable, Diagonalization, Undecidability of HALT_TM, Post Correspondence Problem, Mapping Reductions, Rice's Theorem",
                    false,
                    "Known Undecidable Problem (A_TM) -> Computable Reduction f -> Target Problem L -> Contradiction / Undecidable Verdict",
                    "Turing machine halting problem reduction",
                ),
                LearnChapter(
                    13,
                    "Complexity Classes P, NP, NP-Complete",
                    "Time/Space Complexity Classes, Deterministic vs Nondeterministic Verifiers, Polynomial Reductions, Cook-Levin (SAT), 3-SAT, Clique, Vertex Cover, TSP",
                    false,
                    "SAT (Cook-Levin) -> Poly-Time Reduction <=p -> 3-SAT -> Clique / Independent Set / Vertex Cover -> NP-Complete Web",
                    "P NP NP-complete complexity classes Venn diagram",
                ),
            ),
        ),
        MasterSyllabusTemplate(
            id = "compiler_design",
            displayTitle = "Compiler Design",
            aliases = setOf(
                "compiler design",
                "compilers",
                "compiler",
                "compiler construction",
                "compiler parsing",
                "llvm",
            ),
            chapters = listOf(
                LearnChapter(
                    1,
                    "Compiler Phases & Bootstrapping",
                    "Frontend vs Middle-End vs Backend, Analysis & Synthesis Phases, Interpreter vs Compiler vs JIT, Cross-Compilers, T-Diagrams, Bootstrapping",
                    false,
                    "Source Code -> Lexer -> Parser -> Semantic Analyzer -> IR Optimizer -> Code Generator -> Target Assembly",
                    "Compiler phases architecture diagram",
                ),
                LearnChapter(
                    2,
                    "Lexical Analysis & Regex-to-NFA-to-DFA",
                    "Tokens, Lexemes, Patterns, Input Buffering with Sentinels, Thompson Construction, Subset Construction, Lex/Flex Conflict Resolution Rules",
                    false,
                    "Character Stream -> Double Buffer -> Regex Specs -> Thompson NFA -> Minimal DFA -> Token Stream + Symbol Entries",
                    "Lexical analyzer Thompson construction NFA DFA",
                ),
                LearnChapter(
                    3,
                    "Context-Free Grammars, FIRST & FOLLOW",
                    "Grammar Design for Languages, Left Recursion Elimination, Left Factoring, Exact FIRST and FOLLOW Algorithms, Nullable Non-Terminals",
                    false,
                    "Raw CFG -> Remove Left Recursion -> Left Factor -> Compute Nullable/FIRST -> Compute FOLLOW Fixed-Point Sets",
                    "FIRST and FOLLOW sets compiler parsing",
                ),
                LearnChapter(
                    4,
                    "Top-Down Parsing: LL(1) & Recursive Descent",
                    "LL(1) Parsing Table Construction, Conflict Conditions, Predictive Stack Simulation, Panic-Mode Error Recovery, Hand-Written Recursive Descent",
                    false,
                    "Token Stream + Lookahead(1) -> LL(1) Parse Table M[A,a] -> Stack Expand/Match -> Parse Tree or Syntax Error",
                    "LL(1) predictive parser table stack",
                ),
                LearnChapter(
                    5,
                    "Bottom-Up Parsing: Shift-Reduce & LR(0)/SLR",
                    "Handles, Viable Prefixes, Shift/Reduce/Accept/Error Actions, LR(0) Item Sets, Closure & Goto Automaton, SLR(1) Table, Shift-Reduce Conflicts",
                    false,
                    "LR(0) Item Sets (CLOSURE/GOTO) -> DFA States -> SLR(1) Table Using FOLLOW -> Shift/Reduce Stack Actions",
                    "SLR LR(0) shift reduce parser automaton",
                ),
                LearnChapter(
                    6,
                    "LALR & Canonical LR(1) Parsers",
                    "LR(1) Lookahead Items [A->α.β, a], CLR(1) Table Construction, State Merging for LALR(1), Reduce-Reduce Conflicts, Yacc/Bison Power Hierarchy",
                    false,
                    "Augmented CFG -> LR(1) Items with Lookahead -> CLR(1) Table -> Merge Identical Cores -> Compact LALR(1) Table",
                    "LALR CLR LR(1) parser comparison diagram",
                ),
                LearnChapter(
                    7,
                    "Syntax-Directed Translation & Attributes",
                    "SDD vs SDT, Synthesized vs Inherited Attributes, Dependency Graphs, S-Attributed & L-Attributed Definitions, Postfix/AST Construction Actions",
                    false,
                    "Parse Tree Nodes -> Attach Attribute Rules -> Build Dependency Graph -> Topological Eval (Bottom-Up/DFS) -> AST",
                    "Syntax directed translation dependency graph",
                ),
                LearnChapter(
                    8,
                    "Symbol Tables & Scope Resolution",
                    "Lexical vs Dynamic Scoping, Chained Hash Tables, Scope Stacks, Activation Records, Static/Dynamic Links, Heap vs Stack Allocation",
                    false,
                    "Nested Block Entry -> Push Scope Hash Table -> Insert/Lookup Declarations -> Resolve Shadowing -> Pop on Exit",
                    "Symbol table nested scope activation record",
                ),
                LearnChapter(
                    9,
                    "Semantic Analysis & Type Checking",
                    "Type Systems, Static vs Dynamic, Type Equivalence (Structural vs Name), Coercion & Implicit Casting, Overload Resolution, Hindley-Milner Inference",
                    false,
                    "Decorated AST -> Type Rules & Symbol Lookup -> Compatibility/Coercion Check -> Type-Annotated AST or Diagnostics",
                    "Semantic analysis type checking AST",
                ),
                LearnChapter(
                    10,
                    "Intermediate Code Gen: Three-Address Code & SSA",
                    "TAC Formats (Quadruples, Triples, Indirect Triples), Control-Flow Graphs, Basic Blocks, Dominator Trees, Dominance Frontier, Phi Nodes & SSA",
                    false,
                    "Typed AST -> Lower to Three-Address Code -> Split Basic Blocks (CFG) -> Dominators -> Insert φ-Nodes (SSA Form)",
                    "Three address code SSA control flow graph",
                ),
                LearnChapter(
                    11,
                    "Machine-Independent Optimization & Dataflow Analysis",
                    "Constant Folding, Dead Code Elimination, CSE, LICM, Strength Reduction, Reaching Definitions, Live Variable Analysis, Available Expressions, Lattices",
                    false,
                    "CFG / SSA IR -> Fixed-Point Dataflow Equations (IN/OUT) -> Identify Redundancies/Dead Defs -> Transform & Verify",
                    "Compiler dataflow analysis reaching definitions CFG",
                ),
                LearnChapter(
                    12,
                    "Register Allocation, Code Generation & LLVM",
                    "Instruction Selection (Maximal Munch/BURS), Interference Graph, Chaitin-Briggs Graph Coloring, Spilling, Peephole Opt, LLVM IR & Pass Pipeline",
                    false,
                    "Optimized IR -> Instruction Selection -> Liveness & Interference Graph -> K-Color Register Alloc -> Machine Assembly",
                    "Register allocation graph coloring LLVM pipeline",
                ),
            ),
        ),
        MasterSyllabusTemplate(
            id = "ai_ml",
            displayTitle = "AI & Machine Learning",
            aliases = setOf(
                "machine learning",
                "ai ml",
                "ai & ml",
                "ai/ml",
                "aiml",
                "artificial intelligence",
                "data science",
            ),
            chapters = listOf(
                LearnChapter(
                    1,
                    "AI Problem Solving: BFS, DFS, A* & Minimax",
                    "Intelligent Agents, State-Space Search, Uninformed Search (BFS/DFS/UCS/IDS), Admissible Heuristics, A*, Game Trees, Minimax & Alpha-Beta Pruning",
                    false,
                    "Initial State -> Frontier Expansion (g(n)+h(n)) -> Admissible A* / Minimax Alpha-Beta -> Optimal Action Path",
                    "A star search minimax alpha beta pruning tree",
                ),
                LearnChapter(
                    2,
                    "Linear Algebra & Matrix Calculus for ML",
                    "Vectors, Norms, Projections, Rank, Eigenvalues/Eigenvectors, SVD, Positive Definite Matrices, Gradients, Jacobians, Hessians & Chain Rule",
                    false,
                    "Data Matrix X -> Linear Map / SVD Decomposition -> Loss Scalar L(θ) -> Gradient ∇L & Hessian H -> Update Direction",
                    "Singular value decomposition matrix calculus ML",
                ),
                LearnChapter(
                    3,
                    "Probability, Bayes, Distributions & Information Theory",
                    "Conditional Probability, Bayes Theorem, Gaussian/Bernoulli/Poisson/Beta, MLE vs MAP, Entropy, Cross-Entropy, KL Divergence & Mutual Information",
                    false,
                    "Prior P(θ) + Likelihood P(D|θ) -> Bayes Posterior P(θ|D) -> MLE/MAP Estimate -> KL Divergence / Cross-Entropy Loss",
                    "Bayes theorem probability distribution KL divergence",
                ),
                LearnChapter(
                    4,
                    "Data Preprocessing, EDA & Feature Engineering",
                    "Missingness (MCAR/MAR/MNAR), Outliers, Scaling (Standard/MinMax/Robust), One-Hot & Target Encoding, Leakage Prevention, Feature Selection",
                    false,
                    "Raw Dataset -> Train/Val/Test Split -> Fit Imputer/Scaler/Encoder on Train -> Transform All -> Clean Feature Matrix",
                    "Machine learning data preprocessing pipeline",
                ),
                LearnChapter(
                    5,
                    "Linear & Polynomial Regression + Regularization",
                    "OLS Closed Form (Normal Equation), Geometric Projection, Polynomial Basis, Multicollinearity, VIF, Ridge (L2), Lasso (L1) & Elastic Net",
                    false,
                    "Features X -> Design Matrix Φ(X) -> MSE Loss + L1/L2 Penalty -> Normal Eq / Coordinate Descent -> Regularized Fit",
                    "Ridge L2 Lasso L1 regularization contour plot",
                ),
                LearnChapter(
                    6,
                    "Logistic Regression & Classification Metrics",
                    "Sigmoid, Log-Odds, Binary Cross-Entropy Derivation, Softmax Multi-Class, Confusion Matrix, Precision/Recall/F1, ROC-AUC vs PR-AUC, Calibration",
                    false,
                    "Linear Score z=wᵀx+b -> Sigmoid σ(z) -> BCE Loss -> Probability Threshold τ -> Confusion Matrix / ROC & PR Curves",
                    "Logistic regression sigmoid ROC curve confusion matrix",
                ),
                LearnChapter(
                    7,
                    "Gradient Descent Variants: SGD, Momentum & Adam",
                    "Batch/Mini-Batch/SGD, Learning Rate Schedules, Polyak Momentum, Nesterov, AdaGrad, RMSProp, Adam Bias Correction, AdamW & Saddle Points",
                    false,
                    "Loss Landscape L(θ) -> Mini-Batch Gradient g_t -> First/Second Moments (m_t, v_t) -> AdamW Step -> Converged θ*",
                    "Gradient descent momentum Adam optimizer convergence",
                ),
                LearnChapter(
                    8,
                    "Decision Trees, Information Gain & Gini Impurity",
                    "ID3/C4.5/CART Algorithms, Entropy, Information Gain, Gain Ratio, Gini Index, Continuous Splits, Regression Trees, Pre/Post-Pruning (Cost-Complexity)",
                    false,
                    "Node Dataset -> Evaluate Candidate Splits (IG / Gini / MSE) -> Best Partition -> Recursive Grow -> Cost-Complexity Prune",
                    "Decision tree gini impurity information gain split",
                ),
                LearnChapter(
                    9,
                    "Random Forests, Gradient Boosting & XGBoost",
                    "Bagging & Variance Reduction, Random Feature Subspaces, OOB Error, AdaBoost, Gradient Boosting Pseudo-Residuals, XGBoost Second-Order Gain & LightGBM",
                    false,
                    "Base Learners -> Parallel Bagging (Random Forest) vs Sequential Residual Fit (GBDT/XGBoost) -> Low-Error Ensemble",
                    "Random forest vs gradient boosting XGBoost diagram",
                ),
                LearnChapter(
                    10,
                    "Support Vector Machines & Kernel Trick",
                    "Hard & Soft Margin Hyperplanes, Slack Variables, Primal-to-Dual Lagrangian, KKT Conditions, Support Vectors, RBF/Polynomial Kernels & Hinge Loss",
                    false,
                    "Input Points -> Kernel Map φ(x) -> Dual QP Optimization (KKT) -> Support Vectors Only -> Max-Margin Boundary",
                    "Support vector machine margin kernel trick RBF",
                ),
                LearnChapter(
                    11,
                    "k-NN, Naive Bayes & Dimensionality Reduction (PCA)",
                    "Distance Metrics, Curse of Dimensionality, KD-Trees, Gaussian/Multinomial/Bernoulli Naive Bayes, Laplace Smoothing, PCA Covariance Eigen-Projection",
                    false,
                    "High-D Features -> Covariance Matrix Σ -> Top-k Eigenvectors -> Projected Subspace Z -> k-NN / Naive Bayes Classifier",
                    "Principal component analysis PCA projection diagram",
                ),
                LearnChapter(
                    12,
                    "Unsupervised Learning: K-Means, DBSCAN & GMM",
                    "K-Means Lloyd's Algorithm, K-Means++, Elbow/Silhouette Score, Hierarchical Agglomerative Clustering, DBSCAN Core/Border/Noise, GMM & EM Algorithm",
                    false,
                    "Unlabeled Points -> Similarity / Density Model -> Assign/E-Step -> Update/M-Step -> Validated Clusters & Anomalies",
                    "K-means DBSCAN Gaussian mixture clustering comparison",
                ),
                LearnChapter(
                    13,
                    "Bias-Variance, Cross-Validation & Hyperparameter Tuning",
                    "Exact Bias-Variance Decomposition, Underfitting vs Overfitting, K-Fold/Stratified/Time-Series CV, Nested CV, Grid/Random/Bayesian (TPE) Search",
                    false,
                    "Model Capacity -> Stratified/Nested CV Splits -> Bias-Variance Diagnostics -> Bayesian Search -> Locked Test Score",
                    "Bias variance tradeoff learning curve cross validation",
                ),
                LearnChapter(
                    14,
                    "MLOps, Model Serving, Drift & AI Ethics",
                    "Reproducible Pipelines, Feature Stores, Batch vs Real-Time Serving, Shadow/Canary Rollouts, Data/Concept Drift (PSI/KS), SHAP/LIME & Fairness Audits",
                    false,
                    "Versioned Data + Code -> Train/Registry -> Shadow/Canary Serve -> Monitor Drift (PSI/KS) -> Retrain + Fairness Audit",
                    "MLOps lifecycle architecture model drift monitoring",
                ),
            ),
        ),
        MasterSyllabusTemplate(
            id = "dl_genai",
            displayTitle = "Deep Learning & Generative AI (LLMs)",
            aliases = setOf(
                "deep learning",
                "generative ai",
                "genai",
                "llm",
                "llms",
                "transformers",
                "nlp",
            ),
            chapters = listOf(
                LearnChapter(
                    1,
                    "Perceptron, MLP & Activation Functions",
                    "Perceptron Convergence, XOR Limitation, Multi-Layer Perceptrons, Universal Approximation, Sigmoid/Tanh/ReLU/LeakyReLU/GELU/SwiGLU, Softmax",
                    false,
                    "Input Vector x -> Affine Layer Wx+b -> Non-Linear Activation (ReLU/GELU/SwiGLU) -> Hidden Representations -> Output Logits",
                    "Multilayer perceptron neural network activation functions",
                ),
                LearnChapter(
                    2,
                    "Backpropagation & Computational Graphs",
                    "Forward/Reverse-Mode Autodiff, Computational DAG, Multivariate Chain Rule, Local Upstream Gradients, Vanishing/Exploding Norms, Gradient Checking",
                    false,
                    "Forward Pass DAG -> Scalar Loss L -> Reverse Topological Sweep -> Multiply Local × Upstream Grad -> Parameter Gradients",
                    "Backpropagation computational graph reverse mode autodiff",
                ),
                LearnChapter(
                    3,
                    "Training Stability: BatchNorm, LayerNorm, Dropout & Init",
                    "Internal Covariate Shift Debate, BatchNorm vs LayerNorm vs RMSNorm, Pre-LN vs Post-LN, Xavier/He Init, Inverted Dropout, Weight Decay & Clipping",
                    false,
                    "Xavier/He Init -> Pre-LayerNorm/RMSNorm -> Linear + Activation -> Inverted Dropout -> Grad Clip & AdamW Update",
                    "Batch normalization vs layer normalization diagram",
                ),
                LearnChapter(
                    4,
                    "CNNs, Convolutions, Pooling & ResNet",
                    "2D Convolution Math, Output Shape Formula, Receptive Field, Stride/Padding/Dilation, Depthwise Separable Conv, Residual Skip Connections & ViT Bridge",
                    false,
                    "Image Tensor -> Conv Kernels + BN + ReLU -> Residual Skip F(x)+x -> Downsample/Global Avg Pool -> Class Logits",
                    "Convolutional neural network ResNet skip connection",
                ),
                LearnChapter(
                    5,
                    "Sequence Models: RNN, LSTM, GRU & Vanishing Gradients",
                    "Recurrent Weight Sharing, BPTT, Spectral Radius Gradient Decay/Explosion, LSTM Cell State Gates (i,f,o), GRU Update/Reset Gates, Seq2Seq Bottleneck",
                    false,
                    "Token x_t + Prev State h_{t-1} -> Forget/Input/Output Gates -> Cell State Highway c_t -> Hidden Output h_t",
                    "LSTM cell architecture gates vanishing gradient",
                ),
                LearnChapter(
                    6,
                    "Attention Mechanism & Scaled Dot-Product",
                    "Bahdanau Additive vs Luong Multiplicative Attention, Q/K/V Projections, 1/sqrt(d_k) Variance Proof, Causal Masking, Multi-Head Subspaces & Cross-Attention",
                    false,
                    "Tokens -> Linear Q,K,V -> QKᵀ/√d_k -> Optional Causal Mask -> Softmax Weights -> Weighted Sum × V -> Head Concat",
                    "Scaled dot product multi head attention diagram",
                ),
                LearnChapter(
                    7,
                    "Transformer Architecture: Encoder-Decoder",
                    "Self-Attention Sublayer, Position-Wise FFN / SwiGLU, Residual Streams, Pre-Norm Blocks, Encoder-Only vs Decoder-Only vs Enc-Dec, FlashAttention Intuition",
                    false,
                    "Embeddings + Pos -> N×[Norm -> Multi-Head Attention -> +Res -> Norm -> FFN/SwiGLU -> +Res] -> LM Head Logits",
                    "Transformer architecture Vaswani encoder decoder",
                ),
                LearnChapter(
                    8,
                    "Tokenization (BPE/WordPiece) & Positional Encodings",
                    "Byte-Pair Encoding (BPE), WordPiece, Unigram LM/SentencePiece, Byte-Level Edge Cases, Sinusoidal PE, Learned PE, RoPE Rotary Embeddings & ALiBi",
                    false,
                    "Raw Unicode Text -> Regex Pre-Tokenize -> BPE Merge Table -> Token IDs -> Embedding Table + RoPE Rotation",
                    "Byte pair encoding RoPE rotary positional embedding",
                ),
                LearnChapter(
                    9,
                    "Pretraining Objectives: GPT, BERT & Scaling Laws",
                    "Causal LM vs Masked LM vs Span Corruption, Chinchilla Compute-Optimal Scaling Laws, Data Filtering/Dedup, Curriculum Mixing, Emergent Abilities & Loss Curves",
                    false,
                    "Web/Code Corpus -> Dedup & Quality Filter -> MLM (BERT) or Next-Token (GPT) Loss -> Chinchilla Compute Allocation",
                    "Chinchilla scaling laws BERT vs GPT pretraining",
                ),
                LearnChapter(
                    10,
                    "Prompt Engineering & Structured Outputs",
                    "Zero/Few-Shot In-Context Learning, Chain-of-Thought, Self-Consistency, Tree-of-Thoughts, System Prompts, JSON Schema Constrained Decoding & CFG Masks",
                    false,
                    "System + Few-Shot Context -> CoT Reasoning Trace -> Constrained Token Logit Mask -> Validated JSON Schema Output",
                    "Chain of thought prompting constrained JSON decoding",
                ),
                LearnChapter(
                    11,
                    "Vector Embeddings & RAG Architecture",
                    "Bi-Encoder vs Cross-Encoder, Dense Retrieval, HNSW & IVF-PQ ANN Indexes, Chunking Strategies, Hybrid BM25+Dense RRF, Reranking & RAG Evaluation",
                    false,
                    "Docs -> Smart Chunk + Embed -> HNSW Vector DB -> Hybrid Query (BM25+Dense) -> Cross-Encoder Rerank -> Grounded LLM",
                    "Retrieval augmented generation RAG architecture diagram",
                ),
                LearnChapter(
                    12,
                    "Fine-Tuning: LoRA, QLoRA, RLHF & DPO",
                    "Full SFT vs PEFT, Low-Rank Adaptation ΔW=BA, QLoRA NF4 + Double Quant, Bradley-Terry Reward Models, PPO KL Penalty, Direct Preference Optimization (DPO)",
                    false,
                    "Base Model -> SFT + LoRA/QLoRA Adapters -> Preference Pairs (y_w, y_l) -> RLHF/PPO or Direct DPO Loss -> Aligned LLM",
                    "LoRA fine tuning RLHF DPO alignment pipeline",
                ),
                LearnChapter(
                    13,
                    "Inference Optimization: KV-Cache, Quantization & Speculative Decoding",
                    "Prefill vs Decode Compute/Memory Bounds, Arithmetic Intensity, KV-Cache Sizing, MQA/GQA/MLA, PagedAttention, GPTQ/AWQ INT4/FP8 & Speculative Decoding",
                    false,
                    "Prompt Prefill (Compute-Bound) -> Paged KV-Cache -> GQA + INT4/FP8 Decode -> Speculative Draft Verify -> Low Latency",
                    "LLM KV cache PagedAttention speculative decoding",
                ),
                LearnChapter(
                    14,
                    "AI Agents, Tool Calling, Evals & Safety",
                    "ReAct Loop, Function Calling Schemas, Short/Long-Term Memory, Multi-Agent Orchestration, Offline Eval Harnesses (LLM-as-Judge), Prompt Injection & Guardrails",
                    false,
                    "Goal -> Plan/Reason -> Tool Call Schema -> Sandboxed Exec -> Observe & Reflect -> Guardrail Check + Eval Logging",
                    "AI agent ReAct tool calling architecture safety guardrails",
                ),
            ),
        ),
    )

    fun deepModules(templateId: String, chapterNumber: Int): List<DeepLearnSubModule>? =
        when (templateId) {
            "discrete_toc" -> discreteTocModules(chapterNumber)
            "compiler_design" -> compilerDesignModules(chapterNumber)
            "ai_ml" -> aiMlModules(chapterNumber)
            "dl_genai" -> dlGenAiModules(chapterNumber)
            else -> null
        }

    private fun m(title: String, mins: Int, focus: String) =
        DeepLearnSubModule(0, title, mins, focus)

    // -------------------------------------------------------------------------
    // 1. Discrete Math & Theory of Computation (13 chapters × 6 = 78 modules)
    // -------------------------------------------------------------------------
    private fun discreteTocModules(num: Int): List<DeepLearnSubModule>? = when (num) {
        1 -> listOf(
            m("1. Propositions, Connectives & Truth-Table Semantics", 8, "Atomic propositions, negation/conjunction/disjunction, material implication p→q vacuous truth, biconditional, tautology/contradiction/contingency"),
            m("2. Logical Equivalences, De Morgan & Functional Completeness", 9, "Algebraic simplification laws, duality principle, contrapositive vs converse, NAND/NOR universality proving minimal connective sets"),
            m("3. Normal Forms: CNF, DNF, Minterms & Maxterms", 10, "Constructing PDNF/PCNF from truth tables, satisfiability (SAT) via CNF, Tseitin transformation intuition, counting non-equivalent Boolean functions 2^(2^n)"),
            m("4. First-Order Predicate Logic & Nested Quantifiers", 10, "Domains of discourse, ∀ and ∃ scope rules, quantifier negation equivalences, order swap trap ∀x∃y vs ∃y∀x, translating English proofs"),
            m("5. Rules of Inference, Resolution & Proof Techniques", 11, "Modus Ponens/Tollens, hypothetical syllogism, universal instantiation/generalization, Horn clause resolution refutation, direct/contrapositive/contradiction proofs"),
            m("6. Edge Cases, Paradoxes & GATE Logic Drills", 9, "Vacuously true implications on empty sets, Russell's paradox motivation, validity vs soundness, worked GATE multi-quantifier & tautology eliminations"),
        )
        2 -> listOf(
            m("1. Set Algebra, Power Sets & Cartesian Products", 8, "Subset vs element-of, power set cardinality 2^|A|, symmetric difference, indexed unions/intersections, Russell paradox and axiomatic boundaries"),
            m("2. Binary Relations, Matrices & Digraph Views", 9, "Relation representations, zero-one Boolean matrices, composition R∘S order trap, transitive closure and Warshall's algorithm trace"),
            m("3. Reflexive, Symmetric, Antisymmetric & Transitive Counting", 10, "Exact combinatorial counts of each relation type on n elements, irreflexive/asymmetric distinctions, simultaneous symmetric+antisymmetric edge case"),
            m("4. Equivalence Relations, Partitions & Quotient Sets", 10, "Proving equivalence classes partition A, canonical projection map, counting equivalence relations via Bell numbers B_n, modular congruence example"),
            m("5. Posets, Hasse Diagrams & Lattice Properties", 10, "Partial vs total orders, maximal/minimal vs greatest/least elements, LUB (join) and GLB (meet), lattice axioms, distributive & Boolean lattices"),
            m("6. Functions, Bijections, Countability & GATE Q&A", 11, "Injective/surjective/bijective proofs, inverse existence, Schröder-Bernstein intuition, Cantor's diagonalization proving |R|>|N|, worked relation-counting exam questions"),
        )
        3 -> listOf(
            m("1. Product/Sum Rules, Permutations & Stars-and-Bars", 9, "Ordered vs unordered selections with/without repetition, multinomial coefficients, stars-and-bars positive vs non-negative integer solutions"),
            m("2. Principle of Inclusion-Exclusion (PIE) & Derangements", 10, "General alternating-sum formula, onto function count via Stirling numbers, derangement recurrence D_n, Euler totient derived from PIE"),
            m("3. Pigeonhole Principle (Basic & Generalized) Proofs", 9, "⌈n/k⌉ lower bound, Erdős-Szekeres monotonic subsequence proof, modular subset sum collision, geometric distance traps in unit squares"),
            m("4. Linear Recurrence Relations & Characteristic Roots", 11, "Homogeneous distinct vs repeated roots, non-homogeneous particular solutions, Fibonacci closed form (Binet), Master-theorem bridge for divide-and-conquer"),
            m("5. Ordinary & Exponential Generating Functions", 11, "Encoding sequences as formal power series, binomial series for negative exponents, solving recurrences via partial fractions, Catalan numbers C_n derivation"),
            m("6. Overcounting Traps & GATE Combinatorics Practice", 9, "Circular permutations & necklace symmetry (Burnside intuition), double-counting proofs, worked integer-solution and derangement problems"),
        )
        4 -> listOf(
            m("1. Graph Representations, Degrees & Handshaking Lemma", 8, "Simple/multi/pseudographs, adjacency matrix vs list tradeoffs, Σdeg(v)=2|E|, odd-degree vertex parity corollary, Havel-Hakimi graphic sequence test"),
            m("2. Connectivity, Cuts, Isomorphism & Special Graphs", 9, "Walk/trail/path/cycle definitions, vertex vs edge connectivity (κ≤λ≤δ), bipartite 2-colorability iff no odd cycles, isomorphism invariants & failure traps"),
            m("3. Eulerian Trails/Circuits vs Hamiltonian Cycles", 10, "Necessary and sufficient degree conditions for Euler graphs, Fleury/Hierholzer intuition, Dirac & Ore sufficient conditions for Hamiltonian cycles, NP-hardness contrast"),
            m("4. Trees, Spanning Trees & Prüfer Sequences", 9, "Equivalent tree characterizations (|E|=|V|-1, unique paths), Cayley's formula n^(n-2) via Prüfer bijection, MST cut/cycle properties, Kirchhoff matrix-tree intuition"),
            m("5. Planar Graphs, Euler Formula & Kuratowski Theorem", 10, "Proving V-E+F=2 by induction, |E|≤3V-6 and triangle-free |E|≤2V-4 bounds, proving K_5 and K_{3,3} non-planar, dual graphs and face degrees"),
            m("6. Graph Coloring, Chromatic Polynomials & GATE Drills", 10, "Chromatic number χ(G) bounds, Brooks & Four-Color theorems, edge coloring (Vizing), chromatic polynomial deletion-contraction, matching/Hall's theorem Q&A"),
        )
        5 -> listOf(
            m("1. Divisibility, Primes & Fundamental Theorem of Arithmetic", 8, "Division algorithm uniqueness, prime factorization exponent rules for GCD/LCM, Euclid's proof of infinitely many primes, Sieve of Eratosthenes complexity"),
            m("2. Euclidean & Extended Euclidean Algorithm Trace", 9, "Lamé's theorem step bound, Bézout's identity ax+by=gcd(a,b), step-by-step tabular trace finding modular multiplicative inverse a^(-1) mod m"),
            m("3. Modular Arithmetic, Fermat Little & Euler Totient", 10, "Residue classes Z_m, binary exponentiation O(log k), Fermat's a^(p-1)≡1 mod p, Euler's φ(n) multiplicativity and a^φ(n)≡1, Carmichael trap"),
            m("4. Chinese Remainder Theorem & RSA Cryptosystem", 10, "Simultaneous linear congruences with pairwise coprime moduli, constructive CRT trace, RSA keygen/encrypt/decrypt correctness proof, padding/small-e attacks"),
            m("5. Groups, Subgroups, Cosets & Lagrange's Theorem", 11, "Closure/associativity/identity/inverse axioms, cyclic groups & generators, order of elements, Lagrange |H| divides |G|, homomorphism kernel & normal subgroups"),
            m("6. Rings, Fields, Finite Fields GF(p^k) & GATE Q&A", 9, "Zero divisors vs integral domains, fields Z_p when p is prime, polynomial arithmetic over GF(2^n) for AES/CRC, worked modular inverse & group order problems"),
        )
        6 -> listOf(
            m("1. Alphabets, Strings, Languages & Kleene Operations", 8, "Σ*, Σ+, ε vs ∅ distinction (critical trap!), language concatenation, reversal, Kleene star/plus algebraic identities, cardinality countability of languages"),
            m("2. Regular Expression Syntax, Precedence & Equivalence", 9, "Operator precedence (* > concat > +), translating English specs into compact regexes, algebraic identities (R+ε)*=R*, subtle empty-string edge cases"),
            m("3. Arden's Lemma & Deriving Regex from Finite Automata", 10, "Exact statement R=Q+RP ⇒ R=QP* with ε∉P requirement, multi-state linear equation elimination worked trace, handling null transitions cleanly"),
            m("4. Regular Grammars (Right- & Left-Linear) Equivalence", 9, "Bidirectional conversion between finite automata and right-linear grammars, why mixing left- and right-linear rules breaks regularity (a^n b^n counterexample)"),
            m("5. Closure & Decision Properties of Regular Languages", 10, "Union, concat, star, complement, intersection (product construction), reversal, homomorphism, inverse homomorphism, decidable emptiness/finiteness/equivalence"),
            m("6. Tricky ∅ vs ε Traps & GATE Regex Drills", 8, "Counting states, matching regexes to languages, disproving false regex identities by counterexample, fast exam heuristics for regular closure questions"),
        )
        7 -> listOf(
            m("1. Deterministic Finite Automata (DFA) 5-Tuple & δ*", 9, "Formal (Q,Σ,δ,q_0,F), inductive extended transition δ*(q,wa), total transition function requirement & dead/trap state role, exact state-count intuition"),
            m("2. Systematic DFA Design Patterns", 10, "Modulo-k remainder automata, substring vs subsequence acceptance, binary divisibility, ending/starting constraints, Cartesian product DFA for intersection/union"),
            m("3. Nondeterministic Finite Automata (NFA) Semantics", 9, "Existential branching δ: Q×Σ→2^Q, parallel computation tree vs lucky-guess view, why NFA handles ends-with/kth-from-end in fewer states"),
            m("4. ε-NFA & Computing ε-Closure Accurately", 9, "Spontaneous ε-moves, graph DFS/BFS for ε-closure(S), extended transition formula ε-close(δ(ε-close(q,ε),a)), avoiding cyclic ε-loop bugs"),
            m("5. Powerset / Subset Construction (NFA → DFA Trace)", 11, "Reachable-subset BFS algorithm generating only accessible macro-states, full worked trace converting 3-state NFA to DFA, worst-case 2^n exponential blowup proof"),
            m("6. Mealy & Moore Machines + GATE State-Count Q&A", 9, "Transducers outputting on transitions vs states, length n vs n+1 output behavior, Mealy↔Moore conversion, tricky GATE minimum-state DFA questions"),
        )
        8 -> listOf(
            m("1. Reachable States & Equivalence Relation Intuition", 8, "Pruning unreachable states first, distinguishability relation x≈_L y, why two states are identical iff all future suffixes agree on accept/reject"),
            m("2. Myhill-Nerode Theorem & Index Proofs", 11, "Formal statement of R_L, proving regularity iff finite index, exact minimal DFA state count = number of equivalence classes, proving a^n b^n non-regular directly"),
            m("3. Hopcroft Partition Refinement & Table-Filling Trace", 11, "Step-by-step worked trace of 0-equivalence, 1-equivalence, ..., k-equivalence partitions, triangular pair-marking table algorithm, merging quotient states"),
            m("4. Pumping Lemma Statement & Adversarial Game", 10, "Exact quantifier order ∃p ∀w (|w|≥p) ∃xyz (|xy|≤p, |y|≥1) ∀i xy^iz∈L, 4-step adversarial game framing so proofs never pick wrong strings"),
            m("5. Non-Regular Proofs: Primes, Palindromes & Closure Tricks", 10, "Proving {a^n b^n}, {a^p : p prime}, {ww}, and equal-count languages non-regular, using intersection with a*b* before pumping to crush hard cases"),
            m("6. Converse Fallacy & GATE Decidability/Minimization Drills", 8, "Why satisfying Pumping Lemma does NOT prove regularity (counterexample language), checking DFA equivalence via symmetric difference emptiness, exam traps"),
        )
        9 -> listOf(
            m("1. Context-Free Grammar 4-Tuple & Sentential Forms", 8, "Variables/terminals/productions/start symbol, designing CFGs for palindromes, balanced parens, arithmetic precedence, and {a^i b^j c^k : i=j or j=k}"),
            m("2. Leftmost/Rightmost Derivations & Parse Trees", 9, "Step-by-step derivation trees, yield vs sentential form, why parse trees abstract away derivation order when grammar is unambiguous"),
            m("3. Ambiguity, Dangling Else & Inherent Ambiguity", 10, "Exhibiting two distinct leftmost derivations for one string, fixing expression precedence/associativity, classic {a^n b^n c^m} ∪ {a^n b^m c^m} inherently ambiguous proof"),
            m("4. CFG Simplification: Useless, ε & Unit Productions", 10, "Exact safe order (nullable/ε → unit → generating → reachable), worked grammar trace removing every forbidden rule without changing L(G)\\{ε}"),
            m("5. Chomsky Normal Form (CNF) & CYK Intuition", 10, "A→BC or A→a rules, binarizing long RHS and isolating terminals, derivation height/length theorem (2n-1 steps for length n), O(n^3 |G|) CYK DP overview"),
            m("6. Greibach Normal Form (GNF) & GATE CFG Drills", 9, "A→aα rule structure, left-recursion elimination bridge to PDA conversion, closure under union/concat/star vs non-closure under intersection & complement"),
        )
        10 -> listOf(
            m("1. PDA Formal 7-Tuple & Stack Computation Model", 9, "Transitions δ(q,a,X)→{(p,γ)}, instantaneous descriptions (q,w,γ)⊢*, replacing top of stack with ε (pop) vs X (noop) vs YX (push)"),
            m("2. Designing NPDAs for Non-Regular Languages", 10, "Worked transitions for {a^n b^n}, {wcw^R}, {ww^R} nondeterministic midpoint guessing, equal 0s/1s, and {a^i b^j c^k : i=j or j=k}"),
            m("3. Empty-Stack vs Final-State Acceptance Equivalence", 9, "Formal conversion proofs adding fresh bottom marker Z_0 and ε-draining state, subtle ε-acceptance trap when converting between modes"),
            m("4. CFG ↔ PDA Equivalence Constructions", 11, "Top-down leftmost-derivation simulation PDA from any CFG (single-state construction trace), triple-state [p,A,q] reverse conversion intuition"),
            m("5. DPDA vs NPDA & Deterministic CFLs (DCFL)", 10, "Determinism constraints (no input+ε conflict), why {ww^R} is CFL but NOT DCFL, DCFL closure under complement and intersection with regular languages"),
            m("6. Pumping Lemma for CFLs & GATE Closure Matrix", 9, "Splitting w=uvxyz with |vxy|≤p, |vy|≥1, proving {a^n b^n c^n} and {ww} non-CFL, Ogden's lemma mention, complete REG vs DCFL vs CFL closure table"),
        )
        11 -> listOf(
            m("1. Standard Turing Machine 7-Tuple & ID Tracing", 9, "Two-way infinite tape, blank symbol ⊔, read/write/move transitions, halting accept/reject vs infinite loop, full ID trace for {0^n 1^n} zig-zag marking"),
            m("2. Designing TMs as Deciders, Recognizers & Transducers", 10, "Marking strategies for {a^n b^n c^n} and {ww}, unary addition/subtraction/proper subtraction, binary incrementer, subroutine composition"),
            m("3. TM Variants & Equivalence Proofs", 10, "Multi-track, multi-tape (O(t^2) simulation), stay-put option, doubly-infinite tape, nondeterministic TM (BFS tree simulation with 3 tapes) — zero extra computability power"),
            m("4. Linear Bounded Automata (LBA) & Chomsky Hierarchy", 9, "Space-bounded tape markers producing context-sensitive languages (CSL), strict containment REG ⊂ DCFL ⊂ CFL ⊂ CSL ⊂ REC ⊂ RE ⊂ All"),
            m("5. Universal Turing Machine (UTM) & Church-Turing Thesis", 10, "Binary encoding ⟨M,w⟩, 3-tape UTM simulation loop, stored-program architecture link, why lambda calculus, μ-recursive functions & TMs coincide"),
            m("6. Enumerators, Non-RE Languages & GATE Q&A", 9, "Equivalence of RE languages and enumerators, lexicographic enumeration proving decidability, counting proof that uncountably many languages are non-RE"),
        )
        12 -> listOf(
            m("1. Recursive (Decidable) vs Recursively Enumerable (RE)", 9, "Halting guarantees, dovetailing theorem: L is decidable iff both L and L̅ are RE, closure properties matrix for REC and RE (complement trap)"),
            m("2. Cantor Diagonalization & Uncomputability of HALT_TM", 11, "Diagonalizing matrix of all TMs against all encodings, self-referential paradox machine D proving A_TM and HALT_TM are RE but NOT decidable"),
            m("3. Mapping Reductions (A ≤_m B) Direction Rules", 11, "Computable total function w∈A ⇔ f(w)∈B, the critical direction rule (known undecidable on LEFT!), using reductions to prove E_TM, EQ_TM, and REGULAR_TM undecidable"),
            m("4. Rice's Theorem & Trivial Semantic Properties", 10, "Exact preconditions (language property, non-trivial), instant proofs that 'L(M) is empty/finite/regular/contains ε' are undecidable, syntactic counterexamples ('≥5 states')"),
            m("5. Undecidable CFL Problems & Post Correspondence (PCP)", 9, "PCP domino problem and Modified PCP intuition, deriving undecidability of CFG ambiguity, L(G_1)∩L(G_2)=∅, and L(G)=Σ* via valid computation histories"),
            m("6. Complete Decidability Table & GATE Exam Rapid Drill", 8, "Side-by-side matrix (Emptiness, Finiteness, Membership, Equivalence, Ambiguity across DFA/PDA/CFG/LBA/TM), eliminating trick options cleanly"),
        )
        13 -> listOf(
            m("1. Time Complexity, Asymptotics & Time Hierarchy", 9, "Deterministic T(n) vs nondeterministic N(n), cobham/polynomial robustness across TM models, polynomial simulation overhead, deterministic time hierarchy intuition"),
            m("2. Classes P, NP & Polynomial-Time Verifiers", 10, "Certificate/witness definition of NP, equivalence to polynomial NTM, concrete examples (MST/Shortest Path/Primes in P; SAT/Coloring/Hamiltonian Cycle in NP), co-NP"),
            m("3. Polynomial-Time Mapping Reductions (≤_p)", 10, "Preserving tractability and hardness, transitivity, NP-Hard vs NP-Complete distinction (remember: HALT_TM is NP-Hard but NOT NP-Complete!)"),
            m("4. Cook-Levin Theorem: Proving SAT is NP-Complete", 11, "Encoding accepting NTM computation tableau of size n^k × n^k into CNF clauses (cell, start, move-window, accept), Boolean formulas as universal verifier"),
            m("5. Classic NP-Complete Reduction Chain", 11, "Worked gadgets: SAT ≤_p 3-SAT, 3-SAT ≤_p Clique / Independent Set, Clique ≤_p Vertex Cover, Subset Sum ≤_p Partition, 3-Coloring & TSP intuition"),
            m("6. Space Classes (L, NL, PSPACE), P=NP? & GATE Q&A", 9, "Savitch's theorem PSPACE=NPSPACE, TQBF completeness, coping with NP-hardness (approximation ratios, FPT, heuristics), classic exam misconceptions"),
        )
        else -> null
    }

    // -------------------------------------------------------------------------
    // 2. Compiler Design (12 chapters × 6 = 72 modules)
    // -------------------------------------------------------------------------
    private fun compilerDesignModules(num: Int): List<DeepLearnSubModule>? = when (num) {
        1 -> listOf(
            m("1. Language Processors: Compiler, Interpreter & JIT", 8, "Ahead-of-time vs interpretation vs hybrid JVM/V8 JIT tiering, latency vs peak throughput tradeoffs, transpilers and static analyzers"),
            m("2. All 6 Compiler Phases Traced on One Statement", 11, "Tracing `position = initial + rate * 60` step-by-step through Lexer, Parser, Semantic Analyzer, TAC IR, Optimizer, and Target CodeGen"),
            m("3. Analysis vs Synthesis & Error Handling Responsibilities", 9, "Frontend/Middle-end/Backend separation enabling N×M → N+M retargetability, symbol table & error handler spanning every phase"),
            m("4. Compiler Passes, Cousins & Linker/Loader Pipeline", 8, "Single-pass vs multi-pass constraints (forward references), preprocessor → compiler → assembler → linker → dynamic loader ELF flow"),
            m("5. Cross-Compilers, T-Diagrams & Bootstrapping", 10, "Tombstone (T) diagram composition algebra (S→T implemented in I), bootstrapping a compiler in itself via stage 0/1/2 double-compile trust check"),
            m("6. Phase-Attribution Traps & GATE Compiler Basics Q&A", 8, "Classifying real bugs (unterminated comment, dangling else, undeclared variable, type mismatch, div-by-zero) to the exact compiler phase"),
        )
        2 -> listOf(
            m("1. Tokens, Patterns, Lexemes & Why Separate Lexing?", 8, "Exact definitions, whitespace/comment stripping, lookahead simplification, portability & modularity gains over scannerless parsing"),
            m("2. Input Buffering, Buffer Pairs & Sentinel Trick", 9, "Double buffering with EOF sentinel cutting per-character boundary checks from 2 to 1, lexemeBegin/forward pointers, max-lexeme limit"),
            m("3. Thompson's Construction: Regex → ε-NFA", 10, "Compositional building blocks for base symbol, union, concat, and Kleene star, proving linear ≤2|r| states and O(1) outgoing edge invariants"),
            m("4. Subset Construction & Direct Regex-to-DFA (Syntax Tree)", 11, "Nullable/firstpos/lastpos/followpos equations building DFA directly from augmented regex `(r)#` without intermediate NFA, worked trace"),
            m("5. Lex/Flex Architecture & Disambiguation Rules", 10, "Longest-match (maximal munch) and rule-priority tie-breaking, start conditions for nested strings/comments, backtracking hazard on greedy patterns"),
            m("6. Tricky Edge Cases (FORTRAN Spaces, `>>`) & GATE Q&A", 8, "Context-sensitive lexer hacks (C typedef-name problem, C++ template `>>`), exact token counting exam drills, regex precedence traps"),
        )
        3 -> listOf(
            m("1. Designing CFGs for Real Programming Languages", 9, "Encoding operator precedence and left/right associativity cleanly, handling statements, blocks, declarations, and dangling-else resolution"),
            m("2. Immediate & Indirect Left Recursion Elimination", 11, "Exact transformation `A → Aα | β` to `A → βA'`, `A' → αA' | ε`, full cycle-ordering algorithm for mutual/indirect left recursion with worked trace"),
            m("3. Left Factoring for Predictive Determinism", 9, "Factoring common prefixes `A → αβ_1 | αβ_2` to delay decision until distinguishing token arrives, iterated longest-prefix factoring"),
            m("4. Computing FIRST Sets Rigorously (Including ε)", 10, "Formal fixed-point rules handling nullable prefixes `Y_1 Y_2 ... Y_k`, step-by-step worked trace on expression and statement grammars"),
            m("5. Computing FOLLOW Sets Rigorously (Including \$)", 10, "End-marker `\$` in start symbol, tail-position propagation `FOLLOW(A) ⊆ FOLLOW(B)`, nullable suffix propagation trap"),
            m("6. Grammar Transformation Pitfalls & GATE FIRST/FOLLOW Drills", 9, "Left recursion vs ambiguity myths, verifying equivalence before/after factoring, timed exam traces on tricky nullable grammars"),
        )
        4 -> listOf(
            m("1. Top-Down Parsing Intuition & Backtracking Overhead", 8, "Growing parse tree from root S to leaves left-to-right, why general backtracking takes exponential time, need for deterministic k-token lookahead"),
            m("2. LL(1) Conditions & Parsing Table Construction", 11, "Exact rules populating `M[A,a]` via FIRST(α) and FOLLOW(A) when ε∈FIRST(α), proving 3 disjointness conditions necessary & sufficient for LL(1)"),
            m("3. Predictive Stack Parser Execution Trace", 10, "Full stack/input/action trace parsing `id + id * id` using table `M`, recognizing match/expand/accept/error states cleanly"),
            m("4. Hand-Written Recursive Descent Parsers", 10, "One function per non-terminal, translating EBNF loops/optionals cleanly, combining recursive descent with Pratt precedence climbing for operators"),
            m("5. LL(1) Error Recovery: Panic-Mode & Phrase-Level", 9, "Synchronizing token sets built from FOLLOW(A) and statement keywords, avoiding infinite recovery loops, emitting helpful caret diagnostics"),
            m("6. Non-LL(1) Proofs (Ambiguous/Left-Rec) & GATE Drills", 8, "Proving every ambiguous or left-recursive grammar is NOT LL(1), spotting hidden FIRST/FOLLOW conflicts rapidly in MCQs"),
        )
        5 -> listOf(
            m("1. Bottom-Up Parsing, Rightmost Reverse & Handles", 9, "Shift-reduce intuition, tracing reverse rightmost derivation, exact definition of handle and viable prefixes (why handles appear only at stack top)"),
            m("2. Shift-Reduce Stack Mechanics & Conflict Types", 9, "Four actions (shift, reduce, accept, error), diagnosing shift-reduce (dangling else, expr precedence) and reduce-reduce conflicts with concrete stacks"),
            m("3. LR(0) Items, Augmented Grammar & CLOSURE/GOTO", 11, "Dot marker semantics, augmenting `S' → S`, exact CLOSURE and GOTO algorithms, constructing the full canonical collection C of LR(0) item sets"),
            m("4. LR(0) Parsing Table & Limitations", 9, "Filling shift, goto, and unconditional reduce rows, recognizing why LR(0) fails when a state has both dot-before-terminal and completed item"),
            m("5. SLR(1) Table Construction & Full Parse Trace", 11, "Restricting reductions `A → α` to `FOLLOW(A)` columns only, full worked action/goto stack simulation on arithmetic expressions"),
            m("6. LR(0) vs SLR(1) Conflicts & GATE Item-Counting Q&A", 9, "Canonical counterexample `S→L=R|R, L→*R|id, R→L` exposing SLR(1) deficiency, counting LR(0) states quickly in exams"),
        )
        6 -> listOf(
            m("1. Why SLR(1) Fails: Need for Context-Sensitive Lookahead", 8, "Revisiting `S→L=R|R` showing FOLLOW(R) leaks `=` into a state where `=` can never legally follow that specific reduction"),
            m("2. LR(1) Items `[A → α·β, a]` & CLOSURE Algorithm", 11, "Exact lookahead propagation `b ∈ FIRST(βa)`, step-by-step derivation of canonical LR(1) item sets demonstrating why lookaheads split states"),
            m("3. Canonical LR(1) (CLR) Table Construction & Size Blowup", 10, "Populating ACTION only on item lookahead `a`, exact error detection before shifting invalid tokens, memory cost of thousands of CLR states"),
            m("4. LALR(1) State Merging & Conflict Theorem", 11, "Merging CLR states with identical LR(0) cores, proving merging NEVER introduces shift-reduce conflicts (only rare reduce-reduce!), delayed error detection"),
            m("5. Complete Parser Power Hierarchy & Yacc/Bison", 10, "Strict containment `LL(1) ⊂ SLR(1) ⊂ LALR(1) ⊂ CLR(1) ⊂ Ambiguous`, disambiguation directives (%left/%right/%nonassoc) in Yacc/Bison"),
            m("6. Classic LALR Merge Proofs & GATE Comparison Drills", 8, "Recognizing grammars that are CLR(1) but NOT LALR(1), comparing table state counts (LR(0)=SLR(1)=LALR(1) << CLR(1))"),
        )
        7 -> listOf(
            m("1. SDD vs SDT: Attributes & Semantic Rules", 8, "Attaching attributes to grammar symbols, declarative Syntax-Directed Definitions vs procedural embedded-action Translation Schemes"),
            m("2. Synthesized vs Inherited Attributes & Dependency Graphs", 10, "Bottom-up synthesized flow vs parent/sibling inherited flow, building attribute dependency graphs, cycle detection for well-defined evaluation"),
            m("3. S-Attributed Definitions & Bottom-Up Evaluation", 9, "Restricting to synthesized attributes only, direct evaluation during LR reduce actions using parallel value stack, worked desk-calculator trace"),
            m("4. L-Attributed Definitions & Strict Left-to-Right Rules", 11, "Exact definition allowing inherited attributes only from parent or strictly left siblings, converting L-attributed SDDs into predictive LL/SDT actions"),
            m("5. AST Construction, Type Declarations & Backpatching", 10, "Building compact AST nodes instead of concrete parse trees, flowing type info via inherited attributes, boolean short-circuit backpatching (truelist/falselist/merge)"),
            m("6. Evaluation-Order Bugs & GATE Attribute Drills", 9, "Identifying S- vs L-attributed SDDs instantly, marker non-terminals in LR parsers for mid-rule actions, worked postfix & expression evaluation traces"),
        )
        8 -> listOf(
            m("1. Symbol Table Roles, Operations & Payload Fields", 8, "Insert/lookup/delete/scope-enter/exit, storing type signatures, offsets, alignment, mutability, linkage, and source spans for diagnostics"),
            m("2. Symbol Table Data Structures & Hash-Stack Design", 10, "Linear list vs BST vs scoped hash tables, cactus-stack / spaghetti-stack representation for lexical blocks, O(1) lookup and O(scope_vars) exit cleanup"),
            m("3. Static (Lexical) vs Dynamic Scoping Trace", 9, "Deep vs shallow binding for higher-order functions, tracing identical programs yielding different outputs under static vs dynamic scoping"),
            m("4. Runtime Memory Layout & Activation Record Anatomy", 10, "Code/Static/Heap/Stack segments, stack frame slots (params, return addr, saved regs, control/dynamic link, access/static link, locals, temps)"),
            m("5. Nested Procedures: Static Links vs Displays", 10, "Walking static link chains k hops for non-local lexical access, constant-time display array optimization, closures capturing heap-allocated environments"),
            m("6. Stack vs Heap Safety Traps & GATE Scoping Q&A", 8, "Dangling pointers to popped frames, recursion stack overflow, heap fragmentation vs bump/generational GC, worked scoping trace problems"),
        )
        9 -> listOf(
            m("1. Role of Semantic Analysis & Static vs Dynamic Typing", 8, "Context-sensitive rules beyond CFGs (declare-before-use, arity, return paths), type soundness theorem (progress + preservation intuition)"),
            m("2. Type Expressions, Constructors & Equivalence Rules", 10, "Recursive type trees (arrays, records, pointers, functions), Name vs Structural vs Declaration equivalence across C, Java, Go, and TypeScript"),
            m("3. Type Checking Expressions, Statements & Control Flow", 10, "Formal inference rules Γ ⊢ e : τ, checking assignment l-values, break/continue nesting, definite assignment & unreachable code checks"),
            m("4. Type Coercion, Promotion, Subtyping & Variance", 10, "Widening vs narrowing casts, overload resolution ambiguity, Liskov substitution, covariance/contravariance/invariance for generics & function types"),
            m("5. Polymorphism & Hindley-Milner Type Inference", 10, "Parametric vs ad-hoc vs subtype polymorphism, constraint generation, Robinson's unification algorithm worked trace, occurs-check preventing infinite types"),
            m("6. Tricky Type-System Edge Cases & GATE Q&A", 8, "Java covariant array runtime ArrayStoreException trap, C pointer-constness reading rules, void* casting & function-type equivalence drills"),
        )
        10 -> listOf(
            m("1. Why Intermediate Representation (IR)? Stack vs TAC", 8, "Decoupling source idioms from ISA quirks, postfix/stack IR vs linear Three-Address Code (at most 1 operator per line), high- vs low-level IR tiers"),
            m("2. TAC Implementations: Quadruples, Triples & Indirect Triples", 10, "Exact table layouts for `a = b * -c + b * -c`, comparing memory footprint, code-motion safety (why quadruples win during optimization), and indirect pointers"),
            m("3. Translating Expressions, Arrays & Boolean Control Flow", 10, "Row-major/column-major array address offset math, switch jump tables vs binary search trees, short-circuit `&&`/`||` via control-flow jumps"),
            m("4. Basic Blocks, Leaders & Control-Flow Graphs (CFG)", 9, "3 exact leader rules, partitioning TAC into maximal straight-line basic blocks, drawing directed CFG edges & detecting natural loops via back-edges"),
            m("5. Static Single Assignment (SSA), Dominators & φ-Nodes", 11, "Single-definition property, dominator tree & immediate dominator (idom), dominance frontier formula DF(X), exact Cytron φ-placement & renaming trace"),
            m("6. Lost-Copy / Swap Problem & GATE IR Counting Drills", 9, "Out-of-SSA translation hazards, counting minimum temporary variables & basic blocks for loops/nested branches, TAC equivalence exams"),
        )
        11 -> listOf(
            m("1. Local Optimizations & DAGs for Basic Blocks", 9, "Building expression DAGs inside a basic block, local common subexpression elimination (CSE), constant folding/propagation, algebraic identities, dead stores"),
            m("2. Machine-Independent Loop Optimizations", 10, "Loop-invariant code motion (LICM) hoisting conditions, induction variables & strength reduction (`i*4 → t+4`), loop unrolling, fusion, fission & tiling"),
            m("3. Dataflow Analysis Framework & Semilattice Theory", 10, "GEN/KILL transfer functions, forward vs backward direction, may (union) vs must (intersection) meet operators, monotone convergence guarantee"),
            m("4. Reaching Definitions & Available Expressions Traces", 11, "Exact IN/OUT equations, initializations (∅ vs U trap!), iterative fixed-point table trace on a 4-block CFG with a loop, feeding copy/constant propagation"),
            m("5. Live Variable Analysis & Dead Code Elimination", 10, "Backward dataflow equations `IN[B]=use_B∪(OUT[B]-def_B)`, worked trace computing live-at-exit sets, safely removing dead assignments & unreachable blocks"),
            m("6. Alias Analysis Pitfalls & GATE Dataflow Equation Q&A", 8, "Pointer aliasing invalidating CSE/LICM, conservative soundness rule, rapid identification of must/may/forward/backward attributes in MCQs"),
        )
        12 -> listOf(
            m("1. Target CodeGen Challenges & Instruction Selection", 9, "CISC vs RISC addressing modes, cost modeling, tree-pattern tiling with Maximal Munch (greedy) vs dynamic programming (BURS) optimal tiling"),
            m("2. Next-Use Information & Simple Register Descriptors", 9, "Tracking register & address descriptors within a basic block, spilling strategy evicting farthest next-use value, handling calls/clobbered regs"),
            m("3. Register Allocation via Graph Coloring (Chaitin-Briggs)", 11, "Building interference graph from live variables, simplify-select stack algorithm with K registers, optimistic coalescing & spill-cost heuristics"),
            m("4. Linear Scan Allocator & Peephole Optimizations", 9, "Live-interval O(n log n) linear scan for fast JITs, sliding-window peephole patterns (redundant load/store, jump-to-jump, algebraic zero ops, idioms)"),
            m("5. Modern LLVM Architecture, SSA IR & Pass Pipeline", 10, "Clang frontend → LLVM IR (typed infinite-reg SSA) → opt pass manager (mem2reg, SROA, GVN, InstCombine) → SelectionDAG/GlobalISel backend"),
            m("6. Scheduling Hazards, ABI Calling Conventions & GATE Q&A", 9, "Caller- vs callee-saved registers, prologue/epilogue stack alignment, list scheduling for latency, worked minimum-register & coloring exam drills"),
        )
        else -> null
    }

    // -------------------------------------------------------------------------
    // 3. AI & Machine Learning (14 chapters × 6 = 84 modules)
    // -------------------------------------------------------------------------
    private fun aiMlModules(num: Int): List<DeepLearnSubModule>? = when (num) {
        1 -> listOf(
            m("1. Intelligent Agents, PEAS & Problem Formulation", 8, "Reflex/model/goal/utility agents, environment properties (observable, deterministic, episodic, continuous), state-space abstraction & branching factor"),
            m("2. Uninformed Search: BFS, DFS, UCS & Iterative Deepening", 10, "Completeness, optimality, time/space complexity table (b^d vs bm), uniform-cost search priority queue vs BFS when edge weights vary, IDS memory win"),
            m("3. Informed Search: Greedy Best-First, A* & Heuristics", 11, "Evaluation `f(n)=g(n)+h(n)`, admissibility (never overestimate) for tree A*, consistency/monotonicity (triangle inequality) for graph A*, dominance"),
            m("4. Designing Heuristics & Memory-Bounded Search (IDA*)", 9, "Relaxed-problem heuristics (Manhattan vs misplaced tiles on 8-puzzle), pattern databases, IDA* threshold iteration, beam search tradeoffs"),
            m("5. Adversarial Search: Minimax & Alpha-Beta Pruning", 11, "Zero-sum game trees, backing up utility values, exact α/β cutoff conditions, best-case O(b^(m/2)) doubling search depth, move ordering & quiescence"),
            m("6. CSPs, Expectimax & GATE AI Search Traces", 9, "Backtracking with MRV/LCV/AC-3 arc consistency, stochastic games via Expectimax, worked step-by-step A* expansion and alpha-beta pruning traces"),
        )
        2 -> listOf(
            m("1. Vectors, Norms, Dot Products & Projections", 9, "L1/L2/L∞ norms & unit-ball geometry, cosine similarity vs Euclidean distance, orthogonal projections onto lines/subspaces, Gram-Schmidt intuition"),
            m("2. Matrices, Rank, Null Space & Linear Least Squares", 9, "Column/row/null space dimensions (Rank-Nullity), matrix multiplication as transformations, invertibility vs conditioning κ(A), normal projection geometry"),
            m("3. Eigenvalues, Eigenvectors & Spectral Decomposition", 10, "Characteristic equation det(A-λI)=0, geometric meaning of stretch axes, symmetric matrices real eigenvalues & orthogonal basis, Positive (Semi-)Definite tests"),
            m("4. Singular Value Decomposition (SVD) & Low-Rank Approx", 11, "Factoring ANY matrix A=UΣVᵀ, Eckart-Young optimal rank-k approximation, PCA covariance bridge, Moore-Penrose pseudoinverse for ill-conditioned regression"),
            m("5. Vector & Matrix Calculus: Gradients, Jacobians & Hessians", 11, "Denominator vs numerator layout, computing ∇_w ||Xw-y||^2 = 2Xᵀ(Xw-y), Jacobian of softmax/vector maps, Hessian curvature & convexity tests"),
            m("6. Common Shape Bugs, Condition Numbers & ML Math Drills", 8, "Broadcasting traps, computing matrix derivatives via differentials `df=tr(AᵀdX)`, numerical stability avoiding explicit matrix inverse `inv(A)`"),
        )
        3 -> listOf(
            m("1. Probability Axioms, Conditional Rules & Bayes Theorem", 9, "Joint/marginal/conditional tables, law of total probability, Bayes updating intuition, base-rate fallacy worked medical-test trace, independence vs conditional independence"),
            m("2. Random Variables, Expectation, Variance & Covariance", 9, "Linearity of expectation (even when dependent!), Law of Total Expectation/Variance, covariance matrix PSD property, correlation vs causation traps"),
            m("3. Core ML Distributions: Bernoulli, Binomial, Gaussian & Beta", 10, "PDF/PMF intuition, conjugate priors (Beta-Binomial, Dirichlet-Multinomial, Gaussian-Gaussian), Poisson counts, Exponential memorylessness, CLT"),
            m("4. Maximum Likelihood (MLE) vs Maximum A Posteriori (MAP)", 11, "Log-likelihood maximization, deriving Gaussian μ̂/σ̂^2 MLE, proving MAP with Gaussian prior = L2 Ridge and Laplace prior = L1 Lasso"),
            m("5. Information Theory: Entropy, Cross-Entropy & KL Divergence", 11, "Shannon surprise -log p, entropy maximization, asymmetric KL divergence D_KL(P||Q)≥0 (Gibbs inequality), proving min cross-entropy = min KL = MLE"),
            m("6. Naive Probability Traps, Mutual Info & Interview Q&A", 8, "Simpson's paradox, Berkson's bias, zero-variance MLE collapse, mode-seeking vs mean-seeking KL behavior, worked Bayes & entropy calculations"),
        )
        4 -> listOf(
            m("1. Exploratory Data Analysis (EDA) & Statistical Diagnostics", 8, "Distributions, skew/kurtosis, quantile checks, correlation heatmaps (Pearson vs Spearman), target imbalance & duplicate/corrupt record detection"),
            m("2. Handling Missing Data: MCAR, MAR, MNAR & Imputation", 10, "Diagnosing missingness mechanisms, mean/median vs KNN/iterative imputation, missingness indicator flags, avoiding target leakage during fill"),
            m("3. Feature Scaling, Transformations & Outlier Handling", 9, "StandardScaler vs MinMax vs RobustScaler, log/Box-Cox/Yeo-Johnson power transforms, IQR/z-score/IsolationForest, which models need scaling (SVM/kNN/NN vs Trees)"),
            m("4. Encoding Categoricals & High-Cardinality Features", 10, "One-hot (dummy variable trap), ordinal, frequency, hash trick, out-of-fold target encoding with smoothing to prevent overfitting rare categories"),
            m("5. Temporal, Text, Interaction & Domain Feature Engineering", 9, "Cyclical sin/cos time features, rolling lags without lookahead, polynomial interactions, TF-IDF baseline, feature crossing for linear/tabular models"),
            m("6. Feature Selection & The Zero-Leakage Pipeline Rule", 10, "Filter (MI/chi2), wrapper (RFE), embedded (L1/tree) selection, `fit` ONLY on train split inside CV folds, auditing real-world leakage postmortems"),
        )
        5 -> listOf(
            m("1. Simple & Multiple Linear Regression + OLS Assumptions", 9, "Gauss-Markov theorem (BLUE), linearity, independence, homoscedasticity, normality of residuals, interpreting β coefficients and R^2 vs Adjusted R^2"),
            m("2. Closed-Form Normal Equation vs QR/SVD & Gradient Descent", 10, "Deriving β*=(XᵀX)^(-1)Xᵀy, O(nd^2+d^3) scaling vs GD O(knd), rank deficiency and numerical precision reasons libraries use QR/SVD instead"),
            m("3. Polynomial Regression, Basis Expansions & Multicollinearity", 9, "Linear-in-parameters nuance, splines vs high-degree Runge oscillation, diagnosing collinearity via condition number & VIF, residual plot patterns"),
            m("4. Ridge (L2) Regularization Math & Closed Form", 10, "Penalized loss + λ||w||_2^2, invertible (XᵀX+λI), singular-value shrinkage view d_i/(d_i^2+λ), Bayesian Gaussian prior equivalence"),
            m("5. Lasso (L1) Sparsity, Elastic Net & Geometric Contours", 11, "Soft-thresholding coordinate descent, diamond L1 ball vs circular L2 ball corner intersections yielding exact zeros, Elastic Net grouped-feature stability"),
            m("6. Huber/Quantile Losses & Regression Interview Drills", 8, "Sensitivity of MSE to outliers vs MAE/Huber, centering/scaling before regularizing (never penalize intercept!), worked R^2 & shrinkage calculations"),
        )
        6 -> listOf(
            m("1. Odds, Log-Odds & Sigmoid Modeling Choice", 8, "Why linear regression fails on binary targets (unbounded, heteroscedastic), logit transform log(p/(1-p))=wᵀx+b, linear decision boundary geometry"),
            m("2. Binary Cross-Entropy Derivation & Convexity", 11, "MLE derivation yielding negative log-likelihood, clean gradient `(σ(z)-y)x`, proving Hessian XᵀRX is PSD (guaranteed global optimum!), Softmax multi-class extension"),
            m("3. Confusion Matrix, Precision, Recall & F-Beta", 9, "TP/FP/TN/FN tradeoffs, accuracy paradox on imbalanced 1% fraud data, choosing β in F_β for medical screening vs spam filtering, macro/micro/weighted averaging"),
            m("4. Threshold Tuning, ROC-AUC & PR-AUC Curves", 10, "Sweeping decision threshold τ, TPR vs FPR invariance to class ratio, probabilistic ranking meaning of ROC-AUC, why PR-AUC exposes severe imbalance"),
            m("5. Probability Calibration, Log-Loss & Brier Score", 9, "Why high AUC doesn't imply true probabilities, reliability diagrams, Platt scaling & isotonic regression post-hoc calibration, cost-sensitive expected value"),
            m("6. Perfect Separability Trap & Classification Q&A", 9, "Weights diverging to ±∞ on linearly separable data without L2 penalty, One-vs-Rest vs One-vs-One multi-class schemes, worked metric & gradient questions"),
        )
        7 -> listOf(
            m("1. Batch, Mini-Batch & Stochastic Gradient Descent (SGD)", 9, "Exact gradient vs noisy estimate variance, GPU vectorization sweet spot (32–256), implicit regularization noise helping escape sharp minima"),
            m("2. Learning Rate Mechanics, Warmup & Decay Schedules", 9, "Divergence vs oscillation vs crawling, step/exponential/cosine annealing, linear warmup stabilizing early noisy moments, Lipschitz smoothness bound η < 2/L"),
            m("3. Ravines, Condition Numbers & Momentum (Polyak/Nesterov)", 10, "Why vanilla SGD zig-zags across steep ravines, exponential moving average velocity damps oscillation, Nesterov lookahead gradient correction"),
            m("4. Adaptive Per-Parameter Methods: AdaGrad & RMSProp", 10, "Scaling step by inverse RMS gradient for sparse features, AdaGrad monotonically decaying LR failure, RMSProp exponential window fixing long training"),
            m("5. Adam & AdamW: Moments, Bias Correction & Weight Decay", 11, "Exact m_t, v_t, m̂_t, v̂_t update equations, why bias correction matters when t is small, subtle bug in L2-regularized Adam vs decoupled weight decay in AdamW"),
            m("6. Saddle Points, Second-Order Intuition & Interview Q&A", 8, "Why high-dimensional non-convex losses are dominated by saddles not local minima, Newton/L-BFGS cost O(d^3), diagnosing flat/NaN loss curves"),
        )
        8 -> listOf(
            m("1. Axis-Aligned Partitioning & Tree Construction Algorithms", 8, "Recursive binary partitioning, piecewise-constant feature-space boxes, comparing ID3 (multi-way, categorical), C4.5 (gain ratio, missing), and CART (binary Gini/MSE)"),
            m("2. Entropy, Information Gain & Gini Impurity Math", 11, "Exact derivations & numeric split trace, Gain Ratio penalizing high-cardinality ID columns, Gini vs Entropy comparison (computation cost & shape similarity)"),
            m("3. Handling Continuous Splits, Categoricals & Regression Trees", 9, "Sorting thresholds at adjacent class-change midpoints O(n log n), optimal categorical subset ordering, minimizing variance/MSE reduction for regression leaves"),
            m("4. Pre-Pruning, Post-Pruning & Cost-Complexity (CCP)", 10, "max_depth, min_samples_leaf, weak-link pruning `R_α(T)=R(T)+α|T|`, cross-validating α to beat myopic early-stopping (XOR split blindness)"),
            m("5. Tree Strengths, Weaknesses & Instability", 8, "Scale invariance, built-in missing/nonlinear handling, interpretability vs high variance, poor diagonal boundary efficiency, inability to extrapolate beyond training y"),
            m("6. Worked Split Selection Trace & Interview Q&A", 9, "Manual Entropy/Gini computation on a 10-row dataset, why trees need no feature scaling, multi-collinearity effect on split importance"),
        )
        9 -> listOf(
            m("1. Ensemble Theory: Wisdom of Crowds & Variance Reduction", 9, "Variance of correlated average `ρσ^2 + (1-ρ)/B σ^2`, why bagging reduces variance without raising bias, why boosting cuts bias sequentially"),
            m("2. Random Forests: Bagging, Feature Subspaces & OOB", 10, "Bootstrap sampling (63.2% unique rows, 36.8% Out-of-Bag validation), random m=√d / d/3 splits decorrelating trees, ExtraTrees randomized thresholds"),
            m("3. AdaBoost: Sample Reweighting & Exponential Loss", 9, "Iterative focus on misclassified samples, stump weight `α_m = 0.5 ln((1-ε)/ε)`, proving AdaBoost performs stagewise additive exponential loss minimization"),
            m("4. Gradient Boosting (GBDT): Fitting Functional Residuals", 11, "Steepest descent in function space, pseudo-residuals `-∂L/∂F(x)` for MSE/LogLoss/Huber, shrinkage learning rate ν, subsampling (stochastic GBDT)"),
            m("5. XGBoost, LightGBM & CatBoost Architecture Deep Dive", 11, "XGBoost 2nd-order Taylor expansion exact split gain & leaf L2 penalty γ/λ, sparsity-aware default direction, LightGBM GOSS+EFB leaf-wise growth, CatBoost ordered target stats"),
            m("6. Feature Importance Traps (MDI vs Permutation) & Q&A", 8, "High-cardinality bias in impurity importance, permutation importance correlation caveat, why GBDT dominates tabular data vs deep nets"),
        )
        10 -> listOf(
            m("1. Optimal Separating Hyperplane & Geometric Margin", 9, "Normal vector w, distance `|wᵀx+b|/||w||`, fixing functional margin=1 yielding convex QP `min 0.5||w||^2` subject to `y_i(wᵀx_i+b)≥1`"),
            m("2. Soft-Margin SVM, Slack Variables & Hinge Loss", 10, "Handling non-separable noisy data with `ξ_i≥0` and budget C (small C wide margin vs large C low bias), equivalence to L2-regularized hinge loss `max(0,1-yf)`"),
            m("3. Lagrangian Dual Derivation & KKT Conditions", 11, "Stationarity/primal/dual/complementary slackness `α_i[y_i(wᵀx_i+b)-1+ξ_i]=0`, proving solution depends strictly on support vectors (`α_i>0`) and dot products"),
            m("4. The Kernel Trick & Mercer's Theorem", 11, "Implicit inner products `K(x,z)=⟨φ(x),φ(z)⟩` without materializing φ, Polynomial, RBF/Gaussian (infinite-D expansion!), sigmoid/string kernels, PSD Gram matrix requirement"),
            m("5. Hyperparameter Geometry (C, γ), Scaling & SVR", 9, "Visualizing RBF γ overfitting islands vs underfitting blobs, mandatory feature standardization, ε-insensitive tube in Support Vector Regression"),
            m("6. Scaling Limits O(n^2–n^3) & SVM Interview Drills", 8, "Why kernel SVM slows on millions of rows (LinearSVC / random Fourier features workaround), margin vs logistic regression outlier behavior, multi-class OvO"),
        )
        11 -> listOf(
            m("1. k-Nearest Neighbors (k-NN) & Distance Metrics", 9, "Non-parametric lazy learning, Euclidean/Manhattan/Minkowski/Cosine, distance-weighted voting, choosing odd k via CV (k=1 high variance vs k=N constant)"),
            m("2. Curse of Dimensionality & Fast Neighbor Search", 10, "Volume concentration on hypersphere shells & distance ratio collapse as d→∞, KD-trees & Ball-trees exact pruning, degrading to linear scan beyond d≈20 (need ANN)"),
            m("3. Naive Bayes Variants & Conditional Independence", 10, "Factoring P(x|y)=∏P(x_i|y), Gaussian/Multinomial/Bernoulli models, log-sum-exp numerical underflow prevention, why NB still classifies well despite correlated features"),
            m("4. Zero-Frequency Trap & Laplace/Dirichlet Smoothing", 8, "Adding pseudocount α preventing single unseen word from collapsing posterior to 0, tuning α, relation to Beta/Dirichlet MAP prior"),
            m("5. PCA: Max-Variance & Min-Reconstruction Derivations", 11, "Centering X, covariance matrix eigenvectors vs SVD right-singular vectors V, proving both objectives identical, explained variance ratio & scree/elbow selection"),
            m("6. PCA Limits (Scaling/Linearity), LDA & Interview Q&A", 9, "Why unscaled features hijack PC1, linear vs nonlinear manifolds (t-SNE/UMAP visualization cautions), supervised Fisher LDA maximizing between/within scatter"),
        )
        12 -> listOf(
            m("1. K-Means Objective, Lloyd's Algorithm & K-Means++", 10, "Minimizing within-cluster sum of squares (WCSS), coordinate-descent assign/update convergence guarantee, local-minima traps, K-Means++ D^2 proportional seeding"),
            m("2. Choosing K & Cluster Geometry Failure Modes", 9, "Elbow method, Silhouette coefficient `(-1..1)`, Gap statistic, spherical/equal-variance assumptions failing on crescents, rings, elongated ellipses & outliers"),
            m("3. Hierarchical Agglomerative Clustering & Linkages", 9, "Dendrogram interpretation, single (chaining), complete (compact), average, and Ward variance linkages, O(n^2–n^3) memory/time limits"),
            m("4. DBSCAN: Density Connectivity & Anomaly Isolation", 10, "Core, border, and noise points via (ε, minPts), discovering arbitrary non-convex shapes without pre-specifying K, k-distance plot tuning, varying-density failure"),
            m("5. Gaussian Mixture Models (GMM) & EM Algorithm", 11, "Soft probabilistic cluster responsibilities γ_nk, E-step posterior & M-step closed-form π/μ/Σ updates, monotonic log-likelihood proof via Jensen's inequality"),
            m("6. Degenerate GMM Singularities & Clustering Interview Q&A", 8, "Likelihood blowing up to ∞ when Gaussian collapses onto one point (covariance regularization fix), BIC/AIC model selection, spectral clustering overview"),
        )
        13 -> listOf(
            m("1. Exact Bias-Variance-Noise Decomposition Proof", 11, "Deriving `E[(y-f̂)^2] = Bias^2 + Variance + σ_ε^2` step-by-step, mapping model complexity, data size, and regularization directly to each term"),
            m("2. Diagnosing Underfitting vs Overfitting with Learning Curves", 9, "Plotting train vs validation error against sample size n and complexity, actionable playbook (more data helps variance, NOT high bias!)"),
            m("3. Cross-Validation Strategies Across Data Modalities", 10, "K-Fold, Stratified K-Fold, GroupKFold (patient/user leaks!), TimeSeriesSplit expanding/rolling window, Leave-One-Out variance trap"),
            m("4. Nested CV & Preventing Hyperparameter Selection Bias", 9, "Outer loop unbiased generalization estimate vs inner loop tuning, why reporting best inner CV score systematically overestimates real test performance"),
            m("5. Hyperparameter Optimization: Grid, Random & Bayesian", 10, "Bergstra-Bengio proof why Random beats Grid under low effective dimensionality, Bayesian optimization (Gaussian Process / TPE) + Expected Improvement, Successive Halving"),
            m("6. Statistical Model Comparison & Multiple-Testing Traps", 8, "McNemar test, paired bootstrap confidence intervals, p-hacking on test sets (reusable holdout risk), disciplined experiment tracking"),
        )
        14 -> listOf(
            m("1. ML System Lifecycle, Reproducibility & Feature Stores", 9, "Data/code/model lineage (DVC, MLflow), offline vs online feature store parity solving training-serving skew, deterministic seeds & environment pinning"),
            m("2. Model Serving Patterns, Latency SLOs & Batching", 10, "Batch scoring vs online REST/gRPC vs streaming, model quantization/ONNX compilation, dynamic micro-batching, cold-start & memory sizing"),
            m("3. Safe Rollout Strategies: Shadow, Canary & A/B Tests", 9, "Dark/shadow mirroring zero-risk verification, canary automated rollback gates, proper online A/B sample-size power & guardrail metrics vs offline proxy metrics"),
            m("4. Data Drift, Concept Drift & Monitoring Metrics", 11, "Covariate shift P(X), label shift P(Y), concept drift P(Y|X), statistical detectors (PSI, KS-test, JS divergence), delayed ground-truth feedback loops"),
            m("5. Explainability: SHAP, LIME & Counterfactuals", 10, "Shapley axioms (efficiency, symmetry, dummy, additivity), TreeSHAP exact polynomial speed vs KernelSHAP, LIME local surrogate instability caveat"),
            m("6. Fairness Definitions, Privacy & Production ML Interviews", 9, "Demographic parity vs equalized odds vs calibration impossibility theorem, differential privacy intuition, designing an end-to-end fraud/recsys pipeline"),
        )
        else -> null
    }

    // -------------------------------------------------------------------------
    // 4. Deep Learning & Generative AI (LLMs) (14 chapters × 6 = 84 modules)
    // -------------------------------------------------------------------------
    private fun dlGenAiModules(num: Int): List<DeepLearnSubModule>? = when (num) {
        1 -> listOf(
            m("1. Biological Inspiration, Perceptron & Decision Boundary", 8, "Weighted sum + bias + step threshold, Rosenblatt perceptron update rule, margin-based convergence proof on linearly separable data"),
            m("2. The XOR Limitation & Why Depth Needs Nonlinearity", 9, "Proving linear collapse of stacked affine layers without activations, solving XOR with 2 hidden neurons via geometric space warping"),
            m("3. Multi-Layer Perceptrons & Universal Approximation", 10, "Width vs depth expressivity efficiency, intuition of Cybenko/Hornik UAT, parameter counting & FLOP estimation per dense layer"),
            m("4. Classic vs Modern Activations: Sigmoid, Tanh, ReLU, GELU, SwiGLU", 11, "Derivatives, saturation zones, zero-centeredness, dying ReLU vs LeakyReLU/ELU, smooth probabilistic GELU and gated SwiGLU dominating modern LLMs"),
            m("5. Output Heads, Losses & Log-Sum-Exp Numerical Stability", 9, "Matching linear/sigmoid/softmax heads to MSE/BCE/CE, overflow-safe `max(z)` shift trick inside softmax, label smoothing regularization"),
            m("6. Inductive Bias & Neural Foundations Interview Drills", 8, "Why universal approximation doesn't guarantee learnability or generalization, MLP memory vs compute ratios, worked forward-pass tensor shape trace"),
        )
        2 -> listOf(
            m("1. Computational DAGs & Forward vs Reverse-Mode Autodiff", 10, "Why finite differences scale O(P) and forward-mode O(P) while reverse-mode autodiff gets ALL P parameter gradients in one O(1× forward) pass for scalar loss"),
            m("2. Multivariate Chain Rule & Local Upstream Gradient Gates", 10, "Add (distributor), multiply (swapper), max (router), copy (gradient sum) primitive rules, tracing a full scalar expression graph manually"),
            m("3. Vectorized Matrix Backprop Shapes & Jacobians", 11, "Deriving `dW = dYᵀ X`, `dX = dY Wᵀ` via shape consistency without storing huge 4D Jacobians, fused cross-entropy+softmax `(p-y)` simplification"),
            m("4. PyTorch Autograd Internals & Gradient Checkpointing", 9, "Dynamic define-by-run tape, `requires_grad`, `.detach()`, `no_grad()`, activation memory dominating GPU VRAM, recomputing checkpoints to cut memory O(√L)"),
            m("5. Vanishing/Exploding Gradients & Gradient Checking", 10, "Product of Jacobians through L layers, norm growth/shrinkage diagnostics, central-difference numerical check `(f(x+h)-f(x-h))/(2h)` catching analytic bugs"),
            m("6. Subtle Autograd Bugs (In-Place, Forget zero_grad) & Q&A", 8, "Why PyTorch accumulates `.grad`, detached subgraph errors, in-place ops breaking saved tensors, worked matrix-chain exam trace"),
        )
        3 -> listOf(
            m("1. Weight Initialization: Symmetry Breaking, Xavier & He", 10, "Why zero init collapses all neurons identically, deriving `Var(W)=2/(n_in+n_out)` (Xavier/Glorot) and `2/n_in` (He/Kaiming) preserving forward/backward variance"),
            m("2. Batch Normalization Internals & Train/Eval Traps", 10, "Per-channel batch mean/var, learnable γ/β, running EMA stats at inference, why small batch sizes break BN, smoothing loss-landscape view vs covariate shift myth"),
            m("3. LayerNorm, RMSNorm & Pre-LN vs Post-LN Transformers", 11, "Normalizing across feature dim independently of batch size, RMSNorm dropping mean-centering for speed, why Pre-LN enables stable deep LLM training without warmup fragility"),
            m("4. Regularization: Inverted Dropout, DropPath & Weight Decay", 9, "Zeroing activations with `1/(1-p)` train scaling keeping eval untouched, stochastic depth in ResNets/ViTs, weight decay norm control & mixup/cutmix overview"),
            m("5. Mixed Precision (FP16/BF16), Loss Scaling & Grad Clipping", 10, "Dynamic range vs mantissa bits (BF16 shares FP32 exponent!), dynamic loss scaling preventing FP16 underflow, global L2 norm gradient clipping for spikes"),
            m("6. Debugging NaN Losses & Training Stability Playbook", 8, "Systematic checklist: overfit 1 tiny batch first, inspect gradient/activation norms per layer, verify input normalization & LR sweep, interview Q&A"),
        )
        4 -> listOf(
            m("1. 2D Convolutions, Weight Sharing & Translation Equivariance", 9, "Exact cross-correlation math, parameters independent of H×W, local connectivity + equivariance inductive bias vs MLP parameter explosion"),
            m("2. Output Shape, Stride, Padding, Dilation & Receptive Fields", 10, "Formula `⌊(H+2P-D(K-1)-1)/S⌋+1`, calculating effective receptive field growth across stacked 3×3 kernels (2×3×3 beats 1×5×5), transposed conv checkerboard trap"),
            m("3. Pooling, 1×1 Convolutions & Depthwise Separable Convs", 9, "Max vs Avg vs Global Avg Pooling, 1×1 bottleneck channel mixing (Inception/ResNet), MobileNet parameter/FLOP factorized savings `1/N + 1/K^2`"),
            m("4. ResNet Residual Connections & Gradient Highway Math", 11, "Identity skip `y=F(x)+x` yielding `∂L/∂x = ∂L/∂y (1 + ∂F/∂x)`, solving the degradation problem (deeper plain nets hurting TRAIN error!), bottleneck blocks"),
            m("5. Modern Vision Backbones: ConvNeXt, DenseNet & ViT Bridge", 9, "Dense feature reuse, patchifying images into tokens for Vision Transformers (ViT) with global self-attention, why ViT needs huge data/pretraining vs CNN bias"),
            m("6. Detection/Segmentation Overview & CNN Interview Drills", 8, "IoU, NMS, anchor-free/FPN intuition, U-Net skip concatenation for pixel segmentation, manual FLOP/parameter count worked examples"),
        )
        5 -> listOf(
            m("1. Recurrent Neural Networks (RNN) & BPTT Mechanics", 9, "Unrolling shared weights `(W_xh, W_hh)` over time, parameter efficiency across variable lengths, Backpropagation Through Time memory & sequential latency bottleneck"),
            m("2. Vanishing & Exploding Gradients Spectral Analysis", 10, "Repeated multiplication by `W_hhᵀ` yields eigenvalue magnitude `λ^T`: exponential decay kills long-range dependencies, explosion causes NaN spikes"),
            m("3. LSTM Architecture: Cell State Highway & 3 Gates", 11, "Additive cell-state update `c_t = f_t⊙c_{t-1} + i_t⊙g_t` creating uninterrupted gradient highway, forget bias init=1 trick, input/output gate trace"),
            m("4. GRU, Bidirectional & Stacked Recurrent Networks", 9, "Merged cell/hidden state with update z_t & reset r_t gates (fewer params, comparable speed), BiRNN future context (non-causal!), residual inter-layer stacking"),
            m("5. Seq2Seq Encoder-Decoder & Fixed-Vector Bottleneck", 9, "Teacher forcing during training vs exposure bias during autoregressive decoding, why compressing a 200-word sentence into one vector destroys recall"),
            m("6. Decoding Strategies (Greedy/Beam) & Sequence Q&A", 8, "Length-normalized beam search, bidirectional leakage bugs in forecasting, exact LSTM parameter formula `4(d_h(d_x+d_h+1))` exam trace"),
        )
        6 -> listOf(
            m("1. Content-Based Retrieval Intuition: Bahdanau vs Luong", 9, "Soft dictionary lookup replacing fixed bottleneck vector, additive MLP vs multiplicative bilinear scoring, parallel alignment matrix heatmap"),
            m("2. Queries, Keys, Values (Q/K/V) & Scaled Dot-Product Math", 11, "Linear projections `XW_Q, XW_K, XW_V`, variance proof `Var(q·k)=d_k` showing why dividing by `√d_k` stops softmax saturation and vanishing gradients"),
            m("3. Causal & Padding Attention Masks", 9, "Setting disallowed future/pad logits to `-∞` before softmax (exact 0 weight!), preserving autoregressive invariance during parallel teacher-forced training"),
            m("4. Multi-Head Attention: Parallel Subspace Representation", 10, "Splitting `d_model = h × d_head`, why total FLOPs stay nearly identical to single-head, diverse heads tracking syntax, coreference, and positional offsets"),
            m("5. Self-Attention vs Cross-Attention & Complexity O(n^2 d)", 10, "Comparing path length O(1) vs RNN O(n) vs CNN O(log n), FLOP breakdown between projections and `QKᵀ` matrix, memory explosion at 128k context"),
            m("6. Rank Collapse, Attention Sinks & Interview Derivations", 8, "Why pure attention without residuals/MLP collapses rank exponentially, tracing exact tensor shapes `[B,H,T,d_h]` step-by-step on whiteboards"),
        )
        7 -> listOf(
            m("1. Full Encoder-Decoder Transformer Blueprint", 10, "Walking Vaswani et al. token-to-logit flow: embeddings, positional signal, encoder self-attention, decoder causal self-attn + cross-attn, tied output head"),
            m("2. Position-Wise FFN, SwiGLU & Residual Stream View", 10, "Two-layer expansion `4×d_model` (or `8/3×d` for SwiGLU) acting as key-value factual memory per token, residual stream as shared linear communication bus"),
            m("3. Architectural Families: Encoder-Only, Decoder-Only, Enc-Dec", 10, "Comparing BERT (bidirectional), GPT/Llama (causal), and T5 (prefix/enc-dec) on pretraining efficiency, inductive bias, and generation vs classification fit"),
            m("4. Modern Llama-Style Upgrades Over 2017 Transformer", 9, "Pre-RMSNorm, RoPE, SwiGLU, no bias terms, Grouped-Query Attention (GQA), sliding-window / hybrid state-space blocks"),
            m("5. FlashAttention: IO-Aware Exact Attention Intuition", 11, "GPU HBM vs SRAM memory hierarchy, online softmax tiling avoiding materializing the O(n^2) attention matrix in HBM, 2–4× wall-clock speedup with exact outputs"),
            m("6. Parameter Counting & Memory Math on Whiteboards", 9, "Deriving `~12 L d^2` total parameters for classic decoder layers, exact activation vs weight vs optimizer state memory for AdamW mixed precision"),
        )
        8 -> listOf(
            m("1. Subword Tokenization Tradeoffs: Char vs Word vs Subword", 8, "OOV failure of words, extreme sequence lengths of chars, morphology-preserving subwords, multilingual fertility disparities & cost bias"),
            m("2. Byte-Pair Encoding (BPE) Training & Merge Trace", 10, "Full manual trace merging most-frequent adjacent pairs on a mini corpus, byte-level BPE (GPT-2/4/Llama-3) guaranteeing zero `<unk>` tokens on arbitrary UTF-8"),
            m("3. WordPiece, Unigram LM (SentencePiece) & Pre-Tokenization", 9, "Likelihood-gain merges (BERT WordPiece `##`), pruning probabilistically (Unigram), regex digit/whitespace splitting quirks explaining arithmetic glitches"),
            m("4. Sinusoidal & Learned Positional Encodings", 10, "Why self-attention is permutation-equivariant without PE, sinusoidal wavelength spectrum & linear relative-offset shift identity, learned PE length extrapolation wall"),
            m("5. Rotary Positional Embeddings (RoPE) Math Intuition", 11, "Rotating Q and K pairs in 2D complex planes by `mθ_i` so `q_m·k_n` depends strictly on relative distance `m-n`, YaRN/NTK base-frequency scaling for long context"),
            m("6. ALiBi, Tokenization Bugs (Reversing Words, Digits) & Q&A", 8, "Linear distance bias penalty in attention logits, classic LLM failure modes caused by tokens (`strawberry` r-count, trailing spaces, SolidGoldMagikarp)"),
        )
        9 -> listOf(
            m("1. Self-Supervised Objectives: CLM, MLM & Span Corruption", 10, "Next-token causal LM (100% token gradient density), BERT 15% masking (`[MASK]` train-test mismatch), T5 sentinel span denoising, FIM (Fill-in-the-Middle) for code"),
            m("2. Pretraining Data Engineering & Tokenization Pipelines", 10, "Web crawl filtering, heuristic/classifier quality scoring, exact + MinHash LSH fuzzy deduplication (preventing memorization!), domain mixture weights & annealing"),
            m("3. Kaplan vs Chinchilla Compute-Optimal Scaling Laws", 11, "Power-law loss `L(N,D,C)`, FLOP rule `C≈6ND`, Chinchilla ~20 tokens/param optimality vs inference-optimal overtraining (Llama-3 training 15T tokens on 8B!)"),
            m("4. Distributed Pretraining: DP, TP, PP, FSDP & ZeRO", 10, "Data vs Tensor (Megatron column/row splits) vs Pipeline (bubble ratio) parallelism, ZeRO-1/2/3 sharding optimizer/grad/weight states across GPUs"),
            m("5. Emergent Capabilities, Grokking & Metric Artifacts", 8, "Exact-match cliff illusion vs smooth log-loss progress, grokking delayed generalization, contamination audits across standard benchmarks"),
            m("6. Loss Spikes, Post-Pretraining Context Extension & Q&A", 8, "Diagnosing bad batches/norm explosions, continual pretraining on long-context docs, computing exact training GPU-days from `6ND / (MFU × FLOPS)`"),
        )
        10 -> listOf(
            m("1. In-Context Learning: Zero-Shot, Few-Shot & Prompt Anatomy", 9, "Implicit Bayesian/induction-head mechanism, system vs developer vs user roles, delimiter hygiene, few-shot example diversity & recency bias order effects"),
            m("2. Reasoning Patterns: Chain-of-Thought & Self-Consistency", 10, "Intermediate scratchpad tokens increasing effective computation depth, majority-vote self-consistency, Tree-of-Thoughts search, reasoning-model distillation"),
            m("3. Structured Outputs & Constrained Decoding Internals", 11, "JSON Schema → Finite State Machine / CFG token masks setting invalid vocabulary logits to `-∞`, grammar compilation overhead, Pydantic retry-repair fallback"),
            m("4. Sampling Controls: Temperature, Top-K, Top-P & Min-P", 9, "Mathematical effect of dividing logits by T, nucleus cumulative probability mass vs hard K cutoff, repetition/frequency penalties, deterministic T=0 caveats"),
            m("5. Prompt Caching, Context Packing & Cost Engineering", 8, "Prefix-KV reuse ordering static instructions/tools before dynamic queries, lost-in-the-middle U-curve attention decay, avoiding brittle prompt hacks"),
            m("6. Adversarial Prompt Injection & Failure-Mode Testing", 9, "Indirect prompt injection via untrusted retrieved text, instruction hierarchy separation, systematic prompt regression test matrices"),
        )
        11 -> listOf(
            m("1. Dense Text Embeddings, Contrastive Loss & Bi-Encoders", 10, "InfoNCE contrastive training with in-batch hard negatives, cosine similarity vs inner product, Matryoshka truncation, bi-encoder speed vs cross-encoder precision"),
            m("2. Document Ingestion, Layout Parsing & Chunking Strategies", 9, "PDF table/OCR hazards, fixed-size vs recursive separator vs semantic vs parent-child contextual chunking, overlap sizing and metadata enrichment"),
            m("3. Vector Databases & ANN Indexing (HNSW vs IVF-PQ)", 11, "Exact KNN scaling limit, HNSW multi-layer navigable small-world graph recall/latency knobs (`M, efConstruction, efSearch`), IVF clustering + Product Quantization RAM cuts"),
            m("4. Hybrid Retrieval (BM25 + Dense), RRF & Reranking", 10, "Why exact lexical BM25 catches SKUs/IDs/acronyms dense vectors miss, Reciprocal Rank Fusion `1/(k+r)`, two-stage top-100 → cross-encoder top-5 rerank"),
            m("5. Advanced RAG: Query Rewriting, HyDE & GraphRAG", 9, "Multi-query expansion, HyDE hypothetical doc embedding, contextual compression, self-RAG critique tokens, entity-relation knowledge graphs for global queries"),
            m("6. RAG Evaluation Triad & Failure Diagnosis", 9, "Separating retrieval (Recall@k, MRR, NDCG) from generation (faithfulness/groundedness, answer relevance), pinpointing missing-chunk vs hallucination bugs"),
        )
        12 -> listOf(
            m("1. When to Prompt vs RAG vs Fine-Tune + SFT Mechanics", 9, "Knowledge freshness (RAG) vs style/format/tool behavior (SFT), chat-template special tokens, loss masking strictly on assistant response tokens"),
            m("2. LoRA: Low-Rank Adaptation Math & Mergeability", 11, "Injecting `W_0 + (α/r)BA` with `r≪d`, zero-init B preserving base output at step 0, targeting Q/K/V/O + MLP projections, zero inference latency after merging"),
            m("3. QLoRA: NF4 Quantization, Double Quant & Paged Optimizers", 10, "4-bit NormalFloat quantiles optimal for Gaussian weights, quantizing quantization constants (0.37 bpp savings), paged CPU-GPU spillover fitting 70B on 1 GPU"),
            m("4. RLHF Pipeline: Reward Modeling & PPO Objectives", 10, "Bradley-Terry pairwise loss `-log σ(r(y_w)-r(y_l))`, PPO clipped surrogate + `β D_KL(π||π_ref)` preventing reward hacking, 4-model VRAM overhead"),
            m("5. DPO & GRPO: Direct Preference & Verifiable-Reward Alignment", 11, "Deriving DPO closed-form loss eliminating explicit reward model, SimPO/ORPO variants, GRPO group-relative advantages enabling math/code RL reasoning without critic"),
            m("6. Catastrophic Forgetting, Data Quality & Alignment Traps", 8, "Sycophancy, verbosity bias, length hacking in judges, replay mixes preserving broad skills, debugging overfitting/collapse in small SFT datasets"),
        )
        13 -> listOf(
            m("1. Prefill vs Decode: Arithmetic Intensity & Roofline Model", 10, "Computing FLOP/byte ridge point on A100/H100, why parallel prefill is compute-bound while batch-1 autoregressive decode is severely HBM memory-bandwidth bound"),
            m("2. KV-Cache Sizing Math & GQA/MQA/MLA Reductions", 11, "Exact formula `2 × 2 × L × n_kv × d_head × seq_len × batch` (FP16 bytes), Multi-Head → Multi-Query → Grouped-Query → DeepSeek Multi-Head Latent Attention"),
            m("3. Continuous Batching & PagedAttention (vLLM)", 10, "Iteration-level scheduling eliminating static padding waste, virtual-memory block tables solving KV fragmentation, copy-on-write prefix sharing across beams/system prompts"),
            m("4. Quantization: PTQ, QAT, INT8/INT4, GPTQ, AWQ & FP8", 10, "Symmetric/asymmetric scales, outlier channels (`LLM.int8()`), GPTQ Hessian rounding, AWQ protecting 1% salient activation weights, Hopper FP8 native Tensor Cores"),
            m("5. Speculative Decoding & Prompt-Lookup Verification", 10, "Small draft model proposes γ tokens, large target verifies all γ+1 in ONE parallel forward pass with exact rejection sampling (mathematically lossless distribution!)"),
            m("6. Serving Metrics (TTFT, TPOT, Goodput) & Optimization Q&A", 8, "Distinguishing Time-To-First-Token vs Time-Per-Output-Token, KV cache eviction/disaggregated prefill-decode clusters, bottleneck sizing exercises"),
        )
        14 -> listOf(
            m("1. Agentic Loop Anatomy: ReAct, Planning & Termination", 9, "Reason-Act-Observe state machine, single-shot vs plan-and-execute vs reflection loops, max-step budgets, infinite-loop circuit breakers & human-in-the-loop gates"),
            m("2. Tool / Function Calling Architecture & Sandboxing", 10, "Strict JSON argument schemas, idempotency & retry policies, parallel tool calls, least-privilege IAM tokens, isolated microVM/WASM code sandboxes"),
            m("3. Memory Systems: Working Context, Episodic & Semantic", 9, "Sliding window compaction/summarization, persistent user-profile graphs, vector recall with recency/salience decay, avoiding stale poisoned memory"),
            m("4. Multi-Agent Orchestration vs Single Well-Tooled Agent", 9, "Handoff vs supervisor-worker vs debate patterns, compounding error math `p^k` across agent hops, context bloat & cost explosion reality checks"),
            m("5. Evaluation Harnesses: Deterministic, LLM-as-Judge & Traces", 10, "Unit/trajectory assertions on tool calls, golden datasets, position/verbosity bias mitigation in pairwise LLM judges, pass@k vs pass^k reliability metrics"),
            m("6. AI Safety, Red-Teaming, Guardrails & Compliance", 10, "Input/output classifiers, indirect prompt injection defense, PII redaction, jailbreak categories, tool-authorization checks (never trust LLM alone for authz!)"),
        )
        else -> null
    }
}
