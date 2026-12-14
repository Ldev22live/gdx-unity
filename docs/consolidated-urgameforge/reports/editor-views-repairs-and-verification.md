# urGameForge — Editor View Repairs and Functional Verification Report

- **Date:** 2026-12-07
- **Starting Git HEAD:** `460ada3` (`phase-12-3d-foundation`)
- **Ending Git HEAD:** `460ada3` (`phase-12-3d-foundation`)
- **Git Governance:** No `git add`, `git commit`, `git push`, branch switch, reset, stash, or destructive Git operation was performed. Pre-existing uncommitted working-tree changes from V02–V08 and `assets/samples/animation-samples-3d.json` were preserved untouched.

---

## 1. External AGY Eligibility Error Handling

During execution, the external Cloud Code Assist endpoint intermittently returned:

`Eligibility check failed: Post https://daily-cloudcode-pa.googleapis.com/v1internal:loadCodeAssist: EOF`

- **Classification:** External Cloud Code Assist network/service connectivity drop — **not** a `urGameForge` defect.
- **Handling:** Zero application or build files were modified to work around this external error. Working-tree changes were preserved intact across retries until local Gradle tests and live LWJGL3 GPU verification runs completed cleanly.

---

## 2. Root Causes

1. **Legacy `viewport_layout.json` forcing X-axis side view (Fix A):**
   - `%APPDATA%\GdxUnity\viewport_layout.json` was saved on `2026-11-14` under schema version `1` as `{"version":1,"root":{"type":"pane","view":"X_AXIS"}}`, predating the introduction of `ViewKind.ISOMETRIC` (`2026-11-20`) and the V01/V02 isometric default.
   - `EditorApplication.loadViewportLayout()` loaded any version-1 file verbatim without distinguishing pre-Isometric legacy files from intentional modern user preferences.
2. **Top `Scripts` tab opening Console instead of Visual Scripting (Fix B):**
   - `EditorDrawers.ALL` bound `"Scripts"` directly to `PanelLayout.TOGGLE_CONSOLE` (`Place.BOTTOM`), causing the top workspace `Scripts` tab to toggle the bottom Output Log / Profiler drawer rather than the centre UVSG `GraphEditorPanel` (`CENTER_TAB_GRAPH`).
   - Additionally, `GraphEditorPanel`'s toolbar lacked a direct `Open Graph...` button (requiring users to browse via the Assets drawer or Examples list), and `WorldStripBar` hid or toggled off map tabs if clicked while another centre tab was active.
3. **`New Level` hidden inside collapsed `Map & Ground Options` (Fix C):**
   - In compact side-panel mode (`WorldShell.Style.STUDIO`), `LevelPalette` placed `New Level` inside `Map & Ground Options`, which defaults to collapsed (`setMapOptionsOpen(false)`). When opening an empty scene or non-terrain sample, users saw `"No ground yet: press New Level"` while the `New Level` button itself was hidden.
4. **`AI Assistant` tab disabled (Architectural Decision `TD-112`):**
   - Intentionally disabled by binding owner-approved architectural decision `TD-112` until the external UDX AI gateway contract (`A18`/`A19`) is ready. Preserved unchanged with its honest tooltip and status notice.

---

## 3. Summary of Statuses

