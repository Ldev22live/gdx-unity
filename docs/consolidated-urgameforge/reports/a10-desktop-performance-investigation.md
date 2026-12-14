# A10 — Desktop Performance Investigation (terrain slowdown, `V10-PERF-001`)

- **Date:** 2026-12-07 · **Agent:** Claude Code · **Branch:** `phase-12-3d-foundation` · **HEAD:** `460ada3` (unchanged).
- **Authorisation (owner, 2026-12-07):** start A10 by investigating why the terrain scenes got slower, without changing any budget, baseline or rendering code.
- **Status:** A10 **IN PROGRESS**. This investigation is done; the owner's budget decision and the V09 human walkthrough are still open. No code, budget or baseline was changed. Nothing was committed or pushed.
- **Machine and conditions:** owner laptop, Intel Iris Xe, Windows 11, on AC power at 100 % charge, power plan "Customized Peak". Chrome was closed and 5.0–5.8 GB of RAM was free during every measured run (gate: 4 GB).

## 1. Finding

**There is no per-frame regression.** The +52–97 % slowdown recorded at 19:00 (V10 report §9.2) does not reproduce under the conditions above.

The official comparison (`perfBaseline` on all 11 scenes, then `perfCompare` against `evidence/performance/baseline-windows.tsv`) finds **no frame-time regression in any scene**. Every 3D scene's frame time is at or below the 2026-11-18 baseline:

| Scene (1280 × 720) | Baseline 2026-11-18, mean / p95 ms | 19:00 today | **Now (18:00 UTC)** |
|---|---|---|---|
| `terrain-3d` | 5.27 / 6.68 | 8.02 / 10.72 | **4.65 / 5.68** |
| `action-rpg-valley-3d` | 5.05 / 6.29 | 9.14 / 12.39 | **4.99 / 6.38** |
| `reference-valley-64-3d` (no baseline row) | — | 18.16 / 25.24 | **11.73 / 14.68** |

**Reproducibility.** Measured in separate runs today, the unmodified copies and the original samples agree within 0.4 ms (`terrain-3d` 5.08 / 4.86 / 4.65; valley 5.52 / 5.14 / 4.99).

**What went wrong at 19:00.** The 19:00 frame times were inflated about 1.5–1.8× by machine conditions, not by the code. The cause cannot be established after the fact. 19:00 came after a long back-to-back sequence (desktop captures, several perf runs, the full Java suite), so thermal throttling of the integrated GPU is the most likely explanation; it is unproven.

**Only regression: first-frame time.** `perfCompare` still fails (exit 1) on first-frame time:
- `terrain-3d`: 459 → 587 ms (+28 %).
- `action-rpg-valley-3d`: 432 → 950 ms (+120 %).

This is a one-time cost when a scene starts (shader compilation and texture building), not a gameplay frame. Every other scene now reaches its first frame *faster* than at the baseline (for example `hopper-3d` 437 → 181 ms and `physics-mesh-3d` 747 → 316 ms).

## 2. Where the time goes (ablation)

**Method.** Copies of the two terrain scenes, each with one feature switched off in the scene data, were measured with `perfBaseline` (3 runs × 330 frames, medians), with terrain PBR on and off (`GDXUNITY_TERRAIN_PBR=0`). The copies are in the Git-ignored `assets/build/perf-ablation/`. No code was changed.

**Frame time, mean / p95 ms:**

| Variant | Terrain PBR on | Terrain PBR off |
|---|---|---|
| `terrain-3d` as shipped | 5.08 / 5.82 | 3.95 / 4.84 |
| `terrain-3d`, no Sun shadows | 4.27 / 4.94 | 3.01 / 3.62 |
| valley as shipped | 5.52 / 6.50 | 4.34 / 5.45 |
| valley, no fog | 5.32 / 6.17 | 4.31 / 5.14 |
| valley, no atmosphere | 5.16 / 5.97 | 4.08 / 5.01 |
| valley, no Sun shadows | 4.46 / 5.16 | 3.38 / 3.99 |

