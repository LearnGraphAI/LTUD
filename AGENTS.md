# LearnGraph AI — Agent Instructions

Applies to the entire repository. Read this file before each task. All required documentation is included in this standalone rule set. Paths below are relative to the repository root. Load only relevant documents. No earlier Markdown file, external rule set, or external workspace is required.
Files under `docs/` are agent-facing implementation guidance. Keep them concise and actionable; omit unrelated background and reader-facing explanations.

## 1. Non-negotiable constraints
- LearnGraph AI, namespace/applicationId `com.example.ltud`.
- Native Android Java 11 + XML Views + Material 3; do not migrate to Kotlin, Compose, or Room.
- PostgreSQL is the only authoritative business database, managed by Flask. Access business data exclusively through REST repositories. Never connect Android directly to PostgreSQL or introduce SQLite, Room, local SQL schemas, DAOs, migrations or offline database synchronization. Preserve secure sessions, settings and appropriate private files/caches.
- Preserve existing Gradle configuration, themes, contracts, screens, and data. Preserve package organization unless a task explicitly requests refactoring it. Inspect the actual repository before editing; do not upgrade SDKs, add dependencies, or change schemas/APIs without approval.
- UI must not directly perform SQL, networking, graph algorithms, or image processing; never block the main thread.
- Do not hardcode colors or shared dimensions in screens. Keep `dimens.xml` limited to dimensions reused across multiple screens or shared components. Put dimensions specific to one screen or section directly in that screen's owning XML layout/drawable. Put all user-visible UI text, including one-use labels, messages, accessibility descriptions, and preview text, in `strings.xml`; reference it from XML or Java. Use string arrays for related fixed text, formatted strings for variable values, and plurals for quantities. Reuse resources and components before creating new ones.
- Never store plaintext passwords/tokens, commit or log secrets, bypass authentication, or present simulated AI results as real data.
- Do not delete data, reset Git, overwrite others' changes, commit, or push unless requested.
- Each Markdown rule file must contain at most 300 lines, including blank lines. Split by topic if necessary and update the routing table without losing contract details.

## 2. Required task-specific reading
Always read `docs/project/OVERVIEW.md` and `docs/project/STATUS.md`; for code changes, also read `docs/rules/CODING_STYLE.md`, `docs/rules/SOLID.md`, and `docs/rules/TESTING.md`. Read every matching row below, not just the first one.
Before creating a class, layout, drawable, or shared resource, read `docs/project/COMPONENT_CATALOG.md` and inspect the listed source. Reuse or configure an existing implementation when it fits; extract meaningful duplication without building unused abstractions.
For implementation work, also read every matching row in the pattern table below and follow its agent-facing implementation sequence. Pattern examples are not evidence that their classes exist; verify source before copying them.