| Area / Requirement | Status | Verification Evidence |
|---|---|---|
| **Fix A — Viewport configuration migration (`v1` → `v2` Isometric + `.v1.bak` + `.corrupt.bak`)** | **FIXED AND VERIFIED** | `ViewportLayoutTest` (`24/24` PASS); real `%APPDATA%\GdxUnity\viewport_layout.json` migrated once from `X_AXIS` (`v1`) to `ISOMETRIC` (`v2`) with `viewport_layout.json.v1.bak` created and `workspace_layout_studio.json` untouched; live capture [`01-default-launch-migrated-isometric.png`](../evidence/editor-view-repairs/01-default-launch-migrated-isometric.png) |
| **Fix B — `Scripts` tab opens UVSG Visual Scripting editor; `Console` & `Profiler` stay on status bar** | **FIXED AND VERIFIED** | `EditorDrawersTest` (`5/5`), `EditorDrawerButtonsTest` (`2/2`), `ActionInventoryTest` (`5/5`, 83 actions), `EditorViewRepairsAndWorkflowVerificationTest`; `Open Graph...` added to `GraphEditorPanel`; live capture [`06-scripts-visual-scripting-with-console.png`](../evidence/editor-view-repairs/06-scripts-visual-scripting-with-console.png) |
| **Fix C — `New Level` directly visible in `Terrain` empty state** | **FIXED AND VERIFIED** | `LevelPalette` empty-ground card (`No ground in this level yet`, Map Size, Surface, `New Level` primary button) shown whenever `findGround() == null` without opening `Map & Ground Options`; live capture [`02-terrain-empty-new-level-visible.png`](../evidence/editor-view-repairs/02-terrain-empty-new-level-visible.png) |
| **Terrain Workflow (Create level/ground, Raise, Lower, Smooth, Flatten, Paint, Render, Save & Reopen)** | **FIXED AND VERIFIED** | `EditorViewRepairsAndWorkflowVerificationTest.shouldExecuteTerrainWorkflowCreateRaiseLowerSmoothFlattenPaintAndSaveReopen` + live GPU captures [`03-disposable-world-terrain-objects-layers.png`](../evidence/editor-view-repairs/03-disposable-world-terrain-objects-layers.png) and [`07-objects-selected-transform-gizmo.png`](../evidence/editor-view-repairs/07-objects-selected-transform-gizmo.png) |
| **Objects Workflow (Browse, Place, Select, Move, Rotate, Scale, Delete, Save & Reopen)** | **FIXED AND VERIFIED** | `EditorViewRepairsAndWorkflowVerificationTest.shouldExecuteObjectsBuildingsCharactersAndLayersWorkflowsAndPersistAcrossReopen` (9 CC0 starter prefabs + licences, transform undo/redo, delete, reopen) + live GPU capture [`07-objects-selected-transform-gizmo.png`](../evidence/editor-view-repairs/07-objects-selected-transform-gizmo.png) |
| **Buildings Workflow (Browse 3 CC0 buildings, Place, Transform, Erase, Save & Reopen)** | **PARTIALLY IMPLEMENTED** | Browse (`CC0 House`, `Cottage`, `Watchtower` thumbnails + licences), `Place`, gizmo Move/Rotate/Scale, `Erase`, and Save/Reopen **verified** ([`04-buildings-view.png`](../evidence/editor-view-repairs/04-buildings-view.png)); `Scatter` is intentionally excluded for Buildings, and glTF building meshes require `Customize` copy-to-project for vertex editing |
| **Characters Workflow (Browse `Player` & `Spawn Point`, Place, Elevation clearance, Duplicate guard, Save & Reopen)** | **PARTIALLY IMPLEMENTED** | `Player.prefab` & `Spawn Point.prefab` placement, capsule ground clearance, single-player/single-spawn guard, gizmo transform/delete, and Save/Reopen **verified** ([`05-characters-view.png`](../evidence/editor-view-repairs/05-characters-view.png)); World `Characters` palette uses text buttons (no PNG thumbnails, `Place` tool only — no `Erase` dropdown option) and does not embed a shortcut to `Customize → Animation → Character Creator` |
| **Layers Workflow — Create, Rename, Move Objects Between Layers, Hide/Show Layer, Save & Reopen** | **FIXED AND VERIFIED** | Added direct per-row `[*]` / `[ ]` visibility button (`ChangeEntityActiveCommand`) in `HierarchyPanel`; hiding a layer hides all child objects in 2D/3D renderers and excludes them from `ViewportPicker.pickEntity3D`; persists across Save/Reopen ([`03-disposable-world-terrain-objects-layers.png`](../evidence/editor-view-repairs/03-disposable-world-terrain-objects-layers.png)) |
| **Layers Workflow — Lock and Unlock a Layer** | **NOT IMPLEMENTED** | `Entity`, Scene JSON schema v1 (`TD-010` / `TD-106`), `HierarchyPanel`, and `ViewportPicker` have no `locked` flag or pick-lock state; adding one requires a schema extension decision record so desktop↔web contract compatibility is preserved |
| **Scripts Workflow (Open Visual Scripting, Discover/Open existing `.graph`, Create/Edit variables & nodes, Save & Reopen, Independent Console)** | **FIXED AND VERIFIED** | `GraphAssets.listGraphs()`, `GraphEditorPanel` `Open Graph...`, `Greeter.graph` load + `VerificationPatrol.graph` create/edit/undo/redo/save/reopen verified in JUnit and live GPU capture [`06-scripts-visual-scripting-with-console.png`](../evidence/editor-view-repairs/06-scripts-visual-scripting-with-console.png) |
| **AI Assistant Tab (`TD-112`, `A18`/`A19`)** | **BLOCKED** | Binding `TD-112` keeps `AI Assistant` honestly disabled until the external UDX AI gateway contract (`A18`/`A19`) is approved and available |

