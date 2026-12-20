# Graph engine and learning behavior

This file defines graph and learning rules. Read with `docs/project/DATABASE_CONTRACT.md` and `docs/project/API_CONTRACT.md`.

Check `docs/project/API_CONTRACT.md` for public Flask routes and `docs/project/STATUS.md` for Android coverage. Backend availability alone does not establish client support.

## Scan-to-graph
1. Select an image or PDF and validate its size and type before requesting upload.
2. Presign the upload through Flask, send the bytes to the signed storage URL and extract through the image or PDF route. The server stores a PREVIEW.
3. Load the saved preview by subject and scan ID. Validate both IDs and show the extracted concepts, relationships and source text.
4. Confirm an active preview with scan_id alone. Back leaves the draft available. Explicit discard calls the scan deletion endpoint after confirmation.
5. Do not assume AI results are correct or fabricate edges/concepts to fill gaps.

## Graph invariants
- Nodes are unique by `(subject_id, canonical_key)`; normalize consistently (lowercase, accent-free, snake_case). Do not use titles as IDs; collisions may require user correction rather than merging different concepts.
- `source -> target` for PREREQUISITE means source is the prerequisite, target is dependent. Trace backward through incoming edges. PART_OF/RELATED are not prerequisites by default.
- PREREQUISITE subgraph must be a DAG. Detect cycles, self-loops, missing endpoints, and cross-subject links before commit. Do not assume the entire RELATED graph is acyclic. Deduplicate by source/target/type; weight 0..1.
- Merge preserves server IDs, history, mastery score/status; never reset on subsequent scans. Document_id identifies the first source document; the server tracks additional document contributions separately.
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
- For automatic flashcards, skip polling on SKIPPED. Otherwise track the job_id returned by graph commit. Compare processed_nodes with total_nodes. Each successful node can produce 1–5 cards.
- Use card IDs for independent SM-2 schedules. Fetch /reviews/due and use returned timestamps. Nullable last_reviewed_at stays null. next_review_at is required. Refresh page 1 after a batch. Reuse the same request_id when retrying a rating.
- Use /reviews/overview and /reviews/history for card activity. The reminder timezone determines local review dates. Analytics streaks use UTC.

## Testing
- Duplicate-key merge, preserved ID/mastery, reversed edges, cycles, orphan/cross-subject links, rollback, branching root-cause traversal and visited tracking, topological order, zero nodes, idempotent retry, malformed JSON, and offline behavior.
