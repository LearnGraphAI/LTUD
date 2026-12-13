# API integration implementation sequence

1. Read API_CONTRACT.md, API_CLIENT_PATTERN.md, REPOSITORY_PATTERN.md and SECURITY.md.
2. Inspect data/remote/ApiConfig, ApiClient, ApiResponse, DTOs and existing repositories.
3. Confirm route, method, public/access/refresh authentication, request fields, envelope and codes. Missing endpoints are blockers; never invent them.
4. Extend the existing HttpURLConnection/org.json stack. No parallel client, serializer, base response or networking dependency.
5. Parse snake_case timestamps through JsonHelper/DateTimeUtils into Instant, including nested auth user/review objects, lists and search documents.
6. Missing/invalid timestamps fail; only contracted explicit null stays null. Serialization uses three fractional digits and Z. No timestamp request parameters exist.
7. Repositories execute off main and deliver typed results on main. Guard account changes, duplicate submissions and stale responses.
8. Preserve single-flight refresh and numeric TTL seconds. Never recalculate server review schedules or UTC streaks.
9. Test success/error fixtures, nullability, legacy numeric rejection, pagination and authentication. Report live verification separately.
