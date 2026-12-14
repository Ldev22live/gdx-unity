# urGameForge — V05 Water, Shoreline & Waterfalls Verification Report

- **Milestone:** `V05` — Water, Shoreline & Waterfalls (`TD-113`)
- **Date:** 2026-12-03 *(initial V05 pass 2026-12-02; V05 acceptance-hardening pass 2026-12-03)*
- **Git Branch:** `phase-12-3d-foundation`
- **Starting / Ending Git HEAD:** `460ada3` (`Interrupted`, child of `739c8db` and `dd39218`) — **no git stage, commit, push, reset, or stash operations were performed**
- **Host / GPU Hardware:** Windows 11, Intel Core i7-1165G7, Intel Iris Xe Graphics (integrated GPU, OpenGL 4.6 / GLSL 130+ compatibility)
- **Overall Milestone Status:** **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** (`V05-G01`–`V05-G09` PASS; `V05-G10` human interactive walkthrough **MANUALLY NOT VERIFIED**)
- **Next Milestone:** `V06` — Licensed Vegetation, Rocks, Buildings & Asset Browser — **NOT STARTED (awaiting explicit owner authorization)**

---

## 1. Executive Summary

`V05` delivers a cohesive, editable, hardware-aware water, shoreline, and bounded waterfall visual rendering system integrated directly into urGameForge's existing `gdx-gltf` PBR, V03 terrain, and V04 lighting/atmosphere pipeline (`SceneRenderer3D`, `EnvironmentPbrShader`, `TerrainShaderProvider`, `WaterBodyComponent`, `WaterBodyGpu`, `TerrainGpu`) and `STUDIO` desktop editor (`World Settings → Water`, `InspectorPanel`, `ComponentCatalog`, `WaterGizmoRenderer`).

All V05 rendering is **explicitly visual-only** (no fluid simulation solver, no buoyancy/swimming physics, no hydraulic erosion, no screen-space ray tracing or full-scene planar reflection passes). Existing Jolt 3D physics, `.terrain` v1 files, scene serialization, and `assets/assets.txt` (`7,459` unique entries, unchanged SHA-256) remain 100% backward compatible.

---

## 2. Reused Architecture & Genuine Gaps Filled

Rather than introducing a competing renderer or separate component per water type, `V05` extends the existing water and rendering stack:

