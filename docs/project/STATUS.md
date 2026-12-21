# Project status

## Flashcards by subject

- The subject flashcard library includes creation, detail, edit and confirmed deletion for the selected subject. The create action is an elevated pill centered above the bottom navigation, with a separate space below pagination. The header Back action returns to the entry screen.
- Document details and flashcards share the Markdown and LaTeX renderer. Flashcard display uses it in subject lists, due previews, details and review sessions.
- Debug and instrumentation APK builds, debug lint, and all 108 JVM tests passed.

## Knowledge Graph actions

- The selected node card uses a filled View flashcards action for the subject library and an AI Flashcard action for the selected concept. AI Flashcard requests 1–5 drafts and shows an animated waiting state. Preview uses the existing Markdown/LaTeX renderer. Learners can select any subset and edit the front and back before saving that batch.
- The old AI Tutor and Study Now prototypes and the Tutor setting were removed. The graph's Quiz AI action opens quiz setup and preselects the node when available. Subjects still reads completed study sessions from the backend.
- Debug assembly and all 110 JVM tests passed, including normalization of dollar and LaTeX parenthesis/bracket delimiters. On the running emulator with the local backend and AI service, the selected-node flow rendered a generated formula, saved an edited card with HTTP 201 and showed the persisted edit in the subject library. The instrumentation suite was not run.

## Subject document detail

- Open completed documents in a Material bottom sheet with a scrollable preview and document content. The rename icon sits beside the document title. The fixed footer contains the delete and open icons. The sheet reuses the existing scan APIs.
- Markwon renders the extracted Markdown as native text spans. The LaTeX extension renders inline and display formulas on device. The document renderer does not execute extracted markup or open its links.
- Debug assembly and the focused Markdown delimiter tests passed. On the API 37 emulator, a saved scan displayed its thumbnail, formatted headings and LaTeX in Light and Dark modes. Scrolling kept the action bar in place. The rename and delete dialogs opened and were canceled.

## Onboarding replay from Login

- Introduction reopens both onboarding steps from Login without resetting app storage. On the API 37 emulator, the final action, Skip, Sign in and system Back from the first step returned to the existing Login screen. Starting the app again still opened Login.

## Login language switching

- App startup applies the saved language or the Vietnamese default. Android 13 and later use LocaleManager during startup. The Profile badge and picker read the displayed locale. Debug assembly and JVM tests passed. Device behavior for this startup fix remains unverified.
- Login updates its translated form inside the existing window after a locale change. The form keeps entered text and the checkbox state in memory, and the existing auth observers stay attached.
- Debug build installed on the API 37 emulator. Four consecutive Vietnamese and English switches updated the form in the same window, and the email field accepted touch afterward.

## Living Aurora and interactive graph atmosphere

- Both onboarding steps and the sign-in, registration, recovery, OTP and password reset screens share a low intensity DayNight aurora behind their content. The backdrop pauses while scrolling and follows the system animation setting. The API 37 emulator showed drift in both themes on all of these screens, including both OTP flows with in-memory challenges.
- MainActivity hosts one DayNight shader behind the retained tabs. The direct shader pass and Canvas network share the backdrop, and drift pauses while tab content is scrolling. Home uses warped indigo/violet ribbons. Subjects uses an angled indigo/mint mesh with animated decorative links and traveling light. Review and Profile settle to static layouts. Edit Profile uses a static treatment.
- A 540 ms backdrop blend preserves phase across tab changes. The bottom navigation uses a 240 ms sliding Material indicator, a 360 ms icon ripple and the existing 220 ms content crossfade. Screen actions emit bounded light feedback. Review completion plays when the rendered session enters COMPLETE.
- Knowledge Graph uses a still surround and a finite 720 ms node ripple and edge pulse. The renderer preserves edge direction, status colors, the grid, label drawing and gestures. System motion settings govern the effects. API 24-32 and software Canvas draw ordinary gradients.
- Debug and instrumentation APKs assembled, lint passed and all 116 JVM tests passed. Four API 37 instrumentation tests passed with system motion enabled and disabled. Signed-in API 37 screenshots and recordings cover both palettes, tab motion and graph interactions. Review start was exercised with live data. The completion animation was captured by advancing the real screen to COMPLETE in memory without rating a card. The fallback was exercised on software Canvas. No API 24-32 emulator image was available.

## Dark theme

- Figma uses Light and Dark semantic modes. All 49 product frames across four pages were checked in Dark mode. The onboarding glow and Settings switch were visually verified through Figma MCP.
- Android night resources use graphite surfaces, lavender primary actions and distinct mastery colors. The onboarding graphic and checked switch follow the dark palette. Debug assembly and JVM tests passed. Static checks covered 54 foreground/background pairs. Device rendering remains unverified.

