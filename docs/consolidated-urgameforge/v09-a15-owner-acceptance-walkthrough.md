# urGameForge — V09 & A15 Owner Acceptance Walkthrough

| Field | Value |
|---|---|
| **Date Prepared** | 2026-12-14 |
| **Repository** | `gdx-unity` (`urGameForge`) |
| **Git Branch** | `phase-12-3d-foundation` |
| **Actual Git HEAD** | `aa37a5b` (`UI advances`, 2026-12-14 08:29:23 +0200; child of `460ada3` `Interrupted`) *(note: earlier checkpoint docs still cite `460ada3`; uncommitted working tree preserved; no commit, push, reset, clean, or branch change performed)* |
| **Scope** | Owner interactive acceptance walkthrough for **V09 — Visual, Functional & Performance Acceptance** (`V09-M01`–`V09-M13`) and **A15 — Cross-Platform Journey** (Desktop ↔ Web), plus supporting open checks (`A09-M01`, `V10-003-M`, `V10-OBS-001`, `PRE5-W1`–`W8`/`D1`, cartoon asset picker, 5 upgraded samples, and `CART-003`) |
| **Current Gate Status** | **V09: NOT ACCEPTED (PARTIAL — MANUALLY NOT VERIFIED)** · **A15: NOT ACCEPTED (READY FOR OWNER REVIEW — `D-W1` OPEN)** |
| **Authoritative Sources** | [`project-status.md`](project-status.md), [`agent-handover.md`](agent-handover.md), [`milestone-roadmap.md`](milestone-roadmap.md), [`reports/v09-visual-functional-performance-acceptance.md`](reports/v09-visual-functional-performance-acceptance.md), [`reports/v09-v10-human-acceptance.md`](reports/v09-v10-human-acceptance.md), [`reports/a15-v09-acceptance-walkthrough.md`](reports/a15-v09-acceptance-walkthrough.md), [`reports/alpha-a15-cross-platform-journey.md`](reports/alpha-a15-cross-platform-journey.md), [`docs/cartoon-asset-recovery-final-acceptance-report.md`](../cartoon-asset-recovery-final-acceptance-report.md) |

> **Important:** Automated tests, headless contract runs, and agent-captured screenshots **do not** substitute for interactive human gameplay or editor walkthroughs. No owner acceptance has been granted for V09 or A15. Every manual result field in §8 is intentionally blank for owner completion.

---

## 1. Current Checkpoint & Verification Classification

### 1.1 Pre-Accepted Milestones & Binding Decisions (Unchanged)

- **Owner-Accepted Milestones:** `V00` (2026-11-30), `V01` (2026-12-10), `V07` (2026-12-07), `V10` (2026-12-07; follow-ups `V10-003-M` & `V10-OBS-001` still open), `A09` (2026-12-07; `A09-M01` manual close-dialog check still open).
- **Binding Approved Technical Decisions:** `TD-106` (shared lossless project contract), `TD-108` (Players/ownership), `TD-109` (deterministic Rules), `TD-110` (2 web Play profiles), `TD-111` (Playwright Chromium E2E), `TD-112` (`STUDIO` shell default + `WORLD` fallback until V09 sign-off), `TD-113` (V03–V05 PBR terrain, lighting, water/waterfalls), `TD-115` (controlled AC-power performance baseline & valley budget `≤ 16.7 ms` mean / `≤ 20.0 ms` p95 at `1280×720` default `MEDIUM`), `TD-116` (Production-First 5-phase strategy; AI strictly Phase 5).
- **Repository Discrepancy Noted:** `project-status.md` and `agent-handover.md` cite `HEAD: 460ada3` (`Interrupted`). Actual repository `HEAD` is `aa37a5b` (`UI advances`, committed 2026-12-14 08:29:23 +0200, child of `460ada3`). All uncommitted 2026-12-14 `CART-003`, thumbnail recovery, sample upgrade, and documentation files remain untouched in the working tree.

### 1.2 Verification Status Breakdown

| Classification | Items Covered |
|---|---|
| **Already Verified Automatically (Unit / Integration / Contract)** | Java 2026-12-14 targeted suites (`engine-render` 277/0, `editor-core` 763 with `TemplateProjectTest` rerun 6/0 & 1 expected Windows POSIX skip, `editor-terrain` 102/0, `engine-desktop` 187/0, `editor-desktop` 310 with 3 refreshed audit tables verified 24/0 in normal mode; earlier 24-module baseline 2,824 tests / 0 failures / 1 expected Windows POSIX skip); `CART-003` (`MorphTargetCompatibilityTest` 4/4 across all 208 Gobkit human models from 26 ZIPs + valid `bow_withString.gltf`); `python tools/record_original_assets.py --check` exit `0` (`525` originals); `A15` deterministic interop chain `vj1`–`vj4` (`ValleyJourneyInteropTest` 2/2, `valleyJourney.test.ts` 2/2), offline local store, conflict detection, version refusal, missing-asset check, and interrupted-save recovery (`ProjectContractTest`, `contract.test.ts`); `engine-babylon` `tsc --noEmit` 0 errors & Vitest **669/672** (3 verified pre-existing failures, 0 regressions). |
| **Already Verified Through Live Runtime Testing (Headless/Smoke GPU)** | 90-frame live GPU smoke tests (0 runtime errors) on all 5 upgraded samples (`action-rpg-valley-3d`, `action-rpg-iso-25d`, `third-person-yard-3d`, `platformer-profile-3d`, `first-person-range-3d`); 60-frame live GPU smoke test of `OfficeLady.glb` (7 morph targets, 0 crashes, exact `CART-003` diagnostic); A15 desktop game runtime (`--smoke-test=120`) and editor (`--smoke-test`, 180 frames) on `vj3-valley-desktop` (`evidence/a15/`); `TD-115` controlled AC-power performance measurement (`11.73 ms` mean / `14.68 ms` p95 at `1280×720` default `MEDIUM`, `perfCompare` exit `0`); Playwright Chromium clean-machine rerun `7/7` (V10 report §9.4). |
| **Verified Through Visual Inspection (Agent Stills)** | Fresh 2026-12-14 captures of all 5 upgraded samples (`evidence/cartoon-assets/after-*-2026-12-14.png`), spot-checked recovered thumbnails (`Knight (model).png`, `Medieval Windmill (Yellow).png`, `Player.png`), V01–V08 & V10 desktop/web captures, pre-acceptance web polish captures (`evidence/pre-acceptance-2026-12-08/`), and A15 desktop captures (`evidence/a15/vj3-desktop-{editor,runtime}-1280x720.png`). |
| **Requiring Interactive Owner Testing (`NOT TESTED`)** | All **V09** checks (`V09-M01`–`V09-M13`), **A15** Desktop Steps `A15-1`–`A15-6`, `A15-9`, `A15-10` and Web Steps `A15-8a`, `A15-9w`, `A15-10w`, **`A09-M01`**, **`V10-003-M`**, **`V10-OBS-001`**, **`PRE5-W1`–`W8`/`D1`**, interactive Characters/Buildings picker walkthrough (`CART-PICKER-M`), interactive gameplay of all 5 upgraded samples (`CART-SAMPLES-M1`–`M5`), and optional `CART-003-M` UI check. *(Individual `V02`–`V08` manual checklists also remain unrecorded outside V09.)* |
| **Blocked or Unresolved** | **`D-W1`** (High for A15): Web Studio has no "Open Project Folder" UI, never reads `project-manifest.json`, and loads terrains/models from bundled `engine-babylon/public/` — blocks **A15 Step 7** and **Step 8b** in the browser. **`O1`** (Low): `WEB_SUPPORTED` omits `terrain-edit/1`, `atmosphere/1`, and profile capabilities (no current impact). **3 pre-existing `engine-babylon` Vitest failures** (awaiting owner decision `DEC-WEB-TESTS`). |
| **Explicitly Deferred** | Cloud limits / cancelled uploads (`A16` / `A21`), `PROD-003`, `WEB-003`, `A18`–`A20` AI (Phase 5 per `TD-116`), Visual Scripting `VS-M4` (`VS-D1`–`VS-D5`), planar water reflections (deferred post-A15), TeaVM `engine-web` repair (`GATE-001`), `A08` audio (`GATE-003`), non-Windows `jpackage` hosts (`TD-047`), and rendering the 208 7-morph-target Gobkit human models (safely refused under `CART-003`). |

