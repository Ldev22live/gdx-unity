# A09 — Desktop End-to-End Verification & Regression Suite

- **Date:** 2026-12-07 · **Agent:** Claude Code · **Branch:** `phase-12-3d-foundation` · **HEAD at start and end:** `460ada3`. Nothing was committed or pushed, and no destructive Git operation was performed.
- **Authorisation (owner, 2026-12-07):**
  - V07 accepted, including its delivery without the A08 audio work.
  - A08 deferred: no audio work, no change to audio packaging or licensing.
  - A09 authorised. A10, A15, A16–A21 and the Alpha release were not started.
- **Status:** **ACCEPTED by the owner 2026-12-07** (§10). Both defects found (A09-D1 High, A09-D2 Medium) were fixed with the owner's authorisation on 2026-12-07 (§9). The sweep now passes 114 / 114.
- **Machine:** owner laptop, Windows 11, Intel Iris Xe, 16 GB RAM, 3.5–6 GB free during the runs. Java 21.0.11 (Gradle's JDK; the `java` on PATH is 26 and was not used).

## 1. Acceptance criteria

The roadmap gave A09 no criteria beyond "refreshed against the V01–V07 shell and reference valley". These were derived for this run and are open to owner amendment.

| # | Criterion | Result | Evidence |
|---|---|---|---|
| 1 | Full 24-module Java regression suite passes on the current tree | **Met** | §2: 2,804 tests, 0 failures, 1 skipped (Windows POSIX test) |
| 2 | Every shipped template opens, plays and exports headless | **Met** (existing coverage) | `TemplateGalleryProjectsTest` (all 57 templates), `SampleGamesTest`, `TemplateAuditTest`, `V07ReferenceValleyAndGalleryTest`, `V10EditorWorkflowTest` (all in the §2 run) |
| 3 | Every shipped sample draws on the real GPU in the game runtime and in editor Play without errors | **Met after the D1 fix: 57 / 57** (first run 56 / 57) | §3 and §9: `platformer-profile-3d` crashed (A09-D1), fixed |
| 4 | Repeated Play/Stop on a 3D scene neither leaks nor drifts (A07 follow-up) | **Met** | §4: new `PlayStopCycleRegressionTest` |
| 5 | V01–V07 shell and valley workflows still verified | **Met** (automated) | §2 and the V10 evidence (`reports/v10-release-readiness-editor-stabilisation.md` §9) |
| 6 | Defects found are reproducible, classified and recorded | **Met** | §5 |
| 7 | Approved V10 evidence and user settings preserved | **Met** | §6 |

## 2. Baseline: full Java suite

- **Command:** `./gradlew test --rerun --continue`, exit 0, run 2026-12-07 13:59–14:10 UTC (during the V10 clean-machine validation, V10 report §9.5).
- **Result:** **2,804 tests, 0 failures, 0 errors, 1 skipped** across 24 modules. The per-module table is in the V10 report §9.5.
- **Why it counts as the A09 baseline:** no main source file changed between that run and this milestone. A09 added only:
  - one test class (`PlayStopCycleRegressionTest`, run separately in §4)
  - one tool script (`tools/desktop_smoke_sweep.py`)
  - documentation and evidence

The suite was not rerun, to avoid repeating a 10-minute full run.

## 3. New: desktop GPU smoke sweep of every shipped sample

**Gap:** `SampleGamesTest` states that drawing is not covered ("needs a display"), and no existing check drew every sample through the real renderer.

**New tool:** `tools/desktop_smoke_sweep.py`. For each `assets/samples/*.json` it launches two runs, each with `GDXUNITY_SCREENSHOT`:
- the game runtime (`DesktopLauncher --scene <s> --smoke-test=120`)
- the editor in Play (`EditorLauncher --scene <s> --play --smoke-test=120`, scratch `APPDATA`, window 1280 × 720)

For each run it records the exit code (both launchers exit 1 on a failure or an Output Log error), the wall time, the first error line, and a blank-frame check (largest channel standard deviation below 4.0). It writes `results.tsv`, the screenshots and the logs.

Command used (after `:editor-desktop:installDist :engine-desktop:installDist :engine-desktop:gameScriptsClasses`):
```
python tools/desktop_smoke_sweep.py --java <JDK 21>/bin/java --out <scratch folder>
```

**Result:** exit 1. **112 / 114 runs passed:**
- runtime 56 / 57, 257 s total, longest 7.0 s
- editor 56 / 57, 646 s total, longest 16.7 s

No blank frames, and no error lines in any passing run. The two failures are the same scene, `samples/platformer-profile-3d.json` (A09-D1).

Both contact sheets were reviewed visually. Every passing scene shows recognisable content: the 2D, 2.5D and 3D samples, the landscapes and biomes, characters and skeletons, physics, the valley, and visual scripting.

**Evidence** (`evidence/a09/`):
- `desktop-smoke-sweep-results.tsv`
- `desktop-smoke-sweep-runtime-contact-sheet.png` and `desktop-smoke-sweep-editor-contact-sheet.png` (all 57 frames each, failures in red)
- `platformer-profile-3d-runtime.log`
- `platformer-profile-3d-editor-excerpt.log`
- `platformer-profile-3d-editor-1280x720.png`

## 4. New: Play/Stop cycle regression (A07 follow-up)

**Gap:** A07 left "heap use across many Play/Stop cycles is not measured". The existing `PlayModeControllerTest` cycles 5 times on a 2D box only.

**New test:** `editor-desktop/.../PlayStopCycleRegressionTest`. It runs 25 Play/Stop cycles of 30 frames each in the editor's Play mode on `samples/reference-valley-64-3d.json`, with real Jolt 3D physics, the walking hero, scenario rules and water. It asserts that:
- every cycle starts, has a 3D physics world, stops, releases that world and its runtime scene, and reports no disposal warning;
- every cycle replays like the first (hero end position within 0.01);
- retained Java heap growth from cycle 5 to cycle 25 stays under 48 MB;
- the authored scene serialises byte-identically after all cycles.

**Result:** `./gradlew :editor-desktop:test --tests "*PlayStopCycleRegressionTest"`, exit 0, 1/1 passed in 1.1 s. The measured retained heap growth was −0.1 MB. Native (Jolt) memory is not measured by this test.

## 5. Defects

| ID | Severity | Defect | Reproduction | Status |
|---|---|---|---|---|
| **A09-D1** | **High**: a shipped gallery template cannot be played on desktop | `samples/platformer-profile-3d.json` (offered in Project → New Game) crashes the game runtime on the first 3D frame with `NullPointerException: ... "currentShader" is null` in `ModelBatch.flush`, called from `SceneRenderer3D.renderSkySceneAndWeather` (`SceneRenderer3D.java:1204`). A renderable reaches the lit `ModelBatch` without a shader. In editor Play the first frame fails the same way. After that, every frame fails with "Call end() first" (236 Output Log errors in 120 frames), because the failed `end()` leaves the batch open, so the renderer does not recover. | `tools/desktop_smoke_sweep.py --scenes samples/platformer-profile-3d.json`. Fails on every quality tier and with terrain PBR or object culling off. A one-entity-removed bisection shows it needs both the **Sun** (`DirectionalLightComponent`) and the **Detective Bunny** (animated glTF `detective-bunny.glb` with the `CharacterVisualPlayback` script). Removing either makes the scene pass. No other sample uses that model. | **Fixed** (§9). Root cause: the V04 shadow helper in `EnvironmentShaderPatch` compiled for unlit materials (the bunny uses `KHR_materials_unlit`), where gdx-gltf leaves out the shadow declarations. |
| **A09-D2** | **Medium**: silent data loss | Closing the editor with unsaved Customize (mesh) edits gives no warning and loses them. `EditorApplication.confirmClose()` (line 2772) saves sculpts and the song and asks about the scene, but never consults `meshDrafts` (`MeshDraftKeeper`). This was first noted in A06 (`reports/alpha-a06-customize.md`) and is still true. | Code inspection; the manual repro is Customize → edit a mesh → close the window. | **Fixed** (§9): closing now asks first. |

Carried observations, not new: 1920 × 1080 windows render at 1920 × 1055 (known issue #19), the Rules tab is clipped at 1280 × 720 (#20), and web Play shows "No ground" (`V10-OBS-001`).

## 6. Preservation

- User settings: the editor sweep used a scratch `APPDATA`. The real `%APPDATA%\GdxUnity` layout files were last checked byte-identical against the V10 backup.
- Evidence: no approved V10 or earlier evidence file was written. The sweep's screenshots stayed in the session scratchpad; only the files listed in §3 were added, under `evidence/a09/`.
- The bisection used scratch copies; `assets/samples/platformer-profile-3d.json` is unchanged.
- Until §9, no application code changed. The §9 fixes changed only the files listed there. A08 was not touched.

## 7. Files added or changed

- Added for verification: `tools/desktop_smoke_sweep.py`, `editor-desktop/.../PlayStopCycleRegressionTest.java`, and `docs/consolidated-urgameforge/evidence/a09/` (11 files).
- Fixes (§9):
  - added `RecoverableModelBatch.java`, `RecoverableModelBatchTest.java`, `EnvironmentShaderPatchTest.java` and `CloseWithUnsavedMeshEditsTest.java`;
  - changed `EnvironmentShaderPatch.java`, `SceneRenderer3D.java` and `EditorApplication.java`.
- `reports/sample-asset-migration-inventory.md`: one generated cell refreshed by `SampleInventoryTest`, because the new Play/Stop test uses the Reference Valley.
- This report.

## 8. Remaining blockers

- **For A09 acceptance:** owner review of this report, the criteria in §1 and the §9 fixes. The fixes were checked on this laptop's GPU by the agent, not by a human (**Manually Not Verified** for the close dialog, which needs a real window to close).
- **For A10** (not started): A09 acceptance, the V09 human walkthrough (`V09-M01`..`M13`), and the performance-budget decision `V10-PERF-001`.

## 9. Fixes (owner authorisation 2026-12-07: "fix D1 and D2")

### A09-D1: `platformer-profile-3d` crashed in 3D rendering

**Root cause.**
1. The crash came from a shader compile failure, masked by the `NullPointerException`. gdx-gltf's `pbr.fs.glsl` includes `shadows.glsl` (which declares `v_shadowMapUv`, `u_shadowPCFOffset`, `getShadowness` and `getShadow`) only `#ifndef unlitFlag`. gdx-gltf also forces `unlitFlag` when there is no lighting.
2. The V04 helper `getEnvironmentShadow()`, added by `EnvironmentShaderPatch`, was guarded only by `#ifdef shadowMapFlag`.
3. An unlit glTF material (the Detective Bunny's `KHR_materials_unlit`) in a scene with a shadow-casting Sun therefore compiled the helper without its declarations, and the shader failed to compile.
4. `ModelBatch.render` had already queued the renderable without a shader. The pass's `finally { modelBatch.end(); }` then threw the `NullPointerException`, which hid the compile error. Because `end()` never finished, the batch refused every later `begin()` with "Call end() first".

That is why the bisection needed both the Sun and the bunny. No other sample has an unlit model in a shadowed scene.

**When it started.** `EnvironmentShaderPatch.java` is untracked: it doesn't exist at HEAD `460ada3`. The defect therefore came from the uncommitted V04 lighting work (TD-113), not from committed code, so no worktree build was needed to establish this.

**Fix.**
1. `EnvironmentShaderPatch` guards the helper with `#if defined(shadowMapFlag) && !defined(unlitFlag)`, the same guard `TerrainPbrShader` already used. Lit materials keep the V04 shadow exactly as before.
2. New `RecoverableModelBatch`, which `createModelBatch()` now returns. The lit pass ends with `RecoverableModelBatch.endPass`. A failed pass now reports its **first** error (a later one is attached as suppressed) and drops what it queued, so the next frame can draw again instead of failing forever.

**Tests.**
- `EnvironmentShaderPatchTest` (3): runs the patched, tone-mapped gdx-gltf fragment shader through a small preprocessor for each flag combination (unlit with a shadow map, lit with a shadow map, no shadow map). With the old guard restored it **fails** ("unlit + shadow map compiles v_shadowMapUv without shadows.glsl"), which was checked.
- `RecoverableModelBatchTest` (3): headless; covers a shader that cannot be made, a shader failing while drawing, and abandon when the batch is not drawing.
- `V04LightingShadowSkyTest` (5) still passes.

**On the GPU.** `platformer-profile-3d` now passes in the runtime and in editor Play, and the unlit bunny still casts its shadow (`evidence/a09/platformer-profile-3d-runtime-fixed-1280x720.png`, `...-editor-fixed-...`).

**Full sweep rerun:** **114 / 114 passed** (runtime 57 / 57 in 254 s, editor 57 / 57 in 596 s), with no error lines and no blank frames (`desktop-smoke-sweep-after-fix-*` in `evidence/a09/`). Compared with the first sweep, frame by frame:
- 99 of 114 frames are effectively identical (mean pixel difference below 0.05 of 255).
- 14 differ by at most 0.49, all animated or physics scenes where timing varies.
- The fixed scene is the only real change.

### A09-D2: unsaved Customize mesh edits were lost on close

**Fix.** `EditorApplication.confirmClose()` now first calls `confirmDiscardMeshEdits`:
- With unsaved mesh drafts (`MeshDraftKeeper.unsavedParts()`), it asks "Unsaved Mesh Edits", naming the parts.
- **Cancel**, or no dialog available, keeps the editor open with a status message pointing to Customize > Edit 3D Model.
- **OK** closes.
- With nothing unsaved, or after Save, it doesn't ask.

It runs before sculpts are saved, so a Cancel changes nothing.

**Tests.** `CloseWithUnsavedMeshEditsTest` (4), using a real extruded Kenney wall: Cancel, OK, no dialog, and nothing unsaved or saved.

**Not covered.** Kept drafts becoming unreachable after opening another scene (the other A06 note) is unchanged and not part of D2.

### Test runs after the fixes

`./gradlew :engine-render:test :engine-desktop:test :editor-desktop:test :editor-sculpt:test --rerun --continue --max-workers=1`, 17:12–17:17 UTC:

| Module | Tests | Failures |
|---|---|---|
| engine-render | 240 | 0 |
| engine-desktop | 178 | 0 |
| editor-desktop | 265 | 1 |
| editor-sculpt | 72 | 0 |

The one failure was `SampleInventoryTest`: a stale generated cell caused by the new Play/Stop test. It was refreshed as that test documents, and `SampleInventoryTest` then passed 10 / 10. editor-desktop is therefore 265 / 0.

The other 20 modules don't depend on the changed code and were not rerun; their counts stand from the 13:59 UTC full run.

## 10. Owner approval

**A09 approved by the owner on 2026-12-07** ("approve a09"), with the §9 fixes. The approval is recorded here by the agent; the agent did not accept the milestone itself.

- **Still open (human):** `A09-M01`, the manual check of the close dialog for unsaved mesh edits. The automated tests cover its logic but not the real window.
- **A10 is not started.** It still needs the V09 human walkthrough (`V09-M01`..`M13`) and the performance-budget decision `V10-PERF-001`, and an explicit instruction to start.
- No commit, push or destructive Git operation was performed. HEAD is `460ada3`.
