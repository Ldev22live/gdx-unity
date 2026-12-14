# V09 — Visual, Functional & Performance Acceptance (agent part)

- **Date:** 2026-12-07
- **Branch / HEAD:** `phase-12-3d-foundation` / `460ada3` at start and end (no commit, push or destructive Git operation)
- **Machine:** the owner laptop named in the roadmap (§8): Intel i7-1165G7, Intel Iris Xe, 15.7 GB RAM, Windows 11 Pro 10.0.26300, 1920 × 1080 display
- **Status:** **PARTIAL — awaiting human walkthrough and owner sign-off.** V09 is a human acceptance milestone. This report holds what an agent can produce: a fresh full regression, the web checks, the performance method and the checklist for the owner. It does not approve anything and does not retire the `WORLD` layout (TD-112).

## 1. Acceptance criteria (roadmap `#v09`, §8)

| Criterion | Result | Evidence |
|---|---|---|
| Full 24-module Java suite green | **Met** | §2: 2,774 tests, 0 failures, 0 errors, 1 expected skip (forced `--rerun`, every module) |
| Babylon Vitest green | **Met after the fixture refresh** | 612/613 in this pass (known issue #12, §3); after the owner-authorized refresh on 2026-12-07: **613/613** (V10 report §2.5) |
| `tsc --noEmit` | **Met** | exit 0 |
| Playwright Chromium E2E | **Partial** | 5 specs passed (v05, v06, v07, v08 ×2); `worldJourney` and the new `v10Captures` were stopped by Claude Code for low memory (V10 report §6) |
| Side-by-side desktop and web captures of the valley | **Partial** | Desktop terrain, inspector, asset drawer, Players and web terrain at 1280 × 720 in `evidence/v10/`; Rules, Play, 1920 × 1080 and runtime captures stopped (V10 report §6) |
| Median & p95 frame times on owner hardware, 30+ FPS at 1280 × 720 | **Measured; budget not set** | First run (§4) **invalid**. Valid V10 measurement: valley mean 23.35 ms (42.8 FPS), p95 39.77 ms (25.1 FPS) at 1280 × 720; 25.89 / 40.37 ms at 1920 × 1080 requested (V10 report §4). The mean meets the 30+ FPS aim, the p95 does not; the owner sets the budget |
| 1920 × 1080, DPI scaling, browser resize | **Manually Not Verified** | §5 |
| Human walkthrough (sculpt/paint, place, ownership/rules, Customize, Play/Stop, save/reopen, export) | **Manually Not Verified** | §5 |
| Refresh A09/A10/A13–A15 evidence | **Partial** | Automated part refreshed by §2–3 and by the V10 workflow test; human part pending |
| Retire `WORLD` fallback | **Not done (by design)** | Only on owner sign-off |

## 2. Java regression (fresh)

Command: `./gradlew test --rerun --continue` (08:02–08:40), exit **0**. Every XML report is newer than the start of the run.

A first `./gradlew test --continue` reran nothing (every test task up to date), so its numbers could not be used: Gradle does not see tests that read `assets/` or `docs/` as inputs.

| Module | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| editor-animation | 17 | 0 | 0 | 0 |
| editor-audio | 57 | 0 | 0 | 0 |
| editor-character | 10 | 0 | 0 | 0 |
| editor-core | 691 | 0 | 0 | 1 (POSIX-only, Windows) |
| editor-desktop | 252 | 0 | 0 | 0 |
| editor-sculpt | 72 | 0 | 0 | 0 |
| editor-sprite | 66 | 0 | 0 | 0 |
| editor-terrain | 79 | 0 | 0 | 0 |
| editor-visualscript | 98 | 0 | 0 | 0 |
| engine-animation | 32 | 0 | 0 | 0 |
| engine-audio | 233 | 0 | 0 | 0 |
| engine-character | 19 | 0 | 0 | 0 |
| engine-core | 61 | 0 | 0 | 0 |
| engine-desktop | 175 | 0 | 0 | 0 |
| engine-material | 15 | 0 | 0 | 0 |
| engine-physics | 60 | 0 | 0 | 0 |
| engine-render | 234 | 0 | 0 | 0 |
| engine-scene | 278 | 0 | 0 | 0 |
| engine-sculpt | 90 | 0 | 0 | 0 |
| engine-sprite | 49 | 0 | 0 | 0 |
| engine-terrain | 50 | 0 | 0 | 0 |
| engine-vector | 20 | 0 | 0 | 0 |
| engine-visualscript | 107 | 0 | 0 | 0 |
| engine-web | 9 | 0 | 0 | 0 |
| **Total** | **2,774** | **0** | **0** | **1** |

The earlier status documents said 2,756; that total was stale by 18 tests.

## 3. Web checks

- `npx tsc --noEmit`: exit 0.
- `npx vitest run`: 60 files, **612 passed, 1 failed**. The failure is `v08ValleyRoundTrip.test.ts` step v1 ("the step now writes different bytes"), known issue #12. Diagnosis: the recorded fixture `fixtures/contract-v1/interop/v1-valley-web/terrains/ReferenceValley64.terrain` holds the web's meadow edit (heights differ only at grid 6–14 × 50–58, as intended) and older paint weights in one patch at grid 14–24 × 7–15; the shipped `assets/terrains/ReferenceValley64.terrain` was regenerated after the fixture was recorded (12:26 vs 12:02 on 2026-12-06). Heights outside the meadow are identical. Not a code regression.

## 4. Performance

Method: `docs/consolidated-urgameforge/specifications/performance-baselines.md`: `:engine-desktop:perfBaseline` (11 scenes, 3 fresh runtimes each, 330 frames, first 30 not measured, frame time to `glFinish`), then `:engine-desktop:perfCompare` against `evidence/performance/baseline-windows.tsv` (recorded 2026-11-18, before V03–V06). The game runtime window is 1280 × 720 (`DesktopLauncher.WINDOW_WIDTH/HEIGHT`) at the default `MEDIUM` quality. A second run measured the Reference Valley and the five V06 scenes.

**The valid measurement is in the V10 report §4** (taken after the two servers were stopped). **The first measurement below is not valid.** `perfCompare` failed (exit 1) on every scene, including `platformer-2d` and `tilemap-platformer-2d`, whose code did not change, and parse times (CPU only) were 2–3× the baseline. During the run the CPU was at 96 % with 2.1 GB of RAM free: two Vite dev servers left by earlier agent sessions (`engine-babylon`, ports 5191 and 5184, started 2026-11-25 and 2026-12-06) each kept a full core busy, beside several IDEs, Chrome and Defender. The numbers are kept below only as a record; they must not be used as a baseline. The owner authorized stopping the two servers and re-measuring on 2026-12-07; the result is in the V10 report.

| Scene (invalid run, under load) | Frame mean ms | p50 | p95 | First frame ms |
|---|---:|---:|---:|---:|
| samples/reference-valley-64-3d.json | 23.00 | 22.18 | 32.61 | 6,009 |
| samples/action-rpg-valley-3d.json | 9.38 | 7.86 | 19.63 | 3,318 |
| scenes/Large.json (1025 × 1025) | 26.75 | 25.74 | 37.35 | 3,054 |
| scenes/v06/v06-scene-a-forest-valley.json | 19.77 | 17.21 | 28.59 | 5,576 |
| scenes/v06/v06-scene-b-mountain-waterfall.json | 23.11 | 21.47 | 32.01 | 4,998 |
| scenes/v06/v06-scene-e-action-rpg.json | 23.99 | 19.94 | 37.82 | 6,644 |

Not measured by this method (as the spec says): editor frame times, native memory, the web player.

## 5. Human walkthrough checklist (owner, real GPU) — Manually Not Verified

The consolidated sheet with result columns, the measured numbers and the open decisions is [`v09-v10-human-acceptance.md`](v09-v10-human-acceptance.md). Run on the owner laptop, nothing else heavy open. Record PASS / FAIL with a note for each.

- `V09-M01` — Open the New Game gallery, pick **Reference Valley (64x64)**, Use as Template. The Studio layout opens on the valley in the isometric view; compare with `evidence/ui/urGameForge-target-2026-11-27.png`.
- `V09-M02` — Terrain: Sculpt (raise, lower, smooth) and Paint two surfaces with different falloff; Undo/Redo each.
- `V09-M03` — Objects and Assets: place a model from the asset drawer (Place in Scene), then move, rotate, scale and delete objects with the gizmos; check Grid (G), Snap (X), Fit (Home), Fit Selection (F).
- `V09-M04` — Properties: change a light, the lake's water preset and a model's shadow flags; the panel must not clip at 1280 × 720 or 1920 × 1080.
- `V09-M05` — World Settings: add a player, assign the outbuilding to it, edit the welcome rule's message; Rules shows no problems.
- `V09-M06` — Customize a cottage wall (Edit 3D Model), save it, Back to World.
- `V09-M07` — Save, close the editor, reopen the project: every change above is there.
- `V09-M08` — Play: the edited message shows, walk to the Waterfall Overlook, objective completes; Stop returns the scene unchanged.
- `V09-M09` — Export the game (Windows) and run it.
- `V09-M10` — Open the same project in the web editor (`editor.html?scene=…`), compare with the desktop at the same camera; resize the browser from 1920 to 1024 px.
- `V09-M11` — Windows display scaling 125 % and 150 %: the editor stays usable.
- `V09-M12` — Frame rate: game runtime on the valley at 1280 × 720 (target 30+ FPS, owner approves the budget).
- `V09-M13` — Decide whether the `WORLD` layout may be retired (TD-112).

## 6. Known limitations

- Screenshot set and Playwright incomplete (V10 report §6).
- 3D frame times above the pre-V03 baseline; budgets and baseline replacement are owner decisions (V10 report §4.2).
- The perf method measures only the game runtime; the editor and web player have no baseline.

## 7. Git

No `git add`, commit, push, reset, stash, branch change or deploy. HEAD `460ada3` before and after. The working tree held 247 modified or untracked paths before this work (list kept outside the repository). Files changed for V09/V10 are listed in the V10 report §8.


> **Update 2026-12-07 (Claude Code):** clean-machine evidence for this checklist (valid performance numbers, desktop captures `evidence/v10/v10-1900-01`..`08`, web and full-suite results) is in [`v10-release-readiness-editor-stabilisation.md`](v10-release-readiness-editor-stabilisation.md) §9. No human checklist item has been marked complete.
