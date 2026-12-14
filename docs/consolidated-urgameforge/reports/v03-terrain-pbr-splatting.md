# urGameForge — V03 Terrain PBR Materials, World-Space Tiling & Surface Splatting Verification Report

- **Date:** 2026-12-01
- **Milestone:** `V03` — Terrain PBR Materials, World-Space Tiling and Surface Splatting (`TD-113`)
- **Status:** **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** (ready for owner review and interactive walkthrough)
- **Branch:** `phase-12-3d-foundation`
- **Starting / Ending Git HEAD:** `460ada3` (`Interrupted`)
- **Git Safety:** No `git add`, `git commit`, `git push`, `reset`, `rebase`, `clean`, `stash`, or branch switch was performed. All pre-existing V02 working-tree changes and all 5 V01 + 7 V02 screenshots are preserved intact.

---

## 1. Architecture & Implementation Summary

V03 upgrades urGameForge desktop terrain rendering from flat vertex colours to world-space tiled, six-layer physically based rendering (PBR) splatting under approved **`TD-113`** while preserving the existing `Java 21 / LibGDX / LWJGL3 / gdx-gltf` architecture, `version: 1` `.terrain` files, Jolt 3D heightfield physics, and `engine-babylon` semantic interoperability.

### 1.1 Module-by-Module Changes

