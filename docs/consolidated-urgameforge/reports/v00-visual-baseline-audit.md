# V00: Visual Transformation Reference Audit, Command Map, Render Baseline & UX TD

- **Date:** 2026-11-30
- **Milestone:** `V00` of [milestone-roadmap.md](../milestone-roadmap.md) (Revision 27 November 2026, §8–§9)
- **Branch:** `phase-12-3d-foundation`
- **Starting & ending `git rev-parse --short HEAD`:** `dd39218` (no commit, push, or destructive Git operation performed)
- **Status:** **Audit & baseline delivered; awaiting owner approval of `TD-112` (and `TD-113` for V03–V05) before `V01` source edits begin.** No engine, editor, or web source files were modified in V00.
- **Honesty notice:** All screenshots below were captured automatically by the running applications (`EditorLauncher --smoke-test`, `DesktopLauncher --smoke-test`, and Playwright Chromium WebGL) and visually inspected by the agent. They are **not** human acceptance (`AGENTS.md` §8–§9).

---

## 1. Reference Protection & Hash Verification

The owner's supplied 2026-11-27 reference images were copied from `docs/urGameForge-roadmap-and-references/docs/consolidated-urgameforge/evidence/ui/` into `docs/consolidated-urgameforge/evidence/ui/` and verified via SHA-256:

| Reference | Repository Path | Dimensions | Expected SHA-256 | Verified SHA-256 | Match |
|---|---|---|---|---|---|
| Current desktop evidence | [`docs/consolidated-urgameforge/evidence/ui/urGameForge-current-2026-11-27.png`](../evidence/ui/urGameForge-current-2026-11-27.png) | 1920 × 1030 px | `ed893d229e718c5d7ad8cd6090ebf9d8e1647dde96931e8ae001c4dd82639fb8` | `ed893d229e718c5d7ad8cd6090ebf9d8e1647dde96931e8ae001c4dd82639fb8` | **EXACT** |
| Authoritative visual target | [`docs/consolidated-urgameforge/evidence/ui/urGameForge-target-2026-11-27.png`](../evidence/ui/urGameForge-target-2026-11-27.png) | 1281 × 717 px | `1784a9c497b07eea02e2a5d7896f3bdce9aebb0a037e5589348265c49cbfdf88` | `1784a9c497b07eea02e2a5d7896f3bdce9aebb0a037e5589348265c49cbfdf88` | **EXACT** |

Historical references (`docs/Screenshot 2026-11-25 113907.png` and `docs/ForgeRoom Isometric World Editor.png`) remain intact in `docs/` for traceability.

---

## 2. Live Desktop & Web Baseline Captures (2026-11-30)

### Captured Screenshots

| Capture | Client & Config | Resolution | Measured Viewport Share | Errors | Artifact |
|---|---|---|---:|---:|---|
| D0 | Desktop `WORLD` (existing user profile, Profiler open) | 1280 × 720 | 60.6% (`1280×436`) | 0 | [desktop-world-profiler-1280x720.png](../evidence/v00/desktop-world-profiler-1280x720.png) |
| D1 | Desktop `WORLD` (clean first-run profile, drawers closed) | 1280 × 720 | **84.7%** (`1280×610`) | 0 | [desktop-world-1280x720.png](../evidence/v00/desktop-world-1280x720.png) |
| D2 | Desktop `WORLD` (clean first-run profile, drawers closed) | 1920 × 1080 (`1055` usable) | **89.6%** (`1920×945`) | 0 | [desktop-world-1920x1080.png](../evidence/v00/desktop-world-1920x1080.png) |
| D3 | Desktop `CLASSIC` (`landscape-cc0-terrain-3d`, `Terrain:Paint`, Profiler open) | 1280 × 720 | 45.3% (`895×466`) | 0 | [desktop-classic-landscape-1280x720.png](../evidence/v00/desktop-classic-landscape-1280x720.png) |
| D3b | Desktop `CLASSIC` (`landscape-cc0-terrain-3d`, `Terrain:Paint`, drawers closed) | 1280 × 720 | **57.7%** (`895×594`, inspector expanded; ~79.1% collapsed) | 0 | [desktop-classic-clean-1280x720.png](../evidence/v00/desktop-classic-clean-1280x720.png) |
| D4 | Desktop `CLASSIC` (`action-rpg-valley-3d`, `Terrain:Paint`, Profiler open) | 1920 × 1080 (`1055` usable) | 45.2% (`1375×666`) | 0 | [desktop-classic-valley-1920x1080.png](../evidence/v00/desktop-classic-valley-1920x1080.png) |
| R1 | Desktop Game Runtime (`action-rpg-valley-3d`) | 1280 × 720 | 100% | 0 | [runtime-valley-3d.png](../evidence/v00/runtime-valley-3d.png) |
| R2 | Desktop Game Runtime (`landscape-cc0-terrain-3d`) | 1280 × 720 | 100% | 0 | [runtime-landscape-cc0.png](../evidence/v00/runtime-landscape-cc0.png) |
| W1 | Web `engine-babylon` (`WORLD`, default empty scene) | 1280 × 720 | **80.9%** (`1280×582`) | 0 | [web-world-1280x720.png](../evidence/v00/web-world-1280x720.png) |
| W2 | Web `engine-babylon` (`WORLD`, default empty scene) | 1920 × 1080 | **87.2%** (`1920×942`) | 0 | [web-world-1920x1080.png](../evidence/v00/web-world-1920x1080.png) |
| W3 | Web `engine-babylon` (`landscape-cc0-terrain-3d`, Terrain open) | 1280 × 720 | 66.3% (`1280×477`) | 0 | [web-valley-1280x720.png](../evidence/v00/web-valley-1280x720.png) |
| W4 | Web `engine-babylon` (`action-rpg-valley-3d`, Terrain open) | 1920 × 1080 | 77.5% (`1920×837`) | 0 | [web-valley-1920x1080.png](../evidence/v00/web-valley-1920x1080.png) |

