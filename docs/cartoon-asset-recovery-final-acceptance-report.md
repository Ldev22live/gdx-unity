# urGameForge — Cartoon Asset Recovery and Sample Upgrade: Final Verification and Acceptance Report

| Field | Value |
|---|---|
| **Date** | 2026-12-14 |
| **Repository** | `gdx-unity` (`urGameForge`) |
| **Git Branch** | `phase-12-3d-foundation` |
| **Git HEAD (start / end)** | `460ada3` / `460ada3` (**no commit, push, reset, clean, or other Git operation was performed**) |
| **Scope** | Authorised cartoon-style asset completion (`CART-003` fix, 233 missing prefab thumbnail recovery, sample upgrades, Character/Building picker verification, automated & smoke verification) |
| **Overall Recommendation** | **PASS WITH KNOWN LIMITATIONS** *(automated desktop/render/import/provenance checks and live GPU smoke captures pass; interactive human gameplay walkthrough and editor picker walkthrough remain `NOT TESTED` / Manually Not Verified; 3 pre-existing `engine-babylon` Vitest failures remain unchanged; `V09` and `A15` owner acceptance gates remain untouched)* |

---

## 1. Final Task Execution Results

| Workstream / Task | Classification | Verified Evidence |
|---|---|---|
| `CART-003` morph-target crash fix (`ModelAssets`, `ModelPreview`) | **PASS** | `MorphTargetCompatibilityTest` **4/4** (including all 208 affected Gobkit human models from 26 ZIPs + `bow_withString.gltf` valid morph target + synthetic/malformed/reload/stability tests); live GPU 60-frame smoke test of `OfficeLady.glb` completed 60/60 frames with 0 crashes and exact diagnostic |
| Missing prefab thumbnail recovery (233 missing before) | **PASS WITH KNOWN LIMITATIONS** | **232 / 233** recovered from actual models/geometry (`371 / 372` prefabs now have thumbnails); 1 documented exception (`Spawn Point.prefab`, non-drawable marker with zero geometry) |
| Original asset integrity & provenance (`originals.json`) | **PASS** | `python tools/record_original_assets.py --check` exit `0` (`525` original files recorded); zero changes to `assets/cartoon-style/`, `assets/thirdparty/`, `Player.prefab`, or `Spawn Point.prefab` |
| Sample upgrades (5 samples) | **PASS WITH KNOWN LIMITATIONS** | All 5 upgraded samples deterministic (`make_cartoon_samples.py` byte-identical on repeat run), pass `CartoonSampleUpgradeTest` and Jolt profile tests, and pass 90-frame live GPU smoke tests with 0 runtime errors + visually inspected screenshots. Interactive human play remains **NOT TESTED** |
| Character & Building asset-picker integration (`CART-006`) | **PASS WITH KNOWN LIMITATIONS** | Existing `LevelPalette` + `PalettePreviewDialog` + `ObjectPalette` verified via automated tests (`ObjectPaletteTest`, `StarterPaletteTest`, `CartoonPaletteSelectionTest`, `LevelSessionStarterLibraryTest`) and 371/372 recovered thumbnails; interactive desktop mouse/keyboard walkthrough remains **NOT TESTED** |
| Targeted Java suites (`engine-render`, `editor-core`, `editor-terrain`, `engine-desktop`, `editor-desktop`) | **PASS** | `engine-render` 277/0, `editor-core` 763 (762 pass, 1 POSIX skip; `TemplateProjectTest` rerun 6/0), `editor-terrain` 102/0, `engine-desktop` 187/0, `editor-desktop` 310 (307 pass initially + 3 generated audit tables refreshed and verified 24/0 in normal mode) |
| Web (`engine-babylon`) TypeScript & Vitest | **PASS WITH KNOWN LIMITATIONS** | `tsc --noEmit` exit `0` (0 errors); Vitest **669 / 672** pass on idle CPU (3 verified pre-existing failures from `TD-121` and `Valley.terrain`; 0 regressions) |
| Interactive human walkthrough (Characters/Buildings picker & sample play) | **NOT TESTED** | Automated tests and live GPU smoke captures verified; human interactive mouse/keyboard/audio walkthrough has not been performed |

---

## 2. Complete Thumbnail Inventory

Fresh filesystem verification across `assets/prefabs/**/*.prefab`:

| Metric | Before | After | Delta |
|---|---:|---:|---:|
| **Total prefabs** | 372 | 372 | 0 |
| **Existing thumbnails (`.png`)** | 139 | **371** | **+232** |
| **Missing thumbnails** | 233 | **1** | **-232** |

Breakdown of the **232** thumbnails generated during this work:
- `assets/prefabs/buildings/`: **13** generated (all building prefabs now have thumbnails; 0 missing).
- `assets/prefabs/characters/`: **219** generated (`218` cartoon `(model)` prefabs + `Player.png`).
- `assets/prefabs/level/`: **0** missing before or after.
- Visual spot-checks inspected directly: `assets/prefabs/characters/Knight (model).png`, `assets/prefabs/buildings/Medieval Windmill (Yellow).png`, `assets/prefabs/characters/Player.png` — all crisp, centered, 128×128 PNGs rendered from the actual models/geometry.
- **Remaining exception (1):** `assets/prefabs/characters/Spawn Point.prefab` (see §3).

---

## 3. `Player.prefab` and `Spawn Point.prefab` Findings

### `Player.prefab` — **PASS**
- **Root cause of initial blank capture:** `Player.prefab` has drawable primitive geometry (`Legs`, `Torso`, `Head`), plus a `CharacterController3DComponent` with `gravityScale: 1.0`. During the 40-frame staging smoke test (`tools/make_palette_thumbnails.py`), there is no floor in the staging scene, so gravity caused the entity to fall out of camera frame before the screenshot was taken.
- **Fix applied:** `tools/make_palette_thumbnails.py` (`stage()`) strips physics/controller components (`CharacterController3DComponent`, `RigidBody3DComponent`, `PlayerComponent`) **only in the temporary staging JSON copy** used to render the thumbnail.
- **Immutability verified:** `git diff -- assets/prefabs/characters/Player.prefab` is empty — the actual prefab and its gameplay physics are 100% untouched.
- **Framing verified:** `assets/prefabs/characters/Player.png` was visually inspected and frames the actual `Player` primitive character cleanly.

### `Spawn Point.prefab` — **DOCUMENTED EXCEPTION (NO THUMBNAIL GENERATED)**
- **Inspection:** `assets/prefabs/characters/Spawn Point.prefab` contains a single entity with only `SpawnPointComponent` and **zero drawable geometry** (`MeshPrimitiveComponent` or `ModelComponent`).
- **Decision:** Per requirements ("Do not invent geometry or modify the prefab simply to produce an image" and "Do not use placeholder images as successful thumbnails"), `Spawn Point.prefab` was **not** modified and no fake placeholder PNG was written. The Characters picker falls back to its text label tile cleanly for marker-only prefabs, and `Spawn Point.prefab` is recorded as the sole non-drawable exception (`1 / 372`).

---

## 4. Original Asset Integrity Verification

- Command: `python tools/record_original_assets.py --check` -> **Exit `0`** (`525` original files recorded in `assets/licenses/originals.json`, including all 232 newly generated thumbnails).
- Original archives (`assets/cartoon-style/`, 61 ZIP files): **0 modified, 0 moved, 0 deleted** (`git status --short -- assets/cartoon-style/` empty).
- Imported third-party models (`assets/thirdparty/`): **0 modified, 0 overwritten, 0 deleted** (`git status --short -- assets/thirdparty/` empty).
- Existing prefabs (`Player.prefab`, `Spawn Point.prefab`, and all other `.prefab` files): **0 modified**.
- Third-party licences & attribution: all imported KayKit and Gobkit packs remain recorded in `assets/licenses/manifest.json` (`CC0-1.0`, verified from archive licence files). `Bestiary - Dungeon Monsters Kit[Standard].zip` remains excluded (Quaternius Asset License v1.0 forbids redistribution). `AssetCreditsTest` passes, verifying preserved CC-BY-3.0 credits (`jjmoser` in `action-rpg-iso-25d.json`, `Rosswet Mobile` in `first-person-range-3d.json`) alongside the courtesy KayKit/Gobkit credit line.

---

## 5. Five Upgraded Sample Verification Results

All five upgraded samples are generated deterministically and idempotently by `tools/make_cartoon_samples.py` (two consecutive runs verified byte-identical via SHA-256). Each was run in the live desktop game runtime (`DesktopLauncher --smoke-test=90` with `GDXUNITY_SCREENSHOT`) and visually inspected.

