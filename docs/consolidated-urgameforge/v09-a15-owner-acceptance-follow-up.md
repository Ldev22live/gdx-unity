# urGameForge — V09 & A15 Owner Acceptance Follow-Up

| Field | Value |
|---|---|
| **Date Prepared** | 2026-12-14 |
| **Companion Walkthrough** | [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) |
| **Repository** | `gdx-unity` (`urGameForge`) |
| **Git Branch** | `phase-12-3d-foundation` |
| **Verified Git HEAD** | `aa37a5b` (`UI advances`, 2026-12-14 08:29:23 +0200; parent `460ada3` `Interrupted`) |
| **Current Gate Status** | **V09: NOT ACCEPTED (`PARTIAL — MANUALLY NOT VERIFIED`)** · **A15: NOT ACCEPTED (`READY FOR OWNER REVIEW — D-W1 OPEN`)** |

> **Scope & Honesty Rule:** This document supports the owner through the interactive acceptance process without implementing new functionality, altering tests/expectations, or granting automated acceptance. Every owner-gated item remains unmarked (`NOT TESTED`) until executed and signed off by the owner.

---

## 1. Verified Repository Checkpoint

Verified directly against Git and the filesystem on 2026-12-14:

| Item | Verified State | Notes / Discrepancies |
|---|---|---|
| **Git Branch** | `phase-12-3d-foundation` | Confirmed via `git branch --show-current`. |
| **Actual Git HEAD** | `aa37a5b` (`UI advances`) | Parent is `460ada3` (`Interrupted`). **Discrepancy preserved honestly:** [`project-status.md`](project-status.md) and [`agent-handover.md`](agent-handover.md) still cite `460ada3`. |
| **Working Tree** | `255` status entries: **`0` staged, `15` modified, `240` untracked** | Preserved untouched: 2026-12-14 `CART-003` fix, 232 recovered prefab thumbnails, 5 upgraded sample captures, `MorphTargetCompatibilityTest.java`, refreshed audit tables, [`docs/cartoon-asset-recovery-final-acceptance-report.md`](../cartoon-asset-recovery-final-acceptance-report.md), and [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md). |
| **V09 / A15 Documentation** | Present & unaccepted | Walkthrough prepared in [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md); source specs intact in [`reports/v09-v10-human-acceptance.md`](reports/v09-v10-human-acceptance.md), [`reports/a15-v09-acceptance-walkthrough.md`](reports/a15-v09-acceptance-walkthrough.md), [`reports/v09-visual-functional-performance-acceptance.md`](reports/v09-visual-functional-performance-acceptance.md), and [`reports/alpha-a15-cross-platform-journey.md`](reports/alpha-a15-cross-platform-journey.md). |
| **Manual A15 Captures** | `docs/consolidated-urgameforge/evidence/a15/manual/` **does not exist yet** | Confirms no owner walkthrough captures have been recorded yet. |
| **Automated & Runtime Evidence** | Intact | Java targeted suites (`engine-render` 277/0, `editor-core` 763 with `TemplateProjectTest` rerun 6/0 & 1 Windows POSIX skip, `editor-terrain` 102/0, `engine-desktop` 187/0, `editor-desktop` 310 with 3 audit tables verified 24/0; earlier 24-module baseline 2,824/0/1 skip); `engine-babylon` `tsc --noEmit` 0 errors, Vitest **669/672** (3 pre-existing failures, 0 regressions); `TD-115` controlled perf baseline (`11.73 ms` mean / `14.68 ms` p95); 5 × 90-frame sample GPU smoke captures + 60-frame `OfficeLady.glb` GPU smoke check; A15 desktop runtime/editor captures in `evidence/a15/`. |

---

## 2. Owner Walkthrough Execution Guide

Use [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) for the exact step-by-step actions and expected values. Below is the classification by interaction mode and a recommended 4-batch execution order to avoid RAM contention and repeated restarts.

### 2.1 Classification by Verification Mode