### Visual & Functional Gap Comparison Against `urGameForge-target-2026-11-27.png`

| UI / Visual Area | Authoritative Target (2026-11-27) | Desktop `WORLD` (TD-107 default) | Desktop `CLASSIC` (UI M3b) | Web (`engine-babylon`) | Gap & Target Gate |
|---|---|---|---|---|---|
| **Branding & Header** | Logo + `urGameForge / <Project Name>`, right: `Save`, green circular `Play`, `Settings` | `ForgeRoom / Untitled`, `New`, `Open`, `Create`, Save/Undo/Redo icons, `Project`, `Settings` | `ForgeRoom / Untitled`, `Create`, Save/Undo/Redo, `Compile Scripts`, Play/Pause/Stop/`Stopped`, `Project`, `Settings` | `Forgeroom Web Editor`, New/Open/Samples/Save/Undo/Redo/Add/Frame/Panels | Brand to `urGameForge`; declutter header (`Compile Scripts`, `Stopped`, duplicate controls out); keep `New`/`Open`/`Undo`/`Redo` discoverable (`V01`, `V08`) |
| **Top Workspace Tabs** | Rounded icon tabs: `Terrain`, `Objects`, `Buildings`, `Characters`, `Assets`, `Layers`, `Scripts`, `AI Assistant` + `Isometric ⌄` right | Absent (uses bottom category bar) | **Present** (`EditorDrawers.tabs()` + `WorldStripBar`), active blue fill, `Isometric` dropdown (missing `⌄` chevron) | Absent (uses bottom category bar) | Reuse `CLASSIC` tab bar; add chevron; disable `AI Assistant` honestly until A18/A19; ensure `Assets`/`Layers` share state with bottom links (`V01`, `V08`) |
| **Left Tool Rail** | Compact **7-icon** contextual rail: Select, Paint/Brush, Sculpt/Mountain, Move, Rotate, Scale, Erase | Absent | **11 icons** (Select, Move, Rotate, Scale, Frame, Sculpt, Level + Grid, Physics, Reset, 2D/3D) | Absent | Refine rail to the 7 focused authoring tools; move view toggles to camera/Settings menu (`V01`, `V02`) |
| **Right `Properties` Inspector** | `Properties` header, compact `Terrain Tool ⌄` dropdown, `Brush Size` slider + value, `Strength` slider + %, **2×4 textured Material swatch grid**, collapsible `World Settings ⌄` card | Hidden by default (selection card overlay only) | **Present** (`PropertiesPanel` + `LevelPalette`), **BUG at 1280×720:** horizontal overflow clips `Tool`/`Ground` rows and pushes `Material` swatches completely off-screen; swatches are flat untextured colour squares; missing `Players`/`Rules` access | Hidden by default (Details toggle) | Replace horizontal text-button tool row with compact tool dropdown; render 2×4 textured swatch grid directly below label (zero horizontal scroll); host `World Settings` with Genre/Mode, Customize, Map, Players & Rules (`V01`, `V02`) |
| **Bottom Drawer & Status Bar** | Left: `Assets \| Layers \| Console`; Right: `64 × 64 · Saved ✓` | Bottom category bar + footer (`Genre`, `Mode`, `Customize`, `Play`) | `Assets \| Layers \| Scripts \| Properties: auto` + status line + `129 × 129 · Saved` | Bottom category bar + footer + status line | Rename `Scripts` status link to `Console`; add saved checkmark badge; keep `Assets`/`Layers`/`Console` synchronized with top tabs (`V01`) |
| **Viewport Overlays & Startup Bug** | Clean dominant isometric valley; no overlapping pane labels | **BUG:** `X axis \| - Max x` pane header overlapped underneath bottom-left minimap; existing user `viewport_layout.json` opens in `X axis` side view | Clean `Isometric < > \| - Max x` chip, **BUG:** green physics collider wireframes shown by default on `landscape-cc0-terrain-3d` | Clean overlays, but terrain floats small in solid blue void sky | Default isometric framing without physics wireframes; fix minimap/pane-header overlap in fallback `WORLD` layout (`V01`, `V02`) |
| **Terrain Visuals** | Textured tiled grass, dirt paths, rock cliffs, sand, snow with smooth slope transitions | Untextured vertex colours only | Untextured vertex colours only; jagged per-vertex paint edge around lake | Untextured vertex colours only | Add UV/triplanar PBR texture splatting & normal/roughness maps (`V03`) |
| **Sky, Lighting & Atmosphere** | Warm sunlit daylight, soft shadows, aerial perspective | Default grey/navy background; harsh shadows | `landscape-cc0-terrain-3d` has no `AtmosphereComponent` (black sky behind white peaks) | `AtmosphereComponent` unsupported (solid flat blue sky) | Sunlit directional + IBL sky lighting, soft shadow tuning, distance fog, tone mapping, measurable presets (`V04`) |
| **Water & Waterfalls** | Rich blue lake with turquoise shoreline depth fade, reflections, lily pads/rocks, animated waterfall | Flat pale-teal quad / untextured sine wave | Flat pale-teal untextured disc | Flat translucent untextured plane; `WaterBodyComponent` unsupported | Depth-tinted shoreline water shader + editable waterfall asset/effect (`V05`) |
| **Vegetation, Buildings & Default Valley** | Cohesive conifers/deciduous trees, mossy rocks, medieval timber cottages, well, banner, island, paths | Grey slab + red sphere/blue box (`Editor Sample Scene`) | Pastel-teal low-poly Kenney cones; 150 separate draw calls; red box player | Same low-poly assets, floating tiny in viewport | Cohesive licensed CC0/CC-BY assets, instancing/LOD if needed, editable 64×64 valley sample in first-run gallery (`V06`, `V07`) |