---

## 2. Prerequisites & Application Entry Points

- **Machine state:** Close heavy background apps, keep **≥ 4 GB free RAM**, and connect **AC power** before running `V09-M12`.
- **Desktop Editor:**
  ```powershell
  .\gradlew.bat :editor-desktop:run
  ```
- **Desktop Editor on a specific project:**
  ```powershell
  .\gradlew.bat :editor-desktop:run --args="--project <path>"
  ```
  *(Automatically opens `startScene` per the `O2` fix; `--scene <relpath>` also works.)*
- **Desktop Game Runtime:**
  ```powershell
  .\gradlew.bat :engine-desktop:run --args="--scene samples/<name>.json"
  ```
- **Web Studio (`engine-babylon`):**
  ```powershell
  cd engine-babylon; npm run dev
  ```
  Open `http://localhost:5173/editor.html` (or `http://localhost:5173/editor.html?scene=reference-valley-64-3d.json`) in Chrome.
- **Scratch project copy for A15** *(never edit `fixtures/contract-v1/interop/vj3-valley-desktop` in place — tests compare it byte for byte)*:
  ```powershell
  $W = "$env:TEMP\a15-walkthrough"
  Remove-Item -Recurse -Force $W -ErrorAction SilentlyContinue
  Copy-Item -Recurse fixtures\contract-v1\interop\vj3-valley-desktop "$W\project"
  ```
- **Manual screenshot folder (A15):** save captures to `docs/consolidated-urgameforge/evidence/a15/manual/`.

---

## 3. V09 — Ordered Owner Walkthrough (`V09-M01`–`V09-M13` & Supporting Checks)

### 3.1 Core V09 Acceptance Checklist (`V09-M01`–`V09-M13`)