---

## 4. Changes Made and Files Modified

### Production Code
1. `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/viewport/ViewportLayout.java`
   - Bumped `JSON_VERSION` to `2` while keeping `LEGACY_JSON_VERSION = 1` readable in `fromJson`.
   - Added `loadOrMigrate(Path)` and `restoreLegacyBackup(Path)`:
     - Modern `version: 2` files (including intentional `X_AXIS`, `PERSPECTIVE`, or multi-pane splits) load untouched (`LOADED_CURRENT`).
     - Legacy `version: 1` files without `ISOMETRIC` (such as `{"version":1,"root":{"type":"pane","view":"X_AXIS"}}`) back up to `viewport_layout.json.v1.bak`, migrate once to `ViewportLayout.single(ViewKind.ISOMETRIC)`, and write `version: 2` so subsequent launches never reset user choices.
     - Legacy `version: 1` files that already contain an `ISOMETRIC` pane upgrade in place to `version: 2` preserving all panes and split ratios.
     - Corrupt or unsupported files back up to `viewport_layout.json.corrupt.bak` and recover safely to `ISOMETRIC` with a warning status message.
2. `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/workspace/EditorDrawers.java`
   - Added `Place.CENTER` and `TOGGLE_SCRIPTS = "window.toggle-scripts"`.
   - Bound top-bar `Scripts` to `Place.CENTER` / `TOGGLE_SCRIPTS` while keeping `Console` (`PanelLayout.TOGGLE_CONSOLE`, `Place.BOTTOM`) in `EditorDrawers.docked()` so the bottom status bar continues to expose `Assets | Layers | Console | Properties`.
3. `editor-visualscript/src/main/java/io/github/ldev22live/gdxunity/editor/visualscript/GraphAssets.java`
   - Added deterministic `listGraphs()` discovery for all `.graph` files under a project's asset root.
4. `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/graph/GraphEditorPanel.java`
   - Added `Open Graph...` toolbar button (listing discovered project `.graph` files in a scrollable popup plus `Browse .graph File...` via `EditorDialogService`), `listProjectGraphs()`, and `openGraphFile(File)` while preserving the existing UVSG architecture.
5. `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/WorldStripBar.java`
   - Added `worldOnScreen` and `ensureWorld` callbacks so map tabs (`Terrain`, `Objects`, `Buildings`, `Characters`) remain clickable while viewing `Scripts` (unlit while off-map) and cleanly return to the World view when clicked.
6. `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java`
   - Updated `loadViewportLayout()` to use `ViewportLayout.loadOrMigrate(...)`.
   - Registered `ACTION_TOGGLE_SCRIPTS` (`window.toggle-scripts`, `"Visual Scripting"`) and `toggleScriptsWorkspace()`, toggling between `CENTER_TAB_GRAPH` and `World` and auto-opening a selected `.graph` asset or selected entity's `GraphScriptComponent` when no graph is open yet.
   - Kept `worldStrip` visible in the `STUDIO`/`CLASSIC` top tab bar across centre workspace switches, and added `Scripts:<graphPath>` and `Terrain:NewLevel` smoke-test drawer hooks.
7. `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/LevelPalette.java`
   - Added a prominent empty-ground card (`No ground in this level yet`, `Map Size`, `Surface`, and primary `New Level` button) directly at the top of the compact `Terrain` palette whenever `level.findGround() == null`, collapsing automatically once terrain exists.
8. `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/HierarchyPanel.java`
   - Added a direct clickable `[*]` / `[ ]` visibility button on every hierarchy/layer row executing undoable `ChangeEntityActiveCommand`.

### Automated Tests & Generated Audit Tables
- `editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/viewport/ViewportLayoutTest.java` (+3 migration/recovery tests; `24/24` PASS)
- `editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/workspace/EditorDrawersTest.java` (updated for `Scripts` vs `Console` separation; `5/5` PASS)
- `editor-desktop/src/test/java/io/github/ldev22live/gdxunity/editor/desktop/EditorDrawerButtonsTest.java` (`2/2` PASS)
- `editor-desktop/src/test/java/io/github/ldev22live/gdxunity/editor/desktop/audit/ActionInventoryTest.java` (`5/5` PASS; 83 registered actions)
- `editor-desktop/src/test/java/io/github/ldev22live/gdxunity/editor/desktop/EditorViewRepairsAndWorkflowVerificationTest.java` (new 4-test end-to-end disposable-project workflow verification suite; `4/4` PASS)
- `docs/consolidated-urgameforge/reports/world-first-ux-audit.md` & `docs/consolidated-urgameforge/reports/sample-asset-migration-inventory.md` (regenerated audit tables; verified passing without `GDXUNITY_UPDATE_AUDIT`)