---

## 3. UI Widget, Command Routing & Input Focus Audit

### Desktop UI Composition (`editor-desktop`)
- **Shell host:** `EditorApplication.java` (2,997 lines) manages `uiStage` (`ScreenViewport`), `EditorSkinFactory` (Inter Regular/SemiBold via FreeType, rounded 9-patch `card-bg` & `drawer-*` styles, 15 procedural icons), `PanelLayout` (`TD-085`), `WorldShell.Style` (`WORLD` default vs `CLASSIC` UI M3b), and `TabbedPanel` (`centerTabs`: World, Scene, Animations, Visual Scripting, Music, Sprites, Tiles).
- **Existing reusable widgets for V01:** `PropertiesPanel`, `LevelPalette`, `WorldStripBar`, `EditorStatusBar`, `HierarchyPanel` (Layers), `InspectorPanel`, `AssetBrowserPanel` + `PackImportPanel` + `ProviderLibraryPanel` (Poly Haven / ambientCG), `OutputLogPanel` + `ProfilerPanel` (Console), `PlayersPanel` (A04), `RulesPanel` (A05), `CustomizeMenu` / `CustomizeGateway`, `GameGenreSelector`, `GameModeSelector`, `ProfileFixButtons`, `AssistantPanel`, `ModelingNoticePanel`, `TemplateGalleryScreen`.
- **Command Registry & Guard:** `ActionInventoryTest` pins all **78 registered action IDs** across `DefaultEditorActions`, `SculptActions`, `LevelActions`, `PanelLayout`, and 10 `EditorApplication`-owned actions (`file.*`: 16, `edit.*`/`prefab.*`: 12, `create.*`: 10, `tools.*`: 25, `view.*`/`window.*`/`help.*`: 15). Only `tools.sculpt-enter` and `tools.sculpt-exit` are intentionally unreachable (superseded by `tools.sculpt-toggle`).
  - **Plus non-action controls:** 8 drawer tabs (`EditorDrawers.ALL`), 4+2 World categories (`Map`, `Terrain`/`Tiles`, `Objects`, `Buildings`, `Characters`, `Players`, `Rules`), 7 workspaces (`CustomizeGateway`), Play/Pause/Stop, and 14 `AgentTool` classes in `editor-core/.../agent/`.
