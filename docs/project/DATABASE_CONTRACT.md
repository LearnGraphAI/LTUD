# Business data and storage boundary

PostgreSQL is the only authoritative application database, hosted and managed by Flask. Android accesses business resources through REST under /api/v1, never through direct PostgreSQL connections, credentials, JDBC, SQLite, Room, local DAOs or Android-side schema migrations.

## Authority
- API_CONTRACT.md is the supplied authoritative public contract. Preserve its endpoint definitions.
- The user confirmed backend migration to TIMESTAMPTZ on 12 December 2026.
- Backend ORM/schema/migration source is not in this Android checkout. Table notes under docs/database retain reference relationships only; they are not evidence of deployed constraints, indexes or migration revisions.
- The planned Android schema was never implemented and is retired. Do not create it or delete installed databases. Recovery/import of existing user data needs a separate approved plan.

## Datetime
| Boundary | Representation |
|---|---|
| PostgreSQL absolute timestamps | TIMESTAMPTZ |
| Backend SQLAlchemy / Python | DateTime(timezone=True) / timezone-aware UTC datetime (user-provided architecture) |
| API absolute timestamps | ISO 8601 UTC, exactly three fractional digits and Z |
| Android DTO/domain timestamps | java.time.Instant |
| Nullable timestamps | JSON null / Java null |
| Display | DateTimeUtils with explicit ZoneId and locale; device zone at display time |
| TTL, duration, intervals, counters | Numeric with explicit units |
| JWT iat, exp, nbf | Numeric epoch seconds |

Use JsonHelper.requiredTimestamp / nullableTimestamp at the JSON boundary and DateTimeUtils for parsing/serialization. A missing nullable response field is malformed; only explicit JSON null is accepted. No numeric fallback, dual API format, fabricated current time, zero sentinel or undocumented timestamp request fields.

## Implemented resources
UserProfileDto, SubjectDto, FlashcardDto, GlobalSearchResultDto.DocumentHit and FlashcardRepository.ReviewOutcome carry contracted Instant fields. Scheduling and analytics are backend-owned: use /reviews/due, returned flashcard/review objects and /analytics/overview. Server streaks use UTC calendar days.

## Flashcard identity and progress
- Use the server card ID for edits, review events and list identity. One node may have many cards. Manual creation can take the total beyond the automatic limit of five per newly inserted node.
- Keep generation jobs, per-node slots, SM-2 schedules and review events on Flask. Job counters describe the original generation result even after deletion or relinking. Refresh the card list for current contents.
- Review events carry reviewed_at and next_review_at as Instants. The reminder time and IANA timezone define a local preference. UTC analytics and the local review calendar have separate day boundaries.

## Legitimate client storage
- AppPreferences retains onboarding completion, the local reminder toggle, settings and account-scoped profile display cache. The cache is not an authoritative business database.
- AuthSessionStore retains Keystore AES-GCM encrypted token pairs and metadata. In-memory expiration is Instant; encrypted numeric milliseconds remain solely at the installed storage boundary for compatibility.
- AuthFlowState keeps challenge/reset secrets only in process memory; countdowns use elapsedRealtime.
- ProfileAvatarStorage retains local avatar and staging/cache files. Local avatar selection is not a server upload.
- Keep selected scan files until upload succeeds. Reopen saved previews by subject and scan ID through Flask.
