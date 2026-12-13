# TIMESTAMPTZ and remote-only migration report

Date: 13 December 2026. Scope: Android repository only; no commit/push, backend changes or destructive user-data operations.

## 1. Architecture before and after
Before: implementation already used REST repositories, while instructions described a planned local-first SQLite architecture. DTOs parsed absolute timestamps as numeric milliseconds and search documents omitted created_at.
After: documentation and source agree on backend-managed PostgreSQL through Flask REST. Screens use existing repositories and ApiClient. Business timestamps are Instant. No local business database or synchronization implementation existed to remove.

## 2. Timestamp field inventory
| Owner | Fields migrated/added |
|---|---|
| UserProfileDto | createdAt |
| SubjectDto | createdAt, updatedAt |
| FlashcardDto | nullable lastReviewedAt; required nextReviewAt, createdAt, updatedAt |
| GlobalSearchResultDto.DocumentHit | required createdAt, previously omitted |
| FlashcardRepository.ReviewOutcome | required nextReviewAt |
| AuthSessionStore.TokenPair | accessExpiresAt, refreshExpiresAt in memory; numeric encrypted storage boundary retained |

Constructors and consumers now use Instant with nullability annotations. Required DTO fields reject null at construction. No separate backend domain entity classes, Parcelable timestamp payloads or local SQL models existed. TutorMessage.timestampText is a resource-backed UI preview label, not a backend absolute timestamp.

## 3. Repositories and integrations
- UserProfileDto is reused for nested registration verification, login and /auth/me user validation; direct profile GET/PUT already used it.
- Subjects and flashcard lists parse each object with the shared strict timestamp boundary.
- Review submission parses the nested flashcard and required review.next_review_at independently. A missing summary timestamp is an error, not a fallback to the flashcard.
- Search documents retain created_at; subject/concept search hits do not gain undocumented timestamp fields.
- Subject and flashcard creation now accept 201 CREATED as required by API_CONTRACT.md, fixing existing SUCCESS mismatches.
- Backend remains authoritative for /reviews/due selection, SM-2 results, analytics and UTC-day streaks. Existing numeric intervals are untouched.

## 4. Presentation changes
- ProfileActivity shows unavailable metrics until authenticated analytics arrives instead of sample statistics.
- ReviewAnalyticsFragment keeps example day history/concept due cards in guest preview only; authenticated metrics start unavailable, API failure is visible, and the schedule action leads to server due flashcards.
- The existing static memory curve is labeled illustrative; its shape is not presented as server history.
- Vietnamese/English resources replace false offline-sync success copy and obsolete SQLite text. Screen layouts/design were preserved.
- No adapter previously formatted the migrated backend timestamp fields. No date labels were invented; display helpers are tested for future consumers.

## 5. DateTimeUtils and JSON handling
DateTimeUtils centralizes strict required/nullable ISO parsing, exact three-digit UTC serialization, explicit-zone conversion and locale-aware date/date-time formatting. It checks canonical round-trip to reject normalized invalid dates, leap-second and 24:00 input. It never substitutes zero, epoch or now.
JsonHelper checks actual JSON types (not getString coercion), distinguishes missing from explicit null, and emits sanitized JSONException errors handled as MALFORMED_RESPONSE. Numeric legacy API timestamps are rejected.
Native Instant comparisons are used directly; no redundant comparison wrapper or unused relative-time language system was introduced because no existing feature consumes relative instants.

## 6. SQLite removal
No SQLiteOpenHelper, SQLiteDatabase, Room database, DAO, schema initialization, SQL repository, local migration, database dependency or injection wiring was found in app source. Removed the obsolete DAO_PATTERN.md and DATABASE_MIGRATION_PATTERN.md recipes; replaced planned SQLite DDL in DATABASE_CONTRACT.md with the remote storage boundary. No on-device database was deleted.

## 7. Synchronization removal
No offline database synchronization, ID mapping or fallback database existed. Existing syncAuthenticatedProfile methods update an account-scoped display cache and are retained; Java synchronized blocks coordinate threads and token rotation. Neither is database synchronization.

## 8. Legitimate local storage retained
Keystore AES-GCM token pairs, biometric metadata, session state, explicit guest/onboarding state, language/theme/reminder settings, profile display metadata, selected images, avatar files and temporary staging/cache remain. These do not become authoritative business databases.

## 9. Documentation and permanent rules
Updated AGENTS routing and added permanent REST-only, Instant, nullability, timezone, numeric-unit and server-authority rules. Updated architecture/data/model/API/repository/CRUD/testing guidance, overview/features/decisions/catalog/status/sources and all eight table notes. README was absent and is now present.
Table documents retain reference relationships and numeric ID/duration types, change only absolute timestamp reference columns to TIMESTAMPTZ, and explicitly state that backend DDL/migrations are unavailable and unverified. API_CONTRACT.md was user-modified before the task and remains untouched by this work.

