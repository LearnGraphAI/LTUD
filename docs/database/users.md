# Table: users

## Metadata

- Physical table: `public.users`
- Historical reference: `docker/init/001_schema.sql` (absent from this Android checkout; not verified against the deployed backend).
- ORM model: not supplied; inspect repository before implementation.
- Migration revision: not established.

## Purpose and invariants

Stores account profiles. The source DDL defaults auth_provider to GUEST (the source column table says LOCAL); use GUEST. No password hash or credential storage is specified. Never use a shared guest_local identity for multiple remote users.

## Reference columns and relationships (not deployed DDL)

PostgreSQL is backend-managed; Android uses REST only. The user-confirmed TIMESTAMPTZ migration is reflected in the reference types below. Actual ORM/schema, constraints, indexes and migrations require verification in backend source. This is not an Android schema or migration.

API timestamps use ISO 8601 UTC, three fractional digits and Z; Android uses Instant and preserves nulls. IDs, durations, counters and JWT epoch seconds remain numeric. Only API_CONTRACT.md defines public fields/endpoints.

```sql
CREATE TABLE users (
    id TEXT PRIMARY KEY,
    full_name TEXT NOT NULL,
    email TEXT UNIQUE,
    avatar_url TEXT,
    university TEXT,
    major TEXT,
    auth_provider TEXT NOT NULL DEFAULT 'GUEST',
    created_at TIMESTAMPTZ NOT NULL
);
```

## Outbound references

None.

## Inbound references

| Related table | Source column | Target column | Cardinality (source to target) | On delete | On update |
|---|---|---|---|---|---|
| [subjects](subjects.md) | `user_id` | `id` | N:1 | CASCADE | NO ACTION |

## Indexes

No additional explicit indexes in baseline. Primary and unique constraints create their own indexes.

## Agent instructions

- Read linked table specifications before changing relationships.
- Use Instant for contracted API timestamps; do not expose uncontracted columns. Preserve numeric IDs/durations and verify backend constraints.
- Schema changes belong in the backend repository; no Android SQL or migrations.
