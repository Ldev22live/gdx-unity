# urGameForge — V06 Implementation & Verification Report: Licensed Vegetation, Rocks, Buildings & Asset Browser

- **Milestone:** `V06` (`V06-001` — Licensed Vegetation, Rocks, Buildings & Asset Browser)
- **Authoritative Decisions:** `TD-094`, `TD-095`, `TD-096`, `TD-097`, `TD-099`, `TD-103`, `TD-106`, `TD-112`, `TD-113`
- **Date:** 2026-12-03
- **Git Branch:** `phase-12-3d-foundation`
- **Starting / Ending Git HEAD:** `460ada3` (`Interrupted`, child of owner commits `739c8db` `Consolidated documents` and `dd39218` `New Version work`) — **zero Git staging, commits, pushes, resets, stashes, or branch switches performed**
- **Overall Status:** **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** (Automated gates `G01`–`G09` **PASS**; Human interactive walkthrough `G10` / `V06-M01`..`M08` **MANUALLY NOT VERIFIED**; GPU performance benchmarks explicitly excluded per owner directive)
- **Next Milestone (Not Started — Requires Owner Authorization):** `V07` — Editable `64 × 64` Reference Valley & First-Run Gallery

---

## 1. Executive Summary

V06 transforms the V01–V05 terrain, lighting, and water stack into a practical, licensed environment-building workflow inside the `STUDIO` desktop shell while preserving BabylonJS interoperability and the `WORLD` layout fallback until `V09`:

1. **Pre-Acquisition Audit & Gap Identification:** Audited the pre-V06 baseline (`7,459` unique sorted entries in `assets/assets.txt`, SHA-256 `86A1BC99D557757AFAFBB989942B7241D1363C1C7BC2823975142BAED1EC2D3F`), cataloging all 15 existing packs in `assets/licenses/manifest.json`, existing materials/textures, unsupported `.obj`/`.mtl` source files, and existing duplicate folder copies (documented without deleting any files).
2. **Verified CC0-1.0 Environmental Asset Acquisition:** Acquired **15 verified CC0-1.0 1K glTF 2.0 models (`85` files, `57.19 MB`)** from Poly Haven via the repository's documented `tools/thirdparty_assets.py` pipeline (MD5 & SHA-256 verified against `https://api.polyhaven.com`), filling concrete realism gaps in PBR vegetation (including authentic Southern African Namaqualand flora: Quiver Tree, Wild Rooibos Bush, Dead Quiver Branch), rocks/cliffs (Namaqualand Boulder, Namaqualand Cliff, Rock 07), modular architectural elements (Chainlink Fence, Rollershutter Window), and urban street furniture (Street Lamp, Painted Wooden Bench, Concrete Road Barrier, Fire Hydrant). All 85 files are recorded with exact byte sizes, SHA-256 digests, authors, source URLs, and license evidence in `assets/licenses/manifest.json` (`30` total packs, verified by `ThirdPartyAssetsTest`).
3. **Upgraded STUDIO Asset Browser & Interactive 3D Preview:** Added hierarchical environmental taxonomy (`V06AssetCategory`), complete machine-readable provenance and duplicate-suppression inspection (`AssetProvenanceDetails`), pagination/license/category filtering (`AssetBrowserFilterModel`), interactive orbit/zoom/Fit 3D `AssetPreviewWidget` (`ModelPreview` bounds/triangles/materials/textures), obsolete thumbnail request cancellation (`ModelThumbnails.cancelPending()`), and explicit `Place in Scene` / `Scatter` actions wired in `AssetBrowserPanel` and `EditorApplication`.
4. **Bounded Deterministic Environmental Scattering:** Extended `ScatterSettings`, `ScatterPlanner`, `LevelSession`, and `LevelPalette` with deterministic `seed`, bounded `maxInstances` (capped at `500`), `randomRotation` toggle, terrain-normal alignment (`alignToTerrain`), underwater refusal against both `Terrain` water and V05 `WaterBodyComponent` elevations, explicit `eraseMode`, and direct `.glb`/`.gltf` scattering with single-step undo/redo.
5. **Five Demonstration Scenes & BabylonJS Interoperability:** Created 5 populated V06 demonstration scenes under `assets/scenes/v06/` (Forest Valley, Mountain Waterfall, Residential, Urban, Action RPG — 152 verified asset references, 0 missing), updated `assets/assets.txt` (`7,549` entries, `+90`, SHA-256 `CF41DD2D8A4FC70A72760312B01D9CCAC6FC52BE79D279F227388F6CB4EFD6EB`), refreshed `AssetSupportMatrix` and `SampleInventory`, synced CC0 models into `engine-babylon/public/`, and verified all 5 scenes across Java and BabylonJS (Vitest + real Chromium WebGL Playwright).

