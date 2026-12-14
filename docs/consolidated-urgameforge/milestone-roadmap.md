# urGameForge — Unified Milestone Roadmap

**Authoritative Roadmap:** Reconciles the 27 November 2026 visual transformation roadmap (`V00`–`V09`), the Unified Alpha roadmap (`A00`–`A21`), and all historical engine/studio tracks (`Phase 0`–`20`, `R0`–`R10`, `M0`–`M9`, `MC`, `MP`, `MT`, `UI M1`–`M8`, `M7a`) into one authoritative dependency path without discarding any unique requirement.

---

## 1. Project Objectives

1. Deliver **urGameForge** as an offline-capable, world-first 2D/2.5D/3D desktop game authoring studio (`Java 21 / LibGDX`) paired with a streamlined Babylon.js web creator and player (`engine-babylon`) sharing the lossless `TD-106` project contract.
2. Achieve the owner-approved 2026-11-27 visual and ergonomic target ([`evidence/ui/urGameForge-target-2026-11-27.png`](evidence/ui/urGameForge-target-2026-11-27.png), SHA-256 `1784a9c497b07eea02e2a5d7896f3bdce9aebb0a037e5589348265c49cbfdf88`) across shell (`TD-112`), camera/gizmos (`V02`), tiled PBR terrain (`TD-113`/`V03`), sunlit lighting (`V04`), shoreline water & waterfalls (`V05`), licensed assets (`V06`), editable reference valley (`V07`), web adaptation (`V08`), and visual/performance/human acceptance (`V09`).
3. Preserve all implemented engine and Alpha functionality (46 serialized components, Jolt 3D + Box2D 2D physics, 7 desktop / 2 web Play profiles, scenario Players `TD-108` & Rules `TD-109`, Customize `MeshDraftKeeper`, 3D Modeling, 2D Studio, Character Creator, Music Studio, Visual Scripting, local Asset Library, Windows packaging).
4. Gate unified Alpha release (`A20`) strictly on passing `V09`, refreshed `A09`/`A10`/`A13`–`A15`, and real human acceptance testing.
5. Enforce **Production-First Development Sequencing (`TD-116`, Approved 2026-12-08):** Desktop (`LibGDX`) and Web (`Vite + Babylon.js`) must reach full standalone and UrConnex-backed production readiness (**Phases 1–4**) as complete, independently usable game-development studios **before** any AI or creative-generation functionality (**Phase 5**: `A18`, `A19`, UCX-AI/TrueForge consumption, `R10`) is implemented or integrated.

---

## 1A. Binding Production-First Five-Phase Sequence (`TD-116`)

| Phase | Scope & Exit Gate | Mapped Milestones / Work | AI Dependency |
|---|---|---|---|
| **Phase 1 — Desktop Production Readiness** | Complete and validate the LibGDX desktop editor, project workflows, `ProjectStore` storage seam, declared-file/provenance/case-unique manifest rules (`G5`/`G6`/`G10`), gameplay, crash-safe save/load, packaging, and human acceptance (`V09`, `A09-M01`, `A15` desktop). | `V00`–`V10`, `A02`–`A10`, `A15` (desktop), Desktop `ProjectStore` seam, `GATE-003`/`PROD-001` decisions | **None** (`AI Assistant` disabled per `TD-112`) |
| **Phase 2 — Web Production Readiness** | Complete the existing Vite + Babylon.js Web Studio (`engine-babylon`, no Next.js rewrite), including `ProjectSource` abstraction, full browser UI integration of `TD-106` project open/edit/asset-loading/manifest-save (resolving `D-W1` & `O1`), and supported gameplay workflows. | `A13`–`A15` (web), `V08`, Web `ProjectSource` seam, Web `TD-106` Studio UI integration (`D-W1`), `GATE-001` decision | **None** |
| **Phase 3 — UrConnex Integration** | Integrate Desktop (`RemoteProjectStore` + OS credential store) and Web (`UrConnexProjectSource` + Next.js route embedding) with UrConnex auth, project APIs, tenant-aware access, atomic revision checks (`409`), resumable uploads/cancellation, and PostgreSQL + `BlobStore` persistence across shared engine-neutral contracts. | `A16` (project storage only; `A21` shared asset library remains **PAUSED**) | **None** |
| **Phase 4 — Production Verification** | Complete end-to-end desktop↔web cloud interoperability, security, performance, compatibility, regression, deployment, backup, and recovery testing; release gate sign-off. | `A20` & Cloud Production Readiness Verification | **Zero** (must pass with no AI services installed or running) |
| **Phase 5 — Future AI Integration** | **Only after Phases 1–4 are accepted:** single UrConnex-facing AI gateway adapter, UCX-AI/TrueForge creative services consumption, async job status, client staging inbox (never mutating `headRevision`), provenance/redistribution-rights validation (default-deny), portable `TD-062`-bounded asset import, and desktop `AI Assistant` activation. | `A18`, `A19`, creative-generation consumption, later `R10` | Optional Phase 5 capability |

---

## 2. Completed Milestone Summary