| Module | File(s) | Purpose |
|---|---|---|
| `engine-terrain` | `TerrainMaterialConfig.java` *(new)* | Immutable validated PBR terrain configuration (`worldTileSize = 256f`, `triplanarSharpness = 4f`, `normalStrength = 1f`, `slopeRockStart = 0.85f`, `slopeRockFull = 0.65f`, optional per-surface `.material` path overrides). Default configuration returns `isDefault() == true` so `.terrain` JSON omits `"materials"` for byte-identical v1 backward compatibility. |
| `engine-terrain` | `TerrainBrush.java`, `TerrainStroke.java` | Added configurable brush `falloff` (`0.0f` hard disc to `1.0f` full smoothstep, default `1.0f` matching pre-V03 stroke behavior exactly). |
| `engine-terrain` | `Terrain.java`, `TerrainIO.java` | Kept `TerrainIO.VERSION = 1`. Added `materialConfig` and deterministic lossless `preservedFields` (unknown top-level JSON keys preserved across read/write and `Terrain.copyFrom`). |
| `engine-render` | `TerrainSplatMath.java` *(new)* | Pure headless 6-layer splat math: `resolveWeights` (honoring `AUTO` slope rock + elevation snow and painted weights), weight normalization (sum = `1.0`), `selectTopLayers` (for `MEDIUM` top-3 tier), `worldUv`, `triplanarBlendWeights`, and `atlasUv` (4×2 `1024×512` atlas, `224px` core + `16px` wrap gutter per cell). |
| `engine-render` | `TerrainMeshBuilder.java` | Expanded terrain chunk vertex stride from `10` to `16` floats (`position[3]`, `normal[3]`, linear `color[4]`, `a_splat0[4]` = `[GRASS, SAND, SNOW, GRAVEL]`, `a_splat1[2]` = `[ROCK, DIRT]`). Skirts copy all 16 floats so LOD skirts never show shading seams. Water vertices remain `10` floats. |
| `engine-render` | `TerrainProceduralTextures.java` *(new)* | 100% original deterministic periodic seamless PBR texture generator producing sRGB albedo, OpenGL tangent-space normal maps (periodic Sobel), and packed ARM (`R = AO`, `G = Roughness`, `B = 0` dielectric Metallic) for all six ground surfaces, plus periodic wrap-gutter atlas blitting (`blitWrappedTile`). |
| `engine-render` | `TerrainTextureAtlas.java` *(new)* | Compact 3-texture GPU atlas (`1024×512` mipmapped, `ClampToEdge`, `4×` anisotropy, idempotent `TD-008` disposal) using only 3 fragment texture samplers across all 6 layers. Reuses bundled CC0-1.0 Poly Haven `rocky_terrain_02` for `ROCK` when present via `AssetSource`, honors `.material` overrides via `MaterialLibrary`, and synthesizes seamless procedural tiles for remaining layers. |
| `engine-render` | `TerrainSplatAttribute.java` *(new)*, `TerrainPbrShader.java` *(new)*, `TerrainShaderProvider.java` *(new)* | Dedicated `PBRShader` subclass cleanly patching `gdx-gltf` `pbr.vs.glsl` and `pbr.fs.glsl` **only** for renderables carrying `TerrainSplatAttribute` (unrelated meshes never touch `TerrainPbrShader`). Preserves `DirectionalShadowLight`, `SkyLightComponent` IBL, point lights, `ToneMappingShader` (ACES/Reinhard), distance fog, and gamma. Uses analytical continuous `dFdx`/`dFdy` mip LOD (`textureLod` on GLSL 3 / `USE_TEX_LOD`), triplanar cliff projection on steep slopes (`smoothstep(0.78, 0.58, abs(N.y))`), and quality-tiered sampling (`MEDIUM` top-3 vs `HIGH` full-6). |
| `engine-render` | `TerrainGpu.java`, `SceneRenderer3D.java` | Added `a_splat0` (`unit = 0`) and `a_splat1` (`unit = 1`) vertex attributes (distinct `BaseShader` keys). Runtime hardware guard checks `GL_MAX_TEXTURE_IMAGE_UNITS >= 8`. Quality tiers: `LOW` = vertex-colour fallback, `MEDIUM` (default) = top-3 PBR splatting, `HIGH` = full-6 PBR splatting. Supports `GDXUNITY_TERRAIN_PBR=0` and `GDXUNITY_RENDER_QUALITY=<low|medium|high>`. |
| `editor-terrain` | `TerrainSession.java`, `TerrainViewportInteraction.java` | Added live `BrushPreview` state (`worldX`, `worldY`, `worldZ`, `radius`, `falloff`, `paintMode`, `surface`) updated on pointer hover via terrain raycast (`hovered` / `hoverEnded`) while forwarding hover to the delegate interaction so V02 cursor-anchored wheel zoom stays intact. |
| `editor-desktop` | `TerrainBrushPreviewRenderer.java` *(new)*, `ScenePaneFactory.java`, `LevelPalette.java`, `EditorApplication.java` | High-contrast terrain-conforming dual brush preview ring (outer radius + inner falloff core + dark backing) rendered in `PerspectivePane` and `AxisPane`. Added compact `Falloff` slider (`0%`–`100%`) to `LevelPalette` using V02-004 compact widths (`74f`/`104f`, zero overflow). Added `GDXUNITY_EDITOR_BRUSH_PREVIEW` testing aid. |
| `engine-babylon` | `src/terrain/terrain.ts`, `src/terrain/terrainStroke.ts`, `test/terrain.test.ts` | Backward-compatible `.terrain` v1 serialization and lossless preservation of optional V03 `materials` metadata and unknown top-level fields (`TD-106`), plus brush `falloff` support. Web visual parity remains deferred to `V08`. |

### 1.2 Real GPU Defects Found & Fixed During Live Verification