| ID | Entry Point & Sample / Project | Exact Owner Action | Expected Visual, Functional & Performance / Stability Result | Supporting Evidence | PASS / FAIL / BLOCKED Criteria |
|---|---|---|---|---|---|
| **V09-M01** | Desktop Editor (`.\gradlew.bat :editor-desktop:run`) → `Project → New Game` → **Reference Valley (64x64)** | Select **Reference Valley (64x64)** and click **Use as Template** to create a scratch project. Compare the Studio layout and isometric framing against [`evidence/ui/urGameForge-target-2026-11-27.png`](evidence/ui/urGameForge-target-2026-11-27.png). | `urGameForge` Studio shell opens in Isometric view showing the 64×64 valley (snow peaks, forest, cottages, lake, island, waterfall), 7-icon left rail, green circular Play button, and `64 × 64 · Saved ✓` in status bar. Stable load with 0 console errors. | `evidence/v07/`, `evidence/v10/v10-1900-01.png`, `V07ReferenceValleyAndGalleryTest` | **PASS:** Clean Studio layout & valley render matching target. **FAIL:** Missing terrain/models, console errors, or broken layout. **BLOCKED:** Editor fails to launch. |
| **V09-M02** | Same scratch Reference Valley project | Open `Terrain → Sculpt` (Raise, Lower, Smooth) and sculpt a hill/cliff; open `Terrain → Paint`, paint two surfaces (e.g., Grass→Dirt, Sand→Gravel) with two different `Falloff` values. Press `Ctrl+Z` / `Ctrl+Y` for each stroke. | Dual terrain-conforming brush ring tracks slopes smoothly without stutter; triplanar cliff rock replaces stretched grass on steep faces with no chunk seams; falloff visibly feathers paint edges; 1 undo/redo entry per stroke. | `evidence/v03/`, `TerrainPbrSplattingTest`, `V10EditorWorkflowTest` | **PASS:** Smooth sculpting/painting + exact undo/redo. **FAIL:** Cracks/seams, stretched cliff textures, or broken undo. **BLOCKED:** Terrain tool unresponsive. |
| **V09-M03** | Same scratch Reference Valley project | Open `Assets` drawer → select a model → **Place in Scene**; also test `Objects`/`Buildings`/`Characters` drawers (see §3.2 `CART-PICKER-M`). Drag Move, Rotate, Scale gizmos; toggle `Grid` (`G`) and `Snap` (`X`) independently; press `Home` (Fit World), `F` (Fit Selection), and `Delete` + `Ctrl+Z`. | Model grounds cleanly on terrain; 3D selection outline hugs entity; gizmos sit at entity Z; `Grid` and `Snap` operate independently (10 u / 15° / 0.1 scale steps); `Home`/`F` frame smoothly; single undo per drag; 0 errors. | `evidence/v02/`, `evidence/v06/`, `TransformSnapAndV02FlowTest`, `V10EditorWorkflowTest` | **PASS:** Accurate placement, independent Grid/Snap, clean gizmo drags & undo. **FAIL:** Offset gizmos, coupled Grid/Snap, or lost undo. **BLOCKED:** Placement/gizmos unusable. |
| **V09-M04** | Same scratch Reference Valley project (`1280×720` and `1920×1080`) | In `Properties` / `World Settings`: (1) cycle a Lighting preset & edit a light; (2) change the lake's Water preset; (3) toggle a model's `Cast Shadows` / `Recv Shadows`. Collapse `Properties` (`×`) and `Layers`/`Assets`/`Console` drawers and inspect viewport share at both window sizes. | Live viewport reflects lighting, water, and shadow changes without shader glitches or stalls; zero horizontal clipping/scrollbars in `Properties` at `1280×720` and `1920×1080`; collapsing drawers yields a large unobstructed viewport (`>= 70%` collapsed). | `evidence/v04/`, `evidence/v05/`, `evidence/v01/`, `InspectorControlsTest`, `StudioShellLayoutTest` | **PASS:** Live updates, zero clipping, large collapsed viewport. **FAIL:** Clipped controls, horizontal overflow, or shader errors. **BLOCKED:** Cannot resize or open Properties. |
| **V09-M05** | Same scratch Reference Valley project | Open `World Settings → Players` → add a player → assign the Village Outbuilding to that player. Open `World Settings → Rules` → edit the welcome rule's message (include `:` e.g. `"Quest: reach the overlook"`). | Compact `Players` and `Rules` panels stack vertically with zero horizontal clipping (`EDT-005`, Known Issue #20 fix); `Rules` validation shows 0 problems. | `evidence/pre-acceptance-2026-12-08/desktop-edt005-o2-rules-1280x720.png`, `RulesPanelCompactLayoutTest` | **PASS:** Ownership & rule edit apply cleanly with 0 problems and no clipping. **FAIL:** Clipped fields or spurious validation errors. **BLOCKED:** Panels unreachable. |
| **V09-M06** | Same scratch Reference Valley project | Select a cottage wall → `Customize → Edit 3D Model` → extrude or move a face → save the edited mesh → click **Back to World**. | Edited wall renders cleanly with intact textures in World view; original shared `wall.glb` on the other building remains unchanged; camera and selection preserved; 0 errors. | `V07ReferenceValleyAndGalleryTest`, `A15` step `vj3` | **PASS:** Unique edited mesh saved & rendered; original intact. **FAIL:** Corrupted mesh, overwritten original, or lost scene state. **BLOCKED:** Customize mode fails to open. |
| **V09-M07** | Same scratch Reference Valley project | Press `Save` (`Ctrl+S`), close the desktop editor completely, relaunch and reopen the scratch project (`Project → Open` or `--project <path>`). | Status reads `Saved ✓` (including `:` in rule message); after reopen, every terrain edit, placed object, lighting/water change, player/ownership, rule message, and carved cottage wall is preserved identically. | `AtomicFilesTest`, `V10EditorWorkflowTest`, `EditorProjectStartSceneTest` | **PASS:** 100% persistence across restart with 0 errors. **FAIL:** Missing edits, save error, or corrupted terrain/scene. **BLOCKED:** Cannot reopen project. |
| **V09-M08** | Same scratch Reference Valley project *(overlaps A15 Desktop Steps `A15-9`–`A15-10`)* | Press **Play** (▶). Wait ~1 s to see the edited welcome message, walk/jump the Hero to the **Waterfall Overlook**, verify objective completion & victory, then press **Stop**. | Edited welcome message appears at ~0.5 s; Jolt terrain & object collision work smoothly with no hangs; reaching overlook marks objective `[x]` and triggers victory; **Stop** restores editor scene unchanged (`Saved ✓`). | `V07ReferenceValleyAndGalleryTest`, `PlayStopCycleRegressionTest` | **PASS:** Playable start-to-victory + clean Stop restore. **FAIL:** Missing message, broken collision/victory, or scene dirtied after Stop. **BLOCKED:** Play fails to start. |
| **V09-M09** | Same scratch Reference Valley project | Use the editor's **Export Game (Windows)** flow to export to a scratch folder, then launch the exported game executable. | Export succeeds with all required models, terrains, and licences; exported game launches and plays the valley without missing assets or crashes. | `V07ReferenceValleyAndGalleryTest` (export step) | **PASS:** Export builds & launches cleanly. **FAIL:** Export error, missing assets, or crash on launch. **BLOCKED:** Export tooling unavailable. |
| **V09-M10** | Web Studio (`cd engine-babylon; npm run dev` → `http://localhost:5173/editor.html?scene=reference-valley-64-3d.json`) *(overlaps A15 Web Steps `A15-7`–`A15-8`)* | Open Reference Valley in Chrome Web Studio (see A15 Step 7 for the `D-W1` project-folder blocker). Compare visual framing against Desktop at the same isometric camera, then resize the browser window from `1920 px` down to `1024 px`. | Web Studio opens in Studio layout with 6-layer terrain, sky/fog, water ripples/reflection, and waterfall spray/foam; UI stays usable across `1920 → 1024 px` without broken layout or console errors. *(Note: opening a custom desktop project folder directly is blocked by `D-W1`.)* | `evidence/v08/`, `evidence/v10/v10-12..16.png`, `evidence/pre-acceptance-2026-12-08/` | **PASS:** Visual parity within `TD-113` WebGL scope & clean resize (noting `D-W1`). **FAIL:** Broken layout, WebGL errors, or missing terrain/water. **BLOCKED:** Dev server or WebGL unavailable. |
| **V09-M11** | Desktop Editor (`.\gradlew.bat :editor-desktop:run`) | Test Windows Display Scaling at **125%** and **150%** (`Settings → System → Display → Scale`). Open Reference Valley and inspect header, left rail, Properties, and dialogs. | Text remains legible, buttons clickable, dialogs fit on screen, and no critical UI chrome becomes unreachable. | None (human-only check) | **PASS:** Usable at both 125% and 150%. **FAIL:** Unusable clipping, off-screen dialogs, or broken hit-testing. **BLOCKED:** Display scaling cannot be changed on test monitor. |
| **V09-M12** | Desktop Game Runtime (`.\gradlew.bat :engine-desktop:run --args="--scene samples/reference-valley-64-3d.json"`) | Close heavy apps, stay on AC power, and walk/orbit through Reference Valley at `1280×720` default `MEDIUM` quality. Judge interactive smoothness against the approved `TD-115` measurement (`11.73 ms` mean / `14.68 ms` p95 vs budget `≤ 16.7 ms` mean / `≤ 20.0 ms` p95). | Movement, camera orbit, water, and waterfall feel smooth (60 FPS target / ≥ 30 FPS minimum) without visible stutter, frame-time spikes, or thermal hitching. | `reports/a10-desktop-performance-investigation.md`, `evidence/performance/baseline-windows.tsv`, `TD-115` | **PASS:** Smooth interactive play consistent with `TD-115` budget. **FAIL:** Persistent stutter or sub-30 FPS lag. **BLOCKED:** Thermal/background load prevents fair run. |
| **V09-M13** | Decision check (`TD-112`) | Switch `Settings → Panels → Switch Studio / World Layout` and back if desired, then record your decision in §7 (`DEC-WORLD`) on whether `WorldShell.Style.WORLD` may now be retired. | Switching works without losing scene state; `WORLD` remains intact until owner explicitly approves retirement. | `WorkspaceLayoutPersistenceTest`, `WorkspacePersistenceIntegrationTest` | **PASS:** Owner decision recorded (Retire or Keep). **FAIL:** Layout switch crashes or corrupts scene. |

