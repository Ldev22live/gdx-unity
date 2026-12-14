# Material Design 3 Desktop Editor UI Modernisation (`UI-MD3`)

| Field | Value |
|---|---|
| Date | 2026-12-11 |
| Agent | Claude Code |
| Branch | `phase-12-3d-foundation` |
| HEAD at start / end | `460ada3` / `460ada3` (no commit, push, reset, stash or other Git operation was performed) |
| Scope | Owner brief "urGameForge — Material Design 3 Desktop Editor UI Modernisation" (2026-12-11), with `ui-update1.png`, `ui-update2.png` and `ui-update3.png` in the repository root as references |
| Status | **Phases 1–5 Implemented and Integrated** (design tokens and component styles in the editor's one skin; outline rows restyled; a shared panel header bar on Outline, Properties, Console and Assets; the inspector's switches, foldable sections, label column and section titles; the asset browser's cards, rows, folders, category tree and header; drop-down and right-click menus on an outlined menu surface). All five planned phases done. Screenshots were taken by the editor and looked at by the agent; **Manually Not Verified** by a person. |

The references are used for layout and style direction only. `ui-update3.png` is a screenshot of another engine's editor: no branding, icon, name or exact layout of it is copied (brief §7).

## 1. Original UI architecture (inspected)

| Area | Where it is built | Notes |
|---|---|---|
| Main window, header, drawer tabs, docking | `editor-desktop/.../EditorApplication.java` (3,820 lines) | LibGDX scene2d.ui on one `Stage`; `SplitPane`s for left, right and bottom docks |
| Layout sizes and first-run state | `editor-core/.../workspace/WorldShell.java`, `WorkspaceLayoutConfig.java`, `WorkspaceLayoutPersistence.java`, `PanelLayout.java`, `EditorDrawers.java` | Studio style: 44 px header, 46 px tab row, 48 px tool rail, 280 px inspector, `MIN_VIEWPORT_SHARE = 0.70`; first run opens no drawers (`studioFirstRunLayout`). Layouts saved per style (`workspace_layout_studio.json` …) |
| Theme | `editor-core/.../theme/EditorThemePalette.java`, `EditorThemeManager.java`; `editor-desktop/.../ui/EditorSkinFactory.java` | MD3-style semantic tokens (dark and light) already existed (V01); Inter Regular/SemiBold via FreeType; icons drawn procedurally into `Pixmap`s (no icon library, no image files) |
| Scene hierarchy | `ui/HierarchyPanel.java` | Rows of flat `TextButton`s; ASCII guides (`|- `); visibility toggle written as `[*]`/`[ ]`; Shift/Ctrl multi-select; drag-and-drop reparenting; right-click context menu |
| Inspector | `ui/InspectorPanel.java`, `ui/inspector/*`, `ui/PropertiesPanel.java`, `InspectorLayout.java` | Component sections with text toggles (`[x]`) |
| Viewport and tools | `ui/viewport/MultiViewportArea.java`, `SceneViewportWidget.java`, `ViewportOverlayToolbar.java`; tool rail in `EditorApplication` | Grid, Snap, Fit, view mode drop-down in the tab row |
| Asset browser | `ui/AssetBrowserPanel.java` (Project), `PackImportPanel`, `ProviderLibraryPanel` (Poly Haven, ambientCG) | Category tree, type and licence filters, Grid toggle, Dedup; list rows written as `[FOLDER] name (n)` |
| Console, Profiler | `ui/OutputLogPanel.java`, `ui/profiler/*` | Bottom dock beside Assets |
| Level palettes (Objects, Buildings, Characters) | `ui/viewport/LevelPalette.java` | Thumbnail tiles, groups, preview dialog (CART-006) |

Shared between workspaces: the skin (every panel draws with it), `HierarchyPanel`, `InspectorPanel`, the bottom dock. The two most used styles are the label style `muted` (238 uses) and the button style `flat` (94 uses), so changing styles in the skin reaches nearly every panel without touching its layout code.

Tests that guard the layout: `StudioShellLayoutTest`, `InspectorLayoutTest`, `RulesPanelCompactLayoutTest`, `EditorViewRepairsAndWorkflowVerificationTest`, `WorkspaceLayoutPersistenceTest`, `PanelLayoutTest`, `ViewportLayoutTest`.

## 2. Design system introduced (Phase 1)

**New tokens** (`EditorThemePalette`, optional in the builder; a palette without them falls back to `selection`, `textPrimary`, `border`, `primary`):

| Token | Dark | Light | Use |
|---|---|---|---|
| `secondaryContainer` | `#26344D` | `#D9E4F7` | a selected or active control that is not the group's main action (tonal, instead of the bright blue fill) |
| `onSecondaryContainer` | `#D6E3FF` | `#10305F` | text and icons on it |
| `outline` | `#3A3F4E` | `#B8B8C2` | edges of fields, drop-downs, chips, dialogs |
| `secondaryAccent` | `#5CC8B8` | `#1F8A7A` | restrained complementary accent (registered; not yet used) |

**Type scale** (Inter): `app-title` 16 SemiBold, `panel-title` 14 SemiBold, body 14 Regular (unchanged), `caption` / `caption-secondary` 12 Regular. Fonts `title-large` and `caption`.

**Components** (`EditorSkinFactory`; every existing style name kept):

| Component | Before | After |
|---|---|---|
| Buttons (`default`, `flat`, `primary`, `active`) | square colour boxes; checked = bright primary | rounded (5); checked and pressed = tonal; flat buttons keep the hover padding when idle so text does not move |
| Top-bar buttons (`bar`) | square, bordered | rounded, outlined; selected tonal with a primary edge |
| Drawer tabs (`drawer-*`) | checked = solid primary with white text | tonal fill, primary-coloured icon, light text |
| Tool rail (`tool-*`) | checked = primary box | tonal rounded box |
| Text fields | flat dark box, no focus state | rounded and outlined; the outline turns to the focus colour while typing; disabled text colour |
| Drop-downs | flat box | outlined, rounded; open state outlined in the focus colour; rounded outlined list |
| Lists | primary selection | tonal rounded selection, hover row |
| Scroll bars | 10 px grey block on a dark track | slim rounded knob on the panel colour |
| Dialogs | square elevated box | rounded (8), outlined, 10 px padding, SemiBold title; the editor behind a modal dialog is dimmed |
| New: `chip` | — | outlined pill filter chip, tonal when chosen (caption font) |
| New: check box / `switch` | no check box style existed | drawn toggle switch (track and knob), on = primary |
| New icons | — | `VISIBLE` (eye), `HIDDEN` (struck-through eye), drawn like the other tool icons |

**Outline rows** (`HierarchyPanel`, building on the owner's uncommitted visibility toggle; its command and behaviour are unchanged): the `[*]`/`[ ]` text became the eye icons with a "Hide …"/"Show …" tooltip; ASCII guides became 16-unit indentation per level; a selected row is drawn tonal instead of blue text. Multi-select, drag-and-drop reparenting and the context menu are untouched.

## 2a. Phase 2 — panel header bar and header (2026-12-11)

**New component `PanelHeader`** (`editor-desktop/.../ui/PanelHeader.java`): one header bar for the panels: the title in `panel-title` (sentence case), an optional count in `caption`, a middle slot that takes the spare width (filter field, chips), and icon-only actions at the right. An icon action without a tooltip is refused (`IllegalArgumentException`), so every icon-only control it makes is named on hover.

| Panel | Before | After |
|---|---|---|
| Outline (`HierarchyPanel`) | "OUTLINE (10)", text buttons "+ Create", "Duplicate", "- Delete" | "Outline" with count "10", the filter field (grows up to 220), icons Create entity / Duplicate selection / Delete selection with those tooltips; same `EditorState` calls |
| Properties (`PropertiesPanel`) | "Properties" in the heading font, "×" text button | the same header bar; a close icon, tooltip "Hide Properties", shown only when the collapse action is wired (as before) |
| Console (`OutputLogPanel`) | count, flat "All / Warnings / Errors" with no sign of which is on, "Clear" | count as caption, the filters as `chip`s in a single-choice group (the chosen one is lit), Clear as a bin icon, tooltip "Clear the console"; the same filtering |
| Header | "urGameForge" in the heading style built in code | the `app-title` style; Create, Undo, Redo, Save, Play, Project and Settings were already in place with tooltips on the icons, so they were left as they were |

New icons `ADD`, `DUPLICATE`, `DELETE`, `CLOSE`, drawn like the other tool icons. The viewport rail and header icons already had tooltips; none were missing.

**Not done in Phase 2:** the asset browser's own header ("Assets (1/8528)", Root, filters) is left for Phase 4, where the browser is redone; the dock tab strips (Project/Import/…, Console/Profiler) use the shared `TabbedPanel` and are unchanged; "DETAILS" under the Properties title is the inspector's (Phase 3).

## 2b. Phase 3 — inspector (2026-12-12)

**New helper `InspectorControls`** (`editor-desktop/.../ui/InspectorControls.java`): `switchToggle` (the skin's `switch` style; shows the current value without committing, then one commit per flip with the new value) and `sectionChevron` (down while open, right while folded, "Collapse"/"Expand" on hover).

| Where | Before | After |
|---|---|---|
| Entity's active toggle (`InspectorPanel`) | `[X]` / `[ ]` text button | switch, tooltip "Active"; same `ChangeEntityActiveCommand` |
| Component header bar | "-" / "+" text, `[x]` text, the word "Remove" | chevron icon, switch (tooltip "Enabled", same `ModifyComponentPropertyCommand`), bin icon (tooltip "Remove <component>", same `RemoveComponentCommand`) |
| Transform section | not foldable | foldable with the same chevron; its fold state is kept like a component's |
| Boolean rows (`InspectorFieldRows.toggleRow`, e.g. Cast/Receive Shadows) | `[x]` / `[ ]` text | switch |
| 2D physics editors (Box/Circle Collider 2D sensor; Rigid Body 2D Fixed Rotation, Bullet) | `[X] Name` text buttons | labelled switches; the commands are the same |
| Label column (`InspectorFieldRows`) | 80 wide: "Cast Shad…", "Recv Shad…" | 112 wide: whole labels |
| Position / Rotation / Scale labels | 55 wide: "Rotati…" | 64 wide: "Rotation" whole |
| Section titles (`section` label style, every panel that uses it) | the accent blue | the primary text colour, told apart by weight |
| "DETAILS" | upper-case label | the shared `PanelHeader` titled "Details" |
| "New Material" (Mesh Primitive) | filled accent button | the default tonal button; the filled style is kept for the panel's main action, Add Component |

**Console:** severity colours were already in place (`warning` and `error` label styles from the palette) and the chips came in Phase 2; nothing more was changed. Warning and error lines were **not** seen in a screenshot (the smoke run logs only an info line).

**Not done in Phase 3:** "> World Settings" still uses text for its fold marker; the Mesh Primitive "Shape" drop-down uses its provider's own narrower label column; other inspector providers' own rows (outside `InspectorFieldRows`) keep their widths; `GraphNodeView` and `CharacterCreatorPanel` still have `[x]` text toggles (other workspaces, out of the Properties panel).

## 2c. Phase 4 — asset browser (2026-12-12)

The browser's features were already there (the owner's uncommitted V06 work in `AssetBrowserPanel` and `AssetPreviewWidget`): category tree, grid and list views, search with facets, type and licence filters, duplicate suppression, pages, lazy thumbnails, the 3D preview with provenance, Place in Scene / Scatter, and drag-and-drop. Phase 4 restyled them; no feature, filter or data source was added or removed, and nothing shown is made up.

| Part | Before | After |
|---|---|---|
| Header | "Assets (1/8528)", text "Grid", filled "Dedup" recoloured in code, "<" ">" text, "Refresh" | the shared `PanelHeader`: "Assets" with "148 of 8528", breadcrumb, a search field that grows (120–240), the type and licence drop-downs, **Hide duplicates** as a chip (lit while on), page arrows as icons with "Previous page" / "Next page", one view icon showing the view it switches to ("Show as list" / "Show as grid"), Rescan as an icon |
| Category tree | chosen one filled blue, sub-categories in the accent blue, counts in brackets | chosen one tonal with an outline (`card-selected`), sub-categories indented in the secondary text colour, counts as captions at the right |
| Breadcrumb | every crumb accent blue | the current place in the primary text colour, the way back in the secondary one |
| Folders | "[FOLDER]  name  (n)", ".. (up)" | a folder icon, the name and the count as a caption; "Up one folder" with a back chevron |
| Grid | fixed 4 columns of 112-wide tiles, 54 thumbnails, "[MODEL]" when no picture, the name on a filled button when selected | outlined cards (`card`, `card-selected`), 124 wide with 76 thumbnails, as many columns as fit the width (reflows on resize), the name and "<Type> · <licence>" (licence only when recorded: CC0, CC-BY, Original), the path as the card's tooltip; with no picture the card names the type in words |
| List | "[TEXTURE]" badge, "path (10.2 KB \| CC0-1.0)" in one string, selected row accent-coloured, a horizontal scroll bar | picture, the path (cut with "…" when long), then **Type**, **Size** and **Licence** columns as captions; the selected row tonal; no sideways scrolling |

Header icons made by `PanelHeader` (and the section chevrons) are now **momentary**: a scene2d button toggles its checked state on each click, which left a Phase 2 icon lit after it was pressed; the existing `MomentaryButtons` helper is used (`PanelHeaderTest.shouldNotLeaveAnActionLitAfterAClick`). New icons `LIST`, `FOLDER`, `REFRESH`, `CHEVRON_LEFT`; new button styles `card` and `card-selected`.

**Data inconsistency seen, not changed:** for `prefabs/level/Stacked Crates.png` the list's licence column (from `AssetProvenanceDetails.licenseKeyOf`) says ORIGINAL while the preview (from the provenance record) says Apache-2.0. Both are existing records; which one is right is the owner's call.

**Not checked by a person:** drag from a card into the viewport (the drag source is the same code as before, now attached to the card), hover states, reflow while resizing the dock.

## 2d. Phase 5 — workspace, menus and dialogs (2026-12-12)

**Layouts:** saving, restoring and resetting the workspace were already there (`WorkspaceLayoutPersistence`, Settings → Reset Workspace Layout…, V10-003-R) with tests; Phase 5 changed no layout code. Re-run: `WorkspaceLayoutPersistenceTest` 9/0 (`editor-core`) and `WorkspacePersistenceIntegrationTest` 6/0 (save and restore of panels and divider positions across restarts, reset of only the active layout, cancel changes nothing, smoke runs never write). Checked at 1920×1080 and 1280×720 by smoke screenshots: every panel, header menu and status bar item is on screen at both sizes.

**Menus** (`ContextMenu`, used by the header's Create, Project and Settings menus, the outline's right-click menu, the rename popup and Customize):

| Part | Before | After |
|---|---|---|
| Surface | square `elevated-bg` fill, no edge | `menu-bg`: the raised surface colour, outlined, 8-unit corners (the dialog radius) |
| Rows | 24 high, `flat` style, whose hover colour **is** the raised surface colour, so a hovered row did not show on a menu | 28 high, `menu-item` style: hover is a 10 % state layer towards the text colour, pressed is the secondary container; disabled rows stay greyed |
| Dividers | the sub-header fill, 3 above and below | the outline colour, 4 above and below |

**Dialogs:** in-app dialogs (`Window` / `Dialog`) already got the outlined, rounded surface and the dimmed background in Phase 1. The confirmation and file dialogs (`TinyFileDialogService`, e.g. Reset Workspace Layout…) are the operating system's own windows and cannot take the editor's styles; they are unchanged.

**Testing aid (new):** `GDXUNITY_EDITOR_MENU=<Create|Project|Settings>` opens that header menu after 10 frames (via `EditorMenuBar.openMenu`); an unknown name is logged as an error. `ActionInventoryTest`'s source check was updated for the header menu bars now being kept in fields (`createMenuBar`, `headerMenuBar`); the menus are the same.

**Not checked by a person:** hover and pressed colours of menu rows (a screenshot cannot hover), Escape and click-outside closing in the running editor (unchanged code).

## 3. Components not yet modernised

- **Inspector:** done in Phase 3 (§2b), except the items listed there.
- **Asset browser:** done in Phase 4 (§2c). The preview pane (`AssetPreviewWidget`) kept its layout; its own text styles were not changed.
- **Bottom dock**: Console/Profiler tabs are plain text; log severity styling is minimal.
- **Panels that set their own colours** (`accent` text in code) are still bright blue where they do so.

## 4. Functionality preserved

Phase 2 keeps every action of the three panels (same calls, the Properties close button still hidden until wired), and the outline and console filters behave as before. In Phase 1, no layout code, split, size constant, shortcut, listener or command was changed in Phase 1. The skin keeps every style name panels look up. Checked by the tests below and by the smoke runs (180 frames, 0 errors each).

## 5. Tests executed

| Command | Result |
|---|---|
| `./gradlew :editor-desktop:compileJava :editor-desktop:compileTestJava` | exit 0 |
| `./gradlew :editor-desktop:test --continue` (after the skin change) | 284 tests run, **6 failures, all from the cartoon palette work** (stale audit tables, a missing support-matrix rule for `.palette.json`, unrecorded thumbnails); none in a UI or layout test. All 6 fixed and re-run: see [`cartoon-asset-library-upgrade.md`](cartoon-asset-library-upgrade.md) §13 |
| `StudioShellLayoutTest`, `InspectorLayoutTest`, `RulesPanelCompactLayoutTest`, `EditorViewRepairsAndWorkflowVerificationTest` (after the outline change) | 3 + 3 + 1 + 4 tests, 0 failures |
| `./gradlew :editor-core:test --tests '*EditorThemePaletteTest' --tests '*EditorThemeSystemTest'` | 3 (new) + 8 tests, 0 failures |
| `./gradlew :editor-desktop:run --args="--smoke-test"` at 1920×1080, three times | `Smoke test rendered 180 frames, 0 error(s)` each |
| Phase 2: `./gradlew :editor-desktop:test --tests '*PanelHeaderTest'` | 5 tests (new), 0 failures: title, count, actions run, tooltips, refusing an action without a tooltip, middle slot width, console chips filter and Clear |
| Phase 2: `ActionInventoryTest`, `StudioShellLayoutTest`, `EditorViewRepairsAndWorkflowVerificationTest`, `InspectorLayoutTest`, `EditorDrawerButtonsTest`, `StudioV02RefinementsTest` | 6 + 3 + 4 + 3 + 2 + 5 tests, 0 failures (exit 0) |
| Phase 2: smoke test at 1920×1080 with Crate selected | `Smoke test rendered 180 frames, 0 error(s)` |
| Phase 3: `./gradlew :editor-desktop:test` with `InspectorControlsTest` (4, new), `PanelHeaderTest`, `InspectorLayoutTest`, `InspectorPanelNamingTest`, `StudioShellLayoutTest`, `EditorViewRepairsAndWorkflowVerificationTest`, `ActionInventoryTest`, `StudioV02RefinementsTest`, `PropertiesToolSettingsRuleTest` | 4 + 5 + 3 + 1 + 3 + 4 + 6 + 5 + 3 tests, 0 failures (exit 0) |
| Phase 3: smoke test at 1920×1080 with Crate selected | `Smoke test rendered 180 frames, 0 error(s)` |
| Phase 4: `AssetBrowserPanelLayoutTest` (3, new), `PanelHeaderTest` (7, two new), `InspectorControlsTest`, `StudioV06AssetBrowserUiTest`, `StudioShellLayoutTest`, `EditorViewRepairsAndWorkflowVerificationTest`, `ActionInventoryTest`, `InspectorLayoutTest` | 0 failures |
| Phase 4: `./gradlew :editor-desktop:test --continue` | **303 tests, 2 failures**: `AssetSupportMatrixTest` and `SampleInventoryTest` tables stale because of one new file, `assets/terrains/Level 5.terrain` (made 2026-12-11 22:53 while the owner's editor session was open; kept, it is the owner's). Tables regenerated with `GDXUNITY_UPDATE_AUDIT=1`; both re-run without it: 6/0 and 10/0. No failure came from the UI changes |
| Phase 5: `ContextMenuTest` (3, new: menu surface, divider and row style; enabled row runs and closes, disabled row does nothing; menu opened by label), `WorkspacePersistenceIntegrationTest` 6, `WorkspaceLayoutPersistenceTest` 9 (`editor-core`), `ActionInventoryTest` 6 | 0 failures |
| Phase 5: `./gradlew :editor-core:test --tests "*WorkspaceLayoutPersistenceTest" :editor-desktop:test --continue` | exit 0; `editor-desktop` **306 tests, 0 failures, 0 errors**; `editor-core` 9/0 |
| Phase 5: smoke tests with `GDXUNITY_EDITOR_MENU`: Settings at 1920×1080 and 1280×720, Project at 1920×1080, Create at 1280×720 | `Smoke test rendered 180 frames, 0 error(s)` each, exit 0 |
| Phase 4: smoke tests at 1920×1080: Trees in the grid; "crate" in the list with Stacked Crates.png selected | `Smoke test rendered 180 frames, 0 error(s)` each (the list run three times while fixing the row width) |

## 6. Screenshots

All at 1920×1080, taken by the editor (`GDXUNITY_SCREENSHOT`, `GDXUNITY_EDITOR_WINDOW=1920x1080`) and looked at by the agent:

| File | Shows |
|---|---|
| [`before-01-main-1920x1080.png`](../evidence/ui-md3/before-01-main-1920x1080.png) | the editor before this work |
| [`phase1-01-main-1920x1080.png`](../evidence/ui-md3/phase1-01-main-1920x1080.png) | after the skin change: tonal drawer tabs, outlined fields and drop-downs, separated outline buttons |
| [`phase1-02-outline-selected-1920x1080.png`](../evidence/ui-md3/phase1-02-outline-selected-1920x1080.png) | Crate selected: eye icons, indented children, tonal selected row; the inspector still in its old look |
| [`phase4-01-assets-grid-1920x1080.png`](../evidence/ui-md3/phase4-01-assets-grid-1920x1080.png) | Phase 4: Vegetation / Trees as cards ("148 of 8528", Hide duplicates lit, page 1/3), the tonal chosen category, counts as captions |
| [`phase4-02-assets-list-1920x1080.png`](../evidence/ui-md3/phase4-02-assets-list-1920x1080.png) | Phase 4: "crate" as a list with Type, Size and Licence columns, Stacked Crates.png selected (tonal row) and its preview and provenance |
| [`phase5-01-settings-menu-1920x1080.png`](../evidence/ui-md3/phase5-01-settings-menu-1920x1080.png) | Phase 5: the Settings menu on the outlined menu surface, outline-coloured dividers, shortcut hint "G" |
| [`phase5-02-settings-menu-1280x720.png`](../evidence/ui-md3/phase5-02-settings-menu-1280x720.png) | Phase 5: the same at 1280×720; the whole menu fits, kept inside the window at the right edge |
| [`phase5-03-project-menu-1920x1080.png`](../evidence/ui-md3/phase5-03-project-menu-1920x1080.png) | Phase 5: the Project menu |
| [`phase5-04-create-menu-1280x720.png`](../evidence/ui-md3/phase5-04-create-menu-1280x720.png) | Phase 5: the Create menu at 1280×720 with the disabled "Sculpt From Selected" greyed |
| [`phase3-01-inspector-selected-1920x1080.png`](../evidence/ui-md3/phase3-01-inspector-selected-1920x1080.png) | Phase 3: active and component switches, chevrons on Transform and Mesh Primitive, "Rotation", "Cast Shadows" whole, white section titles, bin icon, tonal "New Material" |
| [`phase2-01-headers-selected-1920x1080.png`](../evidence/ui-md3/phase2-01-headers-selected-1920x1080.png) | Phase 2: Outline header (title, count, filter, three icons), Properties header with the close icon, Console chips with "All" lit and the bin icon |

Observed problems still present (to fix in later phases): the smoke-test window opens with the Layers and Assets drawers (viewport 27.8 % of the window; a real first run opens none); truncated inspector labels; text markers in the asset list. Brief items 2–9 (asset grid/list view, preview, console/profiler, Character/Building workflows, populated scene) have **no screenshots yet**.

## 7. Known regressions

None found by the tests or the screenshots. Not verified by a person: hover and focus states, the dimmed background behind dialogs, the toggle switch (no panel uses it yet).

## 8. Remaining work (plan)

1. ~~**Phase 2 — shell**~~ done (§2a), except the Assets header, moved to Phase 4.
2. ~~**Phase 3 — panels**~~ done (§2b); left over: the World Settings fold marker, the Shape row's label column, viewport rail grouping.
3. ~~**Phase 4 — asset browser**~~ done (§2c). Not done: sorting (there was none and none was added), type and licence as chips (kept as drop-downs: 7 and 5 choices), the preview pane's styling.
4. ~~**Phase 5 — workspace**~~ done (§2d). Native OS dialogs cannot be styled.
5. **Left over (not started, owner's call):** the World Settings "> " fold marker; the Shape row's label column; `[x]` toggles in `GraphNodeView` and `CharacterCreatorPanel`; dock tab strip styling; the asset preview pane; asset sorting; at 1280×720 the smoke run's open Layers and Assets drawers leave the viewport small (the smoke test opens them; a real first run opens none); a person to check hover, drag from a card and the menus in the running editor.

Each phase needs its own smoke screenshots and the layout tests above before the next one starts (brief §8).