Two real runtime GPU defects were uncovered by running live OpenGL captures on Intel Iris Xe and fixed with permanent regression assertions in `TerrainPbrSplattingTest`:
1. **GLSL compilation (`TerrainPbrShader.java`):** The initial fragment patch omitted the `float` type qualifier on `alphaRoughness = perceptualRoughness * perceptualRoughness;` in lit `main()`, causing GLSL 130 compilation failure (`undeclared identifier`). Fixed and hardened with `#if defined(GLSL3) || defined(USE_TEX_LOD)` so GLSL 130 desktop contexts always use continuous `textureLod` sampling.
2. **LibGDX `BaseShader` attribute key collision (`TerrainGpu.java`):** Both `a_splat0` and `a_splat1` initially used default `unit = 0` on `VertexAttributes.Usage.Generic`, colliding in `BaseShader`'s `IntIntMap attributes` keyed by `VertexAttribute.getKey()` (`(usage << 8) + unit`). This left `a_splat0` unbound at OpenGL's `(0, 0, 0, 1)` default, mapping every vertex to `GRAVEL` (`layer 3`). Fixed by assigning `unit = 0` (`a_splat0`) and `unit = 1` (`a_splat1`) and adding an explicit `splat0.getKey() != splat1.getKey()` unit test.

---

## 2. Texture & Asset Provenance

- **Zero unapproved third-party downloads:** No external asset packs were downloaded or added.
- **Bundled CC0-1.0 reuse (`Surface.ROCK`):** Reuses already-shipped Poly Haven `textures/thirdparty/polyhaven/rocky_terrain_02/rocky_terrain_02_{diff,nor_gl,arm}_1k.jpg` (CC0-1.0, already recorded in `assets/licenses/manifest.json`).
- **Original deterministic procedural synthesis (`GRASS`, `DIRT`, `SAND`, `SNOW`, `GRAVEL`, and `ROCK` fallback):** Generated at runtime by `TerrainProceduralTextures` using pure-Java periodic lattice noise (`Math.floorMod`), periodic Voronoi pebbles, periodic wind ripples, and periodic Sobel normal maps — 100% original, deterministic, seamless, lightweight, and free of third-party dependencies.
- **Future override path:** Any surface can be replaced with licensed Poly Haven / ambientCG `.material` assets via `TerrainMaterialConfig.withMaterialPath(surface, "materials/...")` resolved through `MaterialLibrary`.
- **Asset manifest integrity (`:generateAssetList`):** `assets/assets.txt` remains unchanged at **7,459** unique, ordinal-sorted forward-slash entries (`0` duplicates, `0` backslashes, `0` self-entry, SHA-256 `86A1BC99D557757AFAFBB989942B7241D1363C1C7BC2823975142BAED1EC2D3F`).

---

## 3. Performance Verification (Intel Iris Xe Integrated GPU, Windows 11)

### 3.1 Game Runtime (`DesktopLauncher`, `GDXUNITY_RENDER_STATS=1`, GPU-finished over 90 steady frames)

| Scene | Pre-V03 Baseline (Vertex Colour) | Post-V03 `LOW` Fallback | Post-V03 PBR-Off (`GDXUNITY_TERRAIN_PBR=0`) | Post-V03 `MEDIUM` (Default, Top-3 PBR) | Post-V03 `HIGH` (Full-6 PBR + 2048px Shadows) | Delta vs Pre-V03 Baseline (Default `MEDIUM`) | Budget (`<= +25%`) |
|---|---:|---:|---:|---:|---:|---:|---|
| `samples/action-rpg-valley-3d.json` (`21,504` terrain tris) | `10.39 ms` (~96 FPS) | `8.47 ms` (~118 FPS) | `9.05 ms` (~110 FPS) | **`9.51 ms`** (~105 FPS) | `15.44 ms` (~65 FPS) | **-8.5%** *(+5.1% vs same-session PBR-off)* | **PASS** |
| `samples/landscape-cc0-terrain-3d.json` (`25,088` terrain tris) | `10.60 ms` (~94 FPS) | `9.75 ms` (~103 FPS) | `8.73 ms` (~115 FPS) | **`10.39 ms`** (~96 FPS) | `13.87 ms` (~72 FPS) | **-2.0%** *(+19.0% vs same-session PBR-off)* | **PASS** |

### 3.2 Desktop Editor (`EditorLauncher`, `1280×720`, `STUDIO` + `Terrain:Paint`, `GDXUNITY_EDITOR_PROFILER=1`, 180 frames)

