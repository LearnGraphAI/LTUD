# Project status

## Figma Screens 01

- The two-step Android onboarding matches the active Knowledge Map and flashcard introduction frames. Skip and the final CTA open login. Debug assembly and JVM unit tests passed.

## Guest mode removal

- Removed the Guest viewing flow across preferences (`AppPreferences`), security/backup rules (`AuthSessionStore`, `backup_rules.xml`, `data_extraction_rules.xml`), networking (`ApiClient` `X-Guest-Token`), repositories (`AuthRepository`, `ProfileRepository`), `LearnGraphApplication`, `WelcomeActivity`, `LoginActivity`/`activity_login.xml`, `GlobalSearchDialog`, Home, Profile, Subjects, Review, string resources (`values` and `values-en`), unit/instrumentation tests, and `COMPONENT_CATALOG.md`.
- Search across `app/src` found zero remaining `guest`/`khách` references.
- `:app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --offline` passed (`BUILD SUCCESSFUL`). Instrumented tests and device UI flows were not executed on an emulator/device.
- Historical architecture/contract docs (`API_CONTRACT.md`, `DECISIONS.md`, `FEATURES.md`, `DATABASE_CONTRACT.md`, `DATA.md`, `SECURITY.md`, `OVERVIEW.md`) were left unchanged pending explicit user request.

## Figma Screens 06

- Profile uses the Flashcard reminder label from the active Figma frame in both locales. Debug assembly and JVM unit tests passed.

## Biometric login implementation

- AndroidX Biometric 1.4.0, strong biometric CryptoObject prompts, and an authentication-bound Keystore vault protect the refresh token. Settings enables the vault after a successful prompt. Login unlocks it, rotates the refresh token through the existing Backend endpoint, then checks `/auth/me`.
- Vault activation removes the ordinary persisted token pair in the same preference commit. Disabling atomically restores the ordinary encrypted pair while deleting vault ciphertext. Rotated tokens replace vault ciphertext. Process restart locks protected session access until biometric restoration. Password login and explicit logout clear the vault.
- `:app:testDebugUnitTest`, `:app:assembleDebug`, and `:app:assembleDebugAndroidTest` passed. Controlled-cipher instrumentation cases for account switching and revoked refresh were built but have not been run on the emulator. Live biometric behavior is tracked separately from these tests.
- Abandoned biometric setup keys are replaced before a new enrollment attempt. Concurrent biometric restoration claims one refresh request so a duplicate prompt or tap cannot replay the rotating refresh token. A controlled-cipher duplicate-restore instrumentation case was built but has not been run on the emulator.
- Settings reports biometric setup or secure-storage failure separately from a missing account session. Login reports invalidated biometric credentials with password re-enrollment guidance and hides an unusable fingerprint action.

## Figma Screens 03

- The Home dashboard removes the retired recommended path and Tutor shortcut while preserving scanner and subject navigation. Debug assembly and JVM unit tests passed.

## Subject card inline editing

- Authenticated subject cards expand in place on long press. The editor supports name, code, description and `color_hex`, with Cancel and Save controls. The existing delete confirmation remains reachable from the card's delete icon.
- Editing preserves the active card during subject list and detail refreshes. Blank code and description fields send explicit JSON null values through the existing update repository path.
- The normal subject card displays a slim accent beside its title from the saved `color_hex`. The expanded editor shows a draft swatch and opens an HSV color wheel with accessible hue, saturation and brightness sliders. Applying the dialog updates the draft swatch; the card accent updates after Save succeeds.
- `:app:assembleDebug :app:testDebugUnitTest --offline` passed. Device interaction was not verified for this change.

## Knowledge Graph subject selector — 19 December 2026

- The graph header subject selector opens an anchored dropdown sorted by locale-aware subject name, with at most five visible rows and internal scrolling. Selection remains keyed by subject ID.
- `:app:assembleDebug --offline` passed. On emulator-5554, the existing two-subject account showed a dropdown below the header pill, ordered A–Z, with both rows fully visible; selecting the second subject changed the header and reopening the dropdown marked it selected. A temporary debug build with five extra local labels showed exactly five complete rows; scrolling exposed the sixth and seventh rows. The fixture was removed, then the real APK was rebuilt and reinstalled.

## Figma Screens 04

- The Subjects Map tab shows backend concept mastery as themed badges. Debug assembly and JVM unit tests passed.

## Subject graph detail and English status labels — 19 December 2026

- The Subjects Map tab renders each graph concept title with its backend mastery status and has loading, empty and error text. The redundant graph launch button in that tab was removed; the subject's other graph entry remains.
- Knowledge Graph dynamic filter counts have English translations for gaps, concepts needing review and mastered concepts.
- `:app:assembleDebug --offline` passed. The APK was installed on emulator-5554; the Subjects Map tab showed two backend concepts with Unexplored status, and Knowledge Graph showed Gaps (0), Needs review (0) and Mastered (0) in English. Vietnamese was verified in resource definitions, not on device.

## Subject detail integration — 18 December 2026

