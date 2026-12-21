# urGameForge — Next Owner Acceptance Session Pack

| Field | Value |
|---|---|
| **Date Prepared** | 2026-12-15 |
| **Repository / Branch** | `gdx-unity` (**urGameForge**) / `phase-12-3d-foundation` |
| **Verified Git HEAD** | `aa37a5b` (`UI advances`, 2026-12-14 08:29:23 +0200; parent `460ada3` `Interrupted`) |
| **Strategic Framework** | `TD-116` Production-First Five-Phase Strategy (Phase 1 Desktop Acceptance & Phase 2 Web Acceptance Preparation) |
| **Acceptance Scope** | `V09`, `A15`, `A09-M01`, `V10-003-M`, `PROD-003` Criterion 7 & 8, `PP-M01`, `UI-MD3`, `TD-118`–`TD-121` |
| **Current Gate Status** | **V09: `NOT STARTED` (Manually Not Verified)** · **A15: `NOT STARTED` (`D-W1` Blocked on Web Folder Open/Save)** · **PROD-003 C7: `NOT STARTED`** |
| **Authoritative Companion Docs** | [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) · [`v09-a15-owner-execution-register.md`](v09-a15-owner-execution-register.md) · [`v09-a15-owner-acceptance-follow-up.md`](v09-a15-owner-acceptance-follow-up.md) · [`reports/prod-003-criterion-7-verification-preflight.md`](reports/prod-003-criterion-7-verification-preflight.md) |

**Status Vocabulary:** `NOT STARTED` · `IN PROGRESS` · `PASS` · `FAIL` · `BLOCKED` · `NOT APPLICABLE`

> **Governance & Honesty Rules:**
> - Automated tests, headless runs, and agent-captured screenshots **never** substitute for human interactive verification.
> - Every manual check below begins as **`NOT STARTED`** (except the three `D-W1`-blocked web items, which begin as **`BLOCKED`**).
> - Never edit committed fixtures (`fixtures/contract-v1/interop/vj1-valley-desktop`, `vj3-valley-desktop`) or shipped samples in place; always use scratch copies in `%TEMP%`.
> - Do not press **Save** in Web Studio during A15 checks (`D-W1`).

---

## 1. Environment Startup Instructions

### 1.1 Machine Prerequisites
- Close heavy background applications and keep **≥ 4 GB free RAM**.
- Connect **AC power** before running interactive performance checks (`V09-M12`).
- Run all Gradle commands from the repository root (`C:\Users\lorean.devries\Documents\playground\gdx-unity`).

### 1.2 Desktop Editor & Game Runtime Commands
- **Desktop Editor (default workspace, entry point `EditorLauncher`, working dir `assets/`):**
  ```powershell
  .\gradlew.bat :editor-desktop:run
  ```
- **Desktop Editor on a specific scratch project (`--project` auto-opens `startScene` per `O2`):**
  ```powershell
  .\gradlew.bat :editor-desktop:run --args="--project <scratch-project-path>"
  ```
- **Desktop Editor on a specific sample scene (e.g., for `TD-118`/`TD-119`/`TD-120`):**
  ```powershell
  .\gradlew.bat :editor-desktop:run --args="--scene samples/action-rpg-valley-3d.json"
  ```
- **Desktop Game Runtime (entry point `DesktopLauncher`, working dir `assets/`):**
  ```powershell
  .\gradlew.bat :engine-desktop:run --args="--scene samples/reference-valley-64-3d.json"
  ```
  *(Expected initial editor state: `urGameForge` `STUDIO` shell, Isometric 3D view, 7-icon left tool rail, green circular Play button, collapsible right `Properties` panel, bottom status bar with `Assets | Layers | Console`, live map size, and `Saved ✓`, 0 red Console errors.)*

### 1.3 Scratch Project Preparation (Run Once Before Batches 2 & 3)
```powershell
# A15 Cross-Platform Valley Scratch Copy (DO NOT edit fixtures\contract-v1\interop\vj3-valley-desktop in place)
$W = "$env:TEMP\a15-walkthrough"
Remove-Item -Recurse -Force $W -ErrorAction SilentlyContinue
Copy-Item -Recurse fixtures\contract-v1\interop\vj3-valley-desktop "$W\project"

# PROD-003 Criterion 7 UI Save Scratch Copy (DO NOT edit fixtures\contract-v1\interop\vj1-valley-desktop in place)
$P1 = "$env:TEMP\prod003-c7-verify\project"
Remove-Item -Recurse -Force "$env:TEMP\prod003-c7-verify" -ErrorAction SilentlyContinue
Copy-Item -Recurse fixtures\contract-v1\interop\vj1-valley-desktop $P1
```
*(Optional for `PROD-003` C7: set `$env:APPDATA = "$env:TEMP\prod003-c7-verify\appdata"` in that PowerShell window to isolate `recent_files.json` and workspace layout from your user settings.)*

### 1.4 Web Studio (`engine-babylon`) Commands
- **Start Vite development server (runs `sync-samples` then `vite` on port `5173`):**
  ```powershell
  Set-Location engine-babylon
  npm run dev
  ```
- **Browser URLs (Google Chrome):**
  - Web Studio default: `http://localhost:5173/editor.html`
  - Reference Valley directly: `http://localhost:5173/editor.html?scene=reference-valley-64-3d.json`
- **Automated Web Verification Commands (Read-Only Reference — Do Not Need Re-Run Unless Spot-Checking):**
  ```powershell
  Set-Location engine-babylon
  npm run typecheck         # tsc --noEmit (0 errors)
  npm test                  # vitest run (see §5 for known pre-existing failures)
  npx playwright test       # 6 E2E specs in engine-babylon/e2e/ (port 5183, headless Chromium WebGL)
  ```

---

## 2. Recommended Walkthrough Execution Order

Follow this 5-batch order to avoid RAM contention, minimize restarts, and keep performance checks clean:

1. **Batch 1 — Desktop Editor Core (`V09-M01`–`M09`, `V09-M13`, `UI-MD3`, `PP-M01`, `CART-PICKER-M`, `CART-003-M`, `TD-118`–`TD-120`, `A09-M01`, `V10-003-M`):** Complete all interactive desktop editor checks on scratch template/sample projects.
2. **Batch 2 — Storage & Manifest UI Save (`PROD-003` Criterion 7):** Run the isolated `$P1` open → edit → UI Save → disk verification → close → reopen check.
3. **Batch 3 — A15 Desktop Journey (`A15-1`–`A15-6`, `A15-9`, `A15-10`):** Launch `--project $W\project`, verify all 6 editor checks + Play victory, capture `m1`–`m6`, `m9`, `m10`, and close **without saving**.
4. **Batch 4 — Desktop Game Runtime (`V09-M12` & `CART-SAMPLES-M1`–`M5` / `TD-121`):** Close Chrome and heavy apps, ensure AC power & ≥ 4 GB free RAM, judge Reference Valley smoothness, then interactively play all 5 upgraded cartoon samples.
5. **Batch 5 — Chrome Web Studio & Windows DPI (`V09-M10`, `V10-OBS-001`, `PRE5-W1`–`W8`, `PP-M01` Web, `A15` Web, `V09-M11` & Decisions):** Run Chrome checks against Vite (`npm run dev`), stop Vite, run 125%/150% Windows DPI check (`V09-M11`), and record decisions in §7.

---

## 3. Desktop Acceptance Checklist

### 3.1 V09 Core Visual, Camera, Terrain, Lighting, Water, Assets, Export & DPI (`V09-M01`–`V09-M13`)

| Acceptance ID | Exact Action to Perform | Expected Result | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `V09-M01` | Launch `.\gradlew.bat :editor-desktop:run` → `Project → New Game` → select **Reference Valley (64x64)** → **Use as Template** into a scratch folder. Compare against `evidence/ui/urGameForge-target-2026-11-27.png`. | `urGameForge` Studio shell opens in Isometric view showing snow peaks, forest, cottages, lake, island, waterfall; 7-icon rail, green circular Play, `64 × 64 · Saved ✓`; 0 Console errors. | | `desktop-editor/v09-m01-valley-studio.png` | **PASS:** Clean Studio layout & valley render matching target. **FAIL:** Missing geometry/terrain, layout break, or Console errors. | `NOT STARTED` |
| `V09-M02` | In scratch Reference Valley: `Terrain → Sculpt` (Raise, Lower, Smooth) on a hill/cliff; `Terrain → Paint` 2 surfaces (e.g., Grass→Dirt, Sand→Gravel) with 2 `Falloff` values; press `Ctrl+Z` / `Ctrl+Y` for each stroke. | Dual terrain-conforming brush ring tracks slopes; triplanar cliff rock appears on steep faces with no chunk seams; falloff feathers edges; 1 undo/redo entry per stroke. | | `desktop-editor/v09-m02-terrain-sculpt-paint.png` *(on fail/note)* | **PASS:** Smooth PBR sculpt/paint, triplanar cliffs, exact undo/redo. **FAIL:** Seams/cracks, stretched cliffs, or broken undo. | `NOT STARTED` |
| `V09-M03` | Open `Assets` drawer → select a model → preview in 3D widget → **Place in Scene**. Drag Move, Rotate, Scale gizmos; toggle `Grid` (`G`) and `Snap` (`X`) independently; press `Home` (Fit World), `F` (Fit Selection), `Delete` + `Ctrl+Z`. | Model grounds cleanly; 3D outline hugs entity; gizmos sit at entity Z; Grid & Snap operate independently (10 u / 15° / 0.1 scale); `Home`/`F` frame cleanly; 1 undo per drag. | | `desktop-editor/v09-m03-gizmos-snap.png` *(on fail/note)* | **PASS:** Accurate placement, independent Grid/Snap, clean gizmo drags & undo. **FAIL:** Offset gizmos, coupled Grid/Snap, or lost undo. | `NOT STARTED` |
| `V09-M04` | In `Properties` / `World Settings`: (1) cycle a Lighting preset & edit a light; (2) change the lake's Water preset & inspect waterfall; (3) toggle a model's `Cast Shadows` / `Recv Shadows`. Collapse `Properties` (`×`) & drawers at `1280×720` and `1920×1080`. | Live viewport updates lighting, water, and shadows without glitches; zero horizontal clipping/scrollbars in Properties; collapsed viewport share `>= 70%`. | | `desktop-editor/v09-m04-properties-layout.png` | **PASS:** Live updates, zero clipping at both sizes, large collapsed viewport. **FAIL:** Clipped controls, horizontal overflow, or shader errors. | `NOT STARTED` |
| `V09-M05` | `World Settings → Players` → add a player → assign Village Outbuilding. `World Settings → Rules` → edit welcome rule message including `:` (e.g., `"Quest: reach the overlook"`). | Compact vertical `Players` and `Rules` panels with zero horizontal clipping (`EDT-005`); Rules shows 0 problems. | | `desktop-editor/v09-m05-players-rules.png` | **PASS:** Ownership & rule edit apply cleanly with 0 problems and no clipping. **FAIL:** Clipped fields or spurious validation errors. | `NOT STARTED` |
| `V09-M06` | Select a cottage wall → `Customize → Edit 3D Model` → extrude/move a face → save edited mesh → click **Back to World**. | Edited wall renders cleanly with textures; shared `wall.glb` on other building unchanged; camera/selection preserved; 0 errors. | | `desktop-editor/v09-m06-customize-wall.png` | **PASS:** Unique edited mesh saved & rendered; original intact. **FAIL:** Corrupted mesh, overwritten original, or lost scene state. | `NOT STARTED` |
| `V09-M07` | Press `Save` (`Ctrl+S`), close editor completely, relaunch and reopen scratch project (`Project → Open` or `--project <path>`). | Status reads `Saved ✓` (with `:` in rule message); every terrain edit, placed asset, lighting/water change, player/ownership, rule message, and carved wall restores identically. | | `desktop-editor/v09-m07-reopen-verified.png` | **PASS:** 100% persistence across restart with 0 errors. **FAIL:** Missing edits, save error, or corrupted scene/terrain. | `NOT STARTED` |
| `V09-M08` | Press **Play** (▶), wait ~1 s for edited welcome message, walk/jump Hero to **Waterfall Overlook**, verify victory, press **Stop**. | Edited welcome appears at ~0.5 s; smooth Jolt collision; objective marks `[x]` + Victory; **Stop** restores scene unchanged (`Saved ✓`). | | `interactive-gameplay/v09-m08-play-victory.png` | **PASS:** Playable start-to-victory + clean Stop restore. **FAIL:** Missing message, broken collision/victory, or dirty scene after Stop. | `NOT STARTED` |
| `V09-M09` | Run **Export Game (Windows)** to a scratch folder, then launch the exported executable. | Export succeeds with all assets, terrains, and licences; exported `.exe` launches and plays cleanly with 0 crashes. | | `desktop-editor/v09-m09-windows-export.png` | **PASS:** Export builds & launches cleanly. **FAIL:** Export error, missing assets, or crash on launch. | `NOT STARTED` |
| `V09-M11` | Switch Windows Display Scaling to **125%**, open Reference Valley and inspect header, rail, Properties, dialogs; repeat at **150%**. | Text legible, controls clickable, dialogs fit on screen, no critical chrome unreachable at either scale. | | `windows-dpi-125/v09-m11-dpi-125.png` & `windows-dpi-150/v09-m11-dpi-150.png` | **PASS:** Usable at both 125% and 150%. **FAIL:** Unusable clipping, off-screen dialogs, or broken hit-testing. | `NOT STARTED` |
| `V09-M12` | Close Chrome/heavy apps, stay on AC power (≥ 4 GB free RAM). Run `.\gradlew.bat :engine-desktop:run --args="--scene samples/reference-valley-64-3d.json"`. Walk/orbit at `1280×720` default `MEDIUM`. | Smooth interactive play (60 FPS target / ≥ 30 FPS min), consistent with `TD-115` (`11.73 ms` mean / `14.68 ms` p95 vs `≤ 16.7 / 20.0 ms` budget). | | `interactive-gameplay/v09-m12-perf-notes.txt` | **PASS:** Smooth interactive play without persistent stutter. **FAIL:** Sub-30 FPS lag or severe hitching. | `NOT STARTED` |
| `V09-M13` | `Settings → Panels → Switch Studio / World Layout` and back; record retirement choice in §7 (`DEC-WORLD`). | Switches cleanly without losing scene state; `WORLD` remains intact until owner approves retirement. | | `decision-register/v09-m13-world-layout.txt` | **PASS:** Clean layout switch & decision recorded. **FAIL:** Crash or corrupted scene state. | `NOT STARTED` |