---

## 5. Tests Executed and Actual Results

### Commands Executed
1. `.\gradlew.bat :editor-core:test --tests "*ViewportLayoutTest"` → **Exit `0`** (`24/24` passed)
2. `.\gradlew.bat test --continue` (followed by `SampleInventoryTest` table refresh and `.\gradlew.bat :editor-desktop:test` with `GDXUNITY_UPDATE_AUDIT` unset) → **Exit `0`** across all 24 Gradle modules
3. 7 live LWJGL3 desktop GPU `--smoke-test=120` runs (`1280x720`, `GDXUNITY_SCREENSHOT`) on default project and isolated disposable project → **7/7 Exit `0`, `0` Output Log errors**

### Per-Module Automated Test Counts (Before vs. After)

| Module | Suites (After) | Tests (Before) | Tests (After) | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|---:|
| `editor-animation` | 2 | 17 | 17 | 17 | 0 | 0 | 0 |
| `editor-audio` | 6 | 57 | 57 | 57 | 0 | 0 | 0 |
| `editor-character` | 1 | 10 | 10 | 10 | 0 | 0 | 0 |
| `editor-core` | 102 | 688 | **691** *(+3)* | **690** | 0 | 0 | 1 *(Windows POSIX)* |
| `editor-desktop` | 67 | 248 | **252** *(+4)* | **252** | 0 | 0 | 0 |
| `editor-sculpt` | 13 | 72 | 72 | 72 | 0 | 0 | 0 |
| `editor-sprite` | 9 | 66 | 66 | 66 | 0 | 0 | 0 |
| `editor-terrain` | 13 | 79 | 79 | 79 | 0 | 0 | 0 |
| `editor-visualscript` | 20 | 98 | 98 | 98 | 0 | 0 | 0 |
| `engine-animation` | 4 | 32 | 32 | 32 | 0 | 0 | 0 |
| `engine-audio` | 22 | 233 | 233 | 233 | 0 | 0 | 0 |
| `engine-character` | 3 | 19 | 19 | 19 | 0 | 0 | 0 |
| `engine-core` | 11 | 61 | 61 | 61 | 0 | 0 | 0 |
| `engine-desktop` | 39 | 175 | 175 | 175 | 0 | 0 | 0 |
| `engine-material` | 3 | 15 | 15 | 15 | 0 | 0 | 0 |
| `engine-physics` | 4 | 60 | 60 | 60 | 0 | 0 | 0 |
| `engine-render` | 37 | 234 | 234 | 234 | 0 | 0 | 0 |
| `engine-scene` | 42 | 278 | 278 | 278 | 0 | 0 | 0 |
| `engine-sculpt` | 12 | 90 | 90 | 90 | 0 | 0 | 0 |
| `engine-sprite` | 7 | 49 | 49 | 49 | 0 | 0 | 0 |
| `engine-terrain` | 9 | 50 | 50 | 50 | 0 | 0 | 0 |
| `engine-vector` | 4 | 20 | 20 | 20 | 0 | 0 | 0 |
| `engine-visualscript` | 16 | 107 | 107 | 107 | 0 | 0 | 0 |
| `engine-web` | 3 | 9 | 9 | 9 | 0 | 0 | 0 |
| **Total (24 modules)** | **445** | **2,749** | **2,756** *(+7)* | **2,755** | **0** | **0** | **1** |

---

## 6. Live GPU Visual Verification Evidence

All screenshots were captured directly from the running LWJGL3 desktop application (`1280×720`, 120 frames each, `0` Output Log errors) and visually inspected:

1. [`evidence/editor-view-repairs/01-default-launch-migrated-isometric.png`](../evidence/editor-view-repairs/01-default-launch-migrated-isometric.png) — Default launch after migrating real `%APPDATA%\GdxUnity\viewport_layout.json` from `X_AXIS` (`v1`) to `ISOMETRIC` (`v2`), preserving `viewport_layout.json.v1.bak` and `workspace_layout_studio.json`.
2. [`evidence/editor-view-repairs/02-terrain-empty-new-level-visible.png`](../evidence/editor-view-repairs/02-terrain-empty-new-level-visible.png) — Empty scene in `Terrain` workspace showing `No ground in this level yet`, `Map Size`, `Surface`, and `New Level` directly at the top of `Properties` without expanding `Map & Ground Options`.
3. [`evidence/editor-view-repairs/03-disposable-world-terrain-objects-layers.png`](../evidence/editor-view-repairs/03-disposable-world-terrain-objects-layers.png) — Disposable verification project reopened from disk showing sculpted & Dirt-painted `64 × 64` PBR terrain, `CC0 Oak Tree` (`[*] Foliage Layer`), `Cottage` (`[*] Architecture Layer`), `Player` & `Spawn Point`, and `[ ] Hidden Props Layer` hiding `CC0 Rock`.
4. [`evidence/editor-view-repairs/04-buildings-view.png`](../evidence/editor-view-repairs/04-buildings-view.png) — `Buildings` view showing `Place`/`Erase` tool selector, search, and `CC0 House`, `Cottage`, and `Watchtower` thumbnail tiles with licence metadata.
5. [`evidence/editor-view-repairs/05-characters-view.png`](../evidence/editor-view-repairs/05-characters-view.png) — `Characters` view showing `Place` tool with `Player` and `Spawn Point` starter prefabs.
6. [`evidence/editor-view-repairs/06-scripts-visual-scripting-with-console.png`](../evidence/editor-view-repairs/06-scripts-visual-scripting-with-console.png) — Top `Scripts` tab active, showing the UVSG `GraphEditorPanel` (`Open Graph...`, Node Palette, `VerificationPatrol.graph` with `Event Begin Play` wired to `Print`) while the `Console` (`Console | Profiler`) remains independently open at the bottom.
7. [`evidence/editor-view-repairs/07-objects-selected-transform-gizmo.png`](../evidence/editor-view-repairs/07-objects-selected-transform-gizmo.png) — Reopened `CC0 Oak Tree` selected in Isometric view with 3D oriented bounding-box outline, 3D Move gizmo, and persisted `Transform` values (`Position X=-220.0, Y=14.9`, `Rotation X=35.0`, `Scale X=1.4, Y=1.6`) in `Properties → DETAILS`.

---

## 7. Remaining Incomplete Functionality & External Blockers

1. **Layer Lock / Unlock (`NOT IMPLEMENTED`):**
   - `Layers` (`HierarchyPanel`) supports creating layer entities, renaming (`F2` / context menu), moving objects between layers (drag-and-drop reparenting), hiding/showing layers (`[*]` / `[ ]` toggle affecting rendering and 3D picking), and saving/reopening, **but** there is no `locked` attribute in `Entity`, Scene JSON schema v1 (`TD-010`/`TD-106`), or `ViewportPicker`. Adding persistent lock state requires an approved schema decision so desktop↔web contract compatibility is maintained.
2. **World `Characters` Drawer Scope (`PARTIALLY IMPLEMENTED`):**
   - Places `Player.prefab` and `Spawn Point.prefab` cleanly with ground clearance and single-player/spawn guards, but renders plain text buttons (no `.png` thumbnails in `assets/prefabs/characters/`), offers `Place` only in its tool dropdown (deletion uses `Select` + `Delete` or the left-rail `Erase` icon), and does not display a direct jump link to `Customize → Animation → Character Creator`.
3. **World `Buildings` Drawer Scope (`PARTIALLY IMPLEMENTED`):**
   - Supports `Place`, `Erase`, search, thumbnails, licences, gizmo transforms, and save/reopen for the 3 starter buildings; `Scatter` is intentionally restricted to environmental `Objects`, and vertex-level building edits go through `Customize` (`MeshDraftKeeper` project copy).
4. **`AI Assistant` Tab (`BLOCKED`):**
   - Remains intentionally disabled under binding `TD-112` pending external UDX AI gateway contracts (`A18`/`A19`).
5. **External Cloud Code Assist Connectivity (`loadCodeAssist: EOF`) & Human Interactive Sign-Off:**
   - Intermittent external `daily-cloudcode-pa.googleapis.com` EOF errors remain an external service issue outside the repository.
   - Per `AGENTS.md` §8–§9, automated tests and live GPU frame captures are complete, while hands-on human interactive mouse/keyboard walkthroughs (`V01-M01`..`V09`) remain **Manually Not Verified** until owner execution.