---

## 2. Existing Asset Inventory Audit (Pre-V06 Baseline)

| Metric / Finding | Pre-V06 Value | Post-V06 Value | Notes |
|---|---:|---:|---|
| `assets/assets.txt` unique sorted entries | **7,459** | **7,549** (`+90`) | `+85` Poly Haven CC0 files + `+5` V06 demo scenes |
| `assets/assets.txt` SHA-256 | `86A1BC99D557757A...ED1EC2D3F` | `CF41DD2D8A4FC70A...CB4EFD6EB` | Deterministic execution-time `:generateAssetList` |
| Recorded packs in `assets/licenses/manifest.json` | **15** | **30** (`+15`) | 100% verified by `ThirdPartyAssetsTest` |
| Existing `.material` assets | 14 | 14 | Reused (e.g., `RedBrick03.material` in Scene D) |
| Existing texture files (`.png`/`.jpg`) | 1,749 | 1,796 | Includes new 1K PBR diffuse/normal/roughness maps |
| Pre-existing unsupported `.obj`/`.mtl` source files | 816 | 816 | Preserved untouched; marked `NO` in `AssetSupportMatrix` |
| Duplicate Kenney Nature Kit GLBs (329 files) | 3 copies (`kenney_nature-kit/`, `models/GLTF format/`, `thirdparty/kenney/nature-kit/`) | Preserved untouched; suppressed via UI `Dedup` toggle | Canonical `thirdparty/` copy preferred by `AssetProvenanceDetails.detectDuplicates()` |
| Duplicate Kenney Building Kit GLBs (79 files) | 2 copies (`kenney_building-kit/`, `thirdparty/kenney/building-kit/`) | Preserved untouched; suppressed via UI `Dedup` toggle | Canonical `thirdparty/` copy preferred |
| Existing broken model references | 0 in bundled samples | 0 across bundled samples & 5 V06 demo scenes | Verified programmatically (`152/152` V06 refs exist) |

### Identified Pre-V06 Asset Gaps Addressed
- **Photorealistic PBR Vegetation & Southern African Flora:** Previously only stylized Kenney nature trees/bushes/flowers existed; no realistic PBR trees, bushes, ferns, grass, or authentic Southern African flora were bundled.
- **Photorealistic Rocks & Cliffs:** Previously only stylized low-poly Kenney rocks/cliffs existed; realistic sculpted cliff faces and boulders were missing for cinematic valleys and waterfalls.
- **Urban Street Furniture & Architectural Detail:** Modular Kenney building walls/roofs/stairs existed, but realistic street lamps, park benches, fire hydrants, concrete road barriers, chainlink fences, and industrial shutter windows were missing.

---

## 3. Verified CC0-1.0 Asset Acquisitions & Provenance

