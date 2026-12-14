# urGameForge — Architecture

Verified directly against `build.gradle`, `gradle.properties`, `settings.gradle`, `gradle/wrapper/gradle-wrapper.properties`, `engine-babylon/package.json`, and module source trees on 2026-11-30 (HEAD `dd39218` + V01 working tree).

---

## 1. Verified Technology Stack

| Layer | Technology | Verified Version / Config |
|---|---|---|
| Desktop / Engine Language | Java | `sourceCompatibility = 21`, `targetCompatibility = 21` (Eclipse Adoptium JDK `21.0.11+10-LTS` toolchain) |
| Java Build System | Gradle Wrapper | Gradle `9.6.1` (`org.gradle.daemon=false`, `org.gradle.jvmargs=-Xms512M -Xmx1G`, `org.gradle.logging.level=quiet`) |
| Core Framework | LibGDX | `gdxVersion = 1.14.2` |
| Desktop Windowing / GL | LWJGL3 via `gdx-backend-lwjgl3` | `backendLwjglVersion = 3.3.3` (`lwjgl3Version = 3.4.1` is unused template leftover) |
| 3D Model / PBR Rendering | gdx-gltf (JitPack) | `gltfVersion = 2.3.0` (encapsulated inside `engine-render`, `TD-030`) |
| 2D Physics | Box2D (`gdx-box2d`) | LibGDX `1.14.2` (`PhysicsSystem2D`) |
| 3D Physics | Jolt Physics (`jolt-jni`) | `joltJniVersion = 6.2.0` (isolated inside `engine-physics`, `TD-028`) |
| Scripting | Embedded Java & Kotlin compilers | `editor-core/.../scripting` (`ScriptComponent`, `TD-019`) |
| Java Testing | JUnit 5 (Jupiter) + Mockito | JUnit 5.10, `mockitoVersion = 5.14.2` (test scope only, `TD-073`) |
| Web Studio & Player (`engine-babylon`) | TypeScript + Vite + Babylon.js | TypeScript `^7.0.2`, Vite `^8.3.5`, `@babylonjs/core ^9.33.2`, `@babylonjs/loaders ^9.33.2` |
| Web Physics | Jolt WASM + Planck.js | `jolt-physics ^1.1.1`, `planck ^1.5.1` |
| Web Testing | Vitest + Playwright (Chromium WebGL) | `vitest ^5.1.0`, `@playwright/test ^1.65.1` (`TD-111`) |
| Legacy Web Runtime (`engine-web`) | `gdx-teavm` | `gdxTeavmVersion = 1.6.2` (**BROKEN** release build; excluded from Alpha pending owner retirement decision) |
| Root Package | Java package root | `io.github.ldev22live.gdxunity` (preserved across rebrand per `TD-112`) |

---

## 2. Module Topology (24 Active Gradle Modules + `engine-babylon`)

Only the 24 modules declared in `settings.gradle` are part of the Java build. Legacy template folders `core/` and `lwjgl3/` are excluded from the build.

```mermaid
flowchart TD
    subgraph DesktopUI["Desktop Editor Shell"]
        ED[editor-desktop]
    end
    subgraph EditorCore["Headless Editor Modules"]
        EC[editor-core]
        EVS[editor-visualscript]
        EA[editor-animation]
        EAU[editor-audio]
        ECH[editor-character]
        ESP[editor-sprite]
        ESC[editor-sculpt]
        ETR[editor-terrain]
    end
    subgraph Runtimes["Game Runtimes"]
        END[engine-desktop]
        ENW["engine-web (TeaVM - Broken)"]
    end
    subgraph Engine["Engine Core & Domain Modules"]
        ER[engine-render]
        ES[engine-scene]
        EP[engine-physics]
        EV[engine-visualscript]
        EAn[engine-animation]
        EAu[engine-audio]
        ECh[engine-character]
        ESp[engine-sprite]
        EVec[engine-vector]
        EM[engine-material]
        ETr[engine-terrain]
        ESc[engine-sculpt]
        ECore[engine-core]
    end
    subgraph Web["Standalone Web Stack"]
        EB["engine-babylon (TS/Vite/Babylon.js)"]
    end

    ED --> EC & EVS & EA & EAU & ECH & ESP & ESC & ETR & END
    EC --> ER & ES & ECore & EM & ETr & EP
    END --> ER & ES & EP & EV & EAn & EAu & ESp & EM & ETr & ESc
    ER --> ES & ECore & EM & ETr & ESp & ESc
    EP --> ES
    ES --> ECore
    EB -. "TD-106 project-manifest.json & Scene JSON v1" .- EC
```

