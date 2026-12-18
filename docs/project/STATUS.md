# Project status

## Subject detail integration — 18 December 2026

- Authenticated Subjects now calls `GET /subjects/{id}` for the selected subject after list load and selection changes. The detail header and matching list card use the returned name, description, document count, gap count and coverage. Selection survives recreation; stale callbacks are ignored, and a removed subject falls back to the first remaining item.
- Loading, empty, error and tap-to-retry states are shown in the existing detail header. Guest preview remains local. `:app:assembleDebug :app:testDebugUnitTest --offline` passed. On an API 37 emulator connected to isolated Flask/PostgreSQL, initial Beta showed 72% coverage; after Alpha changed on the server, selecting Alpha showed its fresh 54% coverage and new description, and selecting Beta restored Beta details.

## Managed guest profile integration — 18 December 2026

- Guest entry creates or reads its own managed profile through `/users` and `/users/{id}`. Profile and edit screens fetch and patch it; an explicitly confirmed profile deletion calls DELETE. The guest identity is derived from a random device secret stored with Android Keystore encryption, preserved across logout, and excluded from backup.
- Android `:app:assembleDebug :app:testDebugUnitTest --offline` passed. Live UI and backend integration are being verified separately.

## Remote-only / TIMESTAMPTZ migration — 13 December 2026

- Verified source: Java 11/XML/Material 3, namespace com.example.ltud, minSdk 24. Added only desugar_jdk_libs 2.0.3 and core-library desugaring for Java Time; SDK/AGP and networking stack unchanged.
- All contracted backend timestamps now use Instant: user created_at; subject created_at/updated_at; flashcard last_reviewed_at/next_review_at/created_at/updated_at; review next_review_at; document-search created_at. Session expiration is also Instant in memory, preserving the installed encrypted storage format at the boundary.
- DateTimeUtils strictly parses UTC ISO timestamps with three fractional digits and Z, serializes canonically, and formats with explicit display zone/locale. JsonHelper maps malformed/missing/wrong-type timestamps to the existing MALFORMED_RESPONSE path. Explicit nullable timestamps stay null.
- Auth nested user responses are validated by UserProfileDto. Subject/flashcard creation now accepts the contracted 201 CREATED code. No server-controlled timestamp is sent in requests.
- No SQLite helper, DAO, schema, migrations, database dependencies or offline database synchronization existed in this checkout. Retired the obsolete local schema/pattern documentation; no user databases/files were deleted.
- Keystore sessions, explicit guest preference, onboarding/theme/language/settings, account-scoped profile display cache, selected images and avatar staging remain intact.
- Profile/review analytics no longer initialize authenticated metrics from sample values. Review day history/concept due-card previews are guest-only; remote users use the schedule action for server due flashcards. The static memory curve is explicitly illustrative. Offline-sync copy no longer claims a completed sync.
- API_CONTRACT.md had user changes before this task and was not edited by the agent. ADR-012 records the user-approved architecture. Backend ORM/schema/migrations are unavailable in this Android repository; table reference notes are not deployed DDL evidence.

## Verification
- assembleDebug, testDebugUnitTest (54 tests, zero failures), lintDebug and assembleDebugAndroidTest passed with Android Studio full JDK 25. Initial build attempts failed because Gradle selected the VS Code JRE lacking jlink; setting JAVA_HOME to Android Studio jbr resolved this without project JVM changes.
- Lint: zero errors; 70 warnings across existing layout/style, locale, resource and dependency advisories. No checks were disabled.
- connectedDebugAndroidTest executed on Pixel_7 Android 17: 33 tests, 30 passed, 3 failed in existing UI tests. DTO/JSON, auth/OTP, session storage and nested review tests passed.
- Existing UI failures: CoreBaseAdapterTest inflates with a platform theme missing the required attribute; SharedNavigationUiTest header boundary assertion; WelcomeActivityTest starts from a non-Activity context without FLAG_ACTIVITY_NEW_TASK. These tests and their owning UI were not rewritten as part of the migration.
- Host HTTP smoke: GET /api/v1/health returned 200 SUCCESS/healthy; GET /users?page=1&limit=1 returned SUCCESS with no records. No live timestamp resource could be verified from that empty response.
- Android 17 emulator initially timed out calling `/health` because debug `ACCESS_LOCAL_NETWORK` was denied. After granting it, the app's `ApiClient` reached `/api/v1/health` and received 200 SUCCESS/healthy. Login and returning-session restoration now request the permission before local-backend calls; live credential login was not tested.
- Live authenticated backend mutation/OTP delivery and API 24 runtime remain unverified. No credentials were requested or read, and no real backend data was mutated.
- Full change inventory, exceptions and examples: TIMESTAMP_MIGRATION_REPORT.md.

## Implemented integration boundaries
- AuthRepository owns async auth, OTP/recovery, encrypted session restore, single-flight refresh, authorized requests and logout.
- ProfileRepository: GET/PUT /users/me; SubjectRepository: list/detail/create/update/delete; FlashcardRepository: create/list/due/submit review; AnalyticsRepository: overview and search.
- Home/Subjects/Profile/Review UI consumes those repositories. ApiClient preserves the six-field envelope, status/code errors, base path and auth headers.
- Backend owns scheduling, due selection, analytics and UTC-day streaks. Numeric TTL seconds, review interval days, durations, IDs, counters and monotonic deadlines remain numeric.

## Partial or blocked functionality
- Scan extraction/upload, graph persistence, diagnostics/grading, tutor/micro-session persistence, PDF export and guest-to-account merge lack approved public endpoints. UI samples/illustrations are not persisted business data or real AI results.
- Avatar files remain local selections; no upload endpoint is defined.
- Review calendar day history and concept due-card details are not returned by the current analytics endpoint; no fake history is generated for authenticated users.
- Existing release base URL/environment, notification delivery and other UI-only actions require their own implementation/verification. Preserve existing visuals and settings; do not invent APIs.

## Updating this snapshot
Record verified source and actual checks, not chronological history. Keep API facts in API_CONTRACT.md, storage boundaries in DATABASE_CONTRACT.md, and actual shared components in COMPONENT_CATALOG.md. Passing fixtures/builds are not evidence of live feature completion.
