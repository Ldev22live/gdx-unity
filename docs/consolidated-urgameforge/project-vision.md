# urGameForge — Product Vision

## 1. Mission Statement

**urGameForge** (formerly Forgeroom / GdxUnity) is an original, offline-capable, all-in-one game engine and world-first creative studio built for indie-scale 2D, 2.5D, and 3D games. It pairs a **full Java 21 / LibGDX desktop authoring studio** with a **streamlined TypeScript / Babylon.js web creator and player** sharing a single versioned, lossless project contract (`TD-106`).

Workflow inspiration comes from Unreal Engine 5's modular authoring toolset (`TD-020`) and scenario-first world builders (`TD-112`) — **never** copying proprietary code, trademarks, or third-party game art.

---

## 2. Authoritative Platform Scope (Approved vs. Proposed)

### Desktop Studio & Runtime (Primary Authoring Platform)
- **Game Engine & Runtime (`engine-*`, `engine-desktop`):** Independent Java 21 / LibGDX 1.14.2 runtime capable of launching exported games without editor code (`TD-035`, `TD-046`). Supports stable UUID entities, hierarchical transforms, versioned JSON scene serialization, Box2D 2D physics, Jolt 3D physics (`TD-028`), skeletal animation, audio playback, deterministic scenario rules (`TD-109`), and 7 playable Genre + Mode profiles (`TD-088`).
- **World-First Desktop Editor (`editor-*`, `editor-desktop`):** Branded `urGameForge` studio shell (`TD-112`) centered on an isometric/3D world viewport with focused tool rail, responsive right `Properties` inspector, collapsible drawers (`Assets`, `Layers`, `Scripts`/`Console`), undoable command history (`TD-018`), and Play-in-Editor isolation (`TD-015`).
- **World Creation & Terrain Authoring (`engine-terrain`, `editor-terrain`):** Sculpting, soft-edge material painting, holes, paths (roads/rivers/cliffs), heightmap PNG import/export, water bodies, sky/weather/fog, scatter placement, terrain LOD, and (under approved `TD-113`, `V03`–`V05`) world-space tiled PBR terrain splatting, sunlit lighting, and depth-tinted shoreline water & waterfalls.
- **2D, 2.5D, and 3D Development (`TD-067`):** Explicit scene game modes (`2D`, `2.5D`, `3D`) with hybrid perspective depth sorting (`ViewDepthOrder`), 2D tilemaps & pixel-art sprites (`engine-sprite`), SVG-subset vector authoring (`engine-vector`, `TD-104`), 3D glTF/GLB PBR models (`TD-030`), and 3D static mesh editing (`engine-sculpt`, `TD-102`).
- **Character & Animation Systems (`engine-animation`, `engine-character`):** Keyframe Timeline, clip library, skeleton FK/IK (`TD-031`), and offline MakeHuman CC0 parametric Character Creator (`TD-053`, `TD-056`) with baked glTF output and humanoid animation templates.
- **Asset Management & Provenance (`TD-094`, `TD-095`, `TD-103`):** Offline-first local Asset Library with verified CC0 / CC BY 3.0 provenance manifests (`assets/licenses/manifest.json`, `originals.json`), safe Kenney zip pack import, and opt-in online Poly Haven and ambientCG search/download.
- **Game Templates & Playable Profiles (`TD-034`, `TD-086`, `TD-088`):** Template Gallery offering immutable shipped samples (`Play Sample` and `Use as Template`) with machine-audited editability ratings.
- **Scripting & Visual Scripting (`TD-019`, `TD-029`, `TD-068`):** In-editor Java/Kotlin `ScriptComponent` compilation and Blueprint-style `.graph` visual scripts (interpreter, functions, custom events, and Java/Kotlin/TypeScript code generation).
- **Audio & Music Studio (`engine-audio`, `editor-audio`, `TD-040`, `TD-043`, `TD-061`):** Headless software synthesizer (basic, FM, plucked-string), drums, sampler, SoundFont reader, sfxr generator, mixer, piano roll, playlist, WAV export, and scene sound/music sources.
- **Game Testing & Export (`TD-033`, `TD-046`, `TD-047`):** Isolated Play/Pause/Stop simulation, Windows `jpackage` editor & game export, crash logging, and performance baselines (`M9.5`, `M9.6`).

### Web Creator & Player (`engine-babylon`, `TD-041`, `TD-106`, `TD-110`)
- **Streamlined World-First Web Studio:** Runs in modern WebGL browsers (TypeScript / Vite / Babylon.js / Jolt WASM / Planck.js) without feature parity obligation to every desktop specialist studio (`TD-041`, `TD-106`).
- **Supported Web Alpha Capabilities:** World layout (`V08` adapts to `TD-112`), terrain sculpting/painting/save, object placement & ownership (`TD-108`), scenario rules & objectives (`TD-109`), Action RPG + 3D and Platformer + 2.5D Play profiles (`TD-110`), and lossless round-trip of desktop-only features (`preserve-unknown/1`).
- **Desktop Handoff:** Heavy authoring domains (3D static mesh editing, 2D Studio vector/sprite authoring, Java/Kotlin scripts, full DAW mastering) remain desktop-native with explicit read-only / desktop-handoff indicators in the web UI.

---

## 3. Proposals & Long-Term Aspirations (Not Yet Approved / Post-Alpha)

| Area | Status | Notes |
|---|---|---|
| **AI-Assisted Development (`A18`/`A19`, `R10`)** | Local tool foundation implemented (`14` `AgentTool`s, `AssistantService`, plan-approval gate, Mock/Ollama providers); **top tab honestly disabled in V01** | Shared UDX/UCX AI gateway integration (`A18`/`A19`) requires approved external contracts; full autonomous harness (`R10`) is post-Alpha. AI remains strictly an editor capability, never an engine runtime dependency. |
| **UrConnex Cloud Persistence & Embedding (`A16`, `A21`)** | Blocked / Paused | Requires external UrConnex API contract (`A16`); database asset storage (`A21`) is paused by owner. |
| **VPS GPU Offload / Streamed Desktop (`A17`, `TD-037`)** | Proposed / Blocked | Requires VPS contract & security review; never required for local desktop authoring. |
| **Motion Capture & Advanced Animation (`R5`)** | Post-Alpha | Not implemented. |
| **Full RTS / Campaigns / Remaining 26 Genre Pairs (`R4`, `R3b`)** | Post-Alpha / Frozen for Alpha | Racing + 3D and additional genre slices are paused until unified Alpha (`A20`) completes. |
| **Audio Chain Completion (`R8`, `MC.5`, `A08`)** | Blocked on Owner Decisions | Awaits human listening audit (`M8.1`) and legal/TD gate (`M8.5`). |
| **Non-Goals (Permanent)** | Excluded | Nanite/Lumen rendering parity (`TD-020`), copied proprietary engine code/art/trademarks, game-specific story/combat hardcoding in engine core, or unapproved third-party dependencies. |

---

## 4. Strict Project Separation

- **urGameForge (`gdx-unity`)** is a self-contained game engine and editor repository.
- **UrConnex** (Next.js social platform, Spring Boot API, UCX Creative Suite, UDX AI gateway), **Weskaap**, **Pulse for Processing**, and **VFilm/FilmCraft** are **separate projects**. Their architectures, roadmaps, and codebases must never be merged into urGameForge (`AGENTS.md` §2). Any future integration with UrConnex occurs strictly across explicit, versioned HTTP/contract boundaries (`TD-106`, `A16`–`A19`).