| Track / ID | Summary | Verification State |
|---|---|---|
| **Phases 0–11** (Core ECS, 2D Render, Gizmos, Undo, Scripting, Box2D, Editor Shell) | Engine lifecycle, UUID ECS, transforms, JSON v1 serialization, 2D rendering/picking/gizmos, Play Mode isolation, Java/Kotlin scripting, Box2D 2D physics | Implemented & Integrated (automated tests passing; Phase 11A desktop visual check recorded) |
| **Phases 12–20** (3D PBR, Prefabs, Jolt 3D Physics, Visual Scripting, Animation, Packaging, Sculpting, Music Studio, Web Player) | `gdx-gltf` PBR + shadows + IBL + tone mapping (`TD-030`/`TD-032`), prefabs (`TD-027`), Jolt 3D physics + scripts + characters + rigs + joints + mesh colliders (`TD-028`, `TD-048`–`TD-052`), `.graph` visual scripts (`TD-029`, `TD-068`–`TD-072`), Timeline & Character Creator (`TD-031`, `TD-053`, `TD-056`), Windows `jpackage` & runtime (`TD-033`–`TD-035`, `TD-046`), Sculpting (`TD-038`, `TD-062`), Music Studio (`TD-040`, `TD-043`, `TD-061`, `TD-074`–`TD-075`), Babylon.js web player + Jolt WASM (`TD-041`, `TD-059`, `TD-064`), 2D Studio & Vector (`TD-066`, `TD-104`) | Implemented & Integrated — **Manually Not Verified** by human walkthrough |
| **R0, R2, R2b, R3, R3b (7 pairs), R3c (1–8), R6 (6.2, 6.4), R7a (1–6), R9 (9.3–9.6), UI M1–M8, MC (1–4, 7)** | Materials (`TD-081`), Terrain/Level Editor/Holes/Water/Paths/Scatter/LOD (`TD-082`–`TD-089`, `TD-096`–`TD-098`), Sky/Weather/Water Bodies (`TD-090`), Post-Process (`TD-091`), Navigation (`TD-092`), Deterministic Scene Text Format (`TD-093`), Asset Library (Kenney, Poly Haven, ambientCG, `TD-094`–`TD-095`, `TD-103`), Editable Static Mesh & 3D Modeling (`TD-102`, `M7a.1`–`6`), 7 Play Profiles (`TD-088`, `TD-105`), Backend Matrix (`M9.4`), Perf Baselines (`M9.5`), Profiler (`M9.6`) | Implemented & Integrated — **Manually Not Verified** |
| **A00, A01** | Baseline & initial UX audits | Completed (A01 visual direction superseded by V00/`TD-112`) |
| **A11, A12** | Shared project contract (`TD-106`), JSON schemas, lossless unknown-data preservation, `LocalProjectStore` & web contract module (`contract.ts`) | Desktop Implemented & Integrated; Web contract library **Implemented** in Node tests, browser Studio UI project open/save **Not Yet Integrated** (`D-W1`, scheduled in Phase 2) |
| **A02–A07** | `WORLD` layout (`TD-107`, now fallback), Map/Terrain/Placement (`A03`), Players (`TD-108`), Rules (`TD-109`), Customize `MeshDraftKeeper` (`A06`), Play/Stop (`A07`) | Implemented & Integrated — **Manually Not Verified** |
| **A13, A14** | Babylon web World shell, terrain editing, Players/Rules, Action RPG 3D & Platformer 2.5D web profiles (`TD-110`), Playwright Chromium E2E (`TD-111`) | Implemented & Integrated — **Manually Not Verified** (visual refresh scheduled in V08) |
| **V00** | Reference protection (`evidence/ui/`), 12 desktop/web/runtime captures (`evidence/v00/`), command map, Intel Iris Xe render/perf baseline, `TD-112` & `TD-113` | **Owner Approved 2026-11-30** ([`reports/v00-visual-baseline-audit.md`](reports/v00-visual-baseline-audit.md)) |

---

## 3. Current Development Checkpoint

- **PP (Editor Prefab Placement, owner-approved 2026-12-09):** PP-1 built-in library, PP-2 Characters browser, PP-3 placement mode, PP-6 web turning: **Implemented & Integrated — Manually Not Verified** ([`reports/pp-prefab-placement.md`](reports/pp-prefab-placement.md)). PP-4 (18 library-only prefabs from licensed models in the repository) and PP-5 (`TD-117` NPC Behaviour) were approved and implemented on 2026-12-09, **Manually Not Verified**. PP-GHOST (mesh preview) and `PP-M01` (owner walkthrough) are open.

