# Coding style — Java 11 / XML

Preserve existing conventions; avoid mass renaming.

## Java
- Classes/interfaces: PascalCase; methods/variables: camelCase; constants: UPPER_SNAKE_CASE; packages: lowercase.
- Use responsibility-specific suffixes: Activity, Fragment, Adapter, Helper, Manager, Repository, Service, BottomSheet.
- View fields/IDs follow existing conventions: `btnLogin`, `tvTitle`, `edtEmail`, `ivAvatar`, `ibSearch`, `layoutDots`, `rootWelcome`, `lvGaps`, `gvSubjects`, `rvDocuments`, `viewPagerWelcome`.
- POJOs use private fields, explicit constructors, necessary getters/setters, `long` for numeric IDs, String for user IDs, java.time.Instant for absolute timestamps and null for nullable timestamps. Compare strings with equals, not ==.
- Prefer immutable POJOs with validated constructors, defensive collection copies, and stable identity where DiffUtil needs it. Implement `equals`/`hashCode` if content comparison relies on them. Do not create a common BaseModel solely for inheritance. Separate transport DTOs and domain models when a real API needs them.
- Separate methods by responsibility; prefer descriptive names, early returns, and centralized validation. Comments explain why, not what.
- Keep Activity `onCreate` readable as an ordered sequence: perform required lifecycle/setup calls, then call focused methods such as `initViews()`, `setupData()`/`loadData()`, `setupListeners()`, and `render...()` where applicable. Put view binding, listeners, and rendering in their respective methods; preserve initialization order and avoid empty or one-line wrappers that add no clarity.
- New Activities/Fragments use ViewBinding and the matching base lifecycle when suitable. Existing `findViewById` screens are valid legacy code; do not mass migrate. Base hooks with default no-op implementations need no empty overrides.
- Avoid magic numbers/strings for contracts, enums, intents/preferences, and states. Keep `KEY_*`, `EXTRA_*` with their owner or `util/Constants.java` according to existing code; wire field names belong in the data boundary.
- No public mutable global state, static Activity references, empty catch blocks, or ignored nulls/errors. Do not introduce frameworks/abstractions merely to save a few lines.
- Use explicit imports, four-space indentation, and avoid formatting unrelated files. Split large classes by responsibility; there is no hard line limit for Java source.

## XML
- File/resource names use snake_case: activity_, fragment_, item_, component_, dialog_, bottom_sheet_, ic_, bg_, btn_, selector_. IDs use existing camelCase convention.
- Name string resources by feature and purpose (`auth_login_button`, `subject_empty_state`), including text used only once; styles/tokens follow DESIGN_SYSTEM. Reference resources from XML and Java instead of embedding user-visible text.
- Keep layouts readable and avoid duplicate blocks; declare width/height, complete constraints, and matching XML/Java IDs.
- Keep `values/dimens.xml` for dimensions reused across multiple screens or shared components. Write screen- or section-specific dimensions directly in the owning layout/drawable XML rather than making one-use dimension resources.
- Do not hardcode device paths, secrets, or colors. Keep all user-visible text and accessibility descriptions in `strings.xml`; use string arrays for related fixed text, formatted strings for variable values, and plurals for quantities. Internal keys, protocol values, and non-UI constants remain in code. No business logic in Views.

## Review
- Read similar files before creating new ones; check dead code, duplication, nulls, exceptions, lifecycle, and account data.
- Evaluate class responsibilities, interface boundaries, and dependency direction against `docs/rules/SOLID.md` without overengineering.
- Prefer simple code without unnecessary boilerplate. Add regression tests for bug fixes when feasible.