### 3.2 Close Dialog, Workspace Persistence, Editor UI (`UI-MD3`), Prefab Placement (`PP-M01`) & Cartoon Picker

| Acceptance ID | Exact Action to Perform | Expected Result | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `A09-M01` | Select a 3D mesh → `Customize → Edit 3D Model` → edit vertex/face → click window Close (`×`) without saving → click **Cancel** → click `×` again → click **OK**. | **"Unsaved Mesh Edits"** prompt appears; **Cancel** keeps editor open with edits intact; **OK** closes cleanly. | | `desktop-editor/a09-m01-unsaved-mesh-prompt.png` | **PASS:** Both Cancel and OK behave as specified. **FAIL:** Closes silently or loses prompt. | `NOT STARTED` |
| `V10-003-M` | (1) Drag `SplitPane` dividers, close & relaunch; (2) switch Studio ↔ World layouts; (3) `Settings → Panels → Reset Workspace Layout...` (test **Cancel**, then **Confirm**). | Dividers persist across restart; Studio & World stay independent; Cancel changes nothing; Confirm resets only active layout to first-run defaults (`>= 59.4%` viewport). | | `desktop-editor/v10-003-m-workspace-reset.png` | **PASS:** All 3 persistence behaviors confirmed. **FAIL:** Dividers lost, layouts bleed together, or reset fails. | `NOT STARTED` |
| `UI-MD3-M` | Inspect MD3 modernization across desktop editor: Outline eye icons & tonal selection; shared `PanelHeader` on Outline/Properties/Console + Console filter chips; Inspector switches, foldable Transform/components, whole labels (`Rotation`, `Cast Shadows`); Asset Browser reflowing grid cards, columned list rows (no horizontal scroll), drag-from-card; header & right-click menu hover highlight + Escape/click-outside close. | Tonal surfaces, crisp hover states on menus, momentary header icons (do not stay lit after click), whole inspector labels, clean card/list reflow, and working drag-from-card with 0 errors. | | `desktop-editor/ui-md3-check.png` *(on fail/note)* | **PASS:** All 5 UI-MD3 phases render and respond cleanly. **FAIL:** Invisible menu hover, stuck header icons, truncated labels, or broken drag. | `NOT STARTED` |
| `PP-M01-D` | On a scratch project without `prefabs/buildings`: (1) open **Buildings** ("Built-in library" note), place CC0 House, save/reopen; (2) open **Characters**, place Player, try a 2nd Player (refused); (3) arm a building, press `]` twice (30° turn), click to place; (4) try placing a 2nd copy overlapping the 1st (red ring + refused), then beside it (places); (5) press `Esc` (disarms); (6) verify Wooden Fence / Fence Gate / Chain-link Fence thumbnails & copy-on-place; (7) place `Thin Zombie (model)`, add `NPC Behaviour` (`Chase player`, range 800) + trigger `Box Collider 3D` + Defeat rule, press Play: chases player, retreats when far, touching triggers Defeat. | All 10 desktop checks from `reports/pp-prefab-placement.md` §7 (items 1–6, 8–10) behave as specified with 0 errors. | | `desktop-editor/pp-m01-prefab-npc.png` | **PASS:** Library fallback, rotation, overlap guard, Esc disarm, and NPC Chase/Defeat all work. **FAIL:** Overlap allowed, missing copy-on-place, or broken NPC Play. | `NOT STARTED` |
| `CART-PICKER-M` | In scratch project, open **Characters** (230) and **Buildings** (109) drawers. Verify thumbnails (`371/372`; `Spawn Point` text-only exception), search & group filters, double-click `Knight` & `Medieval Windmill` for **Preview** (orbit + play clips), click **Place**, place multiple independent instances, rotate `[`/`]`, save & reopen. | Thumbnails load cleanly; badges (`3D · animated`, `3D · static`, `Not supported`) and licences accurate; Preview orbits/plays clips; instances survive save/reopen. | | `desktop-editor/cart-picker-m-drawers-preview.png` | **PASS:** Browse, preview, place, save/reopen work cleanly. **FAIL:** Missing thumbnails (other than `Spawn Point`), preview crash, or broken reopen. | `NOT STARTED` |
| `CART-003-M` | *(Optional spot-check)* In Characters drawer, open **Not supported** group and inspect the 26 Gobkit 7-morph-target human packs. | Clearly flagged with `CART-003` reason; cannot be armed/placed; 0 crashes. | | `desktop-editor/cart-003-m-not-supported.png` *(optional)* | **PASS:** Flagged cleanly; 0 crashes. **FAIL:** Crash or silent corruption. | `NOT STARTED` |