### 3.2 Supporting Open Checks Contributing to V09 Sign-Off

| ID | Entry Point & Sample / Project | Exact Owner Action | Expected Visual & Functional Result | Supporting Evidence | PASS / FAIL / BLOCKED Criteria |
|---|---|---|---|---|---|
| **`A09-M01`** | Desktop Editor | Select a 3D mesh → `Customize → Edit 3D Model` → edit a vertex/face → click window Close (`×`) without saving. Click **Cancel**, then click `×` again and click **OK**. | **"Unsaved Mesh Edits"** prompt appears; **Cancel** keeps editor open with edits intact; **OK** closes cleanly. | `CloseWithUnsavedMeshEditsTest` | **PASS:** Both Cancel and OK behave as specified. **FAIL:** Closes silently or loses prompt. |
| **`V10-003-M`** | Desktop Editor | (1) Drag `SplitPane` dividers, close & relaunch; (2) switch Studio ↔ World layouts; (3) run `Settings → Panels → Reset Workspace Layout...` (test Cancel, then Confirm). | Dividers restore on restart; Studio & World persist independently; Cancel changes nothing; Confirm resets only the active layout to first-run defaults (`>= 59.4%` viewport share with drawers closed). | `reports/v10-003-workspace-persistence.md`, `WorkspaceLayoutPersistenceTest` 9/9 | **PASS:** All 3 persistence behaviors confirmed. **FAIL:** Dividers lost, layouts bleed together, or reset fails. |
| **`V10-OBS-001`** | Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Press **Play** in Web Studio and inspect the map-size readout in the status bar. | Status bar displays **`64 × 64`** during Play rather than sticking on `"No ground"`. | `v08StudioShell.test.ts` (2026-12-08 fix) | **PASS:** Reads `64 × 64` during Play. **FAIL:** Reads `"No ground"`. |
| **`CART-PICKER-M`** | Desktop Editor (scratch project) | Open **Characters** and **Buildings** drawers (`LevelPalette`). Verify recovered thumbnails (`371/372`; `Spawn Point` is the sole text-only exception), search & group filters, and **Not supported** group (`CART-003` & Bestiary). Double-click a character (`Knight`) and a building (`Medieval Windmill`) to open **Preview**, play animation clips, click **Place**, place multiple independent instances, rotate with `[`/`]`, transform, save, and reopen. | Thumbnails load cleanly; badges (`3D · animated`, `3D · static`, `Not supported`) and licences display accurately; Preview orbits/plays clips; placed instances copy prefab/assets/licences once, stay independent, and survive save/reopen with 0 errors. | [`docs/cartoon-asset-recovery-final-acceptance-report.md`](../cartoon-asset-recovery-final-acceptance-report.md), `CartoonPaletteSelectionTest` 2/2, `ObjectPaletteTest` 12/12 | **PASS:** Full browse/preview/place/save/reopen flow works cleanly. **FAIL:** Missing thumbnails (other than `Spawn Point`), crash on preview/place, or broken reopen. |
| **`CART-003-M`** *(Optional spot-check)* | Desktop Editor (Characters drawer) | Open **Not supported** in the Characters drawer and confirm the 26 Gobkit 7-morph-target human packs are clearly flagged with the `CART-003` reason and cannot be armed/placed. | Clear diagnostic shown; zero crashes or silent corruption. *(Already verified automatically on all 208 affected models + 60-frame live GPU smoke test of `OfficeLady.glb`.)* | `MorphTargetCompatibilityTest` 4/4; 60-frame `OfficeLady.glb` GPU smoke test | **PASS:** Flagged cleanly; zero crashes. **FAIL:** Any crash or silent corruption. |
| **`PRE5-W1`–`W8` & `PRE5-D1`** | Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Walk the web polish checks in [`reports/v09-v10-human-acceptance.md`](reports/v09-v10-human-acceptance.md) §5B: undo-to-saved (`PRE5-W1`), `WEB-001` status notice (`PRE5-W2`), sun glow/disc (`PRE5-W3`/`W4`), water ripples & Fresnel sky reflection (`PRE5-W5`/`W7`), waterfall spray & curtain foam (`PRE5-W6`/`W8`). Do **not** save over the shipped sample. | Each visual/status enhancement appears cleanly in real Chrome WebGL with 0 console errors. | `evidence/pre-acceptance-2026-12-08/`, Vitest `v08SunDisc`, `v08WaterRipples`, `v08WaterReflection`, `v08WaterfallSpray`, `v08WaterfallCurtain` | **PASS:** Visuals & status bar match §5B. **FAIL:** Visual glitch, missing notice, or WebGL error. |