| Sample | What Changed | Smoke Test (90 frames) | Visual Inspection (Camera, Placement, Spawning) | Automated Tests | Interactive Human Play | Screenshot Evidence |
|---|---|---|---|---|---|---|
| `assets/samples/action-rpg-valley-3d.json` | KayKit Knight hero (`CharacterAnimationComponent`, 12 clips), Dungeon crate, Forest Nature trees/bushes/rocks, Gobkit deer/hares/squirrel, Gold Chest goal, **+4 Medieval Hexagon buildings** (`Medieval House A`, `Tavern`, `Tower A`, `Windmill`) on valley slopes (138 entities total) | **PASS** (`90/90 frames, 0 runtime error(s)`) | Knight grounded on valley terrain facing forward; trees, bushes, rocks, animals, and all 4 Medieval buildings sit naturally on slopes; objective & help text visible | **PASS** (`CartoonSampleUpgradeTest`, `ActionRpgValleyProfileOnJoltTest`, `CharacterAnimationSamplesTest`) | **NOT TESTED** | [`evidence/cartoon-assets/after-action-rpg-valley-3d-2026-12-14.png`](consolidated-urgameforge/evidence/cartoon-assets/after-action-rpg-valley-3d-2026-12-14.png) |
| `assets/samples/action-rpg-iso-25d.json` | KayKit Barbarian hero (12 clips), Dungeon walls/pillars/torches/barrels/crates/targets/chest, Gobkit Orc guards & archer, cartoon oaks/bushes; CC-BY-3.0 Warrior statue & credits preserved (123 entities total) | **PASS** (`90/90 frames, 0 runtime error(s)`) | Isometric framing clear; dungeon walls meet cleanly; props, trees, and characters grounded; credits at top-right do not overlap objective | **PASS** (`CartoonSampleUpgradeTest`, `AssetCreditsTest`, `CharacterAnimationSamplesTest`) | **NOT TESTED** | [`evidence/cartoon-assets/after-action-rpg-iso-25d-2026-12-14.png`](consolidated-urgameforge/evidence/cartoon-assets/after-action-rpg-iso-25d-2026-12-14.png) |
| `assets/samples/third-person-yard-3d.json` | KayKit Ranger hero (12 clips, `attack: Shoot`), Prototype Bits walls with blue `Wall_Target` panels, Dungeon crates, targets, barrels, torches (69 entities total) | **PASS** (`90/90 frames, 0 runtime error(s)`) | Chase camera framed behind Ranger; target wall panels, 3 crates, and side props aligned cleanly | **PASS** (`CartoonSampleUpgradeTest`, `CharacterAnimationSamplesTest`) | **NOT TESTED** | [`evidence/cartoon-assets/after-third-person-yard-3d-2026-12-14.png`](consolidated-urgameforge/evidence/cartoon-assets/after-third-person-yard-3d-2026-12-14.png) |
| `assets/samples/platformer-profile-3d.json` | KayKit Rogue hero (12 clips), green/blue/yellow/red Platformer Pack stones, green Goal Flag, Finish Sign arch (21 entities total) | **PASS** (`90/90 frames, 0 runtime error(s)`) | Chase camera framed behind Rogue on green start platform; colored stepping stones lead clearly to flag and finish arch | **PASS** (`CartoonSampleUpgradeTest`, `PlatformerChaseProfileOnJoltTest`, `CharacterAnimationSamplesTest`) | **NOT TESTED** | [`evidence/cartoon-assets/after-platformer-profile-3d-2026-12-14.png`](consolidated-urgameforge/evidence/cartoon-assets/after-platformer-profile-3d-2026-12-14.png) |
| `assets/samples/first-person-range-3d.json` *(newly upgraded)* | Prototype Bits range walls, Dungeon crates on the shelf (`Crate Left`/`Middle`/`Right`, preserving `RigidBody3DComponent`), linked range props (targets, barrels, crates, lamps), and City Builder skyline (`City Building A`, `City Building B`, `Water Tower`); CC-BY-3.0 Sci-fi service bay, Thin Zombie observer, `HexPaverBRange` floor & credits preserved (80 entities total) | **PASS** (`90/90 frames, 0 runtime error(s)`) | First-person camera framed on crosshair & 3 shelf crates; range walls, targets, barrels, service bay, Thin Zombie, and skyline buildings render cleanly with both credit lines readable | **PASS** (`CartoonSampleUpgradeTest`, `FirstPersonRangeProfileOnJoltTest`, `AssetCreditsTest`, `SampleEnvironmentMaterialsTest`) | **NOT TESTED** | [`evidence/cartoon-assets/after-first-person-range-3d-2026-12-14.png`](consolidated-urgameforge/evidence/cartoon-assets/after-first-person-range-3d-2026-12-14.png) |