### Module Responsibilities

| Module | Layer | Responsibility | Key Dependencies |
|---|---|---|---|
| `engine-core` | Engine | Lifecycle state machine (`TD-007`), time, `ResourceManager` (`TD-008`), `AssetReference`/`AssetCatalog`/`AssetSource`, `AssetProvenance`, `FrameProfiler` | LibGDX core |
| `engine-scene` | Engine | `Entity`, `BaseComponent`, `Transform` (`TD-009`), `Scene`, `SceneSerializer` (44 serializers via `GameComponentSerializers`), `PreservedComponent`/`PreservedFields` (`TD-106`), `SceneTextFormat` (`TD-093`), `PhysicsSystem2D`, 3D physics interfaces, lights, atmosphere/water/post-process data, navigation (`TD-092`), `GameGenres`/`GameTestProfile` (`TD-088`), `OwnerComponent` (`TD-108`), `ScenarioRuntime`/`ScenarioValidator` (`TD-109`) | `engine-core`, `gdx-box2d` |
| `engine-render` | Engine | `OrthographicCamera2D`, `PerspectiveCamera3D`, `SceneRenderer2D`, `ViewDepthOrder`, `SceneRenderer3D` (PBR via `gdx-gltf`, directional shadows, IBL sky light, ACES tone mapping, sky/fog/weather, water bodies, post-processing, `TerrainGpu`/`TerrainMeshBuilder`/`TerrainLod`, `ObjectCulling`), `ModelAssets`, `PlayProfiles`, `HudRenderer` | `engine-core`, `engine-scene`, `engine-material`, `engine-terrain`, `engine-sprite`, `engine-sculpt`, `gdx-gltf` |
| `engine-physics` | Engine | `JoltPhysicsBackend3D` implementing `PhysicsBackend3D`; extracts/loads Jolt native libraries; sole module importing Jolt types (`TD-028`) | `engine-scene`, `jolt-jni` |
| `engine-visualscript` | Engine | `.graph` node model, validator, interpreter, functions, Java/Kotlin/TypeScript codegen (`TD-029`, `TD-068`) | `engine-scene` |
| `engine-animation` | Engine | Keyframe curves, `.anim` clips, `AnimatorComponent`, skeleton FK & two-bone IK (`TD-031`) | `engine-render` |
| `engine-audio` | Engine | Headless synth (basic/FM/plucked), drums, sampler, SoundFont reader, sfxr, mixer, `.song` player & WAV export (`TD-040`) | `engine-core` |
| `engine-character` | Engine | MakeHuman CC0 body morphs, skin, glTF writer, humanoid animation templates (`TD-053`) | `engine-animation` |
| `engine-sprite` | Engine | Multi-frame layered `.sprite` v1/v2, tags, slices, per-frame hitboxes, tilemaps (`TD-066`, `TD-104`) | `engine-core` |
| `engine-vector` | Engine | Vector paths, `.vector` format, SVG subset import/export, headless rasterizer into sprites (`TD-104`) | `engine-core` |
| `engine-material` | Engine | PBR `Material`, `.material` `MaterialIO`, `MaterialLibrary` (`TD-081`) | `engine-core` |
| `engine-terrain` | Engine | Heightmap `Terrain` (chunks, revisions, ray picking, 6 paint layers, holes, water level), brushes, `TerrainPath`, `TerrainIO` (`TD-082`, `TD-089`) | `engine-core` |
| `engine-sculpt` | Engine | Sculpt mesh core (`.sculpt`) and editable static mesh `.mesh` (`EditableMesh`, `StaticMeshImport`, `TD-038`, `TD-102`) | `engine-core` |
| `engine-desktop` | Runtime | Standalone desktop game runtime (`DesktopLauncher`, `GameSession`, `GameRenderer`, `GameComponentSerializers`, `PerformanceBaseline`, precompiled `gameScripts`, `TD-035`) | Engine modules (no editor code) |
| `engine-web` | Runtime | Legacy TeaVM web runtime (`TD-036`); unit tests pass, JS release build currently **broken** | Engine subset |
| `editor-core` | Editor | Headless state, `EditorCommand`/`CommandHistory` (`TD-018`), gizmo math (`TD-016`), picking, `PlayModeController` (`TD-015`), `LocalProjectStore`/`ProjectContract` (`TD-106`), `WorldShell` (`TD-112`, `TD-107`), `PanelLayout`/`EditorDrawers`, `WorkspaceNavigator`, `CustomizeGateway`, `ScenarioEditor`/`RulesEditor`, `TemplateGallery`, `PackImporter`/`PolyHavenProvider`/`AmbientCgProvider`, `AssistantService` & 14 `AgentTool`s | Engine modules |
| `editor-visualscript` | Editor | Headless graph editing commands, assets, play extension | `editor-core`, `engine-visualscript` |
| `editor-animation` | Editor | Headless Timeline editing, auto-key, preview, play extension | `editor-core`, `engine-animation` |
| `editor-audio` | Editor | Headless Music Studio editing, piano roll commands, WAV export | `editor-core`, `engine-audio` |
| `editor-character` | Editor | Headless character creator editing, undo, bake to glTF | `editor-core`, `engine-character` |
| `editor-sprite` | Editor | Headless sprite, tilemap, and vector (`VectorSession`) editing | `editor-core`, `engine-sprite`, `engine-vector` |
| `editor-sculpt` | Editor | Headless sculpt & 3D mesh editing (`MeshPartEditor`, `MeshSaveSession`, `MeshDraftKeeper`) | `editor-core`, `engine-sculpt` |
| `editor-terrain` | Editor | Headless `LevelSession`, `TerrainSession`, `ScatterPlanner`, `LevelViewportInteraction` | `editor-core`, `engine-terrain` |
| `editor-desktop` | Editor UI | LibGDX `scene2d.ui` shell (`EditorApplication`), `EditorSkinFactory`, `PropertiesPanel`, `LevelPalette`, `MultiViewportArea`, `PlayersPanel`, `RulesPanel`, `AssetBrowserPanel`, `ProviderLibraryPanel`, studio sub-panels, `ProfilerPanel`, `jpackage` tasks | Editor + engine modules |
| `engine-babylon` | Web | Standalone TypeScript/Babylon.js web player (`index.html`) and web World editor (`editor.html`) | Babylon.js, Jolt WASM, Planck.js |