### 3.3 Genre Switching, Conversion & Play As (`TD-118`, `TD-119`, `TD-120`)

| Acceptance ID | Exact Action to Perform | Expected Result | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `TD118-M` | Open `samples/action-rpg-valley-3d.json` (`.\gradlew.bat :editor-desktop:run --args="--scene samples/action-rpg-valley-3d.json"`). Press **Play** (Action RPG 3D). During Play, in `World Settings → General → Test As`, switch to **Platformer / Side-scroller · 2D**; run (`A`/`D`), jump (`Space`) on 3D world colliders; switch back to scene genre; press **Stop**. | Play restarts into orthographic side-view (3 m cut in front of play plane); status shows `"Testing: Platformer / Side-scroller · 2D side view"`; editor view & scene `gameGenre`/`gameMode` stay unchanged; switching back restores third-person; Stop leaves authored scene intact. | | `desktop-editor/td118-play-as.png` | **PASS:** Clean mid-Play switch, playable side-view, zero authored-scene mutation. **FAIL:** Doubled rigs/cameras, broken physics, or mutated scene. | `NOT STARTED` |
| `TD119-120-M` | With `samples/action-rpg-valley-3d.json` open (clean), change `World Settings → General → Game Genre` drop-down to **Platformer / Side-scroller** (or use `Project → Convert to 2D Platformer…`). Press **Play** (run `A`/`D`, jump `Space` on Box2D tiles/platforms, check parallax). Then switch Game Genre back to **Action RPG** (or `Project → Open Original Scene`) and Play. | Opens native 2D Platformer in `converted/` (reusing existing conversion if up to date) with pixel-art baked sprites, auto-tiled ground, Box2D physics, and parallax; switching back to Action RPG opens the unchanged 3D original cleanly. | | `desktop-editor/td119-120-genre-convert.png` | **PASS:** Native 2D conversion plays cleanly and returns to unchanged 3D original. **FAIL:** Overwrites original, broken 2D physics, or missing sprites. | `NOT STARTED` |

### 3.4 Cartoon Character Animation (`TD-121`) & Five Upgraded Samples (`CART-SAMPLES-M1`–`M5`)

| Acceptance ID | Exact Action to Perform | Expected Result | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `CART-SAMPLES-M1` | Run `.\gradlew.bat :engine-desktop:run --args="--scene samples/action-rpg-valley-3d.json"`. Move (`WASD`/arrows), hold `Shift` to walk, `Space` jump, `F` attack, `Q`/`E` orbit; inspect 4 Medieval buildings & wildlife; reach Gold Chest goal. | KayKit Knight blends Idle/Walk/Run/Jump/Fall/Attack (`Shift` walk works); 4 Medieval buildings & scenery grounded; goal completes; 0 errors. | | `cart-samples-m1/play-valley-3d.png` | **PASS:** Playable start-to-goal with grounded buildings & smooth animations. **FAIL:** Stuck clips, floating buildings, or crash. | `NOT STARTED` |
| `CART-SAMPLES-M2` | Run `.\gradlew.bat :engine-desktop:run --args="--scene samples/action-rpg-iso-25d.json"`. Move (`WASD`, `Shift` walk), `Space` jump, `F` attack; inspect dungeon courtyard, Orc guards & CC-BY-3.0 statue; reach goal. | Isometric framing clear; KayKit Barbarian animates smoothly; CC-BY-3.0 credit top-right does not overlap objective; goal completes; 0 errors. | | `cart-samples-m2/play-iso-25d.png` | **PASS:** Clean visuals, animations, non-overlapping credit & goal. **FAIL:** UI overlap, stuck animations, or crash. | `NOT STARTED` |
| `CART-SAMPLES-M3` | Run `.\gradlew.bat :engine-desktop:run --args="--scene samples/third-person-yard-3d.json"`. Move (`WASD`, `Shift` walk), `Space` jump, `F` shoot/attack, `Q`/`E` turn camera; navigate yard props; reach goal. | Third-person chase camera behind KayKit Ranger (`F` plays `Shoot` clip); Prototype Bits walls, `Wall_Target`, crates/barrels aligned; goal completes; 0 errors. | | `cart-samples-m3/play-yard-3d.png` | **PASS:** Smooth camera, Shoot clip & goal completion. **FAIL:** Broken camera/animation or crash. | `NOT STARTED` |
| `CART-SAMPLES-M4` | Run `.\gradlew.bat :engine-desktop:run --args="--scene samples/platformer-profile-3d.json"`. Run (`WASD`, `Shift` walk), jump (`Space`) across stepping stones to Goal Flag & Finish Sign; optionally fall off to test Death + respawn. | KayKit Rogue animates Idle/Walk/Run/Jump/Fall/Land/Death + respawn; solid Jolt platform collision; flag triggers victory; 0 errors. | | `cart-samples-m4/play-platformer-3d.png` | **PASS:** Responsive platforming, collision, Death/respawn & victory. **FAIL:** Broken jumps/collision or crash. | `NOT STARTED` |
| `CART-SAMPLES-M5` | Run `.\gradlew.bat :engine-desktop:run --args="--scene samples/first-person-range-3d.json"`. Look/move (`WASD`), aim crosshair at 3 Dungeon shelf crates, fire (`Ctrl`/left click) to knock crates off shelf; inspect walls, service bay, Thin Zombie, City skyline & credits. | Firing knocks `RigidBody3DComponent` crates off shelf; service bay, Thin Zombie, City skyline & both credit lines render cleanly; 0 errors. | | `cart-samples-m5/play-range-3d.png` | **PASS:** Crates knock off cleanly, visuals & credits intact. **FAIL:** Non-physical crates, missing credits, or crash. | `NOT STARTED` |

