# urGameForge — Consolidated Technical Decisions (`TD-001`–`TD-113`)

Authoritative register of architectural and engineering decisions for **urGameForge** (`gdx-unity`). Approved decisions are binding; overriding an approved decision requires a new `TD-xxx` record and explicit owner approval (`AGENTS.md` §0).

---

## 1. Current Active Binding Overrides & Compatibility Rules

| Rule | Binding Decision(s) | Operational Requirement |
|---|---|---|
| **Default Editor Shell (`V01`/`V08`)** | **`TD-112`** *(Approved 2026-11-30)* | `WorldShell.Style.STUDIO` (`urGameForge` header, top workspace tabs + `Isometric` dropdown, focused 7-icon left rail, collapsible right `Properties` with `World Settings` General/Players/Rules, shared bottom `Assets \| Layers \| Console` + map size + `Saved ✓` status bar, disabled `AI Assistant`) **supersedes `TD-107`'s `WORLD` layout as the default**. |
| **`WORLD` Fallback Retention** | **`TD-112`**, `TD-107` | `WorldShell.Style.WORLD` **must remain selectable** via `Settings → Panels → Switch Studio / World Layout` and `GDXUNITY_EDITOR_LAYOUT=world` until owner sign-off on **`V09`**. |
| **Package & Schema Compatibility** | **`TD-112`**, `TD-004`, `TD-010`, `TD-106` | Rebrand to `urGameForge` is **visible UI only**. Preserve Java root package `io.github.ldev22live.gdxunity`, Scene JSON `schemaVersion: 1`, `project-manifest.json` `contractVersion: 1`, and existing `.terrain`/`.material`/`.sprite`/`.graph`/`.anim`/`.song`/`.mesh` formats with lossless unknown-data preservation (`PreservedComponent`, `PreservedFields`). |
| **Visual Rendering Pipeline (`V03`–`V05`)** | **`TD-113`** *(Approved 2026-11-30)* | Governs world-space tiled PBR terrain splatting & slope transitions (`V03`), sunlit lighting/shadows/sky presets scaled via `RenderQuality3D` (`V04`), and depth-tinted shoreline water & visual waterfalls (`V05`, visual-only in Alpha). Any new `.terrain` fields must remain optional and backward-compatible with `version: 1`. |
| **Cross-Engine & Scenario Contracts** | `TD-106`, `TD-108`, `TD-109`, `TD-110`, `TD-111` | `TD-106` contract + SHA-256 digests + capability negotiation; `TD-108` Players & ownership; `TD-109` deterministic non-chaining Scenario Rules; `TD-110` web Play profiles (Action RPG 3D & Platformer 2.5D only); `TD-111` Playwright Chromium E2E (dev-only). |

---

## 2. Key Recent Decisions in Full Detail (`TD-106`–`TD-113`)

### TD-113: Textured PBR Terrain Splatting, Sunlit Lighting & Shoreline Water Architecture (`V03`–`V05`)
- **Status:** **Approved by owner (2026-11-30)**
- **Decision:** Evolve desktop (`TerrainMeshBuilder`/`TerrainGpu`) and web (`TerrainLoader`) terrain rendering from untextured vertex colours to world-space tiled PBR surface textures (albedo, normal, roughness for Grass, Dirt, Rock, Sand, Snow, Gravel + slope-driven rock cliff blending). Harmonize sunlit `AtmospherePreset`s, `SkyLightComponent`, `DirectionalShadowLight`, and `ShadowBounds` scaled by `RenderQuality3D`. Upgrade `WaterBodyGpu`/terrain water to depth-tinted shoreline water with animated ripples and subtle shore foam, plus an editable visual waterfall asset/effect (no fluid simulation or swimming physics implied).
- **Rationale:** V00 visual audit identified untextured vertex-colour terrain and flat water quads as the primary visual gap against `evidence/ui/urGameForge-target-2026-11-27.png`.
- **Implementation Status:** **Not Started** (scheduled for `V03`, `V04`, `V05`).
- **Dependencies:** `V02`, `TD-082`, `TD-089`, `TD-090`, `TD-094`/`TD-095`, `TD-106`.

