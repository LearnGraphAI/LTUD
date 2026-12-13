# Architecture decisions and unresolved items

## Accepted ADRs (documented baseline, 2026-11)
| ID | Decision | Rationale |
|---|---|---|
| ADR-001 | Java 11, XML Views, Material 3 | Existing stack; no Kotlin/Compose |
| ADR-002 | Retired SQLiteOpenHelper + DAO proposal | Superseded by ADR-012; no local business database was implemented |
| ADR-003 | Retired local-first proposal | Superseded by ADR-012; explicit guest entry remains, no offline business database |
| ADR-004 | Graph adjacency tables concept_nodes/concept_edges | Backend relationships; Android graph layout is presentation only |
| ADR-005 | Multimodal LLM structured JSON + canonical key | Merge slides and avoid duplicate concepts |
| ADR-006 | WebView Markdown/KaTeX; graph WebView or Canvas | Formula rendering and pan/zoom interaction |
| ADR-007 | SQL Server as backend database (historical proposal) | Confirmed in the 2026-11-29 architecture discussion; superseded by confirmed PostgreSQL in ADR-012 |
| ADR-008 | Spring Boot as single primary backend (superseded) | Confirmed 2026-11-29, superseded by ADR-009 for current integration; its Auth/OTP/JWT and Gemini proxy assumptions are not current Backend capabilities |
| ADR-009 | Flask REST/JSON Backend baseline (auth boundary superseded by ADR-011) | 2026-12-05 brief established `/api/v1`, health and user CRUD. Its no-auth statement was replaced on 2026-12-06; see ADR-011 and `API_CONTRACT.md`. |
| ADR-010 | ViewBinding bases and RecyclerView as the default dynamic-list widget | User-requested foundation on 2026-12-05: Java/XML remain; new ordinary screens use `BaseActivity`/`BaseFragment`, single-view-type adapters use a `ListAdapter` base, legacy screens are migrated only when needed. Multi-view-type adapters may remain direct AndroidX implementations. No schema or Backend contract change. |
| ADR-011 | Auth handoff replaces the no-auth boundary | User confirmed on 2026-12-06 that the supplied 10-endpoint auth/OTP/JWT handoff replaces the earlier contract; password minimum was corrected to 8 characters. Exact current wire facts are in `API_CONTRACT.md`. Live Backend availability remains to be tested. |

| ADR-012 | Remote-only business data and TIMESTAMPTZ / Instant | User-confirmed 12 December 2026: Flask owns PostgreSQL; Android uses REST only, shared timestamp parsing and Instant. Retire local schema/DAO/sync plans; preserve secure sessions, preferences and files. |

## Conflicts and decisions still needed
| Issue | Agent handling until resolved |
|---|---|
| Earlier concept proposal used Kotlin/Compose/Room | Accepted ADRs specify Java/XML/REST-only; do not migrate |
| Default guest_local/true in prefs vs explicit guest/login choice | Do not bypass login; agree on representation of unselected guest/session state |
| `users.auth_provider` descriptive table defaults to LOCAL, DDL defaults to GUEST | Preserve reference DDL GUEST; verify before implementation/migration |
| Lesson UI example 5/15/30 minutes vs specification 10/15/20 | Follow project specification 10/15/20, default 15 |
| Graph DAG but PART_OF/RELATED may not be acyclic | Propose enforcing DAG only for PREREQUISITE; confirm before extending |
| GraphMerger: multiple documents per concept but schema only has document_id | Preserve first source; many-to-many mapping needs approved migration |
| Mastery/coverage | Thresholds, coverage rounding, and zero-node policy unspecified; confirm before implementation |
| Spaced repetition/streak | Backend flashcard SM-2 and UTC streaks are contracted; do not recalculate on Android |
| Account changes and sync | Auth endpoints are now specified by ADR-011; account merge remains unresolved; profile GET/PUT /users/me is contracted. Do not invent paths or present fake endpoints as real. |
| Current Backend vs. older API docs | Use ADR-011 and `API_CONTRACT.md` for auth; retain Flask user CRUD and six-key envelope. `/users/me` is contracted; Spring Boot and Gemini routes are not current APIs. |
| Profile year of study is in features but not DB/API | Do not add a column without agreeing on the contract |
| Guest-to-account upgrade | Merge/conflict policy unresolved; do not automatically reassign all data to another user |
| HTTP client and JSON serializer dependencies | Not present in the current Gradle dependency list; inspect and obtain approval before adding a library. Reuse one shared client and serializer. |
| AI endpoints/model | No current AI API is specified; treat prior Gemini notes as proposals. Auth uses the approved handoff and the existing Keystore-backed `AuthSessionStore`. |
| Exact palette, typography, shape | Exact values were not specified in the reviewed materials. Use repository resources; fallback spacing is a proposed rule |
| Scan status during unsaved preview; retry PROCESSING after process death | Agree on transitions if needed; COMPLETED only after commit; retain image for retry |
| Future AI request/response serialization and DTO mapping | No current AI endpoints are specified; document exact wire fields and DTO mapping only after a Backend contract is supplied |

Safety precautions, component registry, document routing, fallback spacing, and testing checklists in this rule set are proposed maintenance conventions, not claims that the team has approved every detail.

## New ADR template
- ID, date, status (Proposed/Accepted/Superseded), approver if available.
- Context, alternatives, decision, trade-offs, migration/API/UI/test impact, documents to update.
- Do not mark an ADR Accepted without confirmation. Split by topic when approaching 300 lines.
