# Remote business data and client storage

Read DATABASE_CONTRACT.md and API_CONTRACT.md before changing persistence or DTOs.

## Business resources
- Reuse data/repository and AuthRepository.executeAuthorized / ApiClient.
- PostgreSQL belongs exclusively to the backend. No SQLite, Room, local schemas, DAOs, SQL queries, JDBC connections or offline database synchronization.
- Send only documented writable fields. Server timestamps, due selection, SM-2 scheduling, analytics and UTC streaks are authoritative.
- Parse timestamps to Instant through JsonHelper and DateTimeUtils. Reject missing/malformed required fields; preserve explicit nullable values.
- Offline/transport/parse failures remain failures. Do not substitute local/sample business resources as successful API data.
- Keep UI illustrations separate from server data; scan/graph/tutor persistence needs approved endpoints.

## Preferences/session
- Preserve AppPreferences file/key compatibility, including learngraph_entry/guest_selected and onboarding completion.
- Preferences hold settings, explicit guest state and non-authoritative account-scoped display metadata.
- Never store passwords or plaintext tokens. Reuse AuthSessionStore encryption and atomic token-pair rotation.
- Distinguish explicit guest, unauthenticated and authenticated states. Guest identity does not prove ownership.
- Logout clears the relevant session/account cache, preserving onboarding/settings and user files.
- Use apply for ordinary settings; synchronous confirmation stays off main and checks the result.

## Files
- Reuse ProfileAvatarStorage for staging, resizing and async binding; never process images on main.
- Keep needed temporary/selected images. Use private directories and FileProvider/SAF URIs, no hardcoded paths.
- Validate MIME, size, URI access and storage errors. Android-local paths are not backend URLs.
- Cache cleanup must preserve durable user files. Do not claim upload/sync without a contracted successful server operation.
