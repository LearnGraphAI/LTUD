# Remote CRUD feature pattern

Read FEATURES.md, API_CONTRACT.md, REPOSITORY_PATTERN.md, API_CLIENT_PATTERN.md, catalog and relevant UI patterns.

1. Inspect SubjectsFragment, SubjectFormDialog and SubjectRepository as the implemented CRUD flow.
2. Define operations from exact writable fields, ownership, response codes, deletion consequences and missing endpoint gaps.
3. Extend DTOs with Instant timestamps and shared parsers; no local entities, DAOs or schema migrations.
4. Add repository operations through shared async/auth infrastructure; mutations succeed only after valid server responses.
5. UI validates, prevents duplicate submissions, confirms deletion, and handles loading/empty/error/retry. Preserve input on failure; offline writes do not succeed.
6. Reuse base Activities/Fragments and suitable BaseAdapter lists. Presentation binds/navigates; business persistence uses REST.
7. Refresh server lists/metrics after mutations; ignore stale lifecycle/account responses.
8. Test codes, timestamp mapping, invalid/foreign IDs, nulls, transport failures and account isolation. Device checks cover rotation and light/dark.
9. Record only verified functionality in STATUS/catalog; never substitute sample rows for saved records.