---

## 3. Core Subsystem Architecture

### Scene & ECS (`engine-scene`)
- Entities carry stable UUIDs (`TD-009`) and hierarchical `Transform`s with dirty-flag world matrix propagation and cycle rejection.
- Components extend `BaseComponent` and register a `ComponentSerializer` in `GameComponentSerializers` (44 types).
- `SceneSerializer` (Schema v1) preserves unknown components (`PreservedComponent`), unknown fields (`PreservedFields`), and unknown top-level keys (`TD-106`) and outputs deterministic diffs via `SceneTextFormat` (`TD-093`).

### Rendering Pipeline (`engine-render`)
- **2D:** `SceneRenderer2D` + `OrthographicCamera2D` + `SpriteBatch` + `ShapeRenderer`; 2.5D flats depth-sorted farthest-first (`ViewDepthOrder`).
- **3D:** `SceneRenderer3D` + `PerspectiveCamera3D` + single `gdx-gltf` PBR `ModelBatch`, directional shadows (`DirectionalShadowLight` + `ShadowBounds` + `RenderQuality3D`), IBL `SkyLightComponent`, ACES `ToneMappingComponent`, off-screen `PostProcessVolumeComponent` (`TD-091`), `AtmosphereRenderer` (sky gradient, distance fog, rain/snow), `WaterBodyGpu`, `TerrainGpu` (chunked LOD with skirts), and frustum/shadow `ObjectCulling`.
- **Planned V03–V05 Evolution (`TD-113`, Approved):** Upgrade untextured vertex-colour `TerrainMeshBuilder`/`TerrainGpu` to tiled PBR surface splatting with slope-driven rock blending; harmonize sunlit `AtmospherePreset` + `ShadowBounds`; upgrade `WaterBodyGpu` to depth-tinted shoreline water + animated waterfalls.

