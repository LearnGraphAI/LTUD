# Graph engine and learning behavior

This file defines graph and learning rules. Read with `docs/project/DATABASE_CONTRACT.md` and `docs/project/API_CONTRACT.md`.

The learning/AI flows below describe product and domain behavior, not currently available Backend endpoints. The current Flask contract includes auth, users, subjects, flashcards/reviews, analytics and search; do not add an `AiService` request until the Backend contract defines its route and payload.

## Scan-to-graph
1. Receive camera/gallery images, compress and save locally; scan record PENDING/PROCESSING.
2. Only when an approved Backend endpoint is added to `API_CONTRACT.md`, its data-layer service may send the exact contracted scan fields. No scan/AI endpoint is currently available; do not infer this request from the product flow.
3. Parse structured JSON, validate nodes/edges, types and reasonable limits; display Markdown/LaTeX and let users edit/remove noisy concepts.
4. Only after confirmation and an approved backend endpoint may a graph merge be persisted remotely. Backend owns atomic writes and scan/coverage updates; retain staged images after failure.
5. Do not assume AI results are correct or fabricate edges/concepts to fill gaps.

## Graph invariants
- Nodes are unique by `(subject_id, canonical_key)`; normalize consistently (lowercase, accent-free, snake_case). Do not use titles as IDs; collisions may require user correction rather than merging different concepts.
- `source -> target` for PREREQUISITE means source is the prerequisite, target is dependent. Trace backward through incoming edges. PART_OF/RELATED are not prerequisites by default.
- PREREQUISITE subgraph must be a DAG. Detect cycles, self-loops, missing endpoints, and cross-subject links before commit. Do not assume the entire RELATED graph is acyclic. Deduplicate by source/target/type; weight 0..1.
- Merge preserves server IDs, history, mastery score/status; never reset on subsequent scans. Document_id identifies the first source document; the schema has no many-to-many document/node mapping yet.
- Graph viewer (Canvas or WebView): pan, pinch zoom, recenter, hit test, filter/search, Node Inspector; semantic colors plus labels. No DB queries in onDraw.

## Diagnostic
- Generate 3–5 questions per set; MCQ has four options; SOCRATIC_OPEN requires online AI grading. Diagnostic persistence requires a contracted backend API; never fabricate open-question grading offline.
- RootCauseAnalyzer traverses incoming PREREQUISITE via BFS/DFS with visited tracking; probe UNEXPLORED/FRAGILE/GAP nodes using follow-up questions. AI `suspectedRootCauseNodeId` is a hypothesis; confirm through probing before recording a definite root cause.
- Future backend operations must persist QuizAttempt, mastery and coverage atomically; never implement Android SQL. Do not invent unspecified mastery thresholds; agree on policy first. States: UNEXPLORED/GAP/FRAGILE/MASTERED; score 0..100.
- Coverage means percentage of MASTERED nodes per schema; proposed zero-node result is 0%. Agree on rounding/thresholds in policy. AI-generated nodes do not imply learning completion.

## Study/review
- TopologicalStudyPlanner selects related GAP/FRAGILE nodes with prerequisites first; deterministic results, handling cycles/invalid data.
- Duration: 10/15/20 minutes, default 15; discrete SeekBar. Three steps: analogy explanation, counter-examples, active recall; not merely rereading summaries.
- Tutor uses node/document/recent mistake context; AI content is not verified truth. Completion depends on reinforcement results, not simply clicking Finish.
- Flashcard scheduling is backend SM-2: use /reviews/due and returned review/flashcard Instants. Nullable last_reviewed_at stays null; next_review_at is required. Concept scheduling and graph operations without endpoints remain blocked. Analytics/streaks come from the server; streak days use UTC.

## Testing
- Duplicate-key merge, preserved ID/mastery, reversed edges, cycles, orphan/cross-subject links, rollback, branching root-cause traversal and visited tracking, topological order, zero nodes, idempotent retry, malformed JSON, and offline behavior.