| Scene | Metric | Pre-V03 Baseline | Post-V03 `MEDIUM` (Default PBR) | Delta / Notes |
|---|---|---:|---:|---|
| `action-rpg-valley-3d.json` (12 entities) | 3D Scene Draw Calls / Vertices | `46` / `216,042` | **`46` / `216,042`** | **0 extra draw calls**, **0 extra vertices**, `0` GL errors, `0` log errors |
| `action-rpg-valley-3d.json` (12 entities) | 3D Scene Average Frame Time | `4.821 ms` | **`3.301 ms`** | Well within budget; `Texture binds 15`, `Shader switches 12` |
| `landscape-cc0-terrain-3d.json` (142 entities) | 3D Scene Draw Calls / Vertices | `150` / `175,122` | **`150` / `175,122`** | **0 extra draw calls**, **0 extra vertices**, `0` GL errors, `0` log errors |
| `landscape-cc0-terrain-3d.json` (142 entities) | Work / 3D Scene Frame Time | `7.69 ms` / `2.701 ms` | **`4.88 ms` / `2.110 ms`** *(avg `2.816 ms`)* | Well within budget; `Texture binds 5`, `Shader switches 5` |

---

## 4. Automated Test & Regression Evidence

All audit-update environment variables (`GDXUNITY_UPDATE_AUDIT`) were unset during verification.

### 4.1 Commands Executed

1. Full Java 24-module regression suite + desktop distribution + asset manifest:
   - Command: `.\gradlew.bat test :editor-desktop:installDist :generateAssetList --continue --max-workers=1 --console=plain` (followed by `:engine-render:test :editor-desktop:installDist --max-workers=1 --console=plain` after the two GPU fixes)
   - Exit Code: **`0`**
2. BabylonJS TypeScript typecheck & Vitest suite (`engine-babylon/`):
   - Command: `npx tsc --noEmit` & `node node_modules/vitest/vitest.mjs run --maxWorkers=1`
   - Exit Code: **`0`** (`0` TypeScript errors)

### 4.2 Test Counts (Before vs. After V03)

| Suite | Pre-V03 Baseline | Post-V03 Actual | Passed | Failed | Errors | Skipped | Delta |
|---|---:|---:|---:|---:|---:|---:|---|
| `engine-terrain` (9 files) | 47 | **50** | 50 | 0 | 0 | 0 | **+3** (`TerrainMaterialAndFalloffTest`) |
| `engine-render` (35 files) | 213 | **219** | 219 | 0 | 0 | 0 | **+6** (`TerrainPbrSplattingTest`) |
| `engine-physics` (4 files) | 60 | **60** | 60 | 0 | 0 | 0 | 0 *(Jolt 3D physics intact)* |
| `editor-terrain` (12 files) | 73 | **74** | 74 | 0 | 0 | 0 | **+1** (`TerrainEditingTest` hover/preview/falloff/reopen + `TerrainCollisionTest` `4/4`) |
| `editor-desktop` (59 files) | 234 | **235** | 235 | 0 | 0 | 0 | **+1** (`StudioV03TerrainUiTest`; `AssetSupportMatrixTest` `6/6`, `SampleInventoryTest` `10/10`, `ThirdPartyAssetsTest` `2/2`, `JourneyInteropTest` `2/2`, `StudioV02RefinementsTest` `5/5`) |
| Remaining 19 Java modules | 2,061 | **2,061** | 2,060 | 0 | 0 | 1 | 0 *(includes `ProjectContractTest` `10/10`, `TransformSnapAndV02FlowTest` `6/6`, `engine-desktop` `175/175`, `engine-core` `61/61`, `engine-scene` `269/269`, `editor-core` `679/680` + 1 POSIX skip)* |
| **Total Java (24 modules)** | **2,688** *(2,687 pass, 1 skip)* | **2,699** | **2,698** | **0** | **0** | **1** | **+11 new V03 Java tests (0 regressions)** |
| **`engine-babylon` Vitest (50 files)** | **567** | **568** | **568** | **0** | **0** | **0** | **+1 new V03 `.terrain` interop round-trip test (`tsc --noEmit` 0 errors)** |