| Mode | Walkthrough IDs | What the Owner Actually Needs to Do |
|---|---|---|
| **Desktop Editor Interaction** | `V09-M01`–`V09-M09`, `V09-M13`, `A09-M01`, `V10-003-M`, `CART-PICKER-M`, `CART-003-M`, `A15-1`–`A15-6`, `A15-9`, `A15-10` | Launch `.\gradlew.bat :editor-desktop:run` (and `--args="--project $W\project"` for A15). Exercise template creation, terrain sculpt/paint, asset placement/gizmos, Properties/World Settings, Customize, Save/Reopen, Play/Stop, Export, workspace layout persistence, and Characters/Buildings pickers. |
| **Web Studio Interaction (Chrome)** | `V09-M10`, `V10-OBS-001`, `PRE5-W1`–`W8`, `A15-7` *(blocked `D-W1`)*, `A15-8a`, `A15-8b` *(blocked `D-W1`)*, `A15-9w`, `A15-10w` | Run `cd engine-babylon; npm run dev` and open `http://localhost:5173/editor.html` (and `?scene=reference-valley-64-3d.json`). Check visual parity, `1920→1024 px` resize, status bar (`64 × 64`, `WEB-001`, undo-to-saved), water/sky/waterfall polish, and A15 web steps (**do not press Save**). |
| **Windows DPI Scaling Testing** | `V09-M11` | Switch Windows Display Scale to **125%** and **150%**, open Reference Valley in Desktop Editor, and verify legibility, click targets, and dialog fit. |
| **Interactive Gameplay Testing** | `V09-M08`, `V09-M12`, `A15-9`/`A15-10`, `A15-9w`/`A15-10w`, `CART-SAMPLES-M1`–`M5` | Play Reference Valley to Waterfall Overlook victory (Desktop + Web), judge interactive smoothness on AC power at `1280×720` (`V09-M12`), and interactively play all 5 upgraded cartoon samples (`action-rpg-valley-3d`, `action-rpg-iso-25d`, `third-person-yard-3d`, `platformer-profile-3d`, `first-person-range-3d`). |
| **Screenshots / Captures Required** | `A15-1`–`A15-6`, `A15-9`, `A15-10`, `A15-7`, `A15-8a`, `A15-8b`, `A15-9w`, `A15-10w` *(plus optional captures on any V09 failure or `V09-M11` DPI issue)* | Save A15 captures to `docs/consolidated-urgameforge/evidence/a15/manual/` (`m1-open.png`, `m2-meadow.png`, `m3-lookout-owner.png`, `m4-welcome-rule.png`, `m5-carved-wall.png`, `m6-outbuilding-wall.png`, `m9-play.png`, `m10-victory.png`, `m7-web-open.png`, `m8-web-scenario.png`, `m8-web-terrain-wall.png`, `m9-web-play.png`, `m10-web-victory.png`). |
| **Covered by Existing Automated / Live-Smoke Evidence** *(No re-run required unless spot-checking; does NOT replace human sign-off)* | `AUTO-1`–`AUTO-6` (`vj1`–`vj4` contract chain, offline store, conflicts, version refusal, missing-asset hash checks, journal recovery), `CART-003` (208 Gobkit models + `OfficeLady.glb` 60-frame GPU smoke), original asset integrity (`525` originals), `371/372` thumbnails, Java targeted suites & 24-module baseline, Vitest `669/672`, Playwright `7/7`, `TD-115` controlled perf baseline (`11.73/14.68 ms`), 5 × 90-frame sample GPU smoke stills | Reference directly in §5 of the walkthrough; only re-run if you observe a discrepancy during interactive testing. |

### 2.2 Recommended 4-Batch Execution Order

1. **Batch A — Desktop Editor (V09 + Supporting + A15 Desktop):**
   - Run `V09-M01`–`V09-M09`, `V09-M13`, `A09-M01`, `V10-003-M`, `CART-PICKER-M`, and `CART-003-M`.
   - Copy `fixtures/contract-v1/interop/vj3-valley-desktop` to `$env:TEMP\a15-walkthrough\project` and run `A15-1`–`A15-6`, `A15-9`, `A15-10` (capture `m1`–`m6`, `m9`, `m10`; close without saving).