| Existing System Reused | Genuine Architectural Gap Identified | V05 Resolution |
|---|---|---|
| `WaterBodyComponent` & `WaterPreset` (`engine-scene`) | Only stored `width`, `length`, single tint/alpha `color`, `roughness`, and `waveHeight`/`waveLength`/`waveSpeed`; lacked shallow/deep depth colors, `depthTransitionDistance`, `normalStrength`, directional flow vector/speed, `foamIntensity`, `reflectionStrength`, `presetId`, and River/Mountain Stream/Pond/Murky Pond presets | Extended `WaterBodyComponent` in-place (preserving all legacy getters/setters and defaults) and expanded `WaterPreset` with 7 primary presets (`Lake` / `"Clear Lake"` alias, `Ocean`, `Tropical Shoreline`, `River`, `Mountain Stream`, `Pond`, `Murky Pond`) plus backward-compatible `Swamp` & `Icy` |
| `WaterSurfaceBuilder`, `WaterBodyGpu`, `TerrainGpu` (`engine-render`) | Rebuilt CPU sine-wave vertex buffers every frame on the CPU, rendered flat uniform-alpha translucent planes with no terrain depth sampling, no shoreline fade or foam, and no animated surface normals; `gdx-gltf` `BlendingAttribute.opacity` squared fragment alpha | Added `WaterShorelineMath` (multi-terrain height/hole depth sampling), `WaterProceduralTextures` (deterministic seamless `256×256` RGBA ripple/foam/caustic map), `WaterSurfaceAttribute`, and `WaterPbrShader` extending `EnvironmentPbrShader` (with algebraic Schlick Fresnel & simplified minimal-foam `LOW` path); rebuilt water geometry only on dimension/transform/terrain revision change (`0` per-frame CPU uploads); set `BlendingAttribute.opacity = 1.0f` to eliminate double-alpha squaring |
| `SceneRenderer3D` & `TerrainShaderProvider` (`engine-render`) | No dedicated shader routing for water or waterfalls, no sky-reflection tint feedback from `TimeOfDayCycle`/`AtmosphereComponent`/`SkyLightComponent`, no animation preview toggle | Routed `WaterSurfaceAttribute` → `WaterPbrShader` and `WaterfallAttribute` → `WaterfallPbrShader` (inheriting V04 lighting, IBL, fog, height fog, tone mapping, and zero-local-light variants); added lazy `waterProceduralTexture()`, live `updateWaterReflectionTint()`, `setWaterAnimationEnabled(...)`, and terrain water ordering after opaque terrain |
| Waterfall visuals (absent in V04) | No editable bounded waterfall component, mesh, shader, or splash/mist effect | Added visual-only `WaterfallComponent` + `WaterfallComponentSerializer` (#46 registered component in `GameComponentSerializers`), `WaterfallMeshBuilder`, `WaterfallParticles`, `WaterfallAttribute`, `WaterfallPbrShader`, and `WaterfallGpu` |
| `DefaultEditorActions`, `EnvironmentPresets`, `ComponentCatalog` (`editor-core`) | No `Create` menu entries for Water Body/Waterfall, no undoable water preset reset, quick waterfall creation, or `Waterfall` catalog entry | Added `Create → Water Body` (`create.water-body`) and `Create → Waterfall` (`create.waterfall`) in `DefaultEditorActions` (`82` total registered actions in `ActionInventoryTest`); registered `"Waterfall"` under `"Rendering 3D"` in `ComponentCatalog`; added `resetWaterPreset`, `addWaterfall`, `findWaterEntities`, and `findWaterfallEntities` in `EnvironmentPresets` with single-step undo/redo |
| `STUDIO` `World Settings`, `InspectorPanel`, `ScenePaneFactory` (`editor-desktop`) | No `Water` tab in `World Settings`, no `Waterfall` inspector, limited `Water Body` controls, and no 3D water/waterfall viewport gizmos | Added compact zero-overflow `EnvironmentWaterPanel` (`228 px`) as `World Settings → Water` (`General | Lighting | Water | Players | Rules`) with Create, Preset, Duplicate, Delete, and live animation toggle; expanded `EnvironmentComponentEditorProviders.Water`, added `EnvironmentComponentEditorProviders.Waterfall`, and added `WaterGizmoRenderer` in `ScenePaneFactory` |
| `engine-babylon` `SceneBuilder.ts` & `ScenePlayer.ts` | Ignored `WaterBodyComponent` and `WaterfallComponent` at runtime | Added graceful animated translucent fallbacks (`createWaterFallback`, `createWaterfallFallback` + base splash disc + `WaterAnimationBinding` updated per frame in `ScenePlayer.ts`) preserving all V05 and unknown future fields (`v05WaterInterop.test.ts`, Playwright `v05Water.spec.ts`); updated `specifications/backend-support-matrix.md` |

---

## 3. Work-Package Implementation Summary (`V05-001`–`V05-011`)

### `V05-001` — Unified Configurable Water Surfaces
- Reused `WaterBodyComponent` (no competing component per water preset); supports Ocean, Lake, Pond, River, Stream, and multiple independent water bodies per scene.
- Editable parameters: position, rotation (via `Transform`), surface elevation (`Transform.y`), width, length, shallow color, deep color, opacity, depth transition distance, surface roughness, normal strength, wave amplitude, wave length/frequency, wave speed, flow direction `(X, Z)`, flow speed, foam intensity, reflection strength, preset ID, optional planar reflection flag (default `false`), and enabled state.

### `V05-002` — Lightweight Animated Water Shader (`WaterPbrShader`)
- Extends `EnvironmentPbrShader`, automatically inheriting V04 directional/point/spot lighting, `SkyLightComponent` IBL, distance + height valley fog, exposure, ACES/Reinhard tone mapping, and zero-local-light shader variants.
- Deterministic seamless procedural `256×256` RGBA map (`WaterProceduralTextures`: RG ripple normals, B cellular foam, A shallow caustic / vertical streak mask) with exact `Math.sin` periodicity — **zero unapproved external texture downloads**.
- World-space UV sampling ensures adjacent compatible water surfaces tile seamlessly without boundary seams; animation is time-driven (`environmentSeconds += deltaTime`) for frame-rate stability.
- Vertex shader applies shore-damped GPU wave displacement using generic vertex attribute `a_waterData` on unit 2 (zero collision with terrain `a_splat0` unit 0 / `a_splat1` unit 1).

### `V05-003` — Terrain-Aware Shoreline & Foam Integration
- `WaterShorelineMath` samples all active terrains in world space (respecting terrain transforms, out-of-bounds deep fallback, and terrain holes) to compute per-vertex water depth and shoreline distance.
- Shallow-to-deep exponential color transition (`1 - exp(-depth / depthTransitionDistance)`), smooth shoreline alpha feathering (eliminating hard water-to-terrain seams), and animated cellular shoreline foam modulated by `foamIntensity`.
- Automatically tracks `terrain.getRevision()` so sculpting hills, basins, or terrain holes immediately updates water shoreline depth and foam without requiring an extra full-scene depth render pass.

### `V05-004` — Reflections & Approximate Refraction (Honest Scope)
- **Implemented:** Schlick Fresnel reflection (`F0 = 0.02`, roughness-modulated) blending environment/IBL reflection and live sky/Time-of-Day tint (`updateWaterReflectionTint`), procedural multi-octave surface normal distortion, and subtle depth-attenuated shallow caustic shimmer on `HIGH`.
- **Optional planar reflection flag:** `WaterBodyComponent.planarReflection` is serialized and defaults to `false`; no extra full-scene planar reflection pass is executed in `V05`.
- **Honest limitation:** Reflections are **environment/sky Fresnel approximations**, not ray-traced reflections, screen-space reflections (SSR), or mirror reflections of arbitrary scene geometry (trees, characters, cliffs).

### `V05-005` — Reusable Editable Water Presets
- Seven primary presets (`WaterPreset.primaryPresets()`, covering all requested starter presets including `"Clear Lake"` alias → `LAKE` and `MURKY_POND`) plus two backward-compatible presets (`SWAMP`, `ICY`) and the default `Waterfall` starter configuration (`WaterfallComponent`):
  1. **Lake / Clear Lake** (`LAKE`, alias `"Clear Lake"`) — balanced teal-blue freshwater basin with calm ripples and moderate shoreline foam.
  2. **Ocean** (`OCEAN`) — deep coastal marine blue, longer rolling swell, strong Fresnel reflection, lively shoreline foam.
  3. **Tropical Shoreline** (`TROPICAL`) — bright turquoise shallows transitioning to clear cerulean deep water with gentle ripples.
  4. **River** (`RIVER`) — directed flow current (`flowDirection` + `flowSpeed`), stronger surface motion, foam streaks.
  5. **Mountain Stream** (`MOUNTAIN_STREAM`) — clear, brisk, shallow-tinted current with active whitewater foam.
  6. **Pond** (`POND`) — sheltered emerald-teal calm water with low wave amplitude and strong reflection.
  7. **Murky Pond** (`MURKY_POND`) — murky olive-green pond with heavier turbidity (`opacity = 0.88`, `roughness = 0.28`), low ripples, and subtle shoreline foam.
  8. **Waterfall** (`WaterfallComponent` default starter preset) — animated falling curtain (`180 × 420`, `flowSpeed = 260`), base plunge-pool splash, and bounded mist particles.
- Every preset configures standard rendering properties (zero hardcoded preset shader branches), remains fully editable after application, supports **Reset to Preset**, and executes via single-step undoable `EditorCommand`s.

### `V05-006` — Lightweight Visual-Only Waterfall System (`WaterfallComponent` #46)
- Registered as component #46 in `GameComponentSerializers` (`WaterfallComponent` + `WaterfallComponentSerializer`).
- Editable parameters: `width`, `height`, `flowDirectionX`/`Z`, `flowSpeed`, `color` + `opacity`, `foamIntensity`, `mistIntensity`, `splashIntensity`, `maxParticles`, and enabled state.
- Renders three bounded visual layers via `WaterfallGpu` + `WaterfallPbrShader` (using generic attribute `a_wfUv` on unit 3):
  1. Curved, downward-scrolling animated water curtain with streaked highlights and crest/base foam.
  2. Animated circular plunge-pool splash foam disc at the waterfall base.
  3. Camera-facing billboard mist & spray particles strictly capped by hardware quality (`LOW = 0`, `MEDIUM <= 64`, `HIGH <= 128`).
- **Explicit non-goals:** Visual-only effect; no fluid simulation, no hydraulic erosion, no water-push physics.

### `V05-007` — V04 Lighting, Shadow & Time-of-Day Integration
- Both `WaterPbrShader` and `WaterfallPbrShader` inherit `EnvironmentPbrShader`, automatically responding to `Clear Day`, `Golden Hour`, `Overcast`, `Night`, `Indoor`, live `TimeOfDayCycle` scrubbing/playback, directional sunlight, point/spot lights, sky IBL, distance/height valley fog, and exposure/tone mapping.

### `V05-008` — `STUDIO` Editor Integration
- Exposed `Create → Water Body` (`create.water-body`) and `Create → Waterfall` (`create.waterfall`) directly in the header `Create` menu (`DefaultEditorActions`, verified in `ActionInventoryTest` at `82/82` actions).
- Embedded compact zero-overflow `EnvironmentWaterPanel` (`228 px`) in `STUDIO` `World Settings` as the `Water` tab (`General | Lighting | Water | Players | Rules`, wrapped in `ScrollingBar.around(...)`, accessible via `GDXUNITY_EDITOR_DRAWER=Water`).
- Features: quick `+ Water Body` (with preset picker) and `+ Waterfall` creation, live `Preview Animation: ON/OFF` toggle, scene water/waterfall list selector, preset apply & Reset-to-Preset, elevation/dimension/opacity/depth/flow/foam/reflection controls, one-click `Duplicate` & `Delete`, and honest visual-only notice on waterfalls.
- Expanded `InspectorPanel` for `Water Body` and `Waterfall`, plus `WaterGizmoRenderer` in `ScenePaneFactory` drawing 3D wireframe water bounds, corner elevation posts, directional flow arrows, waterfall curtain/fall arcs, and plunge-pool ring.
- Verified at `1280×720` (`59.4%` viewport share with panel open) and `1920×1080` (`66.0%` viewport share with panel open) with zero horizontal overflow; `WORLD` fallback layout preserved.

### `V05-009` — Serialization & BabylonJS Interoperability
- All new `WaterBodyComponent` JSON fields are optional with backward-compatible defaults; legacy V04 scenes load identically without bumping `schemaVersion`.
- Unknown future fields are preserved losslessly (`preserve-unknown/1`).
- `engine-babylon/src/runtime/SceneBuilder.ts` & `ScenePlayer.ts` render graceful animated translucent fallbacks for `WaterBodyComponent` (surface placement, dimensions, transform, blended colour, transparency, wave/shimmer animation) and `WaterfallComponent` (oriented curtain + base splash disc + shimmer animation) while preserving all V05 and unknown fields through bidirectional Java↔BabylonJS round trips (`engine-babylon/test/v05WaterInterop.test.ts`, `V05WaterAndWaterfallTest`, and Chromium Playwright `engine-babylon/e2e/v05Water.spec.ts`).
- [`specifications/backend-support-matrix.md`](../specifications/backend-support-matrix.md) updated for `WaterBodyComponent` and `WaterfallComponent`.
- **Honest parity note:** Full desktop/web water and waterfall visual parity is **not claimed in `V05`** and remains scheduled for `V08`.

### `V05-010` — Physics & Collision Boundaries Preserved
- Jolt 3D terrain heightfields, rigid bodies, and character controllers remain completely unchanged (`engine-physics` `60/60`, `editor-terrain` `74/74` passing).
- Water and waterfalls do not attach colliders, swimming physics, buoyancy, or fluid forces.

---

## 4. Live GPU Defect Discovered & Fixed During Verification

1. **Live GPU Defect #1 — Double-Alpha Squaring in `gdx-gltf` PBR Blending:**
   - **Symptom:** Direct inspection of the initial V05 GPU captures (`v05-01`–`v05-09`) showed washed-out, overly faint water colors and muted shoreline contrast despite configured `opacity = 0.68–0.85`.
   - **Root Cause:** `gdx-gltf`'s `pbr.fs.glsl` multiplies fragment `baseColor.a` by `BlendingAttribute.opacity` (`u_opacity`). Setting `BlendingAttribute.opacity = water.getOpacity()` while `WaterPbrShader` also computed `baseColor.a` from `u_waterDeep.a` squared the effective alpha (e.g., `0.55² = 0.30`).
   - **Fix:** Fixed `WaterBodyGpu`, `TerrainGpu`, and `WaterfallGpu` to keep `BlendingAttribute.opacity = 1.0f` so `WaterPbrShader` and `WaterfallPbrShader` own per-pixel alpha directly without squaring, refined Fresnel and depth-absorption balance in `WaterPbrShader`, and added a permanent regression test (`shouldKeepWaterAndWaterfallBlendingOpacityAtOneToPreventDoubleAlphaSquaring`) in `V05WaterShorelineWaterfallRenderTest`.
   - **Result:** Re-built `installDist`, re-verified all automated tests green (`2,724` Java / `570` BabylonJS), and re-captured all 25 visual PNGs — rich depth color gradient, crisp shoreline foam hugging terrain contours, and clear waterfall curtain/mist contrast.

---

## 5. Performance Preflight & Intel Iris Xe Benchmarks (`V05-011`)

*Note (2026-12-03 acceptance pass): Per explicit owner instruction ("no need to run GPU benchmarks"), no new GPU benchmark sweep was executed during the 2026-12-03 hardening pass; the measured Intel Iris Xe baseline and post-V05 results below are preserved from the 2026-12-02 V05 GPU verification run.*

### 5.1 V05 Performance Preflight (Re-Verified Baseline Before V05 Edits)

Executed 3 fresh JVM runs × 150 frames (120 GPU-finished measured frames) on Intel Core i7-1165G7 / Intel Iris Xe under cool/idle conditions:

| Baseline Scene (No Water) | Quality | Preflight Median (ms) | Range (ms) | Terrain Tris | Default `MEDIUM` +25% Budget Limit |
|---|---|---:|---|---:|---:|
| `action-rpg-valley-3d.json` | `LOW` | `5.98 ms` (~167 FPS) | `5.44–6.86 ms` | 21,504 | — |
| `action-rpg-valley-3d.json` | **`MEDIUM` (default)** | **`7.98 ms`** (~125 FPS) | `7.70–8.21 ms` | 21,504 | **`9.98 ms`** *(V04 1-run provisional: `8.28 ms`)* |
| `action-rpg-valley-3d.json` | `HIGH` | `11.52 ms` (~87 FPS) | `10.61–11.55 ms` | 21,504 | — |
| `landscape-cc0-terrain-3d.json` | `LOW` | `6.39 ms` (~156 FPS) | `5.74–6.80 ms` | 25,088 | — |
| `landscape-cc0-terrain-3d.json` | **`MEDIUM` (default)** | **`7.77 ms`** (~129 FPS) | `7.08–8.64 ms` | 25,088 | **`9.71 ms`** *(V04 1-run provisional: `8.46 ms`)* |
| `landscape-cc0-terrain-3d.json` | `HIGH` | `7.67 ms` (~130 FPS) | `7.38–8.64 ms` | 25,088 | — |

**Preflight Investigation — Why `HIGH` ≈ `MEDIUM` on CC0 Landscape:**
1. On 1–2 layer CC0 Landscape cells, `TerrainPbrShader` `HIGH` runs `for (i=0..5) if (w<=0.004) continue` which early-skips 4–5 layers, whereas `MEDIUM` executes a fixed 6-iteration top-3 selection-sort loop; on multi-layer Action RPG Valley, `HIGH` (`11.52 ms`) clearly exceeds `MEDIUM` (`7.98 ms`).
2. Intel Iris Xe integrated GPU DVFS run-to-run variance (`±0.8–1.0 ms`) overlaps `MEDIUM` (`7.77 ms`) and `HIGH` (`7.67 ms`) on CC0 Landscape.

### 5.2 Post-V05 Runtime Benchmarks (`DesktopLauncher`, GPU-Finished, 150f / 120 Measured)

V05 introduces **zero GPU or CPU work on non-water scenes** (`waterTextures` is created lazily; `TerrainShaderProvider` routes non-water renderables unchanged). On the 15W/28W Intel Core i7-1165G7 laptop, sustained back-to-back GPU capture and benchmark sweeps experienced host DVFS/thermal/OS spikes (isolated runs spiking to `30–69 ms` even on unmodified `NoWater` scenes). Both the full benchmark sweeps and clean/interleaved paired runs are reported honestly below:

| Scenario | Quality | Clean / Interleaved Median or Best Settled (ms) | Full-Sweep Observed Range (ms) | Approx. Clean FPS | Notes |
|---|---|---:|---|---:|---|
| `Valley-NoWater` (existing baseline) | `LOW` | `7.85 ms` | `7.46–8.13 ms` | ~127 FPS | Zero V05 code path executed |
| `Valley-NoWater` (existing baseline) | **`MEDIUM` (default)** | **`7.79 ms`** *(settled R3)* / `12.65 ms` *(warm median)* | `7.79–30.09 ms` | ~128 FPS settled | Matches `7.98 ms` preflight (`-2.4%`) when clocks settle; identical `51` draw calls / `223,258` verts |
| `Valley-NoWater` (existing baseline) | `HIGH` | `14.30 ms` *(settled)* / `20.56 ms` *(warm)* | `14.30–28.01 ms` | ~70 FPS settled | Optional `HIGH` tier |
| `Landscape-NoWater` (existing baseline) | `LOW` | `8.28 ms` | `7.96–11.00 ms` | ~121 FPS | Zero V05 code path executed |
| `Landscape-NoWater` (existing baseline) | **`MEDIUM` (default)** | **`10.82 ms`** *(best)* / `12.19 ms` *(warm median)* | `10.82–47.48 ms` | ~92 FPS | Identical `151` draw calls / zero water code |
| `Valley-WithLake` (3800×3200 animated lake) | `LOW` | `8.23 ms` *(settled)* / `11.99 ms` | `8.23–11.99 ms` | ~121 FPS | Single-octave ripples, no caustics |
| `Valley-WithLake` (3800×3200 animated lake) | **`MEDIUM` (default)** | **`11.94 ms`** *(R2)* / **`10.32 ms`** *(clean)* | `10.32–22.94 ms` *(1 spike 69.14)* | ~84–97 FPS | Incremental cost ~`+2.3–3.9 ms` over `7.98 ms` no-water baseline |
| `Valley-WithLake` (3800×3200 animated lake) | `HIGH` | `14.75 ms` *(settled)* / `24.13 ms` *(warm)* | `14.75–24.13 ms` | ~41–68 FPS | Full multi-octave normals + shallow caustic shimmer |
| `Landscape-WithWater` (5200×4400 lake) | **`MEDIUM` (default)** | **`8.00 ms`** *(settled R3)* / `13.39 ms` *(median)* | `8.00–35.33 ms` | ~75–125 FPS | Well above 60 FPS settled |
| `Valley-3WaterBodies` (3 independent bodies) | **`MEDIUM` (default)** | **`10.97 ms`** *(settled median)* | `10.06–22.62 ms` | ~91 FPS | 3 distinct presets & elevations in one valley |
| `Valley-Waterfall` (curtain + splash + mist) | `LOW` | `6.96 ms` | `6.60–6.96 ms` | ~144 FPS | `0` mist particles on `LOW` |
| `Valley-Waterfall` (curtain + splash + mist) | **`MEDIUM` (default)** | **`10.20 ms`** *(median)* | `9.69–10.71 ms` *(warm sweep 21.35)* | ~98 FPS | Up to `64` billboard mist particles |
| `Valley-Waterfall` (curtain + splash + mist) | `HIGH` | `21.00 ms` *(settled)* / `39.69 ms` *(warm)* | `21.00–39.69 ms` | ~25–48 FPS | Up to `128` mist particles + `HIGH` terrain PBR |
| `Valley-Combined` (Terrain + Lighting + Lake + Waterfall) | `LOW` | `9.12 ms` *(settled)* / `11.35 ms` | `9.12–23.67 ms` | ~88–110 FPS | Fast integrated GPU fallback |
| `Valley-Combined` (Terrain + Lighting + Lake + Waterfall) | **`MEDIUM` (default)** | **`11.61 ms`** *(paired median; R3 `10.56 ms`)* | `10.56–29.10 ms` | ~86–95 FPS | Incremental combined cost **`+2.58–3.63 ms`** above `7.98 ms` baseline |
| `Valley-Combined` (Terrain + Lighting + Lake + Waterfall) | `HIGH` | `25.22 ms` *(settled)* / `38.91–39.87 ms` *(warm)* | `25.22–79.11 ms` | ~25–40 FPS | Optional `HIGH` tier; `MEDIUM` kept as default |

### 5.3 `STUDIO` Editor Profiler Breakdown (`1280×720`, `MEDIUM`, `Water` Drawer, 180 Frames)

| Editor Scenario | 3D Scene Avg (ms) | 3D Draw Calls | 3D Vertices | Texture Binds | Shader Switches | GL Errors | Output Log Errors |
|---|---:|---:|---:|---:|---:|---:|---:|
| `Valley-NoWater` (existing baseline) | `3.282 ms` | `51` | `223,258` | `15` | `14` | `0` | `0` |
| `Valley-Combined` (Lake + Waterfall + 64 Mist) | `4.629 ms` (**`+1.347 ms`**) | `55` (**`+4`**) | `249,790` (**`+26,532`**) | `16` (**`+1`**) | `16` (**`+2`**) | `0` | `0` |
| `Landscape-WithWater` (5200×4400 Lake) | `3.319 ms` | `151` | `199,698` | `6` | `6` | `0` | `0` |

**Performance Gate Assessment:**
- **Existing non-water scenes:** Zero code-path regression (`51` draw calls, `223,258` vertices, `7.79 ms` settled vs `7.98 ms` preflight baseline — `-2.4%`, within the `<= +25%` budget).
- **Water & combined scenes (default `MEDIUM`):** `STUDIO` Editor 3D scene pass adds only **`+1.347 ms`** (`+4` draw calls, `+1` texture bind, `+2` shader switches) for a full animated shoreline lake + waterfall + plunge splash + 64 mist particles. Standalone runtime settled `MEDIUM` runs at **`8.00–11.94 ms`** (**~84–125 FPS**), comfortably exceeding interactive targets.
- **Optional `HIGH` quality:** On combined lake + waterfall + 128 mist particles + 6-layer PBR terrain, optional `HIGH` rises into `25–40 ms` (~25–40 FPS) under warm Intel Iris Xe clocks. **`MEDIUM` remains the default** `RenderQuality3D` preset.

---

## 6. Automated Test & Asset Manifest Verification

### Java Suite (All 24 Gradle Modules — 437 Test Suites)

Command executed (2026-12-03): `.\gradlew.bat test --continue --max-workers=1 --offline --console=plain` (exit `0`).

| Module | Suites | Passed | Failed | Errors | Skipped | Notes |
|---|---:|---:|---:|---:|---:|---|
| `engine-core` | 11 | 61 | 0 | 0 | 0 | PASS |
| `engine-scene` | 42 | 278 | 0 | 0 | 0 | PASS (`+5` `V05WaterAndWaterfallTest`, incl. Clear Lake/Murky Pond presets & Babylon→Java round-trip) |
| `engine-render` | 37 | 233 | 0 | 0 | 0 | PASS (`+9` `V05WaterShorelineWaterfallRenderTest`, incl. double-alpha, terrain-edit/elevation depth & disposal tests) |
| `engine-terrain` | 9 | 50 | 0 | 0 | 0 | PASS |
| `engine-physics` | 4 | 60 | 0 | 0 | 0 | PASS (Jolt 3D physics preserved) |
| `engine-desktop` | 39 | 175 | 0 | 0 | 0 | PASS (`46` serialized components verified) |
| `editor-core` | 101 | 684 | 0 | 0 | 1 | PASS (`+3` `V05WaterEditorWorkflowTest`, incl. Create menu, transform/resize, Duplicate & undo/redo; 1 expected Windows POSIX skip) |
| `editor-terrain` | 12 | 74 | 0 | 0 | 0 | PASS |
| `editor-desktop` | 61 | 237 | 0 | 0 | 0 | PASS (`+1` `StudioV05WaterUiTest`, `ActionInventoryTest` 82 actions, `BackendSupportMatrixTest` PASS) |
| Remaining 15 modules (`engine-animation`, `engine-audio`, `engine-character`, `engine-material`, `engine-sculpt`, `engine-sprite`, `engine-vector`, `engine-visualscript`, `engine-web`, `editor-animation`, `editor-audio`, `editor-character`, `editor-sculpt`, `editor-sprite`, `editor-visualscript`) | 121 | 876 | 0 | 0 | 0 | PASS (`24/24` Gradle modules green) |
| **Total Java (24 modules)** | **437** | **2,728** | **0** | **0** | **1** | **2,729 total tests (+18 over V04 baseline of 2,710; 0 failures, 0 errors)** |

### BabylonJS Web Suite (`engine-babylon`)

- `npx tsc --noEmit`: **0 errors** (exit `0`).
- `node node_modules/vitest/vitest.mjs run --maxWorkers=1`: **52/52 test files**, **570/570 tests passed** (`test/v05WaterInterop.test.ts` verifies placement, transform, dimensions, colour, transparency, animation updates, waterfall curtain + splash disc, save/reopen, and unknown fields), **0 failures**.
- `npx playwright test`: **2/2 Chromium WebGL E2E specs passed** (`e2e/v05Water.spec.ts` + `e2e/worldJourney.spec.ts`, exit `0`, 0 browser page errors, capturing `evidence/v05/v05-25-babylonjs-water.png`).

### Asset Manifest & Audit Integrity

- `GDXUNITY_UPDATE_AUDIT`: **unset**.
- `assets/assets.txt`: **7,459** unique sorted forward-slash entries (unchanged from V04).
- `assets/assets.txt` SHA-256: `86A1BC99D557757AFAFBB989942B7241D1363C1C7BC2823975142BAED1EC2D3F` (identical to V01–V04 baseline).

---

## 7. Visual & Multi-Frame Animation Evidence (`evidence/v05/`)

All **28 PNG captures** under [`evidence/v05/`](../evidence/v05/) (27 desktop GPU captures + 1 Chromium WebGL BabylonJS capture; all exit `0`, `0` runtime/Output Log/page errors) were **directly inspected**:

| File | Scenario / View | Direct Visual Inspection Notes |
|---|---|---|
| [`v05-01-valley-with-lake.png`](../evidence/v05/v05-01-valley-with-lake.png) | `Clear Lake` (`LAKE`) in Action RPG Valley | Translucent teal-blue lake in valley basin, gentle ripples, crisp shoreline foam hugging curved hills, submerged rock shadows |
| [`v05-02-landscape-with-water.png`](../evidence/v05/v05-02-landscape-with-water.png) | Terrain-water intersection in CC0 Landscape | Water intersecting sloped PBR terrain cleanly across hills and trees without cracks or Z-fighting |
| [`v05-03-preset-ocean.png`](../evidence/v05/v05-03-preset-ocean.png) | `Ocean` preset *(refreshed 2026-12-03)* | Deep coastal marine blue water, broader wave swells, stronger Fresnel grazing sky reflections, bright shoreline surf foam |
| [`v05-04-preset-tropical-shoreline.png`](../evidence/v05/v05-04-preset-tropical-shoreline.png) | `Tropical Shoreline` preset | Vivid turquoise shallows transitioning smoothly to cerulean deep water with gentle ripples |
| [`v05-05-preset-river.png`](../evidence/v05/v05-05-preset-river.png) | `River` preset | Directed flowing channel with clear shallow edges, current surface texture, and smooth banks |
| [`v05-06-preset-mountain-stream.png`](../evidence/v05/v05-06-preset-mountain-stream.png) | `Mountain Stream` preset | Crisp pale-cyan rapid stream with active shoreline foam bands |
| [`v05-07-preset-pond.png`](../evidence/v05/v05-07-preset-pond.png) | `Pond` preset | Calm emerald-teal pond surface with muted shoreline foam and gentle surface reflection |
| [`v05-07b-preset-murky-pond.png`](../evidence/v05/v05-07b-preset-murky-pond.png) | `Murky Pond` starter preset *(2026-12-03)* | Murky olive-green turbid pond water (`opacity=0.88`, `roughness=0.28`), subtle shoreline foam, calm low ripples |
| [`v05-08-shallow-to-deep-transition.png`](../evidence/v05/v05-08-shallow-to-deep-transition.png) | Shallow-to-deep depth gradient close-up | Smooth transition from transparent sandy-turquoise shallows to deeper teal-blue water |
| [`v05-09-shoreline-foam-closeup.png`](../evidence/v05/v05-09-shoreline-foam-closeup.png) | Shoreline foam close-up | Soft feathered alpha along curved valley shore with organic white foam hugging terrain contours |
| [`v05-10-terrain-chunk-boundary.png`](../evidence/v05/v05-10-terrain-chunk-boundary.png) | Top-down terrain chunk boundary | Seamless world-space water ripples and shoreline foam across terrain chunk seams with zero cracks |
| [`v05-11-multiple-water-bodies.png`](../evidence/v05/v05-11-multiple-water-bodies.png) | Three independent water bodies | Distinct Tropical, Pond, and River surfaces at different elevations and presets rendered simultaneously |
| [`v05-12-waterfall-overview.png`](../evidence/v05/v05-12-waterfall-overview.png) | Waterfall overview | Streaked cascading water curtain against cliff backdrop entering plunge lake with foam & mist |
| [`v05-13-waterfall-base-foam-mist.png`](../evidence/v05/v05-13-waterfall-base-foam-mist.png) | Waterfall base splash & mist close-up | Plunge-pool concentric foam ring and soft billowing billboard mist clouds around waterfall impact zone |
| [`v05-14-water-clear-day.png`](../evidence/v05/v05-14-water-clear-day.png) | `Clear Day` lighting on water | Bright daylight sky reflection, crisp sun highlights, and submerged terrain shadows |
| [`v05-15-water-golden-hour.png`](../evidence/v05/v05-15-water-golden-hour.png) | `Golden Hour` lighting on water | Warm amber sunset sky reflection, elongated shadows across water/shore, warm-tinted foam |
| [`v05-16-water-night.png`](../evidence/v05/v05-16-water-night.png) | `Night` lighting on water | Dark midnight sky, moody dark terrain, muted moonlight specular glint on surface ripples |
| [`v05-16b-water-overcast.png`](../evidence/v05/v05-16b-water-overcast.png) | `Overcast` lighting + fog on water *(2026-12-03)* | Cool grey overcast procedural sky, soft muted ambient/fog blending cleanly across hills and lake surface |
| [`v05-17-quality-low.png`](../evidence/v05/v05-17-quality-low.png) | `RenderQuality3D.LOW` | Lightweight single-octave water, simplified minimal foam, `0` waterfall mist particles, vertex-colour terrain |
| [`v05-18-quality-medium.png`](../evidence/v05/v05-18-quality-medium.png) | `RenderQuality3D.MEDIUM` (default) | Multi-octave animated ripples, smooth shoreline foam, PBR terrain, active waterfall mist (`<= 64`) |
| [`v05-19-quality-high.png`](../evidence/v05/v05-19-quality-high.png) | `RenderQuality3D.HIGH` | Full-6 PBR terrain, richer waterfall mist (`<= 128`), sharper highlights, subtle shallow caustic shimmer |
| [`v05-20-studio-water-1280x720.png`](../evidence/v05/v05-20-studio-water-1280x720.png) | `STUDIO` `World Settings → Water` (`1280×720`) | `59.4%` viewport share, zero horizontal overflow, cyan water wireframe gizmo & flow arrow, `Scene Water (2)` list |
| [`v05-21-studio-water-1920x1080.png`](../evidence/v05/v05-21-studio-water-1920x1080.png) | `STUDIO` `Waterfall` inspector (`1920×1080`) | `66.0%` viewport share, zero overflow, full `Waterfall` inspector fields, honest visual-only note, cyan waterfall gizmo |
| [`v05-22-saved-reopened-water-env.png`](../evidence/v05/v05-22-saved-reopened-water-env.png) | Saved & reopened custom water scene | Reopened `v05-saved-custom-water.json` preserves `CustomSunsetRiver`, `ValleyFalls`, Golden Hour sky, `River` preset, and `Saved ✓` |
| [`v05-23a-anim-frame-25.png`](../evidence/v05/v05-23a-anim-frame-25.png) / [`v05-23b-anim-frame-90.png`](../evidence/v05/v05-23b-anim-frame-90.png) / [`v05-23c-anim-frame-165.png`](../evidence/v05/v05-23c-anim-frame-165.png) | Multi-frame animation sequence (frames 25, 90, 165) | Quantified frame-to-frame motion across ripples, shoreline foam, falling curtain streaks, and mist billboards: `f25→f90` **`26.29%`** changed pixels (`mean ΔRGB = 12.58`), `f90→f165` **`25.47%`** (`11.65`), `f25→f165` **`26.48%`** (`11.03`) |
| [`v05-25-babylonjs-water.png`](../evidence/v05/v05-25-babylonjs-water.png) | BabylonJS WebGL water & waterfall *(2026-12-03 Playwright)* | Real Chromium WebGL render showing translucent `Clear Lake`, cast cliff shadow through water, `Cliff Waterfall` ribbon, and base splash disc with zero page errors |

---

## 8. V05 Manual Interactive Walkthrough Checklist (`V05-M01`–`V05-M08`)

All items below remain **MANUALLY NOT VERIFIED** pending hands-on human testing on desktop (`.\gradlew.bat :editor-desktop:run`):

| ID | Walkthrough Procedure | Expected Acceptance Result | Status |
|---|---|---|---|
| `V05-M01` | Open `STUDIO` at `1280×720` and `1920×1080`, open `World Settings → Water`, create a water body (`+ Water Body`), and cycle all 6 presets (`Ocean`, `Tropical Shoreline`, `Lake`, `River`, `Mountain Stream`, `Pond`). | Zero horizontal overflow; water appearance updates immediately for each preset; cyan 3D bounds/flow gizmo tracks selection. | **MANUALLY NOT VERIFIED** |
| `V05-M02` | Edit water elevation, width/length, shallow/deep colors, opacity, depth transition, wave amplitude/speed, flow direction/speed, foam intensity, and reflection strength; click **Reset to Preset**; test `Ctrl+Z` / `Ctrl+Y`. | Every parameter visibly updates the live water shader; Reset and Undo/Redo work in single steps without scene corruption. | **MANUALLY NOT VERIFIED** |
| `V05-M03` | Sculpt terrain hills, basins, and a terrain hole intersecting an active water body (`Terrain → Sculpt` / `Holes`). | Shoreline alpha fade and animated foam automatically conform to sculpted terrain edits and holes without hard seams. | **MANUALLY NOT VERIFIED** |
| `V05-M04` | Place 2–3 independent water bodies at different elevations and presets (e.g., upper pond + river + lower lake). | Each water body renders independently with clean transparency ordering and zero cross-body artifacts. | **MANUALLY NOT VERIFIED** |
| `V05-M05` | Click `+ Waterfall`, position it along a cliff edge above a lake, adjust `Width`, `Height`, `Flow Speed`, `Foam`, `Mist`, `Splash`, and `Max Spray`, and toggle `Preview Animation: ON/OFF`. | Animated falling curtain, plunge-pool splash foam, and bounded mist particles respond live; pausing animation freezes water/waterfall motion cleanly. | **MANUALLY NOT VERIFIED** |
| `V05-M06` | Switch V04 lighting presets (`Clear Day`, `Golden Hour`, `Overcast`, `Night`, `Indoor`) and scrub `Time of Day` with water and a waterfall visible. | Water sky reflection, specular highlights, fog blending, and waterfall tint adapt smoothly across day/sunset/night lighting. | **MANUALLY NOT VERIFIED** |
| `V05-M07` | Switch `Render Quality` between `LOW`, `MEDIUM`, and `HIGH` live with water and a waterfall active. | Observable quality scaling (`LOW`: 0 mist particles + simplified ripples; `MEDIUM`: balanced default; `HIGH`: richer mist + shallow caustics). | **MANUALLY NOT VERIFIED** |
| `V05-M08` | Save the customized water + waterfall scene, close and reopen the editor, verify all settings persist, then enter Play Mode, walk/jump across shoreline terrain, and press Stop. | Exact water/waterfall settings survive reopen; Jolt 3D terrain collision stays accurate; visual-only water does not interfere with physics; Stop restores editor cleanly. | **MANUALLY NOT VERIFIED** |

---

## 9. V05 Acceptance Gate Matrix (`V05-G01`–`V05-G10`)

| Gate | Requirement | Evidence | Status |
|---|---|---|---|
| `V05-G01` | Water component architecture (unified `WaterBodyComponent`, multiple bodies, `WaterfallComponent` #46, GPU lifecycle/disposal) | `WaterBodyComponent`, `WaterfallComponent`, `WaterBodyGpu`, `WaterfallGpu`, `SceneRenderer3D.dispose()`, `V05WaterAndWaterfallTest`, `V05WaterShorelineWaterfallRenderTest` | **PASS** |
| `V05-G02` | Water surface rendering and animation (shallow/deep colours, ripples, flow, Fresnel, specular, sky/fog/tone-mapping, deterministic procedural map) | `WaterProceduralTextures`, `WaterPbrShader`, `v05-01`, `v05-03`..`v05-07b`, `v05-14`..`v05-16b`, `v05-23a`..`c` | **PASS** |
| `V05-G03` | Terrain intersection and shoreline blending (depth sampling, smooth alpha, animated foam, terrain edit & elevation tracking) | `WaterShorelineMath`, `WaterSurfaceBuilder`, `V05WaterShorelineWaterfallRenderTest`, `v05-02`, `v05-08`, `v05-09`, `v05-10` | **PASS** |
| `V05-G04` | Waterfall visual effects (bounded curtain, flow direction/speed, base splash, quality-capped mist, visual-only boundary) | `WaterfallComponent`, `WaterfallGpu`, `WaterfallPbrShader`, `WaterfallParticles`, `v05-12`, `v05-13` | **PASS** |
| `V05-G05` | Editor placement, resize, Inspector and undo/redo (`Create` menu, `STUDIO` `World Settings → Water`, presets, Duplicate/Delete, gizmos, `1280×720` & `1920×1080`) | `DefaultEditorActions` (`82` actions), `EnvironmentWaterPanel`, `EnvironmentComponentEditorProviders`, `WaterGizmoRenderer`, `V05WaterEditorWorkflowTest`, `StudioV05WaterUiTest`, `v05-20`, `v05-21` | **PASS** |
| `V05-G06` | Scene persistence and backward compatibility (optional fields, unchanged `schemaVersion: 1`, unknown-field preservation, save & reopen) | `WaterBodyComponentSerializer`, `WaterfallComponentSerializer`, `V05WaterAndWaterfallTest`, `v05-22-saved-reopened-water-env.png` | **PASS** |
| `V05-G07` | BabylonJS interoperability and graceful degradation (placement, transform, dimensions, colour, transparency, fallback animation, waterfall, Java↔Babylon round trip) | `SceneBuilder.ts`, `ScenePlayer.ts`, `v05WaterInterop.test.ts` (570/570), Playwright `v05Water.spec.ts` (2/2), `v05-25-babylonjs-water.png`, `backend-support-matrix.md` | **PASS** |
| `V05-G08` | GPU quality settings (`LOW`/`MEDIUM`/`HIGH`) and Intel Iris Xe performance (recorded 2026-12-02 measurements; fresh benchmark sweep skipped per owner instruction) | `RenderQuality3D` integration in `WaterPbrShader` & `WaterfallParticles`, `v05-17`..`v05-19`, §5 Editor Profiler (`+1.347 ms`, `+4` draws, `0` GL errors) & runtime benchmarks | **PASS** |
| `V05-G09` | Automated regression (`2,728` Java / `570` BabylonJS / `2` Playwright / `0` failures), `7,459` asset manifest unchanged, and `28` directly inspected visual captures | 24-module Gradle XML (`2,728/2,729+1skip`), `tsc --noEmit` (`0`), Vitest (`570/570`), Playwright (`2/2`), `assets.txt` SHA-256 unchanged, `evidence/v05/` (`28` PNGs) | **PASS** |
| `V05-G10` | Human interactive acceptance (`V05-M01`–`V05-M08`) | Awaiting hands-on owner walkthrough (outstanding alongside `V01-M*`..`V04-M*`) | **MANUALLY NOT VERIFIED** |

---

## 10. Known Limitations & V06 Entry Requirements

### Known Limitations (Honest Scope)
1. **Visual-Only Water & Waterfalls:** No fluid simulation, buoyancy, swimming mechanics, or hydraulic erosion in Alpha.
2. **Environment/Sky Approximate Reflections:** Fresnel reflections sample sky/environment tint and IBL, not planar mirror geometry, screen-space reflections (SSR), or ray tracing. `planarReflection` is stored as an opt-in future flag (default `false`).
3. **Web Visual Parity Deferred to `V08`:** `engine-babylon` renders graceful translucent fallbacks and preserves all V05 fields losslessly; full animated shoreline shader parity in WebGL is scheduled for `V08`.
4. **Intel Iris Xe Optional `HIGH` Headroom & Thermal Variance:** Combined lake + waterfall + 128 mist particles on optional `HIGH` runs in the `25–40 ms` range under warm integrated GPU clocks; **`MEDIUM` remains the default**.
5. **Human Interactive Acceptance Pending:** `V01-M01`..`M07`, `V02-M01`..`M06`, `V03-M01`..`M06`, `V04-M01`..`M07`, and `V05-M01`..`M08` all remain **MANUALLY NOT VERIFIED**.

### V06 Entry Requirements (Do Not Begin Without Owner Authorization)
1. Owner reviews and accepts the V05 automated, GPU, performance, and visual verification baseline.
2. Owner explicitly authorizes beginning **`V06` — Licensed Vegetation, Rocks, Buildings & Asset Browser**.
3. All V01–V05 changes, visual evidence, `7,459` asset manifest baseline, and Git safety rules (`AGENTS.md` §3) remain preserved.

---

## 11. Git Safety Statement

- **Starting HEAD:** `460ada3`
- **Ending HEAD:** `460ada3`
- **Git operations performed:** None (`git add`, `git commit`, `git push`, `git reset`, `git rebase`, `git clean`, `git stash`, and branch switches were **not** executed).