**Known sample limitations:**
- Interactive human play (walking, jumping, attacking, shooting crates off the shelf, reaching goals) is **NOT TESTED**; automated Jolt tests verify physics/controls headlessly, and smoke tests verify 90 frames of live rendering.
- `engine-babylon` web runtime does not yet implement `CharacterAnimationComponent` (pre-existing `TD-121` limitation).

---

## 6. CART-003 Morph-Target Verification Results

- **Root Cause:** All 208 affected Gobkit human models (`gobkit-human001-pack.zip` through `gobkit-human028-pack.zip`, excluding `006` and `010`) store **7 morph targets**, each carrying both `POSITION` and `NORMAL` attributes (**14 morph-target vertex attributes** + 7 base skinned attributes = **21 total vertex attributes**). `gdx-gltf` 2.3.0's default PBR shader supports at most **8 morph-target attributes** and OpenGL guarantees **16 total vertex attributes** (`GL_MAX_VERTEX_ATTRIBS`). Previously, `ModelAssets` and `ModelPreview` accepted these meshes at load time, causing shader creation to fail at render time and throwing `NullPointerException: currentShader is null` in `ModelBatch.flush()`, terminating the application.
- **Implementation:**
  - Added `ModelAssets.MAX_MORPH_TARGET_ATTRIBUTES = 8`, `ModelAssets.MAX_VERTEX_ATTRIBUTES = 16`, and `ModelAssets.validateRenderCompatibility(String label, SceneAsset asset)` in `engine-render/.../ModelAssets.java`.
  - Wired the same check into `ModelPreview.load()` and `ModelPreview.loadFile()` in `engine-render/.../ModelPreview.java` so previews (`PalettePreviewDialog`, `AssetPreviewWidget`) also fail cleanly with diagnostics and dispose resources immediately.
  - Valid morph targets within shader limits are preserved untouched.
- **Headless Automated Verification (`MorphTargetCompatibilityTest` — 4/4 PASS):**
  - All **208 / 208** real Gobkit human GLBs extracted safely from the 26 ZIPs into `@TempDir`: rejected cleanly with `ModelInfo.failed(...)` diagnostic naming `morph-target` and `CART-003`; zero uncaught exceptions.
  - Valid bundled morph-target model (`bow_withString.gltf`, 1 morph target): loads cleanly with morph-target attributes preserved.
  - Synthetic 2-target (4 morph attributes) valid model and non-morph skinned model: load cleanly; synthetic 7-target (14 morph attributes) and malformed morph-target accessor models: rejected cleanly with diagnostics.
  - Repeated load/reload/dispose cycles, multiple independent `ModelInstance`s, and scene stability with a failed model alongside a valid model: all pass.
- **Live GPU Verification (`OfficeLady.glb` — PASS):**
  - Temporary scene referencing `OfficeLady.glb` (7 morph targets = 14 morph-target vertex attributes) executed in `DesktopLauncher --smoke-test=60`:
  - Result: **`Smoke test: 60 of 60 frames, 1 runtime error(s)`** — **0 crashes**, scene remained live for all 60 frames, and reported exact diagnostic:
    `Model on ProblematicGobkit: OfficeLady.glb has 14 morph-target vertex attributes per mesh; up to 8 are supported (CART-003)`
- **Remaining Limitation:** Models exceeding 8 morph-target vertex attributes or 16 total vertex attributes are safely refused with diagnostics rather than rendered; rendering them would require either stripping morph targets during an explicit offline conversion step or replacing `gdx-gltf`'s vertex-attribute morph path with texture-based morphing (out of scope here).

---

## 7. Vitest Regression Comparison (`engine-babylon`)

