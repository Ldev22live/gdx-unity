# urGameForge — V09 & A15 Owner Execution Register

| Field | Value |
|---|---|
| **Date Prepared** | 2026-12-14 |
| **Repository** | `gdx-unity` (`urGameForge`) |
| **Git Branch** | `phase-12-3d-foundation` |
| **Verified Git HEAD** | `aa37a5b` (`UI advances`, 2026-12-14 08:29:23 +0200; parent `460ada3` `Interrupted`) |
| **Working-Tree Baseline** | `0` staged · `15` modified · `241` untracked *(before creating this file; all preserved untouched)* |
| **Companion Guides** | [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) · [`v09-a15-owner-acceptance-follow-up.md`](v09-a15-owner-acceptance-follow-up.md) |
| **Current Gate Status** | **V09: NOT ACCEPTED (`PARTIAL — MANUALLY NOT VERIFIED`)** · **A15: NOT ACCEPTED (`READY FOR OWNER REVIEW — D-W1 OPEN`)** |

**Status Vocabulary:** `NOT STARTED` · `PASS` · `FAIL` · `BLOCKED` · `NOT TESTED`

> **Governance Rules:**
> - Every manual owner check below begins as **`NOT STARTED`**, except the three `D-W1`-blocked Web items (`A15-7`, `A15-8b`, `A15-WEB-SAVE`) which are **`BLOCKED`** until `WEB-003` lands.
> - Existing automated tests and live GPU smoke captures are recorded separately in §5 and **never** substitute for manual owner acceptance.
> - The manual evidence folder `docs/consolidated-urgameforge/evidence/a15/manual/` does **not** exist yet and has **not** been created; owner approval is requested before creating it (§1).

---

## 1. Proposed Manual Evidence Folder Structure *(Not Yet Created — Awaiting Owner Approval)*

Verified absent on 2026-12-14 (`docs/consolidated-urgameforge/evidence/a15/manual/` does not exist). Upon owner approval, create:

```text
docs/consolidated-urgameforge/evidence/a15/manual/
├── desktop-editor/          # V09-M01..M09, V09-M13, A09-M01, V10-003-M, CART-PICKER-M, CART-003-M, A15-1..A15-6
├── web-studio/              # V09-M10, V10-OBS-001, PRE5-W1..W8, A15-7, A15-8a, A15-8b, A15-9w, A15-10w
├── windows-dpi-125/         # V09-M11 (125% Windows display scaling captures)
├── windows-dpi-150/         # V09-M11 (150% Windows display scaling captures)
├── interactive-gameplay/    # V09-M08, V09-M12, A15-9, A15-10 (Reference Valley Play & smoothness notes)
├── cart-samples-m1/         # CART-SAMPLES-M1 (action-rpg-valley-3d.json)
├── cart-samples-m2/         # CART-SAMPLES-M2 (action-rpg-iso-25d.json)
├── cart-samples-m3/         # CART-SAMPLES-M3 (third-person-yard-3d.json)
├── cart-samples-m4/         # CART-SAMPLES-M4 (platformer-profile-3d.json)
├── cart-samples-m5/         # CART-SAMPLES-M5 (first-person-range-3d.json)
└── decision-register/       # Signed/exported decision notes for DEC-V09..DEC-GIT (optional)
```

---

## 2. Check-by-Check Owner Execution Register

### 2.1 V09 Core Manual Checks (`V09-M01`–`V09-M13`)

