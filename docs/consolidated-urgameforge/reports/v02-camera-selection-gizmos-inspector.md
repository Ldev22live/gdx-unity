# urGameForge — V02 Milestone Report (Camera, Selection, Gizmos & Inspector)

- **Date:** 2026-11-30 *(Final V02 Acceptance & V03 Readiness Audit: 2026-12-01)*
- **Milestone:** **V02** — Camera Navigation, Selection Highlighting, Move/Rotate/Scale Gizmos, Inspector Synchronization & Deferred V01 Compact Refinements
- **Status:** **READY FOR OWNER ACCEPTANCE (IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED)** — all independently verifiable automated, persistence, interoperability, asset-integrity, and live desktop smoke requirements pass; awaiting explicit human interactive walkthrough (`V01-M01`..`V01-M07` and `V02-M01`..`V02-M06`)
- **Repository:** `C:\Users\lorean.devries\Documents\playground\gdx-unity`
- **Git Branch:** `phase-12-3d-foundation`
- **Starting Git HEAD (This Continuation):** `460ada3` (`Interrupted`, child of owner commits `739c8db` `Consolidated documents` and `dd39218` `New Version work`)
- **Ending Git HEAD:** `460ada3` (unchanged — **no `git add`, `git commit`, `git push`, `git reset`, or `git stash` was performed** per `AGENTS.md` §3)
- **Binding Decisions Honored:** `TD-112` (`STUDIO` default shell, `urGameForge` branding), `TD-107` (`WORLD` fallback retained until `V09`), `TD-016`/`TD-018` (headless gizmo math & one undo command per drag), `TD-106` (existing scene/project schemas and `io.github.ldev22live.gdxunity` packages unchanged).

---

## 1. V02 Acceptance Criteria Matrix

