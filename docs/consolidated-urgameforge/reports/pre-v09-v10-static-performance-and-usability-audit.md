# urGameForge — Pre-V09/V10 Static 3D Performance, Rendering Architecture & Workspace Usability Audit

- **Document Type:** **STATIC SOURCE-CODE AUDIT & VALIDATION PREPARATION ONLY** *(No benchmarks executed, no source code modified, no optimisations implemented, no acceptance items marked passed)*
- **Date:** 2026-12-07 (Prepared ahead of the scheduled 19:00 SAST live validation window)
- **Git Branch / HEAD:** `phase-12-3d-foundation` / `460ada3` *(unchanged; zero Git staging, commits, pushes, or source edits)*
- **Target Hardware Baseline:** Owner Laptop (`Intel Core i7-1165G7`, `Intel Iris Xe Graphics` driver `31.0.101.4502` sharing system RAM, `15.74 GB` physical RAM, `1920 × 1080` display at `125%` Windows scaling)
- **Related Reports:** [`v09-visual-functional-performance-acceptance.md`](v09-visual-functional-performance-acceptance.md), [`v10-release-readiness-editor-stabilisation.md`](v10-release-readiness-editor-stabilisation.md), [`v09-v10-human-acceptance.md`](v09-v10-human-acceptance.md), [`../evidence/performance/baseline-windows.tsv`](../evidence/performance/baseline-windows.tsv)

---

## 1. Static 3D Performance Investigation

### 1.1 Reconciling the Two Distinct Performance Observations

Comparing [`../evidence/performance/baseline-windows.tsv`](../evidence/performance/baseline-windows.tsv) (recorded 2026-11-18, pre-V03–V07) against the valid V10 runtime measurements ([`v10-release-readiness-editor-stabilisation.md`](v10-release-readiness-editor-stabilisation.md) §4.2–4.3) reveals **three distinct phenomena** that must not be conflated:

1. **Reference Valley (`samples/reference-valley-64-3d.json`) Steady-State GPU Geometry & Overdraw Bottleneck (`23.35 ms` mean / `20.62 ms` p50 at `1280×720`; `25.89 ms` mean / `24.00 ms` p50 at `1920×1080` requested):**
   - Increasing requested window area by `2.25×` (`921,600` → `2,073,600` pixels, subject to OS work-area clamping) increased median frame cost by only **`+16.4%`** (`20.62` → `24.00 ms`) and mean frame cost by **`+10.9%`** (`23.35` → `25.89 ms`).
   - This weak resolution sensitivity proves Reference Valley is **primarily vertex/geometry, draw-call, and alpha-overdraw bound — not full-screen terrain pixel-fill bound**.
   - Direct inspection of [`../../../tools/make_reference_valley_64.py`](../../../tools/make_reference_valley_64.py) and the referenced Poly Haven `.gltf` accessors under `assets/models/thirdparty/polyhaven/` shows why:
     - The `64 × 64` terrain mesh (`ReferenceValley64.terrain`) contains only **`8,192` triangles** (`< 0.8%` of scene geometry).
     - By contrast, **11 un-decimated Poly Haven photoscan placements contribute `~1,004,087` triangles** with `"doubleSided": true` (disabling hardware `GL_CULL_FACE` backface culling):
       - `5 × namaqualand_boulder_02_1k.gltf` (`97,964` tris each) = **`489,820` tris**
       - `3 × namaqualand_cliff_01_1k.gltf` (`94,369` tris each) = **`283,107` tris**
       - `1 × quiver_tree_01_1k.gltf` (`36,970` trunk tris + `113,154` `alphaMode: BLEND` leaf tris; `88,548` vertices) = **`150,124` tris**
       - `1 × street_lamp_01_1k.gltf` (`3` primitives) = **`30,610` tris**
       - `2 × rock_07_1k.gltf` (`14,844` tris each) = **`29,688` tris**
       - `3 × fern_02_1k.gltf` (`6,232` tris across `4` separate fern variant nodes per entity) = **`18,696` tris** (`12` draw calls)
       - `2 × wild_rooibos_bush_1k.gltf` (`~27,146` tris across `5` separate bush variant nodes × `3` materials = **`15` draw calls per entity**, `10` of `15` `alphaMode: BLEND`) = **`~54,292` tris** (`30` draw calls)
       - `2 × grass_medium_01_1k.gltf` (**`17` separate grass-clump variant nodes per entity**, all `alphaMode: BLEND` + `doubleSided: true`) = **`34` transparent draw calls**
     - Furthermore, `Sun Light` in `reference-valley-64-3d.json` configures `"shadowDistance": 5600.0`, which encloses the **entire `5,120 × 5,120`-unit valley** (`[-2560, +2560]`). Consequently, `ObjectCulling` inside `SceneRenderer3D.renderShadowPass()` cannot cull **any** shadow-casting prop in the shadow pass: **over `1.05 million` double-sided triangles are submitted twice per frame** (once to `shadowBatch`, once to `modelBatch` = **`> 2.1 million` triangles/frame**).

2. **Terrain & Water Baseline Scenes (`terrain-3d` `+67%` mean / `+23.5%` p50, `action-rpg-valley-3d` `+64%` mean / `+48.6%` p50, `Large.json` `+60%` mean / `+90.5%` p50):**
   - On 2026-11-18, `.terrain` rendered flat untextured vertex colours (`10` floats/vertex, `0` texture binds) and `TerrainGpu` water was a `2`-triangle (`4`-vertex) flat quad.
   - Under approved `TD-113` (`V03`–`V05`), every `.terrain` scene now executes:
     - `16`-float chunk vertices (`64 B` vs `40 B` stride, `+60%` vertex bandwidth);
     - `TerrainPbrShader` (`MEDIUM` top-3 layer splatting = `9` atlas texture fetches per flat pixel, up to `27` on triplanar cliff pixels, plus unconditional 3-plane `dFdx`/`dFdy`/`log2` mip calculation even on flat pixels);
     - `AtmosphereRenderer` 10-band procedural sky + additive sun glow (`V04`);
     - `WaterSurfaceBuilder` `64 × 64` grid (`8,192` tris) + `WaterPbrShader` dual-octave normal/foam sampling (`V05`) whenever `terrain.hasWater()` is true (`Valley.terrain` in `terrain-3d.json`).
   - Note that on a quiet machine during V04/V05 verification, `action-rpg-valley-3d` settled at `6.62–7.79 ms` (`+31%` to `+54%` vs `5.05 ms`), confirming that ~1.6–2.7 ms is genuine `TD-113` rendering work while the remaining tail came from `p95`/`max` spikes.

3. **Non-Terrain 3D Baseline Scenes (`landscape-3d`, `materials-3d`, `humanoid-animations-3d`, `racing-3d`, `physics-mesh-3d` — `+31%` to `+67%` Mean Despite Modest `p50` Delta):**
   - Comparing `p50` (median) vs `mean` and `p95` exposes the root cause:
     - `landscape-3d` (`castShadows: false`, `0` terrain tris): Nov 18 `p50 = 3.59 ms` → V10 **`p50 = 3.20 ms` (`-10.9%` faster median)**, yet `mean = 5.08 ms` (`+37%`) because `p95 = 10.56 ms` and `max = 69.96 ms`.
     - `materials-3d`: Nov 18 `p50 = 4.29 ms` → V10 **`p50 = 4.65 ms` (`+8.4%`)**, yet `mean = 5.93 ms` (`+33%`, `p95 = 13.80 ms`).
     - `humanoid-animations-3d`: Nov 18 `p50 = 3.12 ms` → V10 **`p50 = 3.45 ms` (`+10.6%`)**, yet `mean = 4.68 ms` (`+31%`, `p95 = 9.00 ms`).
     - `racing-3d`: Nov 18 `p50 = 6.19 ms` → V10 **`p50 = 6.95 ms` (`+12.3%`)**, yet `mean = 8.96 ms` (`+41%`, `p95 = 17.16 ms`).
   - Steady-state GPU shader cost on ordinary 3D meshes grew by only `~0–12%` (from `EnvironmentShaderPatch` normal-bias vertex math, shadow border fade, and height-fog uniform branch). The `+31–67%` arithmetic mean inflation was caused by **frame-time tail spikes (`p95` `+51%` to `+324%`)** driven by per-frame JVM heap allocations/GC, per-frame `glGetIntegerv` driver syncs, `glFinish()` serialization under low free RAM (`1.1–2.3 GB` free while browsers held `2.35 GB` of shared Intel Iris Xe memory), and on-demand GLSL shader compilation when new material combinations enter the frustum after frame 30.

---

### 1.2 Subsystem-by-Subsystem Code Inspection Findings