- **Input Focus Routing:**
  - `EditorKeyboardDispatcher` checks `FocusPredicate.isTextEntryFocused()` before firing workspace or global shortcuts so text fields (`TextField` search/rename/rule inputs) never lose keys to `Q/W/E/R/F/Delete/Ctrl+C/V`.
  - `SceneViewportWidget` routes pointer hover, clicks, drags, and scroll through `ModeSwitchingViewportInteraction` → `LevelViewportInteraction` / `TerrainViewportInteraction` / `SculptViewportInteraction` / `SceneViewportInteraction3D` (gizmo hit-test before entity pick, `TD-016`).
  - Viewport overlays use `Touchable.childrenOnly` so empty overlay regions pass pointer events cleanly to the 3D canvas.
  - **Known focus gap (A02/V01):** No automated test currently verifies drawer/inspector input isolation against viewport hover/drag leakage or Tab focus cycling across the right inspector. `V01` must add headless/widget tests for input isolation and focus routing.

### Complete Command Preservation Map for V01 (`TD-112` Target)

| Current Capability / Action Group | Current Route (`WORLD` / `CLASSIC`) | Proposed `urGameForge` V01 Home |
|---|---|---|
| `file.save-scene` (`Ctrl+S`) | Header Save icon / Project menu | Header **Save** icon + Project menu + `Ctrl+S` |
| `file.new-game`, `file.new-scene*`, `file.open-scene`, `file.open-sample`, `file.use-sample-as-template`, `file.save-scene-as`, `file.import-asset`, `file.export-game`, `file.exit` | Header New/Open + Project dropdown | Header **Project / File menu** (clickable `urGameForge / <Project>` or compact `Project ▾` menu beside logo) + `Ctrl+N`/`Ctrl+O`/`Ctrl+Shift+S` |
| `edit.undo`, `edit.redo` (`Ctrl+Z`/`Ctrl+Y`/`Ctrl+Shift+Z`) | Header icons + shortcuts | Header compact Undo/Redo icons (or Settings/Edit menu) + shortcuts |
| `edit.copy`, `edit.paste`, `edit.duplicate`, `edit.delete`, `edit.rename`, `prefab.*` | Shortcuts, SelectionCard, Outliner context menu | Shortcuts + Layers (Outliner) context menu + Inspector selection header actions |
| `create.*` (Box, Sphere, Plane, Empty, Lights, Tone Mapping, Sculpt) | Header Create dropdown | `Objects` workspace ("Primitives & Lights" group) + `Layers` `+` menu + `Settings → Create` fallback |
| `tools.select` (`Q`), `tools.move` (`W`), `tools.rotate` (`E`), `tools.scale` (`R`) | Left rail / SelectionCard / shortcuts | **Left 7-icon tool rail** (Select, Move, Rotate, Scale) + shortcuts |
| Terrain Paint / Sculpt / Erase (`LevelSession.Tool`) | Terrain palette / Level toggle | **Left 7-icon tool rail** (Paint/Brush, Sculpt/Mountain, Erase) + `Terrain` top tab + right `Properties` `Terrain Tool ⌄` dropdown |
| `tools.level-import-heightmap`, `tools.level-export-heightmap` | Terrain palette | `Terrain` inspector → Advanced / Heightmap section |
| `tools.sculpt-toggle` (`F4`), `tools.sculpt-*`, `file.save-sculpts`, `file.export-sculpt-model` | Rail / Customize > 3D Modeling | **Customize → 3D Modeling** (selection-aware) + `F4` |
| `view.focus-selection` (`F`), `view.reset`, `view.toggle-2d-3d`, `window.toggle-grid`, `window.toggle-physics-debug` | Left rail (bottom 4) / Settings → Tools | Camera dropdown (`Isometric ⌄` menu: Isometric, Perspective, Top, 2D/3D, Reset View, Frame `F`, Grid, Physics Debug) + Settings |
| `view.toggle-shadows`, `view.lighting-quality.*`, `window.toggle-theme`, `help.about`, `layout.toggle-classic`, `scripts.compile` | Header Settings dropdown | Header **Settings ⚙** dropdown (Graphics, Appearance, Panels, Layout Fallback `urGameForge / World (Legacy)`, Compile Scripts, About) |
| **Play / Pause / Stop** | Footer (`WORLD`) / Header (`CLASSIC`) | Header prominent **green circular Play ▶** button (becomes Stop ■ during Play; Pause via key/toolbar during Play) + `World Settings` Play fixes |
| **Game Genre, Game Mode, Customize** | Footer (`WORLD`) / `World Settings` (`CLASSIC`) | Right inspector collapsible **`World Settings ⌄`** (always reachable) + quick selection `Customize` button in Properties header |
| **Map (size presets, lighting), Players (A04), Rules (A05)** | Bottom category bar (`WORLD` only — **missing in `CLASSIC`**!) | Dedicated sub-tabs/sections inside **`World Settings ⌄`** (Map, Players, Rules, Genre & Mode) AND/OR `Scripts` tab for Rules + Graphs — zero loss of A03/A04/A05 authoring! |
| **Assets, Layers, Console / Profiler** | Top tabs + bottom status bar | Top tabs (`Assets`, `Layers`, `Scripts`) AND bottom drawer shortcuts (`Assets \| Layers \| Console`) bound to the **exact same `PanelLayout` drawer state** |
| **AI Assistant** | Top tab (`window.toggle-assistant`) | Top tab **`AI Assistant`** visible, **honestly disabled/explained** ("AI Assistant requires approved UDX AI integration — see roadmap A18/A19; local mock/Ollama tools remain available under Settings → Advanced") |