| ID | Requirement | Status | Code, Automated Test & Visual Evidence |
|---|---|---|---|
| **`V02-001`** | Refine default isometric orthographic camera navigation (smooth pan/orbit/zoom, **Fit World**, **Fit Selection**) while preserving Top (`Y axis`), Perspective, and 2D camera modes | **MET (Automated + Visual; Human Walkthrough Pending)** | `OrthographicViewInteraction.hovered(...)` anchors mouse-wheel zoom at live hovered pointer coordinates (fixed `(0, 0)` anchor before first click). `ScenePaneFactory` implements `frameWorld()` in both `PerspectivePane` and all orthographic `AxisPane` kinds (`ISOMETRIC`, `Y_AXIS`, `X_AXIS`, `Z_AXIS`). `EditorApplication` wires `ACTION_FIT_WORLD` (`view.fit-world`, `Home`) + Studio top-bar `Fit` button alongside `Fit Selection` (`F`) and 2D `fitWorld()`. Verified across object elevations and `ViewportLayout.split` in `TransformSnapAndV02FlowTest` (`6/6`), `ActionInventoryTest` (`6/6`, 80/80 actions), [`../evidence/v02/v02-studio-terrain-1280x720.png`](../evidence/v02/v02-studio-terrain-1280x720.png), and 2026-12-01 live `fitworld` / `focus` smoke runs. |
| **`V02-002`** | Independent Grid toggle (`G`) and Snap toggle (`X`) with clear UI/shortcut access | **MET (Automated + Visual; Human Walkthrough Pending)** | Added `TransformSnapSettings` (`translationStep=10f`, `rotationStepDegrees=15f`, `scaleStep=0.1f`) and independent `gridVisible` + `snapSettings` in `EditorState`. Wired snapping into `TransformGizmoMath` (2D/3D move/rotate/scale), `GizmoInteractionController`, and `LevelSession.placeObject` (resampling `terrain.heightAt` at snapped X/Z). Registered `ACTION_TOGGLE_SNAP` (`window.toggle-snap`, `X`) and shortcut `G` on `ACTION_TOGGLE_GRID`, plus Studio top-bar `Grid` and `Snap` (`"bar"`) toggles. Verified in `TransformSnapAndV02FlowTest` (`6/6`), `LevelEditingTest` (`17/17`, including `shouldSnapPlacedObjectsAndResampleTerrainHeightIndependentlyOfGridVisibility`), `StudioV02RefinementsTest` (`5/5`), and [`../evidence/v02/v02-scale-gizmo-1280x720.png`](../evidence/v02/v02-scale-gizmo-1280x720.png) (`Grid` OFF + `Snap` ON simultaneously). |
| **`V02-003`** | Tighten 7-icon Studio left rail (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`), 3D selection highlighting, Move/Rotate/Scale gizmos, and contextual right `Properties` synchronization | **MET (Automated + Visual; Human Walkthrough Pending)** | `EditorApplication.isStudioSculptTool` lights the `Sculpt` rail icon for all 7 sculpt tools and remembers `lastStudioSculptTool`; choosing `Select`/`Move`/`Rotate`/`Scale` exits level mode and switches `Properties` deterministically to selection `Details`. `SelectionOutlineRenderer` supports `full3D` oriented bounding boxes (including Prefab combined bounds) in Isometric & Axis panes (`ScenePaneFactory.AxisPane`). `TransformGizmoRenderer` fixed `MOVE_PLANE_XY` and `ROTATE_Z` ring to draw at entity `oz` depth instead of `z = 0`. Live `notifyEntityTransformModified` keeps Inspector fields synced during drags and after undo/redo (`ChangeTransformCommand`, 1 undo entry per drag). Verified in `StudioV02RefinementsTest`, `TransformSnapAndV02FlowTest`, and [`../evidence/v02/v02-move-gizmo-1280x720.png`](../evidence/v02/v02-move-gizmo-1280x720.png), [`../evidence/v02/v02-rotate-gizmo-1280x720.png`](../evidence/v02/v02-rotate-gizmo-1280x720.png), [`../evidence/v02/v02-scale-gizmo-1280x720.png`](../evidence/v02/v02-scale-gizmo-1280x720.png), [`../evidence/v02/v02-studio-1920x1080.png`](../evidence/v02/v02-studio-1920x1080.png). |
| **`V02-004`** | Resolve deferred V01 `LevelPalette` compact brush-control spacing (`Brush Size` / slider gap) | **MET (Automated + Visual; Human Walkthrough Pending)** | Updated `LevelPalette.java` (`COMPACT_LABEL_WIDTH = 74f`, `COMPACT_SLIDER_WIDTH = 104f`). Verified in `StudioV02RefinementsTest` and visually inspected in [`../evidence/v02/v02-studio-terrain-1280x720.png`](../evidence/v02/v02-studio-terrain-1280x720.png) (crisp gap, zero overlap/overflow). |
| **`V02-005`** | Resolve deferred V01 `PlayersPanel` horizontal overflow inside compact `World Settings → Players` sub-tab | **MET (Automated + Visual; Human Walkthrough Pending)** | Added 5-arg compact vertical-stacking constructor (`COMPACT_WIDTH = 228f`, `COMPACT_NUMBER_WIDTH = 44f`) to `PlayersPanel.java` while preserving the 4-arg `WORLD` constructor; wrapped in vertical-only `ScrollPane` in `EditorApplication.java`. Verified in `StudioV02RefinementsTest` and [`../evidence/v02/v02-players-compact-1280x720.png`](../evidence/v02/v02-players-compact-1280x720.png) (zero horizontal scrollbar). |
| **`V02-006`** | Refine single-pane isometric viewport corner overlay (`Isometric < > | - Max x` chip in `MultiViewportArea`) | **MET (Automated + Visual; Human Walkthrough Pending)** | Added `MultiViewportArea.setCompactSinglePaneOverlay(boolean)` enabled in `STUDIO`: omits duplicated view name, `Max`, and `x` on a single non-maximized pane, rendering unobtrusive `< > | -` controls with tooltips while restoring full multi-pane headers on split. Verified in `StudioV02RefinementsTest` and all 6 Studio captures in [`../evidence/v02/`](../evidence/v02/). |
| **`V02-007`** | Real-input headless & integration tests verifying snapping, hovered pointer zoom, gizmo drags/undo, elevation framing, viewport splitting, terrain placement snapping, workspace/Play-Stop preservation, and contract persistence | **MET (Automated)** | `TransformSnapAndV02FlowTest` (**6/6** in `editor-core`, expanded 2026-12-01 with elevation/split-viewport framing and Phase 5 full position+rotation+scale persistence + Inspector + desktop/web `LocalProjectStore` interoperability), `LevelEditingTest` (**17/17** in `editor-terrain`, expanded 2026-12-01 with snapped terrain placement independent of Grid visibility), `StudioV02RefinementsTest` (**5/5** in `editor-desktop`), and `ProjectContractTest` (**10/10** in `editor-core`); all passing. |

---

## 2. Commands Run, Exit Codes & Per-Module Test Counts

### Java Gradle Test & Build Verification (Final Audit: 2026-12-01)
- **Commands (Normal Verification Mode, zero audit-update env vars):**
  ```powershell
  .\gradlew.bat :editor-core:test --max-workers=1 --console=plain
  .\gradlew.bat :editor-terrain:test --max-workers=1 --offline --console=plain
  ```
- **Exit Codes:** `0` (`BUILD SUCCESSFUL`). XML reports parsed directly across all 24 Gradle modules (`engine-core` `2026-12-01T05:18Z`, `editor-core` `2026-12-01T08:38Z`, `editor-terrain` `2026-12-01T08:05Z`, `engine-desktop` `2026-12-01T05:24Z`, `editor-desktop` `2026-12-01T05:40Z`).
- **Normal Verification Mode:** Verified with `GDXUNITY_UPDATE_AUDIT` unset and without `-x generateAssetList`; `assets/assets.txt` remained untouched (`mtime 2026-12-01 07:43:58`, SHA-256 `86A1BC99D557757AFAFBB989942B7241D1363C1C7BC2823975142BAED1EC2D3F`, `7,459` unique ordinal-sorted forward-slash entries).
- **Key Verified Suites (Normal Mode, 0 Failures):** `ProjectContractTest` (`10/10`), `JourneyInteropTest` (`2/2`), `AssetSupportMatrixTest` (`6/6`), `SampleInventoryTest` (`10/10`), `SampleMigrationsTest` (`5/5`), `EditabilityAuditTest` (`8/8`), `TemplateAuditTest` (`5/5`), `TemplateMatrixTest` (`14/14`), `ActionInventoryTest` (`6/6`), `WebUxContractTest` (`4/4`), `BackendSupportMatrixTest` (`4/4`), `ThirdPartyAssetsTest` (`2/2`), `TransformSnapAndV02FlowTest` (`6/6`), `LevelEditingTest` (`17/17`), `StudioV02RefinementsTest` (`5/5`), `StudioShellLayoutTest` (`3/3`). All **62** documentation-dependent tests (46 previously passing + 16 fixed audit tests) pass cleanly.

| Module | Before (`dd39218` + V01) | After (Tech Debt + V02 Final) | Suites | Passed | Failed | Errors | Skipped | Delta / Notes |
|---|---:|---:|---:|---:|---:|---:|---:|---|
| `engine-core` | 61 / 0 fail | **61 / 0 fail** | 11 | 61 | 0 | 0 | 0 | Green (`2026-12-01`) |
| `engine-scene` | 269 / 0 fail | **269 / 0 fail** | 40 | 269 | 0 | 0 | 0 | Green |
| `engine-render` | 213 / 0 fail | **213 / 0 fail** | 34 | 213 | 0 | 0 | 0 | Green |
| `engine-terrain` | 47 / 0 fail | **47 / 0 fail** | 8 | 47 | 0 | 0 | 0 | Green |
| `engine-desktop` | 175 / 0 fail | **175 / 0 fail** | 39 | 175 | 0 | 0 | 0 | `BackendSupportMatrixTest` `4/4` green (`2026-12-01`) |
| `editor-core` | 672 / 0 fail (1 skip) | **679 / 0 fail (1 skip)** | 99 | 679 | 0 | 0 | 1 | `+7` new tests (`TransformSnapAndV02FlowTest` 6 + `ProjectContractTest` 1); 1 expected Linux POSIX skip on Windows |
| `editor-terrain` | 72 / 0 fail | **73 / 0 fail** | 12 | 73 | 0 | 0 | 0 | `+1` new test (`LevelEditingTest` 17/17 with snapped placement independent of Grid) |
| `editor-desktop` | 225 pass / **4 fail** | **234 / 0 fail** | 58 | 234 | 0 | 0 | 0 | All 4 `BUG-001`–`BUG-004` fixed + `+5` new `StudioV02RefinementsTest` |
| 16 unchanged Java modules (`dd39218`) | 936 / 0 fail | **936 / 0 fail** | 125 | 936 | 0 | 0 | 0 | Unmodified since `dd39218` |
| **Total Java (24 modules)** | 2,670 pass / 4 fail / 1 skip | **2,687 pass / 0 fail / 1 skip** | **426** | **2,687** | **0** | **0** | **1** | **2,688 total tests, 0 failures, 0 errors** |

### Web (`engine-babylon`) Contract & Unit Verification
- Verified unchanged (`git diff --stat -- engine-babylon fixtures` empty since prior green run).
- `npx tsc --noEmit` → **Exit `0`** (0 TypeScript errors).
- `node node_modules/vitest/vitest.mjs run --maxWorkers=1` → **Exit `0`** (**50/50 test files, 567/567 tests passed**).
- Playwright Chromium E2E (`worldJourney.spec.ts`): screenshot output paths updated to `docs/consolidated-urgameforge/evidence/alpha-a14/`; last executed at `dd39218` (`1/1` PASS).

---

## 3. Live Desktop Visual Smoke Verification (`1280x720` & `1920x1080`)

All 7 preserved captures in [`../evidence/v02/`](../evidence/v02/) plus 2 additional 2026-12-01 acceptance smoke runs (`action-rpg-valley-3d.json` at `1280x720` with `Hero` Move + Fit World + Snap ON + Grid OFF, and `landscape-cc0-terrain-3d.json` at `1920x1080` with `Cabin` Rotate + Fit Selection + Snap ON) were produced by launching `editor-desktop/build/install/ForgeroomEditor/lib/*` with `--smoke-test=45`, verified **exit `0`** and **0 Output Log errors**, and visually inspected directly.

> [!IMPORTANT]
> Automated screenshots and agent-driven smoke launches verify layout, rendering, gizmos, outlines, and zero runtime errors, **not** human interactive mouse/keyboard ergonomics. Human walkthrough items `V01-M01`..`V01-M07` and `V02-M01`..`V02-M06` remain **MANUALLY NOT VERIFIED**.

| Capture | Resolution | Layout / Scenario | Observed Result |
|---|---|---|---|
| [`v02-studio-terrain-1280x720.png`](../evidence/v02/v02-studio-terrain-1280x720.png) | `1280x720` | `STUDIO`, `Terrain:Paint`, `Grid` ON, `Snap` OFF | `59.4%` viewport share; crisp `Brush Size` spacing (`V02-004`); `< > \| -` compact corner overlay (`V02-006`); `Grid` / `Snap` / `Fit` / `Isometric` top-bar controls cleanly aligned. |
| [`v02-move-gizmo-1280x720.png`](../evidence/v02/v02-move-gizmo-1280x720.png) | `1280x720` | `STUDIO`, `Hero` selected, `Move` tool, `Grid` ON, `Snap` ON | Move gizmo centered on `Hero` at `(0, 70.8, 1500)` with planar quads at Z; `DETAILS` panel synchronized to `Hero`. |
| [`v02-rotate-gizmo-1280x720.png`](../evidence/v02/v02-rotate-gizmo-1280x720.png) | `1280x720` | `STUDIO`, `Hero` selected, `Rotate` tool | Rotate X/Y/Z rings centered at entity Z `(0, 70.8, 1500)` + orange 3D oriented bounding box outline (`SelectionOutlineRenderer`). |
| [`v02-scale-gizmo-1280x720.png`](../evidence/v02/v02-scale-gizmo-1280x720.png) | `1280x720` | `STUDIO`, `Crate` selected, `Scale` tool, `Grid` OFF, `Snap` ON | Scale gizmo + orange 3D selection box on `Crate`; demonstrates independent `Grid` OFF + `Snap` ON (`V02-002`); `DETAILS` synced. |
| [`v02-players-compact-1280x720.png`](../evidence/v02/v02-players-compact-1280x720.png) | `1280x720` | `STUDIO`, `World Settings → Players` (`action-rpg-valley-3d.json`) | Compact vertical-stacking `PlayersPanel` renders cleanly with **zero horizontal overflow or horizontal scrollbar** (`V02-005`). |
| [`v02-studio-1920x1080.png`](../evidence/v02/v02-studio-1920x1080.png) | `1920x1080` | `STUDIO`, `Cabin` selected, `Move` tool | `1432x933` viewport (`66.0%` share); `Cabin` 3D bounding-box outline + Move gizmo + synchronized `DETAILS` panel. |
| [`v02-world-fallback-1280x720.png`](../evidence/v02/v02-world-fallback-1280x720.png) | `1280x720` | `WORLD` fallback (`GDXUNITY_EDITOR_LAYOUT=world`) | `84.7%` viewport share; `TD-107` `WORLD` fallback preserved intact. |

---

## 4. Diff Review (Modified & Added Files)

- **`editor-core`:** `TransformSnapSettings.java` (new), `EditorState.java`, `TransformGizmoMath.java`, `GizmoInteractionController.java`, `OrthographicViewInteraction.java`, `CapabilityPolicy.java` (`BUG-004`), `TransformSnapAndV02FlowTest.java` (new, 6 tests), `ProjectContractTest.java`.
- **`editor-terrain`:** `LevelSession.java`, `LevelEditingTest.java` (+1 snapped placement test).
- **`editor-desktop`:** `EditorApplication.java`, `LevelPalette.java`, `PlayersPanel.java`, `MultiViewportArea.java`, `ScenePaneFactory.java`, `SelectionOutlineRenderer.java`, `TransformGizmoRenderer.java`, `StudioV02RefinementsTest.java` (new, 5 tests), `ActionInventoryTest.java`, plus 8 `DEBT-002` / `BUG-001`–`BUG-003` test path/rule updates.
- **`engine-desktop` & root `build.gradle`:** `build.gradle` (`DEBT-001`), `engine-desktop/build.gradle` & `BackendSupportMatrixTest.java` (`DEBT-002`).
- **`engine-babylon`:** `e2e/worldJourney.spec.ts` (`DEBT-002` screenshot paths).
- **Authoritative Docs (`docs/consolidated-urgameforge/`):** Updated `todo-list.md`, `project-status.md`, `agent-handover.md`, `milestone-roadmap.md`, `known-issues.md`, `feature-matrix.md`, `testing-strategy.md`, `documentation-migration.md`, `milestones/v01-v09-visual-transformation.md`, `specifications/performance-baselines.md`, `reports/world-first-ux-audit.md`; preserved 7 captures in `evidence/v02/` and updated 2 reports in `reports/`.
- **Pre-existing Uncommitted V01 & Unrelated UrConnex Files:** All existing uncommitted changes preserved cleanly; out-of-scope UrConnex files untouched.

---

## 5. Human Interactive Acceptance Checklist (`V01-M01`–`V01-M07` & `V02-M01`–`V02-M06`)

### Supported Desktop Launch Commands (PowerShell)

- **Working Directory:** `C:\Users\lorean.devries\Documents\playground\gdx-unity`
- **Required Java Version:** Java 21 LTS (`sourceCompatibility = 21`, Gradle toolchain Eclipse Adoptium `21.0.11+10-LTS`)
- **Gradle Launch (Primary Representative Scene — Terrain, Hero, Crate, Boulders/Animals across elevations `17.9`–`101.5`, Players/Rules):**
  ```powershell
  .\gradlew.bat :editor-desktop:run --args="--project . --scene samples/action-rpg-valley-3d.json"
  ```
- **Gradle Launch (Building / Cabin & Multi-Elevation Forest/Rocks Scene — `-222.8` to `444.1`):**
  ```powershell
  .\gradlew.bat :editor-desktop:run --args="--project . --scene samples/landscape-cc0-terrain-3d.json"
  ```
- **Optional Environment Overrides:** `$env:GDXUNITY_EDITOR_WINDOW = "1280x720"` or `"1920x1080"`; `$env:GDXUNITY_EDITOR_LAYOUT = "world"` to test `TD-107` fallback.

### V01 Human Walkthrough Checklist (`MANUALLY NOT VERIFIED`)

| ID | Exact Interaction Steps | Shortcuts | Expected Behavior & Visual Result | Failure Conditions | Existing Evidence | Owner Status |
|---|---|---|---|---|---|---|
| **`V01-M01`** | Launch desktop editor; inspect OS title bar and top-left app header; open `action-rpg-valley-3d.json` and check header title. | — | Title bar displays `<scene> - urGameForge` (`Untitled - urGameForge` on new scene); header displays logo + `urGameForge / <world>`, `Create`, Undo/Redo/Save, circular green `Play`, `Project \| Settings`. | Legacy `Forgeroom`/`GdxUnity` visible in title/header, or scene fails to load. | `evidence/v01/studio-landscape-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V01-M02`** | Resize window between `1280×720` and `1920×1080`; click `Terrain`, `Objects`, `Buildings`, and `Characters` tabs and scroll `Properties`. | — | Right `Properties` panel adapts cleanly with zero clipped text, overlapping widgets, or horizontal overflow at both resolutions. | Horizontal clipping, unreadable controls, or broken layout at `1280×720` or `1920×1080`. | `evidence/v01/studio-landscape-{1280x720,1920x1080}.png` | **MANUALLY NOT VERIFIED** |
| **`V01-M03`** | Click `×` in the `Properties` header to collapse; inspect viewport dominance; click `Properties: off` in status bar (or a top tool tab) to restore. | — | Inspector collapses in one click (`>= 70%` viewport share at `1280×720`, measured `79.0%`); status bar updates to `Properties: off` and restores to `Properties: auto`. | Inspector fails to hide/restore or viewport share stays cramped. | `evidence/v01/studio-landscape-collapsed-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V01-M04`** | Click top `Assets`, `Layers`, `Scripts` tabs and toggle bottom `Assets \| Layers \| Console` links in various orders. | — | Top tabs and bottom links stay synchronized on one shared `PanelLayout` state; no duplicate panels open. | Desynced active highlights or duplicate drawers appearing simultaneously. | `EditorDrawersTest`, `evidence/v01/studio-landscape-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V01-M05`** | Hover over the muted `AI Assistant` tab and click it. | — | Tab appears clearly disabled; tooltip and status bar honestly explain `A18`/`A19` pending; no crash or fake chat box opens. | Crash, silent no-op without explanation, or misleading active prompt UI. | `evidence/v01/studio-landscape-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V01-M06`** | Click all 7 left-rail icons (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`); then open `Settings → Panels → Switch Studio / World Layout`, verify `WORLD` fallback, and switch back to `STUDIO`. | `Q`/`W`/`E`/`R` | All 7 rail icons highlight cleanly; `TD-107` `WORLD` fallback renders intact (`~84.7%` viewport) and switches back without losing scene/selection. | Missing icon highlight, stuck mode, or lost scene state on layout switch. | `evidence/v01/studio-fallback-world-1280x720.png`, `evidence/v02/v02-world-fallback-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V01-M07`** | Open `Objects` search field and `Properties` numeric/text fields; type `w`, `e`, `r`, `f`, `g`, `x`, `Home`. | `W`/`E`/`R`/`F`/`G`/`X`/`Home` | Characters type normally into the focused text box; global tool/camera shortcuts do NOT fire while typing. | Typing switches tools, toggles grid/snap, or reframes camera. | `StudioShellLayoutTest` | **MANUALLY NOT VERIFIED** |

### V02 Human Walkthrough Checklist (`MANUALLY NOT VERIFIED`)

| ID | Exact Interaction Steps | Shortcuts | Expected Behavior & Visual Result | Failure Conditions | Existing Evidence | Owner Status |
|---|---|---|---|---|---|---|
| **`V02-M01`** | In `action-rpg-valley-3d.json` and `landscape-cc0-terrain-3d.json`: hover off-center and scroll wheel; pan with middle/right drag; quarter-turn with `<` / `>`; click `Fit` / press `Home`; select low (`Valley Fox`/`Cabin`) and high (`Ridge Boulder`/`Pine 8`) entities and press `F`; switch camera dropdown across `Isometric`, `Y axis`, `X axis`, `Z axis`, `Perspective`, and 2D mode. | Wheel, Middle/Right drag, `Home`, `F` | Zoom stays anchored under hovered cursor without prior click; panning/turning is smooth; `Home`/`Fit` frames full world; `F` centers accurately on each entity's 3D elevation; all camera modes remain usable. | Zoom jumps to origin, wrong elevation targeting, broken Fit World, or stuck camera mode. | `TransformSnapAndV02FlowTest`, `evidence/v02/v02-studio-terrain-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V02-M02`** | Toggle `Grid` (`G`) and `Snap` (`X`) independently (test Grid OFF + Snap ON, Grid ON + Snap OFF); drag Move, Rotate, and Scale gizmos; place a prefab onto terrain (`Objects → Place`) with Snap ON and OFF. | `G`, `X` | Grid visibility and snapping toggle independently; snapped gizmo drags step cleanly by `10` units / `15°` / `0.1` scale; snapped object placement snaps X/Z to 10-unit grid and resamples terrain height even with Grid OFF. | Hiding grid disables snapping, wrong snap increments, or floating placed objects. | `TransformSnapAndV02FlowTest`, `LevelEditingTest`, `evidence/v02/v02-scale-gizmo-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V02-M03`** | Select `Hero`, `Crate`, and `Cabin` in Isometric view; activate Move (`W`), Rotate (`E`), and Scale (`R`); drag X/Y/Z axes, planar quads, and rotation rings while watching `Properties → DETAILS`; press `Ctrl+Z` and `Ctrl+Y`. | `Q`, `W`, `E`, `R`, `Ctrl+Z`, `Ctrl+Y` | Orange 3D oriented bounding box hugs selected entity; gizmo handles/rings draw at entity Z depth (not `z=0`); Inspector transform values update live during drag and on undo/redo; exactly one undo entry per completed drag. | Flat 2D outline in isometric, gizmo displaced to `z=0`, stale Inspector, or multi-step undo per drag. | `evidence/v02/v02-{move,rotate,scale}-gizmo-1280x720.png`, `v02-studio-1920x1080.png` | **MANUALLY NOT VERIFIED** |
| **`V02-M04`** | Select `Terrain → Sculpt`, switch among Raise/Lower/Smooth/Flatten/Noise/Ramp/Hole, click Move (`W`), then click `Sculpt` rail icon again; inspect `Brush Size` spacing and `World Settings → Players` at `1280×720` and `1920×1080`. | `Q`/`W`/`E`/`R` | `Sculpt` rail icon stays lit for all 7 sculpt tools and restores last-used sculpt tool; transform tools exit terrain mode and open `DETAILS`; crisp `Brush Size` label/slider gap; `Players` stacks vertically with zero horizontal scrollbar. | Sculpt icon unlights or resets tool, `Brush Size` collides with slider, or `Players` overflows horizontally. | `StudioV02RefinementsTest`, `evidence/v02/v02-studio-terrain-1280x720.png`, `v02-players-compact-1280x720.png` | **MANUALLY NOT VERIFIED** |
| **`V02-M05`** | Click `|` and `-` in the bottom-left viewport overlay to split into 2+ panes; verify pane headers, camera navigation, and `Max`/`x`; close panes back to single pane. | — | Single-pane `STUDIO` shows compact `< > \| -` chip; splitting restores full multi-pane headers (`ViewKind`, `Max`, `x`) and independent pane cameras; closing back to 1 pane restores compact `< > \| -`. | Duplicate `Isometric`/`Max`/`x` in single pane, missing headers after split, or broken camera in split pane. | `StudioV02RefinementsTest`, `TransformSnapAndV02FlowTest`, `evidence/v02/v02-*.png` | **MANUALLY NOT VERIFIED** |
| **`V02-M06`** | Select `Crate` or `Cabin`, modify position, rotation, and scale; click `Play` then `Stop` (and test `Customize` → Back to World); save to a test copy, close, and reopen the scene. | `Ctrl+S` | Camera framing, selection, and undo history survive Play/Stop and Customize round trip; saved position, rotation, and scale reload accurately into scene and `Properties → DETAILS`. | Transforms lost on reopen, Play corrupts authored scene, or undo stack wiped by Play/Stop. | `TransformSnapAndV02FlowTest` (`shouldPersistPositionRotationScaleRestoreInspectorAndPreserveProjectContract`) | **MANUALLY NOT VERIFIED** |

---

## 6. Known Limitations & Next Steps

### Known Limitations
1. **Pre-existing `InspectorPanel` 3-column Transform row width at `280px`:** In `DETAILS`, X and Y numeric fields are directly visible while Z sits inside the row's existing inner scroll width at `280px` panel width (logged as minor polish; not a regression).
2. **Windows Sandbox Execution Boundary:** Running `gradlew.bat` / `java.exe` inside the Windows sandbox hangs indefinitely; all Gradle, JDK 21 smoke launches, and Vitest verification runs were executed outside the sandbox with `--max-workers=1`.
3. **Human Walkthrough Pending:** Both `V01-M01`..`V01-M07` and `V02-M01`..`V02-M06` require interactive desktop testing by a human before upgrading status from **IMPLEMENTED / INTEGRATED** to **VERIFIED**.

### Next Steps (Stop at V02 Acceptance Gate)
- **Do not start `V03`** until the owner reviews this report and authorizes proceeding to **`V03` — Terrain Geometry & Tiled PBR Material Splatting (`TD-113`)**.
- **Git Safety Confirmation:** No `git add`, `git commit`, `git push`, `git reset`, `git rebase`, `git clean`, `git stash`, or branch switch was executed during this milestone.