### TD-112: urGameForge Visual Transformation Shell & Workspace Navigation (`V00` / `V01`)
- **Status:** **Approved by owner (2026-11-30)**
- **Supersedes:** `TD-107` as default layout (retains `TD-107` `WORLD` as selectable fallback until `V09`).
- **Decision:** Establish `WorldShell.Style.STUDIO` as default layout matching `evidence/ui/urGameForge-target-2026-11-27.png`: `urGameForge` header branding with Undo/Redo/Save and prominent green circular Play/Stop, top workspace tabs (`Terrain`, `Objects`, `Buildings`, `Characters`, `Assets`, `Layers`, `Scripts`, honestly disabled `AI Assistant`) + `Isometric` camera dropdown, focused 7-icon left rail (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`), collapsible zero-overflow right `Properties` panel with `World Settings` (`General`, `Players`, `Rules`), and shared bottom `Assets | Layers | Console` + live map size + `Saved ✓` / `Unsaved ●` status bar. Viewport share `>= 70%` when collapsed at `1280x720` and `1920x1080`.
- **Implementation Status:** **Implemented & Integrated on Desktop (`V01`)** — Manually Not Verified; Web adaptation scheduled in `V08`.
- **Dependencies:** Preserves `TD-085`, `TD-106`, `TD-108`, `TD-109`, `TD-110`, `TD-111`.

### TD-111: Playwright for Real-Browser Web Editor Tests (`A14`)
- **Status:** **Approved by owner (2026-11-27)**
- **Decision:** Add `@playwright/test` (`^1.65.1`) as dev-only dependency in `engine-babylon` for headless Chromium WebGL canvas tests (`e2e/*.spec.ts`). Never shipped in production bundle; never substitutes for human validation.
- **Implementation Status:** **Implemented & Passing** (`1/1` Chromium E2E).

### TD-110: Web Alpha Genre Profiles (`A14`)
- **Status:** **Approved by owner (2026-11-26)**
- **Decision:** Web player supports **Action RPG + 3D** and **Platformer + 2.5D** on Jolt WASM matching desktop `PlayProfiles` semantics and movement trace fixtures; the other 5 desktop-playable pairs remain clearly labelled desktop-only.
- **Implementation Status:** **Implemented & Integrated** (`engine-babylon`).

### TD-109: Scenario Rules & Objectives (`A05`)
- **Status:** **Approved by owner (2026-11-26)**
- **Decision:** Deterministic, non-chaining `ScenarioRuntime` in `engine-scene` (`timer`, `enterArea`; `showMessage`, `completeObjective`, `endScenario`; max 256 rules, 8 effects/rule; HUD + Output Log trace; `ChangeScenarioCommand` undo; no dynamic code execution or runtime spawn effect in Alpha). Ported to Babylon web in `A14`.
- **Implementation Status:** **Implemented & Integrated** (desktop & web; Manually Not Verified).

### TD-108: Editing Scenario Players & Object Ownership (`A04`)
- **Status:** **Approved by owner (2026-11-26)**
- **Decision:** Authoring on `TD-106` `scenario.schema.json` v1: explicit scenario creation, up to 16 named/coloured player slots + optional neutral slot, stable UUIDs, optional spawn entity ref, X/Z bounds, `OwnerComponent` assignment on placement/selection, deletion safeguards (`ScenarioReferences`), and lossless unknown-data preservation. Ownership is saved data only in Alpha (no AI/diplomacy/economy).
- **Implementation Status:** **Implemented & Integrated** (desktop & web; Manually Not Verified).

### TD-107: World Shell to 2026-11-25 Scenario-Editor Reference (`A02`)
- **Status:** **Superseded as default by `TD-112` (2026-11-30); Retained as selectable fallback until `V09`** (Originally approved 2026-11-25).
- **Decision:** Bottom category bar (`Map`, `Terrain`, `Objects`, `Buildings`, `Characters`, `Players`, `Rules`), horizontal palette row, corner overlays/minimap/selection card, bottom footer.
- **Implementation Status:** **Implemented & Retained as `WorldShell.Style.WORLD` fallback**.

### TD-106: Shared Project Contract for Desktop and Web (`A11` / `A12`)
- **Status:** **Approved in principle (2026-11-25)**
- **Decision:** Versioned `project-manifest.json` (`contractVersion: 1`), `scenario.schema.json`, SHA-256 asset inventory, `capabilities.required`/`optional` negotiation, revision conflict detection, and lossless preservation of unknown components/fields/keys across desktop (`LocalProjectStore`, `PreservedComponent`, `PreservedFields`) and web (`engine-babylon/src/project/contract.ts`).
- **Implementation Status:** **Implemented & Verified in automated tests (`A12`)**; schemas preserved in [`specifications/contracts/`](specifications/contracts/).

---

## 3. Complete Historical & Binding Decision Register (`TD-001`–`TD-105`)

All 105 foundational decisions preserved for architectural traceability and compatibility.

| ID | Title | Status & Date | Core Decision / Current State |
|---|---|---|---|
| `TD-001` | Java 21 Compatibility | Approved | Target Java 21 LTS across all Gradle modules (`build.gradle`). |
| `TD-002` | Dependency Removal | Approved | Keep minimal dependencies; no speculative libraries. |
| `TD-003` | Multi-Module Structure | Approved | Clean Gradle subproject separation (`engine-*` never depends on `editor-*`). |
| `TD-004` | Package Naming | Approved | Root package `io.github.ldev22live.gdxunity` (retained under `TD-112`). |
| `TD-005` | Test Framework | Approved | JUnit 5 (Jupiter) headless tests with `GdxNativesLoader`. |
| `TD-006` | LibGDX Version | Approved | Pin LibGDX `1.14.2` (`gdxVersion` in `gradle.properties`). |
| `TD-007` | Engine Lifecycle State Machine & Timing | Approved | Explicit lifecycle states and deterministic timing abstraction (`engine-core`). |
| `TD-008` | LIFO Resource Ownership & Safe Disposal | Approved | Single owner per `Disposable`, idempotent `dispose()`, `ResourceDisposalException` with suppressed causes. |
| `TD-009` | Transform Hierarchy & Cycle Prevention | Approved | Dirty-flag local→world transform propagation and cycle rejection (`engine-scene`). |
| `TD-010` | Versioned Scene Serialization | Approved | Schema v1 JSON via `ComponentSerializerRegistry` (`GameComponentSerializers`). |
| `TD-011` | Camera Abstraction & Aspect Ratio | Approved *(superseded for editor view by `TD-024`)* | `OrthographicCamera2D` virtual viewport aspect preservation for game runtimes. |
| `TD-012` | Component-Driven Rendering Pipeline | Approved | Decoupled render components bound to entity transforms (`engine-render`). |
| `TD-013` | Programmatic `scene2d.ui` Skin | Approved | Zero external skin files; procedural dark/light palettes in `EditorSkinFactory`. |
| `TD-014` | UUID Selection & 2D Bounds Picking | Approved | Headless UUID selection in `EditorState` and bounds picking. |
| `TD-015` | Play Mode Scene Cloning & Isolation | Approved | Play clones authored scene via JSON serializer; Stop restores authored state cleanly. |
| `TD-016` | Visual Transform Gizmos | Approved | Headless `TransformGizmoMath`, `TransformGizmoRenderer`, `TransformSnapshot`, gizmo-first hit-test. |
| `TD-017` | Project-Relative Asset References & Browser | Approved | Normalized relative `AssetReference`, `AssetCatalog`, centralized `AssetService`. |
| `TD-018` | Command-Based Reversible Editing | Approved | All editor mutations via `EditorCommand` / bounded `CommandHistory`. |
| `TD-019` | Polyglot Java/Kotlin Scripting | Approved | Trusted in-process Java & Kotlin `ScriptComponent` compilation in `editor-core`. |
| `TD-020` | Unreal Engine as Reference Product | Approved (2026-10-29) | UE5 workflow inspiration (not rendering tech parity); original implementations only. |
| `TD-021` | Scalable Editor Typography (`gdx-freetype`) | Approved | Bundled Inter fonts via FreeType (`EditorSkinFactory`). |
| `TD-022` | Native File Dialogs (`tinyfd`) | Approved | LWJGL 3.3.3 `tinyfd` dialogs behind `EditorDialogService` (non-interactive stand-in for smoke tests). |
| `TD-023` | Editor Panel Naming | Approved | Outliner, Details/Properties, Content Browser/Assets, Output Log/Console. |
| `TD-024` | Editor Camera Fills Scene Viewport | Approved *(supersedes `TD-011` in editor)* | Off-screen FBO scene viewport fills allocated panel size directly. |
| `TD-025` | Built-in 3D Primitives & Editor Lighting | Approved (2026-11-09) | `MeshPrimitiveComponent` (box/sphere/plane) & default editor lighting. |
| `TD-026` | Unreal-Aligned Post-Phase-12 Roadmap | Approved (2026-10-29) | Sequenced Phases 13–18 (historical; reconciled in `milestone-roadmap.md`). |
| `TD-027` | Prefabs & Comparison-Based Overrides | Approved (2026-11-09) | `.prefab` assets, `PrefabInstanceComponent`, Apply/Revert/Unpack. |
| `TD-028` | 3D Physics Behind Engine Interface (Jolt) | Approved (2026-11-06) | `PhysicsBackend3D` implemented by `JoltPhysicsBackend3D` (`jolt-jni` 6.2.0) isolated inside `engine-physics`. |
| `TD-029` | Visual Scripting in Two Modules | Approved (2026-10-29) | `engine-visualscript` + `editor-visualscript`, `.graph` files, interpreter first. |
| `TD-030` | Adopt `gdx-gltf` 2.3.0 | Approved (2026-10-29) | glTF/GLB import, PBR shading, and skinning encapsulated inside `engine-render`. |
| `TD-031` | Keyframe Animation & Timeline Modules | Approved (2026-10-29) | `engine-animation` + `editor-animation`, `.anim` clips, FK/two-bone IK. |
| `TD-032` | Shadows, Sky Light & Tone Mapping (`gdx-gltf`) | Approved (2026-10-30) | Unified PBR shading model with directional shadows, IBL sky light, ACES tone mapping. |
| `TD-033` | Editor Packaging via `jpackage` | Approved (2026-11-09) | Standalone OS package (`:editor-desktop:zipEditorPackage`), per-user preferences. |
| `TD-034` | Game Camera, Screen Text & Sample Games | Approved (2026-11-09) | `CameraComponent`, HUD text, runnable 2D/3D samples. |
| `TD-035` | Game Runtime Parity & Precompiled Scripts | Approved (2026-11-09) | `engine-desktop` (`GameSession`/`GameRenderer`) shares `GameComponentSerializers`. |
| `TD-036` | Web Game Runtime via `gdx-teavm` | Approved (2026-11-09) — **Currently Broken** | `engine-web` release build broken since Nov 2026; superseded operationally by `TD-041` (`engine-babylon`), awaiting owner retirement decision. |
| `TD-037` | Streamed Desktop Editor on VPS | **Proposed (Not Approved)** (2026-11-02) | Docker/noVNC scripts written; never verified on Linux/VPS; deferred to `A17`. |
| `TD-038` | Sculpting as Fixed-Topology Vertex Editing | Approved (2026-11-09) | `engine-sculpt` + `editor-sculpt` (`.sculpt` assets & brushes). |
| `TD-039` | Multi-Pane 3D Scene View With Axis Views | Approved (2026-11-09) | `MultiViewportArea` supporting Isometric, Perspective, X/Y/Z panes. |
| `TD-040` | Music Studio (`engine-audio` / `editor-audio`) | Approved (2026-11-09) | Headless synth, drums, sampler, SoundFont reader, sfxr, mixer, `.song`, WAV export. |
| `TD-041` | Babylon.js Web Player & Editor (`engine-babylon`) | Approved (2026-11-09) | Standalone TypeScript/Vite/Babylon.js web player and World editor. |
| `TD-042` | Rename GdxUnity to Forgeroom | Approved (2026-11-04) — **Superseded visually by `TD-112`** | Visible branding evolved GdxUnity → Forgeroom → `urGameForge` (`TD-112`); package unchanged. |
| `TD-043` | Scene Sound Effects (`AudioSourceComponent`) | Approved (2026-11-09) | Scene sound effect playback in editor Play and runtime. |
| `TD-044` | Animations & Visual Scripting Tabs, Codegen | Approved (2026-11-08) | Dedicated tabs, humanoid clips, generated Java/Kotlin scripts. |
| `TD-045` | Desktop↔Web Embedded Graph Conversion | Approved (2026-11-06) | Portable `.graph` conversion between Java/Kotlin and TypeScript. |
| `TD-046` | Packaged Game Export, Start Scene & Crash Log | Approved (2026-11-08) | Export from packaged editor (`GameExporter`), `startScene`, game crash log. |
| `TD-047` | App Icon, Installer, Signing & Cross-OS Export | Approved (2026-11-08) | Windows icon/package built; Linux/macOS & signing pending host environments. |
| `TD-048` | Script Access to 3D Physics | Approved (2026-11-07) | Scene-unit `PhysicsSystem3D` API, contacts, raycasts, forces, velocities, graph nodes. |
| `TD-049` | 3D Character Controller | Approved (2026-11-07) | `CharacterController3DComponent` (`CharacterVirtual` on Jolt), mutually exclusive with rigid body/colliders. |
| `TD-050` | Camera Rigs (`FOLLOW`, `ORBIT`, `FIRST_PERSON`) | Approved (2026-11-07) | `CameraRigComponent` with optional physics wall occlusion. |
| `TD-051` | 3D Physics Joints | Approved (2026-11-07) | `Joint3DComponent` (FIXED, HINGE, SLIDER, DISTANCE, BALL) with limits/motors. |
| `TD-052` | 3D Convex Hull & Triangle Mesh Colliders | Approved (2026-11-07) | `ConvexHullCollider3DComponent` (64-pt cap) & static `MeshCollider3DComponent`. |
| `TD-053` | Character Creator (`engine-character`/`editor-character`) | Approved (2026-11-07) | Offline MakeHuman CC0 morph targets, game rig, glTF export, humanoid templates. |
| `TD-054` | In-Process Frame Capture Testing Aids | Approved (2026-11-07) | `GDXUNITY_SCREENSHOT` and `GDXUNITY_EDITOR_*` smoke-test environment hooks. |
| `TD-055` | Editor Layout Fixes | Approved (2026-11-08) | Details split height, Timeline scrolling, Content Browser wrapping. |
| `TD-056` | Live 3D Character Creator Preview & Sliders | Approved (2026-11-08) | `CharacterPreviewWidget` & slider controls in Character Creator. |
| `TD-057` | Web Player Automated Checks | Approved (2026-11-08) | Vitest + `tsc` verification for `engine-babylon`; `PointLightComponent` web support. |
| `TD-058` | Web 3D Physics Evaluation Study | Approved (2026-11-08) | Evaluated Jolt JS vs. Rapier vs. Havok; recommended Jolt WASM. |
| `TD-059` | Web 3D Physics on Jolt — Step 1 | Approved (2026-11-08) | Core bodies, primitive colliders, queries, contact events in `engine-babylon`. |
| `TD-060` | Java/Kotlin Method Nodes & Example Graphs | Approved (2026-11-08) | `ProjectNodeCatalog` exposing Engine API + compiled project script methods as graph nodes. |
| `TD-061` | Scene Music (`MusicSourceComponent`) | Approved (2026-11-08) | `.song` playback in scenes (editor Play & desktop runtime). |
| `TD-062` | Sculpt glTF Export & CPU GL Triangle Limit | Approved (2026-11-08) | Export `.sculpt` to glTF; triangle guard for software OpenGL. |
| `TD-063` | Positional Sound, Clips & Shared 2D/3D Depth | Approved (2026-11-09) | 3D spatial audio, recorded clips, shared depth compositing. |
| `TD-064` | Web 3D Physics on Jolt — Steps 2 & 3 | Approved (2026-11-09) | Hull/mesh colliders, joints, character controllers, camera rigs in `engine-babylon`. |
| `TD-065` | Web Safe Method Nodes & Java→Graph Import | Approved (2026-11-09) | Safe web method subset and Java-source-to-graph import. |
| `TD-066` | 2D/2.5D Authoring (`engine-sprite`/`editor-sprite`) | Approved (2026-11-09) | Layered `.sprite`, `SpriteAnimatorComponent`, `TilemapComponent`, Sprites & Tiles tabs. |
| `TD-067` | Scene Game Modes (`2D`, `2.5D`, `3D`) | Approved (2026-11-09) | `Scene.gameMode`, `GameModeProfile`, side-view 2.5D lock, mode screen. |
| `TD-068` | Blueprint-Style Visual Scripting | Approved (2026-11-10) | Editable sample graphs, component nodes, functions, variables, debugging (desktop & web). |
| `TD-069` | Graph Editor Node Palette | Approved (2026-11-10) | Searchable drag-and-drop node palette in Graph Editor. |
| `TD-070` | Graph Functions & Parameterized Custom Events | Approved (2026-11-11) | Function definitions and parameterized events in `.graph` (part 1 implemented). |
| `TD-071` | Editable Graph Sample — Collector Ball | Approved (2026-11-11) | Converted Collector sample to editable `.graph`. |
| `TD-072` | Key Pressed / Play Sound Nodes & Runner Graph | Approved (2026-11-11) | Added input/audio graph nodes and converted Runner sample. |
| `TD-073` | Mockito (Test Scope Only) | Approved (2026-11-11) | `mockitoVersion = 5.14.2` strictly in test scope. |
| `TD-074` | Extended Synth & Drum Presets | Approved (2026-11-11) | Expanded Music Studio synth/drum preset library. |
| `TD-075` | FM & Plucked-String Instruments | Approved (2026-11-11) | Added FM and Karplus-Strong plucked-string instruments (desktop & web). |
| `TD-076` | Music Studio & Graph Tab Visual Fixes | Approved (2026-11-11) | Fixed layout issues verified via in-process frame captures. |
| `TD-077` | Small Window Fit (`1024x640`, `1366x768`) | Approved (2026-11-11) | Minimum editor window `1024x640` with scrolling bars. |
| `TD-078` | Close TD-077 Findings | Approved (2026-11-12) | Music rack, Tiles tab, and palette fit fixes. |
| `TD-079` | Scroll Pane Input Tests & Remaining Music Sub-Tabs | Approved (2026-11-12) | Automated scroll input verification and mixer/piano-roll/playlist checks. |
| `TD-080` | Synthesized Car Engine Sound (Racing) | **Proposed (Unapproved)** (2026-11-13) | Implemented for Racing sample; awaiting formal owner approval. |
| `TD-081` | PBR Materials (`engine-material`, `.material`) | Approved (2026-11-13) | Dedicated `engine-material` module, `MaterialIO`, `MaterialLibrary`. |
| `TD-082` | Terrain Assets (`engine-terrain`/`editor-terrain`) | Approved (2026-11-14) | Heightmap `.terrain` format, chunk revisions, ray picking, undoable strokes. |
| `TD-083` | Level Editor (Surfaces, Objects, Level Button) | Approved (2026-11-14) | Campaign-style ground surfaces & prefab object placement (`LevelSession`). |
| `TD-084` | Customize Gateway & Back to World Contract | Approved (2026-11-14) | Non-destructive workspace switching preserving camera, selection, undo, unsaved state. |
| `TD-085` | World Layout Drawers & Selection-Aware Details | Approved (2026-11-14) | `PanelLayout` drawer state model (preserved under `TD-107` and `TD-112`). |
| `TD-086` | Template Gallery & Process-Restart Project Open | **Proposed (Built & Tested)** (2026-11-14) | `TemplateGallery` + `EditorRelaunch` to open newly created projects cleanly. |
| `TD-087` | Terrain Collision (`TerrainCollider3DComponent`) | Approved (2026-11-15) | Jolt `HeightFieldShapeSettings` collision for `.terrain` entities. |
| `TD-088` | Play Profiles (`GameGenres`, `GameTestProfile`) | Approved & Amended (2026-11-15) | Runtime-only gameplay profiles (7 desktop pairs playable), safe Play fixes, ground check. |
| `TD-089` | Terrain Soft Paint Layers, Holes & Water Level | Approved (2026-11-16) | Soft 6-surface layer weights, terrain holes (visual + physics), water plane. |
| `TD-090` | Sky/Weather, Water Bodies & 24-bit Depth Buffer | Recorded as Built (2026-11-17) | `AtmosphereComponent`, `WaterBodyComponent`, upgraded desktop depth buffer to 24-bit. |
| `TD-091` | Off-Screen Post-Process Volumes | Recorded as Built (2026-11-17) | `PostProcessVolumeComponent` (bloom, grading, AO, DoF, 7 presets). |
| `TD-092` | Baked Grid Navigation & Nav Agents | Recorded as Built (2026-11-17) | `NavMeshBounds`, A* `NavAgent`, Move To / Stop / Has Arrived graph nodes. |
| `TD-093` | Deterministic Text Layout (`SceneTextFormat`) | Recorded as Built (2026-11-18) | Canonical JSON formatting for minimal clean diffs on scene/prefab saves. |
| `TD-094` | Third-Party Asset Manifest & Download Rules | Approved (2026-11-19) | CC0-1.0 manifest with SHA-256 checksums (`assets/licenses/manifest.json`). |
| `TD-095` | Online Asset Providers (Offline-First, HD Limits) | Approved (2026-11-19) | Opt-in Poly Haven & ambientCG tabs, safe Kenney zip import, 500 MB confirm / 4 GB cap. |
| `TD-096` | Placed Object Collisions & Instancing/LOD Plan | Recorded as Built (2026-11-20) | Static colliders on Objects/Buildings starter prefabs; instancing/LOD plan for `V06`. |
| `TD-097` | Scatter Tool, Snapshot Undo & Object Culling | Recorded as Built (2026-11-20) | `ScatterPlanner`, `SceneSnapshotCommand.begin`, frustum & shadow `ObjectCulling`. |
| `TD-098` | Landscape Samples Migrated to Terrains | Recorded as Built (2026-11-20) | 5 terrain copies added beside original landscape samples. |
| `TD-099` | 2D File Licence Records & Appendix B1 Gate | Recorded as Built (2026-11-20) | `assets/licenses/originals.json` checksum verification; unapproved 2D packs remain gated. |
| `TD-100` | First Sample Refresh (`landscape-cc0-terrain-3d`) | Recorded as Built (2026-11-21) | Linked CC0 Kenney trees/rocks/bushes in terrain valley sample. |
| `TD-101` | Per-File Desktop & Web Asset Support Matrix | Recorded as Built (2026-11-21) | Generated `asset-support.tsv` & `ASSET_SUPPORT_MATRIX.md` (needs refresh post-`dd39218`). |
| `TD-102` | Editable Static Mesh Source (`.mesh`, `M7a.1`) | Approved (2026-11-23) | Self-contained static `.mesh` source with checksum/licence in `engine-sculpt`. |
| `TD-103` | CC BY 3.0 Source Records & Sample Credits | Approved (2026-11-23) | Extends `TD-094` for attributed CC BY 3.0 assets + in-game F1 credits HUD. |
| `TD-104` | 2D Studio Slice (`engine-vector`, `.sprite` v2) | Approved (2026-11-24) | New `engine-vector` module, SVG subset, per-frame hitboxes, vector source links. |
| `TD-105` | Platformer + 2D Drives `RigidBody2D` | Approved (2026-11-24) | Platformer + 2D profile drives Box2D `RigidBody2DComponent` directly. |