## Registration university selector

- Registration offers 347 Vietnamese higher-education institutions from the workbook's `Tên đơn vị` column. The picker displays Vietnamese or English with the app locale and keeps optional custom entry. Selecting a school sends its Vietnamese workbook name through the existing `university` field.
- Debug assembly and JVM tests passed. A targeted instrumented test on emulator-5554 verified the catalog and preservation of the selected university after switching the app language.

## Figma Screens 01

- The onboarding and auth headers include a light/dark action beside the language switch. Android saves the theme through the same helper as Settings. Placement was checked in both Figma sections. Debug assembly and JVM tests passed. Device interaction was not tested.
- Both onboarding steps and the authentication screens offer a header language switch. The Android button shows the other language (EN or VI) and saves the selection through the same preference as Settings. The Figma recovery design combines OTP and reset, while Android includes the switch on both screens. Figma placement was visually checked. Debug assembly, JVM tests and Android test APK assembly passed. Device interaction was not tested.
- The two-step Android onboarding matches the active Knowledge Map and flashcard introduction frames. Skip and the final CTA open login. Debug assembly and JVM unit tests passed.

## Guest mode removal

- Removed the Guest viewing flow across preferences (`AppPreferences`), security/backup rules (`AuthSessionStore`, `backup_rules.xml`, `data_extraction_rules.xml`), networking (`ApiClient` `X-Guest-Token`), repositories (`AuthRepository`, `ProfileRepository`), `LearnGraphApplication`, `WelcomeActivity`, `LoginActivity`/`activity_login.xml`, `GlobalSearchDialog`, Home, Profile, Subjects, Review, string resources (`values` and `values-en`), unit/instrumentation tests, and `COMPONENT_CATALOG.md`.
- Search across `app/src` found zero remaining `guest`/`khách` references.
- `:app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --offline` passed (`BUILD SUCCESSFUL`). Instrumented tests and device UI flows were not executed on an emulator/device.
- Android requires an account session for protected data. Legacy guest routes in the Flask API reference are outside the Android sign-in flow.

## Figma Screens 06

