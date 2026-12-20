# Figma & Material 3 Design Rules

## Scope and precedence
- **Applies to:** Any task that creates, edits, reviews, or extends UI/UX screens or components in Figma for **LearnGraph AI**.
- **Does not override local code rules:** Android XML/Java implementation follows `docs/rules/DESIGN_SYSTEM.md` and `docs/rules/COMPONENTS.md`. Do not require Figma access for offline Android-only tasks (`docs/project/OVERVIEW.md`).
- **Required skill prerequisites:** Before calling `use_figma`, load `figma-use` (and `figma-generate-design` for screens or `figma-generate-library` for reusable components/tokens). When `create_session` is available, start a session with `fileKey` and reuse `sessionId` across calls.

## Official Figma target
| Item | Value |
|---|---|
| File Name | `LearnGraph-AI-App-UI-UX` |
| File Key | `npND9pJ69j6Gvo5QNbQS58` |
| URL | `https://www.figma.com/design/npND9pJ69j6Gvo5QNbQS58/LearnGraph-AI-App-UI-UX` |
| Reference Pages | `🎨 Color System (Template)`, `🧩 Material 3 UI Kit (LearnGraph)` |

- Never create a new Figma file for LearnGraph AI UI work unless the user explicitly asks for a separate file.

## Mandatory workflow
1. **Inspect before mutating:** Read `🎨 Color System (Template)` and `🧩 Material 3 UI Kit (LearnGraph)` (via `get_metadata` / `get_variable_defs`) to collect existing local styles, variables, and screen conventions.
2. **Discover library components:** Query **`Material 3 Design Kit`** via `search_design_system` (filtering with `includeLibraryKeys` for Material 3 Design Kit) before building any UI element.
3. **Assemble with instances and tokens:** Build screens from imported Material 3 component instances and bind `Semantic Colors` / project Paint Styles instead of raw hex fills.
4. **Verify visually:** Run `get_screenshot` after completing or updating a screen; check Auto Layout alignment, text wrapping/truncation (including Vietnamese diacritics), contrast, and remove any temporary discovery nodes.

## Component reuse rules
- **Always import first:** Reuse existing components from `Material 3 Design Kit` or `🧩 Material 3 UI Kit (LearnGraph)` before creating custom components.
- **Prohibited manual primitives:** Do NOT draw raw frames, rectangles, or ellipses to fake standard UI controls—specifically buttons, top/bottom app bars, text fields, checkboxes, switches, progress indicators, or letter-circle avatars.
- **Fallback rule:** If a required Material 3 component import fails, try the next matching library variant; only build a custom frame for genuinely domain-specific visuals (e.g., knowledge graph canvas, 3D orb) and document the fallback.

| UI Role | Required Material 3 Component | LearnGraph AI Usage |
|---|---|---|
| Primary CTA | `Button` | Main submit/confirm actions |
| Secondary / Tonal Action | `Button - tonal` | Secondary actions (e.g., *Bỏ qua*, *Chọn ảnh*) |
| Low-emphasis Action | `Button - text` | Back/cancel actions (e.g., *Quay lại*) |
| Floating Action | `Extended FAB` | Primary creation/capture (e.g., *Quét Slide*, *Thêm môn học*) |
| Top Navigation | `App bar` | Screen headers and contextual actions |
| Bottom Navigation | `Navigation Bar: Vertical items` | `Nav items=4`: *Trang chủ*, *Môn học*, *Ôn tập*, *Hồ sơ* |
| Inputs & Controls | `Text field` (`Outlined` / `Filled`), `Checkboxes`, `Switch` | Forms, settings, toggles |
| Chips | `Assistive chip`, `Filter chip` | Quick filters, tags, AI suggestions |
| List & Progress | `List item/List Item: -2 Density (baseline)`, `Linear-determinate progress indicator`, `Circular-determinate progress indicator` | Dense lists, mastery/loading progress |
| Avatars | `3D Avatars / 26`, `Generic avatar` | `26` for student profile (replaces plain `NT` circles); `Generic avatar` for monogram fallback |

## Color tokens and Paint Styles
Apply the project's `Semantic Colors` / Paint Styles when customizing Material 3 instances. Do not leave unstyled default purple/gray Material placeholders or arbitrary hex values on themed surfaces.

| Group | Token Name | Hex | Notes |
|---|---|---|---|
| Brand & Accent | `brand/primary` | `#4338CA` | Matches `welcome_primary` in `colors.xml` |
| Brand & Accent | `brand/primary-dark` | `#2A14B4` | High-emphasis dark indigo accent |
| Brand & Accent | `brand/accent-lavender` | `#E3DFFF` | Soft brand highlight |
| Brand & Accent | `bg/pill-mint` | `#6FFBBE` | Matches `welcome_mint` in `colors.xml` |
| Brand & Accent | `bg/pill-amber` | `#FFDDB8` | Warm highlight badge/pill |
| Background & Surface | `bg/canvas` | `#F8F9FF` | Matches `welcome_surface` in `colors.xml` |
| Background & Surface | `bg/surface` | `#FFFFFF` | Matches `white` / `welcome_on_primary` |
| Background & Surface | `bg/surface-subtle` | `#EFF4FF` | Matches `welcome_card` in `colors.xml` |
| Background & Surface | `bg/pill-info` | `#DCE9FF` | Info badge/pill background |
| Text & Border | `text/primary` | `#0B1C30` | Matches `welcome_text` in `colors.xml` |
| Text & Border | `text/secondary` | `#464554` | Body/supporting text |
| Text & Border | `text/muted` | `#777586` | Matches `welcome_muted` in `colors.xml` |
| Text & Border | `border/subtle` | `#C7C4D7` | Dividers and hairline strokes |
| Knowledge Graph Heatmap | `heatmap/mastered` | `#10B981` | Mastered concept node |
| Knowledge Graph Heatmap | `heatmap/fragile` | `#F59E0B` | Fragile concept node |
| Knowledge Graph Heatmap | `heatmap/gap` | `#EF4444` | Knowledge gap node |
| Knowledge Graph Heatmap | `heatmap/unexplored` | `#94A3B8` | Unexplored concept node |

- **Android sync note:** `app/src/main/res/values/colors.xml` currently defines `welcome_*` tokens only. When porting Figma screens to Android XML, follow `docs/rules/DESIGN_SYSTEM.md` and `docs/project/DECISIONS.md` before adding new shared color resources globally.

## Definition of Done
- All standard UI controls use imported `Material 3 Design Kit` instances (no hand-drawn stand-ins).
- All colors resolve to `Semantic Colors` / Paint Styles (no unlinked raw hex overrides for standard tokens).
- Updated screens are visually verified with `get_screenshot`, free of clipped text or overlap, and contain no leftover scratch nodes.