### 3.3 Five Upgraded Cartoon Samples — Interactive Gameplay Checks (`CART-SAMPLES-M1`–`M5`)

*Launch each sample in Desktop Game Runtime (`.\gradlew.bat :engine-desktop:run --args="--scene samples/<file>.json"`) or open in Desktop Editor and press **Play** (▶). Automated 90-frame GPU smoke tests passed with 0 errors, but interactive play remains `NOT TESTED`.*

| ID | Sample & Launch Command | Exact Owner Action | Expected Visual, Functional & Stability Result | Supporting Evidence | PASS / FAIL / BLOCKED Criteria |
|---|---|---|---|---|---|
| **`CART-SAMPLES-M1`** | `action-rpg-valley-3d.json` (`--scene samples/action-rpg-valley-3d.json`) | Move (`WASD`/arrows), hold `Shift` to walk, jump (`Space`), attack (`F`), orbit camera (`Q`/`E`), inspect the 4 Medieval buildings (`House A`, `Tavern`, `Tower A`, `Windmill`) and wildlife, and reach the Gold Chest goal. | KayKit Knight transitions across Idle/Walk/Run/Jump/Fall/Attack; all 4 Medieval buildings & trees/animals sit grounded on valley slopes; objective & help text visible; goal completes; 0 runtime errors. | `evidence/cartoon-assets/after-action-rpg-valley-3d-2026-12-14.png`, `CartoonSampleUpgradeTest`, `ActionRpgValleyProfileOnJoltTest`, `CharacterAnimationSamplesTest` | **PASS:** Playable start-to-goal with grounded buildings & smooth animations. **FAIL:** Stuck animations, floating buildings, broken goal, or crash. |
| **`CART-SAMPLES-M2`** | `action-rpg-iso-25d.json` (`--scene samples/action-rpg-iso-25d.json`) | Move (`WASD`/arrows, `Shift` walk), jump (`Space`), attack (`F`), explore the dungeon courtyard & CC-BY-3.0 Warrior statue, and reach the goal. | Isometric framing clear; KayKit Barbarian animates smoothly; dungeon walls, props, Orc guards, and trees grounded; CC-BY-3.0 credit readable without overlapping objective; 0 errors. | `evidence/cartoon-assets/after-action-rpg-iso-25d-2026-12-14.png`, `CartoonSampleUpgradeTest`, `AssetCreditsTest`, `CharacterAnimationSamplesTest` | **PASS:** Clean isometric visuals, animations, credits & goal. **FAIL:** Overlapping UI, stuck animations, or crash. |
| **`CART-SAMPLES-M3`** | `third-person-yard-3d.json` (`--scene samples/third-person-yard-3d.json`) | Move (`WASD`/arrows, `Shift` walk), jump (`Space`), shoot/attack (`F`), turn camera (`Q`/`E`), navigate around crates/targets, and reach the goal. | Chase camera framed behind KayKit Ranger (`attack: Shoot` plays cleanly); Prototype Bits walls, `Wall_Target` panels, crates, and barrels aligned cleanly; goal completes; 0 errors. | `evidence/cartoon-assets/after-third-person-yard-3d-2026-12-14.png`, `CartoonSampleUpgradeTest`, `CharacterAnimationSamplesTest` | **PASS:** Smooth chase camera, Shoot animation & goal. **FAIL:** Broken camera/animation or crash. |
| **`CART-SAMPLES-M4`** | `platformer-profile-3d.json` (`--scene samples/platformer-profile-3d.json`) | Run (`WASD`/arrows, `Shift` walk), jump (`Space`) across the colored Platformer Pack stepping stones to the green Goal Flag & Finish Sign arch; optionally test falling off to verify Death animation + respawn. | KayKit Rogue animates cleanly across Idle/Walk/Run/Jump/Fall/Land/Death; stepping stones have solid Jolt collision; reaching flag triggers victory; 0 errors. | `evidence/cartoon-assets/after-platformer-profile-3d-2026-12-14.png`, `CartoonSampleUpgradeTest`, `PlatformerChaseProfileOnJoltTest`, `CharacterAnimationSamplesTest` | **PASS:** Responsive platforming, collision, animations & victory. **FAIL:** Broken jumps/collision, missing Death/respawn, or crash. |
| **`CART-SAMPLES-M5`** | `first-person-range-3d.json` (`--scene samples/first-person-range-3d.json`) | Look around, move (`WASD`), aim crosshair at the 3 Dungeon crates on the shelf (`Crate Left`/`Middle`/`Right`), fire (`Ctrl`/left click) to knock crates off the shelf, and inspect the Prototype Bits walls, CC-BY-3.0 service bay, Thin Zombie observer, and City Builder skyline. | First-person crosshair & physics firing knock shelf crates off cleanly (`RigidBody3DComponent` preserved); range props, service bay, Thin Zombie, and City skyline render cleanly; both credit lines readable; 0 errors. | `evidence/cartoon-assets/after-first-person-range-3d-2026-12-14.png`, `CartoonSampleUpgradeTest`, `FirstPersonRangeProfileOnJoltTest`, `AssetCreditsTest` | **PASS:** Crates knock off cleanly, visuals & credits intact. **FAIL:** Non-physical crates, missing props/credits, or crash. |

---

## 4. A15 — Ordered Cross-Platform Owner Walkthrough

**Source specifications:** [`reports/a15-v09-acceptance-walkthrough.md`](reports/a15-v09-acceptance-walkthrough.md) and [`reports/alpha-a15-cross-platform-journey.md`](reports/alpha-a15-cross-platform-journey.md).
**Scratch project:** `$W\project` (copied from `fixtures/contract-v1/interop/vj3-valley-desktop` per §2). Save manual captures in `docs/consolidated-urgameforge/evidence/a15/manual/`.