### Physics (`engine-scene`, `engine-physics`)
- **2D:** Box2D (`PhysicsSystem2D`), with `RigidBody2DComponent`, colliders, and `ScriptCollisionForwarder2D` / `GraphCollisionForwarder`.
- **3D:** Engine-neutral `PhysicsSystem3D` / `PhysicsBackend3D` backed by `JoltPhysicsBackend3D` (`jolt-jni` 6.2.0). Supports rigid bodies, primitive/hull/mesh/terrain-heightfield colliders (`TD-052`, `TD-087`), 5 joint types (`TD-051`), and `CharacterController3DComponent` (`TD-049`). Jolt native library loads lazily only when `PhysicsSystem3D.isUsedBy(scene)` is true.

### Editor Architecture (`editor-core`, `editor-desktop`)
- **Headless Separation:** All commands, state, gizmo math, picking, Play Mode cloning, scripting compilation, asset provenance, and AI tools live in `editor-core` / `editor-*` and run headlessly under JUnit 5. `editor-desktop` is restricted to `scene2d.ui` and OpenGL glue.
- **Play Mode Isolation (`TD-015`):** Play serializes and clones the authored scene; simulation, Play profiles (`TD-088`), and `ScenarioRuntime` (`TD-109`) execute strictly on the disposable runtime copy while preserving authored scene state and undo history.
- **Shell Compositions (`TD-112` / `TD-107`):** `WorldShell.Style.STUDIO` (default `urGameForge` layout, `V01`) and `WorldShell.Style.WORLD` (fallback until `V09`) share `PanelLayout`, `EditorActionRegistry`, and `LevelSession`.

### Persistence, Assets & Cross-Engine Contract (`TD-106`)
- `project-manifest.json` (`specifications/contracts/project-manifest.schema.json`) tracks `contractVersion: 1`, `revision`, SHA-256 asset digests, and `capabilities.required`/`optional` (`specifications/contracts/capability-matrix.md`).
- `LocalProjectStore` (desktop) and `engine-babylon/src/project/contract.ts` (web) enforce revision checks, path traversal rejection, and lossless unknown-data preservation.
- Third-party assets live under `assets/thirdparty/` with SHA-256 and licence records in `assets/licenses/manifest.json` and original art in `assets/licenses/originals.json`.

### Integration Boundaries
- **Engine ↔ Editor:** Engine modules must **never** depend on editor modules.
- **Production-First & AI Boundary (`TD-116`):** Desktop (`LibGDX`) and Web (`Vite + Babylon.js`) reach full production readiness (**Phases 1–4**) without any AI service dependency. Inside `editor-core`, `ModelProviderRegistry` and `OllamaModelProvider` are **frozen** (no creative-generation or GPU-provider expansion), the desktop `AI Assistant` tab stays disabled (`TD-112`) until **Phase 5 (`A18`)**, and `AgentTool` / `EditorCommand` remain strictly limited to validated local editing operations and Undo/Redo.
- **urGameForge ↔ UrConnex & UCX-AI (`TD-116`):** Local desktop editing is offline-first; Web Studio remains Vite + Babylon.js embedded into a UrConnex Next.js route in Phase 3 (`A16`: PostgreSQL metadata + VPS `BlobStore` bytes; `A21` shared asset library paused). UrGameForge has **zero direct dependency** on UCX-AI or TrueForge internal APIs, provider registries, or GPU schedulers; future Phase 5 AI/creative generation routes solely through a single UrConnex-facing gateway adapter, delivers assets to a client staging inbox (never mutating `headRevision` automatically), default-denies unverified redistribution rights, and enforces portable `TD-106` formats and `TD-062` geometry/runtime budgets across LibGDX and Babylon.js.
