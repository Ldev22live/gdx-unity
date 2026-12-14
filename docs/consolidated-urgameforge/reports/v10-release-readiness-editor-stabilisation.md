# V10 — Release Readiness & Editor Stabilisation

- **Date:** 2026-12-07
- **Branch / HEAD:** `phase-12-3d-foundation` / `460ada3` at start and end (no commit, push, deploy or destructive Git operation)
- **Brief:** owner prompts of 2026-12-07 ("V10: Release Readiness & Editor Stabilisation" and its continuation). V10 follows the agent part of V09.
- **Status:** **IMPLEMENTED (automated) — PARTIAL evidence — AWAITING HUMAN REVIEW.** The save fixes and the workflow test are implemented and pass; performance is measured; part of the screenshot set and two Playwright specs were stopped by Claude Code for low system memory (§6). Not approved. The `WORLD` layout is kept.
- **Human checklist:** [`v09-v10-human-acceptance.md`](v09-v10-human-acceptance.md).

## 0. V09 findings (before any V10 change)

- There was no V09 report or evidence; V09 was listed NOT STARTED. The agent part was done first: [`v09-visual-functional-performance-acceptance.md`](v09-visual-functional-performance-acceptance.md).
- Java: forced full rerun 2,774 tests, 0 failures, 1 expected skip (the status documents' 2,756 was stale).
- Web: `tsc` clean; Vitest 612/613 (known issue #12, a stale recorded fixture, diagnosed).
- Performance: first measurement invalid (two stray Vite dev servers, each a full CPU core).
- No human walkthrough of V01–V09; nothing signed off.

## 1. Workflow audit (brief §3–4)

| Area | Finding | Action |
|---|---|---|
| Terrain file save | `TerrainLibrary.save` overwrote the `.terrain` file in place on every stroke, undo and redo; a crash or full disk mid-write left a truncated terrain | **Fixed** (§2.1) |
| Scene save without a manifest | `EditorState.saveSceneToFile` overwrote the scene in place; manifest projects already saved atomically through `LocalProjectStore` | **Fixed** (§2.1) |
| Save under the shared contract (TD-106) | **Any scene text with `:` `*` `?` `"` `<` `>` or `\|` (e.g. a rule message "Quest: find the key") made the project-store save fail on Windows**: the asset inventory reads every scene string as a possible path and `Path.resolve` threw `InvalidPathException`. Found by the new workflow test | **Fixed** (§2.2) |
| Missing / invalid scene | `SceneFileController.openFile` already catches and reports; the open scene stays | Covered by new tests |
| Terrain vs scene save | A stroke writes the `.terrain` at once; closing without saving the scene keeps terrain edits while the status bar shows Unsaved; until the next scene save, reopening a manifest project notes the terrain as MODIFIED (it still opens) | **Documented** (existing TD-082 design) |
| Test coverage | The valley test did not check terrain or ownership after reopen, nor object add/move/rotate/delete, asset-drawer placement or a new player | **Added** `V10EditorWorkflowTest` (§2.4) |
| Measuring at 1920 × 1080 | The game runtime window was fixed at 1280 × 720 | **Added** testing aid `GDXUNITY_GAME_WINDOW` (§2.3) |

## 2. Changes

### 2.1 Atomic writes
- New `engine-core` `io.AtomicFiles.writeString(Path, String)`: temporary file in the target's folder, then a move over the target (`ATOMIC_MOVE`, falling back to a replacing move where the file system cannot rename atomically); the temporary file is always removed. Desktop editor paths only.
- `TerrainLibrary.save` uses it for files on disk; classpath/internal files keep LibGDX's refusal. A failure is a `GdxRuntimeException` naming the terrain; the previous file is unchanged.
- `EditorState.saveSceneToFile` uses it.

### 2.2 Text the file system cannot name
- `ProjectPaths.resolve` (contract) turns `InvalidPathException` into the existing `UnsafePathException`; every caller already handles it (`AssetInventory.verify` → `UNSAFE_PATH` finding; `LocalProjectStore` refuses the path).
- `AssetInventory.enqueue` resolves inside its `try`, so such text is skipped as "not a project path".
- Text rules unchanged on both clients (`checkText`; `checkPath` in `engine-babylon/src/project/contract.ts`).

### 2.3 Testing aid: game window size
- `DesktopLauncher`: `GDXUNITY_GAME_WINDOW=<w>x<h>` (≥ 320 × 240) opens the game window at that size; unset keeps 1280 × 720; a malformed or too small value is refused with the variable's name. `DesktopLauncher.java` already held uncommitted V03/V04 changes; this edit adds only the constants, `windowSize(String)` and its use in `configuration(...)`.

### 2.4 Tests added (each fails without its change)

| Module | Test | Shows |
|---|---|---|
| engine-core | `AtomicFilesTest` (3) | replaces with no temporary file left; creates folders; a failed move leaves what was there |
| engine-terrain | `TerrainFilesTest` (+2) | a hard link to the old file keeps the old bytes (an in-place write changes both); a failed save names the terrain |
| editor-core | `EditorStateTest` (+3) | atomic scene save (hard link); missing and invalid scenes refused, open scene kept |
| editor-core | `ProjectContractTest` (+2) | a scene whose text holds `: \| ? < > *` saves under the contract with only real assets listed; such text is an unsafe path, never a crash |
| engine-desktop | `DesktopLauncherWindowSizeTest` (3) | default when unset; `1920x1080`, `1366X768`; malformed and too small refused |
| editor-desktop | `V10EditorWorkflowTest` (2) | brief §3 end to end on the Reference Valley (below); missing/invalid scenes refused with one error each, open world kept |
| engine-babylon | `e2e/v10Captures.spec.ts` (1) | web captures with a check per panel; **did not complete** (§6) |

`V10EditorWorkflowTest.shouldCarryEveryEditFromANewValleyProjectThroughSaveReopenAndPlay`: new project from the valley template → raise and paint the meadow → place a model through the asset drawer's Place in Scene path (on the ground, selected) → move and rotate the bridge (one `ChangeTransformCommand`) → delete a fern → change the lake's opacity (`ModifyComponentPropertyCommand`) → add a player, assign the outbuilding, edit the welcome message (with a colon) → undo all, redo all → save (manifest offered once, accepted, saved as a contract revision, no error) → reopen in a new editor: entity count, placed model, deleted fern, bridge position and 35° yaw, opacity, three players, ownership, rule text, every terrain height, same saved text → Play (real Jolt): placed model, no fern, moved bridge, ownership, every rule active, the saved message shown, the hero on the saved ground → Stop returns the scene unchanged.

### 2.5 Fixture refresh (known issue #12, owner-authorized 2026-12-07)

`fixtures/contract-v1/interop/v1-valley-web` re-recorded with `UPDATE_INTEROP=1` (web step v1), then `v2-valley-desktop` with `GDXUNITY_UPDATE_INTEROP=1` (`ValleyRoundTripInteropTest`); both then verified without the flags. No test code or expected value changed.

Old → new diff (old copies kept outside the repository for review):

| File | Change |
|---|---|
| `v1-valley-web/scenes/reference-valley-64-3d.json` | byte-identical |
| `v2-valley-desktop/scenes/reference-valley-64-3d.json` | byte-identical |
| `v1-valley-web/terrains/ReferenceValley64.terrain` | heights: 0 points changed; paint weights: 71 grid points changed, all in one patch x 14–24, z 7–15; other fields unchanged |
| `v2-valley-desktop/terrains/ReferenceValley64.terrain` | same 71 points, same patch; heights unchanged |

Why it is correct: outside the web step's meadow edit (grid 2–18 × 46–62), the **new** fixtures equal the shipped `assets/terrains/ReferenceValley64.terrain` exactly (0 paint points, 0 heights differ), while the **old** fixtures differed from it in exactly those 71 paint points. The fixtures were recorded (2026-12-06 12:02) before the valley terrain was regenerated (12:26); the meadow edit itself, which the test asserts, is unchanged. The test now records what the current shipped valley produces.

## 3. Commands and results

| Command | Exit | Result |
|---|---|---|
| `./gradlew test --rerun --continue` (V09 baseline) | 0 | 2,774 tests, 0 failures, 1 skip |
| `./gradlew :editor-desktop:test --tests "*V10EditorWorkflowTest"` (before §2.2) | 1 | `Illegal char <:> at index 3: V10: the valley remembers` |
| `./gradlew test --continue` (all of §2.1, §2.2, §2.4 Java except the launcher test) | 0 | **2,786 tests, 0 failures, 0 errors, 1 skip** |
| `./gradlew :engine-desktop:test` (after §2.3) | 0 | 178 (+3), 0 failures |
| `UPDATE_INTEROP=1 npx vitest run test/v08ValleyRoundTrip.test.ts -t "step v1"` | 0 | 1 passed (rewrote v1) |
| `GDXUNITY_UPDATE_INTEROP=1 ./gradlew :editor-desktop:test --tests "*ValleyRoundTripInteropTest"` | 0 | rewrote v2 |
| `./gradlew :editor-desktop:test --tests "*ValleyRoundTripInteropTest"` (no flag) | 0 | 1/1 |
| `npx tsc --noEmit` | 0 | 0 errors |
| `npx vitest run` | 0 | **60 files, 613/613** |
| `npx playwright test` | — (stopped) | 5 passed (v05, v06, v07, v08 ×2); `v10Captures` and `worldJourney` stopped by Claude Code for low memory |

Java per module, V09 → V10: editor-core 691 → 696, editor-desktop 252 → 254, engine-core 61 → 64, engine-desktop 175 → 178, engine-terrain 50 → 52; every other module unchanged and passing. **Java total 2,789** (2,786 in the last full run + 3 launcher tests run per module). `editor-desktop` was not rerun as a whole after §2.3 (its `ValleyRoundTripInteropTest` was, against the new `engine-desktop`).

## 4. Performance (V10 measurement, compared with V09)

### 4.1 Conditions and validity
- Same method as the Windows baseline (`perfBaseline`, 3 fresh runtimes per scene, 330 frames, first 30 unmeasured, frame time to `glFinish`, default `MEDIUM`), same laptop.
- The two stray Vite servers were stopped (PIDs 38560, 31392; the user's note said they were stopped, but both were still running at 10:00 and were stopped by the agent under the earlier authorization). Before the run: CPU 47 %, 1.7 GB RAM free; still open: AdobeCollabSync (~10 % of all CPU), three Visual Studio instances, Chrome, an Angular `ng serve` (another project, not touched). Free RAM stayed between 1.1 and 2.3 GB.
- **Frame times are valid and comparable:** scenes whose code did not change since the baseline now match it (`platformer-2d` 1.63 vs 2.00 ms, `tilemap-platformer-2d` 1.84 vs 1.90, `hopper-3d` 2.47 vs 2.44).
- **Parse, start and first-frame times are not comparable:** they are still 1.5–3× the baseline for unchanged 2D scenes; with 1–2 GB of RAM free, loading is disk- and memory-bound. They are recorded, not judged.
- The V09 first measurement (§4 of the V09 report) is **invalid** and is not used.

### 4.2 Baseline scenes (1280 × 720), frame times in ms

| Scene | Baseline 2026-11-18 mean | V10 mean | V10 p50 | V10 p95 | V10 max | `perfCompare` |
|---|---:|---:|---:|---:|---:|---|
| platformer-2d | 2.00 | 1.63 | 1.46 | 2.69 | 6.95 | frames OK |
| tilemap-platformer-2d | 1.90 | 1.84 | 1.50 | 3.48 | 18.40 | frames OK |
| hopper-3d | 2.44 | 2.47 | 2.13 | 3.87 | 12.75 | OK |
| racing-3d | 6.36 | 8.96 | 6.95 | 17.16 | 39.71 | mean +41 %, p95 +107 % |
| landscape-3d | 3.70 | 5.08 | 3.20 | 10.56 | 69.96 | mean +37 %, p95 +128 % |
| materials-3d | 4.45 | 5.93 | 4.65 | 13.80 | 39.72 | mean +33 %, p95 +152 % |
| humanoid-animations-3d | 3.56 | 4.68 | 3.45 | 9.00 | 54.45 | mean +31 %, p95 +51 % |
| physics-mesh-3d | 3.20 | 5.35 | 3.28 | 17.55 | 79.04 | mean +67 %, p95 +324 % |
| terrain-3d | 5.27 | 8.79 | 6.36 | 23.27 | 59.84 | mean +67 %, p95 +248 % |
| action-rpg-valley-3d | 5.05 | 8.26 | 7.31 | 13.90 | 39.82 | mean +64 %, p95 +121 % |
| Large (1025 × 1025) | 14.89 | 23.78 | 21.98 | 39.52 | 55.64 | mean +60 %, median +90 % |

`perfCompare` exit 1. The baseline predates V03–V05 (PBR terrain splatting, unified lighting and shadows, sky, water), which every 3D scene with terrain or lights now draws; the V03/V04 reports measured those milestones against their own preflights, not against this file. Whether these increases are accepted costs or regressions is **the owner's decision**; the baseline file was **not** replaced.

### 4.3 Reference Valley (`samples/reference-valley-64-3d.json`), 3 runs each

| Window | Mean ms (FPS) | p50 ms | p95 ms (FPS) | Worst frame ms (median of runs / worst run) | Per-run means | First frame ms |
|---|---:|---:|---:|---:|---|---:|
| 1280 × 720 | **23.35 (42.8)** | 20.62 | **39.77 (25.1)** | 122.03 / 134.04 | 23.35, 20.63, 25.79 | 8,574 (not comparable) |
| 1920 × 1080 requested | **25.89 (38.6)** | 24.00 | **40.37 (24.8)** | 88.69 / 106.19 | 28.82, 24.26, 25.89 | 7,922 (not comparable) |

The 1920 × 1080 run requested that window size on a 1920 × 1080 display; the actual framebuffer size was not captured (the capture that would show it was stopped, §6), so treat the second row as "the largest window this display allows". The V09 (invalid) valley mean was 23.00 ms, close to V10's: the valley is GPU-bound, which is why the CPU load did not show there. **No budget is proposed**; the roadmap's "30+ FPS interactive" aim is met by the mean at both sizes and not by the p95 at either.

### 4.4 Not measured
Editor frame times; native memory; the web player on a real GPU (headless Chromium uses SwiftShader).

## 5. Desktop and web consistency

| Area | Desktop | Web | Same project data |
|---|---|---|---|
| Project paths | `checkText` rules; names the OS cannot hold are unsafe (Windows), never a crash | `checkPath`, same text rules | Yes |
| Scene save | Atomic (contract store and plain saves) | Download / project store (TD-106) | Yes |
| Terrain save | Atomic, on every stroke | Explicit Save Terrain | Same `.terrain` v1; different moment of writing |
| Valley round trip | `ValleyRoundTripInteropTest` | `v08ValleyRoundTrip.test.ts` | Yes, both pass after §2.5 |
| Terrain palette | 6 surface swatches (`v10-01`) | 6 + an "A" (Auto) swatch (`v10-11`) | Same surfaces in the file |
| Header after opening the sample | "Untitled" (opened as a copy; the original stays read-only) | "Reference Valley (64x64)" | — |
| Look | V03–V05 PBR | V08 approximations (V08 report §4) | — |
| Players, Rules, Play | Present (`v10-04`) | Present (`v10Captures` checks them; run stopped) | Yes (rule trace fixtures, TD-109) |

## 6. Evidence and what was stopped

Captures in [`../evidence/v10/`](../evidence/v10/), each inspected:

| File | Shows |
|---|---|
| `v10-01-editor-terrain-paint-1280x720.png` | Studio, Terrain Paint, brush size/strength/falloff, 6 material swatches, `64 × 64` in the status bar |
| `v10-02-editor-object-inspector-1280x720.png` | Main Valley Cottage selected: gizmo, Transform, Box Collider 3D |
| `v10-03-editor-asset-drawer-1280x720.png` | Asset drawer: category tree (Vegetation, Trees, Bushes, Grass), type and licence filters, Dedup, pagination |
| `v10-04-editor-players-1280x720.png` | World Settings → Players: Valley Keepers, spawn, Add Player / Add Neutral |
| `v10-11-web-terrain-paint-1280x720.png` | Web Studio, Terrain Paint on the valley, sky and fog, shoreline water |

Observation on `v10-01`..`04`: the Layers, Assets and Console drawers were open from the layout saved in the user's settings (`%APPDATA%`), leaving the 3D view about a quarter of the window; V01's ≥ 70 % figure is for collapsed panels. Not changed; listed for the human check.

**Stopped by Claude Code for low system memory (0.3 GB free) and not restarted, as its notice instructs:** desktop captures `v10-05` (Rules) onward — editor Play, the editor at 1920 × 1080, the runtime at 1280 × 720 and 1920 × 1080 — and Playwright's `v10Captures` (web inspector, assets, Players, Rules, Play: only `v10-11` written) and `worldJourney`. Playwright had overwritten six older evidence images (`v05-25`, `v06-15`, `v07-08`, `v08-01`, `v08-02`, `v08-05`); they were restored byte-for-byte from copies taken before the run. Leftover processes from the stopped jobs ended with `gradlew --stop` (one `taskkill` attempt was refused by the session's permission check).

## 7. Known limitations

- Screenshot set and Playwright incomplete (§6); restart needs the owner's go-ahead and more free memory.
- 3D frame times above the pre-V03 baseline (§4.2); budget decision open.
- Valley p95 above 33 ms at both sizes (§4.3).
- Parse/start/first-frame not comparable under the machine's memory pressure.
- Terrain edits are saved per stroke, independently of the scene's Saved state (documented).

## 8. Git

No `git add`, commit, push, reset, stash, branch change or deploy. HEAD `460ada3` before and after.

Changed or added by V10: `engine-core/.../core/io/AtomicFiles.java` (new), `engine-core/.../core/io/AtomicFilesTest.java` (new), `engine-terrain/.../TerrainLibrary.java`, `engine-terrain/.../TerrainFilesTest.java`, `editor-core/.../EditorState.java`, `editor-core/.../EditorStateTest.java`, `editor-core/.../project/contract/ProjectPaths.java`, `editor-core/.../project/contract/AssetInventory.java`, `editor-core/.../project/contract/ProjectContractTest.java`, `engine-desktop/.../DesktopLauncher.java` (already modified before V10; V10 adds only the window-size aid), `engine-desktop/.../DesktopLauncherWindowSizeTest.java` (new), `editor-desktop/.../V10EditorWorkflowTest.java` (new), `engine-babylon/e2e/v10Captures.spec.ts` (new), the re-recorded `fixtures/contract-v1/interop/v1-valley-web/terrains/ReferenceValley64.terrain` and `v2-valley-desktop/terrains/ReferenceValley64.terrain` (untracked V08 files), `docs/consolidated-urgameforge/evidence/v10/` (5 captures), this report, the V09 report, the human acceptance report and the status documents. Every other existing file was checked with `git status` before editing and had no uncommitted changes.

## 9. Clean-machine validation (the planned 19:00 run, executed early on owner request, 2026-12-07 15:24–16:20 SAST)

Run by Claude Code following the plan in `pre-v09-v10-static-performance-and-usability-audit.md` §7. HEAD is still `460ada3`; nothing was committed or pushed. No source file was changed by this run. The task-47 timer lives outside this session: if it still fires at 19:00 it will repeat these runs.

### 9.1 Preflight

Before starting, free RAM had risen from 1.19 GB to **5.58 GB** after the owner closed Chrome and other apps. During the runs it stayed between 5.2 and 6.0 GB. No Java, Gradle or Vite processes were left over; the only `node` processes were Claude Code's REA connector (about 10 MB each).

Backups (with sha256) were taken in the session scratchpad before any launch:
- `%APPDATA%\GdxUnity\workspace_layout*.json` and `viewport_layout.json`
- the evidence images that Playwright overwrites
- `v10-*.png`
- `baseline-windows.tsv`

All of them were byte-identical at the end; the two images Playwright overwrote (`alpha-a14/world-shell-1280x720-placed.png`, `v10-11`) were restored.

### 9.2 Performance (same method as §4; `baseline-windows.tsv` untouched)

**11 baseline scenes** (`engine-desktop/build/perf/current-1900.tsv`), mean / p95 in ms:

| Scene | Baseline 11-18 | V10 (starved) | 19:00 run |
|---|---|---|---|
| platformer-2d | 2.00 / 3.66 | 1.63 / 2.69 | 1.88 / 2.48 |
| tilemap-platformer-2d | 1.90 / 2.99 | 1.84 / 3.48 | 1.91 / 2.53 |
| hopper-3d | 2.44 / 4.06 | 2.47 / 3.87 | 2.76 / 3.89 |
| racing-3d | 6.36 / 8.29 | 8.96 / 17.16 | 6.88 / 8.90 |
| landscape-3d | 3.70 / 4.63 | 5.08 / 10.56 | 4.07 / 5.85 |
| materials-3d | 4.45 / 5.47 | 5.93 / 13.80 | 5.08 / 6.40 |
| humanoid-animations-3d | 3.56 / 5.96 | 4.68 / 9.00 | 3.86 / 5.30 |
| physics-mesh-3d | 3.20 / 4.14 | 5.35 / 17.55 | 3.41 / 4.54 |
| terrain-3d | 5.27 / 6.68 | 8.79 / 23.27 | 8.02 / 10.72 |
| action-rpg-valley-3d | 5.05 / 6.29 | 8.26 / 13.90 | 9.14 / 12.39 |

- With enough memory, most 3D scenes are back near the baseline, and first-frame times are now comparable (for example `materials-3d` 347 ms against 510 ms in the baseline).
- The real regressions, which `perfCompare` flags (exit 1, as designed when anything is more than 25 % worse), are the **terrain scenes**:
  - `terrain-3d`: mean +52 %, p95 +60 %, first frame +68 %
  - `action-rpg-valley-3d`: mean +81 %, p95 +97 %, first frame +192 %
- Smaller flags: `hopper-3d` median +35 %, `physics-mesh-3d` median +26 %, `landscape-3d` p95 +26 %, `tilemap-platformer-2d` parse +39 %, `terrain-3d` parse +31 %.

**Reference Valley**, 3 runs each (`valley-1900-*.tsv`), in ms:

| Variant | Mean | p50 | p95 | Max | First frame |
|---|---|---|---|---|---|
| 1280 × 720 (default) | 18.16 | 17.41 | 25.24 | 27.90 | 2,562 |
| `GDXUNITY_GAME_WINDOW=1920x1080` | 21.21 | 20.82 | 27.33 | 33.02 | 2,526 |
| `GDXUNITY_TERRAIN_PBR=0` | 14.78 | 14.07 | 21.59 | 24.73 | 2,167 |
| `GDXUNITY_RENDER_QUALITY=low` | 14.01 | 13.50 | 18.48 | 20.88 | 2,200 |
| `GDXUNITY_RENDER_QUALITY=high` | 18.15 | 17.40 | 24.75 | 28.12 | 2,540 |

The V10 run (§4.3) measured 23.35 / 39.77 ms at 1280 × 720. Under memory pressure it overstated the valley p95 by about 15 ms. Terrain PBR shading costs about 3.4 ms of the 18.2 ms mean, and `low` quality saves about 4 ms.

**Editor Profiler** (`GDXUNITY_EDITOR_PROFILER=1`, valley in the editor, last frame): Editor UI 1.20 ms (145 draw calls, 13,494 vertices); the full breakdown is in the run log.

### 9.3 Desktop captures (new files `evidence/v10/v10-1900-*.png`; older V10 captures untouched)

All runs used `--smoke-test` and exited 0. Every run except 01 used a scratch `APPDATA`, so the editor started from the first-run layout. Run 01 used the real settings with the drawer and Profiler aids, and **the real layout files stayed byte-identical**, which confirms the V10-003 W-1 fix against the owner's actual files.

| File | Content | Logged view share |
|---|---|---|
| `01-editor-saved-layout-profiler-1280x720` | Owner's saved Studio layout (Layers, Assets, Console open) and Profiler | 540 × 427 = **25.0 %** |
| `02-editor-clean-studio-1280x720` | Studio first-run layout | 915 × 598 = **59.4 %** |
| `03-editor-rules-1280x720` | World Settings → Rules | 59.4 %; the Objectives column is clipped ("Reach the W…") |
| `04-editor-play-1280x720` | Editor Play: objective shown, hero at Player Spawn | — |
| `05-editor-studio-1920x1080` | Studio at 1920 × 1080 | 1432 × 933 = 66.0 % |
| `06-editor-world-layout-1280x720` | WORLD layout | 1280 × 610 = 84.7 % |
| `07-runtime-1280x720` | Game runtime | 16.50 ms per frame (render stats) |
| `08-runtime-1920x1080` | Game runtime, `GDXUNITY_GAME_WINDOW=1920x1080` | 22.74 ms per frame |

PNG header sizes: the 1280 × 720 captures are **1280 × 720**. Both 1920 × 1080 requests (editor and runtime) produce a **1920 × 1055** framebuffer: a 1080-pixel-high window does not fit the screen work area at 125 % scaling.

### 9.4 Web

- `npx tsc --noEmit`: exit 0, no errors.
- `npx vitest run`: 60 files, **613/613**.
- Playwright (`e2e/v10Captures.spec.ts`, `e2e/worldJourney.spec.ts`, 3.3 min): `worldJourney` **passed**; `v10Captures` **failed** at line 45.
- **Cause of the `v10Captures` failure: a test bug, not a product bug.** The cottage *is* selected (Owner Valley Keepers, Box Collider 3D, `textbox "Name": Main Valley Cottage` in the page snapshot), but `toContainText` does not read input values. A fix is to assert `page.locator("#studio-properties").getByRole("textbox", { name: "Name" })` `toHaveValue("Main Valley Cottage")`. Not changed without approval, so web captures `v10-12`..`v10-16` are still missing.
- The Vite server stopped by itself; no stray `node` or `vite` processes remained.
- **Follow-up 2026-12-07 (owner-approved fix, test only):** line 45 of `e2e/v10Captures.spec.ts` now asserts the Name input with `getByRole("textbox", { name: "Name" })` and `toHaveValue("Main Valley Cottage")`. No application code changed. Rerun result: `npx playwright test e2e/v10Captures.spec.ts`, exit 1.
  - The inspector and asset drawer steps **passed**, and `v10-12-web-object-inspector-1280x720.png` and `v10-13-web-asset-drawer-1280x720.png` were written. Both were checked visually: v10-12 shows Main Valley Cottage selected (Name field, owner Valley Keepers, Transform, Box Collider 3D); v10-13 shows the asset drawer with its tiles open.
  - The run then **failed at line 62**, a second test bug outside the approved change. It expects the text "Player 1", but the valley's players are **Valley Keepers** and **Mountain Scouts**, and their names are also input values. The Players tab did open.
  - So `v10-14` (Players), `v10-15` (Rules) and `v10-16` (Play) are still missing. Line 65 (`toContainText("Valley Welcome")`) may have the same input-value problem.
  - `v10-11`, rewritten by the run, was restored from the backup; every backed-up evidence file is byte-identical.
- **Second follow-up 2026-12-07 (owner-approved, test only):** the Players and Rules assertions were fixed in the same way.
  - Player and rule names are `<input type="text">` elements created by `textInput(...)` in `src/editor/scenarioPanels.ts` (lines 100 and 152).
  - The changed assertions in `e2e/v10Captures.spec.ts`:
    - added helper: `` const nameInput = (name) => worldSettings.locator(`input[type="text"][value="${name}"]`) ``
    - Players: `toContainText("Player 1")` became `expect(nameInput("Valley Keepers")).toHaveValue("Valley Keepers")` and `expect(nameInput("Mountain Scouts")).toHaveValue("Mountain Scouts")`. "Player 1" was never in this scene; the valley's players are those two.
    - Rules: `toContainText("Valley Welcome")` became `expect(nameInput("Valley Welcome")).toHaveValue("Valley Welcome")`.
  - The Play step had no text assertion and was not changed. The final `expect(errors).toEqual([])` stays in place and passed.
  - A first attempt with `expect.poll` over `evaluateAll` timed out: the in-page evaluation waits behind slow SwiftShader frames. The values were present in the failure snapshot. It was replaced by the locator assertions above.
- **Result:** `npx playwright test e2e/v10Captures.spec.ts`, exit 0, **1 passed (5.9 min)**; `tsc --noEmit` 0 errors. No application code, layout or setting was changed.
- **Captures** (all 1280 × 720, checked visually):

| File | Content |
|---|---|
| `v10-12-web-object-inspector-1280x720.png` | Main Valley Cottage in Details |
| `v10-13-web-asset-drawer-1280x720.png` | Asset drawer with its tiles |
| `v10-14-web-players-1280x720.png` | World Settings → Players: Valley Keepers (spawn Player Spawn) and Mountain Scouts (spawn None), Add Player / Add Neutral |
| `v10-15-web-rules-1280x720.png` | World Settings → Rules: objective "Reach the Waterfall Overlook", rule 1 "Valley Welcome" (On, Once, Timer 0.5 s, Show message) |
| `v10-16-web-play-1280x720.png` | Play: objective overlay, hero at Player Spawn, status "Playing as Action RPG + 3D". **Observation for the owner:** the web status bar reads "No ground" during Play; the desktop Play capture (`v10-1900-04`) does not show it. Not investigated or judged. |

- `v10-11`, rewritten again by the run, was restored; every backed-up evidence file is byte-identical, and no `vite` or browser processes remain.
- **Web evidence for V10 is now complete** (`V10-EVID-001`).

### 9.5 Full Java suite

`./gradlew test --rerun --continue`: exit 0, run 13:59–14:10 UTC, fresh XML only. Result: **2,804 tests, 0 failures, 0 errors, 1 skipped** (the Windows POSIX test) across 24 modules.

| Module | Tests |
|---|---|
| editor-animation | 17 |
| editor-audio | 57 |
| editor-character | 10 |
| editor-core | 705 (1 skipped) |
| editor-desktop | 260 |
| editor-sculpt | 72 |
| editor-sprite | 66 |
| editor-terrain | 79 |
| editor-visualscript | 98 |
| engine-animation | 32 |
| engine-audio | 233 |
| engine-character | 19 |
| engine-core | 64 |
| engine-desktop | 178 |
| engine-material | 15 |
| engine-physics | 60 |
| engine-render | 234 |
| engine-scene | 278 |
| engine-sculpt | 90 |
| engine-sprite | 49 |
| engine-terrain | 52 |
| engine-vector | 20 |
| engine-visualscript | 107 |
| engine-web | 9 |

Against the earlier 2,789, the +15 are the V10-003 / V10-003-R tests (editor-core +9, editor-desktop +6). `gradlew --stop` was run afterwards.

### 9.6 Still open

- Owner decision `V10-PERF-001`, now on valid numbers: the terrain-scene regressions above and the valley budget (proposal for the owner: p95 ≤ 33 ms (30 FPS) at 1280 × 720 MEDIUM; the measured 25.2 ms meets it). The baseline was not re-recorded.
- The `v10Captures` spec fix and web captures `v10-12`..`16`.
- The human walkthrough `V09-M01`..`M13`, `V10-M01`..`M03` and `V10-003-M`. Nothing here is marked as human-accepted.

## 10. Owner approval

**V10 was approved by the owner on 2026-12-07** (instruction "approve v10", recorded by Claude Code). Individual results for the walkthrough rows `V10-M01`..`M03` were not recorded.

The approval does not decide `V10-PERF-001`, so no budget was set and `baseline-windows.tsv` was not re-recorded. These remain open follow-ups:
- `V10-PERF-001`
- `V10-003-M` (manual workspace-layout check)
- `V10-OBS-001` ("No ground" in web Play)

V09 is not covered by this approval. Nothing was committed or pushed.