2. **Batch B — Desktop Game Runtime (Performance & 5 Upgraded Samples):**
   - Close Chrome/heavy apps, stay on AC power (≥ 4 GB free RAM).
   - Run `V09-M12` on `samples/reference-valley-64-3d.json`, then interactively play `CART-SAMPLES-M1`–`M5`.
3. **Batch C — Chrome Web Studio (V09 Web + Polish + A15 Web):**
   - Start `cd engine-babylon; npm run dev`.
   - Run `V09-M10`, `V10-OBS-001`, and `PRE5-W1`–`W8` on `editor.html?scene=reference-valley-64-3d.json`.
   - Run `A15-7`, `A15-8a`, `A15-8b`, `A15-9w`, `A15-10w` on `$W\project\scenes\reference-valley.json` (capture `m7`, `m8`, `m9-web`, `m10-web`; **do not press Save**). Stop Vite dev server afterwards.
4. **Batch D — Windows DPI & Decisions:**
   - Run `V09-M11` at 125% and 150% Windows Display Scaling.
   - Complete §8 of [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) and record decisions `DEC-V09`–`DEC-GIT` below.

---

## 3. V09 Acceptance Checklist (Tracking Mirror)

*Detailed actions, expected results, and PASS/FAIL/BLOCKED rules live in [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) §3.*

| ID | Summary | Mode | Current Status | Owner Result *(Blank)* |
|---|---|---|---|---|
| `V09-M01` | New Game → Reference Valley (64×64) template vs. target | Desktop Editor | `NOT TESTED` | |
| `V09-M02` | Terrain Sculpt & Paint (2 surfaces, 2 falloffs) + Undo/Redo | Desktop Editor | `NOT TESTED` | |
| `V09-M03` | Asset placement, Move/Rotate/Scale gizmos, Grid (`G`), Snap (`X`), Fit (`Home`/`F`) | Desktop Editor | `NOT TESTED` | |
| `V09-M04` | Lighting/Water/Shadow edits + `1280×720`/`1920×1080` layout & collapsed viewport share | Desktop Editor | `NOT TESTED` | |
| `V09-M05` | World Settings → Players ownership & Rules edit (`:` in message, `EDT-005`) | Desktop Editor | `NOT TESTED` | |
| `V09-M06` | Customize cottage wall (`Edit 3D Model`), save, Back to World | Desktop Editor | `NOT TESTED` | |
| `V09-M07` | Save, close, relaunch, reopen — full persistence | Desktop Editor | `NOT TESTED` | |
| `V09-M08` | Play → edited welcome → Waterfall Overlook victory → Stop restore | Desktop Play | `NOT TESTED` | |
| `V09-M09` | Export Game (Windows) and launch exported executable | Desktop Editor + Runtime | `NOT TESTED` | |
| `V09-M10` | Web Studio visual comparison & `1920→1024 px` resize *(noting `D-W1`)* | Web Studio | `NOT TESTED` | |
| `V09-M11` | Windows Display Scaling at 125% and 150% | Windows DPI | `NOT TESTED` | |
| `V09-M12` | Interactive frame rate smoothness on AC power vs. `TD-115` (`11.73/14.68 ms`) | Desktop Runtime | `NOT TESTED` | |
| `V09-M13` | Studio ↔ World switch & `WORLD` fallback retirement decision (`TD-112`) | Desktop Editor + Decision | `NOT TESTED` | |
| `A09-M01` | Unsaved Customize mesh edits close confirmation (Cancel / OK) | Desktop Editor | `NOT TESTED` | |
| `V10-003-M` | Divider persistence, Studio/World independence, Reset Workspace Layout | Desktop Editor | `NOT TESTED` | |
| `V10-OBS-001` | Web Play status bar displays `64 × 64` (not `"No ground"`) | Web Studio | `NOT TESTED` | |
| `CART-PICKER-M` | Characters/Buildings pickers (`371/372` thumbnails), preview, place, save/reopen | Desktop Editor | `NOT TESTED` | |
| `CART-003-M` | Optional UI check: 26 Gobkit 7-morph packs flagged in `Not supported` | Desktop Editor | `NOT TESTED` | |
| `PRE5-W1`–`W8`/`D1` | Web undo-to-saved, `WEB-001` notice, sun glow/disc, water ripples/Fresnel, waterfall spray/foam | Web Studio | `NOT TESTED` | |
| `CART-SAMPLES-M1` | Interactive play: `action-rpg-valley-3d.json` (Knight + 4 Medieval buildings) | Desktop Gameplay | `NOT TESTED` | |
| `CART-SAMPLES-M2` | Interactive play: `action-rpg-iso-25d.json` (Barbarian + courtyard + CC-BY-3.0 credit) | Desktop Gameplay | `NOT TESTED` | |
| `CART-SAMPLES-M3` | Interactive play: `third-person-yard-3d.json` (Ranger + Shoot + yard props) | Desktop Gameplay | `NOT TESTED` | |
| `CART-SAMPLES-M4` | Interactive play: `platformer-profile-3d.json` (Rogue + stepping stones + Death/respawn) | Desktop Gameplay | `NOT TESTED` | |
| `CART-SAMPLES-M5` | Interactive play: `first-person-range-3d.json` (crates off shelf + skyline + credits) | Desktop Gameplay | `NOT TESTED` | |