| Task | Additional required files |
|---|---|
| Features, flows, navigation | `docs/project/FEATURES.md`, `docs/rules/ARCHITECTURE.md` |
| UI, layouts, colors, themes, components | `docs/rules/DESIGN_SYSTEM.md`, `docs/rules/COMPONENTS.md`, `docs/project/FEATURES.md` |
| Activity, Fragment, Adapter, Intent, lifecycle | `docs/rules/ARCHITECTURE.md`, `docs/rules/COMPONENTS.md`, `docs/rules/SOLID.md` |
| New Activity, Fragment, adapter, model, feature, or UI state | Matching `docs/patterns/ACTIVITY_PATTERN.md`, `FRAGMENT_PATTERN.md`, `ADAPTER_PATTERN.md`, `MODEL_PATTERN.md`, `FEATURE_PATTERN.md`, or `UI_STATE_PATTERN.md`; `docs/rules/SOLID.md`; inspect the corresponding core base and existing models first |
| Models, file storage, preferences, remote persistence | `docs/rules/DATA.md`, `docs/project/DATABASE_CONTRACT.md`, `docs/rules/ARCHITECTURE.md` |
| Backend database tables, relationships, constraints, or persistence | Read the relevant table specifications in `docs/database/` (start with the table named in the task; follow its linked table references when changing relationships), plus `docs/project/API_CONTRACT.md` and `docs/project/DECISIONS.md` when the Backend/API boundary or unresolved database choices matter. Verify the actual Backend schema and migration source before implementation; per-table docs identify their baseline and are not proof that it is deployed. |
| Auth, sessions, permissions, camera, WebView | `docs/rules/SECURITY.md`, `docs/rules/DATA.md`, `docs/project/API_CONTRACT.md` |
| API, Gemini, JSON, networking | `docs/rules/SECURITY.md`, `docs/project/API_CONTRACT.md`, `docs/rules/ARCHITECTURE.md` |
| Backend API client, DTO, response parsing, or remote repository | `docs/patterns/API_CLIENT_PATTERN.md`, `docs/patterns/REPOSITORY_PATTERN.md`, `docs/project/API_CONTRACT.md`, `docs/rules/SECURITY.md`, `docs/rules/ARCHITECTURE.md`, `docs/rules/SOLID.md` |
| Scan, graph, diagnostic, study, review | `docs/rules/GRAPH_AND_LEARNING.md`, `docs/project/FEATURES.md`, `docs/project/DATABASE_CONTRACT.md`, `docs/project/API_CONTRACT.md` |
| Architecture, stack, schema, or contract changes | `docs/project/DECISIONS.md`, and relevant files |
| Build, Git, environment, testing | `docs/rules/TESTING.md`, `docs/project/DECISIONS.md` |
| Any new or changed shared component | `docs/project/COMPONENT_CATALOG.md`, `docs/rules/COMPONENTS.md`, `docs/rules/CODING_STYLE.md`, `docs/rules/SOLID.md` |
| Refactoring or package moves | `docs/rules/ARCHITECTURE.md`, `docs/project/COMPONENT_CATALOG.md`, `docs/rules/SOLID.md`, `docs/rules/TESTING.md` |

| Implementation task | Additional required pattern |
|---|---|
| Activity or navigation | `docs/patterns/ACTIVITY_PATTERN.md` |
| Fragment or view lifecycle | `docs/patterns/FRAGMENT_PATTERN.md` |
| ListView, GridView, RecyclerView, or adapter | `docs/patterns/ADAPTER_PATTERN.md` |
| Repository or coordination between sources | `docs/patterns/REPOSITORY_PATTERN.md` |
| Backend API client, endpoint, DTO, or response envelope | `docs/patterns/API_CLIENT_PATTERN.md` |
| API integration plan | `docs/patterns/API_INTEGRATION_PATTERN.md` and `docs/project/API_CONTRACT.md`; inspect existing remote/repository code |
| ViewModel or retained asynchronous screen state | `docs/patterns/VIEWMODEL_PATTERN.md` |
| New or extended CRUD feature | `docs/patterns/CRUD_FEATURE_PATTERN.md` and its linked layer patterns |
| New or changed UI component or layout | `docs/patterns/UI_COMPONENT_PATTERN.md` |

## 3. Sources of truth and conflicts
- Explicit user-confirmed requirements and accepted ADRs define scope; running code/configuration is evidence of implementation, not proof that every deviation is valid.
- `FEATURES` defines product behavior; `DATABASE_CONTRACT` defines the remote data/client-storage boundary; `docs/database/<table>.md` documents the corresponding database table specification and identifies its baseline, without claiming a verified deployed backend schema; `API_CONTRACT` defines current user-provided Backend facts and explicitly unresolved future endpoints; `DESIGN_SYSTEM` defines resource usage. Verify documented database baselines against the actual schema/migrations before relying on them as deployed behavior. Actual visual values come from the repository and approved designs.
- Documentation describes designs and snapshots, not verified working features. If code and docs disagree, report the discrepancy, preserve compatibility, and do not silently change contracts. Read unresolved items in `docs/project/DECISIONS.md`.
- Use only this rule set as the project documentation baseline. Never require deleted legacy Markdown files or retrieve external rules. If information is missing, inspect the implementation, record the uncertainty, and request a decision when needed.

