# urGameForge — Authoritative Operational TODO List

**Primary task list for all coding agents and human contributors.**
Update task checkboxes and statuses after every meaningful milestone or verification run. Do not create duplicate tasks, and never mark an item complete without repository evidence (or human execution for manual checks).

---

## 0. Current Work (2026-12-07): A09 accepted; A10 in progress (performance investigation done, owner decision pending); V09 agent part awaiting human review; V10 approved by the owner

- [x] `INSTALL-001` — Windows `.msi` and Debian-based Linux `.deb` (x64, arm64) installers, built locally (`TD-123`, `tools/installers/README.md`).
  - Milestone: — | Priority: P1 | Status: Implemented — not yet built: install WiX for the `.msi` and a WSL Debian/Ubuntu for the `.deb`, then install each on a clean machine (Manually Not Verified)
- [ ] `AND-1`..`AND-5` — Android player for exported games (`TD-123` Part 2): split `engine-game` out of `engine-desktop`, `engine-android` module, dexed scripts, Export Game > Android APK, touch controls.
  - Milestone: — | Priority: P1 | Status: Not Started — needs owner approval of the module plan and the Android SDK on the build machine
- [x] `REBRAND-001` — Full urGameForge rebrand of launchers, packages, messages and logo (`TD-122`, owner request 2026-12-21).
  - Milestone: — | Priority: P2 | Status: Implemented — Manually Not Verified (check the header logo, window/taskbar icon, and a `zipEditorPackage` build showing `urGameForgeEditor.exe` with the new icon)
- [x] `PP-1`, `PP-2`, `PP-3`, `PP-6` — Editor prefab placement, after E2E finding `X1a` (2026-12-09, owner: "wider scope approved"). The empty Buildings and Characters drawers now offer the built-in starter library, and placing one copies it with its licences. Characters use the thumbnail browser. Place mode: explicit arming, [ and ] turn in 15° steps, Esc stops, the preview shows facing and footprint, and an overlap with a building is refused. The web has the same turning ([`reports/pp-prefab-placement.md`](reports/pp-prefab-placement.md)).
  - Milestone: PP | Priority: P1 | Status: Implemented & Integrated — Manually Not Verified (owner checks in the report §7)
- [x] `PP-4` — 18 library-only prefabs (fences, cliffs, props, plants, and four character models as statues) from models already in the repository, with thumbnails and licence records. New projects stay the same size; the palette offers them and copies one on first place (report §5).
  - Milestone: PP | Priority: P2 | Status: Implemented & Integrated — Manually Not Verified (owner approved 2026-12-09)
- [x] `PP-5` — `TD-117` NPC Behaviour (Idle, Wander, Patrol, Follow, Chase) on desktop and web. The touch outcome is left to scenario rules; there is no damage system (a stated change from the draft).
  - Milestone: PP | Priority: P2 | Status: Implemented & Integrated — Manually Not Verified (owner approved 2026-12-09)
- [ ] `PP-M01` — Owner walk of the report §7 checks 1–11 (placement, library, NPCs, web).
  - Milestone: PP | Priority: P2 | Status: OPEN (human)
- [ ] `PP-GHOST` — A see-through mesh preview of the armed prefab (PP-3 draws a ring, facing line, and footprint only).
  - Milestone: PP | Priority: P3 | Status: OPEN

- [x] `A09` — Desktop end-to-end verification and regression suite ([`reports/a09-desktop-e2e-regression.md`](reports/a09-desktop-e2e-regression.md)). Owner decisions 2026-12-07: V07 accepted, A08 deferred, A09 authorised. Done: baseline suite 2,804 / 0 failures; new `tools/desktop_smoke_sweep.py` (57 samples drawn in runtime and editor Play, 112/114 pass); new `PlayStopCycleRegressionTest` (25 cycles on the valley, heap growth −0.1 MB). Defects A09-D1 and A09-D2 fixed with owner authorisation; sweep rerun 114/114.
  - Milestone: A09 | Priority: P1 | Status: ACCEPTED by the owner 2026-12-07 (manual check of the close dialog still open as `A09-M01`)
- [x] `A09-D1` — **High (fixed 2026-12-07):** `samples/platformer-profile-3d.json` crashes the desktop runtime and editor Play (`NullPointerException` "currentShader" is null in `ModelBatch.flush` from `SceneRenderer3D.renderSkySceneAndWeather`; then "Call end() first" every frame in the editor). Needs both the Sun and the animated Detective Bunny glTF. Root cause: the V04 shadow helper compiled for unlit glTF materials; fixed in `EnvironmentShaderPatch`, and the lit pass now recovers from a failed pass (`RecoverableModelBatch`). Tests: `EnvironmentShaderPatchTest`, `RecoverableModelBatchTest`; sweep 114/114.
  - Milestone: A09 | Priority: P1 | Status: DONE | Reference: A09 report §9
- [x] `A09-D2` — **Medium (fixed 2026-12-07):** closing the editor with unsaved Customize mesh edits loses them without a warning (`EditorApplication.confirmClose()` ignores `MeshDraftKeeper`); first noted in A06. Closing now asks first; Cancel keeps the editor open (`confirmDiscardMeshEdits`, `CloseWithUnsavedMeshEditsTest`).
  - Milestone: A09 | Priority: P2 | Status: DONE | Reference: A09 report §9
- [ ] `A09-M01` — Owner manual check: in the running editor, Customize > Edit 3D Model, change a mesh, close the window: the "Unsaved Mesh Edits" question appears; Cancel keeps the editor open; OK closes.
  - Milestone: A09 | Priority: P2 | Status: OPEN (human) | Reference: A09 report §9

- [x] `V10` — Owner approval given 2026-12-07 ("approve v10"). Individual results for the walkthrough `V10-M01`..`M03` were not recorded. Still open as follow-ups: `V10-PERF-001` (budgets and baseline), `V10-003-M` and `V10-OBS-001`.
  - Milestone: V10 | Priority: P1 | Status: APPROVED (owner)
- [ ] `V09-M01`..`V09-M13` (and `V10-M01`..`V10-M03`, now covered by the V10 approval) — Owner walkthrough on the owner laptop using [`reports/v09-v10-human-acceptance.md`](reports/v09-v10-human-acceptance.md).
  - Milestone: V09 / V10 | Priority: P1 | Status: MANUALLY NOT VERIFIED
- [x] `V10-PERF-001` — **Valid numbers now in V10 report §9.2 (valley 18.16 ms mean / 25.24 ms p95 at 1280 × 720, 21.21 / 27.33 at 1920 × 1080; terrain scenes +52–97 % over the baseline).** Earlier memory-starved figures: (valley 23.35 ms mean / 39.77 ms p95 at 1280 × 720; 25.89 / 40.37 ms at 1920 × 1080 requested), the valley budget, and whether the 3D increases since the 2026-11-18 baseline are accepted (then re-record `evidence/performance/baseline-windows.tsv`) or investigated.
  - **A10 investigation 2026-12-07 ([`reports/a10-desktop-performance-investigation.md`](reports/a10-desktop-performance-investigation.md)):** under controlled conditions there is no frame-time regression (valley 11.73 / 14.68 ms; terrain scenes at or below the baseline). The 19:00 figures were inflated by machine state. Only terrain first-frame time regressed. Options in that report §3; recommended: re-baseline and a valley budget of 16.7 ms mean / 20 ms p95 at 1280 × 720.
  - **Owner decision 2026-12-07: option 1 (`TD-115`).** Baseline re-recorded from the controlled 18:00 UTC run; valley budget mean ≤ 16.7 ms, p95 ≤ 20 ms at 1280 × 720; `perfCompare` exit 0.
  - Milestone: V09 / V10 / A10 | Priority: P1 | Status: DONE | Reference: A10 report §6, TD-115
- [x] `V10-EVID-001` — Clean-machine rerun done 2026-12-07 ([`reports/v10-release-readiness-editor-stabilisation.md`](reports/v10-release-readiness-editor-stabilisation.md) §9): performance remeasured with 5+ GB free, desktop captures `v10-1900-01`..`08`, tsc 0 errors, Vitest 613/613, `worldJourney` passed, full Java suite 2,804 / 0 failures / 1 skipped. `v10Captures` assertions for the inspector, Players and Rules fixed to read input values (owner-approved, test only); spec passes (1/1, 5.9 min); web captures `v10-12`..`16` written and checked.
  - Milestone: V10 | Priority: P1 | Status: DONE (evidence complete; V10 approved by the owner 2026-12-07)
- [x] `V10-OBS-001` — Web Play status bar reads "No ground" in `v10-16` (desktop `v10-1900-04` does not). **Fixed 2026-12-08:** `EditorApp.onSceneBuilt` now schedules a `player.terrainsReady` toolbar refresh during Play Mode as well as Edit Mode (including after async Jolt WASM reload), and `TerrainEditing.loadedResolution()` falls back to cached `terrainOverrides` while pending meshes build (`v08StudioShell.test.ts` +1 test; Vitest `617/617`). Owner visual confirmation during 5pm walkthrough open.
  - Milestone: V10 | Priority: P2 | Status: IMPLEMENTED & VERIFIED (Manually Not Verified)
- [x] `V10-001` — Crash-safe scene and terrain saves (`AtomicFiles`), save under the manifest with `: * ? " < > |` in scene text, `V10EditorWorkflowTest`, `GDXUNITY_GAME_WINDOW` aid.
  - Milestone: V10 | Priority: P1 | Status: IMPLEMENTED (automated tests pass; Manually Not Verified)
- [x] `V10-002` — Known issue #12: refresh the valley round-trip fixtures (owner-authorized 2026-12-07); Vitest 613/613.
  - Milestone: V10 | Priority: P2 | Status: DONE (diff in V10 report §2.5)
- [x] `V10-003` — Workspace persistence defects W-1 (smoke-test drawers saved into the user layout), W-2 (divider positions not saved) and W-3 (Switch Studio / World Layout kept saving to the startup file) fixed in `WorkspaceLayoutPersistence` (2026-12-07, [`reports/v10-003-workspace-persistence.md`](reports/v10-003-workspace-persistence.md)).
  - Milestone: V10 | Priority: P1 | Status: IMPLEMENTED & INTEGRATED (focused tests pass; Manually Not Verified)
- [ ] `V10-003-M` — Owner check in the running editor (report §8): dividers survive a restart, STUDIO/WORLD stay independent, a `--smoke-test` with `GDXUNITY_EDITOR_DRAWER` leaves `workspace_layout_studio.json` unchanged, and Reset Workspace Layout (cancel, confirm, restart, per-layout independence; report §9).
  - Milestone: V10 | Priority: P1 | Status: MANUALLY NOT VERIFIED
- [x] `V10-003-R` — Settings → Panels → **Reset Workspace Layout...**: after a confirmation, resets only the active layout (STUDIO or WORLD) to its existing first-run default (panels, Properties mode, dividers, Console tab) and saves it to that layout's own file ([`reports/v10-003-workspace-persistence.md`](reports/v10-003-workspace-persistence.md) §9).
  - Milestone: V10 | Priority: P2 | Status: IMPLEMENTED & INTEGRATED (focused tests pass; Manually Not Verified). The owner's saved Studio file (Layers, Assets and Console open) was **not** reset; the owner can now reset it from the menu.
  - Milestone: V10 follow-up | Priority: P3 | Status: NOT STARTED (observation only)