---

## 4. Rendering Pipeline, Shader, Terrain & Asset Audit

### Desktop Renderer (`engine-render`, `SceneRenderer3D.java`)
- **API & Pipeline:** LibGDX 1.14.2 `ModelBatch` + `gdx-gltf` 2.3.0 `PBRShaderProvider` on OpenGL (LWJGL3 3.3.3) with 24-bit depth buffer (`GL_DEPTH_COMPONENT24`, TD-090).
- **Render Pass Order:**
  1. Directional shadow map pass (`DirectionalShadowLight`, single camera-following orthographic shadow volume `ShadowBounds`, `DEFAULT_SHADOW_DISTANCE = 3000`, `SHADOW_BIAS = 0.001`). Terrain chunks and objects are frustum-culled to the shadow volume (`TerrainLod`, `ObjectCulling`).
  2. Optional off-screen scene + RGBA-packed depth FBO (`PostProcessor`, M6.2) when a `PostProcessVolumeComponent` is active.
  3. Sky gradient (`AtmosphereRenderer.drawSky`) + optional `skyOverlay` (editor 3D grid).
  4. Opaque PBR pass (`ModelBatch` with `ToneMappingShader` operator ACES/Reinhard/None, baked two-color IBL `SkyLightMaps`, directional + point lights, linear PBR distance fog): terrains (`TerrainGpu`), mesh primitives (`.material`), glTF models (`ModelAssets`), dynamic meshes (`DynamicMeshGpu`).
  5. Translucent water pass (`TerrainGpu.water()` flat quad + `WaterBodyGpu` 64×64 CPU-animated sine-wave grid; no shadow casting).
  6. Weather particles (`AtmosphereRenderer.drawWeather`: depth-tested rain streaks / snow crosses).
  7. Optional post-processing composite (`PostProcessor.finish`: half-res bloom, SSAO, DOF, colour grading + depth write-back).
  8. 2D/3D mixed flat pass (`SceneRenderer2D` sorted farthest-first by `ViewDepthOrder`), editor gizmos/selection/placement preview, and Play HUD (`HudRenderer`).
- **Quality Presets (`RenderQuality3D`):** `LOW` (1024² shadow / 16² irr / 64² rad), `MEDIUM` (2048² / 32² / 128²), `HIGH` (4096² / 32² / 256²).
- **Verified Rendering Gaps Blocking Target Visual Quality:**
  1. **Terrain (`TerrainMeshBuilder.java`, `TerrainGpu.java`) — Critical Gap (`V03`):** Vertices contain only `Position(3) + Normal(3) + ColorUnpacked(4)` (10 floats). There are **no UVs, no tiled albedo/normal/roughness textures, and no multi-layer splat shader**. All 6 surfaces (`Grass`, `Sand`, `Snow`, `Gravel`, `Rock`, `Dirt`) render as flat solid vertex colours blended linearly across 40-unit grid quads, producing plastic slopes and sawtooth paint edges.
  2. **Water & Waterfalls (`WaterSurfaceBuilder.java`, `WaterBodyGpu.java`) — Critical Gap (`V05`):** Flat colour translucent PBR mesh with CPU vertex sine displacement (`SEGMENTS = 64`). No scene-depth shoreline fade, no shore foam, no animated normal ripples, no planar/sky fresnel reflection, and **no waterfall geometry/shader/particle asset**.
  3. **Lighting & Sky (`AtmosphereRenderer.java`, `SceneRenderer3D.java`) — Moderate Gap (`V04`):** Sky is a 2-colour vertical `ShapeRenderer` gradient with no sun disc/glow or subtle clouds; `SkyLightComponent` does not automatically track `AtmospherePreset` changes; `landscape-cc0-terrain-3d.json` lacks an `AtmosphereComponent` altogether (black sky); shadow acne/aliasing tuning needed for isometric orthographic cameras (where `ShadowBounds` must cover the ortho frustum cleanly).
  4. **Vegetation & Instancing (`SceneRenderer3D.java`, `ObjectCulling.java`) — Moderate Gap (`V06`):** `landscape-cc0-terrain-3d` draws 150 draw calls for 142 entities with 0 GPU instancing and only 2 texture binds. Kenney Nature Kit GLBs also emit `[GLTF] integer indices partially supported, mesh will be split` warnings on load (32-bit index buffers split into multiple 16-bit sub-meshes, multiplying draw calls).
  5. **Web Renderer (`engine-babylon`) — Parity Gap (`V08`):** `TerrainLoader.ts` uses untextured `StandardMaterial` vertex colours; `SceneBuilder.ts` does not render `AtmosphereComponent`, `WaterBodyComponent`, `PostProcessVolumeComponent`, or `TerrainPath` (preserved as opaque JSON per TD-106).