---

## 5. Visual Evidence & Direct Inspection Findings

All 15 screenshots under [`docs/consolidated-urgameforge/evidence/v03/`](../evidence/v03/) (covering all 14 required views, exit `0`, `0` runtime/Output Log errors) were directly opened and visually inspected:

| # | Required View | Evidence File | Inspection Findings |
|---|---|---|---|
| 1 | Original vertex-colour baseline (pre-V03) | [`v03-01-baseline-vertex-valley-1280x720.png`](../evidence/v03/v03-01-baseline-vertex-valley-1280x720.png), [`v03-01-baseline-vertex-landscape-1280x720.png`](../evidence/v03/v03-01-baseline-vertex-landscape-1280x720.png) | Captured prior to V03 implementation; flat vertex colours, no `Falloff` control. |
| 2 | Six terrain material layers showcase | [`v03-02-six-layers-showcase.png`](../evidence/v03/v03-02-six-layers-showcase.png) | All 6 surfaces (`GRASS`, `DIRT`, `SAND`, `GRAVEL`, `ROCK` cliff, `SNOW`) render simultaneously with crisp normal relief, soft splat transitions, and shadows. |
| 3 | Grass-to-dirt transition | [`v03-03-grass-to-dirt-transition.png`](../evidence/v03/v03-03-grass-to-dirt-transition.png) | Soft organic blend from sunlit grass tufts into earthy loamy dirt with zero banding or seams. |
| 4 | Sand-to-gravel transition | [`v03-04-sand-to-gravel-transition.png`](../evidence/v03/v03-04-sand-to-gravel-transition.png) | Wind-rippled sand blends smoothly into normal-mapped gravel pebbles. |
| 5 | Rock cliff slope blending | [`v03-05-rock-cliff-slope-blending.png`](../evidence/v03/v03-05-rock-cliff-slope-blending.png) | Steep slope automatically blends bundled CC0 Poly Haven mossy rock via triplanar projection with zero vertical UV stretching. |
| 6 | Snow terrain blending | [`v03-06-snow-terrain-blending.png`](../evidence/v03/v03-06-snow-terrain-blending.png) | Smooth alpine snow transition over grass and rocky slopes. |
| 7 | Terrain brush painting & live brush preview | [`v03-07-terrain-brush-painting-preview.png`](../evidence/v03/v03-07-terrain-brush-painting-preview.png) | Terrain-conforming dual brush ring (cyan outer radius `260` + amber inner `65%` falloff core) hugs the painted terrain contours cleanly in `1280×720` STUDIO layout. |
| 8 | Chunk-boundary continuity | [`v03-08-chunk-boundary-continuity.png`](../evidence/v03/v03-08-chunk-boundary-continuity.png) | Focused view directly over the 4-chunk `(32, 32)` corner seam at world `(0, 0)` with painted Dirt/Sand/Gravel crossing it — zero visible seam. |
| 9 | LOD transition continuity | [`v03-09-lod-transition-continuity.png`](../evidence/v03/v03-09-lod-transition-continuity.png) | 129×129 (16-chunk, 10,240-unit deep) landscape with LOD active — seamless transitions from near foreground to distant peaks with zero cracks. |
| 10 | Terrain with shadows & IBL | [`v03-10-shadows-and-ibl.png`](../evidence/v03/v03-10-shadows-and-ibl.png) | Shipped `samples/action-rpg-valley-3d.json` with crisp directional shadows from player, mossy boulders, fox, and rabbit on normal-mapped grass under SkyLight IBL. |
| 11 | STUDIO layout at `1280×720` | [`v03-11-studio-layout-1280x720.png`](../evidence/v03/v03-11-studio-layout-1280x720.png) | `samples/landscape-cc0-terrain-3d.json` (`60.5%` viewport share); `Brush Size`, `Strength`, and new `Falloff` sliders fit cleanly with zero horizontal overflow. |
| 12 | STUDIO layout at `1920×1080` | [`v03-12-studio-layout-1920x1080.png`](../evidence/v03/v03-12-studio-layout-1920x1080.png) | `samples/landscape-cc0-terrain-3d.json` (`66.0%` viewport share); crisp layout and PBR terrain readability. |
| 13 | Low-quality rendering fallback | [`v03-13-low-quality-fallback.png`](../evidence/v03/v03-13-low-quality-fallback.png) | `GDXUNITY_RENDER_QUALITY=low` cleanly falls back to vertex-colour terrain shading (`0` runtime errors). |
| 14 | Saved & reopened painted terrain | [`v03-14-saved-reopened-painted-terrain.png`](../evidence/v03/v03-14-saved-reopened-painted-terrain.png) | Fresh Editor launch reopening saved `showcase.terrain` preserves all painted layer weights, slopes, and custom `TerrainMaterialConfig` identically. |