*Automated A15 contract criteria already verified headlessly (`AUTO-1`–`AUTO-6`): deterministic `vj1`–`vj4` round trip (`ValleyJourneyInteropTest` 2/2, `valleyJourney.test.ts` 2/2), lossless unknown-data/asset-hash preservation, offline desktop store (`LocalProjectStore`), explicit `Conflict` detection (no last-write-wins), incompatible contract/scenario version handling, missing-asset hash reporting, interrupted-save journal recovery, and reverse file-level round trip (`r1`–`r3`). Cloud upload cancellation & large-asset limits remain explicitly deferred to `A16`/`A21`.*

### 4.1 Desktop Editor Journey (Steps `A15-1`–`A15-6`, `A15-9`, `A15-10`)

**Launch command:**
```powershell
.\gradlew.bat :editor-desktop:run --args="--project $W\project"
```
*(After the `O2` fix, `--project` opens `scenes/reference-valley.json` automatically; passing `--scene scenes/reference-valley.json` also works.)*

| Step | Platform & Entry Point | Exact Owner Action | Expected Result | Evidence to Capture | PASS / FAIL / BLOCKED Criteria |
|---|---|---|---|---|---|
| **A15-1** | Desktop Editor (`--project $W\project`) | Launch and wait for the valley to finish loading. Inspect title bar, status bar, Console, and viewport. | Title shows `reference-valley.json`; status bar shows `"Loaded scene from: reference-valley.json"` and `"64 × 64 · Saved"`; 0 red Console errors; no read-only or unsupported-capability notice; valley, village, lake, and waterfall visible. | `m1-open.png` (compare with `evidence/a15/vj3-desktop-editor-1280x720.png`) | **PASS:** Clean open with 0 errors. **FAIL:** Error dialog, read-only banner, missing terrain/buildings, or black ground. |
| **A15-2** | Desktop Editor (`$W\project`) | Inspect the meadow at the left front of the valley (`x = -1760, z = 1760`) where `"Scouts Lookout"` stands. | Gentle mound raised `+20` units (`272.2 → 292.2`); **base of the lookout box sits flush on the terrain** (centre `352.2 = 292.2 + 60`). | `m2-meadow.png` | **PASS:** Box rests flush on raised mound. **FAIL:** Box floats ~20 units above ground, sinks into ground, or spikes/holes appear. |
| **A15-3** | Desktop Editor (`$W\project`) | Select **`Scouts Lookout`** in `Layers` → inspect `Properties` → open `World Settings → Players`. | Position `-1760.0 / 352.2 / 1760.0`; `MeshPrimitive` `BOX` `80 × 120 × 80`, orange (`0.90 / 0.50 / 0.13`); **Owner** = **`Mountain Scouts`**; `Players` lists `Valley Keepers` and `Mountain Scouts`. | `m3-lookout-owner.png` | **PASS:** Position, size, color, Owner, and Players all match. **FAIL:** Wrong Owner (`Unowned` / `Unknown`), wrong transform, or missing player. |
| **A15-4** | Desktop Editor (`$W\project`) | Open `World Settings → Rules` → inspect **`Valley Welcome`** and **`Discover Waterfall Overlook`**. | `Valley Welcome` message is `"Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook."` for `5 s`; 0 rule problems; `Discover Waterfall Overlook` unchanged. | `m4-welcome-rule.png` | **PASS:** Exact web-edited text and 0 rule problems. **FAIL:** Old sample text, truncated text, or rule errors. |
| **A15-5** | Desktop Editor (`$W\project`) | Select **`Main Valley Cottage Back Wall`** → press `F` to frame → inspect `Model` field and geometry. | `Model` = `models/edited/Cottage wall carved.gltf`; one face visibly extruded by `0.2` model units (ledge/bulge), textured cleanly with no holes or black faces. | `m5-carved-wall.png` | **PASS:** Carved model path & visible bulge intact. **FAIL:** Still `wall.glb`, placeholder/error, or torn/untextured faces. |
| **A15-6** | Desktop Editor (`$W\project`) | Select **`Village Outbuilding Back Wall`** → press `F` to frame → inspect `Model` field and geometry. | `Model` = `thirdparty/kenney/building-kit/Models/GLB format/wall.glb`; flat original Kenney wall (original source asset was not overwritten). | `m6-outbuilding-wall.png` | **PASS:** Original `wall.glb` path & flat geometry intact. **FAIL:** Points to carved model or shows bulge. |
| **A15-9** | Desktop Editor (`$W\project`) *(overlaps `V09-M08`)* | Press **Play** (▶). | Game starts in the valley; Hero spawns at Player Spawn with 0 errors. | `m9-play.png` | **PASS:** Play starts cleanly. **FAIL:** Crash, black view, or missing Hero. |
| **A15-10** | Desktop Editor (`$W\project`) *(overlaps `V09-M08`)* | Wait ~1 s, walk Hero to **Waterfall Overlook**, then press **Stop**. Close editor **without saving**. | Web-edited welcome message appears at ~0.5 s for 5 s; `[ ] Reach the Waterfall Overlook` becomes `[x]` with **Victory**; **Stop** restores scene unchanged (`Saved`). | `m10-victory.png` (compare with `evidence/a15/vj3-desktop-runtime-1280x720.png`) | **PASS:** Welcome + objective + victory + clean Stop. **FAIL:** Old/missing message, no victory, or dirty scene after Stop. |

### 4.2 Web Studio Journey (Steps `A15-7`, `A15-8a`, `A15-8b`, `A15-9w`, `A15-10w`) — **`D-W1` Open Blocker**

> **Blocking Discrepancy `D-W1` (High for A15 Acceptance):** Web Studio has **no "Open Project Folder"** UI, never reads `project-manifest.json`, and serves terrains/models from its bundled `engine-babylon/public/` directory rather than the chosen project folder. Contract adapters (`parseManifest`, `verifyAssets`, `nextManifest`) are verified in Node (`valleyJourney.test.ts`), not integrated into browser UI (tracked for Phase 2 `WEB-003`). **Do not press Save in Web Studio** during these steps.

**Launch command:** `cd engine-babylon; npm run dev` → open `http://localhost:5173/editor.html` in Chrome.