---

## 4. A15 Acceptance Checklist (Tracking Mirror)

*Detailed coordinates, expected text, and commands live in [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) §4.*

| Step | Platform | Summary | Required Capture (`evidence/a15/manual/`) | Current Status | Owner Result *(Blank)* |
|---|---|---|---|---|---|
| `A15-1` | Desktop Editor | Open `$W\project` cleanly (`64 × 64 · Saved`, 0 errors) | `m1-open.png` | `NOT TESTED` | |
| `A15-2` | Desktop Editor | Raised meadow (`+20`) flush under `Scouts Lookout` | `m2-meadow.png` | `NOT TESTED` | |
| `A15-3` | Desktop Editor | `Scouts Lookout` transform/size/color & `Owner = Mountain Scouts` | `m3-lookout-owner.png` | `NOT TESTED` | |
| `A15-4` | Desktop Editor | `Valley Welcome` web-edited message & 0 rule problems | `m4-welcome-rule.png` | `NOT TESTED` | |
| `A15-5` | Desktop Editor | `Main Valley Cottage Back Wall` → carved `.gltf` with `0.2` bulge | `m5-carved-wall.png` | `NOT TESTED` | |
| `A15-6` | Desktop Editor | `Village Outbuilding Back Wall` → original flat `wall.glb` intact | `m6-outbuilding-wall.png` | `NOT TESTED` | |
| `A15-9` | Desktop Play | Press Play (▶); Hero spawns cleanly | `m9-play.png` | `NOT TESTED` | |
| `A15-10` | Desktop Play | Web welcome → walk to Waterfall Overlook → Victory → Stop (`Saved`) | `m10-victory.png` | `NOT TESTED` | |
| `A15-7` | Web Studio | Open `$W\project\scenes\reference-valley.json` (no project folder/manifest) | `m7-web-open.png` | **`BLOCKED (D-W1)`** | |
| `A15-8a` | Web Studio | `Scouts Lookout`, `Mountain Scouts` Owner, and `Valley Welcome` text match | `m8-web-scenario.png` | `NOT TESTED` | |
| `A15-8b` | Web Studio | Meadow not raised & carved wall missing/placeholder (`D-W1` consequence) | `m8-web-terrain-wall.png` | **`BLOCKED (D-W1)`** | |
| `A15-9w` | Web Studio Play | Press Play in Web Studio | `m9-web-play.png` | `NOT TESTED` | |
| `A15-10w` | Web Studio Play | Web welcome → walk to Waterfall Overlook → Victory | `m10-web-victory.png` | `NOT TESTED` | |

---

## 5. `D-W1` / `WEB-003` Boundary & Exact Consequences

### 5.1 What `D-W1` Means in Today's Code

1. **No "Open Project Folder" UI in Web Studio:** `engine-babylon` only opens a shipped sample (`?scene=...`) or a single `.json` scene file via file picker.
2. **No `project-manifest.json` loading or verification in browser UI:** No browser UI code reads, validates, or updates `project-manifest.json`, revision IDs, or asset hashes.
3. **Bundled asset resolution only:** Terrains and 3D models are loaded from the Vite server's bundled `engine-babylon/public/` directory rather than from the selected project folder (`terrains/`, `models/edited/`).
4. **Library-only contract verification:** `parseManifest`, `verifyAssets`, and `nextManifest` in `engine-babylon/src/project/contract.ts` are implemented and verified in Node (`valleyJourney.test.ts` `2/2`), but are **not** integrated into the Web Studio UI.