## 4. Workflow for every task
1. Identify scope and acceptance criteria; read relevant rules and implementation patterns from the tables above. Do not assume that additional instruction files exist.
2. Inspect the component catalog and its source, then verify git status, project structure, Gradle, Manifest, related source/resources/repositories/adapters, and reuse opportunities. Check whether an equivalent class or resource already exists before creating one.
3. For major changes or conflicts affecting contracts, report the issue and request a decision; for minor changes, choose the smallest suitable solution.
4. Reuse existing components and implement only missing functionality. Extract shared infrastructure when actual consumers justify it. Follow layer, coding, and SOLID conventions (`docs/rules/SOLID.md`) pragmatically—avoiding overengineering while keeping responsibilities, interfaces, and dependencies clean. Handle errors, empty/loading states, lifecycle, and offline behavior where applicable. Avoid unrelated changes.
5. Review the diff against `docs/rules/CODING_STYLE.md`, `docs/rules/SOLID.md`, and `docs/rules/TESTING.md` for obvious errors, unintended coupling, and contract breaks. Build and test the implementation with the smallest feasible checks; report any tooling limits. Never disable checks to conceal errors.
6. Update `docs/project/COMPONENT_CATALOG.md` for new shared components and STATUS for verified changes; update contracts/ADRs only when agreed. Do not accumulate lengthy history in rule files.
   Keep the catalog limited to implemented components and record consumers, public APIs, and limitations.
7. Respond in Vietnamese unless the user requests another language: summarize changes, files, checks actually performed, unrun tests, limitations, and open decisions. Keep repository rule documents in English.

New single-view-type RecyclerView adapters use `core/base/BaseAdapter` when suitable; multiple-view-type or paging adapters may extend AndroidX directly with a concrete reason. New Activities and Fragments normally use ViewBinding through `BaseActivity` and `BaseFragment`. Do not create a second base class for the same responsibility. Legacy screens may retain `findViewById` until deliberately migrated. Before creating a model, check existing models and define identity, nullability, and immutability. Before creating a feature, check existing screens/components and follow `FEATURE_PATTERN.md`. Before integrating an API, use the exact contract and check existing network components. Explain any technical exception to a base class or pattern.

## 5. Datetime and data boundaries
- Database absolute timestamps use TIMESTAMPTZ; public timestamps use ISO 8601 UTC with exactly three fractional digits and Z.
- Android DTO/domain timestamps use java.time.Instant. Parse/serialize through core/utils/DateTimeUtils, with JsonHelper for JSON extraction.
- Never parse API timestamps with optLong/getLong, introduce epoch-millisecond domain fields, zero sentinels or fabricated timestamps. Missing/malformed required fields fail; nullable values remain null.
- Use explicit ZoneId and app locale for display/calendar operations. Device timezone is for display; backend streaks use UTC days.
- Durations, TTLs, timers and counters stay numeric with explicit units; JWT NumericDate remains epoch seconds. Countdown clocks are monotonic.
- Repositories reuse the centralized API architecture; DTOs match API_CONTRACT. Adapters bind only and never perform network requests.
- Server scheduling, analytics and timestamps are authoritative. No undocumented timestamp requests or fallback database.
- Keep DTOs, models, repositories, UI, tests and documentation consistent.

## 6. Definition of Done
- Readable code, no duplicated logic/resources, preserved existing flows, and no secrets.
- Review changed code and report the checks actually performed. Automated build, lint, unit, and device tests are optional unless the user requests them; identify unrun checks and leave functional testing to the user.
- UI uses shared themes/tokens, valid states, and light/dark support as designed.
- Never mark a feature complete based solely on UI mocks, fake APIs, or unverified behavior.
