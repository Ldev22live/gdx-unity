# V08 — Babylon Web Visual Adaptation & Round Trip

- **Date:** 2026-12-06
- **Branch:** `phase-12-3d-foundation`
- **Starting HEAD:** `460ada3` · **Ending HEAD:** `460ada3` (no commit made)
- **Status:** **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** (ready for owner acceptance)
- **Roadmap:** [`milestone-roadmap.md#v08`](../milestone-roadmap.md#v08) · Binding decisions: `TD-106`, `TD-110`, `TD-111`, `TD-112`, `TD-113`
- **Authorization:** owner message "proceed with the next milestone yes" (2026-12-06, repeated). The owner did not say whether `V07-002` should come first; V08 went ahead without it, and `V07` acceptance is still the owner's to give.

## 1. What was delivered

### 1.1 Studio shell on the web (TD-112)

`editor.html` now opens in the **Studio** layout, the desktop's default composition. `?layout=world` and `?layout=classic` still open the A13 World layout and the Classic layout, unchanged; that is the TD-112 fallback, kept until V09.

| Part | Where |
|---|---|
| Header: logo, `urGameForge / <world>`, unsaved dot, Create, Undo, Redo, Save, round Play/Stop, Project and Settings menus | `src/editor/studioLayout.ts` |
| Tab row: Terrain, Objects, Buildings, Characters, Assets, Layers, Scripts, AI Assistant (disabled: A18/A19); Grid, Snap, Fit, camera (Isometric, Top, Perspective) | `studioLayout.ts`, `studioShell.ts` |
| Rail: Select Q, Paint P, Sculpt U, Move W, Rotate E, Scale R, Erase (refuses terrain entities) | `studioShell.ts` `RAIL_TOOLS`, `EditorApp.eraseEntity` |
| Properties (280 px): the tab's controls (terrain tool, size, strength, **falloff**, material swatches, Save Terrain, New Ground; object tiles with an owner), Details, World Settings (General, Lighting, Water, Players, Rules) | `studioLayout.ts` |
| Drawers: Assets (search + tiles), Layers (outline), Console (status history) | `studioLayout.ts` |
| Status bar: drawer toggles, Properties auto/off, status line, Ready/Playing, map size (`64 × 64`), Saved/Unsaved | `studioLayout.ts` |
| Responsive: below 1100 px Properties floats over the map; × hides it and the status bar brings it back | `studio.css`, `studioShell.studioViewportShare` |
| Visible rebrand: page titles, picker texts read urGameForge; code identifiers unchanged (TD-112) | `editor.html`, `index.html`, `music/studio.ts` |

### 1.2 Isometric camera ergonomics (V02 on the web)

| Behaviour | Where |
|---|---|
| Isometric view equal to the desktop's `ViewKind.ISOMETRIC` (looks along (−1, −1, −1), up (−1, 2, −1)); Top; Perspective | `studioCamera.ts` `STUDIO_VIEWS`, test `shouldLookFromPlusXPlusYPlusZInTheIsometricViewLikeTheDesktop` |
| Wheel zoom that keeps the point under the pointer still (orthographic) or moves towards it (perspective) | `zoomOrthoAtPointer`, `zoomPerspectiveAtPoint` |
| Fit (Home) and Fit Selection (F) keeping the camera angle | `fitBounds`, `EditorApp.fitWorld/fitSelection` |
| Ground grid on a 1-2-5 step, about 12 lines across the world; drawn only in orthographic views | `gridStep`, `gridDrawn` |
| Snap with the desktop's `TransformSnapSettings` defaults (10 units, 15°, 0.1) on the gizmos | `SNAP_*`, `EditorApp.applyTool` |
| Screen axes correct in right-handed scenes (the editor's) and left-handed ones, checked against Babylon's own camera | `screenAxes`, test `shouldMatchBabylonsOwnCameraAxesForEveryStudioViewInRightAndLeftHandedScenes` |
| Terrain brush falloff with the desktop's V03 `TerrainStroke.weight` curve | `terrainStroke.ts` `weight`, `DEFAULT_FALLOFF` |

### 1.3 TD-113 appearance within WebGL

| Feature | Web implementation | Where |
|---|---|---|
| Terrain | Per-point six-layer splat weights from the desktop's `TerrainSplatMath` rules (Auto → grass / slope rock / elevation snow; painted layers keep their layer except rock on steep ground), passed as two vertex buffers; a `MaterialPluginBase` on the standard material blends the layers per pixel with procedural world-space detail (fbm, faded by pixel footprint), a small bump, triplanar rock with strata. The light still comes from Babylon's lights, shadows and fog. WebGPU falls back to the vertex colours. | `terrain.ts` (`accumulateSplat`, `normalizeSplat`, `TerrainGeometry.splat`), `runtime/environmentLook.ts` (`TerrainSplatPlugin`), `TerrainLoader.ts` |
| Atmosphere | Zenith-to-horizon sky gradient (background layer) and linear distance fog, the fog only in perspective views. Weather, height fog and time of day are not drawn and are named in the status line (`AtmosphereComponent height fog`, …). `AtmosphereComponent` is no longer reported as wholly unsupported. | `environmentLook.ts` (`atmosphereLook`, `applyAtmosphere`), `SceneBuilder.ts` |
| Water | Water surfaces now have 64 × 64 cells. Once the terrain under a water body loads, each vertex is coloured by its depth: shallow colour turning deep over `depthTransitionDistance`, a foam band at the waterline (`foamIntensity`), a soft edge, hidden where the ground is above the water. | `environmentLook.ts` (`shorelineColor`), `TerrainLoader.tintWaterOverTerrain`, `SceneBuilder.WATER_SUBDIVISIONS` |
| Assets | Unchanged from V06/V07: the licensed glTF models load as before. | — |

### 1.4 Bidirectional desktop ↔ web valley round trip

The new fixture chain is under `fixtures/contract-v1/interop/`:

1. **v1-valley-web** (web, `test/v08ValleyRoundTrip.test.ts`): the web opens the desktop-authored Reference Valley, raises a meadow with a 50 % falloff brush, paints sand on it, moves the lake to x = 700 and saves. The web's own semantic diff shows only the lake move.
2. **v2-valley-desktop** (desktop, `editor-desktop/.../ValleyRoundTripInteropTest.java`): the desktop reads the web's save with the game serializers and `TerrainIO`. It finds 75 entities, the lake at x = 700, the meadow higher than the original with more sand weight, and the atmosphere intact. It then lengthens the fog to 30000 and saves.
3. **v3** (web): reopens the desktop's save. Nothing the web saved is missing. Two fields changed: the fog edit, and the lake's flow direction, which the desktop stores at unit length (same direction). The added fields are exactly 14 named defaults the hand-written sample leaves out. The terrain heights and paint layers are byte-identical, and the scene builds with fog end 30000.

Each step must match its committed folder (`UPDATE_INTEROP=1` / `GDXUNITY_UPDATE_INTEROP=1` rewrite them).

**Not covered by this round trip:** rules, ownership, materials and Play profile are carried through unchanged (nothing missing) but not *edited* on either side. The existing A15 journey (`JourneyInteropTest`, `journey.test.ts`) edits rules and ownership on its own fixture project. `WEB-002`, refreshing A15 on the valley itself, stays open.

## 2. Acceptance criteria

| Criterion (roadmap V08) | Result | Evidence |
|---|---|---|
| Web editor matches the TD-112 visual hierarchy | **Met (automated)** | `v08StudioShell.test.ts`, `v08Studio.spec.ts`, `evidence/v08/v08-01`, `v08-05` |
| Isometric camera ergonomics | **Met (automated)** | camera tests in `v08StudioShell.test.ts`; wheel/Fit/Home/Grid/Snap in real Chromium |
| TD-113 terrain/material/water/asset appearance within WebGL | **Partly met** | splat, sky/fog, shoreline (`v08EnvironmentLook.test.ts`, captures `v08-01`, `v08-02`); gaps in §4 |
| Responsive inspector and drawers | **Met (automated)** | Properties collapse and float at 1024 × 640; three columns at 1920 × 1080 (`v08-04`, `v08-05`) |
| Keyboard and pointer controls | **Met (automated)** | Q/W/E/R/P, G, X, Home, Ctrl+Z, wheel, real canvas drag stroke in `v08Studio.spec.ts` |
| Desktop-only features preserved losslessly or save refused (TD-106) | **Met** | contract tests unchanged and passing; round-trip v3 shows nothing missing; partial atmosphere reported by name |
| Real Chromium Playwright canvas tests | **Met** | `v08Studio.spec.ts` (2), existing specs moved to `?layout=world` |
| Bidirectional desktop ↔ web valley round trip | **Met for terrain, transforms, atmosphere** | §1.4; rules/ownership/materials/profile carried, not edited |
| Visual parity gaps reported honestly | **Met** | §4, [`known-issues.md`](../known-issues.md), [`backend-support-matrix.md`](../specifications/backend-support-matrix.md) |
| Human visual check on a real GPU | **Manually Not Verified (Headless Environment)** | `V08-M01`..`M06` in [`todo-list.md`](../todo-list.md) |

## 3. Commands, exit codes and test counts

See §3.1 (filled in from the final runs).

### 3.1 Results

- **Java (24 modules, 444 suites, post-V08 + `V07-002`, 2026-12-06):** **2,749 tests** — **2,748 passed**, **0 failures**, **0 errors**, **1 expected Windows skip** (`./gradlew test --continue`, exit 0). Per module: `editor-core` 688 (1 skip), `editor-desktop` 248, `engine-desktop` 175, `engine-render` 234, `engine-scene` 278, `engine-audio` 233, others unchanged. **Vitest:** 600/600 (57 files), `tsc --noEmit` 0 errors. **Playwright:** 6/6 (V08 run; not rerun after `V07-002`, which changed no web code).
- An intermediate full Java run (before `V07-002`) had 3 failures: `AssetSupportMatrixTest` and `SampleInventoryTest` (generated tables stale after the V08 doc and test changes; refreshed with `GDXUNITY_UPDATE_AUDIT=1`) and `ContractRoundTripTest` (a desktop load/save added default fields to the V07 valley sample; fixed in the generator under `V07-002`). The final run above has none.

## 4. Visual parity gaps (web after V08)

- **Terrain layers are procedural**, not the desktop's tiled textures. Grass, sand, snow, gravel, rock and dirt are approximated with value-noise detail. No texture atlas is downloaded, there is no normal map, and the desktop's `LOW`/`MEDIUM`/`HIGH` quality tiers don't apply. WebGPU draws the vertex colours.
- **Atmosphere:** gradient sky only, with no sun disc, halo or analytical bands. No weather, height fog or time of day (all reported). Distance fog is shown in perspective views only.
- **Water:** depth tint, foam and a soft edge only. No ripple normals, Fresnel or IBL reflection, caustics or flow animation of the surface pattern; the V05 bob and pulse remain.
- **Waterfalls:** still the V05 translucent ribbon and splash disc. No curtain shader, particles or mist.
- **Lighting:** Babylon's standard material, not the desktop's PBR. Colours are close, not identical.
- **Grid:** drawn at y = 0, so it shows under raised terrain in orthographic views (the desktop draws its grid the same way).
- **Performance under software WebGL:** see §5.

## 5. Known limitations and findings

1. **SwiftShader frame cost.** Headless Chromium renders at 0.43 fps in Studio and 1.2 fps in World with the valley's glTF models. With only the models hidden it reaches 18.5 fps; the splat shader, shadows and sky made no measurable difference. `v08Studio.spec.ts` checks and captures the look with the models, then hides them for its input steps (documented in the spec). The difference between Studio and World under SwiftShader was not investigated. Real-GPU frame rates are for V09.
2. **Undo back to the saved state still shows "Unsaved"** (pre-existing `EditorModel` revision design). The spec checks Undo/Redo state instead.
3. **The desktop normalizes non-unit flow directions** on save (found by the round trip). It's harmless, but `DESKTOP_NORMALIZATIONS` doesn't list it.
4. **Fit varies by about 1 %** between presses because the water and waterfall meshes animate. The spec allows 3 %.
5. **`v07ReferenceValley.spec.ts` rewrites `evidence/v07/v07-08-babylonjs-reference-valley.png`** on every run. Since V08 that capture shows the new sky and terrain, so the V07 evidence image now reflects the V08 look.
6. The visible rebrand left code identifiers, codegen and golden files on the old names deliberately (TD-112: visible-only).

## 6. Diff review

V08 changed or added these files only:

- `engine-babylon/src/editor/`:
  - added `studioShell.ts`, `studioCamera.ts`, `studioLayout.ts`, `studio.css`, `palettes.ts`
  - changed `EditorApp.ts`, `worldLayout.ts`, `worldShell.ts`, `terrainEditing.ts`, `music/studio.ts`
- `engine-babylon/src/editor-main.ts`, `editor.html`, `index.html`, `README.md`
- `engine-babylon/src/runtime/`: added `environmentLook.ts`; changed `SceneBuilder.ts`, `TerrainLoader.ts`
- `engine-babylon/src/terrain/terrain.ts`, `terrainStroke.ts`
- `engine-babylon/test/`:
  - added `v08StudioShell.test.ts`, `v08EnvironmentLook.test.ts`, `v08ValleyRoundTrip.test.ts`
  - changed `worldShell.test.ts`, `contract.test.ts`, `sceneBuilder.test.ts`, `v04LightingInterop.test.ts`, `v07ReferenceValleyInterop.test.ts`
- `engine-babylon/e2e/`:
  - added `v08Studio.spec.ts`
  - changed `v05Water.spec.ts`, `v06Assets.spec.ts`, `v07ReferenceValley.spec.ts`, `worldJourney.spec.ts` (now `?layout=world`)
- `editor-desktop/src/test/java/.../ValleyRoundTripInteropTest.java` (new)
- `fixtures/contract-v1/interop/v1-valley-web/`, `v2-valley-desktop/` (new)
- `docs/consolidated-urgameforge/`: this report, `evidence/v08/`, the status documents, `specifications/backend-support-matrix.md`

The owner's earlier uncommitted changes (listed in [`agent-handover.md`](../agent-handover.md) §2) were not touched.

## 7. Manual checks for the owner (Manually Not Verified)

- `V08-M01`: open `editor.html?scene=reference-valley-64-3d.json` on a real GPU. Compare the isometric view with the desktop's Studio view: orientation, grid, terrain layers, lake shoreline, sky.
- `V08-M02`: wheel-zoom on a feature (it must stay under the pointer); right-drag pan; Home; switch to Top and Perspective.
- `V08-M03`: Sculpt and Paint with different falloff values, then Save Terrain; reopen on the desktop.
- `V08-M04`: resize the window from 1920 down to 1024. Properties must float below 1100 px; × and the status bar must hide and restore it.
- `V08-M05`: Play/Stop from the round button; the World Settings Players and Rules tabs.
- `V08-M06`: record the frame rate on owner hardware at 1280 × 720 (feeds V09).

## 8. Git

No `git add`, commit, push, reset, stash, branch switch or other destructive Git operation was performed. HEAD stayed `460ada3`.
