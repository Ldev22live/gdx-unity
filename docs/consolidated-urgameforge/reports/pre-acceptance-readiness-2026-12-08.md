# Pre-acceptance readiness report — 2026-12-08 (for the 5pm session)

> **Checkpoint update (about 14:00).** Since the first version of this report:
> - **Cleanup:** Vite was confirmed stopped and port 5183 free. Each later Vite was stopped by its verified PID only; unrelated node processes were left alone. `asset-credits.txt` was restored to the committed version (the difference was ordering only).
> - **Sky reflection validated in a browser:** the Playwright `v05Water` spec passed.
> - **New feature, `V08-002` second ripple octave:** before and after captures were taken, followed by Playwright `v05Water` and the `v08Studio` valley-look test.
>
> The sections below are updated. Fresh evidence is in §2 and §10, and exactly what ran after the latest code change is in §5.

Agent: Claude Code. HEAD at start and end: `460ada3` (unchanged). **No commit, push, stash, reset, branch or other destructive Git operation was performed.** All changes are uncommitted. No item below is human-accepted: every look or behaviour on screen is **Manually Not Verified** until the owner checks it at 5pm.

## 1. Desktop features completed

No desktop (Java) code was changed by this session. The morning's desktop fixes were re-verified:

- `EDT-005` (compact STUDIO Rules panel) and `O2` (`--project` alone opens the project's start scene). Checked in a live desktop `--smoke-test` at 1280×720 on a scratch copy of the A15 project: exit 0, 0 errors; "Reach the Waterfall Overlook" fully visible. Capture: [`desktop-edt005-o2-rules-1280x720.png`](../evidence/pre-acceptance-2026-12-08/desktop-edt005-o2-rules-1280x720.png). The owner's `workspace_layout_studio.json`, the original A15 fixture and the scratch copy were all unchanged.
- `ENG-001`, `V08-003` and `V10-OBS-001`: the code is in place and covered by the full Java suite (§5).
- Position Z: already fixed by `V07-002`. `known-issues.md` updated.

## 2. Web features completed (all Implemented & Integrated; real-GPU look Manually Not Verified)

| Feature | Task | What it does |
|---|---|---|
| Undo/redo back to the saved state reads "Saved" | known issue (V08 report §5.2), web only | Each history state has an id. The editor is dirty when the current id differs from the one last saved. Terrain strokes are included. |
| Desktop-only notices | `WEB-001` | The Studio status note names water/waterfall features the web does not draw. Since the curtain foam landed, the valley has none left; planar reflections are named when a scene switches them on. It also names Java/Kotlin scripts that have no web version. The unsupported-component list pinned by the A15/V08 tests is unchanged (separate `BuiltScene.notDrawn`). |
| Sun disc and halo (perspective) | `V08-002` | Port of the desktop's `AtmosphereRenderer.drawProceduralSun`. |
| Warm sun glow band (isometric/orthographic) | `V08-002` | Port of the desktop's orthographic glow. |
| Water ripples, two octaves | `V08-002` | The desktop's ripple height as a normal map, at the desktop's tiling, scrolled with the flow. A second, finer and faster octave is mixed in the way the desktop does at its default MEDIUM quality (added at the ~14:00 checkpoint). |
| Water sky reflection | `V08-002` | The desktop `WaterPbrShader` Schlick Fresnel, with the sky tint chosen as in `SceneRenderer3D.updateWaterReflectionTint`. |
| Waterfall mist and splash spray | `V08-002` | Deterministic port of the desktop's `WaterfallParticles` (same hash), capped at 64 particles. |

## 3. Defects fixed

- **Web:** after undo or redo returned to the saved state, the editor still showed "Unsaved" (V08 report §5.2). Fixed on the web. The desktop keeps its conservative behaviour, because it sits in the gated `SceneFileController` seam.
- **Found and fixed during the work:**
  - The billboarded `SolidParticleSystem` threw when a scene had no active camera yet. It now only updates when a camera exists.
  - The first `WEB-001` design changed lists pinned by four tests. It was redesigned so that no pinned assertion changed.

## 4. Files changed (this session; full list in `agent-handover.md` §2)

**Changed in `engine-babylon/src`:**
- `editor/EditorModel.ts`
- `editor/EditorApp.ts`
- `main.ts`
- `project/contract.ts`
- `runtime/ScenePlayer.ts`
- `runtime/SceneBuilder.ts`
- `runtime/environmentLook.ts`

**New in `engine-babylon/src`:**
- `runtime/waterfallParticles.ts`

**Changed tests in `engine-babylon/test`:**
- `editorModel.test.ts` (+3)
- `contract.test.ts` (+1)
- `v08EnvironmentLook.test.ts` (+2, one later reworded for the reflection)

**New tests in `engine-babylon/test`:**
- `web001DesktopOnlyNotices.test.ts`
- `v08SunDisc.test.ts`
- `v08WaterRipples.test.ts`
- `v08WaterReflection.test.ts`
- `v08WaterfallSpray.test.ts`

**`engine-babylon/public/asset-credits.txt`:**
- Compared with the committed version: the same 16 lines, with three whole credit blocks in a different order and no text changed.
- Restored to the committed version, and it still matches after the latest Vitest and Playwright runs.
- The new order comes from the owner's uncommitted `assets/licenses/manifest.json`, which `scripts/sync-samples.mjs` follows. Any later `npm run dev` or `npm run build` will write the new order again. That is expected, not a defect.

**Docs:**
- `project-status.md`
- `todo-list.md`
- `feature-matrix.md`
- `known-issues.md`
- `agent-handover.md`
- `reports/a15-v09-acceptance-walkthrough.md` (AUTO-4 counts)
- `reports/v09-v10-human-acceptance.md` (new §5B)
- This report
- New evidence folder [`evidence/pre-acceptance-2026-12-08/`](../evidence/pre-acceptance-2026-12-08/) (13 agent captures)

**Evidence preservation:** the Playwright run overwrote six existing evidence images (`v05-25`, `v08-01`..`05`). They were restored byte for byte from a backup, and all 81 files were verified by checksum. The re-captures are kept only as `playwright-rerun-*` in the new folder.

## 5. Exact test counts

| Suite | Command | Result |
|---|---|---|
| Java, 24 modules | `gradlew test --continue` (before today's web changes; no Java changed afterwards) | exit 0; **2,824 tests: 2,823 passed, 0 failures, 0 errors, 1 expected skip** |
| TypeScript | `npx tsc --noEmit` (after the latest change) | **0 errors** |
| Vitest | `npx vitest run` (after the latest change, the waterfall curtain foam) | **654/654 passed, 67 files** (648 after the second octave; 645 after the sky reflection; 641/65 before it) |
| Playwright (Chromium) | `v05Water`, `v08Studio` (2), `worldJourney` | **4/4 passed**, 4.5 min, exit 0. Run before the water sky reflection. `v06Assets`, `v07ReferenceValley` and `v10Captures` were not run (about 2 GB RAM free; the runbook advises 4 GB). |

**After the sky reflection:** `v05Water` **1/1** (28 s).

**After the second ripple octave (latest code change):** `v05Water` **1/1** and `v08Studio` "the valley's look" **1/1** (2.3 min). About 0.6–1.5 GB RAM was free, so the full browser suite and the other `v08Studio` test were not run.

Every browser run overwrote existing evidence images. Each time they were restored byte for byte, all 81 files were verified by checksum, and the re-captures were kept as `playwright-after-*`.

**Tests run after the latest code change:** tsc, the full Vitest suite, `v05Water`, and the `v08Studio` valley-look test. **Java was not rerun:** no Java changed, and 2,824 is the earlier verified baseline. It does not validate any of today's web changes.

Earlier today, two Vitest timeouts (interop step 2, `v08ValleyRoundTrip` v1, at about 6 s) appeared under low memory. Both passed in isolation and in every full rerun since. Treat them as environment flakiness, not regressions.

## 6. Incomplete features

`V08-002` remainder. Each item needs a new shader or render pass:
- planar reflections of the scene, caustics, and the third ripple octave (the desktop draws it on HIGH quality only)
- the waterfall curtain's curved shape (its foam shading is now drawn)
- planar scene reflections: **deferred by the owner until after the A15 walkthrough** (decision 2026-12-08)
- weather, height fog and time of day
- texture-based terrain layers

Also: Playwright `v06`, `v07` and `v10` were not rerun today. On a high sun such as the valley's 51°, the sun disc is above the Studio camera's tilt range (see `PRE5-W4`).

## 7. Features blocked by owner decisions or gates (not implemented)

| Item | Blocked by |
|---|---|
| `EDT-001` | the WORLD layout retirement decision |
| `EDT-002` | deferred Post-Alpha |
| `EDT-004` | needs a project-format schema change |
| `PROD-003` (desktop ProjectStore) and `WEB-003` (web ProjectSource) | post-acceptance gates; `D-W1` stays open |
| TD-116 AssetInventory expansion | gated |
| TeaVM (`GATE-001`) | gated |
| A08 audio (`GATE-003`) | gated |
| A16 and A21 | gated |
| VS-M4 | needs a go-ahead |
| OPT-01..07 | proposed only |
| `DEBT-003` and `PROD-001` | need approval or other machines |
| Desktop undo-to-saved | gated `SceneFileController` seam |

The AI Assistant stays disabled (TD-112). No AI or provider work was done.

## 8. Desktop/web differences that remain visible

- **The web cannot open a project folder or manifest (`D-W1`).** The web uses `?scene=` samples or a file chosen on disk.
- **Water:** the web draws two ripple octaves (the desktop's default) and the Fresnel sky reflection. It draws no third (HIGH) octave, no planar reflections and no caustics.
- **Waterfall:** the web's curtain is straight with no foam shading (the spray is ported).
- **Atmosphere:** no weather, height fog or time of day on the web.
- **Terrain:** the web's terrain layers are procedural.
- **Scripts:** Java/Kotlin scripts run only on the desktop. The web names them.
- **Not drawn on the web:** `PostProcessVolumeComponent`, `TerrainPath` and `CircleCollider2DComponent`. The web names them.
- **Undo-to-saved:** "Saved" now returns on the web; the desktop stays "Unsaved" after undo.

## 9. Manual checks at 5pm

1. The existing runbook items, unchanged:
   - A15 walkthrough (with `D-W1` tracked for Phase 2)
   - `V09-M01`..`M13`
   - `A09-M01`
   - `V10-003-M`
   - the WORLD layout retirement decision
   
   See [`v09-v10-human-acceptance.md`](v09-v10-human-acceptance.md) and [`a15-v09-acceptance-walkthrough.md`](a15-v09-acceptance-walkthrough.md).
2. New §5B of the runbook, on a real GPU:
   - `PRE5-W1` undo back to Saved
   - `PRE5-W2` status note wording
   - `PRE5-W3` isometric glow
   - `PRE5-W4` sun disc (lower the Sun Light's Direction Y to about −0.12, then undo)
   - `PRE5-W5` ripples
   - `PRE5-W6` waterfall spray
   - `PRE5-W8` waterfall curtain foam
   - `PRE5-W7` Fresnel sky reflection
   - `PRE5-D1` (covered by the A15 desktop steps)

## 10. Checklist: feature → task ID → evidence → status

| Feature | Task ID | Automated evidence | Agent capture | Human check | Status |
|---|---|---|---|---|---|
| Web undo/redo back to Saved | known issue (V08 §5.2) | `editorModel.test.ts` (+3) | — | `PRE5-W1` | Implemented & Integrated; Manually Not Verified |
| Desktop-only notices | `WEB-001` | `web001DesktopOnlyNotices.test.ts`, `v08EnvironmentLook.test.ts`, `contract.test.ts` | `web-v08-002-isometric-reflection-and-status.png` | `PRE5-W2` | Implemented & Integrated; wording awaits owner review |
| Sun disc and halo | `V08-002` | `v08SunDisc.test.ts` | `web-v08-002-sun-disc-lowered-sun.png` | `PRE5-W4` | Implemented & Integrated; Manually Not Verified |
| Isometric sun glow | `V08-002` | `v08SunDisc.test.ts` | `web-v08-002-isometric-glow-and-web001-status.png` | `PRE5-W3` | Implemented & Integrated; Manually Not Verified |
| Water ripples | `V08-002` | `v08WaterRipples.test.ts` (5) | `web-v08-002-lake-ripples-perspective.png` | `PRE5-W5` | Implemented & Integrated; Manually Not Verified |
| Second ripple octave | `V08-002` | `v08WaterRipples.test.ts` (+3); Playwright `v05Water`, `v08Studio` valley look | before `web-v08-002-lake-sky-reflection-perspective.png`, after `web-v08-002-lake-two-ripple-octaves-perspective-after.png`, `playwright-after-octave2-*` | `PRE5-W5` | Implemented & Integrated; fresh browser evidence; Manually Not Verified |
| Water sky reflection | `V08-002` | `v08WaterReflection.test.ts` (4); Playwright `v05Water` (after it) | `web-v08-002-lake-sky-reflection-perspective.png`, `playwright-after-reflection-v05-25-babylonjs-water.png` | `PRE5-W7` | Implemented & Integrated; Manually Not Verified |
| Waterfall mist and splash | `V08-002` | `v08WaterfallSpray.test.ts` (5) | `web-v08-002-waterfall-mist-spray.png` | `PRE5-W6` | Implemented & Integrated; Manually Not Verified |
| Waterfall curtain foam | `V08-002` | `v08WaterfallCurtain.test.ts` (5); Playwright `v05Water`, `v08Studio` valley look | before `web-v08-002-waterfall-mist-spray.png`, after `web-v08-002-waterfall-curtain-foam-after.png`, `web-v08-002-waterfall-curtain-foam-natural-view.png` | `PRE5-W8` | Implemented & Integrated; fresh browser evidence; Manually Not Verified |
| Compact Rules panel | `EDT-005` | Java suite | `desktop-edt005-o2-rules-1280x720.png` | A15 step 4 / `V09-M05` | Implemented & Integrated; Manually Not Verified |
| `--project` opens start scene | `O2` | Java suite | same capture | A15 desktop step 1 | Implemented & Integrated; Manually Not Verified |
| Web Play map-size refresh | `V10-OBS-001` | Vitest | — | `V10-003-M` | Implemented & Integrated; Manually Not Verified |
| 2D water flow normalisation | `V08-003` | `SceneSemanticDiffTest`, `v08StudioShell.test.ts` | — | — | Done (automated) |
| `SceneRenderer2D` disposal | `ENG-001` | Java suite | — | — | Implemented (automated) |

## 11. Checkpoint summary (about 14:00)

- **Completed since the previous checkpoint:**
  - `V08-002` second ripple octave
  - cleanup: Vite verified stopped; `asset-credits.txt` ordering restored
- **Verified with fresh browser evidence (agent, software WebGL):**
  - sky reflection: Playwright `v05Water`, plus a scratch capture with 0 errors
  - second octave: Playwright `v05Water` and the `v08Studio` valley look, plus before and after captures
- **Implemented but not visually verified on a real GPU:** every web feature in §2. No human check has been made.
- **Remaining visual gaps:** listed in §6 and §8.
- **Memory:** 0.6–1.5 GB free during this checkpoint, so only targeted browser tests ran.
- **Acceptance blockers:** unchanged.
  - The 5pm human walkthrough itself: A15 with `D-W1` open, `V09-M01..M13`, `A09-M01`, `V10-003-M`, and the WORLD decision.
  - Nothing has been marked passed.
- **Not started:** scene (planar) reflections in water. On the web they would need a second full render of the scene each frame, which risks the performance and stability of existing rendering this close to the walkthrough. Left for direction.

## 12. Final pre-5pm readiness summary (about 14:55)

**Owner direction:**
- Planar scene reflections are deferred until after A15. None were started, and no extra render pass was added.

**Completed since the 14:00 checkpoint:**
- `V08-002` waterfall curtain foam: a material plugin on the existing curtain, with no new pass.
- `WEB-001`: the valley's status note now names only the hero and spawn point.

**Completed and verified with fresh browser evidence** (agent, software WebGL in Chromium; not a human check):
- second ripple octave
- water sky reflection
- waterfall curtain foam

Each has Playwright `v05Water` plus the `v08Studio` valley look after the change, scratch before/after captures, and 0 WebGL errors.

**Implemented but not verified on real GPU hardware:** every web feature in §2:
- undo back to Saved
- `WEB-001` notices
- sun disc and isometric glow
- ripples (two octaves)
- sky reflection
- waterfall spray
- curtain foam

The desktop `EDT-005` / `O2` fixes have an agent smoke capture only.

**Remaining visual limitations (web):**
- no planar scene reflections (deferred by the owner)
- no caustics
- no HIGH-quality third ripple octave
- a flat curtain instead of the desktop's curved one
- no weather, height fog or time of day
- procedural terrain layers
- the sun disc sits above the Studio camera's tilt range for the valley's high sun

**Outstanding acceptance blockers** (unchanged; all human):
- A15 walkthrough (`D-W1` stays open for Phase 2)
- `V09-M01..M13`
- `A09-M01`
- `V10-003-M`
- the WORLD layout retirement decision

Nothing is marked passed.

**Tests run after the latest code change (curtain foam):**

| Check | Result |
|---|---|
| `tsc --noEmit` | 0 errors |
| `npx vitest run` | 654/654 passed (67 files) |
| Playwright `v05Water` | 1/1 |
| Playwright `v08Studio` "the valley's look" | 1/1 |

- **Not run:** the other Playwright specs (`v06Assets`, `v07ReferenceValley`, `v10Captures`, `worldJourney`, the second `v08Studio` test). Free memory was 0.8–2.3 GB this afternoon; the runbook asks for 4 GB.
- **Java:** not rerun. No Java changed, and the 2,824-test baseline does not validate web changes.

**Evidence:** the 81 existing files are byte-identical (checksummed after every browser run). The new captures are only in `evidence/pre-acceptance-2026-12-08/`. `asset-credits.txt` matches the committed version.