---

## 6. Known Limitations & Deferred Scope

1. **Procedural tile repetition on large bare uniform slopes:** Single-frequency world-space tiling (`worldTileSize = 256f`) with subtle macro modulation can show faint tiling hints across very large unadorned grass hills (`v03-10`). Multi-scale stochastic/dual-octave sampling was intentionally avoided in V03 to keep integrated Intel Iris Xe `MEDIUM` frame times below the `<= 25%` budget (`9.51 ms`).
2. **Web (`engine-babylon`) visual parity deferred to `V08`:** `engine-babylon` now reads, preserves, and round-trips V03 `.terrain` `materials` metadata and unknown fields losslessly (`TD-106`), while WebGL PBR splat shader visual parity is scheduled for `V08`.
3. **Shoreline water, depth fade & waterfalls deferred to `V05`:** Out of V03 scope per `TD-113`.
4. **Lighting & shadow tuning deferred to `V04`:** Sunlit atmosphere presets, `ShadowBounds` tuning, and optional SSAO profiling belong to `V04`.

---

## 7. V03 Human Interactive Acceptance Checklist (`MANUALLY NOT VERIFIED`)

Run `./gradlew :editor-desktop:run` (or open a sample terrain scene such as `samples/landscape-cc0-terrain-3d.json` or `samples/action-rpg-valley-3d.json`) and verify each item interactively:

- [ ] **`V03-M01` — Six-Layer PBR Material Readability:** Inspect `GRASS`, `DIRT`, `SAND`, `GRAVEL`, `ROCK`, and `SNOW` up close and zoomed out in Isometric and Perspective views; confirm normal relief, matte ground roughness (no plastic glare), and clean shadows/IBL.
- [ ] **`V03-M02` — Soft Painting, Brush Falloff & Live Preview:** Open `Terrain → Ground / Paint`, hover over terrain to confirm the terrain-conforming dual brush ring follows hills/cliffs smoothly, adjust `Brush Size`, `Strength`, and `Falloff` (`0%` hard edge vs `50%`–`100%` soft feather), and paint Grass→Dirt and Sand→Gravel blends.
- [ ] **`V03-M03` — Slope Rock Blending & Sculpting Integration:** Sculpt a steep cliff (`Raise` / `Lower` / `Smooth`) and verify automatic slope-driven rock cliff blending updates live without stretched vertical textures or chunk seam cracks.
- [ ] **`V03-M04` — Undo/Redo, Save & Reopen Persistence:** Paint multiple surfaces, press `Ctrl+Z` / `Ctrl+Y` (confirm one undo entry per stroke), save the scene/terrain, close and reopen the editor, and verify painted surfaces and heights restore identically.
- [ ] **`V03-M05` — Play Mode & Jolt 3D Collision Alignment:** Click `Play`, walk/jump across sculpted hills and painted paths, and confirm player grounding and collision match the rendered PBR terrain geometry (`Stop` restores editor cleanly).
- [ ] **`V03-M06` — Quality Tiers & Compact STUDIO UI (`1280×720` / `1920×1080`):** Test `GDXUNITY_RENDER_QUALITY=low`, `medium`, and `high`, and resize between `1280×720` and `1920×1080` confirming smooth frame pacing and zero horizontal overflow around the new `Falloff` control.

