# urGameForge — Authoritative Operational TODO List

**Primary task list for all coding agents and human contributors.**
Update task checkboxes and statuses after every meaningful milestone or verification run. Do not create duplicate tasks, and never mark an item complete without repository evidence (or human execution for manual checks).

---

## 1. Current Milestone (`V01` — Implemented & Integrated; Human Sign-Off Pending)

- [ ] `V01-M01` — Human walkthrough: verify window title (`Untitled - urGameForge`) and header (`urGameForge / Untitled`) on desktop (`./gradlew :editor-desktop:run`).
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Brand matches `TD-112` with zero package/schema breakage.
  - Reference: `reports/v01-shell-and-branding.md` §5
- [ ] `V01-M02` — Human walkthrough: resize editor between `1280x720` and `1920x1080` and verify responsive `Properties` panel across `Terrain`, `Objects`, `Buildings`, and `Characters`.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Zero horizontal clipping or widget overlap at both sizes.
  - Reference: `reports/v01-shell-and-branding.md` §5
- [ ] `V01-M03` — Human walkthrough: test `Properties` header collapse (`×`) and status-bar restore (`Properties: off` → `auto`), confirming `>= 70%` viewport share collapsed.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Single-click collapse hides inspector; status bar or tool tab restores it.
  - Reference: `reports/v01-shell-and-branding.md` §5
- [ ] `V01-M04` — Human walkthrough: verify top `Assets`, `Layers`, `Scripts` tabs and bottom `Assets | Layers | Console` links stay synchronized without duplicate panels.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Single shared `PanelLayout` state across top and bottom controls.
  - Reference: `reports/v01-shell-and-branding.md` §5
- [ ] `V01-M05` — Human walkthrough: hover and click the disabled `AI Assistant` tab.
  - Milestone: V01 | Priority: P2 | Dependency: V01 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Honest tooltip and status explanation (`A18`/`A19` pending) displayed; no crash or misleading prompt UI.
  - Reference: `reports/v01-shell-and-branding.md` §5