- Authenticated Subjects now calls `GET /subjects/{id}` for the selected subject after list load and selection changes. The detail header and matching list card use the returned name, description, document count, gap count and coverage. Selection survives recreation; stale callbacks are ignored, and a removed subject falls back to the first remaining item.
- Loading, empty, error and tap-to-retry states are shown in the existing detail header. Guest preview remains local. `:app:assembleDebug :app:testDebugUnitTest --offline` passed. On an API 37 emulator connected to isolated Flask/PostgreSQL, initial Beta showed 72% coverage; after Alpha changed on the server, selecting Alpha showed its fresh 54% coverage and new description, and selecting Beta restored Beta details.

## Managed guest profile integration — 18 December 2026

- Guest entry creates or reads its own managed profile through `/users` and `/users/{id}`. Profile and edit screens fetch and patch it; an explicitly confirmed profile deletion calls DELETE. The guest identity is derived from a random device secret stored with Android Keystore encryption, preserved across logout, and excluded from backup.
- Android `:app:assembleDebug :app:testDebugUnitTest --offline` passed. Live UI and backend integration are being verified separately.

## Document and graph integration — 14 December 2026

- Extraction review shows the graph, editable concepts, and source text. Extracted relationships remain in the graph and commit payload. Save/cancel remain visible in a bottom bar and the shared header handles status-bar insets. Live review rendering could not be opened directly on the emulator because the activity is intentionally non-exported and extraction remains blocked by the backend database.
- Live PDF analysis on `emulator-5554` reached `POST /subjects/1/scans/presign-upload`, which returned HTTP 503 `DATABASE_UNAVAILABLE` before R2 upload or AI extraction. The scanner now shows a database-specific error; backend database connectivity needs repair before this path can be verified end to end.
- `:app:assembleDebug :app:testDebugUnitTest` passed after implementation. Existing emulator `emulator-5554` accepted `install -r` without clearing app data; the app opened and Subjects displayed no subjects. This did not establish an authenticated subject for live extraction, commit, graph, scan detail/delete, or layout verification.
- The scanner supports image/PDF content URI selection, size/MIME validation, presign, streamed R2 PUT, extraction and explicit review. Subject slides/history and the graph fragment use server responses. `Sync AI` is relabeled as refresh because no distinct sync operation exists.
- The subject document tab lists only `COMPLETED` scans. Each analysis starts with a new presign/upload, including retries after failure or canceled review. Android debug assembly and unit tests passed offline.
- Completed documents now show bounded image/PDF first-page thumbnails from signed URLs, with a larger in-app preview in document detail. A missing or expired preview URL leaves the document title and actions available. Offline debug assembly/unit tests and two emulator preview tests with synthetic JPEG/PDF fixtures passed.
- PDF selection opens Android's document picker at device Download on Android 8+; the existing emulator's `/sdcard/Download/Tich_phan_20_trang.pdf` was visible and selectable without clearing app data. The image picker remains unchanged.
- Scanner now opens with a document empty state; selecting an image or PDF shows a suitable preview, name and size. Processing/error text appears only when relevant. Extraction results remain in the review activity after AI responds.
- Guest subject library now shows a sign-in empty state and hides the subject detail panel instead of rendering sample subjects. Extraction preview cache is keyed by subject and scan ID; the review activity verifies both IDs and the extraction scan ID before showing content.
- Remaining Android limitations: no percentage upload indicator, no re-entry to an uncommitted extraction preview after leaving review, and the home mini graph remains illustrative. The graph screen calls standalone layout only for missing/invalid coordinates; commit already requests layout.

## Remote-only / TIMESTAMPTZ migration — 13 December 2026

- Verified source: Java 11/XML/Material 3, namespace com.example.ltud, minSdk 24. Added only desugar_jdk_libs 2.0.3 and core-library desugaring for Java Time; SDK/AGP and networking stack unchanged.
- All contracted backend timestamps now use Instant: user created_at; subject created_at/updated_at; flashcard last_reviewed_at/next_review_at/created_at/updated_at; review next_review_at; document-search created_at. Session expiration is also Instant in memory, preserving the installed encrypted storage format at the boundary.
- DateTimeUtils strictly parses UTC ISO timestamps with three fractional digits and Z, serializes canonically, and formats with explicit display zone/locale. JsonHelper maps malformed/missing/wrong-type timestamps to the existing MALFORMED_RESPONSE path. Explicit nullable timestamps stay null.
- Auth nested user responses are validated by UserProfileDto. Subject/flashcard creation now accepts the contracted 201 CREATED code. No server-controlled timestamp is sent in requests.
- No SQLite helper, DAO, schema, migrations, database dependencies or offline database synchronization existed in this checkout. Retired the obsolete local schema/pattern documentation; no user databases/files were deleted.
- Keystore sessions, explicit guest preference, onboarding/theme/language/settings, account-scoped profile display cache, selected images and avatar staging remain intact.
- Profile/review analytics no longer initialize authenticated metrics from sample values. Review day history/concept due-card previews are guest-only; remote users use the schedule action for server due flashcards. The static memory curve is explicitly illustrative. Offline-sync copy no longer claims a completed sync.
- API_CONTRACT.md had user changes before this task and was not edited by the agent. ADR-012 records the user-approved architecture. Backend ORM/schema/migrations are unavailable in this Android repository; table reference notes are not deployed DDL evidence.