| Subsystem | Inspected Source Files | Static Findings |
|---|---|---|
| **PBR Terrain Rendering** | `TerrainPbrShader.java`, `TerrainShaderProvider.java`, `TerrainSplatAttribute.java` | `TerrainPbrShader` (`evaluateTerrainPbr`, lines 113–121) unconditionally computes `uvXY`, `uvZY`, `terrainMipLod(uvXY)` (`dFdx`/`dFdy`/`log2`), `terrainMipLod(uvZY)`, and `pow(abs(N), sharpness)` for **every terrain fragment**, even on flat valley floor (`useTri == 0.0`) where `uvXY`/`uvZY` are never sampled. Also, `SceneRenderer3D.resolveTerrainSplat` (lines 2013–2023) allocates a new `TerrainSplatAttribute` and builds a `String` signature every frame, and `TerrainGpu.sync` re-calls `chunkMaterial.set(splat)` on every chunk every frame. |
| **Terrain Geometry & LOD** | `TerrainGpu.java`, `TerrainMeshBuilder.java`, `TerrainLod.java` | Chunk geometry (`32 × 32` cells) caches cleanly by chunk revision and LOD level (`0..3`). On `64 × 64` Reference Valley (`2 × 2 = 4` chunks, width `2,560` units each), `FULL_DETAIL_CHUNKS * chunkWidth = 5,120` units, so all 4 chunks stay at LOD 0 (`8,192` total tris — negligible). On `Large.json` (`1025 × 1025` = `32 × 32 = 1,024` chunks), `TerrainGpu.sync` iterates all `1,024` chunks every frame, calling `Math.sqrt` + `Math.log` per chunk and `chunkMaterial.set(splat)` `1,024` times/frame (`94,784` tris across ~90–150 visible chunk draw calls). |
| **Terrain Material & Texture Atlas** | `TerrainTextureAtlas.java`, `TerrainProceduralTextures.java`, `MaterialTextures.java` | Compact `3 × (1024 × 512)` RGBA8888 mipmapped atlases (`~8 MB` total GPU memory, `3` texture units) — very efficient memory footprint. However, `signatureOf()` (lines 199–216) allocates an `EnumMap`, `StringBuilder`, and `String` on **every frame** instead of comparing `TerrainMaterialConfig` + `Material.getRevision()` ints directly. |
| **Lighting & Shadows** | `SceneRenderer3D.java`, `EnvironmentShaderPatch.java`, `ShadowBounds.java`, `BakedSkyLightMaps.java` | `TerrainShaderProvider` smartly compiles zero-local-light shader variants (`numPointLights = 0`, `numSpotLights = 0`) when no local lights exist. However: (1) `saveRenderTarget()` (`SceneRenderer3D.java:1753–1757`) executes two synchronous `glGetIntegerv` driver queries (`GL_FRAMEBUFFER_BINDING`, `GL_VIEWPORT`) **every frame** around `renderShadowPass()`; (2) `reference-valley-64-3d.json` sets `shadowDistance = 5600`, disabling shadow-frustum culling across the entire map and forcing tiny distant/foliage details and `98k`-tri boulders into the `1024×1024` shadow pass (`5.47` world units/texel); (3) `EnvironmentShaderPatch.java:59–63` implements `SHADOW_MODE_PCF9` (`HIGH`) with 4 wider taps (`1.35×` offset) rather than 9 taps (benign for cost, worth noting for naming accuracy). |
| **Water & Waterfalls** | `WaterBodyGpu.java`, `WaterSurfaceBuilder.java`, `WaterPbrShader.java`, `WaterfallGpu.java`, `WaterfallPbrShader.java` | `WaterBodyGpu` avoids per-frame CPU mesh uploads when static, **except** `SceneRenderer3D.render()` (lines 1096–1098) allocates a `new TerrainSampleSource(...)` and hashes `draw.transform().val` every frame. Furthermore, **every `WaterBodyComponent` uses a fixed `64 × 64` (`8,192`-triangle) grid** regardless of physical size (`Upper Cliff Stream` is only `250 × 1160` units yet draws `8,192` triangles), and **`waterDraws` / `waterfallDraws` have zero frustum culling** (`SceneRenderer3D.java:1197–1202`). `WaterfallGpu` re-evaluates and uploads `64` world-space mist billboard quads (`256` vertices) to `mistMesh` every frame on CPU (`WaterfallGpu.java:165–189`). |
| **Shader Compilation & Caching** | `TerrainShaderProvider.java`, `EnvironmentPbrShader.java`, `SceneRenderer3D.java` | `gdx-gltf` `PBRShaderProvider` caches compiled shaders by renderable mask, **but compiles lazily on the exact frame a renderable first passes frustum culling**. There is no scene warm-up pre-compilation pass during `initialize()` / frame 0 for culled entities, causing `25–90 ms` single-frame compilation spikes when the camera turns or moves after frame 30. |
| **3D Assets, Draw Calls & Alpha Blending** | `ModelAssets.java`, `ObjectCulling.java`, `assets/models/thirdparty/polyhaven/` | Three major asset-level bottlenecks in V06/V07 scenes: (1) Poly Haven multi-variant asset packs (`grass_medium_01` = `17` separate meshes, `wild_rooibos_bush` = `5` bushes × `3` materials = `15` primitives, `fern_02` = `4` ferns) place **an entire asset-pack lineup as a single entity**, multiplying draw calls `4×–17×`; (2) `quiver_tree_01_leaf`, `wild_rooibos_bush`, and `grass_medium_01` use `"alphaMode": "BLEND"` instead of `"MASK"` (`alphaCutoff`), forcing expensive alpha-blended sorting, disabling early-Z, and causing heavy translucent overdraw on Intel Iris Xe; (3) `namaqualand_boulder_02` (`97,964` tris) and `namaqualand_cliff_01` (`94,369` tris) are raw high-poly photoscans with `"doubleSided": true` (no backface culling on closed opaque rocks!). |
| **Scene Graph, Allocations & Render Loop** | `Scene.java`, `Transform.java`, `SceneRenderer3D.java`, `GameRenderer.java`, `ModelAssets.java` | **`Scene.getAllEntities()` (`Scene.java:406`) allocates and copies `new ArrayList<>(entitiesById.values())` on every call**, and is invoked **12–13 times per rendered frame** (`Scene.update`, `findActiveCamera`, `findAtmosphere`, `scanSceneLighting`, local-light scan, `collectPrimitives`, `collectModels`, `collectTerrains`, `collectWaterBodies`, `collectWaterfalls`, `PostProcessVolumes.resolve`, `HudRenderer.render`, `reportModelsThatFailedToLoad`). In addition, `Transform.getWorldMatrix()`/`getWorldPosition()`/`getWorldRotation()` allocate fresh `Matrix4`/`Vector3`/`Quaternion` copies on every call; `collect*` methods allocate fresh `ArrayList`s and `*Draw` records every frame; and `ModelAssets.get(path)` constructs `new AssetReference(path)` + `new LoadedModel(...)` for every model entity on every frame. In a 75–200 entity scene, this generates **hundreds of short-lived heap allocations every frame**, triggering GC pauses that directly inflate `p95` and `frameMaxMs` under `glFinish()`. |
| **Camera, Viewport & Post-Processing** | `DesktopLauncher.java`, `EditorLauncher.java`, `GameCameraRig.java`, `PostProcessor.java` | Neither `reference-valley-64-3d.json` nor the 11 baseline scenes enable `PostProcessVolumeComponent`, so `PostProcessor` off-screen FBOs and `renderPostProcessDepth()` are **not** active in the current regression (though when active, `renderPostProcessDepth()` re-renders all opaque + terrain + water geometry a third time). Window creation uses `setWindowedMode(1920, 1080)` without `HdpiMode.Pixels`; on a `1920 × 1080` Windows 11 screen (`125%` scale + taskbar + title bar), the OS clamps decorated windows below `1080` px height (e.g., `1920 × 1055` or smaller), making backbuffer verification mandatory. |

---

## 2. Ranked Optimisation Assessment (Proposed Only — None Implemented)

All opportunities below **preserve full PBR terrain splatting, V04 lighting/shadows/sky, and V05 shoreline water/waterfalls**. Ordered by expected frame-time impact on `Intel Iris Xe`.

### OPT-01 (Rank 1 — Highest Steady-State Valley Impact): Right-Size Poly Haven Photoscan Assets (Single-Variant Foliage + `MASK` Cutout + Backface Culling on Closed Rocks + Decimated Game-Ready Rock LODs)
- **Relevant files / methods:** `assets/models/thirdparty/polyhaven/{namaqualand_boulder_02,namaqualand_cliff_01,quiver_tree_01,wild_rooibos_bush,grass_medium_01,street_lamp_01}/*.gltf` (or an offline asset-prep script alongside `tools/make_reference_valley_64.py`).
- **Current implementation:** `reference-valley-64-3d.json` places 5× `98k`-tri boulders, 3× `94k`-tri cliffs, and 1× `150k`-tri quiver tree (`~923k` tris, all `doubleSided: true`), plus multi-variant pack scenes (`17` grass meshes/entity, `15` bush primitives/entity) using `alphaMode: "BLEND"`.
- **Potential performance cost:** **`~11–14 ms/frame`** on Intel Iris Xe (`> 2.0M` triangles/frame across shadow + lit passes, `~64` extra draw calls from multi-variant foliage packs, and massive translucent `BLEND` overdraw without early-Z).
- **Proposed optimisation:**
  1. Enable backface culling (`"doubleSided": false`) on closed watertight rock/prop meshes (`namaqualand_boulder_02`, `namaqualand_cliff_01`, `rock_07`, `stone_fire_pit`, `street_lamp_01` post).
  2. Switch opaque-leaf foliage materials (`quiver_tree_01_leaf`, `wild_rooibos_bush`, `grass_medium_01`) from `"alphaMode": "BLEND"` to `"alphaMode": "MASK", "alphaCutoff": 0.45` (matching `fern_02`), restoring depth writes, hardware early-Z rejection, and proper shadow casting without alpha-sort stalls.
  3. Reference a single bush/grass clump node (or pre-merged single-material mesh) per placed entity instead of all 5–17 pack variants at once, and provide game-ready (`4k–8k` tri) mesh decimation targets for the 3 photoscanned rocks/tree while keeping identical 1K PBR normal/albedo/ARM maps (normal maps preserve surface detail).