**Cost per feature** in these scenes:
- V03 terrain PBR splatting: about **1.1 ms** a frame.
- Sun shadows: about **0.8–1.1 ms**.
- The whole atmosphere (sky and fog together): about **0.4 ms**, of which fog is about 0.2 ms.

These are the visual features V03–V05 added. They fit within the old frame times because other costs fell.

**First frame (ms):**

| Variant | Terrain PBR on | Terrain PBR off |
|---|---|---|
| `terrain-3d` | 561 | 325 |
| `terrain-3d`, no shadows | 555 | 258 |
| valley | 969 | 860 |
| valley, no atmosphere | 926 | 685 |
| valley, no fog | 916 | 630 |

- **Terrain PBR** adds about **240–300 ms** to `terrain-3d`'s first frame: the one-time terrain texture atlas build and splat shader compile.
- **The valley's** first frame also depends on its atmosphere (sky) setup, but a single first frame is noisy (630–860 ms across variants with PBR off), so that split is approximate.

## 3. Options for the owner (`V10-PERF-001`)

1. **Accept and re-baseline (recommended).** Record a new `baseline-windows.tsv` from the full run of 18:00 UTC (`evidence/a10/a10-full-now.tsv`, measured under the conditions above). Frame times stay at or below the old baseline; the terrain scenes' first frames rise to 0.6–1.0 s.
   - Valley budget: suggested **16.7 ms (60 fps) mean and 20 ms p95 at 1280 × 720**. Measured 11.73 / 14.68 ms, about 30 % headroom.
2. **Reduce the terrain first-frame cost first** (for example by caching or building the terrain atlas off the first frame), then re-baseline. This is a rendering-code change and needs separate approval.
3. **Leave the baseline** and treat first-frame time as informational. `perfCompare` would keep failing on those two rows.

**Measurement protocol.** Whatever the choice, record performance on AC power, with Chrome closed and at least 4 GB free, before other heavy runs, and repeat any result that disagrees with the previous run before acting on it.

## 4. Commands (all exit codes checked)

| Command | Exit | Output |
|---|---|---|
| `./gradlew :engine-desktop:perfBaseline -PperfScenes=<6 ablation scenes> -PperfOut=.../a10-ablation-pbr1.tsv` | 0 | 17:45–17:48 UTC |
| Same with `GDXUNITY_TERRAIN_PBR=0`, output `a10-ablation-pbr0.tsv` | 0 | 17:48–17:51 UTC |
| `./gradlew :engine-desktop:perfBaseline -PperfScenes=samples/terrain-3d.json,samples/action-rpg-valley-3d.json,samples/reference-valley-64-3d.json -PperfOut=.../a10-samples-now.tsv` | 0 | 17:56–17:58 UTC |
| `./gradlew :engine-desktop:perfBaseline -PperfOut=.../a10-full-now.tsv` (all 11 scenes) | 0 | 17:59–18:04 UTC |
| `./gradlew :engine-desktop:perfCompare -PperfCurrent=.../a10-full-now.tsv` | 1 | First-frame regressions only (see §1) |

**Evidence:** `evidence/a10/` (the four TSVs above).

## 5. Remaining for A10

- The owner's decision on §3 (`V10-PERF-001`).
- The V09 human walkthrough (`V09-M01`..`M13`).
- The A09 human check `A09-M01`.

A10 is not complete and was not self-accepted.

## 6. Owner decision (2026-12-07): option 1

The owner chose option 1 ("yes"), recorded as `TD-115`:
- **New baseline:** `evidence/performance/baseline-windows.tsv` is now the 18:00 UTC run (`evidence/a10/a10-full-now.tsv`). The 2026-11-18 file is kept as `evidence/a10/baseline-windows-2026-11-18.tsv`. `./gradlew :engine-desktop:perfCompare -PperfCurrent=.../a10-full-now.tsv` exits 0 ("No regressions beyond 25 %").
- **Valley budget:** mean ≤ 16.7 ms, p95 ≤ 20 ms at 1280 × 720 (measured 11.73 / 14.68 ms).
- **Measurement protocol:** written into `specifications/performance-baselines.md`.

`V10-PERF-001` is closed. A10 still needs the V09 walkthrough (`V09-M01`..`M13`) and `A09-M01`.