| Step | Platform & Entry Point | Exact Owner Action | Expected Result (With Current Code) | Evidence to Capture | PASS / FAIL / BLOCKED Criteria |
|---|---|---|---|---|---|
| **A15-7** | Web Studio (`editor.html`) | Click `Open…` → choose `$W\project\scenes\reference-valley.json`. | Scene JSON opens, but terrain/models load from bundled `public/` assets and no `project-manifest.json` is verified. | `m7-web-open.png` | **BLOCKED (`D-W1`)** for "open the project folder"; record any unexpected error beyond `D-W1`. |
| **A15-8a** | Web Studio (`editor.html`) | Select **`Scouts Lookout`**; open `Players` and `Rules`. | Lookout at `(-1760, 352.2, 1760)`, Owner = `Mountain Scouts`, `Valley Welcome` message matches Step `A15-4` (all stored inside the scene JSON). | `m8-web-scenario.png` | **PASS:** All three match Step `A15-3`/`A15-4`. **FAIL:** Any mismatch or missing scenario data. |
| **A15-8b** | Web Studio (`editor.html`) | Inspect the meadow beneath `Scouts Lookout` and `Main Valley Cottage Back Wall`. | **Expected `D-W1` consequence:** meadow is not raised (box floats ~20 units) and carved wall is missing/placeholder because browser loads bundled terrain and lacks `models/edited/`. | `m8-web-terrain-wall.png` | **BLOCKED (`D-W1` consequence)** — record as `D-W1` unless an unrelated failure occurs. |
| **A15-9w** | Web Studio (`editor.html`) | Press **Play** in Web Studio. | Valley enters Play (`"Playing. Click the view and use the game's keys."`). | `m9-web-play.png` | **PASS:** Play starts without error. **FAIL:** Black view or console/runtime error. |
| **A15-10w** | Web Studio (`editor.html`) | Wait ~1 s, then walk Hero to **Waterfall Overlook**. | Web-edited welcome message appears; reaching overlook completes objective and triggers **Victory**. | `m10-web-victory.png` | **PASS:** Welcome + objective + victory work in Chrome. **FAIL:** Old message, no completion, or crash. |

---

## 5. Evidence & Test Status Matrix (Verified Baseline)