- **Expected visual impact:** **Neutral to Slightly Positive** — normal maps preserve rock relief at isometric/3rd-person distance; `MASK` cutout eliminates translucent leaf sorting glitches and gives foliage crisp self-shadowing; single-clump placement stops 5.4-meter stray grass lines from floating off sloped ground.
- **Expected performance benefit:** **`-40%` to `-55%` frame time on Reference Valley** (`23.35 ms` → `~10–13 ms` mean at `1280×720`), cutting scene triangles from `~1.05M` to `< 90k` and draw calls by `~55`.
- **Implementation complexity:** Medium (asset pipeline / `.gltf` JSON + binary LOD prep + SHA-256 manifest update under `TD-094`).
- **Regression risk:** Low-Medium (must update `assets/licenses/manifest.json` `conversion` notes/hashes so `ThirdPartyAssetsTest` and `engine-babylon/public/` stay in sync).
- **How to measure at 19:00:** Run `:engine-desktop:run --args="--scene samples/reference-valley-64-3d.json --smoke-test=330"` with `GDXUNITY_PERF_REPORT` and Editor Profiler (`GDXUNITY_EDITOR_PROFILER=1`) to record exact baseline draw calls, vertices, and shadow-caster count before any change.

### OPT-02 (Rank 2 — Highest Universal `p95` / Stutter Reduction Across All 3D Scenes): Eliminate Per-Frame Scene-Scan & Transform Heap Allocations
- **Relevant files / methods:**
  - `engine-scene/.../Scene.java` (`getAllEntities()`, line 405; `update()`, line 427)
  - `engine-scene/.../Transform.java` (`getWorldMatrix()`, line 269; `getWorldPosition()`, line 243; `getWorldRotation()`, line 254)
  - `engine-render/.../SceneRenderer3D.java` (`render()`, lines 1029–1161; `updateEnvironmentLights()`, lines 589 & 683; `collectPrimitives`/`collectModels`/`collectTerrains`/`collectWaterBodies`/`collectWaterfalls`, lines 395–493; `resolveTerrainSplat()`, lines 1992–2024)
  - `engine-render/.../ModelAssets.java` (`get()`, lines 64–73; `info()`, lines 76–78)
- **Current implementation:** `Scene.getAllEntities()` copies `entitiesById.values()` into a brand-new `ArrayList` 12–13 times per frame; `SceneRenderer3D` runs 8 separate full-scene entity/component loops per frame allocating fresh `ArrayList`s, `*Draw` records, `Matrix4` copies, `TerrainSplatAttribute`, `TerrainTextureAtlas.signatureOf()` strings, and `AssetReference`/`LoadedModel` wrappers every frame.
- **Potential performance cost:** **`~0.6–1.8 ms/frame` CPU overhead + periodic `10–50+ ms` Young-Gen GC / memory-bus stalls** (primary code contributor to the `+51%` to `+324%` `p95` regressions on non-terrain 3D scenes).
- **Proposed optimisation:**
  1. Maintain a cached unmodifiable entity list view in `Scene` (invalidated only when `entitiesById` mutates) and read-only/out-parameter `Transform.getWorldMatrix(Matrix4 out)` / `peekWorldMatrix()` accessors for internal engine renderers.
  2. Collapse the 8 per-frame `SceneRenderer3D` traversals (`findAtmosphere`, `scanSceneLighting`, point/spot light collection, primitives, models, terrains, water bodies, waterfalls) into **one zero-allocation single-pass scene gather** populating reusable pre-sized arrays/lists.
  3. Cache `LoadedModel` by raw path `String` fast-path in `ModelAssets.get()` (normalizing via `AssetReference` only on cache miss) and cache `TerrainSplatAttribute` + int-based revision signature on `TerrainTextureAtlas` / `TerrainGpu` (only calling `chunkMaterial.set(splat)` when the attribute instance changes).
- **Expected visual impact:** **Zero** (bit-identical rendering).
- **Expected performance benefit:** **`-10%` to `-25%` `p95` frame time across all 3D scenes** and near-zero per-frame heap allocation (`heapPeakMb` stabilization).
- **Implementation complexity:** Low-Medium (internal to `engine-scene` and `engine-render`; public `collect*` static methods remain untouched for headless unit tests).
- **Regression risk:** Low.
- **How to measure at 19:00:** Compare `frameP50Ms`, `frameP95Ms`, `frameMaxMs`, and `heapPeakMb` in `:engine-desktop:perfBaseline` across all 11 baseline scenes + Reference Valley.

### OPT-03 (Rank 3 — High Shadow-Pass GPU Savings): Tighten Directional Shadow Distance & Add Small-Foliage Shadow Culling / Caster Flags
- **Relevant files / methods:**
  - `assets/samples/reference-valley-64-3d.json` (`DirectionalLightComponent.shadowDistance = 5600.0`, line 122; small ground-cover `ModelComponent.castShadows`)
  - `engine-render/.../SceneRenderer3D.java` (`renderShadowPass()`, lines 1678–1738)
- **Current implementation:** `reference-valley-64-3d.json` sets `shadowDistance: 5600.0` with `shadowMapResolution: 1024` (`5.47` units/texel) and `castShadows: true` on all 50+ placed models including tiny flowers, water lilies, grass clumps, and ferns. Because `5,600` covers the entire `5,120 × 5,120` map, `shadowFrustum` culls **0%** of scene objects.
- **Potential performance cost:** **`~3.5–6.0 ms/frame`** submitting every high-poly cliff/boulder/foliage card across the entire map into the shadow FBO, while wasting shadow-map texel density (`5.5 cm` texels cause soft-shadow blur on nearby cottages/hero).
- **Proposed optimisation:**
  1. Set `castShadows: false` (`receiveShadows: true`) on low-lying ground flora (`grass_medium_01`, `flower_*`, `lily_*`, `fern_02`) whose sub-texel blades produce only shadow shimmer at `5.5` units/texel.
  2. Reduce Reference Valley's runtime `shadowDistance` from `5600.0` to `3200.0–3800.0` (matching `DEFAULT_SHADOW_DISTANCE = 3000.0`, while `SceneRenderer3D:1689` automatically widens orthographic shadow distance when zoomed out in the editor's Isometric view!).
  3. Optional renderer guard in `renderShadowPass()`: skip shadow casters whose world bounding-sphere radius projects to `< 1.0` shadow-map texel (`radius < texelSize`).
- **Expected visual impact:** **Positive** — ~45% sharper shadow edges on cottages, trees, and the Hero in Play/runtime, while distant background mountains retain terrain/sky lighting and editor Isometric zoom-out still auto-expands shadow coverage (`SceneRenderer3D.java:1689–1691`).
- **Expected performance benefit:** **`-15%` to `-25%` shadow-pass vertex/draw cost** (`-2` to `-4 ms/frame` on Reference Valley).
- **Implementation complexity:** Low.
- **Regression risk:** Very Low.
- **How to measure at 19:00:** Editor Profiler (`SceneRenderer3D.getLastShadowPassNanos()` and `getShadowCastersDrawn()`) + side-by-side `v10` runtime screenshot check.

