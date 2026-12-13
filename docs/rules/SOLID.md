# SOLID principles — Java 11 / Android

Apply these principles pragmatically alongside `docs/rules/ARCHITECTURE.md` and `docs/rules/CODING_STYLE.md` on the LearnGraph AI stack (Java 11, XML Views, Material 3, `SharedPreferences`, Internal Storage, and plain Java repositories/clients without Kotlin, Compose, Room, or DI frameworks).

## 1. The five SOLID principles

### S — Single Responsibility Principle (SRP)
- Each class, method, and module should have one clear responsibility and one primary reason to change.
- Keep layer boundaries strict (`ARCHITECTURE.md`): Activities, Fragments, custom Views, and Adapters render UI and forward user events; `domain`/helpers hold pure logic; `data/remote`, and `data/repository` own persistence, transport, and coordination.
- **Project example:** `AuthFormValidator` (`feature/auth`) isolates email/password validation from `LoginActivity` and `RegisterActivity`; `GraphLayoutEngine` (`core/components`) isolates 2D layout math from `KnowledgeGraph2DView` rendering; `ProfileAvatarStorage` (`feature/profile`) isolates internal-storage image downscaling from profile screens.
- **Avoid:** God Activities/Fragments that mix ViewBinding, SQL queries, JSON parsing, validation, and navigation in one class, or oversized methods that mix business rules with UI state toggling.

### O — Open/Closed Principle (OCP)
- Software entities should be open for extension and closed for modification. Prefer extending behavior through stable hooks, composition, or focused strategies rather than editing proven shared code for every new case.
- **Project example:** Screens extend `BaseActivity<VB>`, `BaseFragment<VB>`, or `BaseAdapter<T, VB>` (`core/base`) and override only needed hooks (`createBinding`, `initViews`, `bind`) without modifying the base classes. `AppHeaderView.AvatarBinder` and `TutorDataSource` allow swapping avatar binding or data sources (`LocalSampleTutorDataSource` vs. a future remote repository) without rewriting host Views or Activities.
- **Avoid:** Repeatedly adding feature-specific `if/else` or `switch` branches inside shared `core/` helpers (`SystemBarInsets`, `FormValidator`, `AppHeaderView`), or introducing speculative plugin hierarchies before a second concrete variant exists.

### L — Liskov Substitution Principle (LSP)
- Subtypes must be substitutable for their base types or interfaces without violating contracts, invariants, nullability guarantees, or caller expectations.
- **Project example:** Subclasses of `BaseActivity<VB>` and `BaseFragment<VB>` must return a non-null binding from `createBinding`, respect ViewBinding lifecycle (`releaseViews()` before binding is cleared in `onDestroyView`), and never throw `UnsupportedOperationException` on inherited hooks. When a screen's behavior does not fit a base contract—such as multi-view-type `AiTutorChatAdapter` extending `ListAdapter` directly instead of single-view-type `BaseAdapter`—use the fitting AndroidX base directly rather than breaking `BaseAdapter`'s contract.
- **Avoid:** Subclasses that silently ignore required callbacks, mutate input snapshots unexpectedly, or break thread/error expectations of an interface such as `TutorDataSource`.

### I — Interface Segregation Principle (ISP)
- Keep interfaces small, cohesive, and client-focused. Clients must not be forced to depend on methods or callbacks they do not use.
- **Project example:** `OnItemClickListener<T>` (`core/callback`) exposes one `onItemClick(item)` method; `AppHeaderView` offers separate optional listeners (`setOnBackClickListener`, `setOnPillClickListener`, `setOnActionClickListener`, `setOnAvatarClickListener`) and a focused `AvatarBinder`; `AiTutorChatAdapter.Listener` models only tutor chat actions; the existing subject, flashcard and analytics repositories separate resource operations.
- **Avoid:** Fat listener interfaces requiring empty stub methods in unrelated screens, or giant `AppManager`/`Repository` interfaces combining auth, subjects, scanner, and analytics.

### D — Dependency Inversion Principle (DIP)
- High-level policy and UI modules should depend on abstractions rather than concrete low-level implementations. Inject dependencies from callers or factories instead of hardcoding concrete storage or transport details inside UI or business logic.
- **Project example:** `AiTutorChatActivity` and `MicroSessionActivity` program against `TutorDataSource` and `TutorDataSource.Callback<T>` rather than embedding sample data loading or HTTP logic inside the Activity. Future repositories (`REPOSITORY_PATTERN.md`) should receive the shared `ApiClient`, and shared executors via constructor/factory injection rather than creating them inside UI classes or per request.
- **Project constraint:** Achieve DIP with plain Java constructors, interfaces, and factory helpers—do **not** introduce Hilt, Dagger, or other DI frameworks without explicit approval.

## 2. Practical coding requirements
- Evaluate SOLID when designing new classes, functions, modules, repositories, custom views, and shared components.
- Evaluate affected code against SOLID when modifying or refactoring existing files.
- **Prefer composition over unnecessary inheritance:** Compose helpers (`SystemBarInsets`, `AuthFormValidator`, `BottomNavHelper`, `ProfileAvatarStorage`) or strategy callbacks (`AppHeaderView.AvatarBinder`) rather than creating deep inheritance chains or a `BaseModel`.
- **Use dependency injection where appropriate:** Pass dependencies (`Context` at `Application` scope for storage helpers, `ApiClient`, shared executors, data sources) via constructors or factories when boundaries cross layers or need test doubles.
- **Keep layers cleanly separated:** Do not place SQL, file I/O, networking, or graph algorithms inside Activities, Fragments, Views, or Adapters (`AGENTS.md`, `ARCHITECTURE.md`).
- **Avoid bloat and tight coupling:** Reject god classes, god objects, oversized functions, static mutable global state, and direct cross-feature coupling.
- **Avoid overengineering:** Do not add interfaces, wrapper layers, abstract factories, or design patterns when a single concrete class or helper suffices (for example, a feature-only validator or a one-consumer `AppPreferences` class does not need a speculative interface).
- **Preserve contracts:** Keep existing behavior, XML IDs, `Intent` extras, preference keys, public API contracts intact unless a change is explicitly required.

## 3. Enforcement guidelines

### Before implementing a change
- Identify each responsibility involved and place it in the proper package (`feature/*`, `core/*`, `domain`, `data/*`).
- Check whether an existing helper/base/interface already fits (`docs/project/COMPONENT_CATALOG.md`) and whether a new abstraction actually has multiple implementations, a layer boundary, or a testability need.

### During code review or refactoring
1. **Identify the violation:** Name the specific SOLID principle violated and the concrete class/method boundary involved.
2. **Explain the problem:** State the real maintainability, coupling, testability, or contract risk (not theoretical purity).
3. **Propose the simplest maintainable fix:** Prefer extracting a focused helper, narrowing an interface, or injecting a boundary dependency over adding layers.
4. **Refactor only for meaningful benefit:** Do not rewrite working legacy code (`findViewById` screens, stable helpers) unless touching it for a task where simplification clearly improves clarity or testability.
5. **Verify compatibility:** Confirm the refactoring adds no unnecessary complexity and preserves existing behavior and contracts.

### Engineering judgment
- Never apply SOLID mechanically to trivial POJOs, short single-purpose methods, or one-screen glue code. Prioritize readability, testability, and the simplest design that cleanly isolates real change drivers.
