# Implemented component catalog

This catalog reflects the checked-out app after the 27 November 2026 architecture refactor. Read the source before reusing a component. No database helper, DAO, repository, ViewModel, Fragment, adapter, or generic base class is implemented yet.

| Component | Source | Responsibility and current consumer | API / use | Dependencies and limits |
|---|---|---|---|---|
| `AppPreferences` | `app/src/main/java/com/example/ltud/core/preferences/AppPreferences.java` | Persists the explicit guest choice; used by `WelcomeActivity` | `new AppPreferences(context).isGuestSelected()` and `selectGuest()` | Android `SharedPreferences`; retains existing `learngraph_entry/guest_selected` data. Does not represent authenticated sessions or the planned `learngraph_prefs` settings. |
| `SystemBarInsets` | `app/src/main/java/com/example/ltud/core/ui/SystemBarInsets.java` | Adds system bar insets to the initial XML padding; used by `WelcomeActivity` and `MainActivity` | `SystemBarInsets.applyToPadding(rootView)` after `setContentView` | AndroidX Core `ViewCompat`; intended for root views that need system-bar padding. Call once per view; does not handle custom IME inset policies. |
| `FormValidator` | `app/src/main/java/com/example/ltud/core/ui/FormValidator.java` | Trims input text and validates required `TextInputLayout` fields with error messages; used by `CreateFlashcardFragment` | `FormValidator.validateRequired(layout, editText, errorResId)`, `FormValidator.validateRequired(layout, errorResId)`, `FormValidator.getTrimmedText(editText)` | Covers blank/required checks for Material `TextInputLayout`; does not validate email, password strength, or custom format rules. |
| `KnowledgeOrbView` | `app/src/main/java/com/example/ltud/feature/welcome/KnowledgeOrbView.java` | Draws the animated and draggable welcome illustration; used in `activity_welcome.xml` | XML tag with the full class name | Feature-specific Canvas view, not a general graph viewer; animation is cancelled on detach. |
| Welcome feature row | `app/src/main/res/layout/item_welcome_feature.xml` | Displays one title, description, and symbol in the welcome flow; inflated by `WelcomeActivity` | Set `tvFeatureIcon`, `tvFeatureTitle`, `tvFeatureDescription` after inflation | Feature-specific; does not provide a generic card API. |
| `Theme.LTUD` | `app/src/main/res/values/themes.xml`, `app/src/main/res/values-night/themes.xml` | Material 3 DayNight theme used by the application | `@style/Theme.LTUD` in Manifest | Reuse theme attributes and `values/colors.xml` tokens; onboarding palette is current visual baseline. |
| `component_lg_top_bar` | `app/src/main/res/layout/component_lg_top_bar.xml` | Shared 64dp top app bar used by `SubjectsFragment`, `ReviewAnalyticsFragment`, `CreateFlashcardFragment`, and `SpacedRepetitionFragment` | `<include android:id="@+id/topBar" layout="@layout/component_lg_top_bar" />`; set `tvTopBarTitle` | Expects host Fragment/Activity to bind `btnTopBarSearch` and `btnTopBarAvatar`. |
| `KnowledgeGraphCanvasView` | `app/src/main/java/com/example/ltud/feature/graph/KnowledgeGraphCanvasView.java` | Interactive 2D topological graph canvas with pan, pinch-zoom, recenter, status filter, and node tap selection; used in `fragment_knowledge_graph.xml` | XML tag with full class name; `setGraphData(GraphData)`, `setGraphData(List<GraphNode>, List<GraphEdge>)`, `zoomIn()`, `zoomOut()`, `recenter()`, `setStatusFilter()`, `setOnNodeSelectedListener()` | Feature-specific UI canvas accepting `GraphData` (`GraphNode` + `GraphEdge` by node ID); currently fed by `MockKnowledgeGraphData` from `KnowledgeGraphFragment`, not yet backed by SQLite `GraphDao` or backend API. |

## Existing screen owners

- `feature/welcome/WelcomeActivity.java` owns three-step navigation, dots, guest entry, and `EXTRA_FORCE_SHOW` replay. Its step content is feature-specific.
- `feature/home/MainActivity.java` owns the 4-tab `BottomNavigationView` host (`HomeFragment`, `SubjectsFragment`, `ReviewAnalyticsFragment`, `ProfilePlaceholderFragment`) and navigation helpers to `KnowledgeGraphFragment`, `CreateFlashcardFragment`, and `SpacedRepetitionFragment`.
- `feature/subjects/SubjectsFragment.java` owns the subject library UI, search/sort filtering, and quick detail tabs (`item_subject_card.xml`, `item_subject_slide.xml`).
- `feature/graph/KnowledgeGraphFragment.java` owns the 2D knowledge graph screen and selected node context card.
- `feature/review/ReviewAnalyticsFragment.java`, `CreateFlashcardFragment.java`, and `SpacedRepetitionFragment.java` own the review analytics, flashcard creation form, and SM-2 queue/reminder UI screens.

## Before adding a component

Search the catalog and actual source, then decide whether reuse, configuration, or a small extraction serves the current feature. Keep one-use views with their screen and put their text in feature-named string resources. Add a catalog row only after an implementation has a consumer and has been checked.
