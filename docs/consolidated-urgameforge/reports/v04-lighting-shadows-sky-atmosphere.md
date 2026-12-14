# urGameForge — V04 Lighting, Shadows, Sky & Atmosphere Verification Report

- **Milestone:** `V04` — Lighting, Shadows, Sky & Atmosphere (`TD-113`)
- **Date:** 2026-12-02
- **Git Branch:** `phase-12-3d-foundation`
- **Starting / Ending Git HEAD:** `460ada3` (`Interrupted`, child of `739c8db` and `dd39218`) — **no git stage, commit, push, reset, or stash operations were performed**
- **Host / GPU Hardware:** Windows 11, Intel Core i7-1165G7, Intel Iris Xe Graphics (integrated GPU, OpenGL 4.6 / GLSL 130+ compatibility)
- **Overall Milestone Status:** **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** (`V04-G01`–`V04-G09` PASS; `V04-G10` human interactive walkthrough **MANUALLY NOT VERIFIED**)
- **Next Milestone:** `V05` — Water, Shoreline & Waterfalls (`TD-113`) — **NOT STARTED (awaiting explicit owner authorization)**

---

## 1. Executive Summary & V03 Performance Gate Clarification

`V04` delivers a unified, hardware-aware lighting, shadow, procedural sky, atmospheric fog, environment preset, and time-of-day rendering pipeline integrated directly into urGameForge's existing `gdx-gltf` PBR pipeline (`SceneRenderer3D`, `TerrainPbrShader`, `AtmosphereRenderer`) and `STUDIO` editor shell (`World Settings → Lighting`, `InspectorPanel`, and 3D light gizmos).

### V03 Performance Gate Clarification (Owner Instruction §4)
- In `V03`, the **default `MEDIUM`** quality configuration satisfied the `<= 25%` performance regression budget (`9.51 ms` vs `10.39 ms` on Action RPG Valley, `-8.5%`; `10.39 ms` vs `10.60 ms` on CC0 Landscape, `-2.0%`), whereas the **optional `HIGH`** tier exceeded the 25% budget (`15.44 ms` valley, `13.87 ms` landscape).
- Project documentation now explicitly distinguishes **default `MEDIUM` quality acceptance** from **optional `HIGH` quality performance**, keeping **`MEDIUM` as the default** `RenderQuality3D` across runtime and editor.
- Through `V04`'s zero-local-light shader variant optimization and 4-tap wide PCF tuning, **all three tiers (`LOW`, `MEDIUM`, and `HIGH`) now outperform the V03 baseline on Intel Iris Xe** (`MEDIUM`: `6.62 ms` valley `-30.4%`, `6.77 ms` landscape `-34.8%`; `HIGH`: `12.20 ms` valley `-21.0%`, `6.45 ms` landscape `-53.5%`).

---

## 2. Reused Architecture & Genuine Gaps Filled

Rather than creating a competing renderer, `V04` builds directly on existing engine and editor infrastructure:

| Existing System Reused | Genuine Architectural Gap Identified | V04 Resolution |
|---|---|---|
| `SceneRenderer3D` (`engine-render`) | No `SpotLightComponent` rendering, uncompensated local-light distance scale (100 units/m), fixed shadow depth bias only, no per-mesh `castShadows`/`receiveShadows`, no `TimeOfDayCycle` playback or `ambientIntensity` wiring | Added `SpotLightComponent` (`KHR_lights_punctual` cones + entity rotation), range-compensated `PointLightComponent`, quality-tiered nearest local-light caps (`LOW` 2P/1S, `MEDIUM` 6P/4S, `HIGH` 8P/4S), configurable directional shadow resolution/distance/bias/normalBias/PCF, per-mesh shadow caster/receiver controls, `ambientIntensity`, and live `TimeOfDayCycle` with `0.035` IBL rebake hysteresis |
| `TerrainShaderProvider` & `TerrainPbrShader` (`engine-render`) | Ordinary meshes fell back to unpatched `PBRShader`, causing shadow bias/PCF and height-fog divergence vs. terrain; global `numPointLights`/`numSpotLights` paid full GGX ALU cost even with zero local lights | Added shared `EnvironmentRenderAttribute`, `EnvironmentShaderPatch`, and `EnvironmentPbrShader`; `TerrainPbrShader` extends `EnvironmentPbrShader` so terrain and ordinary meshes share identical shadow normal bias, PCF, shadow border fade, `receiveShadows`, and height fog; compiles zero-local-light shader variants when a scene has no point/spot lights |
| `ShadowBounds` (`engine-render`) | Orthographic/isometric cameras projected `fit()` 1,500+ units forward/underground, dropping nearby scene casters from the shadow frustum | Added `ShadowBounds.fitCentered(...)` centered on the visible isometric frustum while preserving texel-snapped stable projection |
| `AtmosphereRenderer` (`engine-render`) | Single 2-quad gradient with no horizon haze band or visible sun disc/halo | Upgraded `MEDIUM`/`HIGH` to a 10-band analytical procedural sky with horizon haze blending and procedural sun disc + halo (zero per-frame allocations); preserved 2-quad fast fallback on `LOW`; no unapproved HDRI/skybox downloads |
| `DirectionalLightComponent`, `PointLightComponent`, `SkyLightComponent`, `ToneMappingComponent`, `AtmosphereComponent`, `AtmospherePreset`, `MeshPrimitiveComponent`, `ModelComponent` | Missing `SpotLightComponent`, directional shadow tuning fields, point attenuation/castShadows, height fog & time-of-day metadata, per-mesh `castShadows`/`receiveShadows`, and 5 reusable editable presets | Added `SpotLightComponent` (+ serializer, registered as component #45 in `GameComponentSerializers`), `LightingPreset` (5 presets: `Clear Day`, `Golden Hour`, `Overcast`, `Night`, `Indoor`), `TimeOfDayCycle`, and backward-compatible optional fields + unknown-field preservation |
| `EnvironmentPresets` (`editor-core`) | Only supported weather presets; lacked single-step undoable environment lighting presets, reset-to-preset, and quick local-light creation | Added `applyLightingPreset`, `resetLightingPreset`, `addPointLight`, `addSpotLight`, and `applyLightingPresetToScene` with single-step `EditorCommand` undo/redo |
| `EditorApplication` `STUDIO` `World Settings`, `InspectorPanel`, `ScenePaneFactory` (`editor-desktop`) | No unified lighting/preset/time-of-day drawer, no `Spot Light` inspector or 3D light gizmos, isometric ground grid occluded by sky | Added compact zero-overflow `EnvironmentLightingPanel` (`228 px`) as `World Settings → Lighting` tab (`General | Lighting | Players | Rules`), `LightGizmoRenderer` (directional rays, point spheres, spotlight inner/outer cones), expanded light/environment/mesh/model inspectors, and fixed `SceneEditorWorkspace.renderPane3D` sky overlay for the 3D ground grid |

---

## 3. Work-Package Implementation Summary (`V04-001`–`V04-009`)

### `V04-001` — Unified Lighting System
- **Supported light types:** Directional (`DirectionalLightComponent`), Point (`PointLightComponent`), Spotlight (`SpotLightComponent`, #45), Ambient (`AtmosphereComponent.ambientIntensity`), Environment/IBL (`SkyLightComponent` + prefiltered cubemaps).
- **Configurable parameters:** Color, intensity, direction, position, range, attenuation, spotlight inner/outer cone angles, shadow casting/receiving, and per-component enablement.
- **Consistent surface response:** `TerrainPbrShader` extends `EnvironmentPbrShader`, ensuring terrain, static meshes, characters, vegetation, buildings, and PBR materials share one lighting, shadow, and height-fog model.

### `V04-002` — Shadow System & Cascaded Shadow Map (CSM) / SSAO Evaluation
- **Implemented directional shadow controls:** Configurable `shadowMapResolution` (`512`–`4096`, capped at `1024` on `LOW`), `shadowDistance` (`0.7×` on `LOW`), `shadowBias` (depth bias), `shadowNormalBias` (normal-offset bias in vertex shader), `softShadows` (hard vs. 4-tap PCF on `MEDIUM` vs. 4-tap wide `1.35×` PCF on `HIGH`), smooth 6% shadow-map border fadeout (prevents hard shadow cutoff edges), per-mesh/model `castShadows` and `receiveShadows` (`NoShadowReceiveAttribute`), texel-snapped stable `ShadowBounds`, and orthographic `ShadowBounds.fitCentered(...)`.
- **Cascaded Shadow Maps (CSM) Evaluation:** `gdx-gltf`'s `CascadeShadowMap` multiplies shadow depth passes by cascade count (`N×` caster draw calls) and binds `N` additional fragment texture samplers (`u_csmSamplers0..N`), competing directly with `V03`'s 3 terrain PBR atlas samplers + 3 IBL cubemap/LUT samplers against Intel Iris Xe's fragment throughput and texture-unit budget. Retaining a single texel-snapped, normal-biased, border-faded PCF directional shadow map achieved `6.62–6.77 ms` (`148–151 FPS`) at `MEDIUM` with clean shadows on both terrain and meshes. **CSM is therefore explicitly deferred** with architecture rationale documented here rather than degrading integrated GPU performance.
- **SSAO Evaluation (`RND-001`):** Optional screen-space ambient occlusion requires an additional full-resolution depth/normal prepass and blur pass. Given Intel Iris Xe integrated GPU memory bandwidth limits and `V05` (water) / `V06` (dense vegetation) budget requirements ahead, SSAO is **not enabled by default in `V04`** and remains deferred pending post-`V07` valley profiling.

### `V04-003` — Procedural Sky & Atmosphere
- **Analytical procedural sky (`AtmosphereRenderer`):** 10-band zenith-to-horizon gradient with warm/cool horizon haze blending and analytical sun disc + glow halo on `MEDIUM`/`HIGH`; lightweight 2-quad gradient fallback on `LOW`.
- **Honest scope statement:** This is a fast **analytical procedural sky gradient + haze + sun disc** model, *not* physically based Rayleigh/Mie atmospheric scattering.
- **Fog & Tone Mapping:** Distance fog (`fogStart`/`fogEnd`/color), height-based valley fog (`heightFog`, `heightFogBase`, `heightFogFalloff`) unified across terrain and ordinary meshes in `EnvironmentShaderPatch`, plus `ToneMappingComponent` (`ACES_FILMIC`, `REINHARD`, `NONE`, configurable `exposure`).
- **Zero unapproved asset downloads:** No HDRIs, skyboxes, or external textures were downloaded.

### `V04-004` — Editable Environment Lighting Presets
- Five reusable presets defined in `LightingPreset` (not hardcoded in sample scenes):
  1. **Clear Day** (`CLEAR_DAY`) — bright high sun, cool sky fill, crisp shadows, subtle distant horizon haze.
  2. **Golden Hour** (`GOLDEN_HOUR`) — low warm amber sun, long shadows, warm sunset horizon glow, gentle valley height fog.
  3. **Overcast** (`OVERCAST`) — soft diffused cool-grey skylight, low-contrast directional fill, atmospheric mist.
  4. **Night** (`NIGHT`) — cool blue moonlight directional key, dark starry-navy sky, low ambient fill showcasing local point/spot lights.
  5. **Indoor** (`INDOOR`) — muted ambient/hemisphere fill, disabled exterior sun, neutral interior exposure suited to local lamps and accent spotlights.
- All presets are fully editable after application, support single-step undo/redo (`ApplyLightingPresetCommand`), provide one-click **Reset to Preset**, and persist custom overrides on save/reopen.

### `V04-005` — Day & Night Time-of-Day Controls
- `TimeOfDayCycle` evaluates sun direction, elevation, color, sky zenith/horizon colors, fog color, and ambient intensity deterministically from `timeOfDayHours` (`0.0`–`24.0`) and `sunAzimuth`.
- Supports live editor preview without entering Play Mode, plus optional automatic time progression (`timeOfDayPlaying`, `timeOfDaySpeed`, Pause/Resume).
- Weather simulation (rain, snow, volumetric clouds) remains out of scope for `V04`.

### `V04-006` — STUDIO Editor Integration
- Embedded `EnvironmentLightingPanel` (`COMPACT_WIDTH = 228f`, vertical-only scrolling, zero horizontal overflow) inside `STUDIO` `World Settings` alongside `General`, `Players`, and `Rules` (`List.of("General", "Lighting", "Players", "Rules")`).
- Controls cover: Environment Presets + Reset, Time of Day slider + Play/Pause + Speed, Sun & Shadows (intensity, shadow distance, bias, normal bias, resolution, soft shadows), Sky & Fog (distance + height fog), Exposure & Tone Mapping, Local Lights (`+ Point Light`, `+ Spot Light`, quick light selection), and `RenderQuality3D` (`LOW`/`MEDIUM`/`HIGH`).
- Expanded `InspectorPanel` for `DirectionalLightComponent`, `PointLightComponent`, `SpotLightComponent`, `AtmosphereComponent`, `MeshPrimitiveComponent` (`Cast Shadows`/`Recv Shadows`), and `ModelComponent` (`Cast Shadows`/`Recv Shadows`).
- Added `LightGizmoRenderer` in `ScenePaneFactory` (`PerspectivePane` & `AxisPane`) drawing 3D wireframe sun rays, point-light range rings, and spotlight inner/outer cones.
- Verified at both `1280×720` (`59.4%` viewport share with panel open) and `1920×1080` (`66.0%` viewport share with panel open) with zero horizontal overflow; `WORLD` fallback layout preserved.

### `V04-007` — Serialization & BabylonJS Interoperability
- Existing `.json` scenes, `.terrain` v1 files, and `project-manifest.json` contract versions remain 100% backward compatible; all new V04 fields are optional with sensible defaults.
- Unknown future fields are preserved losslessly (`preserve-unknown/1`).
- Updated `engine-babylon/src/runtime/SceneBuilder.ts` to parse `SpotLightComponent`, optional directional shadow fields (`shadowMapResolution`, `shadowBias`, `shadowNormalBias`, `softShadows`), `MeshPrimitiveComponent` `castShadows`/`receiveShadows`, and `ToneMappingComponent` operators (`NONE`/`REINHARD`/`ACES_FILMIC`), verified via `engine-babylon/test/v04LightingInterop.test.ts` (Java→BabylonJS & BabylonJS→Java round trip).
- Updated [`specifications/backend-support-matrix.md`](../specifications/backend-support-matrix.md) with `SpotLightComponent`.
- **Honest parity note:** Full desktop/web visual parity (procedural sky, height fog, IBL matching) is explicitly **not claimed in `V04`** and remains scheduled for `V08`.

---

## 4. Live GPU Defects Discovered & Fixed (`V04-009`)

1. **Live GPU Defect #1 — Pre-expanded `#include <shadows.glsl>` Shader Anchor Failure:**
   - **Symptom:** On first live GPU launch, `EnvironmentShaderPatch.patchFragment(...)` threw `IllegalStateException: Expected fragment shadows include anchor not found` because `PBRShaderProvider.createDefaultConfig()` pre-expands GLSL `#include` directives at runtime before returning `config.fragmentShader` (whereas headless synthetic shader strings kept raw `#include <shadows.glsl>`).
   - **Fix:** Anchored `EnvironmentShaderPatch` on `#ifdef unlitFlag` (always present immediately after the expanded `shadows.glsl` block in both raw and pre-expanded `gdx-gltf` shaders) and added a permanent pre-expanded shader regression test in `V04LightingShadowSkyTest`.
2. **Live GPU Defect #2 — Intel Iris Xe Fragment ALU Bloat & PCF Register Pressure:**
   - **Symptom:** Initial live GPU benchmark on Action RPG Valley (`MEDIUM`) measured `10.81 ms` (`+13.7%` vs V03) because setting `config.numPointLights = 8, config.numSpotLights = 4` globally forced 12 GGX local-light loop iterations per pixel even on scenes with zero local lights, and an unrolled 9-tap PCF branch increased fragment register pressure.
   - **Fix:** Updated `TerrainShaderProvider` and `EnvironmentPbrShader` to compile a zero-local-light shader variant (`#define numPointLights 0` / `#define numSpotLights 0`, preserving `GLSL3`/`USE_TEX_LOD`/`USE_IBL` prefixes) whenever the active scene has zero point/spot lights, and switched `HIGH` PCF to a 4-tap wider-radius filter (`1.35×`).
   - **Measured Result:** Action RPG Valley `MEDIUM` dropped from `10.81 ms` to **`6.62 ms`** (`-30.4%` faster than V03); CC0 Landscape `MEDIUM` dropped to **`6.77 ms`** (`-34.8%` faster than V03); `HIGH` dropped to `12.20 ms` valley / `6.45 ms` landscape.
3. **Visual Capture Script Path Fix (`v04-07`, `v04-08`, `v04-09`):**
   - Initial temporary capture scenes referenced `"samples/action-rpg-valley.terrain"` instead of `"terrains/Valley.terrain"`, leaving terrain unloaded underneath the arch/pillar showcase geometry. Corrected to `"terrains/Valley.terrain"` at valley floor `Z=1500` (`Y≈0`), re-captured all 3 PNGs (exit `0`, `0` runtime errors), and visually verified PBR terrain + shadows + point-light pools + spotlight cones.

---

## 5. Automated Test & Asset Manifest Verification

### Java Suite (All 24 Gradle Modules — 433 Test Suites)

Commands executed (`--max-workers=1 --offline --console=plain`):
- Full 24-module run: `.\gradlew.bat test --continue --max-workers=1 --offline --console=plain` (plus post-optimization `:engine-render:test --rerun-tasks` and `:editor-desktop:test --rerun-tasks`).

| Module | Suites | Passed | Failed | Errors | Skipped | Notes |
|---|---:|---:|---:|---:|---:|---|
| `engine-core` | 11 | 61 | 0 | 0 | 0 | PASS |
| `engine-scene` | 41 | 273 | 0 | 0 | 0 | PASS (`+4` `V04LightingAndEnvironmentTest`) |
| `engine-render` | 36 | 224 | 0 | 0 | 0 | PASS (`+5` `V04LightingShadowSkyTest`, re-verified post-optimization) |
| `engine-terrain` | 9 | 50 | 0 | 0 | 0 | PASS |
| `engine-physics` | 4 | 60 | 0 | 0 | 0 | PASS (Jolt 3D physics preserved) |
| `engine-desktop` | 39 | 175 | 0 | 0 | 0 | PASS (`45` serialized components verified) |
| `editor-core` | 100 | 681 | 0 | 0 | 1 | PASS (`+2` `V04EnvironmentPresetUndoTest`; 1 expected Windows POSIX skip) |
| `editor-terrain` | 12 | 74 | 0 | 0 | 0 | PASS |
| `editor-desktop` | 60 | 236 | 0 | 0 | 0 | PASS (`+1` `StudioV04LightingUiTest`, `BackendSupportMatrixTest` PASS) |
| Remaining 15 modules (`engine-animation`, `engine-audio`, `engine-character`, `engine-material`, `engine-sculpt`, `engine-sprite`, `engine-vector`, `engine-visualscript`, `engine-web`, `editor-animation`, `editor-audio`, `editor-character`, `editor-sculpt`, `editor-sprite`, `editor-visualscript`) | 121 | 876 | 0 | 0 | 0 | PASS (`24/24` Gradle modules green) |
| **Total Java (24 modules)** | **433** | **2,710** | **0** | **0** | **1** | **2,711 total tests (`+12` V04, 0 failures/errors)** |

### BabylonJS Web Suite (`engine-babylon/`)
- `npx tsc --noEmit`: **0 TypeScript compilation errors** (exit `0`).
- `node node_modules/vitest/vitest.mjs run --maxWorkers=1`: **51/51 test files**, **569/569 tests passed** (`+1` `test/v04LightingInterop.test.ts`), **0 failures**.

### Asset Manifest Verification (`assets/assets.txt`)
- Total entries: **7,459** | Unique entries: **7,459**
- SHA-256: `86A1BC99D557757AFAFBB989942B7241D1363C1C7BC2823975142BAED1EC2D3F` (**unchanged from V03 baseline**; zero assets added, deleted, or downloaded).
- `GDXUNITY_UPDATE_AUDIT` remained **unset** throughout all runs.

---

## 6. Intel Iris Xe GPU Performance Comparison vs. V03

### Runtime (`DesktopLauncher`, `120` frames / `90` measured, `GDXUNITY_RENDER_STATS=1`, GPU-finished timing, `0` shader/runtime errors)

| Scene (Terrain Tris) | Quality Tier | Pre-V03 Baseline | V03 Baseline | **V04 Measured** | **V04 FPS** | Delta vs. V03 | Delta vs. Pre-V03 | Budget Gate (`<= +25%` Default `MEDIUM`) |
|---|---|---:|---:|---:|---:|---:|---:|---|
| `action-rpg-valley-3d.json` (`21,504` tris) | `LOW` | — | `8.47 ms` | **`5.66 ms`** | `~177 FPS` | `-33.2%` | — | Reported separately |
| `action-rpg-valley-3d.json` (`21,504` tris) | **`MEDIUM` (Default)** | `10.39 ms` | `9.51 ms` | **`6.62 ms`** | **`~151 FPS`** | **`-30.4%`** | **`-36.3%`** | **PASS** |
| `action-rpg-valley-3d.json` (`21,504` tris) | `HIGH` (Optional) | — | `15.44 ms` | **`12.20 ms`** | `~82 FPS` | `-21.0%` | — | Reported separately (now under 16.6 ms!) |
| `landscape-cc0-terrain-3d.json` (`25,088` tris) | `LOW` | — | `9.75 ms` | **`5.75 ms`** | `~174 FPS` | `-41.0%` | — | Reported separately |
| `landscape-cc0-terrain-3d.json` (`25,088` tris) | **`MEDIUM` (Default)** | `10.60 ms` | `10.39 ms` | **`6.77 ms`** | **`~148 FPS`** | **`-34.8%`** | **`-36.1%`** | **PASS** |
| `landscape-cc0-terrain-3d.json` (`25,088` tris) | `HIGH` (Optional) | — | `13.87 ms` | **`6.45 ms`** | `~155 FPS` | `-53.5%` | — | Reported separately |

### Editor Interaction (`EditorLauncher`, `1280×720`, `STUDIO`, `Lighting` drawer open, `MEDIUM`, `180` frames, `GDXUNITY_EDITOR_PROFILER=1`, `0` GL/log errors)

| Scene (Entities) | Work Frame Time | FPS | 3D Scene Pass (Avg vs. V03) | Draw Calls | Vertices | Notes |
|---|---:|---:|---:|---:|---:|---|
| `action-rpg-valley-3d.json` (`12`) | **`3.62 ms`** | `66 fps` (vsync) | `1.469 ms` (avg **`2.069 ms`** vs V03 `3.301 ms`, `-37.3%`) | `51` | `223,258` | `+5` isometric shadow casters now cleanly covered by `ShadowBounds.fitCentered` |
| `landscape-cc0-terrain-3d.json` (`142`) | **`6.20 ms`** | `54 fps` | `2.256 ms` (avg **`2.161 ms`** vs V03 `2.816 ms`, `-23.3%`) | `150` | `175,122` | `0` extra draw calls/verts vs V03 |

---

## 7. Visual Evidence Inventory (18/18 Captures Directly Inspected)

All 18 PNGs live under [`../evidence/v04/`](../evidence/v04/) (all exited `0` with `0` runtime/Output Log errors, and every image was opened and visually inspected):

| # | File | Mode / Settings | Visual Inspection Result |
|---|---|---|---|
| 1 | [`v04-01-valley-clear-day.png`](../evidence/v04/v04-01-valley-clear-day.png) | Runtime `MEDIUM`, Action RPG Valley, `Clear Day` | Crisp sunlit PBR valley, analytical blue sky gradient with horizon haze, clean shadows on terrain & props |
| 2 | [`v04-02-valley-golden-hour.png`](../evidence/v04/v04-02-valley-golden-hour.png) | Runtime `MEDIUM`, Action RPG Valley, `Golden Hour` | Warm amber low-elevation sun, warm sunset horizon band & glow, long directional shadows across valley |
| 3 | [`v04-03-valley-overcast.png`](../evidence/v04/v04-03-valley-overcast.png) | Runtime `MEDIUM`, Action RPG Valley, `Overcast` | Soft cool-grey overcast sky, muted directional contrast, misty valley horizon |
| 4 | [`v04-04-valley-night.png`](../evidence/v04/v04-04-valley-night.png) | Runtime `MEDIUM`, Action RPG Valley, `Night` | Deep navy night sky, cool moonlight key, dark atmospheric horizon |
| 5 | [`v04-05-landscape-clear-day.png`](../evidence/v04/v04-05-landscape-clear-day.png) | Runtime `MEDIUM`, CC0 Landscape, `Clear Day` | Bright alpine/forest sunlit landscape with crisp shadows and clean sky blending |
| 6 | [`v04-06-landscape-golden-hour.png`](../evidence/v04/v04-06-landscape-golden-hour.png) | Runtime `MEDIUM`, CC0 Landscape, `Golden Hour` | Warm sunset lighting across mountain cliffs, trees, and houses with long shadows |
| 7 | [`v04-07-directional-shadow-detail.png`](../evidence/v04/v04-07-directional-shadow-detail.png) | Runtime `MEDIUM`, PBR Valley Terrain + Arch/Statue/NoShadowOrb | Crisp PCF-softened shadows on PBR grass terrain & self-shadowed arch with zero acne/peter-panning; `castShadows=false` blue orb casts no shadow |
| 8 | [`v04-08-point-light-example.png`](../evidence/v04/v04-08-point-light-example.png) | Runtime `MEDIUM`, Night PBR Valley Terrain + Warm/Cool Point Lights | Warm amber & cool cyan point lights illuminate both PBR normal-mapped grass terrain and stone pillars/center sphere with smooth falloff |
| 9 | [`v04-09-spotlight-example.png`](../evidence/v04/v04-09-spotlight-example.png) | Runtime `MEDIUM`, Night PBR Valley Terrain + Golden/Cyan Spotlights | Crisp soft-penumbra circular light pools on PBR grass terrain and illuminated pedestal/orb tops; zero light bleed outside outer cone |
| 10 | [`v04-10-indoor-lighting-preset.png`](../evidence/v04/v04-10-indoor-lighting-preset.png) | Runtime `MEDIUM`, Enclosed Hall, `Indoor` Preset | Balanced warm/cool ceiling point lamps + central golden accent spotlight on exhibit orb/table; no outdoor sun bleed |
| 11 | [`v04-11-terrain-pbr-lighting-shadows.png`](../evidence/v04/v04-11-terrain-pbr-lighting-shadows.png) | Editor `1280×720`, `STUDIO` collapsed (`79.0%` viewport), CC0 Landscape `Golden Hour` | Isometric PBR terrain receives crisp Golden Hour shadows & directional/IBL lighting; ground grid renders cleanly over sky |
| 12 | [`v04-12-atmospheric-fog.png`](../evidence/v04/v04-12-atmospheric-fog.png) | Runtime `MEDIUM`, CC0 Landscape + Height Fog active | Smooth distance + height-based valley fog enveloping lower basin while higher peaks stay legible |
| 13 | [`v04-13-quality-low.png`](../evidence/v04/v04-13-quality-low.png) | Runtime `LOW`, Action RPG Valley, `Clear Day` | Clean vertex-colour fallback terrain, 2-quad fast sky, capped shadow map; fast integrated GPU mode |
| 14 | [`v04-14-quality-medium.png`](../evidence/v04/v04-14-quality-medium.png) | Runtime `MEDIUM` (Default), Action RPG Valley, `Clear Day` | Top-3 PBR terrain splatting + 10-band procedural sky + PCF shadows; balanced default quality |
| 15 | [`v04-15-quality-high.png`](../evidence/v04/v04-15-quality-high.png) | Runtime `HIGH`, Action RPG Valley, `Clear Day` | Full-6 PBR terrain splatting + wide-PCF soft shadows + full procedural sky/haze |
| 16 | [`v04-16-studio-world-settings-1280x720.png`](../evidence/v04/v04-16-studio-world-settings-1280x720.png) | Editor `1280×720`, `STUDIO`, `World Settings → Lighting` (`59.4%` viewport) | Zero horizontal overflow, readable presets/time-of-day/sun/shadow/fog/quality controls |
| 17 | [`v04-17-studio-world-settings-1920x1080.png`](../evidence/v04/v04-17-studio-world-settings-1920x1080.png) | Editor `1920×1080`, `STUDIO`, `World Settings → Lighting` (`66.0%` viewport) | Clean responsive layout at Full HD, zero clipping or control overlap |
| 18 | [`v04-18-saved-reopened-custom-environment.png`](../evidence/v04/v04-18-saved-reopened-custom-environment.png) | Editor `1280×720`, Saved & Reopened Custom Scene (`CampfireSpot` selected) | Restored custom Time-of-Day `17:30`, `Speed: 0.35`, custom shadow bias/res, 3D wireframe spotlight cone gizmo, and `Spot Light` inspector visible |

---

## 8. V04 Manual Interactive Walkthrough Checklist (Human Sign-Off Required)

> **Status:** All items below are **MANUALLY NOT VERIFIED**. Automated screenshots never substitute for hands-on human verification.

- [ ] `V04-M01` — Open `World Settings → Lighting` in `STUDIO` at `1280×720` and `1920×1080`; switch across all 5 presets (`Clear Day`, `Golden Hour`, `Overcast`, `Night`, `Indoor`), tweak sun/fog/exposure, click **Reset to Preset**, and verify `Ctrl+Z` / `Ctrl+Y` undo/redo.
- [ ] `V04-M02` — Enable **Time of Day**, scrub hours (`0:00` → `24:00`) without pressing Play, then toggle **Play / Pause** and adjust speed; verify smooth sun arc, sky/fog interpolation, and live viewport update.
- [ ] `V04-M03` — Add a **Point Light** and a **Spot Light**, select each in the 3D viewport, verify 3D range/cone wireframe gizmos, move/rotate them with transform gizmos, and edit color, intensity, range, attenuation, and inner/outer cone angles in `Properties`.
- [ ] `V04-M04` — Inspect directional shadows on terrain and meshes while adjusting shadow distance, depth bias, normal bias, shadow resolution, soft shadows toggle, and per-mesh `Cast Shadows` / `Recv Shadows` checkboxes.
- [ ] `V04-M05` — Toggle **Distance Fog** and **Height Fog** (base height and falloff) on `landscape-cc0-terrain-3d.json`, confirming smooth blending across both terrain and meshes.
- [ ] `V04-M06` — Switch `Render Quality` between `LOW`, `MEDIUM`, and `HIGH` live and verify visual scaling and smooth interactive frame pacing.
- [ ] `V04-M07` — Save a customized V04 scene, close and reopen the editor, verify all lighting/preset/time-of-day/shadow/local-light values persist identically, then press `Play` and `Stop` to verify Play-mode isolation and Jolt physics stability.

---

## 9. V04 Acceptance Gate Matrix (`V04-G01`–`V04-G10`)

| Gate | Requirement | Status | Evidence |
|---|---|---|---|
| `V04-G01` | Unified directional, point, spotlight, ambient, and IBL lighting affecting terrain and meshes consistently | **PASS** | `SceneRenderer3D`, `EnvironmentPbrShader`, `TerrainPbrShader`, `V04LightingAndEnvironmentTest`, `v04-07`/`08`/`09`/`11` |
| `V04-G02` | Configurable directional shadows (resolution, distance, bias, normal bias, PCF, caster/receiver, isometric stability) + CSM/SSAO evaluation | **PASS** | `ShadowBounds.fitCentered`, `EnvironmentShaderPatch`, `v04-07`/`11`, §3 CSM & SSAO rationale |
| `V04-G03` | Procedural sky, horizon blending, sun disc/halo, distance & height fog, exposure/tone mapping, `LOW` fallback, zero unapproved assets | **PASS** | `AtmosphereRenderer`, `EnvironmentShaderPatch`, `v04-01`..`06`/`12`/`13`, `assets.txt` SHA-256 unchanged |
| `V04-G04` | 5 editable presets (`Clear Day`, `Golden Hour`, `Overcast`, `Night`, `Indoor`) + Reset + Save/Reopen | **PASS** | `LightingPreset`, `EnvironmentPresets`, `V04EnvironmentPresetUndoTest`, `v04-01`..`04`/`10`/`18` |
| `V04-G05` | Time-of-day controls with live editor preview, automatic progression, speed, pause/resume | **PASS** | `TimeOfDayCycle`, `SceneRenderer3D`, `EnvironmentLightingPanel`, `v04-18` |
| `V04-G06` | `STUDIO` editor integration (`World Settings → Lighting`, Inspector, 3D light gizmos, undo/redo, `1280×720` & `1920×1080` zero overflow, `WORLD` preserved) | **PASS** | `EnvironmentLightingPanel`, `LightGizmoRenderer`, `StudioV04LightingUiTest`, `v04-16`/`17`/`18` |
| `V04-G07` | Backward-compatible serialization, unknown-field preservation, Java↔BabylonJS interop | **PASS** | `SpotLightComponentSerializer`, `SceneBuilder.ts`, `v04LightingInterop.test.ts` (`569/569`), `GameComponentSerializersTest` (`45`) |
| `V04-G08` | Hardware-aware `LOW`/`MEDIUM`/`HIGH` quality tiers, `MEDIUM` default within `<= 25%` budget on Intel Iris Xe | **PASS** | Valley `6.62 ms` (`-30.4%`), Landscape `6.77 ms` (`-34.8%`), Editor `3D scene` `-23.3%` to `-37.3%` |
| `V04-G09` | Live GPU verification (0 GLSL/runtime/log errors, all 18 captures inspected, 24 Java modules & BabylonJS green) | **PASS** | `2,710` Java pass / `0` fail / `1` skip; `569/569` BabylonJS; `0` TS errors; 18/18 PNGs inspected |
| `V04-G10` | Human interactive walkthrough (`V04-M01`–`V04-M07`) | **MANUALLY NOT VERIFIED** | Pending hands-on human testing alongside `V01-M*`, `V02-M*`, `V03-M*` |

---

## 10. Known Limitations, V05 Entry Scope & Git Safety

- **Known Limitations:**
  - Local point/spot lights do not cast shadows in `V04` (only directional shadows are active, matching `gdx-gltf` and integrated GPU budgets).
  - Cascaded Shadow Maps (CSM) and SSAO are deferred based on Intel Iris Xe profiling (`V04-002` / `RND-001`).
  - Procedural sky is analytical (gradient + haze + sun disc/halo), not physically based Rayleigh/Mie scattering; weather simulation (clouds/rain) is deferred.
  - Web visual parity (`engine-babylon` procedural sky, height fog, IBL matching) is deferred to `V08`; `V04` guarantees lossless data and BabylonJS `SpotLightComponent`/shadow/tone-mapping interop.
  - Human walkthroughs `V01-M01`..`M07`, `V02-M01`..`M06`, `V03-M01`..`M06`, and `V04-M01`..`M07` remain **MANUALLY NOT VERIFIED**.
- **Proposed `V05` Scope (Do NOT Start Without Owner Authorization):**
  - **V05 — Water, Shoreline & Waterfalls (`TD-113`):** Upgrade editable water surfaces (`WaterBodyComponent` / terrain water) with depth-tinted shoreline blending, animated normal/surface ripples, and subtle shore foam within Intel Iris Xe budget, plus an editable bounded waterfall visual asset/effect, explicitly documented as visual-only (no fluid solver), with backward-compatible serialization and graceful BabylonJS degradation.
- **Git Safety Statement:** Starting and ending Git HEAD is `460ada3`. No `git add`, `git commit`, `git push`, `git reset`, `git rebase`, `git clean`, `git stash`, or branch switch was performed.