### Asset & Licensing Inventory (Verified 2026-11-30)
- **Third-party manifest (`assets/licenses/manifest.json`):** 15 recorded packs — **12 `CC0-1.0`** (`kenney-building-kit` 166 files, `kenney-nature-kit` 1,970 files, 5 Poly Haven 1K PBR texture/model packs including `rocky-terrain-02`, `red-brick-03`, `wood-floor-deck`, 5 OpenGameArt CC0 models/textures including `boulder`, `fox`, `rabbit`, `hex-paver-b`) and **3 `CC-BY-3.0`** OpenGameArt models (with attribution in `asset-credits.txt`).
- **Original assets (`assets/licenses/originals.json`):** Tracked with SHA-256 checksums.
- **Starter prefabs (`assets/prefabs/`):** 14 prefabs (3 buildings: `CC0 House`, `Cottage`, `Watchtower`; 2 characters: `Player`, `Spawn Point`; 9 level props: `CC0 Oak Tree`, `CC0 Pine Tree`, `CC0 Rock`, `CC0 Bush` + procedural variants).
- **Shipped PBR textures (`assets/textures/thirdparty/`):** Only 4 PBR texture sets are currently shipped (`rocky_terrain_02`, `red_brick_03`, `wood_floor_deck`, `hex-paver-b`). For `V03` tiled terrain surfaces (grass, dirt, rock, sand, snow, gravel, moss/forest floor), either procedural tilable textures (CC0 original) or owner-approved CC0 texture downloads (Poly Haven / ambientCG, TD-095) will be required — **none downloaded in V00**.
- **Sample scenes (`assets/samples/`):** 56 `.json` scenes. None yet represents the cohesive 64×64 sunlit reference valley with lake, island, waterfall, cottages, paths, and dense varied forest (`V07`).

---

## 5. Measured Hardware & Performance Baseline (2026-11-30)

### Owner Hardware (Verified via Windows CIM)
- **OS:** Microsoft Windows 11 Pro (`10.0.26300`)
- **CPU:** 11th Gen Intel(R) Core(TM) i7-1165G7 @ 2.80 GHz (4 cores / 8 threads)
- **GPU:** Intel(R) Iris(R) Xe Graphics (Driver `31.0.101.4502`; shared memory, 1 GB reported AdapterRAM)
- **System RAM:** 15.74 GB total (`16,509,728 KB`; ~0.6–2.0 GB free during heavy desktop/browser use)
- **WebGL (Headless Chromium):** ANGLE Vulkan 1.3.0 SwiftShader software renderer (note: hardware WebGL in a real user browser must be measured in V09).

### Measured Frame Times, Draw Calls & Triangle Counts (2026-11-30)