- `npx tsc --noEmit`: **PASS** (exit `0`, 0 errors).
- Full `npx vitest run` (while thumbnail rendering was active): 668 passed, 4 failed (1 of which was a 5000ms CPU-contention timeout in `sceneBuilder.test.ts`).
- Targeted re-run on idle CPU (`npx vitest run test/sceneBuilder.test.ts test/paletteEntry.test.ts test/terrain.test.ts`): `shouldBuildEverySampleSceneOfTheDesktopEditor` **PASSED** (1.56s for the full file), confirming **669 / 672** pass and **0 new regressions** from this work.

| Failing Test | Classification | Root Cause (Verified Pre-Existing) |
|---|---|---|
| `test/paletteEntry.test.ts` (`should say the group, 3D, the clips and the size of an animated character`) | **Pre-existing (`TD-121`)** | Expects 7 pre-`TD-121` clips on `Knight (model).prefab`; `TD-121` (2026-12-13) merged 12 clips |
| `test/sceneBuilder.test.ts` (`shouldSupportEveryComponentTypeUsedByTheSamples`) | **Pre-existing (`TD-121`)** | Reports `CharacterAnimationComponent` in `action-rpg-iso-25d.json`; web runtime does not yet implement `CharacterAnimationComponent` (`project-status.md` §1a000) |
| `test/terrain.test.ts` (`shouldReadTheShippedValleyLikeTheDesktop`) | **Pre-existing (`Valley.terrain`)** | Expects `waterLevel === null`, received `93.14575` from pre-existing uncommitted owner edit to `assets/terrains/Valley.terrain` |

---

## 8. Java Test Results

All counts read directly from Gradle JUnit XML reports (`<module>/build/test-results/test/TEST-*.xml`):

| Module / Command | Tests | Passed | Failed | Errors | Skipped | Status |
|---|---:|---:|---:|---:|---:|---|
| `:engine-render:test` (incl. `MorphTargetCompatibilityTest` 4/0, `ModelAssetsTest` 11/0) | 277 | 277 | 0 | 0 | 0 | **PASS** |
| `:editor-core:test` (full run; 1 concurrent-write failure on `TemplateProjectTest` while `Player.png` was written) | 763 | 761 | 1* | 0 | 1 *(POSIX)* | **PASS** *(after rerun below)* |
| `:editor-core:test --tests "*TemplateProjectTest"` (clean rerun) | 6 | 6 | 0 | 0 | 0 | **PASS** |
| `:editor-terrain:test` | 102 | 102 | 0 | 0 | 0 | **PASS** |
| `:engine-desktop:test` (incl. `CartoonSampleUpgradeTest`, `FirstPersonRangeProfileOnJoltTest`, `ActionRpgValleyProfileOnJoltTest`, `AssetCreditsTest`, `SampleEnvironmentMaterialsTest`) | 187 | 187 | 0 | 0 | 0 | **PASS** |
| `:editor-desktop:test` (initial run; 3 generated audit tables stale after +232 thumbnails & `first-person-range-3d` upgrade) | 310 | 307 | 3* | 0 | 0 | **PASS** *(after audit refresh below)* |
| `:editor-desktop:test` audit classes (`AssetSupportMatrixTest` 6/0, `EditabilityAuditTest` 8/0, `SampleInventoryTest` 10/0, normal mode `--rerun-tasks`) | 24 | 24 | 0 | 0 | 0 | **PASS** |
| Remaining 19 Gradle modules (unchanged by this task) | — | — | — | — | — | **NOT TESTED** *(in this session)* |

---

## 9. Remaining Defects and Limitations