- **V01 (urGameForge Branded Shell & Responsive Workspaces — `TD-112`):** **Implemented & Integrated (2026-11-30)**, awaiting human interactive walkthrough ([`reports/v01-shell-and-branding.md`](reports/v01-shell-and-branding.md)).
- **Technical Debt Gate (`BUG-001`–`BUG-004`, `DEBT-001`, `DEBT-002`):** **Complete & Verified (2026-11-30)** ([`reports/technical-debt-and-teavm-verification.md`](reports/technical-debt-and-teavm-verification.md)).
- **V02 (Camera, Selection, Gizmos & Contextual Inspector):** **Implemented & Integrated — Manually Not Verified (2026-12-01)** ([`reports/v02-camera-selection-gizmos-inspector.md`](reports/v02-camera-selection-gizmos-inspector.md)); automated/visual baseline accepted by owner (human walkthrough `V02-M01`..`M06` remains open).
- **V03 (Terrain PBR Materials, World-Space Tiling & Surface Splatting — `TD-113`):** **Implemented & Integrated — Manually Not Verified (2026-12-01)** ([`reports/v03-terrain-pbr-splatting.md`](reports/v03-terrain-pbr-splatting.md)); automated/GPU/visual baseline accepted by owner (human walkthrough `V03-M01`..`M06` remains open).
  - Default `MEDIUM` quality satisfied the `<= 25%` performance budget (`9.51 ms` valley, `10.39 ms` landscape, `0` extra draw calls); optional `HIGH` exceeded 25% in V03 (`15.44 ms` valley, `13.87 ms` landscape) — default `MEDIUM` acceptance is explicitly distinguished from optional `HIGH` performance, keeping `MEDIUM` as default.