| Area | Status | Verified Result & Reference |
|---|---|---|
| **`CART-003` (Gobkit morph-target crashes)** | **PASS** | `MorphTargetCompatibilityTest` **4/4** (all 208 Gobkit human models + valid `bow_withString.gltf` + synthetic/malformed/reload/stability); 60-frame live GPU smoke test of `OfficeLady.glb` (0 crashes, exact diagnostic). Ref: [`docs/cartoon-asset-recovery-final-acceptance-report.md`](../cartoon-asset-recovery-final-acceptance-report.md) §6. |
| **Thumbnail recovery (233 missing)** | **PASS WITH KNOWN LIMITATIONS** | **232 / 233** recovered (**371 / 372** prefabs have real thumbnails); **`Spawn Point.prefab`** remains the 1 documented non-drawable marker exception; `Player.prefab` unmodified. Ref: [`docs/cartoon-asset-recovery-final-acceptance-report.md`](../cartoon-asset-recovery-final-acceptance-report.md) §2–3. |
| **Original asset integrity** | **PASS** | `python tools/record_original_assets.py --check` exit `0` (`525` originals in `assets/licenses/originals.json`); zero unintended edits/deletions in `assets/cartoon-style/`, `assets/thirdparty/`, or `.prefab` files. Ref: [`docs/cartoon-asset-recovery-final-acceptance-report.md`](../cartoon-asset-recovery-final-acceptance-report.md) §4. |
| **Five upgraded cartoon samples** | **PASS WITH KNOWN LIMITATIONS** | `action-rpg-valley-3d`, `action-rpg-iso-25d`, `third-person-yard-3d`, `platformer-profile-3d`, `first-person-range-3d` all pass deterministic regeneration, automated Jolt/upgrade/credit tests, and 90-frame live GPU smoke tests (0 errors, visually inspected in `evidence/cartoon-assets/after-*-2026-12-14.png`). **Interactive gameplay and editor picker walkthrough remain `NOT TESTED`.** |
| **Java test suites** | **PASS** | 2026-12-14 targeted suites: `engine-render` **277/0**, `editor-core` **763** (`TemplateProjectTest` rerun **6/0**, 1 expected Windows POSIX skip), `editor-terrain` **102/0**, `engine-desktop` **187/0**, `editor-desktop` **310** (3 refreshed audit tables verified **24/0** in normal mode); remaining 19 Gradle modules unchanged / `NOT TESTED` in that session. Earlier full 24-module baseline (2026-12-08): **2,824** tests (**2,823** passed, **0** failures, **0** errors, **1** expected Windows POSIX skip). |
| **Web tests (`engine-babylon`)** | **PASS WITH KNOWN LIMITATIONS** | `tsc --noEmit`: **0 errors**. Vitest: **669 / 672** pass on idle CPU; **3 verified pre-existing failures** (`paletteEntry.test.ts` 12 vs 7 clips from `TD-121`; `sceneBuilder.test.ts` `CharacterAnimationComponent` unsupported on web; `terrain.test.ts` owner's `Valley.terrain` `waterLevel = 93.14575`); **0 regressions**. Playwright last clean-machine rerun: **7/7** (V10 report §9.4). |
| **Performance (`TD-115`)** | **PASS (Automated) / `NOT TESTED` (Interactive `V09-M12`)** | Controlled AC-power run: Reference Valley **`11.73 ms` mean / `14.68 ms` p95** (`1280×720` default `MEDIUM`), within approved budget `≤ 16.7 ms` / `≤ 20.0 ms`; `perfCompare` exit `0`. Ref: [`reports/a10-desktop-performance-investigation.md`](reports/a10-desktop-performance-investigation.md). |
| **V09 & A15 Owner Acceptance** | **NOT ACCEPTED** | No owner acceptance has yet been granted for V09 or A15. |

---

## 6. Known Limitations & Outstanding Blockers

1. **`D-W1` (High — blocks A15 Web Steps `A15-7` & `A15-8b`):** Web Studio lacks a browser "Open Project Folder" UI and `project-manifest.json` integration; tracked for Phase 2 (`WEB-003`) under `TD-116`.
2. **`O1` (Low):** `WEB_SUPPORTED` in `engine-babylon/src/project/contract.ts` omits `terrain-edit/1`, `atmosphere/1`, and profile capabilities (no current impact because desktop does not emit them; planned to fix alongside `D-W1`).
3. **Interactive Human Verification (`NOT TESTED`):** V09 (`V09-M01`–`M13`), A15 manual steps, `A09-M01`, `V10-003-M`, `V10-OBS-001`, `PRE5-W1`–`W8`/`D1`, cartoon picker walkthrough (`CART-PICKER-M`), and interactive play of all 5 upgraded samples (`CART-SAMPLES-M1`–`M5`) all await human execution.
4. **3 Pre-existing `engine-babylon` Vitest failures:** `paletteEntry.test.ts` (`TD-121` 12 clips), `sceneBuilder.test.ts` (`CharacterAnimationComponent` not implemented on web), and `terrain.test.ts` (owner's `Valley.terrain` `waterLevel`).
5. **Web copies of cartoon samples stale (Known Issue #23):** `engine-babylon/public/samples/` copies of the cartoon-upgraded samples predate `CART-001`/`TD-121` and web runtime does not yet play `CharacterAnimationComponent`.
6. **`Spawn Point.prefab` thumbnail exception:** Marker-only prefab with no drawable geometry (`1 / 372`).
7. **`CART-003` 208 Gobkit human models:** Safely refused at load/preview time with diagnostics rather than rendered (exceeds `gdx-gltf` 8 morph-target / OpenGL 16 vertex-attribute limits).
8. **Deferred cloud & post-alpha governance items:** Cancelled uploads and large-asset limits require `A16` / `A21`; planar water reflections deferred post-A15; TeaVM (`GATE-001`), `A08` audio (`GATE-003`), UVSG v3 (`VS-D1`–`VS-D5`), and external UrConnex API (`GATE-004`) remain open governance gates.

---

## 7. Owner Decision Register

| Decision ID | Topic | Options / Context | Owner Decision *(Blank — For Owner)* |
|---|---|---|---|
| **DEC-V09** | **V09 Acceptance** | Accept V09 after completing `V09-M01`–`V09-M13`, or record required fixes before sign-off. | |
| **DEC-A15** | **A15 Acceptance & `D-W1` Handling** | **(a)** Accept A15 conditionally (contract verified on both clients' code; desktop journey owner-validated; `D-W1` tracked as Phase 2 `WEB-003`); **(b)** Keep A15 open until `WEB-003` lands; **(c)** Update A11/A12 roadmap wording to reflect web adapters are Implemented, not UI-integrated. | |
| **DEC-WORLD** | **`WORLD` Fallback Retirement (`V09-M13` / `TD-112`)** | Retire `WorldShell.Style.WORLD` or keep it selectable. | |
| **DEC-WALK** | **`InputAction.WALK` (`Shift` key, `TD-121`)** | Confirm `Shift` as the walk modifier key for animated character samples. | |
| **DEC-WEB-TESTS** | **3 Pre-existing `engine-babylon` Vitest Failures** | Approve updating `paletteEntry.test.ts` (12 clips) / `terrain.test.ts` (`Valley.terrain` `waterLevel`) now, or defer until `WEB-003` (`CharacterAnimationComponent` web support). | |
| **DEC-NEXT** | **Next Engineering Milestone (`TD-116`)** | Explicitly authorise starting `PROD-003` (Desktop `ProjectStore` seam + manifest rules) and/or `WEB-003` (Web `ProjectSource` + browser `TD-106` open/save closing `D-W1`) after acceptance. | |
| **DEC-GIT** | **Git Commit / Branch Operations** | Working tree at actual `HEAD` `aa37a5b` (parent `460ada3`) has uncommitted work; commit/push remains prohibited until explicitly authorised. | |

---

## 8. Final Acceptance Record (For Owner Completion)

*Mark each item `PASS`, `FAIL`, `BLOCKED`, or `NOT TESTED` with notes.*

### 8.1 V09 & Supporting Checks Sign-Off Table

| ID | Result (`PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Owner Notes / Capture |
|---|---|---|
| `V09-M01` | | |
| `V09-M02` | | |
| `V09-M03` | | |
| `V09-M04` | | |
| `V09-M05` | | |
| `V09-M06` | | |
| `V09-M07` | | |
| `V09-M08` | | |
| `V09-M09` | | |
| `V09-M10` | | |
| `V09-M11` | | |
| `V09-M12` | | |
| `V09-M13` | | |
| `A09-M01` | | |
| `V10-003-M` | | |
| `V10-OBS-001` | | |
| `CART-PICKER-M` | | |
| `CART-003-M` | | |
| `PRE5-W1`–`W8` / `PRE5-D1` | | |
| `CART-SAMPLES-M1` (`action-rpg-valley-3d`) | | |
| `CART-SAMPLES-M2` (`action-rpg-iso-25d`) | | |
| `CART-SAMPLES-M3` (`third-person-yard-3d`) | | |
| `CART-SAMPLES-M4` (`platformer-profile-3d`) | | |
| `CART-SAMPLES-M5` (`first-person-range-3d`) | | |

### 8.2 A15 Sign-Off Table

| Step | Result (`PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Owner Notes / Capture |
|---|---|---|
| `A15-1` (Desktop open) | | |
| `A15-2` (Raised meadow) | | |
| `A15-3` (Lookout & Owner) | | |
| `A15-4` (Welcome rule) | | |
| `A15-5` (Carved cottage wall) | | |
| `A15-6` (Outbuilding wall unchanged) | | |
| `A15-9` (Desktop Play) | | |
| `A15-10` (Desktop victory & Stop) | | |
| `A15-7` (Web open — `D-W1`) | | |
| `A15-8a` (Web lookout/owner/rule) | | |
| `A15-8b` (Web meadow/wall — `D-W1`) | | |
| `A15-9w` (Web Play) | | |
| `A15-10w` (Web victory) | | |

### 8.3 Overall Owner Sign-Off

| Gate | Owner Verdict (`PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Date & Owner Notes |
|---|---|---|
| **V09 — Visual, Functional & Performance Acceptance** | | |
| **A15 — Cross-Platform Journey** | | |