| Workload | Resolution | Steady Frame Work | Frame Interval / FPS | Draw Calls (UI / 3D) | 3D Vertices / Terrain Tris | Texture Binds (UI / 3D) | Startup / Slowest Frame | GL / Runtime Errors |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Desktop Editor `WORLD` (Sample Scene, Profiler on) | 1280 × 720 | **3.10 ms** | 17.41 ms (~57 fps, vsync) | 72 / 12 | 4,032 verts | 70 / 3 | 2,042 ms (`Editor update` scan spike) | 0 |
| Desktop Editor `CLASSIC` (`landscape-cc0-terrain-3d`, 142 entities) | 1280 × 720 | **3.67 ms** | 17.22 ms (~58 fps, vsync) | 122 / 150 | 185,926 verts | 120 / 2 | 816.55 ms | 0 |
| Desktop Editor `CLASSIC` (`action-rpg-valley-3d`, 12 entities) | 1920 × 1080 | **3.22 ms** | 17.68 ms (~57 fps, vsync) | 121 / 46 | 216,598 verts | 119 / 12 | 900.36 ms | 0 |
| Game Runtime (`action-rpg-valley-3d`, GPU finished `glFinish`) | 1280 × 720 | **6.65 ms** (mean over 150 frames) | ~150 fps uncapped | — | 21,504 terrain tris | — | — | 0 |
| Game Runtime (`landscape-cc0-terrain-3d`, GPU finished `glFinish`) | 1280 × 720 | **6.75 ms** (mean over 150 frames) | ~148 fps uncapped | — | 25,088 terrain tris | — | — | 0 |

**Headroom Assessment for V03–V07:** Current runtime GPU cost on `Intel Iris Xe` is **6.65–6.75 ms** against the **33.3 ms** (30 FPS) target budget (`V09`) and **16.67 ms** (60 FPS) ideal budget. This gives ~9–25 ms of realistic GPU headroom on integrated Iris Xe graphics for tiled PBR terrain splatting, enhanced sunlit shadows/atmosphere, depth-tinted water, and instanced foliage — provided we keep optional post-processing (SSAO/DOF) behind `RenderQuality3D` presets and avoid uninstanced draw-call explosion.

**Editor Startup Spike Finding:** The Profiler captured 816–2,042 ms `Editor update` spikes on early frames (likely `AssetCatalog` scanning ~10,000 files in `assets/`). Investigating async or incremental scanning is recommended during V01/V09 performance work.

---

## 6. Proposed Superseding UX TD (`TD-112`) & Renderer TD (`TD-113`)

Recorded as **Proposed (awaiting owner approval)** in [`docs/TECHNICAL_DECISIONS.md`](../technical-decisions.md):
- **`TD-112` (Proposed):** *urGameForge Visual Transformation Shell & Workspace Navigation (`V01`)* — promotes the 2026-11-27 reference hierarchy (branded `urGameForge` header, top workspace tabs + camera dropdown, 7-icon focused left tool rail, right contextual `Properties` inspector with non-overflowing tool dropdown & 2×4 textured material swatches + collapsible `World Settings` preserving Map/Players/Rules/Genre/Mode/Customize, bottom `Assets | Layers | Console` + `<W> × <H> · Saved ✓`) as the new default shell (`WorldShell.Style.STUDIO` / updated default), while retaining `WORLD` (TD-107) as a selectable fallback until V09 sign-off.
- **`TD-113` (Proposed):** *Textured PBR Terrain Splatting, Sunlit Lighting & Shoreline Water (`V03`–`V05`)* — defines backward-compatible `.terrain` material/texture mapping (preserving TD-106 `version: 1` compatibility), multi-layer PBR terrain shader on desktop + Babylon adaptation, quality-preset scaling, and visual-only shoreline water + waterfall effect separation from physics.

---

## 7. V01 Implementation Plan (Ready Immediately Upon Owner Approval)

Once the owner approves `V00` and `TD-112`, `V01` will execute cleanly without rewriting engine systems:

1. **Shell Model (`editor-core`):**
   - Update `WorldShell.Style` so the new 2026-11-27 `urGameForge` studio composition is the default, while preserving `WORLD` (TD-107) via `Settings → Layout` and `GDXUNITY_EDITOR_LAYOUT=world` during transition.
   - Synchronize `EditorDrawers` (`Assets`, `Layers`, `Console` / `Scripts`, `AI Assistant`) so top tabs and bottom drawer links toggle the exact same `PanelLayout` flags.
   - Add headless viewport-share and layout-math unit tests (`>= 70%` with drawers & right inspector collapsed at 1280×720 and 1920×1080; measured expanded share documented separately).
2. **Branded Header & Top Workspace Bar (`editor-desktop`):**
   - Replace visible title/header label `"ForgeRoom"` with `"urGameForge"` (keeping Java packages, launcher internals, and file formats unchanged per roadmap §1).
   - Declutter header to: Logo + `urGameForge / <Project>` (Project menu dropdown with New/Open/Save As/Import/Export/Exit), compact Undo/Redo icons, `Save` icon, green circular `Play` button (becomes `Stop` in Play), `Settings ⚙` icon (Graphics, Theme, Panels, Layout Fallback, Compile Scripts, About).
   - Keep the 8 top workspace tabs (`Terrain`, `Objects`, `Buildings`, `Characters`, `Assets`, `Layers`, `Scripts`, `AI Assistant`) + `Isometric ⌄` camera dropdown (with visible chevron + camera presets/view toggles).
   - Mark `AI Assistant` tab honestly disabled/greyed with tooltip/popover explaining A18/A19 external UDX AI dependency (local assistant tools still reachable via Settings → Advanced).