### 3.5 A15 Desktop Cross-Platform Journey (`A15-1`–`A15-6`, `A15-9`, `A15-10`)

*Launch: `.\gradlew.bat :editor-desktop:run --args="--project $W\project"` (scratch copy of `vj3-valley-desktop` from §1.3). Close **without saving** after `A15-10`.*

| Acceptance ID | Exact Action to Perform | Expected Result | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `A15-1` | Wait for `$W\project` to load; inspect title bar, status bar, Console, and viewport. | Title `reference-valley.json`; status `"Loaded scene from: reference-valley.json"` and `"64 × 64 · Saved"`; 0 red Console errors; no read-only/unsupported banner. | | `desktop-editor/m1-open.png` | **PASS:** Clean open with 0 errors. **FAIL:** Error dialog, read-only banner, or missing terrain/models. | `NOT STARTED` |
| `A15-2` | Inspect left-front meadow (`x = -1760, z = 1760`) under `Scouts Lookout`. | Gentle mound raised `+20` (`272.2 → 292.2`); **base of lookout box sits flush on ground** (centre `352.2 = 292.2 + 60`). | | `desktop-editor/m2-meadow.png` | **PASS:** Box flush on raised mound. **FAIL:** Box floats ~20 u or sinks. | `NOT STARTED` |
| `A15-3` | Select `Scouts Lookout` in `Layers` → inspect `Properties` → open `World Settings → Players`. | Pos `-1760.0 / 352.2 / 1760.0`; `MeshPrimitive BOX` `80×120×80`, orange (`0.90/0.50/0.13`); **Owner** = `Mountain Scouts`; Players lists `Valley Keepers` & `Mountain Scouts`. | | `desktop-editor/m3-lookout-owner.png` | **PASS:** Transform, primitive, Owner, and Players all match. **FAIL:** Wrong Owner or transform. | `NOT STARTED` |
| `A15-4` | Open `World Settings → Rules` → inspect `Valley Welcome` and `Discover Waterfall Overlook`. | `Valley Welcome` message = `"Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook."` for `5 s`; 0 rule problems. | | `desktop-editor/m4-welcome-rule.png` | **PASS:** Exact web-edited text & 0 problems. **FAIL:** Old/truncated text or errors. | `NOT STARTED` |
| `A15-5` | Select `Main Valley Cottage Back Wall` → press `F` → inspect `Model` field & geometry. | `Model` = `models/edited/Cottage wall carved.gltf`; one face visibly extruded `0.2` units, textured cleanly. | | `desktop-editor/m5-carved-wall.png` | **PASS:** Carved path & visible bulge intact. **FAIL:** Reverted to `wall.glb` or broken mesh. | `NOT STARTED` |
| `A15-6` | Select `Village Outbuilding Back Wall` → press `F` → inspect `Model` field & geometry. | `Model` = `thirdparty/kenney/building-kit/Models/GLB format/wall.glb`; flat original Kenney wall intact. | | `desktop-editor/m6-outbuilding-wall.png` | **PASS:** Original `wall.glb` path & flat geometry intact. **FAIL:** Overwritten by carved wall. | `NOT STARTED` |
| `A15-9` | Press **Play** (▶). | Game starts in valley; Hero spawns cleanly with 0 errors. | | `interactive-gameplay/m9-play.png` | **PASS:** Play starts cleanly. **FAIL:** Crash or black view. | `NOT STARTED` |
| `A15-10` | Wait ~1 s, walk Hero to **Waterfall Overlook**, verify Victory, press **Stop**, close editor **without saving**. | Web-edited welcome appears at ~0.5 s; `[x] Reach the Waterfall Overlook` + **Victory**; **Stop** restores scene unchanged (`Saved`). | | `interactive-gameplay/m10-victory.png` | **PASS:** Welcome + objective + victory + clean Stop. **FAIL:** Missing message/victory or dirty scene. | `NOT STARTED` |

---

## 4. Web Acceptance Checklist (`engine-babylon` in Chrome)

*Start server: `cd engine-babylon; npm run dev` → Chrome `http://localhost:5173/editor.html?scene=reference-valley-64-3d.json`. **Do not press Save in Web Studio** during acceptance checks.*

### 4.1 Independently Verifiable Web Checks (`NOT STARTED`)