---

## 8. Independent Acceptance Gate Matrix (`V03-G01`–`V03-G10`)

| Gate | Requirement | Status | Evidence |
|---|---|---|---|
| `V03-G01` | World-space tiled 6-layer PBR terrain shader (`GRASS`, `SAND`, `SNOW`, `GRAVEL`, `ROCK`, `DIRT`, `AUTO` preserved) | **PASS** | `TerrainSplatMath`, `TerrainPbrShader`, `TerrainShaderProvider`, `TerrainPbrSplattingTest` (`6/6`), `v03-02`–`v03-06` |
| `V03-G02` | Normal mapping, roughness, AO, shadows, IBL, fog & tone mapping preserved | **PASS** | `TerrainPbrShader` extends `gdx-gltf` `PBRShader`, `v03-02`–`v03-10`, `0` GL errors |
| `V03-G03` | Deterministic seamless procedural PBR textures + accurate provenance + zero unapproved downloads | **PASS** | `TerrainProceduralTextures`, bundled CC0 `rocky_terrain_02`, `ThirdPartyAssetsTest` (`2/2`), `assets/assets.txt` (`7,459`) |
| `V03-G04` | Seamless chunk boundaries & LOD transitions | **PASS** | 16-float skirt copying, `TerrainPbrSplattingTest`, `TerrainLodTest` (`5/5`), `v03-08`, `v03-09` |
| `V03-G05` | Terrain painting, brush falloff, terrain-conforming brush preview & compact STUDIO UI | **PASS** | `TerrainBrush.falloff`, `TerrainBrushPreviewRenderer`, `LevelPalette`, `TerrainEditingTest` (`8/8`), `StudioV03TerrainUiTest` (`1/1`), `v03-07`, `v03-11`, `v03-12` |
| `V03-G06` | Backward-compatible `.terrain` v1 serialization & Java↔BabylonJS interop | **PASS** | `TerrainIO` v1 (`materials` omitted when default, `preservedFields`), `TerrainMaterialAndFalloffTest` (`3/3`), Babylon `terrain.test.ts` (`568/568`) |
| `V03-G07` | Configurable render quality (`LOW` / `MEDIUM` / `HIGH`) & hardware texture-unit guard | **PASS** | `SceneRenderer3D` (`GL_MAX_TEXTURE_IMAGE_UNITS >= 8`), `v03-13` (`LOW` fallback), runtime benchmarks across all 3 tiers |
| `V03-G08` | Performance regression within `<= 25%` budget on Intel Iris Xe | **PASS** | Runtime default `MEDIUM`: `9.51 ms` valley (`-8.5%`), `10.39 ms` landscape (`-2.0%`); Editor: `0` extra draw calls/vertices |
| `V03-G09` | Zero automated regressions across Java (24 modules), Jolt 3D physics & BabylonJS | **PASS** | Java `2,698` pass / `0` fail / `1` skip; `engine-physics` `60/60`; `TerrainCollisionTest` `4/4`; Babylon `50/50` files (`568/568`, `0` TS errors) |
| `V03-G10` | Human interactive walkthrough (`V03-M01`–`V03-M06`) | **MANUALLY NOT VERIFIED** | Pending owner interactive desktop walkthrough (alongside `V01-M01`–`M07` and `V02-M01`–`M06`) |