3. **Focused 7-Icon Left Tool Rail (`editor-desktop`):**
   - Reduce left rail from 11 icons to the target's 7 authoring tools: Select (`Q`), Paint/Brush, Sculpt/Mountain, Move (`W`), Rotate (`E`), Scale (`R`), Erase. Move Grid, Physics Debug, Reset View, and 2D/3D into the Camera dropdown & Settings.
4. **Right `Properties` Inspector & `World Settings` (`editor-desktop`):**
   - Fix the 1280×720 horizontal overflow in `LevelPalette`: replace the wide horizontal text-button tool row with a compact `Terrain Tool ⌄` `SelectBox`, place `Brush Size` and `Strength` sliders cleanly below, and render the **2×4 Material swatch grid** directly under the `Material` heading (initially colour+procedural swatch previews in V01, upgraded to real PBR texture previews in V03).
   - Expand collapsible `World Settings ⌄` with clean sub-tabs/sections for **General** (Genre, Mode, Play fixes, Customize), **Map** (New Level size presets, lighting/sky presets), **Players** (`PlayersPanel`, TD-108), and **Rules** (`RulesPanel`, TD-109) so zero A03/A04/A05 functionality is hidden or lost.
5. **Bottom Status Bar & Drawer Sync (`editor-desktop`):**
   - Left: `Assets | Layers | Console` links sharing state with top tabs; center: compact status message; right: actual map size (`64 × 64` / `129 × 129`) + live dirty/saved state (`Saved ✓` green / `Unsaved ●` amber).
6. **Tests & Verification:**
   - Update `ActionInventoryTest` for the approved `TD-112` routes (all 78 actions verified reachable).
   - Add automated layout, resize (1280×720, 1920×1080, 1024×640), keyboard focus, and drawer-to-viewport input-isolation tests.
   - Capture fresh desktop screenshots at 1280×720 and 1920×1080 and deliver `docs/reports/v01-shell-and-branding.md`.

---

## 8. V00 Acceptance Criteria & Governance Checklist

| # | Criterion (`milestone-roadmap.md` V00 & `AGENTS.md` §10) | Status | Evidence |
|---|---|---|---|
| 1 | Copy supplied 2026-11-27 reference images into `docs/consolidated-urgameforge/evidence/ui/` and verify SHA-256 hashes | **MET** | §1 above; [`docs/consolidated-urgameforge/evidence/ui/README.md`](../evidence/ui/README.md) |
| 2 | Protect working tree; record starting & ending Git HEAD; no commit/push/destructive Git ops | **MET** | Clean baseline at `dd39218`; no Git mutations performed |
| 3 | Capture actual desktop & web at 1280×720 and 1920×1080 and compare against target | **MET** | 12 live captures in `docs/consolidated-urgameforge/evidence/v00/` (§2) |
| 4 | Inventory UI widgets, command routing, input focus, render passes, terrain, shaders, materials, asset licensing, samples, GPU features | **MET** | §3 and §4 above |
| 5 | Record actual frame times, RAM/VRAM, draw calls, startup & scene loading on owner hardware | **MET** | §5 above (Intel i7-1165G7, Intel Iris Xe, 16 GB RAM) |
| 6 | Propose superseding UX TD with exact command map, renderer TD where needed, and V01 implementation plan | **MET** | §3, §6, §7; proposed `TD-112` & `TD-113` in `docs/TECHNICAL_DECISIONS.md` |
| 7 | No engine/editor/web source changes, dependency installs, or asset downloads before approval | **MET** | Documentation & `docs/consolidated-urgameforge/evidence/ui/` reference copies only |
| 8 | Fresh baseline test suite executed & pre-existing failures classified | **MET** | [verification-baseline.md](../testing-strategy.md): 2,664/2,669 Java pass (4 pre-existing `dd39218` audit/fixture failures in `editor-desktop`, 1 Windows skip), 567/567 Web Vitest pass, 1/1 Playwright E2E pass |
| 9 | Owner approval of V00 & `TD-112` to unlock V01 | **PENDING OWNER** | Required gate before modifying editor source code |

**Git statement:** No stage, commit, amend, push, reset, rebase, clean, stash, or branch switch was performed.