## 10. Intentionally numeric values and remaining references
| Location/category | Reason retained |
|---|---|
| Numeric IDs, nodeId/subjectId, counts and generation counters | Identifiers/state, not timestamps |
| expires_in, refresh_expires_in, resend_after, Retry-After | Contract TTL/delay seconds |
| interval_days and previous/new intervals; study minutes and stability days | Durations/intervals, server-owned |
| JWT iat/exp/nbf | Opaque JWTs are not decoded/reformatted; NumericDate remains epoch seconds |
| AuthFlowState, AuthActionViewModel, refresh cooldown | Monotonic elapsedRealtime deadlines/countdowns |
| ApiClient SimpleDateFormat/Date/currentTimeMillis | Separate HTTP-date Retry-After protocol fallback producing numeric seconds, not API resource timestamp parsing |
| AuthSessionStore ofEpochMilli/toEpochMilli/getLong | Compatibility with installed encrypted pair storage only; never used for business API timestamps |
| ProfileAvatarStorage currentTimeMillis | Unique local filename suffixes, not domain timestamps |
| Animation/timeout/benchmark long values | Durations, seeds and performance measurements |
| Numeric timestamp negative test fixtures | Deliberate rejection coverage |
| SQLite/local-first documentation mentions | Explicit prohibition, absence audit or superseded ADR history only |
| BIGINT in reference table notes | Numeric IDs/foreign keys only; absolute timestamps are TIMESTAMPTZ |

## 11. API compatibility
Base path, routes, methods, six-field envelope, pagination shape, public/protected auth headers, refresh rotation, request field names and validation errors remain. No timestamp request fields or new endpoints were added. Parsing applies equally to nested and array payloads. Auth/profile cache semantics and server analytics values remain covered by tests.

## 12. Build and test evidence
- Full JDK 25 from Android Studio was used via JAVA_HOME. Initial attempts selected a VS Code JRE without jlink and failed before compilation; no checks were disabled to bypass that failure.
- assembleDebug: passed.
- testDebugUnitTest: 54 tests passed, zero failures/skips.
- lintDebug: passed, zero errors and 70 warnings (layout/style, locale, resource and dependency advisories).
- assembleDebugAndroidTest: passed.
- connectedDebugAndroidTest on Pixel_7 Android 17: 33 executed, 30 passed, 3 existing UI-test failures. All data/auth/session/OTP/review migration tests passed.
- UI failures: CoreBaseAdapterTest missing theme attribute while inflating item_welcome_feature; SharedNavigationUiTest header assertion; WelcomeActivityTest missing FLAG_ACTIVITY_NEW_TASK in test launch.
- Host live smoke: /health returned 200 SUCCESS/healthy; public /users list succeeded but was empty. This does not verify real authenticated timestamp payloads.
- git diff --check and documentation line/reference checks are included in final review.

## 13. Test coverage changes
New JVM tests cover canonical serialization, millisecond precision, invalid calendars/formats, explicit display zones including DST/day rollover, nullable values and Instant comparison/sorting. New Android JSON tests cover required/missing/null/malformed/numeric values across user, subject, flashcard and search-document DTOs. Existing profile-cache tests now use ISO fixtures. Auth tests cover nested timestamp rejection without saving a session, server review values, missing review time and CREATED handling. Existing refresh, OTP/resend, envelope/auth and server analytics assertions were preserved. Session tests assert Instant expiration after encrypted numeric storage round-trip.

## 14. Missing backend capabilities
Scan/image upload, graph writes, diagnostics/grading, tutor/micro-session persistence, PDF export and guest/account merge lack approved public endpoints. No local database substitutes were introduced. Avatar selections remain local. Analytics supplies streak totals, not a per-day calendar or detailed concept due cards. Existing UI illustrations are not evidence that these capabilities work remotely.

## 15. Risks and verification limits
Strict parsing intentionally rejects old numeric, missing, offset or non-millisecond responses; the supplied contract requires canonical UTC strings. Backend ORM/schema is not available for independent verification. Live authenticated resource mutation, OTP delivery, minSdk 24 device execution and full manual visual regression remain unverified. Three unrelated UI instrumentation failures remain visible; no tests were removed or disabled to hide them.

## 16. Representative code
Before:
    public final long createdAt;
    json.optLong("created_at", 0L);
    review.optLong("next_review_at", flashcard.nextReviewAt);

After:
    @NonNull public final Instant createdAt;
    JsonHelper.requiredTimestamp(json, "created_at");
    JsonHelper.requiredTimestamp(review, "next_review_at");
    JsonHelper.nullableTimestamp(json, "last_reviewed_at");

Display:
    DateTimeUtils.formatDateTime(value, ZoneId.systemDefault(), displayLocale);