### 5.2 Which A15 Web Steps Can Be Accepted Independently vs. Must Remain Open

| Category | Steps | Rationale |
|---|---|---|
| **Can be verified & accepted independently today** | **`A15-8a`**, **`A15-9w`**, **`A15-10w`** *(plus `V09-M10` visual/resize on shipped valley, `V10-OBS-001`, `PRE5-W1`–`W8`)* | Entity transforms, `Mountain Scouts` ownership, `Valley Welcome` rule text, and playable scenario victory all live inside the scene JSON and execute in the browser runtime independent of project-folder asset resolution. |
| **Must remain open / `BLOCKED (D-W1)` until `WEB-003`** | **`A15-7`** (open project folder & verify manifest), **`A15-8b`** (project-local raised `.terrain` & `models/edited/Cottage wall carved.gltf`), and **browser save with manifest revision update** | Requires `WEB-003` (`ProjectSource` abstraction + browser folder/manifest integration + project-relative asset loading) under `TD-116` Phase 2. **Do not start `WEB-003` until explicitly authorised by the owner.** |

---

## 6. Owner Decision Register

*No decision below has been made on the owner's behalf. Record your choice in the final column.*

| Decision ID | Current State | Consequences | Dependencies | Recommended Decision | What Remains Blocked | Owner Decision *(Blank)* |
|---|---|---|---|---|---|---|
| **`DEC-V09`** | **OPEN** — Agent part partial (`MANUALLY NOT VERIFIED`); `V09-M01`–`M13` and supporting checks unmarked. | Accepting closes the mandatory `V00`–`V09` visual transformation track; rejecting/deferring logs targeted fix items before release gate. | Completion of `V09-M01`–`M13` (+ supporting checks) by owner. | Accept V09 only after completing `V09-M01`–`M13` with acceptable results (or list specific defects to fix first). | `A10` closure, `A20` Unified Alpha gate, and formal `WORLD` retirement (`DEC-WORLD`). | |
| **`DEC-A15`** | **OPEN** — Automated `vj1`–`vj4` pass; Desktop journey ready for owner validation; Web Steps `A15-7` & `A15-8b` blocked by `D-W1`. | **(a)** Conditional acceptance records desktop journey validated + contract verified in code, moving `D-W1` cleanly into Phase 2 `WEB-003`; **(b)** Holding A15 open keeps A15 unaccepted until `WEB-003` finishes; **(c)** Updating A11/A12 roadmap wording clarifies web adapters are Implemented (not UI-integrated). | Completion of A15 Desktop (`1–6`, `9–10`) and Web (`8a`, `9w`, `10w`) steps. | **(a) + (c):** Accept A15 conditionally if Desktop `1–6`/`9–10` and Web `8a`/`9w`/`10w` pass, and track `D-W1` + `O1` as the explicit exit gate for `WEB-003`. | `A16` (Phase 3 UrConnex integration) and `A20` (Unified Alpha). | |
| **`DEC-WORLD`** | **OPEN** — `WorldShell.Style.WORLD` remains selectable via `Settings → Panels → Switch Studio / World Layout` (`TD-112`). | Retiring removes dual layout maintenance (`EDT-001`) in a future authorised cleanup; keeping preserves fallback safety at the cost of maintaining both layouts. | `V09-M13` check and `DEC-V09` acceptance. | Keep `WORLD` until `DEC-V09` is passed, then decide whether to retire it in Phase 1 cleanup. | `EDT-001` dual-layout removal. | |
| **`DEC-WALK`** | **OPEN** — `InputAction.WALK` is bound to `Shift` (`TD-121`, 2026-12-13) across the animated cartoon samples. | Confirming locks `Shift` as the walk modifier key; changing requires updating `InputAction.WALK` binding and sample help text. | Interactive feel during `CART-SAMPLES-M1`–`M4`. | Confirm `Shift` if walking feels natural during `CART-SAMPLES-M1`–`M4`. | Finalising `TD-121` control bindings. | |
| **`DEC-WEB-TESTS`** | **OPEN** — `engine-babylon` Vitest is **669/672** with 3 verified pre-existing failures (`paletteEntry.test.ts` 12 vs 7 clips; `sceneBuilder.test.ts` `CharacterAnimationComponent`; `terrain.test.ts` owner's `Valley.terrain` `waterLevel = 93.14575`); 0 regressions. | Updating expectations now restores `paletteEntry`/`terrain` tests (while `CharacterAnimationComponent` still needs web runtime support); deferring keeps the 3 known failures documented until `WEB-003`. | Owner confirmation of `Valley.terrain` `waterLevel` intent and `TD-121` web scope. | Defer test/runtime changes to `WEB-003` (keeping test expectations untouched during acceptance) unless you want `Valley.terrain` reconciled sooner. | Returning `engine-babylon` Vitest to 100% green (`672/672`). | |
| **`DEC-NEXT`** | **OPEN** — `PROD-003` (Desktop `ProjectStore` seam + `TD-116` manifest rules) and `WEB-003` (Web `ProjectSource` + browser `TD-106` open/save closing `D-W1`) are paused pending acceptance. | Authorises Phase 1/Phase 2 engineering work under `TD-116` in the chosen order. | `DEC-V09` and `DEC-A15` outcomes. | After `DEC-V09`/`DEC-A15`, authorise `PROD-003` and `WEB-003` sequentially (or in parallel on separate modules) per `TD-116`. | All Phase 1–2 production readiness engineering (`PROD-003`, `WEB-003`) and downstream Phase 3 (`A16`). | |
| **`DEC-GIT`** | **OPEN** — Working tree at HEAD `aa37a5b` holds `0` staged, `15` modified, `240` untracked files; no Git write operations performed. | Authorising a commit/checkpoint cleans the working tree before starting new engineering; leaving uncommitted preserves current reviewability. | Owner review of uncommitted 2026-12-14 work and acceptance records. | Hold commits until after your walkthrough, then explicitly authorise a clean checkpoint commit before starting `PROD-003`/`WEB-003`. | Any `git add`, `commit`, `push`, or branch operation. | |

---

## 7. Known Issues & Preserved Test Evidence

All verified results are preserved exactly as recorded without altering tests, expectations, or implementation:

- **`engine-babylon` Vitest:** **`669 / 672`** pass (`tsc --noEmit`: 0 errors); **3 verified pre-existing failures**, **0 regressions**:
  1. `test/paletteEntry.test.ts` — expects 7 pre-`TD-121` clips on `Knight (model).prefab` (now 12 merged clips).
  2. `test/sceneBuilder.test.ts` — reports `CharacterAnimationComponent` unsupported on web (`TD-121` desktop-only so far).
  3. `test/terrain.test.ts` — expects `waterLevel === null` on `Valley.terrain`, received `93.14575` from pre-existing owner edit.
- **Prefab thumbnails:** **`371 / 372`** (`232 / 233` missing recovered; `Spawn Point.prefab` remains the sole documented non-drawable marker exception; `Player.prefab` unmodified; `record_original_assets.py --check` exit `0` across `525` originals).
- **`CART-003` morph-target refusal:** **PASS** — `ModelAssets` and `ModelPreview` reject meshes exceeding 8 morph-target attributes / 16 vertex attributes cleanly with diagnostics and immediate disposal (`MorphTargetCompatibilityTest` `4/4` across all 208 affected Gobkit human models + valid `bow_withString.gltf`; 60-frame live GPU smoke test of `OfficeLady.glb` 0 crashes). Those 208 models remain intentionally unrendered rather than crashing.
- **Five upgraded cartoon samples:** **PASS WITH KNOWN LIMITATIONS** — `action-rpg-valley-3d`, `action-rpg-iso-25d`, `third-person-yard-3d`, `platformer-profile-3d`, and `first-person-range-3d` all pass deterministic regeneration, automated tests, and 90-frame live GPU smoke tests (0 errors; captures in `evidence/cartoon-assets/after-*-2026-12-14.png`). Interactive gameplay and editor picker walkthrough remain `NOT TESTED`; web copies in `engine-babylon/public/samples/` remain stale (Known Issue #23).
- **`O1` (Low):** `WEB_SUPPORTED` in `engine-babylon/src/project/contract.ts` omits `terrain-edit/1`, `atmosphere/1`, and profile capabilities (no current impact; bundle with `D-W1` in `WEB-003`).
- **Deferred / out-of-scope governance gates:** Cloud upload cancellation & large-asset limits (`A16`/`A21`), planar water reflections (post-A15), TeaVM `engine-web` (`GATE-001`), `A08` audio (`GATE-003`), UVSG v3 (`VS-D1`–`VS-D5`), and external UrConnex API (`GATE-004`).

---

## 8. Evidence Still Required to Close V09 & A15

1. **Completed Sign-Off Tables:** Filled `PASS` / `FAIL` / `BLOCKED` / `NOT TESTED` entries in §8 of [`v09-a15-owner-acceptance-walkthrough.md`](v09-a15-owner-acceptance-walkthrough.md) for `V09-M01`–`V09-M13`, supporting checks (`A09-M01`, `V10-003-M`, `V10-OBS-001`, `CART-PICKER-M`, `CART-003-M`, `PRE5-W1`–`W8`/`D1`), `CART-SAMPLES-M1`–`M5`, and all `A15` steps.
2. **A15 Manual Screenshots:** `m1-open.png`, `m2-meadow.png`, `m3-lookout-owner.png`, `m4-welcome-rule.png`, `m5-carved-wall.png`, `m6-outbuilding-wall.png`, `m9-play.png`, `m10-victory.png`, `m7-web-open.png`, `m8-web-scenario.png`, `m8-web-terrain-wall.png`, `m9-web-play.png`, `m10-web-victory.png` saved under `docs/consolidated-urgameforge/evidence/a15/manual/`.
3. **Human-Only Hardware Checks:** Windows 125%/150% DPI result (`V09-M11`) and interactive AC-power smoothness judgment (`V09-M12`).
4. **Recorded Owner Decisions:** Explicit owner entries for `DEC-V09`, `DEC-A15`, `DEC-WORLD`, `DEC-WALK`, `DEC-WEB-TESTS`, `DEC-NEXT`, and `DEC-GIT`.

---

## 9. Explicit Next-Step Dependencies

| Downstream Workstream | Blocked Until | Notes |
|---|---|---|
| **`PROD-003`** (Desktop `ProjectStore` seam + `TD-116` manifest rules) | `DEC-V09`, `DEC-A15`, and explicit `DEC-NEXT` authorisation | Phase 1 Desktop Production Readiness (`TD-116`). |
| **`WEB-003`** (Web `ProjectSource` + browser `TD-106` open/save closing `D-W1` & `O1`) | `DEC-V09`, `DEC-A15`, and explicit `DEC-NEXT` authorisation | Phase 2 Web Production Readiness (`TD-116`); also resolves `A15-7` & `A15-8b`. |
| **`A16`** (UrConnex cloud project persistence) | Phase 1 & Phase 2 completion (`PROD-003`, `WEB-003`) + external UrConnex OpenAPI (`GATE-004`) | Phase 3 (`TD-116`); `A21` remains paused. |
| **`A20`** (Unified Alpha / Standalone Production Release Gate) | `V09`, `A09`/`A10`, `A15`, human acceptance, `GATE-001`, `GATE-003` | Phase 4 (`TD-116`); zero AI dependency. |
| **`A18`–`A19`** (UrConnex AI Gateway & Staging Inbox) | Phases 1–4 accepted (`TD-116` Phase 5) | Strictly post-production; desktop `AI Assistant` stays disabled. |
| **`VS-M4`** (Visual Scripting UVSG v3) | Owner decisions `VS-D1`–`VS-D5` and explicit go-ahead | Runs beside V09; not started. |
| **Git Commit / Push / Branch Changes** | Explicit `DEC-GIT` authorisation | Prohibited without owner instruction (`AGENTS.md` §3). |