| Check ID | Description | Application / Environment | Preconditions | Exact Owner Action | Expected Outcome | Evidence Required | Evidence Filename Suggestion | Acceptance Status | Notes / Limitations |
|---|---|---|---|---|---|---|---|---|---|
| `V09-M01` | Reference Valley (64×64) template & Studio visual target | Desktop Editor (`.\gradlew.bat :editor-desktop:run`) | ≥ 4 GB free RAM; clean launch | `Project → New Game` → select **Reference Valley (64x64)** → **Use as Template** to a scratch folder; compare against `evidence/ui/urGameForge-target-2026-11-27.png` | Studio shell opens in Isometric view; snow peaks, forest, cottages, lake, island, waterfall visible; 7-icon rail, green circular Play, `64 × 64 · Saved ✓`; 0 console errors | Screenshot (optional if clean; required on fail) | `desktop-editor/v09-m01-valley-studio.png` | `NOT STARTED` | Compare directly with `evidence/ui/urGameForge-target-2026-11-27.png` |
| `V09-M02` | Terrain Sculpt, Paint, Falloff & Undo/Redo | Desktop Editor (scratch Reference Valley) | `V09-M01` project open | `Terrain → Sculpt` (Raise, Lower, Smooth) on a hill/cliff; `Terrain → Paint` 2 surfaces (e.g., Grass→Dirt, Sand→Gravel) with 2 `Falloff` values; `Ctrl+Z` / `Ctrl+Y` each stroke | Dual terrain-conforming brush ring tracks slopes; triplanar cliff rock appears on steep faces with no chunk seams; falloff feathers edges; 1 undo/redo entry per stroke | Screenshot on fail or observation | `desktop-editor/v09-m02-terrain-sculpt-paint.png` | `NOT STARTED` | Terrain edits save per stroke (`TD-082`) |
| `V09-M03` | Asset placement, Gizmos, independent Grid/Snap, Fit | Desktop Editor (scratch Reference Valley) | `V09-M01` project open | `Assets` → select model → **Place in Scene**; drag Move/Rotate/Scale gizmos; toggle `Grid` (`G`) and `Snap` (`X`) independently; press `Home`, `F`, `Delete`, `Ctrl+Z` | Model grounds cleanly; 3D outline hugs entity; gizmos sit at entity Z; `Grid` and `Snap` independent (10 u / 15° / 0.1 scale); `Home`/`F` frame cleanly; 1 undo per drag | Screenshot on fail or observation | `desktop-editor/v09-m03-gizmos-snap.png` | `NOT STARTED` | Also see `CART-PICKER-M` for Characters/Buildings pickers |
| `V09-M04` | Properties (Lighting, Water, Shadows) & responsive layout | Desktop Editor (`1280×720` and `1920×1080`) | `V09-M01` project open | Cycle a Lighting preset & edit a light; change lake Water preset; toggle model `Cast Shadows`/`Recv Shadows`; collapse `Properties` (`×`) and drawers at `1280×720` and `1920×1080` | Live viewport reflects lighting, water, and shadow edits; zero horizontal clipping/scrollbars in Properties; collapsed viewport share `>= 70%` | Screenshot at both sizes if any clipping | `desktop-editor/v09-m04-properties-layout.png` | `NOT STARTED` | At 125% Windows scaling, 1920×1080 client height is 1055 px (Known Issue #19) |
| `V09-M05` | World Settings: Players ownership & Rules edit | Desktop Editor (scratch Reference Valley) | `V09-M01` project open | `World Settings → Players` → add player → assign Village Outbuilding; `World Settings → Rules` → edit welcome message including `:` (e.g. `"Quest: reach the overlook"`) | Compact vertical `Players` and `Rules` panels with zero horizontal clipping (`EDT-005`); Rules shows 0 problems | Screenshot | `desktop-editor/v09-m05-players-rules.png` | `NOT STARTED` | Covers Known Issue #20 fix (`EDT-005`) |
| `V09-M06` | Customize 3D mesh (`Edit 3D Model`) & Back to World | Desktop Editor (scratch Reference Valley) | `V09-M01` project open | Select a cottage wall → `Customize → Edit 3D Model` → extrude/move a face → save edited mesh → **Back to World** | Edited wall renders cleanly with textures; shared `wall.glb` on other building unchanged; camera/selection preserved | Screenshot | `desktop-editor/v09-m06-customize-wall.png` | `NOT STARTED` | Shared original asset must remain untouched |
| `V09-M07` | Save, close, relaunch & reopen persistence | Desktop Editor (scratch Reference Valley) | `V09-M02`–`V09-M06` edits made | `Save` (`Ctrl+S`), close editor completely, relaunch and reopen scratch project (`Project → Open` or `--project <path>`) | Status reads `Saved ✓`; every terrain edit, placed asset, lighting/water change, player/ownership, rule message (with `:`), and carved wall restores identically | Note / screenshot on reopen | `desktop-editor/v09-m07-reopen-verified.png` | `NOT STARTED` | Verifies `AtomicFiles` + `O2` `--project` startScene |
| `V09-M08` | Play Mode objective, victory & clean Stop restore | Desktop Editor Play (scratch Reference Valley) | `V09-M07` reopened cleanly | Press **Play** (▶), wait ~1 s for edited welcome message, walk/jump Hero to **Waterfall Overlook**, confirm victory, press **Stop** | Edited welcome appears at ~0.5 s; smooth Jolt terrain/object collision; objective marks `[x]` + Victory; **Stop** restores scene unchanged (`Saved ✓`) | Screenshot of Victory & post-Stop | `interactive-gameplay/v09-m08-play-victory.png` | `NOT STARTED` | Overlaps A15 Steps `A15-9` & `A15-10` |
| `V09-M09` | Export Game (Windows) & launch exported executable | Desktop Editor → Windows Export → Exported `.exe` | `V09-M07` saved | Run **Export Game (Windows)** to a scratch folder, then launch the exported executable | Export succeeds with all assets/terrains/licences; exported game launches and plays cleanly with 0 crashes | Screenshot of running exported game | `desktop-editor/v09-m09-windows-export.png` | `NOT STARTED` | Windows host only (`TD-047` Linux/macOS deferred) |
| `V09-M10` | Web Studio visual parity & `1920→1024 px` resize | Chrome Web Studio (`cd engine-babylon; npm run dev` → `http://localhost:5173/editor.html?scene=reference-valley-64-3d.json`) | Vite dev server running; Chrome open | Compare framing against Desktop at matching isometric camera; resize browser from `1920 px` down to `1024 px` | Studio layout renders 6-layer terrain, sky/fog, water ripples/reflection, waterfall spray/foam; usable at `1920→1024 px`; 0 console/WebGL errors | Screenshot at 1920 & 1024 px | `web-studio/v09-m10-web-parity-resize.png` | `NOT STARTED` | Opening a custom desktop project folder is blocked by `D-W1` (see `A15-7`) |
| `V09-M11` | Windows Display Scaling at 125% and 150% | Desktop Editor + Windows Display Settings | Reference Valley open | Set Windows Scale to **125%**, inspect header/rail/Properties/dialogs; repeat at **150%** | Text legible, controls clickable, dialogs fit on screen, no unreachable UI chrome at either scale | Screenshots at both 125% and 150% | `windows-dpi-125/v09-m11-dpi-125.png` & `windows-dpi-150/v09-m11-dpi-150.png` | `NOT STARTED` | Human-only hardware check; zero automated substitute |
| `V09-M12` | Interactive frame rate smoothness (`TD-115`) | Desktop Game Runtime (`.\gradlew.bat :engine-desktop:run --args="--scene samples/reference-valley-64-3d.json"`) | AC power connected; Chrome & heavy apps closed; ≥ 4 GB free RAM | Walk and orbit through Reference Valley at `1280×720` default `MEDIUM` quality | Smooth interactive play (60 FPS target / ≥ 30 FPS minimum), consistent with `TD-115` (`11.73 ms` mean / `14.68 ms` p95 vs `≤ 16.7 / 20.0 ms` budget) | Owner smoothness note (optional recording) | `interactive-gameplay/v09-m12-perf-notes.txt` | `NOT STARTED` | Optional `HIGH` quality is outside default `MEDIUM` budget |
| `V09-M13` | Studio ↔ World layout switch & `WORLD` retirement check | Desktop Editor (`TD-112`) | Any open scene | `Settings → Panels → Switch Studio / World Layout` and back; record retirement choice in `DEC-WORLD` | Layout switches cleanly without losing scene state; `WORLD` stays until owner approves retirement | Note + `DEC-WORLD` entry | `decision-register/v09-m13-world-layout.txt` | `NOT STARTED` | Decision recorded in §6 (`DEC-WORLD`) |

### 2.2 Supporting Open Manual Checks (`A09-M01`, `V10-003-M`, `V10-OBS-001`, Cartoon Picker, `CART-003`, `PRE5-W1`–`W8`/`D1`)

| Check ID | Description | Application / Environment | Preconditions | Exact Owner Action | Expected Outcome | Evidence Required | Evidence Filename Suggestion | Acceptance Status | Notes / Limitations |
|---|---|---|---|---|---|---|---|---|---|
| `A09-M01` | Unsaved Customize mesh edits close confirmation | Desktop Editor | 3D mesh selected | `Customize → Edit 3D Model` → edit vertex/face → click window Close (`×`) without saving → click **Cancel** → click `×` again → click **OK** | **"Unsaved Mesh Edits"** dialog appears; **Cancel** keeps editor open with edits intact; **OK** closes cleanly | Screenshot of confirmation dialog | `desktop-editor/a09-m01-unsaved-mesh-prompt.png` | `NOT STARTED` | Completes `A09` manual follow-up |
| `V10-003-M` | Workspace divider persistence & Reset Workspace Layout | Desktop Editor | Clean launch | (1) Drag `SplitPane` dividers, close & relaunch; (2) switch Studio ↔ World; (3) `Settings → Panels → Reset Workspace Layout...` (test **Cancel**, then **Confirm**) | Dividers persist across restart; Studio & World stay independent; Cancel changes nothing; Confirm resets only active layout to first-run defaults (`>= 59.4%` viewport) | Screenshot after Reset Confirm | `desktop-editor/v10-003-m-workspace-reset.png` | `NOT STARTED` | Completes `V10-003` manual follow-up |
| `V10-OBS-001` | Web Play status bar map-size readout | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Vite dev server running | Press **Play** in Web Studio and inspect status bar map-size readout | Displays **`64 × 64`** during Play (no longer sticks on `"No ground"`) | Screenshot during Web Play | `web-studio/v10-obs-001-web-play-status.png` | `NOT STARTED` | Verifies 2026-12-08 fix visually |
| `CART-PICKER-M` | Characters & Buildings picker thumbnails, preview, place, save/reopen | Desktop Editor (scratch project) | Scratch project open | Open **Characters** and **Buildings** drawers; check thumbnails (`371/372`; `Spawn Point` text-only exception), search & group filters; double-click `Knight` & `Medieval Windmill` for **Preview**, play clips, click **Place**, place multiple independent instances, rotate with `[`/`]`, save & reopen | Thumbnails load cleanly; badges (`3D · animated`, `3D · static`, `Not supported`) and licences accurate; Preview orbits/plays clips; instances stay independent & survive save/reopen | Screenshots of Characters & Buildings drawers + Preview | `desktop-editor/cart-picker-m-drawers-preview.png` | `NOT STARTED` | `Spawn Point.prefab` is documented non-drawable exception (`1/372`) |
| `CART-003-M` | Optional UI spot-check of `Not supported` Gobkit morph packs | Desktop Editor (Characters drawer) | Scratch project open | Open **Not supported** group in Characters drawer and inspect flagged 26 Gobkit 7-morph-target human packs | Clearly flagged with `CART-003` reason; cannot be armed/placed; 0 crashes | Screenshot (optional) | `desktop-editor/cart-003-m-not-supported.png` | `NOT STARTED` | Already verified automatically on all 208 models + 60-frame `OfficeLady.glb` GPU smoke |
| `PRE5-W1` | Web undo/redo back to saved state | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Do **not** press Save | Create a Box → check status bar; Undo → check status bar; Redo → check status bar | Shows `Unsaved ●` → `Saved ✓` → `Unsaved ●` | Note / screenshot | `web-studio/pre5-w1-undo-saved.png` | `NOT STARTED` | Desktop retains conservative dirty flag (`PROD-003` seam) |
| `PRE5-W2` | `WEB-001` undrawn features status notice | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Valley open | Inspect status bar notice (hover or widen window) | Names `"Not shown on the web: SpawnPointComponent, PlayerComponent"` and ends `"edit them in urGameForge Desktop."` | Screenshot | `web-studio/pre5-w2-status-notice.png` | `NOT STARTED` | — |
| `PRE5-W3` | `V08-002` isometric sun glow band | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Isometric view | Inspect lower sky horizon in isometric view | Faint warm brightening in lower sky (subtle with valley's high sun) | Note / screenshot | `web-studio/pre5-w3-sun-glow.png` | `NOT STARTED` | — |
| `PRE5-W4` | `V08-002` perspective sun disc & halo | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Valley open | Select **Sun Light**, set Direction Y to `-0.12`, switch to Perspective and orbit toward sun; verify hidden in Isometric; Undo afterwards | White sun disc with soft halo visible in Perspective; hidden again in Isometric | Screenshot | `web-studio/pre5-w4-sun-disc.png` | `NOT STARTED` | Undo Direction Y change afterwards |
| `PRE5-W5` | `V08-002` water ripples (2 octaves) | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Perspective view close to lake | Inspect animated water ripples drifting along flow; compare against desktop lake | Moving two-octave ripple shading drifting along flow | Screenshot | `web-studio/pre5-w5-water-ripples.png` | `NOT STARTED` | Matches desktop MEDIUM (2 octaves); HIGH 3rd octave not on web |
| `PRE5-W6` | `V08-002` waterfall mist & splash spray | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Perspective view of cliff waterfall | Inspect waterfall base & mist animation | Soft mist puffs rising and splash droplets arcing at foot, animating smoothly | Screenshot | `web-studio/pre5-w6-waterfall-spray.png` | `NOT STARTED` | — |
| `PRE5-W7` | `V08-002` water Fresnel sky reflection | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Perspective view near lake | Tilt camera between grazing angle and steep downward angle over lake | Brightens toward sky color at low grazing angle; stays deeper blue looking down | Screenshot | `web-studio/pre5-w7-water-fresnel.png` | `NOT STARTED` | Planar reflections of hills/trees deferred post-A15 |
| `PRE5-W8` | `V08-002` waterfall curtain foam | Chrome Web Studio (`editor.html?scene=reference-valley-64-3d.json`) | Perspective view of cliff waterfall | Inspect falling waterfall curtain | White streaks falling at flow speed, foam along lip and base, soft see-through sides | Screenshot | `web-studio/pre5-w8-waterfall-curtain.png` | `NOT STARTED` | Web curtain is flat; desktop curtain is curved |
| `PRE5-D1` | `EDT-005` compact Rules & `O2` `--project` startScene | Desktop Editor | Covered during `A15-1`, `A15-4`, `V09-M05` | Confirm `--project $W\project` opens `scenes/reference-valley.json` without `--scene` and Rules tab is not clipped at `1280×720` | Opens start scene directly; Rules tab readable with zero clipping | Cross-reference `m1-open.png` & `m4-welcome-rule.png` | `desktop-editor/m4-welcome-rule.png` | `NOT STARTED` | Covered alongside `A15-1`/`A15-4`/`V09-M05` |

### 2.3 A15 Desktop Editor & Play Checks (`A15-1`–`A15-6`, `A15-9`, `A15-10`)

*Precondition for all §2.3 checks: copy `fixtures/contract-v1/interop/vj3-valley-desktop` to `$env:TEMP\a15-walkthrough\project` (`$W\project`). Never edit the committed fixture folder in place. Launch: `.\gradlew.bat :editor-desktop:run --args="--project $W\project"`.*

| Check ID | Description | Application / Environment | Preconditions | Exact Owner Action | Expected Outcome | Evidence Required | Evidence Filename Suggestion | Acceptance Status | Notes / Limitations |
|---|---|---|---|---|---|---|---|---|---|
| `A15-1` | Desktop opens final `vj3` project cleanly | Desktop Editor (`--project $W\project`) | Fresh scratch copy `$W\project` | Launch and wait for valley to load; inspect title bar, status bar, Console, and viewport | Title `reference-valley.json`; status `"Loaded scene from: reference-valley.json"` and `"64 × 64 · Saved"`; 0 red Console errors; no read-only/unsupported notice; valley, village, lake, waterfall visible | Screenshot | `desktop-editor/m1-open.png` | `NOT STARTED` | Compare with `evidence/a15/vj3-desktop-editor-1280x720.png` |
| `A15-2` | Web-raised meadow flush under `Scouts Lookout` | Desktop Editor (`$W\project`) | `A15-1` open | Inspect meadow at left front (`x = -1760, z = 1760`) around `Scouts Lookout` | Gentle mound raised `+20` (`272.2 → 292.2`); **base of lookout box sits flush on ground** (centre `352.2 = 292.2 + 60`) | Screenshot | `desktop-editor/m2-meadow.png` | `NOT STARTED` | Box floating ~20 u or sinking = FAIL |
| `A15-3` | `Scouts Lookout` transform, primitive & `Mountain Scouts` ownership | Desktop Editor (`$W\project`) | `A15-1` open | Select **`Scouts Lookout`** in `Layers` → inspect `Properties` → open `World Settings → Players` | Pos `-1760.0 / 352.2 / 1760.0`; `MeshPrimitive BOX` `80 × 120 × 80`, orange (`0.90/0.50/0.13`); **Owner** = **`Mountain Scouts`**; Players lists `Valley Keepers` and `Mountain Scouts` | Screenshot | `desktop-editor/m3-lookout-owner.png` | `NOT STARTED` | — |
| `A15-4` | Web-edited `Valley Welcome` rule preserved | Desktop Editor (`$W\project`) | `A15-1` open | Open `World Settings → Rules` → inspect **`Valley Welcome`** and **`Discover Waterfall Overlook`** | Message is `"Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook."` for `5 s`; 0 rule problems; `Discover Waterfall Overlook` unchanged | Screenshot | `desktop-editor/m4-welcome-rule.png` | `NOT STARTED` | — |
| `A15-5` | Carved `Main Valley Cottage Back Wall` preserved | Desktop Editor (`$W\project`) | `A15-1` open | Select **`Main Valley Cottage Back Wall`** → press `F` → inspect `Model` field & mesh | `Model` = `models/edited/Cottage wall carved.gltf`; one face visibly extruded `0.2` units, textured cleanly, no holes/black faces | Screenshot | `desktop-editor/m5-carved-wall.png` | `NOT STARTED` | — |
| `A15-6` | Unedited `Village Outbuilding Back Wall` original intact | Desktop Editor (`$W\project`) | `A15-1` open | Select **`Village Outbuilding Back Wall`** → press `F` → inspect `Model` field & mesh | `Model` = `thirdparty/kenney/building-kit/Models/GLB format/wall.glb`; flat original Kenney wall (not overwritten) | Screenshot | `desktop-editor/m6-outbuilding-wall.png` | `NOT STARTED` | — |
| `A15-9` | Desktop Play starts cleanly on `vj3` project | Desktop Editor Play (`$W\project`) | `A15-1`–`A15-6` inspected | Press **Play** (▶) | Game starts in valley; Hero spawns at Player Spawn with 0 errors | Screenshot | `interactive-gameplay/m9-play.png` | `NOT STARTED` | Overlaps `V09-M08` |
| `A15-10` | Desktop Play welcome, Waterfall Overlook victory & clean Stop | Desktop Editor Play (`$W\project`) | `A15-9` running | Wait ~1 s, walk Hero to **Waterfall Overlook**, verify Victory, press **Stop**, close editor **without saving** | Web-edited welcome appears at ~0.5 s for 5 s; `[ ] Reach the Waterfall Overlook` → `[x]` + **Victory**; **Stop** restores scene unchanged (`Saved`) | Screenshot | `interactive-gameplay/m10-victory.png` | `NOT STARTED` | Compare with `evidence/a15/vj3-desktop-runtime-1280x720.png` |

### 2.4 A15 Web Studio Checks — Independently Verifiable vs. `D-W1` Blocked

*Launch: `cd engine-babylon; npm run dev` → Chrome `http://localhost:5173/editor.html`. **Do not press Save in Web Studio.***

#### Independently Verifiable Today (`NOT STARTED`)

| Check ID | Description | Application / Environment | Preconditions | Exact Owner Action | Expected Outcome | Evidence Required | Evidence Filename Suggestion | Acceptance Status | Notes / Limitations |
|---|---|---|---|---|---|---|---|---|---|
| `A15-8a` | Web Studio scene-JSON lookout, ownership & welcome rule | Chrome Web Studio (`editor.html`) | `$W\project\scenes\reference-valley.json` opened via `Open…` | Select **`Scouts Lookout`**; open `Players` and `Rules` | Pos `(-1760, 352.2, 1760)`, Owner = `Mountain Scouts`, `Valley Welcome` text matches `A15-4` | Screenshot | `web-studio/m8-web-scenario.png` | `NOT STARTED` | Independently verifiable because all 3 live in scene JSON |
| `A15-9w` | Web Studio Play starts cleanly | Chrome Web Studio (`editor.html`) | `A15-8a` open | Press **Play** in Web Studio | Enters Play (`"Playing. Click the view and use the game's keys."`) with 0 errors | Screenshot | `web-studio/m9-web-play.png` | `NOT STARTED` | Independently verifiable today |
| `A15-10w` | Web Studio Play welcome, Waterfall Overlook victory | Chrome Web Studio (`editor.html`) | `A15-9w` running | Wait ~1 s, walk Hero to **Waterfall Overlook** | Web-edited welcome message appears; reaching overlook completes objective and triggers **Victory** | Screenshot | `web-studio/m10-web-victory.png` | `NOT STARTED` | Independently verifiable today |

#### Blocked by `D-W1` Until `WEB-003` (`BLOCKED`)

| Check ID | Description | Application / Environment | Preconditions | Exact Owner Action | Expected Outcome (Current `D-W1` Reality) | Evidence Required | Evidence Filename Suggestion | Acceptance Status | Notes / Limitations |
|---|---|---|---|---|---|---|---|---|---|
| `A15-7` | Open project folder & verify `project-manifest.json` in Web Studio | Chrome Web Studio (`editor.html`) | Vite dev server running | Click `Open…` → choose `$W\project\scenes\reference-valley.json` | Scene JSON opens, but no folder picker exists, `project-manifest.json` is not read/verified, and assets load from bundled `public/` | Screenshot documenting `D-W1` state | `web-studio/m7-web-open.png` | **`BLOCKED`** | **Blocked by `D-W1`** until `WEB-003` integrates browser folder/manifest loading. Do not mark PASS. |
| `A15-8b` | Project-local raised meadow `.terrain` & carved wall `.gltf` in Web Studio | Chrome Web Studio (`editor.html`) | `A15-7` open | Inspect meadow under `Scouts Lookout` and `Main Valley Cottage Back Wall` | **Expected `D-W1` consequence:** meadow is not raised (box floats ~20 u) and `models/edited/Cottage wall carved.gltf` is missing/placeholder | Screenshot documenting `D-W1` consequence | `web-studio/m8-web-terrain-wall.png` | **`BLOCKED`** | **Blocked by `D-W1`** until `WEB-003` loads project-relative assets. Record any unrelated failure separately. |
| `A15-WEB-SAVE` | Browser save with `project-manifest.json` revision update | Chrome Web Studio (`editor.html`) | `A15-7` open | **Do not execute Save** during walkthrough | Browser UI has no manifest-aware save; File System Access API would overwrite JSON without updating `project-manifest.json` | None (do not press Save) | *(N/A — blocked)* | **`BLOCKED`** | **Blocked by `D-W1`** until `WEB-003` implements manifest-updating browser save. |

---

## 3. Five Upgraded Gameplay Samples — Individual Owner Acceptance Records

*Automated 90-frame live GPU smoke tests and Jolt headless tests passed (see §5), but interactive gameplay remains **`NOT STARTED`** / **`NOT TESTED`** until the owner plays each sample and fills in every row below.*

### 3.1 `CART-SAMPLES-M1` — `assets/samples/action-rpg-valley-3d.json`
- **Launch:** `.\gradlew.bat :engine-desktop:run --args="--scene samples/action-rpg-valley-3d.json"` *(or Desktop Editor → Open → Play)*
- **Controls & Goal:** `WASD`/arrows move, `Shift` walk, `Space` jump, `F` attack, `Q`/`E` camera orbit; inspect 4 Medieval buildings (`House A`, `Tavern`, `Tower A`, `Windmill`) & wildlife; reach Gold Chest goal.
- **Evidence Folder:** `cart-samples-m1/` (suggested: `cart-samples-m1/play-valley-3d.png`)
- **Overall Status:** `NOT STARTED`

| Acceptance Criterion | Status (`NOT STARTED` / `PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Owner Notes |
|---|---|---|
| Sample loads successfully | `NOT STARTED` | |
| Expected scene and assets appear (Knight, 4 Medieval buildings, trees, wildlife, Gold Chest) | `NOT STARTED` | |
| Player / controllable entity behaves correctly (Idle/Walk/Run/Jump/Fall/Attack + `Shift` walk) | `NOT STARTED` | |
| Camera behaviour is correct (orbit `Q`/`E`, framing) | `NOT STARTED` | |
| Core interaction works (movement, attack, Gold Chest goal completion) | `NOT STARTED` | |
| No blocking runtime errors occur | `NOT STARTED` | |
| Known limitations documented (`TD-121` desktop-only animations; web copy stale) | `NOT STARTED` | |
| Screenshot or video evidence recorded (`cart-samples-m1/`) | `NOT STARTED` | |

### 3.2 `CART-SAMPLES-M2` — `assets/samples/action-rpg-iso-25d.json`
- **Launch:** `.\gradlew.bat :engine-desktop:run --args="--scene samples/action-rpg-iso-25d.json"`
- **Controls & Goal:** `WASD`/arrows move, `Shift` walk, `Space` jump, `F` attack; explore dungeon courtyard, Orc guards & CC-BY-3.0 Warrior statue; reach goal.
- **Evidence Folder:** `cart-samples-m2/` (suggested: `cart-samples-m2/play-iso-25d.png`)
- **Overall Status:** `NOT STARTED`

| Acceptance Criterion | Status (`NOT STARTED` / `PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Owner Notes |
|---|---|---|
| Sample loads successfully | `NOT STARTED` | |
| Expected scene and assets appear (Barbarian, dungeon courtyard, Orc guards, CC-BY-3.0 statue & credit) | `NOT STARTED` | |
| Player / controllable entity behaves correctly (12-clip transitions + `Shift` walk) | `NOT STARTED` | |
| Camera behaviour is correct (clear isometric framing, credits do not overlap objective) | `NOT STARTED` | |
| Core interaction works (navigation, attack, goal completion) | `NOT STARTED` | |
| No blocking runtime errors occur | `NOT STARTED` | |
| Known limitations documented (`TD-121` desktop-only animations; web copy stale) | `NOT STARTED` | |
| Screenshot or video evidence recorded (`cart-samples-m2/`) | `NOT STARTED` | |

### 3.3 `CART-SAMPLES-M3` — `assets/samples/third-person-yard-3d.json`
- **Launch:** `.\gradlew.bat :engine-desktop:run --args="--scene samples/third-person-yard-3d.json"`
- **Controls & Goal:** `WASD`/arrows move, `Shift` walk, `Space` jump, `F` shoot/attack, `Q`/`E` turn camera; navigate yard props & reach goal.
- **Evidence Folder:** `cart-samples-m3/` (suggested: `cart-samples-m3/play-yard-3d.png`)
- **Overall Status:** `NOT STARTED`

| Acceptance Criterion | Status (`NOT STARTED` / `PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Owner Notes |
|---|---|---|
| Sample loads successfully | `NOT STARTED` | |
| Expected scene and assets appear (Ranger, Prototype Bits walls, `Wall_Target` panels, crates, barrels) | `NOT STARTED` | |
| Player / controllable entity behaves correctly (Ranger animations incl. `attack: Shoot` + `Shift` walk) | `NOT STARTED` | |
| Camera behaviour is correct (third-person chase camera framing & `Q`/`E` turn) | `NOT STARTED` | |
| Core interaction works (movement, Shoot action, goal completion) | `NOT STARTED` | |
| No blocking runtime errors occur | `NOT STARTED` | |
| Known limitations documented (`TD-121` desktop-only animations; web copy stale) | `NOT STARTED` | |
| Screenshot or video evidence recorded (`cart-samples-m3/`) | `NOT STARTED` | |

### 3.4 `CART-SAMPLES-M4` — `assets/samples/platformer-profile-3d.json`
- **Launch:** `.\gradlew.bat :engine-desktop:run --args="--scene samples/platformer-profile-3d.json"`
- **Controls & Goal:** `WASD`/arrows run, `Shift` walk, `Space` jump across colored Platformer Pack stepping stones to green Goal Flag & Finish Sign arch; optionally test falling off for Death + respawn.
- **Evidence Folder:** `cart-samples-m4/` (suggested: `cart-samples-m4/play-platformer-3d.png`)
- **Overall Status:** `NOT STARTED`

| Acceptance Criterion | Status (`NOT STARTED` / `PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Owner Notes |
|---|---|---|
| Sample loads successfully | `NOT STARTED` | |
| Expected scene and assets appear (Rogue, colored stepping stones, Goal Flag, Finish Sign arch) | `NOT STARTED` | |
| Player / controllable entity behaves correctly (Idle/Walk/Run/Jump/Fall/Land/Death + respawn) | `NOT STARTED` | |
| Camera behaviour is correct (chase framing across platforms) | `NOT STARTED` | |
| Core interaction works (solid Jolt platform collision, jumping, flag victory) | `NOT STARTED` | |
| No blocking runtime errors occur | `NOT STARTED` | |
| Known limitations documented (`TD-121` desktop-only animations; web copy stale) | `NOT STARTED` | |
| Screenshot or video evidence recorded (`cart-samples-m4/`) | `NOT STARTED` | |

### 3.5 `CART-SAMPLES-M5` — `assets/samples/first-person-range-3d.json`
- **Launch:** `.\gradlew.bat :engine-desktop:run --args="--scene samples/first-person-range-3d.json"`
- **Controls & Goal:** Look around, move (`WASD`), aim crosshair at the 3 Dungeon crates on the shelf (`Crate Left`/`Middle`/`Right`), fire (`Ctrl`/left click) to knock crates off the shelf; inspect range walls, CC-BY-3.0 service bay, Thin Zombie observer, and City Builder skyline.
- **Evidence Folder:** `cart-samples-m5/` (suggested: `cart-samples-m5/play-range-3d.png`)
- **Overall Status:** `NOT STARTED`

| Acceptance Criterion | Status (`NOT STARTED` / `PASS` / `FAIL` / `BLOCKED` / `NOT TESTED`) | Owner Notes |
|---|---|---|
| Sample loads successfully | `NOT STARTED` | |
| Expected scene and assets appear (Prototype Bits walls, 3 shelf crates, service bay, Thin Zombie, City skyline, both credit lines) | `NOT STARTED` | |
| Player / controllable entity behaves correctly (first-person movement & look) | `NOT STARTED` | |
| Camera behaviour is correct (first-person view & crosshair framing) | `NOT STARTED` | |
| Core interaction works (firing knocks `RigidBody3DComponent` crates off shelf cleanly) | `NOT STARTED` | |
| No blocking runtime errors occur | `NOT STARTED` | |
| Known limitations documented (both CC-BY-3.0 & courtesy credits preserved; desktop-only sample) | `NOT STARTED` | |
| Screenshot or video evidence recorded (`cart-samples-m5/`) | `NOT STARTED` | |

---

## 4. Existing Automated & Live-Smoke Evidence *(Separate from Manual Owner Acceptance)*

| Evidence Area | Status | Verified Result (Does NOT Replace Owner Acceptance) |
|---|---|---|
| **Java Test Suites** | **PASS** | 2026-12-14 targeted suites: `engine-render` 277/0, `editor-core` 763 (`TemplateProjectTest` rerun 6/0, 1 Windows POSIX skip), `editor-terrain` 102/0, `engine-desktop` 187/0, `editor-desktop` 310 (3 refreshed audit tables verified 24/0). Earlier full 24-module baseline (2026-12-08): 2,824 tests / 0 failures / 1 expected Windows POSIX skip. |
| **Web (`engine-babylon`) Tests** | **PASS WITH KNOWN LIMITATIONS** | `tsc --noEmit` 0 errors; Vitest **669/672** (3 verified pre-existing failures: `paletteEntry.test.ts`, `sceneBuilder.test.ts`, `terrain.test.ts`; 0 regressions); last clean-machine Playwright rerun: **7/7**. |
| **`CART-003` Morph-Target Safety** | **PASS** | `MorphTargetCompatibilityTest` 4/4 (all 208 Gobkit human models + valid `bow_withString.gltf`); 60-frame live GPU smoke test of `OfficeLady.glb` (0 crashes, exact diagnostic). |
| **Thumbnails & Original Assets** | **PASS WITH KNOWN LIMITATIONS** | **371/372** prefabs have real thumbnails (`Spawn Point.prefab` documented non-drawable exception); `record_original_assets.py --check` exit `0` (`525` originals). |
| **Five Upgraded Sample Smokes** | **PASS WITH KNOWN LIMITATIONS** | Deterministic generation + 90-frame live GPU smoke tests (0 errors) + inspected captures (`evidence/cartoon-assets/after-*-2026-12-14.png`). Interactive play remains `NOT STARTED`. |
| **A15 Automated Chain (`AUTO-1`–`AUTO-6`)** | **PASS (Headless / Smoke)** | `ValleyJourneyInteropTest` 2/2, `valleyJourney.test.ts` 2/2 (Node-only), desktop runtime & editor smoke captures on `vj3` (`evidence/a15/`). |
| **Performance Baseline (`TD-115`)** | **PASS (Automated)** | Controlled AC-power run: Reference Valley `11.73 ms` mean / `14.68 ms` p95 at `1280×720` default `MEDIUM` (within `≤ 16.7 / 20.0 ms` budget; `perfCompare` exit `0`). |

---

## 5. Owner Decision Register *(Blank — For Owner Completion Only)*

*Full context, consequences, dependencies, and recommendations are documented in [`v09-a15-owner-acceptance-follow-up.md`](v09-a15-owner-acceptance-follow-up.md) §6.*

| Decision ID | Topic | Owner Decision *(Blank)* | Date & Notes |
|---|---|---|---|
| `DEC-V09` | V09 Acceptance (`V09-M01`–`V09-M13` + supporting checks) | | |
| `DEC-A15` | A15 Acceptance & `D-W1` handling (options a / b / c) | | |
| `DEC-WORLD` | `WorldShell.Style.WORLD` retirement (`V09-M13` / `TD-112`) | | |
| `DEC-WALK` | Confirm `Shift` as `InputAction.WALK` (`TD-121`) | | |
| `DEC-WEB-TESTS` | Handling of 3 pre-existing `engine-babylon` Vitest failures | | |
| `DEC-NEXT` | Explicit authorisation of `PROD-003` and/or `WEB-003` (`TD-116`) | | |
| `DEC-GIT` | Explicit authorisation of any Git commit / branch operation | | |