| Acceptance ID | Exact Action to Perform | Expected Result | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `V09-M10` | Open `editor.html?scene=reference-valley-64-3d.json` in Chrome. Compare isometric framing against Desktop, then resize browser from `1920 px` down to `1024 px`. | Studio layout renders 6-layer terrain, sky/fog, water ripples/reflection, waterfall spray/foam; UI stays usable across `1920→1024 px`; 0 console/WebGL errors. | | `web-studio/v09-m10-web-parity-resize.png` | **PASS:** Visual parity within WebGL scope & clean resize. **FAIL:** Broken layout or WebGL errors. | `NOT STARTED` |
| `V10-OBS-001` | Press **Play** in Web Studio on Reference Valley and check status bar map-size readout. | Displays **`64 × 64`** during Play (no longer sticks on `"No ground"`). | | `web-studio/v10-obs-001-web-play-status.png` | **PASS:** Reads `64 × 64`. **FAIL:** Reads `"No ground"`. | `NOT STARTED` |
| `PRE5-W1` | *(Do not Save)* Create a Box → check status bar; Undo → check status bar; Redo → check status bar. | Shows `Unsaved ●` → `Saved ✓` → `Unsaved ●`. | | `web-studio/pre5-w1-undo-saved.png` | **PASS:** Undo back to saved state shows `Saved ✓`. **FAIL:** Stays `Unsaved ●`. | `NOT STARTED` |
| `PRE5-W2` | Inspect status bar notice on Reference Valley (hover or widen window). | Names `"Not shown on the web: SpawnPointComponent, PlayerComponent"` and ends `"edit them in urGameForge Desktop."` | | `web-studio/pre5-w2-status-notice.png` | **PASS:** Accurate `WEB-001` notice shown. **FAIL:** Missing or inaccurate notice. | `NOT STARTED` |
| `PRE5-W3`–`W4` | Check faint warm lower-sky glow in Isometric (`W3`). Then select `Sun Light`, set Direction Y to `-0.12`, switch to Perspective and orbit toward sun (`W4`), confirm hidden in Isometric; Undo afterwards. | Subtle warm horizon glow in Isometric; white sun disc + soft halo in Perspective; hidden again in Isometric. | | `web-studio/pre5-w4-sun-disc.png` | **PASS:** Both glow band and perspective sun disc render cleanly. **FAIL:** Missing disc or WebGL error. | `NOT STARTED` |
| `PRE5-W5`–`W8` | Switch to Perspective near the lake and cliff waterfall: check two-octave water ripples (`W5`), Fresnel sky reflection when tilting camera (`W7`), waterfall mist/splash spray (`W6`), and falling curtain foam streaks (`W8`). | Moving two-octave ripples along flow; grazing-angle sky brightening (Fresnel); animated mist/splash particles; white streaks + lip/base foam on flat curtain. | | `web-studio/pre5-w5-water-ripples.png` & `web-studio/pre5-w8-waterfall-curtain.png` | **PASS:** All 4 water/waterfall effects animate cleanly with 0 WebGL errors. **FAIL:** Missing effects or WebGL errors. | `NOT STARTED` |
| `PP-M01-W` | (1) Arm a palette tile in Web Studio, press `]` 3 times, click to place (check 45° turn, `PP-6`); (2) open a scene saved with a Desktop `NpcBehaviourComponent` entity and press Play (walks straight toward/along goal). | Placed object stands turned 45°; NPC walks straight in Web Play with 0 errors. | | `web-studio/pp-m01-web-turn-npc.png` | **PASS:** Turning and straight-line NPC Play both work. **FAIL:** Wrong angle or crash. | `NOT STARTED` |
| `A15-8a` | Click `Open…` → choose `$W\project\scenes\reference-valley.json`. Select `Scouts Lookout`; open `Players` and `Rules`. | Pos `(-1760, 352.2, 1760)`, Owner = `Mountain Scouts`, `Valley Welcome` message matches `A15-4`. | | `web-studio/m8-web-scenario.png` | **PASS:** All three match `A15-3`/`A15-4`. **FAIL:** Any mismatch or missing data. | `NOT STARTED` |
| `A15-9w` | Press **Play** in Web Studio on the opened `$W\project\scenes\reference-valley.json`. | Enters Play (`"Playing. Click the view and use the game's keys."`) with 0 errors. | | `web-studio/m9-web-play.png` | **PASS:** Play starts cleanly. **FAIL:** Black view or error. | `NOT STARTED` |
| `A15-10w` | Wait ~1 s, walk Hero to **Waterfall Overlook**. | Web-edited welcome appears; reaching overlook completes objective and triggers **Victory**. | | `web-studio/m10-web-victory.png` | **PASS:** Welcome + objective + victory work in Chrome. **FAIL:** Old message, no victory, or crash. | `NOT STARTED` |

### 4.2 Web Checks Blocked by `D-W1` Until `WEB-003` (`BLOCKED`)

> **Blocking Gap `D-W1`:** Web Studio has **no "Open Project Folder" UI**, never reads/writes `project-manifest.json` in the browser, and loads terrains/models from bundled `engine-babylon/public/`. `WEB-003` is **not implemented** and awaits owner authorization.

| Acceptance ID | Exact Action to Perform | Expected Result (Current `D-W1` Reality) | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `A15-7` | Click `Open…` → choose `$W\project\scenes\reference-valley.json`. | Scene JSON opens, but no folder picker exists, `project-manifest.json` is not verified, and assets load from bundled `public/`. | | `web-studio/m7-web-open.png` | **BLOCKED (`D-W1`)** until `WEB-003`. Record any unrelated error only. | **`BLOCKED`** |
| `A15-8b` | Inspect meadow beneath `Scouts Lookout` and `Main Valley Cottage Back Wall`. | Meadow is not raised (box floats ~20 u) and carved wall is missing/placeholder because browser loads bundled terrain and lacks project-local `models/edited/`. | | `web-studio/m8-web-terrain-wall.png` | **BLOCKED (`D-W1`)** until `WEB-003`. | **`BLOCKED`** |
| `A15-WEB-SAVE` | **Do not press Save** in Web Studio. | Browser UI has no manifest-updating save; File System Access API would overwrite JSON without updating `project-manifest.json`. | | *(None — do not press Save)* | **BLOCKED (`D-W1`)** until `WEB-003`. | **`BLOCKED`** |