## Figma Screens 02

- Password reset uses the active authentication design's new-password labels and action text. Debug assembly and JVM unit tests passed.

## Verification
- On 19 December, a cold boot restored Package Manager on Pixel_7. The parent `start.bat` now checks that Package Manager responds before building. The launcher built and installed with `adb install -r`, opened LearnGraph to MainActivity, and both Backend and AI health endpoints returned HTTP 200.
- assembleDebug, testDebugUnitTest (54 tests, zero failures), lintDebug and assembleDebugAndroidTest passed with Android Studio full JDK 25. Initial build attempts failed because Gradle selected the VS Code JRE lacking jlink; setting JAVA_HOME to Android Studio jbr resolved this without project JVM changes.
- Lint: zero errors; 70 warnings across existing layout/style, locale, resource and dependency advisories. No checks were disabled.
- connectedDebugAndroidTest executed on Pixel_7 Android 17: 33 tests, 30 passed, 3 failed in existing UI tests. DTO/JSON, auth/OTP, session storage and nested review tests passed.
- Existing UI failures: CoreBaseAdapterTest inflates with a platform theme missing the required attribute; SharedNavigationUiTest header boundary assertion; WelcomeActivityTest starts from a non-Activity context without FLAG_ACTIVITY_NEW_TASK. These tests and their owning UI were not rewritten as part of the migration.
- Host HTTP smoke: GET /api/v1/health returned 200 SUCCESS/healthy; GET /users?page=1&limit=1 returned SUCCESS with no records. No live timestamp resource could be verified from that empty response.
- Android 17 emulator initially timed out calling `/health` because debug `ACCESS_LOCAL_NETWORK` was denied. After granting it, the app's `ApiClient` reached `/api/v1/health` and received 200 SUCCESS/healthy. Login and returning-session restoration now request the permission before local-backend calls; live credential login was not tested.
- Live authenticated backend mutation/OTP delivery and API 24 runtime remain unverified. No credentials were requested or read, and no real backend data was mutated.
- Full change inventory, exceptions and examples: TIMESTAMP_MIGRATION_REPORT.md.

## Figma Screens 05

- Review surfaces the backend due flashcard queue and starts the existing SM-2 session directly. Debug assembly and JVM unit tests passed.
- Cards by subject opens the Section 05 Flashcard library. The library uses server pagination and shows the selected card's actual front and back. Manual creation posts through the existing repository, returns to the list, and refreshes after success.
- The shared edit form and delete confirmation expose the available UI with persistence actions disabled. The Backend contract currently supplies no update or delete operation for flashcards.
- Debug assembly, JVM unit tests, and Android test APK assembly passed. Device and live Backend CRUD flows were not run.

## Implemented integration boundaries
- AuthRepository owns async auth, OTP/recovery, encrypted session restore, single-flight refresh, authorized requests and logout.
- ProfileRepository: GET/PUT /users/me; SubjectRepository: list/detail/create/update/delete; FlashcardRepository: create/list/due/submit review; AnalyticsRepository: overview and search.
- Home/Subjects/Profile/Review UI consumes those repositories. ApiClient preserves the six-field envelope, status/code errors, base path and auth headers.
- GraphRepository now wraps presign, image/PDF extraction, graph commit/read/layout, and scan detail/delete. Scanner streams content URIs to R2 with the returned Content-Type and no JWT; review explicitly approves the extraction before commit. Subjects tabs read scans from the graph response; graph canvas maps persisted nodes and edges.
- SubjectGraphDto retains normalized 3D positions and projects them to 2D with x′ = clamp(x + 0.15(z − 0.5)), y′ = clamp(y − 0.15(z − 0.5)); invalid/missing coordinates fall through to the existing canvas layout engine.
- Backend owns scheduling, due selection, analytics and UTC-day streaks. Numeric TTL seconds, review interval days, durations, IDs, counters and monotonic deadlines remain numeric.

## Partial or blocked functionality
- Scanner upload/extraction, graph read/commit and scan management now have public endpoints. The standalone layout endpoint is used as a display fallback for incomplete graph coordinates; normal commit already recomputes layout. Diagnostics/grading, tutor/micro-session persistence, PDF export and guest-to-account merge still lack suitable public endpoints.
- Avatar files remain local selections; no upload endpoint is defined.
- Review calendar day history and concept due-card details are not returned by the current analytics endpoint; no fake history is generated for authenticated users.
- Existing release base URL/environment, notification delivery and other UI-only actions require their own implementation/verification. Preserve existing visuals and settings; do not invent APIs.

## Updating this snapshot
Record verified source and actual checks, not chronological history. Keep API facts in API_CONTRACT.md, storage boundaries in DATABASE_CONTRACT.md, and actual shared components in COMPONENT_CATALOG.md. Passing fixtures/builds are not evidence of live feature completion.