All 15 newly acquired models were downloaded from [Poly Haven](https://polyhaven.com/) at `1k` glTF 2.0 resolution on `2026-12-03` via `tools/thirdparty_assets.py` (MD5 verified against the Poly Haven API, SHA-256 hashed on disk, zero paid/restricted/unclear-license assets). Complete per-file SHA-256 records live in [`assets/licenses/manifest.json`](../../../assets/licenses/manifest.json).

| # | Asset ID | Category | Authors | Licence | Files | Storage | Southern African |
|---|---|---|---|---|---:|---:|---|
| 1 | `polyhaven-quiver-tree-01` | Vegetation > Trees | Dario Barresi, James Ray Cock, Rico Cilliers | `CC0-1.0` | 8 | 8.47 MB | Yes (Namaqualand) |
| 2 | `polyhaven-wild-rooibos-bush` | Vegetation > Bushes | James Ray Cock, Jenelle van Heerden | `CC0-1.0` | 5 | 2.35 MB | Yes (Namaqualand) |
| 3 | `polyhaven-fern-02` | Vegetation > Reeds & Ferns | Rico Cilliers, Rob Tuytel | `CC0-1.0` | 5 | 1.09 MB | Generic PBR |
| 4 | `polyhaven-shrub-01` | Vegetation > Bushes | Rico Cilliers | `CC0-1.0` | 5 | 6.56 MB | Generic PBR |
| 5 | `polyhaven-grass-medium-01` | Vegetation > Grass | Rico Cilliers, Rob Tuytel | `CC0-1.0` | 5 | 2.92 MB | Generic PBR |
| 6 | `polyhaven-dead-quiver-branch-01` | Vegetation > Trees (Fallen Branch) | Greg Zaal, Jenelle van Heerden | `CC0-1.0` | 5 | 2.58 MB | Yes (Namaqualand) |
| 7 | `polyhaven-namaqualand-boulder-02` | Rocks > Boulders | Greg Zaal, Rico Cilliers | `CC0-1.0` | 5 | 4.90 MB | Yes (Namaqualand) |
| 8 | `polyhaven-namaqualand-cliff-01` | Rocks > Cliffs | Jenelle van Heerden, Rico Cilliers | `CC0-1.0` | 5 | 4.33 MB | Yes (Namaqualand) |
| 9 | `polyhaven-rock-07` | Rocks > Stones | Jenelle van Heerden | `CC0-1.0` | 5 | 2.08 MB | Generic PBR |
| 10 | `polyhaven-modular-chainlink-fence` | Props > Fences | Amal Kumar, James Ray Cock | `CC0-1.0` | 8 | 6.95 MB | Generic PBR |
| 11 | `polyhaven-rollershutter-window-01` | Buildings > Modular | MP | `CC0-1.0` | 6 | 2.13 MB | Generic PBR |
| 12 | `polyhaven-street-lamp-01` | Props > Street Furniture | Josh Dean | `CC0-1.0` | 5 | 2.07 MB | Generic PBR |
| 13 | `polyhaven-painted-wooden-bench` | Props > Street Furniture | Kirill Sannikov | `CC0-1.0` | 5 | 1.90 MB | Generic PBR |
| 14 | `polyhaven-concrete-road-barrier` | Props > Roads | Amal Kumar | `CC0-1.0` | 5 | 3.58 MB | Generic PBR |
| 15 | `polyhaven-fire-hydrant` | Props > Street Furniture | Gonçalo Felício | `CC0-1.0` | 8 | 5.27 MB | Generic PBR |
| **Total** | **15 CC0-1.0 Models** | **All 4 Environmental Groups** | **Verified Poly Haven Creators** | **100% CC0-1.0** | **85** | **57.19 MB** | **5 authentic Namaqualand** |

*Honesty note:* Generic PBR vegetation (`fern_02`, `shrub_01`, `grass_medium_01`) and stylized Kenney Nature Kit trees/flowers are never mislabeled as indigenous Southern African species; only genuinely sourced Namaqualand Poly Haven scans (`quiver_tree_01`, `wild_rooibos_bush`, `dead_quiver_branch_01`, `namaqualand_boulder_02`, `namaqualand_cliff_01`) carry Southern African attribution.

---

## 4. Architecture & Implementation Summary

### Asset Browser, Provenance & Interactive Preview (`editor-core`, `engine-render`, `editor-desktop`)
- **`V06AssetCategory.java` (`editor-core`):** Deterministic category hierarchy (`All Assets`, `Vegetation` [Trees, Bushes, Grass, Flowers, Reeds & Ferns], `Rocks` [Stones, Boulders, Cliffs], `Buildings` [Residential, Commercial, Industrial, Modular], `Props` [Roads, Bridges, Fences, Street Furniture], `Materials`, `Textures`, `Other`).
- **`AssetProvenanceDetails.java` (`editor-core`):** Resolves full machine-readable provenance (`assetId`, `assetName`, `sourceUrl`, `authors`, `licenseId`, `licenseUrl`, `retrievedDate`, `format`, `conversion`, `sha256`, `bytes`, `attributionRequired`, `redistributionApproved`, `commercialApproved`, `desktopSupported`, `babylonSupported`) from `ThirdPartyManifest` + `OriginalAssets`, and detects duplicate folder copies while preferring canonical `thirdparty/` assets.
- **`AssetBrowserFilterModel.java` (`editor-core`):** Backward-compatible extension adding category tree filter, license filter (`CC0-1.0`, `CC-BY-3.0`, `ORIGINAL`, `UNRECORDED`), duplicate suppression (`hideDuplicates`), deterministic pagination (`pageIndex`, `pageSize`, `getPageAssets()`, `getPageCount()`), and cached per-category counts.
- **`ModelPreview.java` (`engine-render`) & `ModelThumbnails.java` (`editor-desktop`):** Added `fitToBounds()`, `getBoundsSize(Vector3)`, `getTriangleCount()`, `getMaterialCount()`, `getTextureCount()`, and `ModelThumbnails.cancelPending()` to cancel obsolete thumbnail jobs on filter/page changes.
- **`AssetPreviewWidget.java` & `AssetBrowserPanel.java` (`editor-desktop`):** 3-column `STUDIO` Asset Browser (`Category Tree | Grid/List View with Pagination & Drag-and-Drop | Horizontal 2-Column 3D Preview & Provenance`). The horizontal `AssetPreviewWidget` renders the live 3D model FBO alongside `< > + - Fit` controls, `Place in Scene` / `Scatter` buttons, bounds/triangle/material/texture stats, and full provenance/eligibility/runtime metadata without vertical clipping even inside the compact `1280×720` STUDIO bottom dock. Properly implements `Disposable` and is disposed cleanly in `EditorApplication.dispose()`.

### Bounded Deterministic Environmental Scattering (`editor-terrain`, `editor-desktop`)
- **`ScatterSettings.java` & `ScatterPlanner.java` (`editor-terrain`):** Added deterministic `seed`, hard-capped `maxInstances` (`1..500`, default `150`), `randomRotation`, `alignToTerrain`, `allowUnderwater` (default `false`), `eraseMode`, external V05 `waterLevel` refusal, and `ScatterPlanner.alignedRotation(terrain, x, z, yaw)`.
- **`LevelSession.java` & `LevelPalette.java` (`editor-terrain`, `editor-desktop`):** Enabled direct `.glb`/`.gltf` model scattering (in addition to prefabs), checks active `WaterBodyComponent` elevations via `highestWaterElevationAt(...)`, enforces per-stroke `maxInstances`, supports single-step undoable erase strokes, and exposes compact `Max Count`, `Seed`, `Rot:Rnd/Fix`, `Align:ON/OFF`, and `Erase:ON/OFF` controls in `LevelPalette`.
- **Instancing / LOD Evaluation (`RND-002`, `TD-096`):** Existing frustum object culling (`ObjectCulling`, `GDXUNITY_OBJECT_CULLING`) and chunked terrain LOD remain active and preserve individual editable entities, stable UUIDs, transforms, and colliders. Dedicated GPU mesh instancing was evaluated and **deferred** because (a) per-owner directive GPU benchmarks were excluded in V06, (b) `gdx-gltf` PBR shaders bind per-instance material/environment uniforms cleanly across our 22–57 entity scenes, and (c) deferring premature instancing complexity preserves individual entity selection, gizmos, and serialization without risk; instancing can be revisited in `V09` if measured valley draw calls justify it.

### Five V06 Demonstration Scenes (`assets/scenes/v06/`)
| Scene | File | Entities | Key Assets & Systems |
|---|---|---:|---|
| **Scene A — Forest Valley** | `assets/scenes/v06/v06-scene-a-forest-valley.json` | 29 | PBR `Valley.terrain`, V05 Clear Lake, Clear Day sky, Quiver Tree, Wild Rooibos, Ferns, Grass, Shrub, Namaqualand Boulders, Kenney Oak/Pine/Palm/Flowers |
| **Scene B — Mountain Waterfall** | `assets/scenes/v06/v06-scene-b-mountain-waterfall.json` | 22 | Photorealistic Namaqualand Cliffs & Boulders, V05 Cliff Waterfall + Plunge Lake, Golden Hour lighting, Ferns, Grass, Water Lilies, Pines |
| **Scene C — Residential** | `assets/scenes/v06/v06-scene-c-residential.json` | 57 | 4 closed parent-child modular houses (1- & 2-story Kenney Building Kit walls/windows/doors/roofs/stairs), Street Lamps, Wooden Benches, Fire Hydrant, Fences, Road, Trees |
| **Scene D — Urban** | `assets/scenes/v06/v06-scene-d-urban.json` | 48 | 3 closed multi-story modular buildings, Brick Industrial Warehouse (`RedBrick03.material` + Rollershutter Door & Window), Chainlink Fences, Concrete Road Barriers, Street Lamps, Fire Hydrant, Overcast sky |
| **Scene E — Action RPG** | `assets/scenes/v06/v06-scene-e-action-rpg.json` | 31 | Action RPG 3D playable Hero (`CharacterController3DComponent` + `PlayerComponent`), modular Ranger Outpost, Wooden River Bridge, Valley Lake & Cliff Waterfall, Quiver Trees, Wild Rooibos, Namaqualand Cliffs/Boulders, Street Lamp, Bench, Fire Pit, Wildlife (Fox, Rabbit) |

---

## 5. Automated Verification Results

### Java (24 Gradle Modules)
- **Command:** `.\gradlew.bat test --continue --max-workers=1 --offline --console=plain` (exit code **`0`**; `GDXUNITY_UPDATE_AUDIT` unset)
- **Post-polish verification:** `.\gradlew.bat :editor-desktop:test --tests "*StudioV06AssetBrowserUiTest" --tests "*AssetSupportMatrixTest" --tests "*ThirdPartyAssetsTest" --offline --max-workers=1 --console=plain` (exit code **`0`**)
- **Totals:** **440 suites, 2,739 tests total — 2,738 passed, 0 failed, 0 errors, 1 expected Windows skip** (`GameExporterTest.shouldKeepTheLauncherExecutableOnALinuxImage`), up `+10` new V06 Java tests from V05's `2,728` passed:
  - `editor-core`: `102` suites, `688` total (`687` pass, `1` skip) — `+3` `V06AssetBrowserAndProvenanceTest`
  - `editor-terrain`: `13` suites, `79` total (`79` pass) — `+5` `V06EnvironmentalScatterAndPlacementTest`
  - `editor-desktop`: `62` suites, `239` total (`239` pass) — `+2` `StudioV06AssetBrowserUiTest`, plus `ThirdPartyAssetsTest`, `AssetSupportMatrixTest`, `SampleInventoryTest`, `ActionInventoryTest` (`82` actions) all **PASS**
  - Remaining 21 modules: `263` suites, `1,733` pass, `0` fail, `0` errors.

### BabylonJS (`engine-babylon`)
- **TypeScript:** `npx tsc --noEmit` — exit **`0`**, **0 errors**.
- **Vitest:** `node node_modules/vitest/vitest.mjs run --maxWorkers=1` — **53/53 files, 572/572 tests passed** (`+2` `v06AssetInterop.test.ts`; re-verified `2/2` on final polished scene files).
- **Playwright Chromium E2E:** `npx playwright test` — **3/3 specs passed** (`v05Water.spec.ts`, `v06Assets.spec.ts`, `worldJourney.spec.ts`), `0` page errors.

---

## 6. Functional Rendering & Visual Evidence (15 Directly Inspected Captures)

*Per owner instruction, GPU performance benchmarks were NOT executed. All 15 screenshots below are real GPU-rendered frames (14 desktop LWJGL3 OpenGL `--smoke-test` runs exiting `0` with `0` Output Log / runtime errors + 1 real Chromium WebGL capture exiting `0` with `0` page errors) directly inspected for clipping, texture integrity, geometry alignment, lighting, and UI readability.*

| Capture | Resolution | Verified State & Visual Inspection Notes |
|---|---|---|
| [`evidence/v06/v06-01-browser-tree-grid-1280x720.png`](../evidence/v06/v06-01-browser-tree-grid-1280x720.png) | `1280×720` | STUDIO `Assets` drawer: Category Tree (`All Assets (2429)`, `Vegetation (153)`, `Trees (90)`...), clean 4-column thumbnail Grid, `< 1/3 >` pagination, `Dedup` active, live 3D `Quiver Tree 01` preview + `Place in Scene` / `Scatter` + metadata |
| [`evidence/v06/v06-02-browser-search-preview-1920x1080.png`](../evidence/v06/v06-02-browser-search-preview-1920x1080.png) | `1920×1080` | STUDIO `Assets` search (`namaqualand`): 8 matching CC0 assets, live 3D `Namaqualand Boulder 02` preview with `< > + - Fit`, `Bounds: 2.53 x 0.88 x 1.23`, `97964 tris \| 1 mat \| 3 tex`, `Place in Scene` / `Scatter` |
| [`evidence/v06/v06-03-browser-list-license-1280x720.png`](../evidence/v06/v06-03-browser-list-license-1280x720.png) | `1280×720` | STUDIO `Assets` List view (`Props` category): `[MODEL]` badges, thumbnails, file sizes, `CC0-1.0` tags, live 3D `Street Lamp 01` preview + provenance |
| [`evidence/v06/v06-04-scene-a-forest-valley.png`](../evidence/v06/v06-04-scene-a-forest-valley.png) | Desktop RT | Scene A — Forest Valley (Clear Day): PBR terrain, V05 translucent lake & shoreline foam, Quiver Tree, Wild Rooibos, Ferns, Boulders, Oak/Pine/Palm trees |
| [`evidence/v06/v06-05-scene-b-mountain-waterfall.png`](../evidence/v06/v06-05-scene-b-mountain-waterfall.png) | Desktop RT | Scene B — Mountain Waterfall (Golden Hour): Photorealistic Namaqualand cliffs & flanking boulders, animated waterfall + splash mist, plunge lake, lilies & ferns |
| [`evidence/v06/v06-06-scene-c-residential.png`](../evidence/v06/v06-06-scene-c-residential.png) | Desktop RT | Scene C — Residential: 4 closed 1- & 2-story modular houses with aligned walls/windows/doors/roofs/steps, street lamps, wooden benches, fire hydrant, fences, trees |
| [`evidence/v06/v06-07-scene-d-urban.png`](../evidence/v06/v06-07-scene-d-urban.png) | Desktop RT | Scene D — Urban (Overcast): Multi-story modular apartments, brick industrial warehouse, chainlink fences, road barriers, street lamps, fire hydrant |
| [`evidence/v06/v06-08-scene-e-action-rpg.png`](../evidence/v06/v06-08-scene-e-action-rpg.png) | Desktop RT | Scene E — Action RPG (`MEDIUM`): Third-person Hero outside modular Ranger Outpost overlooking lake, wooden bridge, Namaqualand cliff waterfall, street lamp, bench, ferns & boulders |
| [`evidence/v06/v06-09-lighting-night.png`](../evidence/v06/v06-09-lighting-night.png) | Desktop RT | Night lighting preset on Scene A: twilight sky, dark foliage silhouettes, moonlit water sheen |
| [`evidence/v06/v06-10-quality-low.png`](../evidence/v06/v06-10-quality-low.png) | Desktop RT | Functional `LOW` quality tier on Scene E: vertex-lit terrain, hard shadows, translucent waterfall without mist particles |
| [`evidence/v06/v06-11-quality-medium.png`](../evidence/v06/v06-11-quality-medium.png) | Desktop RT | Functional `MEDIUM` quality tier (default) on Scene E: PBR terrain splatting, soft PCF shadows, animated shoreline foam, bounded mist particles |
| [`evidence/v06/v06-12-quality-high.png`](../evidence/v06/v06-12-quality-high.png) | Desktop RT | Functional `HIGH` quality tier on Scene E: full-6 PBR terrain, high-res shadows, full waterfall mist & reflection detail |
| [`evidence/v06/v06-13-scatter-and-placement-studio.png`](../evidence/v06/v06-13-scatter-and-placement-studio.png) | `1280×720` | STUDIO viewport with `Objects → Scatter` active + Category Tree + Scene E loaded (`0` errors) |
| [`evidence/v06/v06-14-saved-reopened-scene.png`](../evidence/v06/v06-14-saved-reopened-scene.png) | `1280×720` | Reopened populated Scene C in STUDIO showing `Cottage North` selected with 3D gizmo, Transform & Box Collider 3D Inspector, and `Saved ✓` |
| [`evidence/v06/v06-15-babylonjs-assets.png`](../evidence/v06/v06-15-babylonjs-assets.png) | Chromium WebGL | BabylonJS web editor rendering Quiver Tree, Namaqualand Boulder, Wild Rooibos, Painted Wooden Bench, Kenney modular walls, Oak Tree, and Valley Pond (`0` page errors) |

### Visual Defects Caught & Fixed During Inspection
1. **Bottom-dock vertical clipping of `AssetPreviewWidget` & suffix selection:** First-pass captures showed the vertical preview layout scrolling below the compact `1280×720` bottom dock and filename-only `selectAssetPath` failing to resolve full paths. Fixed by refactoring `AssetPreviewWidget` into a horizontal 2-column split (`128×92` preview + controls left; Place/Scatter + metadata right), fixing `selectAssetPath` suffix resolution, and widening/clipping Grid tile labels.
2. **Modular wall pivot orientation in Scenes C, D, E:** First-pass captures revealed Kenney Building Kit `wall*.glb` spans the `Z` axis (`[-1, +1]`), causing crossed walls. Verified exact GLB accessor bounds and fixed all wall rotations/offsets into closed perimeters.
3. **Scene B visual cohesion:** Replaced two blocky orange Kenney cliff cubes with realistic `namaqualand_boulder_02` boulders flanking the Namaqualand cliff waterfall.
4. **Scene E wildlife scale & Hero placement:** First-pass captures exposed `rabbit.glb` and `fox.glb` authored at ~60× scale (`import_scale=60` produced giant silhouettes) and Hero spawning inside the lake basin. Fixed wildlife `import_scale` (`1.2` / `2.2`) and positioned the Hero on the dry west valley bluff overlooking the outpost, lake, bridge, and waterfall.

---

## 7. V06 Acceptance Gate Matrix (`G01`–`G10`)

| Gate | Requirement | Status | Evidence |
|---|---|---|---|
| **G01** | Existing asset audit completed without deleting existing files | **PASS** | §2 (`7,459 → 7,549`; Kenney duplicates identified and preserved) |
| **G02** | Newly acquired assets verified CC0-1.0 with full machine-readable provenance | **PASS** | 15 Poly Haven models (`85` files, `57.19 MB`) in `assets/licenses/manifest.json`; `ThirdPartyAssetsTest` & `V06AssetBrowserAndProvenanceTest` PASS |
| **G03** | Asset Browser tree, Grid/List, search, type/license filter, dedup, pagination, 3D preview & provenance | **PASS** | `V06AssetBrowserAndProvenanceTest`, `StudioV06AssetBrowserUiTest`, `v06-01`..`v06-03` |
| **G04** | Asset placement, transform, duplicate, delete, undo/redo, and bounded deterministic scatter | **PASS** | `V06EnvironmentalScatterAndPlacementTest` (`5/5` PASS), `v06-13`, `v06-14` |
| **G05** | Five populated demonstration scenes (Forest, Waterfall, Residential, Urban, Action RPG) | **PASS** | `assets/scenes/v06/*.json` (`152/152` refs valid), `StudioV06AssetBrowserUiTest`, `v06-04`..`v06-08` |
| **G06** | Lighting, shadows, fog, V05 water, and LOW/MEDIUM/HIGH functional quality integration | **PASS** | `v06-09`..`v06-12` (`0` GL/runtime errors across all tiers) |
| **G07** | Java ↔ BabylonJS interoperability & lossless scene persistence | **PASS** | `v06AssetInterop.test.ts` (`2/2`), `v06Assets.spec.ts` (`3/3` Playwright), `v06-15-babylonjs-assets.png` |
| **G08** | Full automated regression suites pass across all 24 Java modules & BabylonJS | **PASS** | Java `2,738/2,739` (`0` fail, `1` expected skip); Vitest `572/572`; `tsc` `0` errors; Playwright `3/3` |
| **G09** | Authoritative documentation, provenance ledgers, and asset matrix updated cleanly | **PASS** | `assets/assets.txt`, `AssetSupportMatrix`, `SampleInventory`, consolidated docs & this report |
| **G10** | Human interactive acceptance walkthrough (`V06-M01`..`M08`) | **MANUALLY NOT VERIFIED** | Awaiting owner interactive desktop & browser session (all `V01`–`V05` walkthroughs also remain open) |

---

## 8. Human Interactive Acceptance Checklist (`V06-M01`..`M08` — MANUALLY NOT VERIFIED)

- [ ] `V06-M01`: Open `STUDIO` `Assets` drawer at `1280×720` and `1920×1080`; navigate the Category Tree (`Vegetation`, `Rocks`, `Buildings`, `Props`), toggle `Grid` / `List`, toggle `Dedup`, filter by `CC0-1.0`, and page with `<` `>`.
- [ ] `V06-M02`: Search for `quiver`, `namaqualand`, and `street_lamp`; select each asset and interactively drag-orbit, zoom (`+`/`-`/scroll), and press `Fit` in the 3D `AssetPreviewWidget`; verify bounds, triangle count, author, licence, source URL, and runtime support fields.
- [ ] `V06-M03`: Click `Place in Scene` on a tree, boulder, and street lamp; drag-and-drop an asset from the browser into the 3D viewport; move, rotate, scale, duplicate, and undo/redo (`Ctrl+Z`/`Ctrl+Y`).
- [ ] `V06-M04`: Click `Scatter` on a Poly Haven vegetation/rock model (e.g., `wild_rooibos_bush` or `namaqualand_boulder_02`), configure `Max Count`, `Seed`, `Rot`, and `Align`, paint across dry terrain and across a V05 water body (confirming underwater refusal), switch `Erase: ON` to remove copies, and undo/redo in single steps.
- [ ] `V06-M05`: Open each of the 5 demonstration scenes under `assets/scenes/v06/` in `STUDIO` and inspect asset placement, modular building alignment, lighting, shadows, and water/waterfall integration.
- [ ] `V06-M06`: Edit and save a populated V06 scene, close and reopen the editor, and verify all placed/scattered assets, transforms, parent-child building hierarchies, and colliders restore cleanly.
- [ ] `V06-M07`: Enter `Play` mode on `v06-scene-e-action-rpg.json`, move the Hero around the Ranger Outpost, boulders, and terrain, and press `Stop`.
- [ ] `V06-M08`: Open a V06 scene in `engine-babylon` (`editor.html`), verify models load cleanly, save, and reopen on desktop.

---

## 9. Known Limitations & Explicit Scope Boundaries

1. **GPU Performance Benchmarks Intentionally Excluded:** Per explicit owner instruction, no frame-time/FPS/Intel Iris Xe benchmark suite was run in V06; formal valley performance budgets remain scheduled for `V09`.
2. **Legacy Duplicate Kenney Copies Preserved (Not Deleted):** 329 Kenney Nature Kit GLBs exist in 3 folders and 79 Kenney Building Kit GLBs exist in 2 folders; per owner instruction, no existing assets were deleted. The Asset Browser suppresses duplicate copies cleanly via its enabled-by-default `Dedup` toggle while keeping canonical `thirdparty/` paths.
3. **GPU Instancing / Mesh LOD Deferred (`RND-002`):** Deferred pending measured `V09` valley draw-call profiling; frustum `ObjectCulling` remains active and individual entity editability is preserved.
4. **High-Poly Photoscans:** Several Poly Haven 1K scans (`quiver_tree_01`, `namaqualand_boulder_02`, `shrub_01`) exceed 65,535 vertices and are split cleanly by `gdx-gltf` on load (verified 0 GL/runtime errors). Placing dozens of high-poly photoscans in a single view should be profiled during `V09`.
5. **Human Walkthrough Pending:** `V01`–`V06` interactive manual acceptance checklists remain **MANUALLY NOT VERIFIED**.
6. **Git Safety Confirmation:** No `git add`, `git commit`, `git push`, `git reset`, `git rebase`, `git clean`, `git stash`, or branch switch was performed.