---

## 5. Storage & Performance Acceptance Checklist (`PROD-003` & `TD-115`)

### 5.1 `PROD-003` Criterion 7 — Running-Editor UI Save Verification (`NOT STARTED`)

*Detailed preflight & entry points: [`reports/prod-003-criterion-7-verification-preflight.md`](reports/prod-003-criterion-7-verification-preflight.md). Use scratch copy `$P1` (`$env:TEMP\prod003-c7-verify\project`) from §1.3. Avoid terrain sculpting during this test (`TD-082` saves terrain per stroke).*

| Acceptance ID | Exact Action to Perform | Expected Result | Actual Result *(Blank)* | Evidence Required | Pass / Fail Criteria | Current Status |
|---|---|---|---|---|---|---|
| `PROD003-C7-1` | Record pre-save `revision.id` in `$P1\project-manifest.json`. Launch `.\gradlew.bat :editor-desktop:run --args="--project $env:TEMP\prod003-c7-verify\project"`. | Title `reference-valley.json - urGameForge` (no `*`); status `64 × 64 · Saved ✓`; 0 red Console errors and 0 asset-verification warnings. | | `prod-003/c7-1-open.png` | **PASS:** Clean open with 0 warnings/errors. **FAIL:** Any open error or asset warning. | `NOT STARTED` |
| `PROD003-C7-2` | Select `Hero`, change **Transform → Position X** by `+50.0` (record old/new values). Place 1 starter building from **Buildings** drawer on dry terrain. Confirm `*` and `Unsaved ●`. Press **`Ctrl+S`** (or header `Save`). | Status bar reads `"Saved reference-valley.json (revision <8-hex>)"` (+ exact `unlicensedNote` if any `thirdparty/` file lacks a licence record); title drops `*`; status switches to `Saved ✓`; 0 red Console errors; smooth UI save. | | `prod-003/c7-2-after-save.png` | **PASS:** Revision prefix & clean status shown; 0 errors. **FAIL:** Save error, UI hang, or missing revision message. | `NOT STARTED` |
| `PROD003-C7-3` | Inspect `$P1\project-manifest.json` and `$P1\gdxunity.project` on disk (read-only): check `revision.base` == pre-save id, new `revision.id` matches status bar 8-hex, `revision.client == "desktop"`, `format=2` marker matches, `G5` all declared files listed, `G6` `thirdparty/` licence ids match `licenses/manifest.json`, `G10` case-insensitive unique paths, every SHA-256 & byte size matches disk, and **zero** `.forgeroom-save-journal.json` or `*.pending-*` leftovers. | Every `G5`, `G6`, `G10`, SHA-256, marker, and atomic-commit invariant passes 100%. | | `prod-003/c7-3-disk-check.txt` | **PASS:** 100% manifest, SHA-256, and atomic-commit compliance. **FAIL:** Missing/extra asset, bad SHA-256, or leftover journal/pending files. | `NOT STARTED` |
| `PROD003-C7-4` | Close editor cleanly (no spurious unsaved prompt). Relaunch `.\gradlew.bat :editor-desktop:run --args="--project $env:TEMP\prod003-c7-verify\project"`. Inspect `Hero` Position X, placed building, and Console. | Opens with 0 red Console errors and 0 mismatch/recovery notes; `Hero` Position X equals exact edited value; placed building & all scene settings intact. | | `prod-003/c7-3-reopened.png` | **PASS:** Exact reopen fidelity with 0 errors. **FAIL:** Lost edits or verification warnings. | `NOT STARTED` |

### 5.2 Already-Verified Storage & Performance Baselines *(Do Not Re-Run Expensive Benchmarks Unless Investigating a Defect)*

| Item | Verified Automated / Benchmark Result | Status |
|---|---|---|
| **`PROD-003` Criterion 8 (Large-Project Save/Reopen)** | `SaveBench.java` (5 runs, full SHA-256 intact): P1 (21 files) save **`74–393 ms`** (`74–237 ms` warm); P2 (11,288 files) save **`5.74–8.74 s`** (~16× faster/file vs `61.2–95.5 s`) and reopen **`5.86–8.75 s`** (~3× faster/file). `:editor-core:test` **765/0** (1 POSIX skip); `:editor-desktop` interop **8/0**. Ref: [`reports/prod-003-criterion-8-performance-fix.md`](reports/prod-003-criterion-8-performance-fix.md). | **Automated PASS** *(no re-benchmark needed)* |
| **Crash-Safe Atomic Saves (`AtomicFiles`)** | Scene & `.terrain` saves write temp files and move atomically; `.forgeroom-save-journal.json` recovery verified in `AtomicFilesTest`, `TerrainFilesTest`, `LocalProjectStoreTest`. | **Automated PASS** *(covered in `V10` approval)* |
| **Reference Valley Performance (`TD-115`)** | Controlled AC-power run: **`11.73 ms` mean / `14.68 ms` p95** (`1280×720` default `MEDIUM`) vs approved budget `≤ 16.7 / 20.0 ms`; `perfCompare` exit `0`. Interactive feel checked in **`V09-M12`**. | **Automated PASS** / **`V09-M12` `NOT STARTED`** |

---

## 6. Known Issues, Limitations & Evidence Capture Guide