- **V04 (Lighting, Shadows, Sky & Atmosphere — `TD-113`):** **Implemented & Integrated — Manually Not Verified (2026-12-02)** ([`reports/v04-lighting-shadows-sky-atmosphere.md`](reports/v04-lighting-shadows-sky-atmosphere.md)); automated/GPU/performance/visual baseline accepted by owner (human walkthrough `V04-M01`..`M07` remains open).
- **V05 (Water, Shoreline & Waterfalls — `TD-113`):** **READY FOR OWNER ACCEPTANCE (Implemented & Integrated — Manually Not Verified, 2026-12-03)** ([`reports/v05-water-shoreline-waterfalls.md`](reports/v05-water-shoreline-waterfalls.md)).
  - Unified configurable `WaterBodyComponent`, 7 primary (`Lake` / `"Clear Lake"` alias, `Ocean`, `Tropical Shoreline`, `River`, `Mountain Stream`, `Pond`, `Murky Pond`) + 2 legacy `WaterPreset`s, `WaterShorelineMath` terrain depth/hole sampling, deterministic seamless `256×256` `WaterProceduralTextures` (zero downloads), `WaterPbrShader` extending `EnvironmentPbrShader` (ripples, directional flow, algebraic Fresnel sky/IBL reflection, shallow-to-deep blend, shoreline alpha/foam, simplified minimal-foam `LOW` path, `HIGH` caustics, zero per-frame CPU uploads), visual-only `WaterfallComponent` (#46) + `WaterfallPbrShader`/`WaterfallGpu`/`WaterfallParticles` (`LOW=0`, `MEDIUM<=64`, `HIGH<=128`), `Create` menu (`82` actions) + `STUDIO` `World Settings → Water` (with Duplicate/Delete) + `WaterGizmoRenderer`, and `engine-babylon` animated translucent fallback (`SceneBuilder.ts`/`ScenePlayer.ts`) verified via `2,728` Java passes / `0` fail / `1` skip across 24 modules, BabylonJS `570/570` (`0` TS errors), Playwright Chromium E2E `2/2`, Intel Iris Xe Editor Profiler (`+1.347 ms`, `+4` draws, `0` GL errors) & recorded runtime benchmarks, and 28 directly inspected visual/animation/WebGL captures (`evidence/v05/`).
- **V06 (Licensed Vegetation, Rocks, Buildings & Asset Browser):** **READY FOR OWNER ACCEPTANCE (Implemented & Integrated — Manually Not Verified, 2026-12-03)** ([`reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md`](reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md)); human walkthrough `V06-M01`..`M08` remains open. Details in [§4 V06](#v06).
- **V07 (Editable 64×64 Reference Valley & First-Run Gallery):** **ACCEPTED by the owner 2026-12-07** (delivery without the A08 audio work confirmed acceptable; earlier status: Implemented & Integrated — Manually Not Verified, verified 2026-12-06) ([`reports/v07-reference-valley-and-gallery.md`](reports/v07-reference-valley-and-gallery.md)); visual fixes `V07-002` done 2026-12-06 (§6.1 of the report); human walkthrough `V07-M01`..`M07` remains open.
  - Dependency note: V07 lists `A08`; only the existing Template Gallery part was used. V07 was implemented by an earlier, interrupted session; the owner should confirm retroactively that proceeding without the `A08` audio work was acceptable.
- **Editor View Repairs & Functional Verification (`EDT-003`, 2026-12-07):** **FIXED AND VERIFIED (Automated + Live GPU Captures)** ([`reports/editor-views-repairs-and-verification.md`](reports/editor-views-repairs-and-verification.md)):
  - Fix A: safe one-time `viewport_layout.json` `v1`→`v2` migration to Isometric (with `.v1.bak` & `.corrupt.bak` recovery, preserving user preferences and modern `v2` views).
  - Fix B: top `Scripts` tab opens UVSG `GraphEditorPanel` (with `Open Graph...` project picker) while `Console`/`Profiler` stay accessible on the bottom status bar.
  - Fix C: `New Level` card surfaced directly at the top of `Terrain` when no ground exists, without expanding `Map & Ground Options`.
  - End-to-end disposable-project workflows verified across Terrain, Objects, Buildings, Characters, Layers (including direct per-row visibility toggle; Layer Lock/Unlock recorded as `NOT IMPLEMENTED`, `EDT-004`), and Scripts (`2,755` Java passes, `0` failures across 24 modules; 7 live GPU screenshots in `evidence/editor-view-repairs/`).
- Next on the critical path: owner walkthrough and sign-off of **`V09`** and **`V10`** (`reports/v09-v10-human-acceptance.md`), the performance-budget decision (`V10-PERF-001`), and the stopped V10 evidence (`V10-EVID-001`); V07 and V08 also await owner acceptance.

---

## 4. Active & Mandatory Visual Transformation Track (`V01`–`V09`)

Inserted ahead of final Unified Alpha acceptance (`A20`). Every V-gate preserves all `A03`–`A15` functionality and requires automated tests + live captures + honest status reporting.

| Gate | Deliverable | Dependencies | Approval Gate | Current Status |
|---|---|---|---|---|
| **V00** | Reference audit, command map, render baseline, `TD-112` & `TD-113` | A00/A01 | Owner approval (Granted 2026-11-30) | **COMPLETE (Approved)** |
| **V01** | urGameForge branded shell & responsive workspaces (`TD-112`) | V00 (`TD-112`) | `TD-112` approved; human walkthrough pending | **IMPLEMENTED & INTEGRATED** |
| **V02** | Camera, selection, gizmos & contextual inspector | V01, A03/A04 | Human walkthrough pending (`V02-M01`..`M06`) | **IMPLEMENTED & INTEGRATED** |
| **V03** | Terrain geometry & tiled PBR material splatting (`TD-113`) | V02, A03/A11 | `TD-113` approved; default `MEDIUM` perf accepted (optional `HIGH` tracked separately); human walkthrough pending (`V03-M01`..`M06`) | **IMPLEMENTED & INTEGRATED** |
| **V04** | Lighting, shadows, sky & atmosphere (`TD-113`) | V03 | `TD-113` approved; CSM & SSAO deferred after Intel Iris Xe profiling; human walkthrough pending (`V04-M01`..`M07`) | **IMPLEMENTED & INTEGRATED** |
| **V05** | Water, shoreline blending & visual waterfalls (`TD-113`) | V03/V04 | `TD-113` approved; visual-only (no fluid solver); human walkthrough pending (`V05-M01`..`M08`) | **IMPLEMENTED & INTEGRATED** |
| **V06** | Licensed vegetation, rocks, buildings & asset browser | V02/V03 | Downloads (15 CC0-1.0 Poly Haven models) recorded in `assets/licenses/manifest.json`; human walkthrough pending (`V06-M01`..`M08`) | **IMPLEMENTED & INTEGRATED** |
| **V07** | Editable 64×64 reference valley & first-run gallery | V03–V06, A08 (gallery part; audio part not required, pending owner confirmation) Gallery entry, immutable original and end-to-end editing/Play/export verified by tests; human walkthrough pending (`V07-M01`..`M07`) | **IMPLEMENTED & INTEGRATED** |
| **V08** | Babylon web visual adaptation & bidirectional round trip | V01–V07, A12–A15 | Preserve `TD-106`/`TD-110`/`TD-111` | **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** ([report](reports/v08-babylon-web-studio-and-round-trip.md)) |
| **V09** | Visual, functional, performance & human acceptance | V01–V08 | **Owner visual & performance sign-off**; retires `WORLD` fallback only on sign-off | **PARTIAL — agent part done 2026-12-07; Manually Not Verified** ([report](reports/v09-visual-functional-performance-acceptance.md)) |
| **V10** | Release readiness & editor stabilisation (owner brief 2026-12-07) | V09 agent part | Project → Play workflow persists; crash-safe saves; performance compared with V09; owner checklist `V10-M01`..`M03` | **APPROVED by the owner 2026-12-07** ([report](reports/v10-release-readiness-editor-stabilisation.md), [human checklist](reports/v09-v10-human-acceptance.md)) |

### Detailed Acceptance Criteria (`V02`–`V09`)

#### <a id="v02"></a>V02 — Camera, Selection, Gizmos & Inspector
- Default sample camera is isometric orthographic with smooth orbit/pan/zoom, **Fit World**, and **Fit Selection**; Top, Perspective, and 2D modes remain available.
- Grid toggle and snapping controls operate independently.
- All 7 left-rail icons map cleanly to select, paint, sculpt, move, rotate, scale, and erase commands with clear active state and clean mode transitions.
- Right `Properties` inspector switches cleanly between active tool settings (brush size/strength/material) and selection details (transforms, ownership, components, Customize) with zero clipping — including resolving deferred V01 polish (`Brush Size` label/slider padding, compact `PlayersPanel` vertical stacking, single-pane viewport corner overlay tightening).
- One undo entry per gesture; camera, selection, and undo history preserved across workspace switches and Play/Stop.
- Tested with real input simulation and saved geometry assertions, not screenshots alone.

#### <a id="v03"></a>V03 — Terrain Geometry & Material Rendering (`TD-113`)
- Reuse existing `.terrain` representation and `TD-106` contract; any new fields optional and backward-compatible with `version: 1`.
- Replace flat vertex-colour terrain shading with world-space tiled PBR surface materials (albedo, normal, roughness for Grass, Dirt, Rock, Sand, Snow, Gravel), smooth splat blending, slope-driven rock cliff transitions, improved normals, and clear sculpt/paint brush preview.
- Preserve terrain Jolt heightfield collision (`TD-087`), paint weights, holes, paths, LOD, undo, and save/reopen; verify desktop↔web semantic round trip.
- Test steep slopes, chunk seams, brush boundaries, collision accuracy, and performance delta (`perfCompare`).

#### <a id="v04"></a>V04 — Lighting, Shadows, Sky & Atmosphere (`TD-113`)
- Audit existing `SceneRenderer3D`, `SkyLightComponent`, `ToneMappingComponent`, `AtmosphereRenderer`, and `AtmosphereComponent` web gap.
- Tune sunlit `AtmospherePreset`s, directional sunlight, ambient/IBL sky light, orthographic/isometric `ShadowBounds` stability, tone mapping, and distance fog.
- Quality presets (`RenderQuality3D`: `LOW`, `MEDIUM`, `HIGH`) must demonstrably alter measured render workload; propose optional SSAO only after profiling on owner Intel Iris Xe hardware.
- Compare same-camera before/after screenshots; document unsupported web effects explicitly with zero silent setting loss.

#### <a id="v05"></a>V05 — Water, Shoreline & Waterfall Rendering (`TD-113`)
- Upgrade editable water surfaces (`WaterBodyComponent` / terrain water) with depth-tinted shoreline blending, animated surface appearance, and subtle shore foam where supported within budget.
- Add editable waterfall visual asset/effect with bounded animation.
- Explicitly separate visual water from swimming/fluid physics (no fluid solver implied for Alpha).
- Test placement, resize, persistence, animation, terrain intersection, transparency/depth ordering, and graceful web degradation.

#### <a id="v06"></a>V06 — Licensed Vegetation, Rocks, Buildings & Asset Browser *(IMPLEMENTED — MANUALLY NOT VERIFIED, 2026-12-03)*
- Audited local licensed starter assets (`assets/thirdparty/`, `assets/licenses/manifest.json`; `7,459 → 7,549` entries, zero existing assets deleted) and acquired 15 verified CC0-1.0 1K glTF Poly Haven environmental models (`85` files, `57.19 MB`, incl. 5 authentic Namaqualand Southern African flora/rock scans) with full SHA-256 provenance.
- Upgraded `STUDIO` Asset Browser (`V06AssetCategory`, `AssetProvenanceDetails`, `AssetBrowserFilterModel`, `AssetBrowserPanel`, horizontal 3D `AssetPreviewWidget`, `ModelThumbnails.cancelPending()`) with Category Tree, Grid/List, Search, Type/License filters, Dedup toggle, pagination, orbit/zoom/Fit 3D preview, provenance details, and `Place in Scene` / `Scatter` actions.
- Enhanced bounded deterministic scatter (`seed`, `maxInstances <= 500`, `alignToTerrain`, V05 water avoidance, direct `.glb`/`.gltf`, `eraseMode`, single-step undo), authored 5 demonstration scenes (`assets/scenes/v06/`), and verified Java + BabylonJS Vitest & Playwright (`3/3`) with 15 inspected captures ([`reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md`](reports/v06-licensed-vegetation-rocks-buildings-asset-browser.md)); GPU instancing/LOD (`RND-002`) deferred to `V09` profiling; human walkthrough (`V06-M01`..`M08`) pending.

#### <a id="v07"></a>V07 — Editable Reference Valley & First-Run Gallery *(IMPLEMENTED — MANUALLY NOT VERIFIED, 2026-12-06)*
- Delivered: `assets/samples/reference-valley-64-3d.json` + `assets/terrains/ReferenceValley64.terrain` (generator `tools/make_reference_valley_64.py`), first gallery template with preview, `V07ReferenceValleyAndGalleryTest` (3), web interop (2) + Playwright (1), 9 captures ([`reports/v07-reference-valley-and-gallery.md`](reports/v07-reference-valley-and-gallery.md)).
- Author an original, fully editable `64 × 64` logical-map valley sample (mountains/cliffs, forest, grass, paths, houses, lake, island, waterfall) inspired by `urGameForge-target-2026-11-27.png` using licensed assets and real engine rendering (no baked image substitution).
- Include spawn point, terrain/object collisions, Action RPG + 3D profile, and an editable scenario objective (`TD-108`/`TD-109`).
- Expose in Template Gallery with immutable original (`Play Sample` and `Use as Template`).
- Verify terrain edit, house geometry `Customize` (3D Modeling), object ownership, rule edit, Play/Stop, save/reopen, and game export; preserve existing 2D/2.5D samples.

#### <a id="v08"></a>V08 — Babylon Web Visual Adaptation & Round Trip
- Adapt `engine-babylon` editor to match `TD-112` visual hierarchy, isometric camera ergonomics, and `TD-113` core terrain/material/water/asset appearance within WebGL capabilities.
- Responsive inspector/drawers and keyboard/pointer controls; preserve unsupported desktop features losslessly or refuse destructive save (`TD-106`).
- Run real Chromium Playwright canvas tests and bidirectional desktop↔web valley round-trip checks (terrain, materials, water, asset references, rules, Play profile); report visual parity gaps honestly.
- **Status (2026-12-06):** Implemented & Integrated — Manually Not Verified; see [`reports/v08-babylon-web-studio-and-round-trip.md`](reports/v08-babylon-web-studio-and-round-trip.md) for the parity gaps and the round trip's coverage.

#### <a id="v09"></a>V09 — Visual, Functional & Performance Acceptance
- Capture side-by-side desktop and web screenshots of the reference valley (same camera, empty project, terrain tool, object inspector, asset drawer, scenario controls, Play).
- Measure median & p95 frame times, memory, startup, and load time on owner hardware (aiming for 30+ FPS interactive at `1280x720` with scalable quality presets; obtain owner approval of final budgets); verify `1920x1080`, DPI scaling, and browser resize.
- Execute real human walkthrough: sculpt/paint, place/reposition assets, edit ownership/rules, `Customize`, Play/Stop, save/reopen, export/preview.
- Refresh `A09`/`A10`/`A13`–`A15` acceptance evidence; retire `WORLD` fallback only upon owner sign-off.
- **Status 2026-12-07:** agent part done; valid frame times measured in V10 (valley 23.35 ms mean / 39.77 ms p95 at `1280x720`); budgets, captures from Rules onward and the human walkthrough are open.

#### <a id="v10"></a>V10 — Release Readiness & Editor Stabilisation
- Stabilise the editor workflow from launch through new project, terrain, objects, properties, assets, Players/Rules, save, reopen and Play; scene/world save reliability; desktop/web consistency; performance compared with V09.
- **Status 2026-12-07:** implemented with automated tests (manifest save with `: * ? " < > |` in scene text, crash-safe scene and terrain writes, `V10EditorWorkflowTest`, issue #12 fixture refresh); evidence partial; owner checks `V10-M01`..`M03`. **Approved by the owner 2026-12-07.**
- **V10-003 (2026-12-07):** workspace persistence defects W-1..W-3 implemented and integrated with focused tests; owner check `V10-003-M` pending; Reset Workspace Layout (`V10-003-R`) implemented ([report](reports/v10-003-workspace-persistence.md)).
- **V10 approval (2026-12-07):** Owner approval given 2026-12-07 ("approve v10"). Individual results for the walkthrough `V10-M01`..`M03` were not recorded. Still open as follow-ups: `V10-PERF-001` (budgets and baseline), `V10-003-M` and `V10-OBS-001`.
- **V10 clean-machine validation (2026-12-07):** performance remeasured, desktop captures, web checks and full Java suite (2,804 / 0 failures) done ([report §9](reports/v10-release-readiness-editor-stabilisation.md)); web captures `v10-12`..`16` done after test-only assertion fixes; V10 evidence complete, human review pending.

---

### Visual Scripting Track (`VS-M1`–`VS-M12`, beside `V09`, `TD-114`)
- Owner's "Universal Visual Scripting and Multi-Language Compiler" specification (2026-12-06), built on the existing `.graph` stack. It runs beside `V09` and does not gate `A20`.
- `VS-M1` audit **done** ([report](reports/vs-m1-visual-scripting-audit.md)); `VS-M2` design **done, awaiting owner review** ([spec](specifications/uvsg-graph-v3.md), [report](reports/vs-m2-uvsg-design.md)); technical review **done**, verdict C — blocked by technical decisions ([report](reports/uvsg-v3-technical-review.md)); `VS-M3`..`VS-M12` **not started** (recommended next: owner decisions `VS-D1`..`VS-D5`, then `VS-M4`).

---

## 5. Outstanding Unified Alpha Milestones (`A08`–`A21`)

| ID | Deliverable | Dependencies | Status | Blockers / Notes |
|---|---|---|---|---|
| **A08** | Templates, Audio & Packaging | A06, A07, owner audio decision | **DEFERRED by the owner 2026-12-07** (no audio work) | Template gallery & Windows `jpackage` exist; blocked on owner audio decision (`M8.1` listening + `M8.5` legal/TD) & Linux/macOS host verification |
| **A09** | Desktop End-to-End Verification & Regression Suite | V07 (accepted), A08 (deferred by the owner) | **ACCEPTED by the owner 2026-12-07** ([`reports/a09-desktop-e2e-regression.md`](reports/a09-desktop-e2e-regression.md)): suite 2,804 / 0 failures; GPU smoke sweep of all 57 samples (runtime and editor Play) 112/114, then 114/114 after the authorised fixes of A09-D1 (High: unlit glTF + shadow map shader failure) and A09-D2 (Medium: unsaved mesh edits lost on close); new Play/Stop cycle test | Refreshed against V01–V07 shell & reference valley (4 pre-existing `dd39218` failures already resolved on 2026-11-30 under `GATE-002`) |
| **A10** | Desktop Performance & Human Acceptance | A09, V09 | **IN PROGRESS (authorised 2026-12-07)** | Performance investigation done ([`reports/a10-desktop-performance-investigation.md`](reports/a10-desktop-performance-investigation.md)): no per-frame regression under controlled conditions (the 19:00 figures were inflated by machine state); only terrain first-frame time regressed. Budget decided (`TD-115`: baseline re-recorded, valley ≤ 16.7 ms mean / 20 ms p95 at 1280 × 720). Open: V09 walkthrough, `A09-M01` |
| **A15** | Cross-Platform Desktop↔Web Journey | V08, A12–A14 | **READY FOR OWNER REVIEW (2026-12-08)** | Refreshed on the V07 valley ([`reports/alpha-a15-cross-platform-journey.md`](reports/alpha-a15-cross-platform-journey.md)): full contract journey vj1–vj4 (desktop → web terrain, owned object, rule → desktop geometry → web Play to victory), all passing; final project drawn in the desktop runtime and editor. Open: human walkthrough, web visual check, cloud limits (A16) |
| **A16** | UrConnex Cloud Persistence & Auth Integration (Project Storage Only) | Phase 1 & Phase 2 readiness (`A15`, `V09`, client seams, `D-W1`), external UrConnex OpenAPI (`TD-116`) | **BLOCKED (Phase 3)** | External UrConnex API specification & VPS staging required (`TD-116`); covers project storage only |
| **A17** | VPS GPU Offload / Streamed Desktop (`TD-037`) | Separate owner review (`TD-037` unapproved); creative GPU scheduling belongs solely to UCX-AI (Phase 5) | **BLOCKED / DEFERRED** | Never duplicate GPU scheduling in UrGameForge (`TD-116`); streamed desktop (`TD-037`) not required for Phases 1–4 |
| **A18** | Shared UrConnex-Facing AI Gateway & Read-Only Assistant | **Phases 1–4 Production Acceptance (`TD-116` Phase 5)**, external UrConnex AI contract | **DEFERRED TO PHASE 5 / BLOCKED** | Strict post-production gate (`TD-116`); single UrConnex-facing gateway adapter only; desktop `AI Assistant` stays disabled until Phase 5 |
| **A19** | Scoped AI Write Tools & Staging Inbox (Approval-Gated) | **Phase 5 (`A18`)** | **DEFERRED TO PHASE 5 / BLOCKED** | Builds on local `AgentTool`s & `EditorCommand` undo; generated assets must enter a staging inbox (never mutating `headRevision`) with default-deny provenance/rights checks (`TD-116`) |
| **A20** | Unified Alpha / Standalone Production Release Gate | `V09`, `A09`, `A10`, `A15`, owner decisions (`TD-116` Phases 1–2 / Phase 4) | **BLOCKED** | Final human sign-off, TeaVM decision (`GATE-001`), audio decision (`GATE-003`); **zero dependency on AI (`A18`/`A19`)** |
| **A21** | Remote Database Shared Asset Library (`urconnex-api`) | `A16`, explicit owner unpause (`TD-116` Direction 8) | **PAUSED / DEFERRED** | Explicitly paused by owner (`TD-116`); projects carry self-contained declared & bundled assets |

---

## 6. Future / Post-Alpha Development Commitments (`R4`, `R5`, `R8`, `R10` & Deferred Tracks)

Preserved from historical master roadmaps (`R0`–`R10`, `ALL_IN_ONE_STUDIO_ROADMAP.md`) so zero long-term commitments are silently lost:

- **Remaining Playable Genre/Mode Pairs (`R3b`):** 7 of 33 pairs are currently playable on desktop (2 on web); Racing + 3D and remaining genre slices are frozen until after Unified Alpha (`A20`).
- **Full RTS / Strategy & Campaigns (`R4`):** Multi-unit AI, diplomacy, economy, fog of war, campaign progression beyond Alpha's data-only ownership (`TD-108`) and bounded rules (`TD-109`).
- **Advanced Animation & Motion Capture (`R5`):** Motion capture input, blend trees, animation state machines, facial/eye/hair/clothing morphs for Character Creator (`TD-053`).
- **Full Audio Chain & Sound Authoring (`R8`, `MC.5`, `M3c.9`):** Human audio quality audit (`M8.1`), CC0 sound library (`M8.5`), full DAW-to-scene integration, audio scenario (`M3c.9`).
- **Full Editable Templates (`MT.8`, Appendix F5):** Bring every shipped template to `Fully Customizable` across 3D meshes, 2D sprites/vectors, audio, and scripts; acquire CC0 2D character sprite pack (`M3c.7` legal/download gate).
- **Advanced 3D & 2D Studio Features (`R7a`, `MC.3`):** UV editing, OpenRaster (`.ora`) format audit, `.ase` import, material graph editor, particle editor.
- **Full Autonomous AI Harness (`R10`):** End-to-end "Describe your game" generation & iterative playtesting beyond Alpha's bounded `A18`/`A19` slices.
- **Cross-Platform Native Packaging (`TD-047`, `M9.4`):** Native Linux & macOS `jpackage` builds, installer signing, and formal retirement or repair of `engine-web` (TeaVM).
- **Repository Hygiene:** Removal of legacy unbuilt `core/` and `lwjgl3/` template directories (requires explicit owner approval to delete tracked files); `generateAssetList` configuration-time I/O (`DEBT-001`) and legacy doc fixture migration (`DEBT-002`) completed on 2026-11-30.

---

## 7. Original Milestone Cross-Reference Mapping

| Legacy Track / Identifier | Unified Equivalent / Current Disposition |
|---|---|
| `Milestone 0`–`Milestone 9` (`docs/ROADMAP.md`, `docs/milestones/milestone-5..9`) | Completed foundational engine & editor phases (ECS, 2D Render, Gizmos, Assets, Undo, Scripting) |
| `Phase 9A`–`9E`, `Phase 10A`–`10E`, `Phase 11` | Completed Box2D physics, hierarchy hardening, and Material-style desktop shell |
| `Phase 12`–`20` (`docs/ALL_IN_ONE_STUDIO_ROADMAP.md`, `docs/milestones/phase-12b..20`) | Completed 3D PBR, Prefabs, Jolt 3D Physics, Visual Scripting, Animation, Packaging, Sculpting, Music Studio |
| `R0` (`M0.1`–`M0.5`) | Completed baseline stabilization & acceptance chain (`reports/m0-*`) |
| `R1` (`M1.1`–`M1.7`) & `R1b` (`M1b.1`–`M1b.7`) | Completed Template Gallery, Customize gateway (`TD-084`), World layout (`TD-085`); visual UX superseded by `V00`/`V01` (`TD-112`) |
| `UI M1`–`UI M8` | Completed Isometric view, drawers, `CLASSIC` layout (superseded by `TD-107` then `TD-112`), Asset Library (`TD-094`/`TD-095`) |
| `R2` (`M2.1`–`M2.5`), `R2b` (`M2b.1`–`M2b.7`) | Completed `.material` assets, CC0 starter pack, Object Palette, placed collision, asset support matrix; visual asset polish continues in `V06` |
| `R3` (`M3.1`–`M3.11`) | Completed terrain engine, collision, layers, holes, water, paths, scatter, LOD, web terrain; PBR terrain/lighting/water visuals continue in `V03`–`V05` (`TD-113`) |
| `R3b` (`M3b.1`–`M3b.7` slices 1–4) & `R3c` (`M3c.1`–`M3c.8`) | Completed 7 playable genre/mode pairs (`TD-088`, `TD-105`), owner journey regression; further genres deferred post-Alpha (`M3c.9` blocked by `A08`/audio) |
| `R6` (`M6.2`, `M6.4`) | Completed Post-Process Volumes (`TD-091`) & Grid Navigation (`TD-092`) |
| `R7a` (`M7a.1`–`M7a.6`), `MC.1`–`MC.4`, `MC.7`, `MP.1`, `MP.3`, `MT.8` | Completed static mesh editing (`TD-102`), 2D Studio/vector (`TD-104`), 2.5D hybrid sample, migration ledgers; `MC.5`/`MC.6` audio blocked by `A08` |
| `R9` (`M9.3`–`M9.6`) | Completed deterministic scene format (`TD-093`), Backend Matrix, Windows Perf Baselines, Profiler |
| `A00`–`A21` (`docs/milestone-roadmap.md` Rev 25 Nov 2026) | Active Unified Alpha track; `A02` default shell superseded by `V01` (`TD-112`, `WORLD` kept as fallback until `V09`); `V00`–`V09` inserted before `A20` |
| `V00`–`V09` (`docs/milestone-roadmap.md` Rev 27 Nov 2026) | **Active primary execution track** (`V00` approved, `V01`–`V06` implemented/integrated, `V07` next pending owner authorization) |

---

## 8. Final Production-Readiness Targets (Release Gate `A20` / `V09`)

1. **Visual Fidelity & Usability:** Owner sign-off on desktop & web captures of the `64 × 64` reference valley (`V07`) against `evidence/ui/urGameForge-target-2026-11-27.png`, with `>= 70%` viewport share (collapsed) and zero layout clipping across `1280x720`, `1920x1080`, and DPI scales.
2. **Interactive Performance:** Target 30+ FPS interactive on owner laptop (`Intel i7-1165G7` / `Intel Iris Xe`) at `1280x720` with scalable `RenderQuality3D` presets, backed by fresh `perfBaseline`/`perfCompare` measurements and zero unapproved regressions.
3. **Zero Unexplained Failures:** Full 24-module Java suite, Babylon Vitest suite, and Playwright Chromium E2E green (all 4 pre-existing `dd39218` audit/fixture failures reconciled with owner approval).
4. **Human Acceptance:** Completed hands-on walkthroughs for desktop authoring, Play/Stop, Customize, save/reopen, Windows export, and desktop↔web round trip.
5. **Legal & Governance Cleanliness:** Complete licence/attribution manifests (`assets/licenses/`), resolved TeaVM (`engine-web`) and audio (`A08`) owner decisions, and clean Git hygiene.
