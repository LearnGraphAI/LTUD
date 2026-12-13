# Repository implementation pattern

Inspect AuthRepository, ProfileRepository, SubjectRepository, FlashcardRepository and AnalyticsRepository before adding code.

1. Read API_CONTRACT.md for paths, methods, ownership, fields, status/code pairs and nullability.
2. Reuse AuthRepository.executeAuthorized for protected calls; it owns executor, main callbacks, session guard and single-flight refresh. Public auth uses the same ApiClient.
3. Inject the existing client/repository for tests; no clients or thread pools per click.
4. Build documented request bodies and immutable DTO/results. Do not send server timestamps.
5. Parse required/nullable timestamps through JsonHelper to Instant. JSONException becomes MALFORMED_RESPONSE; never fabricate fallback dates.
6. Preserve transport, HTTP/application and parse failures, HTTP codes, field errors and Retry-After seconds. Do not load sample/local resources as fallback success.
7. Use /reviews/due and returned flashcard/review values. Scheduling/analytics belong to the server.
8. UI ignores callbacks after lifecycle/account changes and handles loading, empty, error and retry. Adapters bind only.
9. Test exact success codes (201 CREATED for subjects/flashcards), nested payloads, pagination, null/missing timestamps, refresh and offline failure with labeled fixtures.
10. Update STATUS with observed evidence. Fake transport tests do not establish live backend behavior.

There is no local business database, DAO, transaction or synchronization layer. Preferences and file staging remain legitimate client storage.