## 17. Compatibility references
- [Android core-library desugaring](https://developer.android.com/studio/write/java8-support): enable supported Java Time APIs while retaining minSdk; desugar_jdk_libs 2.0.3 is compatible with AGP 7.4+ and the current AGP 9.3.3.
- [Gradle daemon JVM selection](https://docs.gradle.org/current/userguide/gradle_daemon.html): daemon JVM criteria can override ordinary JAVA_HOME selection; this task used the matching full Android Studio JDK 25.

## 18. Complete file inventory
- Modified: AGENTS.md
- Created: README.md
- Modified: app/build.gradle.kts
- Modified: app/src/androidTest/java/com/example/ltud/core/security/AuthSessionPairInstrumentedTest.java
- Created: app/src/androidTest/java/com/example/ltud/data/ApiTimestampInstrumentedTest.java
- Created: app/src/androidTest/java/com/example/ltud/data/BackendDtoAndProfileCacheInstrumentedTest.java
- Deleted: app/src/androidTest/java/com/example/ltud/data/BackendDtoAndSyncInstrumentedTest.java
- Modified: app/src/androidTest/java/com/example/ltud/data/repository/AuthRepositoryInstrumentedTest.java
- Modified: app/src/main/java/com/example/ltud/core/security/AuthSessionStore.java
- Created: app/src/main/java/com/example/ltud/core/utils/DateTimeUtils.java
- Modified: app/src/main/java/com/example/ltud/data/remote/dto/FlashcardDto.java
- Modified: app/src/main/java/com/example/ltud/data/remote/dto/GlobalSearchResultDto.java
- Modified: app/src/main/java/com/example/ltud/data/remote/dto/JsonHelper.java
- Modified: app/src/main/java/com/example/ltud/data/remote/dto/SubjectDto.java
- Modified: app/src/main/java/com/example/ltud/data/remote/dto/UserProfileDto.java
- Modified: app/src/main/java/com/example/ltud/data/repository/AuthRepository.java
- Modified: app/src/main/java/com/example/ltud/data/repository/FlashcardRepository.java
- Modified: app/src/main/java/com/example/ltud/data/repository/SubjectRepository.java
- Modified: app/src/main/java/com/example/ltud/feature/profile/ProfileActivity.java
- Modified: app/src/main/java/com/example/ltud/feature/review/ReviewAnalyticsFragment.java
- Modified: app/src/main/res/values-en/strings.xml
- Modified: app/src/main/res/values/strings.xml
- Created: app/src/test/java/com/example/ltud/core/utils/DateTimeUtilsTest.java
- Modified: app/src/test/java/com/example/ltud/feature/subjects/RemoteSubjectsFilterTest.java
- Modified: docs/database/concept_edges.md
- Modified: docs/database/concept_nodes.md
- Modified: docs/database/diagnostic_questions.md
- Modified: docs/database/document_scans.md
- Modified: docs/database/quiz_attempts.md
- Modified: docs/database/study_sessions.md
- Modified: docs/database/subjects.md
- Modified: docs/database/users.md
- Modified: docs/patterns/API_CLIENT_PATTERN.md
- Modified: docs/patterns/API_INTEGRATION_PATTERN.md
- Modified: docs/patterns/CRUD_FEATURE_PATTERN.md
- Deleted: docs/patterns/DAO_PATTERN.md
- Deleted: docs/patterns/DATABASE_MIGRATION_PATTERN.md
- Modified: docs/patterns/FEATURE_PATTERN.md
- Modified: docs/patterns/MODEL_PATTERN.md
- Modified: docs/patterns/REPOSITORY_PATTERN.md
- Modified: docs/patterns/VIEWMODEL_PATTERN.md
- Modified: docs/project/COMPONENT_CATALOG.md
- Modified: docs/project/DATABASE_CONTRACT.md
- Modified: docs/project/DECISIONS.md
- Modified: docs/project/FEATURES.md
- Modified: docs/project/OVERVIEW.md
- Modified: docs/project/SOURCES.md
- Modified: docs/project/STATUS.md
- Created: docs/project/TIMESTAMP_MIGRATION_REPORT.md
- Modified: docs/rules/ARCHITECTURE.md
- Modified: docs/rules/CODING_STYLE.md
- Modified: docs/rules/DATA.md
- Modified: docs/rules/GRAPH_AND_LEARNING.md
- Modified: docs/rules/SECURITY.md
- Modified: docs/rules/SOLID.md
- Modified: docs/rules/TESTING.md
- Modified: gradle/libs.versions.toml

BackendDtoAndSyncInstrumentedTest was renamed to BackendDtoAndProfileCacheInstrumentedTest; its relevant assertions were preserved and expanded. The pre-existing API_CONTRACT.md working-tree diff belongs to the user and is excluded from this inventory.