- Profile reminder controls are temporarily hidden. See [Flashcard integration](#flashcard-integration).

## Biometric login implementation

- AndroidX Biometric 1.4.0, strong biometric CryptoObject prompts, and an authentication-bound Keystore vault protect the refresh token. Settings enables the vault after a successful prompt. Login unlocks it, rotates the refresh token through the existing Backend endpoint, then checks `/auth/me`.
- Vault activation removes the ordinary persisted token pair in the same preference commit. Disabling atomically restores the ordinary encrypted pair while deleting vault ciphertext. Rotated tokens replace vault ciphertext. Process restart locks protected session access until biometric restoration. Password login and explicit logout clear the vault.
- `:app:testDebugUnitTest`, `:app:assembleDebug`, and `:app:assembleDebugAndroidTest` passed. Controlled-cipher instrumentation cases for account switching and revoked refresh were built but have not been run on the emulator. Live biometric behavior is tracked separately from these tests.
- Abandoned biometric setup keys are replaced before a new enrollment attempt. Concurrent biometric restoration claims one refresh request so a duplicate prompt or tap cannot replay the rotating refresh token. A controlled-cipher duplicate-restore instrumentation case was built but has not been run on the emulator.
- Settings reports biometric setup or secure-storage failure separately from a missing account session. Login reports invalidated biometric credentials with password re-enrollment guidance and hides an unusable fingerprint action.

## Figma Screens 03

- The Home dashboard displays the authenticated user's Vietnam-time greeting, live streak, prioritized subject graph, and up to three server recommendations. Search and avatar header actions were removed. Debug assembly and JVM unit tests passed, and the dashboard was checked on the running emulator.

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
- Loading, empty, error and tap-to-retry states are shown in the existing detail header. `:app:assembleDebug :app:testDebugUnitTest --offline` passed. On an API 37 emulator connected to isolated Flask/PostgreSQL, initial Beta showed 72% coverage; after Alpha changed on the server, selecting Alpha showed its fresh 54% coverage and new description, and selecting Beta restored Beta details.

## Document and graph integration

- SlideScannerActivity presigns, uploads and extracts images or PDFs. On OCR_UNAVAILABLE it displays a localized error and enables Retry for a fresh upload of the selected document. It opens ExtractionReviewActivity using subject and scan IDs. The review screen fetches the saved preview, validates the IDs and displays concepts, edges and source text.
- SubjectsFragment loads active previews separately from completed scans. A preview row reopens the same server draft. Back leaves the draft available until expiry. Explicit discard deletes the scan after confirmation.
- Confirm sends only `{"scan_id":7}` to `POST /subjects/{subject_id}/graph/commit`. The backend merges its saved preview. The screen handles unavailable or expired drafts. Local node edits are outside this contract.
- Completed scans use bounded image or PDF thumbnails and a signed URL for document detail. The graph uses server positions with a layout fallback. The Home mini graph loads the prioritized subject from the authenticated home endpoint.
- Completed document rows in Subjects expand on long press to show the name editor and a trash icon. Save uses the authenticated scan PATCH endpoint and refreshes the document list. Confirmed deletion refreshes the subject metadata and graph. Debug APK assembly and installation on emulator-5554 passed.
- Earlier device testing stopped at HTTP 503 during presign. The current preview, confirmation and automatic generation flow still needs end-to-end Android verification.

## Remote-only / TIMESTAMPTZ migration — 13 December 2026

- Verified source: Java 11/XML/Material 3, namespace com.example.ltud, minSdk 24. Added only desugar_jdk_libs 2.0.3 and core-library desugaring for Java Time; SDK/AGP and networking stack unchanged.
- All contracted backend timestamps now use Instant: user created_at; subject created_at/updated_at; flashcard last_reviewed_at/next_review_at/created_at/updated_at; review next_review_at; document-search created_at. Session expiration is also Instant in memory, preserving the installed encrypted storage format at the boundary.
- DateTimeUtils strictly parses UTC ISO timestamps with three fractional digits and Z, serializes canonically, and formats with explicit display zone/locale. JsonHelper maps malformed/missing/wrong-type timestamps to the existing MALFORMED_RESPONSE path. Explicit nullable timestamps stay null.
- Auth nested user responses are validated by UserProfileDto. Subject/flashcard creation now accepts the contracted 201 CREATED code. No server-controlled timestamp is sent in requests.
- No SQLite helper, DAO, schema, migrations, database dependencies or offline database synchronization existed in this checkout. Retired the obsolete local schema/pattern documentation; no user databases/files were deleted.
- Keystore sessions, onboarding/theme/language/settings, account-scoped profile display cache, selected images and avatar staging remain intact.
- Profile loads authenticated analytics. Review uses flashcard counts and dates from the review endpoints.
- ADR-012 records the remote-only architecture. The Android checkout contains reference notes for backend tables. Verify deployment separately.

## Figma Screens 02

- Registration centers the password confirmation checkmark within the input row and clears the mismatch error when both passwords match. `:app:assembleDebug --offline` passed. Device rendering was not checked.
- Password reset uses the active authentication design's new-password labels and action text. Debug assembly and JVM unit tests passed.
- Password recovery shows a localized inline error for 404 `USER_NOT_FOUND` and opens OTP only after a successful challenge. Debug assembly and 116 JVM tests passed. On emulator-5554, a synthetic unregistered email returned the Vietnamese inline error and remained on the recovery form against the local Backend.

## Verification
- On master cdf908d, `:app:testDebugUnitTest` passed all 116 JVM tests with no skips. A temporary ASCII drive mapping to this checkout avoided the Windows classpath issue. The current Android UI and live backend flow were not exercised in this check.

### Earlier verification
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
- Review opens the Quiz AI library. The Quiz AI action in Knowledge Graph opens quiz setup for the selected concept.
- The shared edit form and delete confirmation expose the available UI with persistence actions disabled. The Backend contract now documents update and delete. Their Android integration remains pending.
- Debug assembly, JVM unit tests, and Android test APK assembly passed. Device and live Backend CRUD flows were not run.

## Flashcard integration

Source check against Android master cdf908d, LTUD-BE 7f2c1f2 and LTUD-AI 68638ee. Backend deployment and end-to-end Android behavior remain unverified.

- Android reads subject_name, node_title and source_type when present. Create, edit (front/back only), delete, schedule, reminder, due and rating requests use FlashcardRepository. Manual creation sends only subject_id, front and back. Flashcard owner and scheduling fields come from Flask. Completion counts cover the current session.
- AI Flashcard uses the CONCEPT preview endpoint with the selected node alone and saves selected drafts with the batch endpoint. It retains the assigned node and difficulty after local text edits and keeps the preview available when saving fails. The local emulator verified the live preview and batch save through the subject library.
- The scan confirmation body matches the Flask PREVIEW contract. The worker can run after a successful commit with new nodes. The Android success handler closes review without consuming flashcard_generation.
- FlashcardScheduleFragment is the Review root (05.1). All subjects is the default. Selecting a subject filters the paginated due queue, its total, the upcoming dates in the reminder timezone and the review session. The due queue remains available when the calendar request fails. Sessions load up to 50 cards and submit Hard/Medium/Easy (3/4/5). A tapped card goes first if still due, including cards beyond the initial session batch. Returning restores the selected subject.
- The Review summary and previews use the paged through-today queue. Start Review uses `include_later_today=true` for the session list and rating submissions. Flask uses the reminder timezone for both operations. Focused Flask tests, the midnight cases and concurrent submission check on disposable PostgreSQL, and Android debug and instrumentation APK builds passed. Device behavior was not verified.
- Profile and Review temporarily hide reminder controls until Android notification delivery is implemented. Onboarding describes the review schedule. The review calendar still uses the saved account time zone. Pending work also includes automatic graph-commit generation progress, node/job filters, single-card GET, history and idempotent retries.
- See [the API handoff](API_CONTRACT.md#automatic-cards-after-graph-commit) for request shapes and status handling.

## Implemented integration boundaries
- AuthRepository owns async auth, OTP/recovery, encrypted session restore, single-flight refresh, authorized requests and logout.
- ProfileRepository: GET/PUT /users/me; SubjectRepository: list/detail/create/update/delete; FlashcardRepository: card CRUD, schedule, reminders, due and submit review; AnalyticsRepository: overview and search; QuizRepository: practice quiz library, AI generation, detail/rename/delete, session start/resume/history/detail, answer grading, and session completion.
- Home/Subjects/Profile/Review UI consumes those repositories. ApiClient preserves the six-field envelope, status/code errors, base path and auth headers.
- GraphRepository wraps presign, image/PDF extraction, subject preview list and detail, graph commit/read/layout, and scan detail/delete. Extraction read timeouts are 330 seconds for images and 630 seconds for PDFs, 30 seconds above the backend defaults. Scanner streams content URIs to R2 with the returned Content-Type and no JWT. Review explicitly approves the extraction before commit. Subjects tabs read scans from the graph response. The graph canvas maps persisted nodes and edges.
- SubjectGraphDto retains normalized 3D positions and projects them to 2D with x′ = clamp(x + 0.15(z − 0.5)), y′ = clamp(y − 0.15(z − 0.5)); invalid/missing coordinates fall through to the existing canvas layout engine.
- Backend owns scheduling, due selection, analytics and UTC-day streaks. Numeric TTL seconds, review interval days, durations, IDs, counters and monotonic deadlines remain numeric.

## Partial or blocked functionality
- Diagnostics and grading need separate client verification. PDF export remains a preview action.
- Quiz AI (`feature/quiz/*`) is integrated with `QuizRepository` and `QuizDtos` against the 10 Practice Quizzes endpoints in `API_CONTRACT.md`, replacing the previous in-memory sample store (`LocalSampleQuizDataSource`). On branch `feature/quiz-ai`:
  - `:app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --offline` passed (`BUILD SUCCESSFUL`, including `QuizScoreCalculatorTest`).
  - On `Pixel_8a` emulator (API 37) connected to live `LTUD-BE` (`5000`), `LTUD-AI` (`5001`, `gpt-4.1-mini`), and isolated PostgreSQL 17 database `learngraph_e2e_quiz` (`0015_quiz_feedback`): `QuizDtosTest` passed (`3/3`), full 10-endpoint `QuizRepository` E2E passed (`login`, `listSubjects`, `graph`, `listQuizzes`, `createQuiz` 5-question `CONCEPT`, `getQuizDetail`, `renameQuiz`, `startOrResumeSession`, `submitAnswer` for `MCQ` + AI-graded `SOCRATIC_OPEN`, `completeSession`, `listSessions`, `getSessionDetail`, and `deleteQuiz`), and live UI smoke verified `QuizLibraryFragment`, `QuizCreateFragment`, and `QuizResultFragment` rendering live backend data (`TestRunner: 1 tests, 0 failed, 0 ignored`).
  - Note: local `learngraph_db` remains at Alembic `0009_root_cause` and requires `flask --app run.py db upgrade` before manual testing against `learngraph_db`.
- Avatar files remain local selections; no upload endpoint is defined.
- The schedule reads /reviews/overview. Review sessions load /reviews/due. History is separate from scheduling.
- Existing release base URL/environment, notification delivery and other UI-only actions require their own implementation/verification. Preserve existing visuals and settings; do not invent APIs.

## Updating this snapshot
Record verified source and actual checks, not chronological history. Keep API facts in API_CONTRACT.md, storage boundaries in DATABASE_CONTRACT.md, and actual shared components in COMPONENT_CATALOG.md. Passing fixtures/builds are not evidence of live feature completion.
