# LearnGraph AI — Overview

## Product direction
- LearnGraph AI, native Android, current namespace/applicationId `com.example.ltud`.
- Target users study subjects with prerequisite knowledge.
- Addresses fragmented materials, illusions of competence, and unfocused revision. Turns slides/notes into knowledge graphs, diagnoses gaps, traces root causes, and generates recovery sessions.
- Journey: Onboarding → Login → create subject → capture/select image → AI extraction → review saved preview → confirm graph → quiz → heatmap → study session → reassessment.
- Remote-only business data: all reads/writes use Flask REST APIs. Offline requests fail explicitly; settings, secure sessions and selected files remain local.

## Agreed stack (documented baseline; verify repository)
| Component | Value |
|---|---|
| Java / UI | Java 11, XML Views, Material 3 DayNight NoActionBar |
| AGP | 9.3.3 via version catalog |
| SDK | compile/target 37, min 24 in current `app/build.gradle.kts` |
| Version | code 1, name 1.0 |
| Reported libraries | AppCompat 1.8.0, Material 1.14.0, activity-ktx 1.13.0, ConstraintLayout 2.2.2, direct RecyclerView 1.2.1, ViewPager2 per dependency tree, JUnit 4.13.2, AndroidX test ext 1.3.0, Espresso 3.7.0 |
| Storage | PostgreSQL on backend; Android keeps secure sessions, preferences and private files/caches only |
| Backend | Flask REST API with JSON; current endpoints and wire contract are documented in `API_CONTRACT.md` |
| Backend base URL | Emulator development: `http://10.0.2.2:5000/api/v1`; physical device: reachable IP of the Backend computer; configure centrally |
| Backend authentication | 6 December handoff specifies registration/OTP, login, recovery, and JWT session routes; live integration is under verification |
| Backend DB | PostgreSQL with TIMESTAMPTZ; schema/migrations are not present in this Android checkout |
| AI | Android uses authenticated Flask routes for extraction. Flask coordinates automatic flashcards after graph commit. See [client coverage](STATUS.md#flashcard-integration) before wiring additional AI features. |
| Network | Shared Android `HttpURLConnection`/`org.json` auth transport uses no added dependency; inspect current implementation before extension |

Inspect `app/build.gradle.kts`, `gradle/libs.versions.toml`, wrapper, Manifest, and actual theme. Do not change versions merely because they differ from the snapshot. The former Spring Boot proposal (ADR-008) is superseded by the current user-provided Flask contract; see `DECISIONS.md`. Do not install every planned library by default.

## Roadmap
- P0: remote data integration, authentication, subject CRUD, scanner, basic graph.
- P1: diagnostic, root-cause, heatmap, search, settings.
- P2: micro-session, tutor, progress, spaced repetition, notifications.
- P3: Google Sign-In, multipage PDF, export including flashcard export.

Absolute API timestamps are ISO 8601 UTC with three fractional digits and Z; Android uses Instant via DateTimeUtils. Null stays null; durations/TTLs/JWT NumericDate remain numeric. Java Time uses core-library desugaring at minSdk 24.

Functional details: `docs/project/FEATURES.md`; snapshot: `docs/project/STATUS.md`; decisions: `docs/project/DECISIONS.md`.

## Design and task management
- Use the implemented Android resources and the local `docs/rules/DESIGN_SYSTEM.md` as the design baseline. Previously approved visual designs may be supplied by the user, but no external design file or service is required. Current reusable implementations are listed in `docs/project/COMPONENT_CATALOG.md`.
- Track verified implementation progress in `docs/project/STATUS.md`. No external task tracker is required.