### 6.1 Known Issues & Limitations (Do Not Treat as Unexpected Regressions)
1. **`D-W1` (High — Web Studio):** No browser "Open Project Folder" UI or `project-manifest.json` integration yet; blocks `A15-7`, `A15-8b`, `A15-WEB-SAVE` until `WEB-003`.
2. **`O1` (Low — Web Contract):** `WEB_SUPPORTED` in `contract.ts` omits `terrain-edit/1`, `atmosphere/1`, and profile capabilities (planned with `WEB-003`).
3. **`engine-babylon` Vitest Pre-Existing Failures (Live-Verified 2026-12-15):** `tsc --noEmit` has **0 errors**. Full `vitest run` (`70` files, `672` tests) confirms **0 new assertion regressions** and the **3 exact pre-existing assertion failures**:
   - `test/paletteEntry.test.ts` (`should say the group, 3D, the clips and the size of an animated character`): expects 7 pre-`TD-121` clips on Knight, received 12 merged clips.
   - `test/sceneBuilder.test.ts` (`shouldSupportEveryComponentTypeUsedByTheSamples`): `CharacterAnimationComponent` (`TD-121`) is desktop-only and reported unsupported on web.
   - `test/terrain.test.ts` (`shouldReadTheShippedValleyLikeTheDesktop`): expects `waterLevel === null`, received `93.14575` from pre-existing owner edit to `Valley.terrain`.
   - *(Timing note: under heavy parallel worker load, `test/sceneBuilder.test.ts` → `shouldBuildEverySampleSceneOfTheDesktopEditor` can exceed Vitest's default `5000 ms` timeout [observed `6752 ms`, yielding `668/672`]; on idle CPU it passes [`669/672`].)*
4. **Web Copies of Cartoon Samples Stale (Known Issue #23):** `engine-babylon/public/samples/` predates `CART-001`/`TD-121`, and web Play does not yet support `CharacterAnimationComponent` (`TD-121`), `playAs` (`TD-118`), or `ParallaxLayerComponent` (`TD-119`).
5. **`CART-003` (208 Gobkit Human Models):** Intentionally refused cleanly at load/preview time (exceeds `gdx-gltf` 8 morph-target / 16 vertex-attribute limits) rather than crashing.
6. **`Spawn Point.prefab` Thumbnail Exception:** Only 1 of 372 prefabs has no `.png` thumbnail (marker-only, non-drawable).
7. **Terrain Saves Per Stroke (`TD-082`, Known Issue #15):** Sculpt/paint writes `.terrain` immediately while scene edits wait for `Ctrl+S`.
8. **Windows 125% Scaling (`1920×1055`, Known Issue #19):** A `1920×1080` window renders at `1920×1055` client height at 125% scaling.
9. **TeaVM (`engine-web`):** Release JS build broken (`GATE-001`); zero impact on `engine-babylon`.
10. **Minor Data Discrepancy (`UI-MD3`):** `prefabs/level/Stacked Crates.png` shows `ORIGINAL` in list licence column vs `Apache-2.0` in preview provenance (awaiting owner call).

### 6.2 Evidence Capture Folders
Save manual captures under (create folders only when you begin capturing):
- `docs/consolidated-urgameforge/evidence/a15/manual/` (`desktop-editor/`, `web-studio/`, `windows-dpi-125/`, `windows-dpi-150/`, `interactive-gameplay/`, `cart-samples-m1/`..`m5/`, `decision-register/`)
- `docs/consolidated-urgameforge/evidence/prod-003/` (`c7-1-open.png`, `c7-2-after-save.png`, `c7-3-reopened.png`, `c7-3-disk-check.txt`)

---

## 7. Outstanding Owner Decisions *(Blank — For Owner Completion Only)*

*No decision below has been made on the owner's behalf.*

| Decision ID | Topic | Context / Options | Owner Decision *(Blank)* |
|---|---|---|---|
| **`DEC-V09`** | **V09 Acceptance** | Accept V09 after completing `V09-M01`–`M13` + supporting checks, or list defects to fix first. | |
| **`DEC-A15`** | **A15 Acceptance & `D-W1`** | **(a)** Conditional acceptance (desktop validated + contract verified in code; `D-W1` tracked as `WEB-003`); **(b)** Hold A15 open until `WEB-003` lands; **(c)** Clarify A11/A12 wording (web adapters Implemented, not UI-integrated). | |
| **`DEC-WORLD`** | **Retire or Retain `WORLD` Layout (`TD-112`)** | Retire legacy `WorldShell.Style.WORLD` (enabling `EDT-001` cleanup) or keep selectable. | |
| **`WEB-003`** | **Authorise Phase 2 Web `ProjectSource` & `TD-106` UI Open/Save** | Explicitly authorise starting `WEB-003` to close `D-W1` & `O1` after `V09`/`A15` review. | |
| **`GATE-001`** | **TeaVM (`engine-web`) Release-Build Repair Scope** | Approve 3-step repair (~3–5 days per `reports/technical-debt-and-teavm-verification.md` §5) or record alternate policy. | |
| **`GATE-003`** | **`A08` Audio & Licensing Acceptance** | Schedule `M8.1` human listening check, `M8.5` audio legal policy, and `TD-080` / `TD-086` review. | |
| **`PROD-001`** | **Non-Windows `jpackage` Packaging & Signing** | Confirm target schedule/hosts for Linux & macOS packaging and code signing (`TD-047`). | |
| **`DEBT-003`** | **Remove Unused Template Directories** | Authorise deleting unbuilt `core/` and `lwjgl3/` directories (and empty `engine-babylonjs/`). | |
| **`VS-D1`–`VS-D5`** | **Visual Scripting UVSG v3 Decisions** | Resolve (1) canonical `.graph` layout & 21-file normalization, (2) float `÷ 0` rule, (3) web `FLOAT` float32 rounding, (4) Number-to-Text `2^63`/`-0`, (5) schema keys & type mappings to unblock `VS-M4`. | |
| **`DEC-WALK`** | **Confirm `Shift` Walk Key (`TD-121`)** | Confirm `Shift` as `InputAction.WALK` after `CART-SAMPLES-M1`–`M4`. | |
| **`DEC-WEB-TESTS`** | **Pre-existing `engine-babylon` Vitest Failures** | Reconcile `paletteEntry`/`terrain` expectations now or bundle with `WEB-003` (`TD-121` web support). | |
| **`DEC-GIT`** | **Git Checkpoint / Commit Operations** | Explicitly authorise committing the uncommitted 2026-12-14 working tree after walkthrough review. | |