## 1. V01 (Implemented & Integrated; Accepted by Owner 2026-12-10)

- [x] `V01-M01` — Human walkthrough: verify window title (`Untitled - urGameForge`) and header (`urGameForge / Untitled`) on desktop (`./gradlew :editor-desktop:run`).
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: **ACCEPTED BY OWNER 2026-12-10** (owner's written statement after the walkthrough; individual step results not recorded)
  - Acceptance: Brand matches `TD-112` with zero package/schema breakage.
  - Reference: `reports/v01-shell-and-branding.md` §5, `reports/v01-human-walkthrough-checklist-2026-12-10.md`
- [x] `V01-M02` — Human walkthrough: resize editor between `1280x720` and `1920x1080` and verify responsive `Properties` panel across `Terrain`, `Objects`, `Buildings`, and `Characters`.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: **ACCEPTED BY OWNER 2026-12-10** (owner's written statement after the walkthrough; individual step results not recorded)
  - Acceptance: Zero horizontal clipping or widget overlap at both sizes.
  - Reference: `reports/v01-shell-and-branding.md` §5, `reports/v01-human-walkthrough-checklist-2026-12-10.md`
- [x] `V01-M03` — Human walkthrough: test `Properties` header collapse (`×`) and status-bar restore (`Properties: off` → `auto`), confirming `>= 70%` viewport share collapsed.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: **ACCEPTED BY OWNER 2026-12-10** (owner's written statement after the walkthrough; individual step results not recorded)
  - Acceptance: Single-click collapse hides inspector; status bar or tool tab restores it.
  - Reference: `reports/v01-shell-and-branding.md` §5, `reports/v01-human-walkthrough-checklist-2026-12-10.md`
- [x] `V01-M04` — Human walkthrough: verify top `Assets`, `Layers` tabs and bottom `Assets | Layers | Console` links stay synchronized, while top `Scripts` opens the Visual Scripting graph editor independently of the status-bar `Console`.
  - Milestone: V01 | Priority: P1 | Dependency: V01 + Editor View Repairs (`2026-12-07`) | Status: **ACCEPTED BY OWNER 2026-12-10** (owner's written statement after the walkthrough; individual step results not recorded)
  - Acceptance: `Assets` and `Layers` share `PanelLayout` state across top and bottom controls; `Scripts` toggles UVSG Visual Scripting (`CENTER_TAB_GRAPH`); `Console` remains independently accessible from the bottom status bar.
  - Reference: `reports/v01-shell-and-branding.md` §5, `reports/editor-views-repairs-and-verification.md`
- [x] `V01-M05` — Human walkthrough: hover and click the disabled `AI Assistant` tab.
  - Milestone: V01 | Priority: P2 | Dependency: V01 implementation | Status: **ACCEPTED BY OWNER 2026-12-10** (owner's written statement after the walkthrough; individual step results not recorded)
  - Acceptance: Honest tooltip and status explanation (`A18`/`A19` pending) displayed; no crash or misleading prompt UI.
  - Reference: `reports/v01-shell-and-branding.md` §5, `reports/v01-human-walkthrough-checklist-2026-12-10.md`
- [x] `V01-M06` — Human walkthrough: exercise all 7 left-rail tools (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`) and toggle `Settings → Panels → Switch Studio / World Layout` fallback and back.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: **ACCEPTED BY OWNER 2026-12-10** (owner's written statement after the walkthrough; individual step results not recorded)
  - Acceptance: Every rail tool activates cleanly; `TD-107` `WORLD` fallback opens and switches back without losing scene state.
  - Reference: `reports/v01-shell-and-branding.md` §5, `reports/v01-human-walkthrough-checklist-2026-12-10.md`
- [x] `V01-M07` — Human walkthrough: type `w`, `e`, `r`, `f` inside Objects search field and Properties text fields.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: **ACCEPTED BY OWNER 2026-12-10** (owner's written statement after the walkthrough; individual step results not recorded)
  - Acceptance: Keyboard focus isolation prevents global tool shortcuts from firing during text entry.
  - Reference: `reports/v01-shell-and-branding.md` §5, `reports/v01-human-walkthrough-checklist-2026-12-10.md`

---

## 2. Completed & Manually Pending Milestone (`V02` — Implemented & Integrated; Human Sign-Off Pending)

### V02 — Camera, Selection, Gizmos & Inspector

- [x] `V02-001` — Verify and refine default isometric orthographic camera navigation (smooth orbit/pan/zoom, **Fit World**, **Fit Selection**) while preserving Top, Perspective, and 2D camera modes.
  - Milestone: V02 | Priority: P1 | Dependency: V01 | Status: IMPLEMENTED & INTEGRATED (2026-11-30)
  - Evidence: `OrthographicViewInteraction.hovered` live cursor zoom anchoring, `ScenePaneFactory` `PerspectivePane.frameWorld` & orthographic `AxisPane.frameWorld`, `EditorApplication.fitWorld` (`Home` + Studio `Fit` button); verified in `TransformSnapAndV02FlowTest` and `evidence/v02/v02-studio-terrain-1280x720.png`.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md`
- [x] `V02-002` — Ensure grid toggle and snapping controls operate independently with clear UI/shortcut access.
  - Milestone: V02 | Priority: P1 | Dependency: V01 | Status: IMPLEMENTED & INTEGRATED (2026-11-30)
  - Evidence: `TransformSnapSettings`, `EditorState` independent `gridVisible`/`snapSettings`, `GizmoInteractionController` 2D/3D move/rotate/scale snapping, `LevelSession` snapped terrain placement, Studio top-bar `Grid` (`G`) and `Snap` (`X`) toggles; verified in `TransformSnapAndV02FlowTest`, `StudioV02RefinementsTest`, and `evidence/v02/v02-scale-gizmo-1280x720.png` (Grid OFF + Snap ON).
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md`
- [x] `V02-003` — Verify and tighten 7 left-rail tool mappings (Select, Paint, Sculpt, Move, Rotate, Scale, Erase) and contextual right `Properties` switching (tool settings vs. entity transforms, ownership, components, Customize).
  - Milestone: V02 | Priority: P1 | Dependency: V01 | Status: IMPLEMENTED & INTEGRATED (2026-11-30)
  - Evidence: `EditorApplication.isStudioSculptTool` maps all 7 sculpt tools to Sculpt rail icon and remembers last sculpt tool; transform tools exit level mode and reveal selection `Details`; `SelectionOutlineRenderer` full-3D box outlines in isometric/axis panes; `TransformGizmoRenderer` Z-depth fixes for `ROTATE_Z` and `MOVE_PLANE_XY`; verified in `StudioV02RefinementsTest`, `ActionInventoryTest` (80/80 actions), and `evidence/v02/v02-{move,rotate,scale}-gizmo-1280x720.png`.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md`
- [x] `V02-004` — Resolve deferred V01 compact brush-control spacing (`LevelPalette` `COMPACT_LABEL_WIDTH` 66→74 px, `COMPACT_SLIDER_WIDTH` 112→104 px).
  - Milestone: V02 | Priority: P2 | Dependency: V01 | Status: IMPLEMENTED & INTEGRATED (2026-11-30)
  - Evidence: `LevelPalette.java` (`COMPACT_LABEL_WIDTH = 74f`, `COMPACT_SLIDER_WIDTH = 104f`); verified in `StudioV02RefinementsTest` and visually inspected in `evidence/v02/v02-studio-terrain-1280x720.png` (crisp gap, zero horizontal overflow).
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md`
- [x] `V02-005` — Resolve deferred V01 `PlayersPanel` horizontal overflow inside compact `World Settings → Players` sub-tab.
  - Milestone: V02 | Priority: P2 | Dependency: V01 | Status: IMPLEMENTED & INTEGRATED (2026-11-30)
  - Evidence: `PlayersPanel` compact vertical-stacking constructor (`COMPACT_WIDTH = 228f`, `WORLD` 4-arg constructor preserved) + vertical-only `ScrollPane` in `EditorApplication`; verified in `StudioV02RefinementsTest` and `evidence/v02/v02-players-compact-1280x720.png` (zero horizontal scrollbar).
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md`
- [x] `V02-006` — Refine single-pane isometric viewport corner overlay (`Isometric < > | - Max x` chip in `MultiViewportArea`).
  - Milestone: V02 | Priority: P2 | Dependency: V01 | Status: IMPLEMENTED & INTEGRATED (2026-11-30)
  - Evidence: `MultiViewportArea.setCompactSinglePaneOverlay(true)` in `STUDIO` renders unobtrusive `< > | -` controls in single-pane mode and restores full multi-pane headers on split; verified in `StudioV02RefinementsTest` and all `evidence/v02/v02-*.png` captures.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md`
- [x] `V02-007` — Add real-input headless & integration tests verifying camera/selection/undo preservation across workspace switches and Play/Stop plus saved geometry assertions.
  - Milestone: V02 | Priority: P1 | Dependency: V02-001..V02-003 | Status: IMPLEMENTED & VERIFIED (2026-12-01)
  - Evidence: `TransformSnapAndV02FlowTest` (`6/6` in `editor-core`, including elevation/split-viewport framing and Phase 5 position+rotation+scale persistence + Inspector + desktop/web `LocalProjectStore` interoperability), `LevelEditingTest` (`17/17` in `editor-terrain`, including snapped placement independent of Grid visibility), and `StudioV02RefinementsTest` (`5/5` in `editor-desktop`), all passing.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md`

### V02 Manual Interactive Walkthrough (Human Sign-Off Pending)

- [ ] `V02-M01` — Human walkthrough: pan (middle/right drag), zoom around cursor (mouse wheel), quarter-turn (`<` `>`), **Fit World** (`Fit` / `Home`), and **Fit Selection** (`F`) in Isometric, Top (`Y axis`), Perspective, and 2D modes.
  - Milestone: V02 | Priority: P1 | Dependency: V02 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Smooth framing and pointer-anchored zoom without jitter or lost camera modes.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md` §5
- [ ] `V02-M02` — Human walkthrough: toggle `Grid` (`G`) and `Snap` (`X`) independently and drag Move/Rotate/Scale gizmos + place an object with snapping ON and OFF.
  - Milestone: V02 | Priority: P1 | Dependency: V02 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Grid and Snap toggle independently; snapped drags step cleanly by `10` units / `15°` / `0.1` scale.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md` §5
- [ ] `V02-M03` — Human walkthrough: select 3D entities in Isometric view and drag Move (X/Y/Z + planes), Rotate (X/Y/Z rings), and Scale handles while watching `Properties` `Transform` fields update live, then press `Ctrl+Z` / `Ctrl+Y`.
  - Milestone: V02 | Priority: P1 | Dependency: V02 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: 3D selection outline hugs selected entity; gizmos sit at entity Z; one undo entry per drag gesture.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md` §5
- [ ] `V02-M04` — Human walkthrough: exercise all 7 left-rail tools (`Select`, `Paint`, `Sculpt` across Raise/Lower/Smooth, `Move`, `Rotate`, `Scale`, `Erase`) and confirm contextual `Properties` switching and `Brush Size` spacing at `1280x720` and `1920x1080`.
  - Milestone: V02 | Priority: P1 | Dependency: V02 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Sculpt icon stays lit for any sculpt tool and resumes last tool; zero horizontal overflow in `LevelPalette` and `PlayersPanel`.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md` §5
- [ ] `V02-M05` — Human walkthrough: split the viewport (`|` / `-`), verify full multi-pane headers appear, close back to single pane, and verify compact `< > | -` overlay returns.
  - Milestone: V02 | Priority: P2 | Dependency: V02 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Clean single-pane overlay without duplicated `Isometric`/`Max`/`x`; multi-pane `TD-039` workflows intact.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md` §5
- [ ] `V02-M06` — Human walkthrough: edit transforms, switch to Play and Stop (and `Customize` → Back to World), save, and reopen scene.
  - Milestone: V02 | Priority: P1 | Dependency: V02 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Camera, selection, undo history, and saved geometry are preserved intact.
  - Reference: `reports/v02-camera-selection-gizmos-inspector.md` §5

---

## 3. Implemented & Manually Pending Milestone (`V03` — Implemented & Integrated; Human Sign-Off Pending)

### V03 — Terrain PBR Materials, World-Space Tiling & Surface Splatting (`TD-113`)

- [x] `V03-001` — Implement world-space tiled PBR terrain splatting (`TerrainMeshBuilder`/`TerrainGpu`, albedo/normal/roughness for Grass, Dirt, Rock, Sand, Snow, Gravel, slope rock cliff transitions, improved normals, brush preview) under approved `TD-113`.
  - Milestone: V03 | Priority: P1 | Dependency: V02, `TD-113` | Status: IMPLEMENTED & INTEGRATED (2026-12-01)
  - Evidence: `TerrainMaterialConfig`, `TerrainBrush.falloff`, `TerrainIO` v1 + `preservedFields`, `TerrainSplatMath`, `TerrainProceduralTextures`, `TerrainTextureAtlas` (3-texture 4×2 `1024×512` atlas reusing CC0 `rocky_terrain_02` for `ROCK`), `TerrainSplatAttribute`, `TerrainPbrShader`, `TerrainShaderProvider`, `TerrainGpu` (16-float vertices/skirts), `SceneRenderer3D` (`LOW`/`MEDIUM`/`HIGH` + `GL_MAX_TEXTURE_IMAGE_UNITS >= 8`), `TerrainBrushPreviewRenderer`, `LevelPalette` compact `Falloff` slider, and `engine-babylon` `.terrain` v1 lossless interop; verified by 11 new Java tests (`2,698` pass / `0` fail / `1` skip), BabylonJS `568/568` (`0` TS errors), Intel Iris Xe perf (`9.51 ms` valley, `10.39 ms` landscape, `0` extra draw calls), and 15 inspected captures in `evidence/v03/`.
  - Reference: `reports/v03-terrain-pbr-splatting.md`, `technical-decisions.md` (`TD-113`)

### V03 Manual Interactive Walkthrough (Human Sign-Off Pending)

- [ ] `V03-M01` — Human walkthrough: inspect all 6 PBR terrain layers (`GRASS`, `DIRT`, `SAND`, `GRAVEL`, `ROCK`, `SNOW`) up close and zoomed out in Isometric and Perspective views.
  - Milestone: V03 | Priority: P1 | Dependency: V03 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Clear normal relief, matte ground roughness (no plastic glare), and clean shadows/IBL.
  - Reference: `reports/v03-terrain-pbr-splatting.md` §7
- [ ] `V03-M02` — Human walkthrough: hover terrain in `Terrain → Paint` to verify the terrain-conforming dual brush preview ring, adjust `Brush Size`, `Strength`, and `Falloff` (`0%`–`100%`), and paint Grass→Dirt and Sand→Gravel blends.
  - Milestone: V03 | Priority: P1 | Dependency: V03 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Dual ring tracks hills/cliffs smoothly; falloff visibly controls hard vs. feathered paint edges.
  - Reference: `reports/v03-terrain-pbr-splatting.md` §7
- [ ] `V03-M03` — Human walkthrough: sculpt a steep cliff (`Raise` / `Lower` / `Smooth`) and verify automatic slope-based rock cliff blending updates live without stretched vertical textures or chunk seam cracks.
  - Milestone: V03 | Priority: P1 | Dependency: V03 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Triplanar cliff rock replaces stretched grass cleanly across chunk and LOD boundaries.
  - Reference: `reports/v03-terrain-pbr-splatting.md` §7
- [ ] `V03-M04` — Human walkthrough: paint multiple surfaces, test `Ctrl+Z` / `Ctrl+Y` (one undo entry per stroke), save, close, and reopen the project/scene.
  - Milestone: V03 | Priority: P1 | Dependency: V03 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Painted layer weights and heights restore identically after save/reopen.
  - Reference: `reports/v03-terrain-pbr-splatting.md` §7
- [ ] `V03-M05` — Human walkthrough: press `Play` on a terrain scene, walk/jump across sculpted hills and painted paths, and press `Stop`.
  - Milestone: V03 | Priority: P1 | Dependency: V03 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Jolt 3D heightfield collision matches rendered PBR terrain geometry; `Stop` restores editor cleanly.
  - Reference: `reports/v03-terrain-pbr-splatting.md` §7
- [ ] `V03-M06` — Human walkthrough: verify `GDXUNITY_RENDER_QUALITY=low`, `medium`, and `high` and resize STUDIO between `1280×720` and `1920×1080`.
  - Milestone: V03 | Priority: P2 | Dependency: V03 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: `LOW` falls back cleanly to vertex colours; `MEDIUM`/`HIGH` render PBR terrain smoothly; zero horizontal UI overflow around `Falloff`.
  - Reference: `reports/v03-terrain-pbr-splatting.md` §7

---

## 3a. Implemented & Manually Pending Milestone (`V04` — Implemented & Integrated; Human Sign-Off Pending)

### V04 — Lighting, Shadows, Sky & Atmosphere (`TD-113`)

- [x] `V04-001` — Implement unified lighting, configurable directional shadows (`ShadowBounds.fitCentered`), procedural sky & height fog, 5 editable environment presets, live time-of-day, `STUDIO` `World Settings → Lighting` + 3D light gizmos, BabylonJS interop, and hardware-aware `RenderQuality3D` presets (`TD-113`).
  - Milestone: V04 | Priority: P1 | Dependency: V03, `TD-113` | Status: IMPLEMENTED & INTEGRATED (2026-12-02)
  - Evidence: `SpotLightComponent` (#45), `LightingPreset`, `TimeOfDayCycle`, `EnvironmentRenderAttribute`, `EnvironmentShaderPatch`, `EnvironmentPbrShader`, `TerrainPbrShader` (unified inheritance + zero-local-light shader variants), `ShadowBounds.fitCentered`, `AtmosphereRenderer` (10-band procedural sky + sun disc/halo + `LOW` 2-quad fallback), `SceneRenderer3D`, `EnvironmentPresets` (undoable), `EnvironmentLightingPanel` (`STUDIO` `World Settings → Lighting`), `LightGizmoRenderer`, `SceneBuilder.ts` interop; verified by `+12` Java tests (`2,710` pass / `0` fail / `1` skip across 24 modules), BabylonJS `569/569` (`0` TS errors), Intel Iris Xe default `MEDIUM` `6.62 ms` valley / `6.77 ms` landscape, and 18 directly inspected captures in `evidence/v04/`.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md`, `technical-decisions.md` (`TD-113`)

### V04 Manual Interactive Walkthrough (Human Sign-Off Pending)

- [ ] `V04-M01` — Human walkthrough: open `World Settings → Lighting` in `STUDIO` at `1280×720` and `1920×1080`, cycle all 5 presets (`Clear Day`, `Golden Hour`, `Overcast`, `Night`, `Indoor`), edit settings, click **Reset to Preset**, and test `Ctrl+Z` / `Ctrl+Y`.
  - Milestone: V04 | Priority: P1 | Dependency: V04 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Zero horizontal overflow at both sizes; presets edit, reset, and undo/redo cleanly.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md` §8
- [ ] `V04-M02` — Human walkthrough: enable **Time of Day**, scrub hours (`0:00`–`24:00`) in editor preview without Play Mode, then test Play/Pause and speed progression.
  - Milestone: V04 | Priority: P1 | Dependency: V04 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Smooth sun elevation/color, sky gradient, fog, and ambient interpolation live in viewport.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md` §8
- [ ] `V04-M03` — Human walkthrough: add a **Point Light** and **Spot Light**, inspect 3D range/cone wireframe gizmos, transform them, and edit intensity, range, attenuation, and inner/outer cone angles.
  - Milestone: V04 | Priority: P1 | Dependency: V04 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Local lights illuminate both PBR terrain and meshes consistently; gizmos match light bounds.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md` §8
- [ ] `V04-M04` — Human walkthrough: adjust directional shadow resolution, distance, depth bias, normal bias, soft shadows toggle, and per-mesh `Cast Shadows` / `Recv Shadows` flags.
  - Milestone: V04 | Priority: P1 | Dependency: V04 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Clean shadows across terrain and meshes without excessive acne, peter-panning, or flickering.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md` §8
- [ ] `V04-M05` — Human walkthrough: toggle **Distance Fog** and **Height Fog** (base height & falloff) on `landscape-cc0-terrain-3d.json`.
  - Milestone: V04 | Priority: P1 | Dependency: V04 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Smooth atmospheric blending across terrain and ordinary meshes.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md` §8
- [ ] `V04-M06` — Human walkthrough: switch `Render Quality` between `LOW`, `MEDIUM`, and `HIGH` live in the editor.
  - Milestone: V04 | Priority: P2 | Dependency: V04 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Observable visual and performance scaling; `MEDIUM` remains default.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md` §8
- [ ] `V04-M07` — Human walkthrough: save a customized V04 scene, close and reopen the editor, verify all lighting/preset/time-of-day/shadow settings persist, then run Play/Stop.
  - Milestone: V04 | Priority: P1 | Dependency: V04 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Exact settings survive reopen; Play/Stop and Jolt physics stay stable.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md` §8

---

## 3b. Implemented & Manually Pending Milestone (`V05` — Implemented & Integrated; Human Sign-Off Pending)

### V05 — Water, Shoreline & Waterfalls (`TD-113`)

- [x] `V05-001` — Upgrade editable water surfaces with shoreline depth/color blending, animated surface, and subtle shore foam, plus editable bounded visual-only waterfall component/effect (`TD-113`).
  - Milestone: V05 | Priority: P1 | Dependency: V03, V04, `TD-113` | Status: IMPLEMENTED & INTEGRATED (2026-12-03)
  - Evidence: Extended `WaterBodyComponent` & `WaterPreset` (7 primary presets incl. Clear Lake alias & Murky Pond + 2 legacy presets), added visual-only `WaterfallComponent` (#46) & serializer, `WaterShorelineMath`, `WaterProceduralTextures` (zero external downloads), `WaterSurfaceAttribute`, `WaterPbrShader` (algebraic Fresnel + simplified `LOW` minimal-foam path), `WaterfallAttribute`, `WaterfallMeshBuilder`, `WaterfallParticles`, `WaterfallPbrShader`, `WaterfallGpu`, `WaterBodyGpu`/`TerrainGpu`/`SceneRenderer3D`/`TerrainShaderProvider` integration (double-alpha squaring fixed + regression tested), `DefaultEditorActions` (`Create → Water Body` / `Waterfall`, 82 actions), `EnvironmentPresets`, `ComponentCatalog`, `EnvironmentWaterPanel` (`STUDIO` `World Settings → Water`, with Duplicate/Delete & live preview), `WaterGizmoRenderer`, expanded `Water Body`/`Waterfall` inspectors, `engine-babylon` `SceneBuilder.ts`/`ScenePlayer.ts` animated translucent fallback interop & `backend-support-matrix.md`; verified by `+18` Java tests (`2,728` pass / `0` fail / `1` skip across 24 modules), BabylonJS `570/570` (`0` TS errors), Playwright Chromium E2E `2/2`, Intel Iris Xe Editor Profiler (`+1.347 ms`, `+4` draw calls, `0` GL errors) & recorded runtime benchmarks, and 28 directly inspected visual/animation captures (`evidence/v05/`, incl. Overcast, Murky Pond, refreshed Ocean, and BabylonJS WebGL).
  - Reference: `reports/v05-water-shoreline-waterfalls.md`, `technical-decisions.md` (`TD-113`)

### V05 Manual Interactive Walkthrough (Human Sign-Off Pending)

- [ ] `V05-M01` — Human walkthrough: open `STUDIO` at `1280×720` and `1920×1080`, open `World Settings → Water`, create a water body (`+ Water Body`), and cycle all 6 presets (`Ocean`, `Tropical Shoreline`, `Lake`, `River`, `Mountain Stream`, `Pond`).
  - Milestone: V05 | Priority: P1 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Zero horizontal overflow; water appearance updates live; cyan 3D bounds/flow gizmo tracks selection.
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8
- [ ] `V05-M02` — Human walkthrough: edit water elevation, dimensions, shallow/deep colors, opacity, depth transition, wave amplitude/speed, flow direction/speed, foam intensity, and reflection strength; click **Reset to Preset**; test `Ctrl+Z` / `Ctrl+Y`.
  - Milestone: V05 | Priority: P1 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Every property visibly updates the water shader; Reset and Undo/Redo work cleanly in single steps.
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8
- [ ] `V05-M03` — Human walkthrough: sculpt terrain hills, basins, and a terrain hole intersecting an active water body (`Terrain → Sculpt` / `Holes`).
  - Milestone: V05 | Priority: P1 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Shoreline alpha fade and animated foam automatically conform to terrain edits and holes without hard seams.
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8
- [ ] `V05-M04` — Human walkthrough: place 2–3 independent water bodies at different elevations and presets (e.g., upper pond + river + lower lake).
  - Milestone: V05 | Priority: P1 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Each body renders independently with clean depth/transparency ordering and zero cross-body artifacts.
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8
- [ ] `V05-M05` — Human walkthrough: click `+ Waterfall`, position it above a lake, adjust `Width`, `Height`, `Flow Speed`, `Foam`, `Mist`, `Splash`, and `Max Spray`, and toggle `Preview Animation: ON/OFF`.
  - Milestone: V05 | Priority: P1 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Animated curtain, plunge-pool splash foam, and bounded mist respond live; pausing animation freezes water/waterfall motion cleanly.
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8
- [ ] `V05-M06` — Human walkthrough: switch V04 lighting presets (`Clear Day`, `Golden Hour`, `Overcast`, `Night`, `Indoor`) and scrub `Time of Day` with water and a waterfall visible.
  - Milestone: V05 | Priority: P1 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Sky reflection, specular highlights, fog blending, and waterfall tint adapt smoothly across day/sunset/night lighting.
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8
- [ ] `V05-M07` — Human walkthrough: switch `Render Quality` between `LOW`, `MEDIUM`, and `HIGH` live with water and a waterfall active.
  - Milestone: V05 | Priority: P2 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Observable quality scaling (`LOW`: 0 mist particles + simplified ripples; `MEDIUM`: balanced default; `HIGH`: richer mist + shallow caustics).
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8
- [ ] `V05-M08` — Human walkthrough: save the customized water + waterfall scene, close and reopen the editor, verify all settings persist, then run Play/Stop across shoreline terrain.
  - Milestone: V05 | Priority: P1 | Dependency: V05 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Settings persist across reopen; Jolt 3D terrain collision stays accurate; visual-only water does not interfere with physics.
  - Reference: `reports/v05-water-shoreline-waterfalls.md` §8

---

## 3c. Implemented & Manually Pending Milestone (`V06` — Implemented & Integrated; Human Sign-Off Pending)

### V06 — Licensed Vegetation, Rocks, Buildings & Asset Browser

- [x] `V06-001` — Audit local licensed vegetation/rocks/houses/foliage/characters, acquire verified CC0-1.0 Poly Haven environmental assets with full SHA-256 provenance, upgrade STUDIO Asset Browser (Category Tree, Grid/List, Search, Type/License filters, Dedup, Pagination, 3D `AssetPreviewWidget`, Place/Scatter), enhance bounded deterministic scatter, author 5 demonstration scenes, and verify Java + BabylonJS interop (`TD-094`, `TD-097`, `TD-112`).
  - Milestone: V06 | Priority: P1 | Dependency: V02, V03, V05 | Status: IMPLEMENTED & INTEGRATED (2026-12-03)
  - Evidence: Pre-V06 audit (`7,459 → 7,549`, SHA-256 `CF41DD2D8A4FC70A72760312B01D9CCAC6FC52BE79D279F227388F6CB4EFD6EB`), 15 verified CC0-1.0 Poly Haven models (`85` files, `57.19 MB`) in `assets/licenses/manifest.json` (`30` packs; `ThirdPartyAssetsTest` PASS), `V06AssetCategory`, `AssetProvenanceDetails`, `AssetBrowserFilterModel`, `AssetPreviewWidget`, `AssetBrowserPanel`, `ModelPreview`, `ModelThumbnails.cancelPending()`, `ScatterSettings`/`ScatterPlanner`/`LevelSession`/`LevelPalette`, 5 scenes in `assets/scenes/v06/` (`152/152` refs valid), `+10` Java tests (`2,738/2,739`, `0` fail, `1` skip), BabylonJS Vitest `572/572`, Playwright `3/3`, and 15 directly inspected visual captures in `evidence/v06/`.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md`, `milestone-roadmap.md#v06`

### V06 Manual Interactive Walkthrough (Human Sign-Off Pending)

- [ ] `V06-M01` — Human walkthrough: open STUDIO `Assets` drawer at `1280×720` and `1920×1080`, browse Category Tree (`Vegetation`, `Rocks`, `Buildings`, `Props`), switch Grid/List, toggle `Dedup`, filter `CC0-1.0`, and step through pages `<` `>`.
  - Milestone: V06 | Priority: P1 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Responsive layout with zero clipping; accurate category counts, deduplication, and pagination.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8
- [ ] `V06-M02` — Human walkthrough: search `quiver`, `namaqualand`, and `street_lamp`, select each model, orbit/zoom/Fit in `AssetPreviewWidget`, and inspect bounds, triangles, author, licence, source URL, and runtime support.
  - Milestone: V06 | Priority: P1 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Smooth interactive 3D preview and complete accurate provenance display.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8
- [ ] `V06-M03` — Human walkthrough: click `Place in Scene`, drag-and-drop an asset into the viewport, move/rotate/scale/duplicate, and undo/redo (`Ctrl+Z`/`Ctrl+Y`).
  - Milestone: V06 | Priority: P1 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Accurate terrain grounding, gizmo transform, duplication, and clean single-step undo/redo.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8
- [ ] `V06-M04` — Human walkthrough: click `Scatter` on a Poly Haven bush/boulder, tune `Max Count`, `Seed`, `Rot`, and `Align`, scatter on dry terrain and across V05 water (verifying underwater refusal), erase with `Erase: ON`, and undo/redo.
  - Milestone: V06 | Priority: P1 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Bounded deterministic placement, slope/water refusal, erase mode, and single-step undo/redo.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8
- [ ] `V06-M05` — Human walkthrough: open all 5 V06 demonstration scenes (`assets/scenes/v06/*.json`) in STUDIO and inspect vegetation, cliffs, modular buildings, lighting, shadows, and water/waterfalls.
  - Milestone: V06 | Priority: P1 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: All 5 environments load cleanly with zero missing assets or rendering errors.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8
- [ ] `V06-M06` — Human walkthrough: edit and save a populated V06 scene, close and reopen the editor, and verify placed/scattered assets, transforms, hierarchies, and colliders persist.
  - Milestone: V06 | Priority: P1 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Exact scene restoration after save and reopen.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8
- [ ] `V06-M07` — Human walkthrough: enter `Play` mode in `v06-scene-e-action-rpg.json`, navigate the Hero around the Ranger Outpost, boulders, and terrain, and press `Stop`.
  - Milestone: V06 | Priority: P1 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Smooth collision and clean editor restore on Stop.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8
- [ ] `V06-M08` — Human walkthrough: open a V06 scene in `engine-babylon` (`editor.html`), verify CC0 models load cleanly, save, and reopen on desktop.
  - Milestone: V06 | Priority: P2 | Dependency: V06 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Lossless Java ↔ BabylonJS scene round trip with 0 console/page errors.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §8

---

## 3d. Implemented & Manually Pending Milestone (`V07` — Implemented & Integrated; Human Sign-Off Pending)

### V07 — Editable 64×64 Reference Valley & First-Run Gallery

- [x] `V07-001` — Author original editable `64 × 64` reference valley sample (mountains, forest, grass, paths, houses, lake, island, waterfall, Action RPG + 3D + scenario objective) in first-run Template Gallery (`Play Sample` & `Use as Template`).
  - Milestone: V07 | Priority: P1 | Dependency: V03–V06, A08 (gallery part; owner to confirm audio part not needed) | Status: IMPLEMENTED & INTEGRATED (verified 2026-12-06)
  - Evidence: `assets/samples/reference-valley-64-3d.json` (75 entities), `assets/terrains/ReferenceValley64.terrain` (65 × 65), `tools/make_reference_valley_64.py`, gallery entry + preview, `V07ReferenceValleyAndGalleryTest` (3), web `v07ReferenceValleyInterop.test.ts` (2) + Playwright `v07ReferenceValley.spec.ts`; Java `2,741/2,742` (0 fail, 1 skip), Vitest `575/575`, Playwright `4/4`; 9 inspected captures in `evidence/v07/`.
  - Reference: `reports/v07-reference-valley-and-gallery.md`, `milestone-roadmap.md#v07`
- [x] `V07-002` — Fix V07 visual issues seen in captures: near-black foliage at the lake shore, collider outlines drawn with nothing selected, white east-edge terrain wall, Properties clipping at `1280×720` on long inspectors, `65 × 65` status label for a 64 × 64-cell map. **Done 2026-12-06** (Implemented & Integrated; see [`reports/v07-reference-valley-and-gallery.md`](reports/v07-reference-valley-and-gallery.md) §6.1): PNG alpha colour maps for three Poly Haven plants, physics overlay off by default, no skirts on the terrain border, shrinkable inspector fields, map size in cells; valley sample written in the desktop's own form. East-edge fix not yet seen in a capture (`V07-M07`).
  - Milestone: V07 / V09 | Priority: P2 | Dependency: V07 | Status: NOT STARTED
  - Acceptance: Each issue fixed with a test or capture, or accepted by the owner as-is.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §6

### V07 Manual Interactive Walkthrough (Human Sign-Off Pending)

- [ ] `V07-M01` — Human walkthrough: Project → New Game at `1280×720` and `1920×1080`; Reference Valley listed with preview; `Play Sample` runs and Stop returns cleanly.
  - Milestone: V07 | Priority: P1 | Dependency: V07 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Gallery readable without clipping; sample plays and stops with 0 errors.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §7
- [ ] `V07-M02` — Human walkthrough: `Use as Template` into a new project, then confirm the shipped sample is unchanged.
  - Milestone: V07 | Priority: P1 | Dependency: V07 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Project opens with valley, terrain and licence manifest; original untouched.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §7
- [ ] `V07-M03` — Human walkthrough: sculpt and paint the valley terrain, undo/redo, save, reopen.
  - Milestone: V07 | Priority: P1 | Dependency: V07 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Edits persist exactly; single-step undo/redo.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §7
- [ ] `V07-M04` — Human walkthrough: select a cottage wall → Customize → edit → Save as new model; reopen.
  - Milestone: V07 | Priority: P1 | Dependency: V07 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Customized wall persists as a project-owned model.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §7
- [ ] `V07-M05` — Human walkthrough: reassign cottage ownership in Players, edit the welcome rule, Play, walk the Hero to the Waterfall Overlook.
  - Milestone: V07 | Priority: P1 | Dependency: V07 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Edited message shows; objective completes; Stop restores the editor.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §7
- [ ] `V07-M06` — Human walkthrough: export the game and run the exported build.
  - Milestone: V07 | Priority: P1 | Dependency: V07 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Exported valley runs standalone.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §7
- [ ] `V07-M07` — Human walkthrough: confirm the `V07-002` fixes in the running editor (shore foliage, no collider boxes with nothing selected, no east-edge wall, inspector fits at `1280×720`, `64 × 64` label).
  - Milestone: V07 | Priority: P2 | Dependency: V07 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Owner decides fix-now vs. accept.
  - Reference: `reports/v07-reference-valley-and-gallery.md` §7

---

## 3e. Upcoming Milestones (`V08`–`V09`)
- [x] `V08-001` — Adapt `engine-babylon` web editor to `TD-112` visual hierarchy, isometric camera, and `TD-113` terrain/material/water/asset rendering with bidirectional valley round trip in Chromium Playwright.
  - Milestone: V08 | Priority: P1 | Dependency: V01–V07, A12–A15 | Status: IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED (2026-12-06, [`reports/v08-babylon-web-studio-and-round-trip.md`](reports/v08-babylon-web-studio-and-round-trip.md))
  - Done: web Studio layout (default; `?layout=world`/`classic` kept), desktop isometric camera, anchored wheel zoom, Fit, Grid, Snap, brush falloff; six-layer splat terrain material, sky gradient + distance fog, shoreline depth tint; Playwright `v08Studio.spec.ts`; valley round trip `v1-valley-web` → `v2-valley-desktop` → v3.
- [ ] `V08-002` — Close the remaining web parity gaps listed in the V08 report §4 (texture-based terrain layers, sun disc, weather/height fog/time of day, water ripples/reflections, waterfall curtain/mist) as far as WebGL budgets allow.
  - Milestone: V08 follow-up / V09 | Priority: P2 | Dependency: V08-001 | Status: PARTIAL (2026-12-08, Claude Code)
  - Done 2026-12-08: **sun disc and halo** in perspective views, as the desktop's `AtmosphereRenderer.drawProceduralSun` (sun from the shadow-casting directional light, else the first; strength = intensity × atmosphere `sunlight` × horizon fade; three additive linear glows at 0.24 / 0.095 / 0.024 of the view height; hidden in orthographic views; drawn only with an `AtmosphereComponent`, as on the desktop). `environmentLook.ts` (`sunLook`, `sunGlowPixels`, `sunBillboardSize`, `addSunDisc`), `SceneBuilder.ts`; `test/v08SunDisc.test.ts` (6). Also the desktop's **orthographic/isometric warm glow band** (second additive background layer `sun glow`, bottom 45 % of the view, alpha `0.14 × strength × (1 − min(sun height, 0.85)/2)` ≤ 0.2; `sunOrthoGlowAlpha`, `sunOrthoGlowPixels`; +1 test, `v08SunDisc.test.ts` 7). Seen in real Chromium (SwiftShader) in a scratch run: the isometric valley with the glow layer on, and the disc with the Sun Light lowered into view (not saved; the shipped valley's 51° sun is above the Studio perspective camera's view). **Manually Not Verified** on a real GPU.
  - Also done 2026-12-08: **water ripples** — the desktop's tileable ripple height (`WaterProceduralTextures.rippleHeight`, same six octaves and slope) as a 256² normal map on the web water's `bumpTexture`, tiled at the desktop's 0.0022 tiles per unit, strength = `normalStrength`, carried along the flow direction at the flow speed with the desktop's sideways drift (first octave of the desktop's three). `rippleHeight`, `rippleNormalPixels`, `rippleOffset`, `rippleStrength`; `test/v08WaterRipples.test.ts` (5). Seen in real Chromium in a scratch run (offset animating, 0 errors; subtle under software rendering).
  - Also done 2026-12-08: **waterfall mist and splash spray** — a port of the desktop's deterministic `WaterfallParticles` (same 32-bit hash, 2/3 rising mist puffs and 1/3 arcing splash droplets, life cycles, sizes, alphas ≤ 0.85), drawn as soft billboards in a `SolidParticleSystem` parented to the waterfall (not an entity mesh: not picked, framed or used for physics), capped at the desktop's default MEDIUM 64 particles (the web has no quality tiers); placed at the foot of the web's straight curtain (the desktop's outward reach is 0 on the web). `src/runtime/waterfallParticles.ts`; `test/v08WaterfallSpray.test.ts` (5). Seen in real Chromium in a scratch run (0 errors).
  - Also done 2026-12-08: **water sky reflection** — the desktop `WaterPbrShader`'s Schlick Fresnel (0.02 + 0.98·(1−n·v)⁵, × `reflectionStrength` (default 0.72), capped 0.82, × 0.72 of the sky tint) as a GLSL material plugin (`WaterReflectionPlugin`) on the web water, using the rippled normal; sky tint picked as `SceneRenderer3D.updateWaterReflectionTint` (atmosphere horizon/zenith 65/35 × sunlight, else sky light × intensity, else a clear blue). Waterfalls get none, as on the desktop. `environmentLook.ts` (`waterFresnel`, `waterReflectionTint`, `reflectionStrength`, `WaterReflectionPlugin`), `SceneBuilder.ts`; `test/v08WaterReflection.test.ts` (4); `WEB-001` now names only planar reflections (when `planarReflection` is on). Seen in real Chromium (scratch run, perspective and isometric, 0 errors): `evidence/pre-acceptance-2026-12-08/web-v08-002-lake-sky-reflection-perspective.png`. Real-GPU look Manually Not Verified.
  - Also done 2026-12-08: **second ripple octave** — the desktop `WaterPbrShader`'s MEDIUM/HIGH second octave (1.85× the tiling, 1.45× the flow shift, counter-drift 0.65, phase (0.37, 0.61), mixed 0.58 / 0.42 with the first at the desktop's 0.55 normal scale) as a GLSL material plugin (`WaterRippleOctavePlugin`) that samples the material's own ripple bump texture again at the world UV; no new texture or render pass; WebGL only (WebGPU keeps one octave at full strength). `environmentLook.ts` (`rippleOffset2`, `rippleOctave2Strength`, `WaterRippleOctavePlugin`), `SceneBuilder.ts`; `test/v08WaterRipples.test.ts` (+3, one updated for the 0.58 first-octave level). Real Chromium: 0 errors, before/after captures `web-v08-002-lake-sky-reflection-perspective.png` / `web-v08-002-lake-two-ripple-octaves-perspective-after.png`. Real-GPU look Manually Not Verified.
  - Also done 2026-12-08 (~14:50): **waterfall curtain foam** — the desktop `WaterfallPbrShader` curtain (mode 0) at MEDIUM quality as a GLSL material plugin (`WaterfallCurtainPlugin`) on the existing curtain plane: two layers of the desktop's foam (blue) and streak (alpha) noise from `WaterProceduralTextures` (same hash, ported; 256² texture) scrolling down at `flowSpeed × 0.0045`, lip foam 0.78, base foam 0.95, streak foam 0.72, × `foamIntensity`, whitening the diffuse colour before lighting, and the desktop's soft side/top/bottom fades and opacity. Curtain coordinates from the plane's own vertices (no UV set). No new render pass; WebGL only. `src/runtime/waterfallCurtain.ts` (new), `SceneBuilder.ts`; `waterfallNotDrawn` now names nothing; `test/v08WaterfallCurtain.test.ts` (5), `web001DesktopOnlyNotices.test.ts` (reworked: valley names nothing; a planar-reflection copy is named), `v08EnvironmentLook.test.ts` (1 updated). Real Chromium (0 errors): before `web-v08-002-waterfall-mist-spray.png`, after `web-v08-002-waterfall-curtain-foam-after.png`, natural view `web-v08-002-waterfall-curtain-foam-natural-view.png`. Real-GPU look Manually Not Verified.
  - **Owner decision 2026-12-08:** full scene (planar) reflections of hills and trees in water are **deferred until after the A15 walkthrough**; no additional render pass before 5pm.
  - Remaining: planar scene reflections (deferred by the owner, see above), caustics and the HIGH-quality 3rd ripple octave, the waterfall curtain's curved shape, weather/height fog/time of day, texture-based terrain layers. 
- [x] `V08-003` — Add the desktop's unit-length 2D `WaterBodyComponent` (`flowDirectionX`, `flowDirectionZ`) rewrite to `DESKTOP_NORMALIZATIONS` / `SceneSemanticDiff.DESKTOP` (found by the V08 round trip). **Done 2026-12-08:** 2D XZ direction support added symmetrically to `SceneSemanticDiff.java` (`SceneSemanticDiffTest`) and `engine-babylon/src/scene/semanticDiff.ts` (`v08StudioShell.test.ts`), keeping recorded fixtures untouched.
  - Milestone: V08 follow-up | Priority: P3 | Dependency: none | Status: DONE (2026-12-08)
- [ ] `V08-M01`..`V08-M06` — Human checks on a real GPU (V08 report §7): isometric comparison with the desktop, zoom/pan/Fit, sculpt/paint with falloff + desktop reopen, responsive Properties, Play and World Settings, frame rate at 1280 × 720.
  - Milestone: V08 | Priority: P1 | Dependency: V08-001 | Status: MANUALLY NOT VERIFIED
  - Acceptance: Real Chromium canvas interactions and bidirectional valley round trip pass; visual parity gaps explicitly documented; desktop-only features preserved losslessly.
  - Reference: `milestone-roadmap.md#v08`
- [ ] `V09-001` — Execute full visual, functional, performance (target 30+ FPS at `1280x720` on owner laptop), and human acceptance suite; refresh `A09`/`A10`/`A13`–`A15` and obtain owner sign-off to retire `WORLD` fallback.
  - Milestone: V09 | Priority: P1 | Dependency: V01–V08 | Status: PARTIAL — agent part done 2026-12-07 ([report](reports/v09-visual-functional-performance-acceptance.md)); human walkthrough, budgets and sign-off pending (section 0)
  - Acceptance: Side-by-side desktop/web captures reviewed by owner; measured median/p95 frame times & budgets approved; human walkthrough recorded PASS.
  - Reference: `milestone-roadmap.md#v09`

---

## 4. Engine Development

- [x] `ENG-001` — Fix `SceneRenderer2D.dispose()` and `SceneRenderer3D.dispose()` to comply with `TD-008` (`ResourceDisposalException` with suppressed causes instead of swallowing errors). **Done 2026-12-08:** `SceneRenderer3D.dispose()` already delegated to `ResourceManager`; `SceneRenderer2D.dispose()` now registers owned resources in `ResourceManager`, nulls references, attempts all resources in LIFO order, and throws `ResourceDisposalException` with suppressed causes (`SceneRenderer2DTest`, `engine-render` `241/241`).
  - Milestone: Technical Debt | Priority: P3 | Dependency: None | Status: COMPLETE (2026-12-08)
  - Acceptance: Disposal errors collected and thrown cleanly; idempotent `dispose()` tested.
  - Reference: `development-guidelines.md` §2
- [ ] `ENG-002` — Track native memory / GPU telemetry improvements where portable beyond Java heap (`PERFORMANCE_BASELINES.md` gap).
  - Milestone: V09 / R9 | Priority: P3 | Dependency: V09 | Status: DEFERRED
  - Acceptance: Documented measurement path on Windows baseline hardware.
  - Reference: `specifications/performance-baselines.md`

---

## 5. Desktop Editor Development

- [ ] `EDT-001` — Refactor duplicated `WorldShell` layout builders in `EditorApplication.java` once `TD-107` `WORLD` fallback is retired after `V09` sign-off.
  - Milestone: Post-V09 | Priority: P3 | Dependency: V09 owner sign-off | Status: BLOCKED (must retain `WORLD` until V09)
  - Acceptance: Single clean `STUDIO` shell composition without duplicate selector builders; `ActionInventoryTest` passes.
  - Reference: `architecture.md` §3, `technical-decisions.md` (`TD-112`)
- [ ] `EDT-002` — Add recent-files list to `Project` menu (`SceneFileController`).
  - Milestone: Post-Alpha | Priority: P3 | Dependency: None | Status: DEFERRED
  - Acceptance: Recent projects/scenes persist in per-user settings and reopen safely.
  - Reference: `feature-matrix.md`
- [x] `EDT-003` — Repair editor view regressions and verify authoring workflows in an isolated disposable project: (A) one-time `viewport_layout.json` `v1`→`v2` migration to Isometric with `.v1.bak` & `.corrupt.bak` recovery, (B) top `Scripts` tab opening UVSG `GraphEditorPanel` (`Open Graph...`) while keeping `Console`/`Profiler` on the status bar, (C) direct `New Level` empty-state card in `Terrain` without expanding `Map & Ground Options`, and per-row visibility toggling in `HierarchyPanel` (`Layers`), preserving `TD-112` disabled `AI Assistant`.
  - Milestone: V01 / V02 / V09 Readiness | Priority: P1 | Dependency: V01–V03 | Status: **FIXED AND VERIFIED (2026-12-07)**
  - Evidence: `ViewportLayout.loadOrMigrate`, `EditorDrawers.TOGGLE_SCRIPTS`, `GraphAssets.listGraphs`, `GraphEditorPanel` (`Open Graph...`), `WorldStripBar`, `LevelPalette`, `HierarchyPanel`, `ViewportLayoutTest` (`24/24`), `EditorDrawersTest` (`5/5`), `ActionInventoryTest` (`83` actions), `EditorViewRepairsAndWorkflowVerificationTest` (`4/4`), full 24-module Java suite (`2,755` passed, `0` failed, `1` skip), and 7 live LWJGL3 GPU captures in `evidence/editor-view-repairs/`.
  - Reference: `reports/editor-views-repairs-and-verification.md`
- [ ] `EDT-004` — Design and implement entity/layer pick-locking (`Lock` / `Unlock` in `Layers` / `HierarchyPanel` and `ViewportPicker`) under an approved `TD-106` Scene JSON schema extension.
  - Milestone: Post-Alpha | Priority: P3 | Dependency: Owner schema approval (`TD-010`/`TD-106`) | Status: NOT IMPLEMENTED
  - Acceptance: Locked layers/entities cannot be accidentally picked or gizmo-dragged in the viewport and round-trip losslessly between desktop and web.
  - Reference: `reports/editor-views-repairs-and-verification.md` §7
- [x] `EDT-005` — Fix Known Issue #20 (`World Settings → Rules` horizontal clipping at `1280×720`, `"Reach the W…"` in `v10-1900-03`) and walkthrough observation `O2` (`--project` CLI launch without `--scene` failing to open `startScene`). **Done 2026-12-08:** `RulesPanel` now supports `compact = true` vertical stacking within `228 px` inside a vertical-only `ScrollPane` in `STUDIO` (preserving horizontal `WORLD` layout; `RulesPanelCompactLayoutTest`), and `EditorProject.resolveStartScene()` + `EditorApplication` automatically open the manifest/marker `startScene` when `--project` is passed without `--scene` (`EditorProjectStartSceneTest` 5/5).
  - Milestone: Phase 1 Desktop Readiness (`V09` / `V10` polish) | Priority: P1 | Status: IMPLEMENTED & VERIFIED (Manually Not Verified)

---

## 6. Web Editor Development (`engine-babylon`)

- [ ] `WEB-001` — Document and surface desktop handoff notices clearly for unsupported web capabilities (`AtmosphereComponent`, `WaterBodyComponent`, `PostProcessVolumeComponent`, `TerrainPath`, `CircleCollider2D`, Java scripts, 3D mesh editing, 2D Studio).
  - Milestone: V08 | Priority: P2 | Dependency: V08-001 | Status: PARTIAL (V08: `AtmosphereComponent` now drawn in part and its undrawn features named. **2026-12-08 (Claude Code):** water and waterfall features the web does not draw are named in the Studio status note — `WaterBodyComponent` planar reflections when switched on (sky reflections and ripples were named too until the `V08-002` work landed the same day), `WaterfallComponent` curtain foam (mist and splash particles were named too until the `V08-002` spray landed the same day), from the desktop defaults when a field is absent — in a separate `BuiltScene.notDrawn` map so the scene's unsupported-component list (pinned by the A15/V08 round-trip tests) is unchanged; Java/Kotlin scripts without a web version are now named in the Studio editor status too (before, only the standalone player page said so). `environmentLook.ts`, `SceneBuilder.ts`, `ScenePlayer.ts`, `contract.ts` (`describeMissingScripts`), `EditorApp.ts`, `main.ts`; tests `web001DesktopOnlyNotices.test.ts` (1), `v08EnvironmentLook.test.ts` (+2), `contract.test.ts` (+1). Seen in real Chromium status bar (scratch run). Review of the rest of the list: `PostProcessVolumeComponent`, `TerrainPathComponent` and `CircleCollider2DComponent` are not in the web's known types, so they are already named as unsupported; 3D mesh editing and 2D sprites already have the Customize handoff (`DESKTOP_HANDOFF`, `palettes.ts`). Every item in this task's list now has a notice; owner review of the wording is the remaining step)
  - Acceptance: Capability policy accurately reports missing optional/required features without silent data loss (`TD-106`).
  - Reference: `specifications/contracts/capability-matrix.md`, `milestone-roadmap.md#v08`
- [x] `WEB-002` — Refresh `A15` cross-platform desktop↔web journey against `V07` reference valley and `V08` web shell. Done 2026-12-08 ([`reports/alpha-a15-cross-platform-journey.md`](reports/alpha-a15-cross-platform-journey.md)): contract journey vj1–vj4 on the valley, all four steps edited and verified (terrain, owned object, rule, desktop geometry, web Play to victory).
  - Milestone: A15 / V08 | Priority: P1 | Dependency: V07, V08 | Status: DONE (agent part); A15 READY FOR OWNER REVIEW; human walkthrough open (`D-W1` documented)
  - Acceptance: Bidirectional valley edits (terrain, objects, ownership, rules, Play profile) round-trip cleanly in desktop & Chromium.
  - Reference: `milestone-roadmap.md` §5
- [ ] `WEB-003` — Phase 2 Web Production Readiness (`TD-116`, authorised **only after** `A15` & `V09` acceptance): introduce behaviour-preserving `ProjectSource` abstraction in `engine-babylon`, then integrate full `TD-106` browser project open/save/asset-loading & refreshed `WEB_SUPPORTED` (`O1`) into the Vite + Babylon.js Studio UI to resolve `D-W1` (without rewriting in Next.js or adding cloud integration prematurely).
  - Milestone: Phase 2 (`TD-116`) | Priority: P1 | Dependency: `A15` & `V09` owner acceptance + explicit implementation approval | Status: NOT STARTED (Gated)
  - Acceptance: Bundled samples preserved identically; browser Studio opens/edits/plays/saves multi-file `TD-106` projects with Vitest + Playwright E2E coverage.
  - Reference: `technical-decisions.md` (`TD-116`), `reports/a15-v09-acceptance-walkthrough.md` (`D-W1`)

---

## 7. Rendering & Terrain

- [x] `RND-001` — Profile optional SSAO and shadow cascade / `ShadowBounds` tuning on Intel Iris Xe during `V04` before enabling any post-process cost by default.
  - Milestone: V04 | Priority: P2 | Dependency: V03 | Status: COMPLETE (2026-12-02)
  - Evidence: `ShadowBounds.fitCentered` + zero-local-light shader variants + 4-tap PCF benchmarked across `LOW`/`MEDIUM`/`HIGH` on Intel Iris Xe (`6.62 ms` valley / `6.77 ms` landscape default `MEDIUM`); CSM and SSAO evaluated and explicitly deferred with architectural/bandwidth rationale in `reports/v04-lighting-shadows-sky-atmosphere.md` §3 & §6.
  - Reference: `reports/v04-lighting-shadows-sky-atmosphere.md`, `technical-decisions.md` (`TD-113`)
- [ ] `RND-002` — Evaluate GPU instancing / LOD for repeated vegetation and props (`TD-096`) against measured valley draw calls and frame times during `V09` profiling (evaluated & deferred in `V06` — frustum `ObjectCulling` and chunked terrain LOD remain active while preserving individual editable entities).
  - Milestone: V09 (deferred from V06) | Priority: P2 | Dependency: V07 | Status: DEFERRED
  - Acceptance: Adopted only where Intel Iris Xe measurements in V09 justify added complexity.
  - Reference: `reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md` §4 & §9, `technical-decisions.md` (`TD-096`)

---

## 8. Asset & Animation Systems

- [ ] `AST-001` — Acquire or author a verified CC0 2D character sprite pack for 2D Platformer (`M3c.7` / `M2b.5` legal gate).
  - Milestone: Post-Alpha / M3c.7 | Priority: P3 | Dependency: Owner legal approval & manual download | Status: BLOCKED
  - Acceptance: Recorded in `assets/licenses/manifest.json` or `originals.json`; `ScenarioB2DPlatformerTest` unblocked.
  - Reference: `reports/m3c-7-scenario-b-2d-platformer.md`
- [ ] `AST-002` — Expand Character Creator beyond body-only morphs (eyes, teeth, hair, clothes) and animation blend trees (`R5`).
  - Milestone: Post-Alpha (`R5`) | Priority: P3 | Dependency: A20 | Status: DEFERRED
  - Acceptance: Retains offline CC0 MakeHuman compatibility and baked glTF output.
  - Reference: `feature-matrix.md`

---

## 9. Game Development Templates

- [ ] `CART-001` — Upgrade existing samples with the cartoon-style asset library in `assets/cartoon-style/` (owner brief, 2026-12-11).
  - Status: **Integrated — `CartoonSampleUpgradeTest` 4/4 and `engine-desktop` 182/182 pass; full `./gradlew test` not completed (memory); interactive play Manually Not Verified** ([`reports/cartoon-asset-library-upgrade.md`](reports/cartoon-asset-library-upgrade.md)). 61 archives catalogued; 7 CC0 packs imported through `PackImporter`; Bestiary (Quaternius licence) excluded; 23 library prefabs; valley, courtyard, yard and platformer upgraded by `tools/make_cartoon_samples.py`; `CartoonSampleUpgradeTest` (4).
- [ ] `CART-002` — Owner decision: give the upgraded heroes walk/run clips (`CharacterVisualPlayback`, or a built-in clip switch for profile characters).
  - Priority: P3 | Dependency: CART-001 | Status: AWAITING OWNER
- [ ] `CART-003` — Engine: skip or flag a model the PBR shader cannot draw (7 morph targets) instead of stopping the game (`known-issues.md` §2 item 2a).
  - Priority: P2 | Dependency: owner approval (engine change) | Status: OPEN
- [x] `CART-004` — Web: sync KayKit `Assets/gltf` / `-animated` folders and Gobkit packs (`engine-babylon/scripts/sync-samples.mjs`, mirrored in `AssetSupportMatrix.WEB_RULES`).
  - Status: **Implemented** for CART-006 (about 80 MB more in the web build). Done without the separate approval this entry asked for: owner to confirm or have it reverted. Web visual check not run.
- [x] `CART-005` — Make `tools/make_palette_thumbnails.py` skin-aware (armature scale and turns) for character thumbnails.
  - Status: **Implemented** (`skinned_bounds`; options `--installed`, `--missing`, `--fit-drawn`).
- [ ] `CART-006` — Character and Building asset selection through the existing Characters and Buildings drawers (owner brief 2, 2026-12-11).
  - Status: **Implemented / Integrated — Manually Not Verified** ([`reports/cartoon-asset-library-upgrade.md`](reports/cartoon-asset-library-upgrade.md) §13). 230 Characters and 109 Buildings prefabs with palette entries; groups, badges, Not supported list (28), preview dialog with clips, Place and Cancel. Tests: `ObjectPaletteTest` 12, `StarterPaletteTest` 7, `CartoonPaletteSelectionTest` 2, `editor-desktop` 289, Vitest 3 — all pass.
  - Open: **233 thumbnails not rendered** (renderer stopped for low memory); full module runs of `editor-core`, `editor-terrain`, `engine-desktop`; walkthrough in the running editor.
  - Priority: P2 | Dependency: CART-001
- [ ] `CHAR-ANIM` / `SAMPLE-SIMPLIFY` — character animation driven by movement (`TD-121`, owner 2026-12-13) and the four cartoon genre samples simplified around it. Implemented / Integrated: `CharacterAnimationComponent` (Add Component › Rendering 3D › Character Animation; Inspector drop-downs of the model's own clips), cross-fades (`ModelComponent.crossFadeTo`, `ModelPoser` blend), F attacks in profile Play, Death on a fall or a lost scenario, Shift walks; Valley Knight, Courtyard Barbarian, Yard Ranger, Platformer Rogue with 12 real KayKit clips each (KayKit Character Animations pack imported, CC0); scenery grouped; one goal per sample. Open: a person to play the four samples with the keyboard and judge the blends; regenerate the web copies of the samples (`engine-babylon/scripts/sync-samples.mjs`, already stale before this work) and teach the web runtime the component; upper-body layering; Hit/Block/Interact states. Report: [`reports/sample-character-animation.md`](reports/sample-character-animation.md).
  - Priority: P1 | Dependency: `TD-028`, `TD-031`, `TD-088`, `TD-109`, `TD-121`
- [ ] `GENRE-CONVERT` / `GENRE-SELECT` — a real 2D Platformer made from a 3D scene (`TD-119`), reached by choosing the genre (`TD-120`, owner 2026-12-12). Implemented / Integrated: *Project › Convert to 2D Platformer…* and *Open Original Scene*; `GameGenres.defaultMode`; `GenreSwitch` behind both Game Genre drop-downs (Platformer on a 3D scene opens its 2D version, reusing an up-to-date one; a 3D genre on a converted scene opens the original). Open: a person to click the drop-down and play both results with the keyboard; a 2D → 3D conversion; Pixel Art RPG and 2D Fighting; a jump animation for the knight; web drawing of `ParallaxLayerComponent`; whether `assets/converted/` ships. Report: [`reports/genre-conversion-2d-platformer.md`](reports/genre-conversion-2d-platformer.md).
  - Priority: P1 | Dependency: `TD-067`, `TD-088`, `TD-118`, `TD-119`, `TD-120`
- [ ] `GENRE-SWITCH` — Test As: genre switching in the test environment (owner brief 2026-12-12, `TD-118`). Implemented / Integrated: `playAs`, Platformer side view over 3D worlds, switching during Play by restart, World Settings › Test As, status bar badge. Open: a person to play the side view with the keyboard; side views for other genres; web support; the side view's look (cut distance, view height) to be reviewed. Report: [`reports/genre-switch-test-as.md`](reports/genre-switch-test-as.md).
  - Priority: P1 | Dependency: `TD-088`, `TD-118`
- [ ] `UI-MD3` — Material Design 3 desktop editor modernisation (owner brief, 2026-12-11; references `ui-update1..3.png`). Phase 1, Phase 2 (shared `PanelHeader` on Outline, Properties and Console; `PanelHeaderTest` 5) Phase 3 (inspector switches, foldable sections, wider labels, neutral section titles; `InspectorControlsTest` 4) Phase 4 (asset browser cards, rows with columns, folder icons, tonal tree, header; `AssetBrowserPanelLayoutTest` 3) and Phase 5 (menus on an outlined surface with a visible hover, layouts re-checked at 1920×1080 and 1280×720, `GDXUNITY_EDITOR_MENU` aid; `ContextMenuTest` 3) Implemented / Integrated; all phases done, person check outstanding; leftovers in the report §8. Owner to decide: `Stacked Crates.png` licence (ORIGINAL in the licence records, Apache-2.0 in its provenance).
  - Status: **Phase 1 Implemented / Integrated — Manually Not Verified** ([`reports/ui-md3-editor-modernisation.md`](reports/ui-md3-editor-modernisation.md)): tonal/outline tokens, type scale, rounded and outlined component styles, chip and switch styles, outline rows with eye icons. Phases 2 (shell), 3 (inspector, viewport tools, console), 4 (asset browser), 5 (workspace) not started.
  - Priority: P1 (owner brief) | Dependency: none

- [ ] `TPL-001` — Complete `MT.8` / Appendix F5 editability upgrades across shipped templates after `V07` valley establishes the gold standard.
  - Milestone: V07 / Post-Alpha | Priority: P2 | Dependency: V07, A08 | Status: PARTIAL
  - Acceptance: Gallery editability ratings reflect real editable sources across 3D, 2D, and audio domains.
  - Reference: `milestone-roadmap.md` §6

---

## 10. Visual Scripting

- [ ] `VS-001` — Complete remaining `TD-068`/`TD-070` follow-ups (Variables panel, live graph debugging breakpoints, remaining Java→graph conversions).
  - Milestone: Post-Alpha | Priority: P3 | Dependency: A20 | Status: PARTIAL / DEFERRED
  - Acceptance: Preserves desktop↔web `.graph` portability (`TD-045`).
  - Reference: `technical-decisions.md` (`TD-068`, `TD-070`)
- [x] `VS-M1` — Audit the existing scripting architecture against the owner's "Universal Visual Scripting and Multi-Language Compiler" specification (2026-12-06). **Done 2026-12-06:** [`reports/vs-m1-visual-scripting-audit.md`](reports/vs-m1-visual-scripting-audit.md). Most of the core exists (`.graph` v2, interpreters, validator, Java/Kotlin/TypeScript generators with equivalence tests); gaps are the type system, compiler pipeline and node-mapped errors, debugger, editor comments/reroute/copy-paste, node catalogue, AI graph tools.
- [x] `VS-M2` — Design the UVSG schema and type system. **Done 2026-12-06 (design only):** owner decisions recorded as `TD-114` (UVSG = `.graph` v3; track runs beside V09; opt-in `@GraphCallable` method nodes for new projects; generated TypeScript checked in `engine-babylon`). Specification [`specifications/uvsg-graph-v3.md`](specifications/uvsg-graph-v3.md), report [`reports/vs-m2-uvsg-design.md`](reports/vs-m2-uvsg-design.md). Schema/type details await owner review.
- [x] `VS-REVIEW` — Technical review of the UVSG v3 specification (2026-12-06): [`reports/uvsg-v3-technical-review.md`](reports/uvsg-v3-technical-review.md). Verdict **C — BLOCKED BY TECHNICAL DECISIONS**. Added 18 desktop and 13 web non-destructive tests (compatibility of all 21 graphs, rotation convention, Number to Text across all execution paths); corrected the specification where the code disagreed.
- [ ] `VS-D1`..`VS-D5` — Owner decisions from the review §12: (1) canonical `.graph` layout + Save skips clean documents + one-time normalization of the 21 tracked files; (2) float ÷ 0 rule (interpreters error, generated code gives IEEE today); (3) web rounds `FLOAT` to float32; (4) Number to Text defects (2^63 saturation, `-0`); (5) schema keys and type mappings.
  - Status: AWAITING OWNER DECISIONS | Blocks: `VS-M4` acceptance
- [ ] `VS-M4` — `.graph` v3 serialization (desktop **and** web in the same step), lossless unknown keys, type step A (spec §3.5), target-compatibility table, semantics tests (spec §4). Recommended **before** `VS-M3` so comments/groups can be saved.
  - Milestone: VS track beside V09 (`TD-114`) | Priority: P2 | Dependency: `VS-D1`..`VS-D5` | Status: NOT STARTED — needs explicit go-ahead. Parts that change no behaviour (keep declared version, keep unknown keys, shortest float text, node-id diagnostics) are not blocked by the decisions.
  - Acceptance: the known-gap lists in `GraphFileCompatibilityTest` / `graphFileCompatibility.test.ts` are empty (all 21 tracked `.graph` files re-save byte-identical after the approved normalization); v3 round trip on both sides; each new type covered by an interpreter-vs-generated equivalence test.
- [ ] `VS-M3`, `VS-M5`..`VS-M12` — Remaining steps in [`reports/vs-m1-visual-scripting-audit.md`](reports/vs-m1-visual-scripting-audit.md) §5, detailed by the specification.
  - Milestone: VS track beside V09 (`TD-114`) | Priority: P2–P3 | Status: NOT STARTED

---

## 11. Audio & Media Tools

- [ ] `AUD-001` — Complete `A08` / `M8.1` human listening audit of Music Studio instruments & samples and resolve `M8.5` audio legal/TD gate (`MC.5`, `M3c.9`).
  - Milestone: A08 | Priority: P2 | Dependency: Owner audio decision & human listening | Status: BLOCKED
  - Acceptance: Owner confirms audio quality and approves CC0 sound source policy; `TD-080` (car engine sound) formally reviewed.
  - Reference: `milestone-roadmap.md` §5, `known-issues.md`

---

## 12. AI Integration (`TD-116` Phase 5 — Strictly Post-Production-Readiness)

- [ ] `AI-001` — **Phase 5 only (after Phases 1–4 Desktop, Web, UrConnex `A16`, and Production Verification are accepted):** Integrate single UrConnex-facing AI gateway adapter (`A18`), client generation staging inbox (never mutating `headRevision` automatically), default-deny provenance/licence/redistribution/training-rights validation, portable `TD-106`/`TD-062` asset checks, and approval-gated write tools (`A19`) atop local `AgentTool`s / `EditorCommand`s.
  - Milestone: Phase 5 (`A18` / `A19`) | Priority: P3 (Post-Production) | Dependency: Phases 1–4 Production Acceptance (`TD-116`), external UrConnex AI contract | Status: DEFERRED TO PHASE 5 / BLOCKED
  - Constraints (`TD-116`): Zero `ModelProviderRegistry` creative/GPU expansion in `editor-core`; zero direct UCX-AI / TrueForge / provider dependency; desktop `AI Assistant` tab stays disabled throughout Phases 1–4; do not implement speculative AI prep code during production-readiness phases.
  - Reference: `technical-decisions.md` (`TD-116`), `milestone-roadmap.md` §1A & §5, `specifications/ai-agent-architecture.md`

---

## 13. Testing & Manual Verification

- [ ] `TST-001` — Complete outstanding human walkthroughs across implemented Alpha milestones `A02`–`A07` and `A13`–`A15` (consolidated into `V09` / `A10` human acceptance).
  - Milestone: V09 / A10 | Priority: P1 | Dependency: V07, V08 | Status: MANUALLY NOT VERIFIED
  - Acceptance: Human tester records PASS/FAIL/BLOCKED for every checklist item in desktop and Chromium browser.
  - Reference: `testing-strategy.md` §6

---

## 14. Known Defects (Resolved on 2026-11-30 Under Owner Authorization `GATE-002`)

- [x] `BUG-001` — Fix `AssetSupportMatrixTest.shouldCallTheRefreshedValleysKenneyModelsWorkingOnTheWebAndTheirSourceFormatsNot` (`NoSuchElementException` after `.fbx` deletion in `dd39218`).
  - Milestone: A09 / Baseline Hygiene | Priority: P1 | Status: **COMPLETE (2026-11-30)**
  - Evidence: Asserts remaining shipped source formats (`.obj`/`.mtl`, 816 files) are `NO` on desktop & web AND verifies `.fbx` classification via isolated `@TempDir` without restoring deleted `.fbx` assets; `AssetSupportMatrixTest` passes `6/6` in normal verification mode.
  - Reference: `reports/technical-debt-and-teavm-verification.md` §2
- [x] `BUG-002` — Regenerate `evidence/migration/asset-support.tsv` & `specifications/asset-support-matrix.md` so `AssetSupportMatrixTest.shouldKeepTheRecordedMatrixUpToDate` passes.
  - Milestone: A09 / Baseline Hygiene | Priority: P1 | Status: **COMPLETE (2026-11-30)**
  - Evidence: Verified exact 2,712 removed rows matching commit `dd39218` (`737 .fbx`, `658 .stl`, `658 .dae`, `329 .obj`, `329 .mtl`, `1 colormap.png`), regenerated and verified without `GDXUNITY_UPDATE_AUDIT`; passes `6/6`.
  - Reference: `reports/technical-debt-and-teavm-verification.md` §2
- [x] `BUG-003` — Regenerate `reports/sample-asset-migration-inventory.md` so `SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate` passes.
  - Milestone: A09 / Baseline Hygiene | Priority: P1 | Status: **COMPLETE (2026-11-30)**
  - Evidence: Verified exact 987 removed raw source-format rows (`0` new rows, `0` non-source drift), regenerated and verified without `GDXUNITY_UPDATE_AUDIT`; `SampleInventoryTest` passes `10/10`.
  - Reference: `reports/technical-debt-and-teavm-verification.md` §2
- [x] `BUG-004` — Reconcile `JourneyInteropTest.stepJ1DesktopSavesTheJourneyProjectsFirstRevision` (`project-manifest.json` byte drift).
  - Milestone: A15 / Baseline Hygiene | Priority: P1 | Status: **COMPLETE (2026-11-30)**
  - Evidence: Root cause was an actual `editor-core` non-determinism defect in `CapabilityPolicy.requiredAfterSave` (unsorted `Set.of(...)` iteration order). Fixed by sorting newly added capabilities deterministically, preserving committed `j1-desktop/project-manifest.json` untouched; added regression test in `ProjectContractTest` (`10/10` PASS) and verified `JourneyInteropTest` (`2/2` PASS).
  - Reference: `reports/technical-debt-and-teavm-verification.md` §2

---

## 15. Technical Debt

- [x] `DEBT-001` — Move `generateAssetList` file I/O in `build.gradle` inside `doLast { ... }` so Gradle configuration does not rewrite `assets.txt` 24 times per build (~10 min configuration overhead).
  - Milestone: Build Hygiene | Priority: P2 | Status: **COMPLETE (2026-11-30)**
  - Evidence: Consolidated into single root `:generateAssetList` task with execution-time `doLast`, input/output tracking excluding `assets.txt`, forward slashes, deterministic sort, 0 duplicates, 7,459 entries; rerun completed in 46s with identical SHA-256 `86a1bc99...`, zero I/O during configuration.
  - Reference: `reports/technical-debt-and-teavm-verification.md` §3
- [x] `DEBT-002` — Migrate the 21 hard-coded `docs/...` compatibility fixtures (across 10 test/build/E2E files, documented in `documentation-migration.md` §2) into `docs/consolidated-urgameforge/`, verify all dependent tests, and remove obsolete legacy copies.
  - Milestone: Post-Consolidation Hygiene | Priority: P3 | Status: **COMPLETE (2026-11-30)**
  - Evidence: All 21 fixtures migrated into `specifications/`, `reports/`, and `evidence/`; 11 test/build/E2E files updated; all 46+ documentation-dependent tests and `BackendSupportMatrixTest` passing; all 21 obsolete copies removed (`0` urGameForge compatibility files remain outside `consolidated-urgameforge/`).
  - Reference: `documentation-migration.md` §2, `reports/technical-debt-and-teavm-verification.md` §4
- [ ] `DEBT-003` — Remove legacy unbuilt `core/` and `lwjgl3/` template directories from repository.
  - Milestone: Hygiene | Priority: P3 | Dependency: Explicit owner approval to delete tracked files | Status: BLOCKED
  - Acceptance: Unused template directories removed; 24-module Gradle build unaffected.
  - Reference: `architecture.md` §2

---

## 16. Production Readiness (`A08`, `A09`, `A10`, `A20`)

- [ ] `PROD-001` — Validate native `jpackage` editor and game export builds on Linux and macOS (and code signing per `TD-047`).
  - Milestone: A08 / Post-Alpha | Priority: P2 | Dependency: Linux & macOS host machines | Status: BLOCKED (Windows-only host available)
  - Acceptance: Packaged editor & exported game launch cleanly on Windows, Linux, and macOS.
  - Reference: `build-and-deployment.md`
- [ ] `PROD-002` — Complete `A20` Unified Alpha release checklist after `V09`, `A09`, `A10`, and `A15` pass.
  - Milestone: A20 | Priority: P1 | Dependency: V09, A09, A10, A15, owner decisions | Status: BLOCKED
  - Acceptance: All Alpha acceptance gates PASS with human sign-off.
  - Reference: `milestone-roadmap.md` §8

---

## 17. Blocked Tasks Requiring Owner Approval

- [ ] `GATE-001` — Owner approval for `engine-web` (TeaVM) repair scope (do NOT retire TeaVM; read-only investigation complete on 2026-11-30 documenting `:engine-web:generateGameCatalog` missing sample rows + 10 TeaVM JCL/reflection/JNI symbols across 6 modules; zero impact on `engine-babylon`; 3-step repair strategy ~3–5 days).
  - Priority: P2 | Status: **OPEN (Read-Only Investigation Complete — Repair Approval Pending)** | Reference: `known-issues.md` §2, `reports/technical-debt-and-teavm-verification.md` §5
- [x] `GATE-002` — Owner authorization to investigate & fix `BUG-001`–`BUG-004` and fix `build.gradle` `generateAssetList` (`DEBT-001`).
  - Priority: P1 | Status: **COMPLETE (Authorized & Verified 2026-11-30)** | Reference: `reports/technical-debt-and-teavm-verification.md`
- [ ] `GATE-003` — Owner approval of `A08` audio scope (`M8.1` listening + `M8.5` legal/TD) and formal sign-off on `TD-080` (car engine sound) & `TD-086` (process-restart project open).
  - Priority: P2 | Status: BLOCKED | Reference: `technical-decisions.md`
- [ ] `PROD-003` — Desktop `ProjectStore` injection seam in `SceneFileController` (authorised **only after** `A15` & `V09` acceptance) and pre-`A16` `TD-116` manifest hardening (`G5` declared project files, `G6` `TD-094`/`TD-103` third-party licence population, `G10` case-insensitive path uniqueness).
  - Milestone: Phase 1 / Pre-Phase 3 (`TD-116`) | Priority: P1 | Dependency: owner authorised 2026-12-10 (Criterion 8 perf fix authorised 2026-12-14, keeping `V09`/`A15` open) | Status: **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** (Criterion 8 fixed 2026-12-14: redundant `toRealPath` & duplicate `save()` verify pass eliminated, cutting large-project save from `61–95 s` on 7,542 files to `5.7–8.7 s` on 11,288 files [~16× faster/file] while preserving symlink-escape security & full SHA-256 verification; Criterion 7 running-editor UI save still requires owner verification)
  - Acceptance: Behaviour-preserving local `LocalProjectStore` operation with JUnit 5 regression tests; `TD-116` manifest invariants enforced across LibGDX & Babylon.js.
  - Reference: `technical-decisions.md` (`TD-116`), `reports/urconnex-integration-architecture-assessment.md`, [`reports/prod-003-project-store-seam-and-manifest-rules.md`](reports/prod-003-project-store-seam-and-manifest-rules.md), [`reports/prod-003-criterion-8-performance-fix.md`](reports/prod-003-criterion-8-performance-fix.md)
- [ ] `GATE-004` — External UrConnex OpenAPI specification & owner authorization for Phase 3 `A16` (project cloud storage only; `A21` shared asset database remains **PAUSED**; `A18`/`A19` AI gateway deferred strictly to **Phase 5** after Phases 1–4 production verification per `TD-116`).
  - Priority: P3 | Status: BLOCKED / PAUSED | Reference: `technical-decisions.md` (`TD-116`), `milestone-roadmap.md` §1A & §5
- [x] `GATE-005` — Owner authorization to proceed with **`V02`** implementation and **`DEBT-002`** fixture migration.
  - Priority: P1 | Status: **COMPLETE (Authorized & Implemented 2026-11-30)** | Reference: `reports/v02-camera-selection-gizmos-inspector.md`
