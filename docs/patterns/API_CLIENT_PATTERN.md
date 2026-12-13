# Backend API client pattern

## Apply this pattern

Use for adding or changing Android code that calls the current Backend. Read `API_CONTRACT.md`, `ARCHITECTURE.md`, `SECURITY.md`, and `REPOSITORY_PATTERN.md`, then inspect the actual app dependencies and source. `API_CONTRACT.md` records confirmed endpoint and payload facts. The documented API is user-provided; do not assume an external Backend repository.

The auth implementation uses a shared Android `HttpURLConnection`/`org.json` client without a Gradle dependency. Reuse it where suitable; do not add another stack solely because examples mention Retrofit/OkHttp/Gson/Moshi.

## Package responsibilities

- `data/remote/ApiConfig`: one source for the environment's base URL. Emulator development uses `http://10.0.2.2:5000/api/v1`; a physical device uses the Backend computer's reachable IP. Configure/select the value centrally (for example, through the existing build configuration or one local environment override). Do not put hosts in feature code, repositories, or each endpoint. Endpoint paths remain relative to this base and must not repeat `/api/v1`.
- `data/remote/ApiClient`: owns/reuses one configured HTTP client and JSON serializer, finite timeouts where supported, common envelope parsing, and endpoint service creation. Do not create one client, interceptor, or serializer per screen or request.
- `data/remote/*Api` (or equivalent service interfaces): declares only contract-backed relative paths, methods, query values, headers, and DTOs. The current auth routes are contracted; do not add speculative AI or other routes.
- `data/remote/dto`: transport-only request/response types, separate from UI models. Define one reusable `ApiResponse<T>` for the six envelope fields, plus nullable `ApiMeta`/`PaginationMeta` types for documented metadata; keep `errors` flexible until its schema is specified. Keep wire names exact (`snake_case`) using explicit serializer field mappings when Java names are camelCase.
- `data/repository`: owns async use-case calls, maps transport DTOs to UI/domain results, handles remote failures, and returns typed success/failure results. Activities, Fragments, adapters, and custom Views call repositories; they never call the HTTP client.

Add these classes only when a requested feature consumes them. Keep the client and serializer shared; do not introduce empty service classes, a DI framework, or duplicate networking stacks.

## Implement in dependency order

1. Confirm the endpoint, method, request fields, response fields, nullability, and status/code behavior in `API_CONTRACT.md`. If needed behavior is missing, record the gap and request an approved contract update instead of inferring it.
2. Configure the base URL once for the selected environment. Preserve `/api/v1` exactly once. The emulator URL is local development HTTP; do not silently use it as production. Do not commit a developer-specific device IP as the shared default.
3. Confirm `android.permission.INTERNET` in the Manifest when adding networking; it is a normal permission, not a runtime prompt. Follow `SECURITY.md` for narrowly scoped development HTTP policy.
4. Reuse or add one shared `ApiClient` around already-approved networking and serialization libraries. Keep JSON encoding/decoding out of UI and repositories. POST/PATCH request bodies in the current contract use `application/json`.
5. Define a generic response envelope with the six current keys: `success`, `code`, `message`, `data`, `errors`, and `meta`. Model `data` as `T` while allowing null. Keep `errors` capable of holding the contracted field-name to message-array JSON shape; do not assume an array/object schema the contract has not defined. Keep `meta` nullable and model only documented nested fields.
6. Define dedicated request/response DTOs for real endpoints. Use explicit wire-name mappings for snake_case. Every contracted absolute timestamp is java.time.Instant, parsed through JsonHelper/DateTimeUtils from ISO 8601 UTC strings with exactly three fractional digits and Z. Missing/malformed fields fail; explicit JSON null is accepted only for nullable timestamps. Do not coerce an identifier whose type/format is unspecified. Validate required fields and response nullability at the data boundary.
7. For PATCH, preserve three states when needed: omitted (leave unchanged), explicit null, and a concrete value. Use the documented nullable profile fields to clear optional values; required fields must remain valid. Include at least one allowed field and never serialize `id`, `auth_provider`, or `created_at` in user PATCH.
8. Run requests asynchronously on a shared network executor/client. Return results on main through the repository's async callback/state mechanism. Disable duplicate submits and discard stale responses at the caller. Never block the main thread.
9. Convert transport outcomes into typed results: successful parsed response; HTTP failure retaining status and parsed envelope/code when available; network/timeout failure; malformed/empty response failure. Require a successful HTTP result and `success=true`; treat an HTTP/application-envelope mismatch as failure. Do not treat a non-success HTTP body as success, lose HTTP status, or use `message` for branching. Map known status/code pairs per `API_CONTRACT.md`; unknown errors remain safe, actionable failures.
10. Retry only when the operation and contract make retry safe. Do not automatically retry POST/PATCH/DELETE: idempotency keys and duplicate-write semantics are unspecified. Any retry must be bounded and must not loop. Do not fabricate an offline success.
11. Return immutable domain results/errors from the repository. Map server DTOs explicitly; do not pass serializer objects, raw JSON, or HTTP responses to UI. Do not create local business persistence or fallback data; server scheduling and analytics are authoritative.

## Pagination and nullable data

- Send `page` and `limit` for the current user-list endpoint; enforce `limit` in 1–100. Defaults are page 1 and limit 20 as contracted.
- Read `meta.pagination` fields exactly as documented: `page`, `limit`, `total_items`, `total_pages`, `has_next`, `has_previous`. Use server continuation flags; do not calculate or invent metadata when absent.
- Treat `data`, `errors`, and `meta` as nullable. Preserve nullable user profile values; do not convert null to empty strings, zeroes, or `"null"`.
- Missing and explicitly null fields are not interchangeable, especially for PATCH. Preserve that distinction through DTO construction and JSON serialization.

## Verify the boundary

Use deterministic labeled JSON fixtures or a fake HTTP server; do not call a production/paid service in automated tests. Cover envelope success with object/array/null data, nullable fields, snake_case mapping, Instant timestamp parsing, legacy numeric rejection and canonical serialization, pagination, known status/code errors, malformed and empty bodies, HTTP errors without an envelope, timeout/offline behavior, base URL selection, content type, and no duplicate mutating requests. Verify repository callbacks/state are delivered on main and no UI class references the network client. Do not claim Backend connectivity from fixtures or a build.