- [ ] `V01-M06` — Human walkthrough: exercise all 7 left-rail tools (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`) and toggle `Settings → Panels → Switch Studio / World Layout` fallback and back.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Every rail tool activates cleanly; `TD-107` `WORLD` fallback opens and switches back without losing scene state.
  - Reference: `reports/v01-shell-and-branding.md` §5
- [ ] `V01-M07` — Human walkthrough: type `w`, `e`, `r`, `f` inside Objects search field and Properties text fields.
  - Milestone: V01 | Priority: P1 | Dependency: V01 implementation | Status: MANUALLY NOT VERIFIED
  - Acceptance: Keyboard focus isolation prevents global tool shortcuts from firing during text entry.
  - Reference: `reports/v01-shell-and-branding.md` §5

---

## 2. Immediate Outstanding Tasks (Next Authorized Milestone: `V02`)

### V02 — Camera, Selection, Gizmos & Inspector

- [ ] `V02-001` — Verify and refine default isometric orthographic camera navigation (smooth orbit/pan/zoom, **Fit World**, **Fit Selection**) while preserving Top, Perspective, and 2D camera modes.
  - Milestone: V02 | Priority: P1 | Dependency: V01 | Status: NOT STARTED
  - Acceptance: Default sample opens in clean isometric orthographic framing; Fit World / Fit Selection work in automated tests and live runs.
  - Reference: `milestone-roadmap.md#v02`
- [ ] `V02-002` — Ensure grid toggle and snapping controls operate independently with clear UI/shortcut access.
  - Milestone: V02 | Priority: P1 | Dependency: V01 | Status: NOT STARTED
  - Acceptance: Grid visibility and transform/placement snapping toggle independently and persist cleanly across tool switches.
  - Reference: `milestone-roadmap.md#v02`
- [ ] `V02-003` — Verify and tighten 7 left-rail tool mappings (Select, Paint, Sculpt, Move, Rotate, Scale, Erase) and contextual right `Properties` switching (tool settings vs. entity transforms, ownership, components, Customize).
  - Milestone: V02 | Priority: P1 | Dependency: V01 | Status: NOT STARTED
  - Acceptance: Switching tools/selections updates gizmos, viewport interaction, and inspector deterministically with one undo command per gesture.
  - Reference: `milestone-roadmap.md#v02`
- [ ] `V02-004` — Resolve deferred V01 compact brush-control spacing (`LevelPalette` `COMPACT_LABEL_WIDTH` 66→74 px, `COMPACT_SLIDER_WIDTH` 112→104 px).
  - Milestone: V02 | Priority: P2 | Dependency: V01 | Status: PENDING
  - Acceptance: Crisp visual gap between `Brush Size` label and slider track at `1280x720` with zero horizontal overflow.
  - Reference: `reports/v01-shell-and-branding.md` §6
- [ ] `V02-005` — Resolve deferred V01 `PlayersPanel` horizontal overflow inside compact `World Settings → Players` sub-tab.
  - Milestone: V02 | Priority: P2 | Dependency: V01 | Status: PENDING
  - Acceptance: `PlayersPanel` stacks vertically in compact side-panel mode so semantics note and player cards fit cleanly within 280 px without horizontal scrollbar.
  - Reference: `reports/v01-shell-and-branding.md` §6
- [ ] `V02-006` — Refine single-pane isometric viewport corner overlay (`Isometric < > | - Max x` chip in `MultiViewportArea`).
  - Milestone: V02 | Priority: P2 | Dependency: V01 | Status: PENDING
  - Acceptance: Clean, unobtrusive single-pane viewport controls without duplicating the top-right camera selector.
  - Reference: `reports/v01-shell-and-branding.md` §6
- [ ] `V02-007` — Add real-input headless & integration tests verifying camera/selection/undo preservation across workspace switches and Play/Stop plus saved geometry assertions.
  - Milestone: V02 | Priority: P1 | Dependency: V02-001..V02-003 | Status: NOT STARTED
  - Acceptance: Automated tests exercise real input interactions, undo per gesture, and saved scene geometry (not screenshots alone).
  - Reference: `milestone-roadmap.md#v02`

---

## 3. Upcoming Milestones (`V03`–`V09`)

- [ ] `V03-001` — Implement world-space tiled PBR terrain splatting (`TerrainMeshBuilder`/`TerrainGpu`, albedo/normal/roughness for Grass, Dirt, Rock, Sand, Snow, Gravel, slope rock cliff transitions, improved normals, brush preview) under approved `TD-113`.
  - Milestone: V03 | Priority: P1 | Dependency: V02, `TD-113` | Status: NOT STARTED
  - Acceptance: Editable hills/cliffs/paths render with tiled PBR materials; existing `version: 1` `.terrain` files load unchanged; Jolt heightfield collision, holes, paint weights, undo, and desktop↔web round trip pass tests.
  - Reference: `milestone-roadmap.md#v03`, `technical-decisions.md` (`TD-113`)
- [ ] `V04-001` — Audit and tune sunlit lighting, directional shadows (`ShadowBounds`), ambient/IBL `SkyLightComponent`, ACES tone mapping, distance fog, and measurable `RenderQuality3D` presets (`TD-113`).
  - Milestone: V04 | Priority: P1 | Dependency: V03, `TD-113` | Status: NOT STARTED
  - Acceptance: Same-camera before/after comparisons show improved sunlit readability and shadow stability; quality presets measurably change frame cost; SSAO proposed only if profiling justifies it.
  - Reference: `milestone-roadmap.md#v04`, `technical-decisions.md` (`TD-113`)
- [ ] `V05-001` — Upgrade editable water surfaces with shoreline depth/color blending, animated surface, and subtle shore foam, plus editable bounded waterfall visual asset/effect (`TD-113`).
  - Milestone: V05 | Priority: P1 | Dependency: V03, V04, `TD-113` | Status: NOT STARTED
  - Acceptance: Placement, resize, persistence, terrain intersection, depth ordering, and web degradation tested; visual-only semantics clearly documented.
  - Reference: `milestone-roadmap.md#v05`, `technical-decisions.md` (`TD-113`)
- [ ] `V06-001` — Audit local licensed vegetation/rocks/houses/foliage/characters, refine searchable thumbnail browser, placement ghost, deterministic seeded scatter with undo, and evaluate instancing/LOD (`TD-096`).
  - Milestone: V06 | Priority: P1 | Dependency: V02, V03 | Status: NOT STARTED
  - Acceptance: Cohesive licensed offline starter set; missing-asset/cache/licence tests pass; no unapproved downloads.
  - Reference: `milestone-roadmap.md#v06`
- [ ] `V07-001` — Author original editable `64 × 64` reference valley sample (mountains, forest, grass, paths, houses, lake, island, waterfall, Action RPG + 3D + scenario objective) in first-run Template Gallery (`Play Sample` & `Use as Template`).
  - Milestone: V07 | Priority: P1 | Dependency: V03–V06, A08 | Status: NOT STARTED
  - Acceptance: Original immutable; terrain edit, house Customize, ownership, rule edit, Play/Stop, save/reopen, and export verified.
  - Reference: `milestone-roadmap.md#v07`
- [ ] `V08-001` — Adapt `engine-babylon` web editor to `TD-112` visual hierarchy, isometric camera, and `TD-113` terrain/material/water/asset rendering with bidirectional valley round trip in Chromium Playwright.
  - Milestone: V08 | Priority: P1 | Dependency: V01–V07, A12–A15 | Status: NOT STARTED
  - Acceptance: Real Chromium canvas interactions and bidirectional valley round trip pass; visual parity gaps explicitly documented; desktop-only features preserved losslessly.
  - Reference: `milestone-roadmap.md#v08`
- [ ] `V09-001` — Execute full visual, functional, performance (target 30+ FPS at `1280x720` on owner laptop), and human acceptance suite; refresh `A09`/`A10`/`A13`–`A15` and obtain owner sign-off to retire `WORLD` fallback.
  - Milestone: V09 | Priority: P1 | Dependency: V01–V08 | Status: NOT STARTED
  - Acceptance: Side-by-side desktop/web captures reviewed by owner; measured median/p95 frame times & budgets approved; human walkthrough recorded PASS.
  - Reference: `milestone-roadmap.md#v09`

---

## 4. Engine Development

- [ ] `ENG-001` — Fix `SceneRenderer2D.dispose()` and `SceneRenderer3D.dispose()` to comply with `TD-008` (`ResourceDisposalException` with suppressed causes instead of swallowing errors).
  - Milestone: Technical Debt | Priority: P3 | Dependency: None | Status: NOT STARTED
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

---

## 6. Web Editor Development (`engine-babylon`)

- [ ] `WEB-001` — Document and surface desktop handoff notices clearly for unsupported web capabilities (`AtmosphereComponent`, `WaterBodyComponent`, `PostProcessVolumeComponent`, `TerrainPath`, `CircleCollider2D`, Java scripts, 3D mesh editing, 2D Studio).
  - Milestone: V08 | Priority: P2 | Dependency: V08-001 | Status: NOT STARTED
  - Acceptance: Capability policy accurately reports missing optional/required features without silent data loss (`TD-106`).
  - Reference: `specifications/contracts/capability-matrix.md`, `milestone-roadmap.md#v08`
- [ ] `WEB-002` — Refresh `A15` cross-platform desktop↔web journey against `V07` reference valley and `V08` web shell.
  - Milestone: A15 / V08 | Priority: P1 | Dependency: V07, V08 | Status: PARTIAL
  - Acceptance: Bidirectional valley edits (terrain, objects, ownership, rules, Play profile) round-trip cleanly in desktop & Chromium.
  - Reference: `milestone-roadmap.md` §5

---

## 7. Rendering & Terrain

- [ ] `RND-001` — Profile optional SSAO and shadow cascade / `ShadowBounds` tuning on Intel Iris Xe during `V04` before enabling any post-process cost by default.
  - Milestone: V04 | Priority: P2 | Dependency: V03 | Status: NOT STARTED
  - Acceptance: Measured frame time comparison (`LOW`/`MEDIUM`/`HIGH`) recorded in V04 report.
  - Reference: `milestone-roadmap.md#v04`, `technical-decisions.md` (`TD-113`)
- [ ] `RND-002` — Evaluate GPU instancing / LOD for repeated vegetation and props (`TD-096`) during `V06` against measured valley draw calls and frame times.
  - Milestone: V06 | Priority: P2 | Dependency: V03 | Status: NOT STARTED
  - Acceptance: Adopted only where Intel Iris Xe measurements justify added complexity.
  - Reference: `milestone-roadmap.md#v06`, `technical-decisions.md` (`TD-096`)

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

---

## 11. Audio & Media Tools

- [ ] `AUD-001` — Complete `A08` / `M8.1` human listening audit of Music Studio instruments & samples and resolve `M8.5` audio legal/TD gate (`MC.5`, `M3c.9`).
  - Milestone: A08 | Priority: P2 | Dependency: Owner audio decision & human listening | Status: BLOCKED
  - Acceptance: Owner confirms audio quality and approves CC0 sound source policy; `TD-080` (car engine sound) formally reviewed.
  - Reference: `milestone-roadmap.md` §5, `known-issues.md`

---

## 12. AI Integration

- [ ] `AI-001` — Integrate shared UDX/UCX AI gateway and read-only assistant (`A18`), then enable approval-gated write tools (`A19`) atop existing 14 `AgentTool`s.
  - Milestone: A18 / A19 | Priority: P2 | Dependency: A16, external UDX AI contract | Status: BLOCKED
  - Acceptance: Authenticated gateway calls, read-only inspection first, explicit user approval + undoable `EditorCommand` batches for writes; desktop `AI Assistant` tab enabled only once verified.
  - Reference: `milestone-roadmap.md` §5, `specifications/ai-agent-architecture.md`

---

## 13. Testing & Manual Verification

- [ ] `TST-001` — Complete outstanding human walkthroughs across implemented Alpha milestones `A02`–`A07` and `A13`–`A15` (consolidated into `V09` / `A10` human acceptance).
  - Milestone: V09 / A10 | Priority: P1 | Dependency: V07, V08 | Status: MANUALLY NOT VERIFIED
  - Acceptance: Human tester records PASS/FAIL/BLOCKED for every checklist item in desktop and Chromium browser.
  - Reference: `testing-strategy.md` §6

---

## 14. Known Defects (Pre-Existing `dd39218` Failures — Preserved Unchanged)

*Per documentation-consolidation rules, these 4 pre-existing failures from commit `dd39218` are preserved honestly and NOT weakened or masked. Resolving them requires owner approval to refresh the affected audit tables/fixtures (`GDXUNITY_UPDATE_AUDIT=1` / `GDXUNITY_UPDATE_INTEROP=1`) and update the `.fbx` assertion.*

- [ ] `BUG-001` — Fix `AssetSupportMatrixTest.shouldCallTheRefreshedValleysKenneyModelsWorkingOnTheWebAndTheirSourceFormatsNot` (`NoSuchElementException` after `.fbx` deletion in `dd39218`).
  - Milestone: A09 / Baseline Hygiene | Priority: P1 | Dependency: Owner approval | Status: FAILING (PRE-EXISTING at `dd39218`)
  - Acceptance: Test updated to reflect approved asset retention policy and passes.
  - Reference: `known-issues.md` §1
- [ ] `BUG-002` — Regenerate `docs/migration/asset-support.tsv` & `docs/ASSET_SUPPORT_MATRIX.md` so `AssetSupportMatrixTest.shouldKeepTheRecordedMatrixUpToDate` passes.
  - Milestone: A09 / Baseline Hygiene | Priority: P1 | Dependency: Owner approval | Status: FAILING (PRE-EXISTING at `dd39218`)
  - Acceptance: Recorded matrix matches shipped `assets/` with zero stale rows.
  - Reference: `known-issues.md` §1
- [ ] `BUG-003` — Regenerate `docs/reports/sample-asset-migration-inventory.md` so `SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate` passes.
  - Milestone: A09 / Baseline Hygiene | Priority: P1 | Dependency: Owner approval | Status: FAILING (PRE-EXISTING at `dd39218`)
  - Acceptance: Inventory tables match shipped samples and assets.
  - Reference: `known-issues.md` §1
- [ ] `BUG-004` — Reconcile `JourneyInteropTest.stepJ1DesktopSavesTheJourneyProjectsFirstRevision` (`project-manifest.json` byte drift at `dd39218`).
  - Milestone: A15 / Baseline Hygiene | Priority: P1 | Dependency: Owner approval | Status: FAILING (PRE-EXISTING at `dd39218`)
  - Acceptance: Fixture diff audited and updated cleanly; desktop↔web interop test passes.
  - Reference: `known-issues.md` §1

---

## 15. Technical Debt

- [ ] `DEBT-001` — Move `generateAssetList` file I/O in `build.gradle` (lines 33–48) inside `doLast { ... }` so Gradle configuration does not rewrite `assets.txt` 24 times per build (~10 min configuration overhead).
  - Milestone: Build Hygiene | Priority: P2 | Dependency: Owner approval to edit `build.gradle` | Status: NOT STARTED
  - Acceptance: Full build configuration drops from ~10 minutes to seconds; `assets.txt` still generated when `generateAssetList` runs.
  - Reference: `known-issues.md` §3
- [ ] `DEBT-002` — Migrate the 10 hard-coded `docs/...` test/build paths (documented in `documentation-migration.md` §2) into `docs/consolidated-urgameforge/` in a small dedicated source-code PR once authorized, then remove the remaining legacy compatibility files.
  - Milestone: Post-Consolidation Hygiene | Priority: P3 | Dependency: Owner approval for small test/Gradle path updates | Status: NOT STARTED
  - Acceptance: All audit tests and `perfCompare` point to `docs/consolidated-urgameforge/`; zero legacy compatibility files remain outside `consolidated-urgameforge/`.
  - Reference: `documentation-migration.md` §2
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

- [ ] `GATE-001` — Owner decision on `engine-web` (TeaVM) module: formally retire/exclude from Alpha or authorize repair effort.
  - Priority: P2 | Status: BLOCKED | Reference: `known-issues.md` §2
- [ ] `GATE-002` — Owner decision on refreshing the 4 pre-existing `dd39218` audit/fixture test failures (`BUG-001`–`BUG-004`) and fixing `build.gradle` `generateAssetList` (`DEBT-001`).
  - Priority: P1 | Status: BLOCKED | Reference: `known-issues.md` §1, §3
- [ ] `GATE-003` — Owner approval of `A08` audio scope (`M8.1` listening + `M8.5` legal/TD) and formal sign-off on `TD-080` (car engine sound) & `TD-086` (process-restart project open).
  - Priority: P2 | Status: BLOCKED | Reference: `technical-decisions.md`
- [ ] `GATE-004` — External contracts & owner authorization for `A16` (UrConnex API), `A17` (VPS GPU jobs), `A18`/`A19` (UDX AI gateway), and `A21` (paused remote asset database).
  - Priority: P3 | Status: BLOCKED / PAUSED | Reference: `milestone-roadmap.md` §5
- [ ] `GATE-005` — Owner authorization to proceed with **`V02`** implementation (and optional small test-path cleanup `DEBT-002`).
  - Priority: P1 | Status: AWAITING AUTHORIZATION | Reference: `agent-handover.md`