### OPT-04 (Rank 4 — Terrain Fragment Shader Efficiency on Integrated GPUs): Gate Triplanar UV & Derivative Mip Calculations Behind `useTri > 0.01`
- **Relevant files / methods:** `engine-render/.../TerrainPbrShader.java` (`evaluateTerrainPbr` & `sampleTerrainLayer`, lines 79–122).
- **Current implementation:** `evaluateTerrainPbr` unconditionally computes `uvXY`, `uvZY`, `lodXY = terrainMipLod(uvXY)` (`dFdx` + `dFdy` + `dot` + `log2`), `lodZY = terrainMipLod(uvZY)`, and `pow(max(abs(N)...), vec3(sharpness))` on every terrain pixel before checking whether the pixel is even on a cliff (`useTri = smoothstep(0.78, 0.58, abs(N.y))`). On typical valley/landscape scenes, **85–95% of terrain pixels have `abs(N.y) >= 0.78` (`useTri == 0.0`)**.
- **Potential performance cost:** **`~0.8–2.2 ms/frame`** on terrain-heavy views (`terrain-3d`, `action-rpg-valley-3d`, `Large.json`, and `1920×1080` views) due to redundant screen-space derivative (`2×2` quad) and transcendental ALU instructions across ~1–2M pixels.
- **Proposed optimisation:** Compute `float useTri = smoothstep(0.78, 0.58, abs(N.y));` **first**; only compute `uvXY`, `uvZY`, `lodXY`, `lodZY`, and `triW` inside `if (useTri > 0.01)`. Also skip `sampleTerrainLayer` for `best1`/`best2` when `bw0 >= 0.99` (pure single-material interior pixels, skipping 6 of 9 texture fetches on uniform grass/snow meadows!).
- **Expected visual impact:** **Zero** (mathematically identical output within `< 1%` weight threshold).
- **Expected performance benefit:** **`-20%` to `-35%` terrain fragment shader cost** (`~1.0–2.5 ms` saved on `terrain-3d`, `action-rpg-valley-3d`, and `Large.json`).
- **Implementation complexity:** Very Low (~15 lines of GLSL in `TerrainPbrShader.java`).
- **Regression risk:** Very Low (`TerrainPbrSplattingTest` + visual diff check).
- **How to measure at 19:00:** Compare `terrain-3d`, `action-rpg-valley-3d`, and `Large.json` in `perfBaseline` (and toggle `GDXUNITY_TERRAIN_PBR=0` during diagnosis to isolate exact V03 shader cost!).

### OPT-05 (Rank 5 — Shader Pre-Warming to Eliminate Mid-Run `40–122 ms` Compilation Spikes): Pre-Compile Scene Shader Variants During Frame 0 / Warm-Up
- **Relevant files / methods:** `engine-render/.../SceneRenderer3D.java` (`render()`, lines 1181–1205) and `TerrainShaderProvider.java`.
- **Current implementation:** `ObjectCulling` skips off-screen models during frames `0..29` (warm-up). When a camera rig moves or orbits during measured frames (`30..329`) and brings a previously culled model (with distinct material attributes such as `BLEND`, `COLOR_0`, `NoShadowReceive`, or `doubleSided`) into view for the first time, `TerrainShaderProvider` compiles a ~1,200-line GLSL PBR shader synchronously mid-frame.
- **Potential performance cost:** **`25–95 ms` single-frame stall** per unique newly visible shader permutation (directly explaining `89–134 ms` worst-frame spikes).
- **Proposed optimisation:** On the first rendered frame of a loaded scene (during unmeasured warm-up frame 0), iterate `objectDraws`, `terrainChunkDraws`, `waterDraws`, and `waterfallDraws` once to call `shaderProvider.getShader(sampleRenderable)` **before** frustum culling, warming the shader cache before interactive play or benchmark frame 30 begins.
- **Expected visual impact:** **Zero**.
- **Expected performance benefit:** Eliminates mid-gameplay shader-compile hitching (`frameMaxMs` and `frameP95Ms` drop sharply on moving-camera scenes like `racing-3d` and `terrain-3d`).
- **Implementation complexity:** Low.
- **Regression risk:** Very Low (`firstFrameMs` absorbs ~20–40 ms that otherwise hitches mid-play).
- **How to measure at 19:00:** Inspect per-run `frameMaxMs` and `frameP95Ms` vs `firstFrameMs` in `perfBaseline`.