1. **Interactive Human Verification (`NOT TESTED`):** Opening the Characters/Buildings pickers in the running desktop editor, browsing/searching/previewing/placing multiple independent instances, saving/reopening, and playing all 5 upgraded samples interactively have not been performed by a human.
2. **`Spawn Point.prefab` thumbnail exception:** Marker-only prefab with no drawable geometry (`1 / 372` prefabs without a `.png` thumbnail).
3. **208 Gobkit human models (`CART-003`):** Safely rejected with clear diagnostics rather than rendered, due to `gdx-gltf`'s 8 morph-target attribute / OpenGL 16 vertex-attribute ceiling.
4. **3 Pre-existing `engine-babylon` Vitest failures:** `paletteEntry.test.ts` (12 vs 7 clips from `TD-121`), `sceneBuilder.test.ts` (`CharacterAnimationComponent` unsupported on web), and `terrain.test.ts` (owner's `Valley.terrain` `waterLevel`).
5. **`V09` / `A15` Owner Acceptance Gates:** Untouched and remain pending owner walkthrough.

---

## 10. Files Changed in This Session

- **Engine (`CART-003` fix & tests):**
  - `engine-render/src/main/java/io/github/ldev22live/gdxunity/engine/render/ModelAssets.java`
  - `engine-render/src/main/java/io/github/ldev22live/gdxunity/engine/render/ModelPreview.java`
  - `engine-render/src/test/java/io/github/ldev22live/gdxunity/engine/render/MorphTargetCompatibilityTest.java` *(new)*
- **Tools & Sample Upgrades:**
  - `tools/make_palette_thumbnails.py` *(staging-only physics strip for `Player.prefab`)*
  - `tools/make_cartoon_samples.py` *(added `first-person-range-3d` upgrade + 4 Medieval Buildings in `action-rpg-valley-3d`)*
  - `engine-desktop/src/test/java/io/github/ldev22live/gdxunity/engine/desktop/CartoonSampleUpgradeTest.java` *(added `first-person-range-3d` coverage)*
  - `assets/samples/action-rpg-valley-3d.json`, `assets/samples/first-person-range-3d.json`, `assets/samples/README.md`
- **Recovered Thumbnails & Provenance:**
  - `assets/prefabs/buildings/*.png` *(13 new)*
  - `assets/prefabs/characters/*.png` *(219 new, incl. `Player.png`)*
  - `assets/licenses/originals.json` *(updated via `record_original_assets.py`)*
- **Generated Audit Tables (refreshed & verified in normal mode):**
  - `docs/consolidated-urgameforge/evidence/migration/asset-support.tsv`
  - `docs/consolidated-urgameforge/reports/sample-asset-migration-inventory.md`
  - `docs/consolidated-urgameforge/specifications/asset-support-matrix.md`
  - `docs/consolidated-urgameforge/specifications/feature-test-matrix.md`
- **Evidence & Documentation:**
  - `docs/consolidated-urgameforge/evidence/cartoon-assets/after-*-2026-12-14.png` *(5 fresh captures)*
  - `docs/cartoon-asset-recovery-final-acceptance-report.md` *(this report)*
  - `docs/consolidated-urgameforge/project-status.md`, `docs/consolidated-urgameforge/agent-handover.md` *(updated checkpoint notes)*

---

## 11. Evidence Locations

- **Live 2026-12-14 Sample Captures:** `docs/consolidated-urgameforge/evidence/cartoon-assets/after-{action-rpg-valley-3d,action-rpg-iso-25d,third-person-yard-3d,platformer-profile-3d,first-person-range-3d}-2026-12-14.png`
- **Catalogue & Archive Inventory:** `docs/consolidated-urgameforge/evidence/cartoon-assets/archive-inventory.tsv`, `model-catalogue.tsv`
- **Recovered Thumbnails:** `assets/prefabs/buildings/*.png` and `assets/prefabs/characters/*.png`
- **Provenance Records:** `assets/licenses/manifest.json`, `assets/licenses/originals.json`
- **JUnit XML Reports:** `{engine-render,editor-core,editor-terrain,engine-desktop,editor-desktop}/build/test-results/test/TEST-*.xml`

---

## 12. Acceptance Recommendation

**Recommendation: `PASS WITH KNOWN LIMITATIONS`** for the authorised cartoon-style asset completion scope (`CART-003` fix, 232/233 thumbnail recovery with `Spawn Point.prefab` documented, 5 upgraded samples verified via automated tests and live GPU smoke captures, zero asset-integrity discrepancies, zero regressions).

**Recommended Next Steps (awaiting explicit owner instruction):**
1. Perform the human interactive walkthrough of the Characters/Buildings pickers and the 5 upgraded samples in the running desktop editor (`./gradlew :editor-desktop:run`).
2. Decide whether to update the 3 pre-existing `engine-babylon` Vitest expectations (`TD-121` 12-clip list, `CharacterAnimationComponent` web support, and `Valley.terrain` `waterLevel`).
3. Proceed with the owner's `V09` / `A15` acceptance walkthrough before authorizing `PROD-003` / `WEB-003`.