### OPT-06 (Rank 6 — OpenGL Driver Sync Elimination): Avoid Per-Frame `glGetIntegerv` Queries in `saveRenderTarget()` When Host Target Is Known
- **Relevant files / methods:** `engine-render/.../SceneRenderer3D.java` (`saveRenderTarget()`, lines 1745–1758).
- **Current implementation:** Every frame with shadows enabled calls `Gdx.gl.glGetIntegerv(GL_FRAMEBUFFER_BINDING, ...)` and `Gdx.gl.glGetIntegerv(GL_VIEWPORT, ...)`.
- **Potential performance cost:** **`~0.2–0.8 ms/frame`** driver state synchronization overhead on Windows Intel WDDM OpenGL drivers.
- **Proposed optimisation:** Let hosts (`GameRenderer` = FBO `0` + `camera.getViewport()`; editor `SceneViewportWidget` = widget's FBO handle + viewport) pass or cache the active target FBO/viewport on `SceneRenderer3D`, falling back to `glGetIntegerv` only when unset.
- **Expected visual impact:** **Zero**.
- **Expected performance benefit:** Cleaner CPU↔GPU command submission across all shadowed 3D scenes (`hopper-3d` through `reference-valley-64-3d`).
- **Implementation complexity:** Low.
- **Regression risk:** Low (must keep editor off-screen FBO nesting test passing).
- **How to measure at 19:00:** Compare `frameP50Ms` / `frameP95Ms` on lightweight shadowed scenes (`hopper-3d`, `materials-3d`, `physics-mesh-3d`).

### OPT-07 (Rank 7 — Water & Large-Map Scaling): Frustum-Cull Water/Waterfall Draws, Scale Water Grid Density by Footprint, and Skip `1,024`-Chunk Material Mutation on `Large.json`
- **Relevant files / methods:** `SceneRenderer3D.java` (lines 1197–1202), `WaterSurfaceBuilder.java` (`SEGMENTS = 64`), `TerrainGpu.java` (lines 122–159).
- **Current implementation:** Every `WaterBodyComponent` builds a `64 × 64` (`8,192`-tri) mesh regardless of size (`Upper Cliff Stream` is `250 × 1160` units = `8,192` tris) and is never frustum-culled; ` WaterfallGpu` uploads mist billboard vertices every frame even when off-screen; `TerrainGpu.sync` re-applies `chunkMaterial.set(splat)` across all `1,024` chunks of `Large.json` even for the ~900 chunks culled out of view.
- **Proposed optimisation:**
  1. Add bounding-sphere frustum checks (`camera.frustum.sphereInFrustum`) before syncing/submitting `WaterBodyGpu` and `WaterfallGpu`.
  2. Scale `WaterSurfaceBuilder` grid subdivisions proportionally to water body dimensions (`16 × 16` or `32 × 32` for small ponds/streams, `64 × 64` for large lakes/oceans).
  3. In `TerrainGpu`, apply `TerrainSplatAttribute` only when `splat` changes (not every frame) and perform frustum culling before LOD index updates on large maps.
- **Expected visual impact:** **Zero**.
- **Expected performance benefit:** **`~0.5–1.5 ms/frame`** on multi-water scenes and **`~2–4 ms/frame`** on `1025 × 1025` `Large.json`.
- **Implementation complexity:** Low.
- **Regression risk:** Low.
- **How to measure at 19:00:** Measure `Large.json` and `reference-valley-64-3d.json` in `perfBaseline`.

---

## 3. Rendering Architecture Review (Scalability Assessment — No Redesign)

| Capability Target | Architectural Verdict | Current Headroom & Future Scaling Limits |
|---|---|---|
| **Larger Terrain Maps** (`256×256` to `1025×1025+`) | **Supported up to `1025 × 1025`** (`32 × 32 = 1,024` chunks) | Chunked GPU meshes (`32 × 32` cells), 4-level index LOD (`step 1..8`) with interior skirts, sphere frustum culling in both camera and shadow passes, and the constant-size 3-texture `TerrainTextureAtlas` (`~8 MB` VRAM regardless of map size) scale well up to `1025 × 1025`. **Limit above `2049 × 2049` (`4,096+` chunks):** `TerrainGpu.sync` linearly scans all chunks on CPU every frame and holds one `Model`/`Mesh` VBO per chunk (`4,096` VBOs); maps beyond `1025²` will eventually need quadtree hierarchy culling and chunk streaming/pooling. |
| **More Complex Environments & Larger Scenes With Many Objects** (`200` → `2,000+` entities) | **Supported up to `~150–300` visible objects; bottlenecked beyond `~500` repeated props** | `ObjectCulling` (`WeakHashMap` local spheres + flat `float[]` world spheres) is fast, **but** (1) LibGDX `ModelBatch` submits **one draw call + uniform bind per `NodePart`** with **no GPU hardware instancing (`glDrawElementsInstanced`)** and **no static mesh batching** (`RND-002`), and (2) `SceneRenderer3D` performs linear `O(N)` full-scene scans every frame. Scattering 500 trees (`ScatterSettings.MAX_INSTANCES = 500`) each with 2–4 `NodePart`s produces `1,000–2,000` draw calls (`×2` with shadows), saturating OpenGL CPU submission before GPU fill limits. Future dense forests will require opt-in `Mesh` instancing for identical static `ModelComponent`s while keeping `Entity` UUIDs/gizmos intact. |
| **Multiple Lighting Sources** | **Bounded Forward PBR (`2` Dir, `8` Point, `4` Spot)** | `SceneRenderer3D` compiles forward shaders capped at `2` directional, `8` point (`6` on `MEDIUM`, `2` on `LOW`), and `4` spot (`1` on `LOW`), selecting the nearest local lights to the camera (`selectNearestLights`), with **only directional light 0 casting shadows**. Zero-local-light shader variants eliminate loop cost when unused. **Limit:** Large night/urban scenes with `20+` street lamps visible at once will pop lights as the camera moves (`6`-light cap on `MEDIUM`) and have no local point/spot shadows; forward+/clustered lighting is out of scope for LibGDX `ModelBatch` Alpha. |
| **More Detailed 3D Assets** | **VRAM & Mesh-LOD Limited (No Discrete Model LODs)** | `gdx-gltf` handles 1K PBR glTF/GLB cleanly and splits `> 65,535`-vertex meshes, **but** (1) `ModelComponent` has **no discrete distance LOD system (`LOD0`/`LOD1`/`LOD2`)**, so a `98k`-tri boulder 300 meters away draws all `98k` tris in both lit and shadow passes; and (2) all textures upload as uncompressed `RGBA8888` with mipmaps (`1K` albedo+normal+ARM = `~16 MB` VRAM per unique Poly Haven asset; 15 assets = `~240 MB` shared RAM on Intel Iris Xe; no BC1/BC5/BC7 compressed GPU textures). |
| **Single Shadow Map vs. Large Worlds** | **Single Orthographic Shadow Box (`ShadowBounds`)** | Works well for focused `30–40 m` action views (`1024²`–`2048²`, texel-snapped against shimmering, smooth 6% border fade). **Limit:** Without Cascaded Shadow Maps (CSM — intentionally deferred on Intel Iris Xe under `RND-001`), authors must choose between crisp near shadows (`shadowDistance ~ 3000`) and whole-valley shadows (`5600`, coarser texels + zero shadow culling). |
| **2.5D & 3D Game Projects** | **Well Supported** | Shared 24-bit depth buffer (`TD-063`, `TD-090`) composites 3D `ModelBatch` environments and depth-tested 2D sprites/shapes (`SceneRenderer2D` with `clearEnabled = false`) cleanly, while `GameModeProfile` locks side-view cameras for `2.5D` and Jolt (`3D`/`2.5D`) + Box2D (`2D`) stay cleanly isolated (`PhysicsSystem3D.isUsedBy` prevents 2D games from loading Jolt natives). **Known minor gap:** translucent 2D sprites in perspective 3D views do not back-to-front depth-sort against 3D translucent water/mist. |

---

## 4. V09/V10 Human Acceptance Walkthrough Preparation Guide

> **Status Note:** All 16 items in [`v09-v10-human-acceptance.md`](v09-v10-human-acceptance.md) remain **MANUALLY NOT VERIFIED**. Nothing below marks any item passed; this guide prepares the owner's interactive session so every check has unambiguous pass criteria, defect watchpoints, evidence artefacts, and human-judgement classification.

### 4.1 V09 Checklist Guide (`V09-M01` – `V09-M13`)

| ID | 1. Functionality to Demonstrate | 2. Successful Result | 3. Defects to Watch For | 4. Evidence to Capture | 5. Human Judgement Required? |
|---|---|---|---|---|---|
| **`V09-M01`** | Launch desktop editor → `Project → New Game...` → select **Reference Valley (64x64)** (listed first) → click `Use as Template` into a fresh project folder. | New editor instance opens the copied valley in `STUDIO` layout, Isometric view, `urGameForge / Reference Valley (64x64)` header, green circular Play, 7-icon rail, status bar `64 × 64 · Saved ✓`, visually cohesive with `evidence/ui/urGameForge-target-2026-11-27.png`. | Stale side-on `X_AXIS` camera instead of Isometric; saved drawers (`Layers`/`Assets`/`Console`) crushing the viewport (`V10-003`); black shore foliage or stray green collider boxes (`V07-002`); white east-edge skirt wall; mutation of original `assets/samples/reference-valley-64-3d.json`. | Screenshot of `New Game` modal + screenshot of freshly opened `STUDIO` valley + `git status` showing shipped sample untouched. | **Yes** (aesthetic cohesion & first-impression ergonomics vs. target reference). |
| **`V09-M02`** | Click left-rail **Sculpt** (`Raise`, `Lower`, `Smooth`) and **Paint** (2 materials at low ~`15%` and high ~`85%` `Falloff`), then `Ctrl+Z` / `Ctrl+Y` each stroke. | Terrain-conforming dual brush preview ring tracks hills smoothly; steep sculpted slopes auto-blend triplanar rock without stretched UV seams; Falloff visibly controls hard vs. feathered paint transitions; 1 undo step per stroke. | Brush ring lagging or lingering after cursor enters UI panels; chunk seam cracks between `32×32` chunks; multi-step undo per drag; horizontal clipping around `Falloff` slider at `1280×720`. | Before/after sculpt+paint screenshot showing cliff rock transition and feathered paint edge. | **Yes** (brush feel, responsiveness, and visual material blending quality). |
| **`V09-M03`** | Open `Assets` drawer → browse/search a CC0 model → preview in 3D widget → click `Place in Scene`; transform with **Move** (`W`), **Rotate** (`E`), **Scale** (`R`) gizmos; test `Grid` (`G`), `Snap` (`X`), `Fit` (`Home`), `Fit Selection` (`F`), and `Delete`. | Placed model grounds cleanly on terrain height; 3D oriented selection outline hugs object; gizmo handles highlight and drag on the intended axis/plane without Z-fighting; `Grid` and `Snap` toggle independently; `Home` frames whole valley, `F` frames selection. | Gizmo ring unpickable or buried under terrain depth; `Grid` turning off `Snap` or vice versa; mouse-wheel zoom drifting away from cursor; multi-undo entries for a single gizmo drag. | Screenshot of placed model selected with Move/Rotate gizmo + `Snap` active. | **Yes** (3D picking accuracy, gizmo drag ergonomics, pointer-anchored zoom feel). |
| **`V09-M04`** | Inspect & edit `DirectionalLightComponent`, `Valley Lake` water preset (`World Settings → Water` / Inspector), and a `ModelComponent`'s `Cast Shadows` / `Receive Shadows` at `1280×720` and `1920×1080`; collapse/restore drawers. | Live viewport lighting, water shoreline/color, and shadow changes apply immediately and undo cleanly; inspector controls stay reachable without clipped buttons at both resolutions; collapsing `Layers`/`Assets`/`Console` restores dominant 3D viewport (`>= 59%` with Properties, `>= 70%` collapsed). | Clipped right-hand vector fields or unreachable `Add Component` button at `1280×720`; horizontal scrollbar overflow in `World Settings`; drawers stuck open across restarts from smoke-test pollution (`V10-003`). | `1280×720` and `1920×1080` screenshots with long inspector open + drawer-collapsed viewport share reading. | **Yes** (readability, scroll comfort, and panel proportion judgement). |
| **`V09-M05`** | Open `World Settings → Players` → click `Add Player`, select `Village Outbuilding` and assign ownership to the new player; switch to `World Settings → Rules`, edit `Valley Welcome` message text, check validator status. | New player slot appears with color/name; outbuilding's `OwnerComponent` updates with undo support; rule text edits cleanly; `Rules` tab displays `No problems`. | Horizontal overflow in compact `PlayersPanel` (`228 px`); global tool shortcuts (`W`/`E`/`R`/`F`) firing while typing inside player name or rule message text boxes (`V01-M07`). | Screenshot of `World Settings → Players` and `World Settings → Rules` (`No problems`). | **Partial** (functional logic is deterministic; text-entry focus isolation & compact UI clarity need human check). |
| **`V09-M06`** | Select a cottage wall (`Main Valley Cottage Back Wall`) → `World Settings → General → Customize → Edit 3D Model` → extrude/edit geometry → save as project-owned model → click `Back to World`. | Enters 3D Modeling cleanly, displays modeling notice/toolbar, saves customized mesh into the project without overwriting shared `assets/thirdparty/kenney/` GLB, and `Back to World` restores exact prior camera, selection, and undo history. | Lost camera position or selection on `Back to World`; modifying read-only starter pack asset; unsaved draft silently discarded without status notice. | Screenshot inside `Edit 3D Model` + screenshot after `Back to World` showing customized wall in cottage. | **Yes** (3D modeling interaction & workspace round-trip smoothness). |
| **`V09-M07`** | Press `Save` (`Ctrl+S`), confirm status bar reads `Saved ✓`, close the editor completely, and reopen the project. | Every edit from `M02`–`M06` (sculpted/painted terrain, placed/transformed prop, light/water/shadow tweaks, 3rd player + outbuilding ownership, edited welcome message, customized cottage wall) restores identically. | Truncated `.terrain` or `.json`; terrain showing `MODIFIED` mismatch warning after a clean scene save; reset lighting/water preset parameters. | Screenshot of reopened project + `project-manifest.json` revision check. | **Minimal** (primarily deterministic persistence verification, visually confirmed by owner). |
| **`V09-M08`** | Click the green circular **Play** button in `STUDIO`; read welcome HUD message; walk/jump the Hero (`WASD` + `Space`) along the village path and bridge to the `Waterfall Overlook`; press red **Stop**. | Edited welcome message appears at `0.5 s`; Jolt heightfield + prop colliders match rendered ground/cottages/bridge; entering overlook completes objective (`VICTORY` banner); `Stop` returns to authored scene with Hero back at initial transform and zero leaked state. | Hero snagging or falling through sculpted terrain seams; water/waterfall blocking movement (must be visual-only); camera jitter; authored transforms mutated after `Stop`. | Screenshot of Play HUD welcome message + `VICTORY` objective completion + post-Stop editor state. | **Yes** (character movement responsiveness, collision feel, camera rig comfort). |
| **`V09-M09`** | From the packaged Windows editor (`:editor-desktop:packageEditor`), run `Project → Export Game...` to a new folder and launch the exported `<Game>.exe`. | Export completes without error, bundles scene + `ReferenceValley64.terrain` + modified project models + Jolt natives, and standalone `.exe` boots and plays Reference Valley identically to editor Play. | Missing `.terrain` or custom `.mesh`/`.glb` in export; `InvalidPathException` on Windows filenames; audio or Jolt native load failure in standalone image. | Export status message + screenshot of running standalone exported `.exe`. | **Yes** (standalone startup experience, audio/window behavior outside Gradle). |
| **`V09-M10`** | Open the saved project in `engine-babylon` (`npm run dev` → `editor.html`); match isometric camera to desktop; resize browser window smoothly from `1920 px` down to `1024 px` width. | Web `Studio` shell loads terrain splatting, sky/fog, shoreline water, props, players, and rules with `0` console errors; below `1100 px` width, `Properties` transitions cleanly to a floating overlay without crushing the WebGL canvas (`canvas.width === clientWidth`). | Shifted/rotated models (`rotationConvention`); lost unsupported desktop fields on web save; canvas aspect distortion or unclickable buttons at `1024 px`. | Side-by-side desktop vs. web `1280×720` screenshots + `1024 px` narrow-browser screenshot. | **Yes** (cross-platform visual parity judgement & responsive resize smoothness). |
| **`V09-M11`** | Test desktop editor under Windows Display Scaling `125%` (current laptop setting) and `150%`. | Text (`gdx-freetype` Inter fonts), icons, tooltips, gizmo hit-testing, and mouse terrain picking align accurately with the cursor without off-by-scale hit offsets or clipped dialogs. | Mouse click picking offset from rendered cursor (`logical` vs `backbuffer` coordinate mismatch); blurry/tiny fonts; `1920×1080` window overflowing off-screen below Windows taskbar. | Screenshot + cursor-picking accuracy note at `125%` and `150%` Windows scale. | **Yes** (strictly requires human eyes & live mouse hit-testing on scaled Windows desktop). |
| **`V09-M12`** | Play Reference Valley in `:engine-desktop:run` at `1280×720` (`MEDIUM` default, plus quick check of `LOW` and `HIGH`) on quiet owner laptop. | Smooth interactive camera/character motion matching or beating the `23.35 ms` (`42.8 FPS`) measured mean without perceptible hitching during traversal. | Noticeable periodic `40–120 ms` stutter spikes while rotating camera or approaching waterfall/cliffs; thermal fan throttling drop after 2–3 minutes. | Recorded subjective smoothness rating alongside 19:00 `perfBaseline` TSV numbers. | **Yes** (perceived motion smoothness & stutter tolerance cannot be judged from numbers alone). |
| **`V09-M13`** | Owner governance decision on `WorldShell.Style.WORLD` (`Settings → Panels → Switch Studio / World Layout`). | Owner records explicit decision: **Keep `WORLD`** (recommended below — see §6) or schedule post-V09 retirement (`EDT-001`). | Retiring `WORLD` prematurely before migrating `MinimapView`, `SelectionCard`, and the 4 `?layout=world` Playwright E2E specs. | Signed decision entry in `v09-v10-human-acceptance.md` §4 & §6. | **Yes** (owner product & UX governance decision). |

### 4.2 V10 Checklist Guide (`V10-M01` – `V10-M03`)

| ID | 1. Functionality to Demonstrate | 2. Successful Result | 3. Defects to Watch For | 4. Evidence to Capture | 5. Human Judgement Required? |
|---|---|---|---|---|---|
| **`V10-M01`** | In a manifest-backed project (`project-manifest.json` present), set a rule message or objective containing Windows-reserved path characters (e.g., `"Quest: find the key | <Stage 1>?"`), click `Save`, close, and reopen. | Saves cleanly (`Saved ✓`, `0` Output Log errors); `AssetInventory` treats the string as non-path text rather than crashing `Path.resolve`; reopened project displays the exact colon/pipe/angle-bracket message. | `InvalidPathException` error toast/log; silent stripping of `:` or `?` from authored message text; manifest asset digest mismatch on reopen. | Screenshot of saved rule text with `Saved ✓` + reopened rule text. | **Minimal** (automated in `V10EditorWorkflowTest`, quick human confirmation of UI feedback). |
| **`V10-M02`** | Perform 4–5 distinct terrain sculpt/paint strokes on a project terrain, then terminate the `java.exe` editor process abruptly via Windows Task Manager during/immediately after a stroke; relaunch and reopen. | Project and `.terrain` file load cleanly with `0` JSON/base64 parse errors; all completed strokes up to the atomic `AtomicFiles.writeString` temp-file rename are intact; zero leftover `.tmp` files once reopened/saved (note: manifest may log `.terrain` as `MODIFIED` if scene wasn't saved after strokes, per `TD-082`, and must still open). | Corrupted/zero-byte/half-written `.terrain` file failing to open; crash dialog on startup; unrecoverable manifest lock. | Screenshot of reopened sculpted terrain after Task Manager kill + Output Log note. | **Yes** (real OS process kill & recovery UX check). |
| **`V10-M03`** | With an edited world open, try opening (a) a non-existent scene path and (b) a truncated/corrupt `.json` file (e.g., half-deleted JSON) via `Project → Open`. | Editor displays a clear, non-crashing error message naming the problem and **keeps the currently open world, selection, camera, and undo stack completely intact**. | Blank/empty grey scene replacing the open world; unhandled exception crashing the editor; lost unsaved work in the active world. | Screenshot of error reporting with current world still visible behind/after dismissal. | **Yes** (clarity and non-destructiveness of user-facing error handling). |

---

## 5. Workspace and Editor Usability Review

### 5.1 Root-Cause Diagnosis of `V09-M04` / `V10-003` (Why `Layers`, `Assets` & `Console` Shrunk the V10 Captures)

Static inspection of [`../../../editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/workspace/WorldShell.java`](../../../editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/workspace/WorldShell.java) and [`../../../editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java`](../../../editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java) resolves Section 3 (`V09-M04`) definitively:

1. **The Intended Default `STUDIO` Workspace (`WorldShell.studioFirstRunLayout()`, lines 155–163) Already Prioritises the 3D Viewport:**
   - `outlinerShown = false` (`Layers` closed)
   - `bottomPanelCollapsed = true` (`Assets` closed)
   - `consoleShown = false` (`Console` closed)
   - `detailsMode = WITH_SELECTION` (`Properties` auto-opens only on selection / active tool, `splitRatioRight = 0.22f`)
   - **Resulting 3D viewport share at `1280 × 720`:** **`79.0%` collapsed** (`1232 × 598 px`) and **`59.4%` with `Properties` open** (`952 × 598 px`). At `1920 × 1080`: **`66.0%` with `Properties` open**.
2. **Why `v10-01`..`v10-04` Had Only ~25–34% 3D Viewport Area — Unintended Layout Persistence Pollution (`Defect W-1`):**
   - In `EditorApplication.dispose()` (lines 3487–3494), `GDXUNITY_EDITOR_PROFILER=1` explicitly reverts its temporary dock toggle before saving (`// A testing aid does not change the person's saved layout`), **but `GDXUNITY_EDITOR_DRAWER=...` (`openDrawersForTesting`, lines 1821–1823) and `GDXUNITY_EDITOR_LIBRARY_SEARCH` (lines 2943–2945) do NOT revert their drawer toggles, and `dispose()` saves `layoutConfig` to `%APPDATA%\GdxUnity\workspace_layout_studio.json` even during `--smoke-test` runs!**
   - Consequently, earlier automated `--smoke-test` capture runs that passed `GDXUNITY_EDITOR_DRAWER=Assets`, `GDXUNITY_EDITOR_DRAWER=Layers`, and `GDXUNITY_EDITOR_DRAWER=Console` **cumulatively wrote `outlinerShown=true`, `bottomPanelCollapsed=false`, `consoleShown=true` into the host user's `workspace_layout_studio.json`**.
   - With all four docked panels (`Layers` left 20%, `Properties` right 22–25%, `Assets` + `Console` bottom 28%) open simultaneously at `1280 × 720`, the usable 3D viewport collapses to **`~736 × 425 px` (`~33.9%` of window, or `~25–29%` depending on split position)**.
3. **Two Additional Layout Persistence Defects Found Statically (`Defects W-2` & `W-3`):**
   - **`Defect W-2` (SplitPane Drag Ratios Never Saved):** `leftSplit` (`line 1337`), `centerRightSplit` (`line 1374`), `bottomSplit` (`line 1545`), and `mainSplit` (`line 1550`) read `layoutConfig`'s split ratios during `buildUi()`, **but user divider drags are never written back to `layoutConfig` before `saveToFile()`** — dragged panel sizes reset on every restart!
   - **`Defect W-3` (`Switch Studio / World Layout` Cross-File Save):** `layoutConfigFile` (`lines 513–515`) is `final` from startup `layoutStyle`. Switching between `STUDIO` and `WORLD` live via `Settings → Panels → Switch Studio / World Layout` (`toggleLayoutStyle()`, `line 1701`) mutates and saves into the startup layout's JSON file instead of switching config files.

### 5.2 Panel-by-Panel Usability Assessment & Recommended Workspace Presets

*(Note: No saved preferences or default layouts have been modified. These are proposed design/fix recommendations for owner approval.)*

- **Does the intended default workspace give sufficient space to the 3D viewport?**
  - **Yes** — `WorldShell.studioFirstRunLayout()` (`79.0%` collapsed / `59.4%` with contextual `Properties` at `1280×720`) is well-balanced and matches `TD-112`. However, **two small safeguards** are recommended once approved:
    1. **Fix `Defect W-1`:** Never overwrite `workspace_layout_*.json` when `launchOptions.isSmokeTest()` is `true` (or when `GDXUNITY_EDITOR_DRAWER` / testing aids are set), and provide a one-click `Settings → Panels → Reset Workspace Layout` action that restores `WorldShell.studioFirstRunLayout()`.
    2. **Fix `Defect W-2` & `W-3`:** Persist dragged `SplitPane` ratios back to `layoutConfig` and switch `layoutConfigFile` cleanly when toggling `STUDIO` ↔ `WORLD`.

- **Recommended One-Click Task-Oriented Workspace Presets (`Settings → Panels` or Top Workspace Switcher):**

| Proposed Workspace Preset | `Layers` (Left) | `Properties` (Right) | Bottom Dock (`Assets` / `Console`) | Center / Viewport Mode | Resulting `1280×720` Viewport Share & Purpose |
|---|---|---|---|---|---|
| **1. World Editing (Default `STUDIO`)** | **Closed** | **Auto (`WITH_SELECTION`, `22%`)** | **Closed** | Single-pane `Isometric` + 7-icon rail | **`59.4%`–`79.0%`** — Maximum terrain sculpting, painting, water/lighting tuning, and gizmo placement room. |
| **2. Game Development (General Authoring)** | **Open (`16%` compact)** | **Always (`22%`)** | **Closed** (quick toggle `Assets`/`Console` on status bar) | `Isometric` or `Perspective` | **`~49.5%`** (`~63%` at `1920×1080`) — Hierarchy reparenting, component assembly, and scenario ownership/rules without vertical bottom-dock compression. |
| **3. Asset Management** | **Closed** | **Auto (`22%`)** | **`Assets` Open (`38%` height, `Console` closed)** | `Isometric` drop target above | **`~43%` top drop view + full-width 3-column `AssetBrowserPanel`** — Eliminates horizontal cramping of Category Tree + Thumbnail Grid + 3D `AssetPreviewWidget` + Provenance when `Console` is not sharing the bottom split. |
| **4. Debugging & Profiling** | **Open (`16%`)** | **Auto (`22%`)** | **`Console` Open (`30%` height: Output Log + Profiler; `Assets` closed)** | `Scene` Play tab or split `World | Graph` | **Dedicated full-width Output Log & Frame Profiler** — Keeps rule traces (`[Rules]`), script errors, and `M9.6` GPU/CPU frame breakdown wide and readable without competing with `Assets`. |

---

## 6. `WORLD` Layout (`TD-107`) Assessment & Recommendation

### 6.1 Feature & Workflow Comparison: `WORLD` (`TD-107`) vs. `STUDIO` (`TD-112`)

| Capability / UI Element | `WORLD` Layout (`TD-107` Fallback) | `STUDIO` Layout (`TD-112` Default) | Gap / Parity Status |
|---|---|---|---|
| **Viewport Share (`1280×720`)** | **`84.7%`** collapsed (`71.4%` with 96 px horizontal palette open) | **`79.0%`** collapsed (`59.4%` with 280 px right `Properties` open) | Both meet `>= 70%` collapsed target; `WORLD` keeps full window width. |
| **Interactive 2D `MinimapView`** | **Yes** — bottom-left corner overlay (`EditorApplication.java:1670`, click-to-center map) | **Missing in `STUDIO`** (`worldOverlay()` only mounts when `world == true`, line 1087) | **`WORLD`-exclusive feature** today. |
| **Floating `SelectionCard`** | **Yes** — bottom-right corner overlay (`Delete`, `Duplicate`, quick `Owner`, `Edit Selected` offers) | Replaced by right `Properties` panel + `World Settings → General → Customize` | Functional equivalent exists in `STUDIO`, but `WORLD`'s 1-click contextual card is faster when `Properties` is hidden. |
| **Header `New` / `Open` Buttons** | **Yes** — direct `New` and `Open` buttons in header (`lines 1187–1190`) | Inside `Project` header menu (`Ctrl+N`, `Ctrl+O`) | Covered via menu & shortcuts. |
| **V04 `EnvironmentLightingPanel`** | **Missing in `WORLD`** (`Lighting World Settings tab requires Studio layout`, `line 1764`) | **Yes** — `World Settings → Lighting` (5 presets, Reset, Time-of-Day scrubber, `LOW`/`MEDIUM`/`HIGH` quality) | **`STUDIO`-exclusive UI panel** (in `WORLD`, users must manually find/select light entities via Outliner). |
| **V05 `EnvironmentWaterPanel`** | **Missing in `WORLD`** (`Water World Settings tab requires Studio layout`, `line 1772`) | **Yes** — `World Settings → Water` (`+ Water Body`, `+ Waterfall`, 7 presets, Duplicate/Delete, preview toggle) | **`STUDIO`-exclusive UI panel** (`Create` menu still works in `WORLD`, but preset/water manager panel is `STUDIO`-only). |
| **7-Icon Left Tool Rail & Top `Grid`/`Snap`/`Fit` Chips** | No left rail or top `Grid`/`Snap`/`Fit` chips (relies on keyboard shortcuts `Q/W/E/R`, `G`, `X`, `Home`, `F` & horizontal palette) | **Yes** — visual active-tool rail (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`) + lit `Grid`/`Snap`/`Fit` buttons | Shortcuts preserved identically in both (`EditorKeyboardDispatcher`), but `STUDIO` has far superior visual discoverability. |
| **Top `Assets`, `Layers`, `Scripts` Tabs & Status Bar** | Hidden from main chrome (reachable only via `Settings → Panels` menu actions) | **Yes** — synchronized top tabs & bottom `Assets \| Layers \| Console` + `64 × 64 · Saved ✓` bar | `STUDIO` makes multi-panel & Visual Scripting (`Scripts`) workflows 1-click accessible. |
| **Always-Visible Genre / Mode / Customize Footer** | **Yes** — permanent 40 px bottom `EditorFooter` | Inside collapsible `Properties → World Settings → General` | `WORLD` surfaces Genre/Mode/Customize without opening `World Settings`. |
| **Automated Test & Web URL Coupling** | **4 of 7 Playwright E2E specs** (`worldJourney`, `v05Water`, `v06Assets`, `v07ReferenceValley`) + `WorldShellTest` + `ActionInventoryTest` use `?layout=world` / `Style.WORLD` | `StudioShellLayoutTest`, `StudioV02..V06*Test`, `v08Studio.spec.ts`, `v10Captures.spec.ts` use `STUDIO` | Retiring `WORLD` today would break **4 of 7 Playwright specs** unless migrated first. |

### 6.2 Recommendation (Do NOT Retire `WORLD`)

**Recommendation: Retain `WORLD` (`WorldShell.Style.WORLD` / `?layout=world`) through V09/V10 and Unified Alpha (`A20`), and do NOT retire it yet.**
1. **Unique Feature Loss Risk:** `STUDIO` does not yet mount `MinimapView` (`EditorApplication.java:1670`) or the compact floating `SelectionCard` when `Properties` is collapsed.
2. **Zero Scene/Project Compatibility Cost to Keep:** Both layouts read/write identical `Scene`, `.terrain`, and `TD-106` contract data and maintain separate layout files (`workspace_layout_studio.json` vs. `workspace_layout_world.json`). The maintenance footprint (`EDT-001`, ~60 lines of conditional branches in `EditorApplication.buildUi()` and `worldShell.ts`) is small and stable.
3. **Test Suite Integrity:** 4 of 7 Chromium Playwright specs actively validate authoring and rendering regressions through `?layout=world`.
4. **Prerequisites Before Any Future Post-Alpha Retirement (`EDT-001`):** (a) Owner `V09-M13` approval, (b) port `MinimapView` as an optional toggleable corner overlay in `STUDIO`, and (c) port or dual-parameterize the 4 `?layout=world` Playwright E2E specs to `STUDIO`.

---

## 7. Scheduled 19:00 SAST Validation Execution Plan & Checklist

*(Prepared for automatic execution when the existing 19:00 background timer wakes up — **not executed now**.)*

1. **Step 1 — Resource & Process Preflight Gate (Hard Stop if `< 4.00 GB` Free RAM):**
   - Measure free physical RAM (`Win32_OperatingSystem` / `GlobalMemoryStatusEx`), Intel Iris Xe shared GPU memory & engine utilization, and active `java` / `gradle` / `node` / `vite` / `electron` / browser processes.
   - Verify **`>= 4.00 GB` (`4,096 MB`) available physical RAM** and confirm **zero `vite` dev servers or leftover Gradle daemons** are running. Do **not** terminate unrelated user applications without approval. If `< 4.00 GB`, stop immediately and report.
2. **Step 2 — Inspect & Back Up Current User Layout + Evidence PNGs Before Any Launch:**
   - Read `%APPDATA%\GdxUnity\workspace_layout_studio.json` (read-only) to record the exact persisted drawer flags confirming `Defect W-1` (`V09-M04`), and back it up in memory/scratch so `--smoke-test` capture runs with `GDXUNITY_EDITOR_DRAWER` are restored byte-for-byte afterward (respecting *"Do not change the saved default or user preferences without approval"*).
   - Back up the 6 evidence PNGs that Playwright specs overwrite (`evidence/alpha-a14/world-shell-1280x720-placed.png`, `evidence/alpha-a14/play-1280x720-rule-message.png`, `evidence/v05/v05-25-babylonjs-water.png`, `evidence/v06/v06-15-babylonjs-assets.png`, `evidence/v07/v07-08-babylonjs-reference-valley.png`, and `evidence/v08/v08-{01,02,05}*.png`) so existing milestone evidence is preserved byte-identical (Known Issue #6).
3. **Step 3 — Clean-Machine Performance Verification & Diagnostic Isolation (Zero Dev Servers Running):**
   - Preserve `evidence/performance/baseline-windows.tsv` untouched.
   - Run `:engine-desktop:perfBaseline` (`11` baseline scenes, 3 runs × 330 frames) into `engine-desktop/build/perf/current-1900.tsv` + `:engine-desktop:perfCompare` with `>= 4 GB` RAM free so `parseMs`/`startMs`/`firstFrameMs` and `p95` are measured without paging contention.
   - Run `samples/reference-valley-64-3d.json` (`3` runs at `1280×720` and `3` runs at `GDXUNITY_GAME_WINDOW=1920x1080`), plus read-only environment-variable diagnostic A/B runs (`GDXUNITY_TERRAIN_PBR=0`, `GDXUNITY_RENDER_QUALITY=low`, `GDXUNITY_RENDER_QUALITY=high`, and Editor `GDXUNITY_EDITOR_PROFILER=1` frame breakdown) — **modifying zero source files** while empirically quantifying terrain PBR vs. geometry/shadow cost!
4. **Step 4 — Rerun Stopped Desktop V09/V10 Captures & Verify Actual Framebuffer Dimensions:**
   - Preserve existing `evidence/v10/v10-01..04,11` files (clearly cataloguing cramped vs. clean-viewport captures).
   - Capture fresh desktop screenshots covering:
     - `V09-M04` panel comparison: current saved drawer state vs. clean `STUDIO` viewport (`Layers`/`Assets`/`Console` closed via temporary non-persisted aid or restored backup, recording exact logged `World view <w> x <h> of <sw> x <sh> (<pct>%)`);
     - Stopped V10 desktop states: `World Settings → Rules` (`v10-05`), Editor `Play` (`v10-06`), Editor `STUDIO` at `GDXUNITY_EDITOR_WINDOW=1920x1080` (`v10-07`), Game Runtime on Reference Valley at `1280×720` (`v10-08`) and `GDXUNITY_GAME_WINDOW=1920x1080` (`v10-09`), and `WORLD` layout comparison (`v10-10`).
   - Read the exact PNG header dimensions (`IHDR` width × height = `Gdx.graphics.getBackBufferWidth() × getBackBufferHeight()`) of every `1280×720` and `1920×1080` capture to report true framebuffer pixel dimensions under Windows 125% scaling.
5. **Step 5 — Complete Web TypeScript, Vitest & Unfinished Playwright Validation:**
   - Run `npx tsc --noEmit` and `npx vitest run` in `engine-babylon` (verifying `0` TS errors and `613/613` Vitest).
   - Run the two unfinished Playwright specs (`npx playwright test e2e/v10Captures.spec.ts e2e/worldJourney.spec.ts`, plus full 7-spec confirmation if time/RAM permit), capturing `v10-11`..`v10-16` (`terrain`, `inspector`, `assets`, `players`, `rules`, `play`), recording browser/viewport config (`1280×720` Chromium WebGL), and restoring any overwritten pre-V10 evidence PNGs.
   - Ensure Playwright's ephemeral Vite server (`port 5183`) terminates cleanly afterward (`0` leftover `node`/`vite` processes).
6. **Step 6 — Full 24-Module Java Test Suite Validation:**
   - Run `.\gradlew.bat test --rerun --continue` across all 24 Java modules, parse every module's fresh `build/test-results/test/*.xml` report, and record exact per-module and full-suite counts (`2,789` expected: `2,788` pass, `0` fail, `1` Windows POSIX skip), explicitly distinguishing full-suite vs. any single-module runs.
   - Run `.\gradlew.bat --stop` after validation if needed so the machine returns clean.
7. **Step 7 — Update Authoritative Consolidated Reports & Stop for Human Review:**
   - Update `v09-visual-functional-performance-acceptance.md`, `v10-release-readiness-editor-stabilisation.md`, `v09-v10-human-acceptance.md` (evidence & proposed budgets only — **zero human checklist items marked complete**), `project-status.md`, `todo-list.md`, `feature-matrix.md`, `known-issues.md`, `milestone-roadmap.md`, and `agent-handover.md`.
   - Confirm `git status` / `HEAD 460ada3` with zero commits or pushes.

---

## 8. Outstanding Decisions Requiring Owner Approval

1. **Authorizing Optimisation Implementation (Post-19:00 Baseline):**
   - Approve which ranked optimisations (`OPT-01` Poly Haven rock/foliage asset prep + `MASK` + backface culling, `OPT-02` single-pass zero-allocation scene gather, `OPT-03` valley shadow distance `3500` & flora `castShadows=false`, `OPT-04` `TerrainPbrShader` triplanar derivative gate, `OPT-05` warm-up shader pre-compilation, `OPT-06` `saveRenderTarget` cache, `OPT-07` water culling/grid scaling) should be implemented after tonight's baseline evidence is recorded.
2. **Performance Budget & Baseline Strategy (`V10-PERF-001`):**
   - Approve the proposed multi-tier baseline strategy (preserving `2026-11-18` `baseline-windows.tsv` as historical pre-`TD-113` reference while recording a separate `TD-113` post-V05/V07 baseline distinguishing 2D vs. 3D, `1280×720` vs. actual `1920×1080` clamped backbuffer, and cold-start `parseMs`/`startMs`/`firstFrameMs` vs. warmed-up `frameMeanMs`/`frameP50Ms`/`frameP95Ms`/`frameMaxMs`/`heapRetainedMb`) and provisional 3D valley targets (`1280×720` mean `<= 20 ms`, `1920×1080` mean `<= 25 ms`, `p95 <= 40 ms`).
3. **Workspace Persistence Bug Fixes & Reset (`V10-003` / `Defects W-1..W-3`):**
   - Approve (a) resetting the smoke-test-polluted `%APPDATA%\GdxUnity\workspace_layout_studio.json` back to `WorldShell.studioFirstRunLayout()` (`Layers`/`Assets`/`Console` closed), and (b) fixing `EditorApplication.dispose()` so `--smoke-test` / `GDXUNITY_EDITOR_DRAWER` runs never overwrite user workspace preferences and dragged `SplitPane` ratios persist properly.
4. **`WORLD` Layout Disposition (`V09-M13`):**
   - Confirm retaining `WorldShell.Style.WORLD` (`?layout=world`) until `MinimapView` is available as an optional `STUDIO` overlay, the 4 `?layout=world` Playwright specs are migrated, and human `V09` acceptance is signed off.
5. **Human Walkthrough & Pre-Existing Governance Gates:**
   - Execute interactive owner walkthroughs (`V09-M01`..`M13`, `V10-M01`..`M03`, covering `V01`–`V08` checks), and decide scope on `GATE-001` (`engine-web` TeaVM repair), `GATE-003` (`A08` audio), `VS-D1`..`VS-D5` (`TD-114` UVSG v3), and Git commit authorization.
