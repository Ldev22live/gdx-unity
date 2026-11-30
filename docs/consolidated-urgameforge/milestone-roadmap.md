# urGameForge — Unified Milestone Roadmap

**Authoritative Roadmap:** Reconciles the 27 November 2026 visual transformation roadmap (`V00`–`V09`), the Unified Alpha roadmap (`A00`–`A21`), and all historical engine/studio tracks (`Phase 0`–`20`, `R0`–`R10`, `M0`–`M9`, `MC`, `MP`, `MT`, `UI M1`–`M8`, `M7a`) into one authoritative dependency path without discarding any unique requirement.

---

## 1. Project Objectives

1. Deliver **urGameForge** as an offline-capable, world-first 2D/2.5D/3D desktop game authoring studio (`Java 21 / LibGDX`) paired with a streamlined Babylon.js web creator and player (`engine-babylon`) sharing the lossless `TD-106` project contract.
2. Achieve the owner-approved 2026-11-27 visual and ergonomic target ([`evidence/ui/urGameForge-target-2026-11-27.png`](evidence/ui/urGameForge-target-2026-11-27.png), SHA-256 `1784a9c497b07eea02e2a5d7896f3bdce9aebb0a037e5589348265c49cbfdf88`) across shell (`TD-112`), camera/gizmos (`V02`), tiled PBR terrain (`TD-113`/`V03`), sunlit lighting (`V04`), shoreline water & waterfalls (`V05`), licensed assets (`V06`), editable reference valley (`V07`), web adaptation (`V08`), and visual/performance/human acceptance (`V09`).
3. Preserve all implemented engine and Alpha functionality (44 serialized components, Jolt 3D + Box2D 2D physics, 7 desktop / 2 web Play profiles, scenario Players `TD-108` & Rules `TD-109`, Customize `MeshDraftKeeper`, 3D Modeling, 2D Studio, Character Creator, Music Studio, Visual Scripting, local Asset Library, Windows packaging).
4. Gate unified Alpha release (`A20`) strictly on passing `V09`, refreshed `A09`/`A10`/`A13`–`A15`, and real human acceptance testing.

---

## 2. Completed Milestone Summary

| Track / ID | Summary | Verification State |
|---|---|---|
| **Phases 0–11** (Core ECS, 2D Render, Gizmos, Undo, Scripting, Box2D, Editor Shell) | Engine lifecycle, UUID ECS, transforms, JSON v1 serialization, 2D rendering/picking/gizmos, Play Mode isolation, Java/Kotlin scripting, Box2D 2D physics | Implemented & Integrated (automated tests passing; Phase 11A desktop visual check recorded) |
| **Phases 12–20** (3D PBR, Prefabs, Jolt 3D Physics, Visual Scripting, Animation, Packaging, Sculpting, Music Studio, Web Player) | `gdx-gltf` PBR + shadows + IBL + tone mapping (`TD-030`/`TD-032`), prefabs (`TD-027`), Jolt 3D physics + scripts + characters + rigs + joints + mesh colliders (`TD-028`, `TD-048`–`TD-052`), `.graph` visual scripts (`TD-029`, `TD-068`–`TD-072`), Timeline & Character Creator (`TD-031`, `TD-053`, `TD-056`), Windows `jpackage` & runtime (`TD-033`–`TD-035`, `TD-046`), Sculpting (`TD-038`, `TD-062`), Music Studio (`TD-040`, `TD-043`, `TD-061`, `TD-074`–`TD-075`), Babylon.js web player + Jolt WASM (`TD-041`, `TD-059`, `TD-064`), 2D Studio & Vector (`TD-066`, `TD-104`) | Implemented & Integrated — **Manually Not Verified** by human walkthrough |
| **R0, R2, R2b, R3, R3b (7 pairs), R3c (1–8), R6 (6.2, 6.4), R7a (1–6), R9 (9.3–9.6), UI M1–M8, MC (1–4, 7)** | Materials (`TD-081`), Terrain/Level Editor/Holes/Water/Paths/Scatter/LOD (`TD-082`–`TD-089`, `TD-096`–`TD-098`), Sky/Weather/Water Bodies (`TD-090`), Post-Process (`TD-091`), Navigation (`TD-092`), Deterministic Scene Text Format (`TD-093`), Asset Library (Kenney, Poly Haven, ambientCG, `TD-094`–`TD-095`, `TD-103`), Editable Static Mesh & 3D Modeling (`TD-102`, `M7a.1`–`6`), 7 Play Profiles (`TD-088`, `TD-105`), Backend Matrix (`M9.4`), Perf Baselines (`M9.5`), Profiler (`M9.6`) | Implemented & Integrated — **Manually Not Verified** |
| **A00, A01** | Baseline & initial UX audits | Completed (A01 visual direction superseded by V00/`TD-112`) |
| **A11, A12** | Shared project contract (`TD-106`), JSON schemas, lossless unknown-data preservation, `LocalProjectStore` & web adapters | Implemented & Integrated (automated tests green) |
| **A02–A07** | `WORLD` layout (`TD-107`, now fallback), Map/Terrain/Placement (`A03`), Players (`TD-108`), Rules (`TD-109`), Customize `MeshDraftKeeper` (`A06`), Play/Stop (`A07`) | Implemented & Integrated — **Manually Not Verified** |
| **A13, A14** | Babylon web World shell, terrain editing, Players/Rules, Action RPG 3D & Platformer 2.5D web profiles (`TD-110`), Playwright Chromium E2E (`TD-111`) | Implemented & Integrated — **Manually Not Verified** (visual refresh scheduled in V08) |
| **V00** | Reference protection (`evidence/ui/`), 12 desktop/web/runtime captures (`evidence/v00/`), command map, Intel Iris Xe render/perf baseline, `TD-112` & `TD-113` | **Owner Approved 2026-11-30** ([`reports/v00-visual-baseline-audit.md`](reports/v00-visual-baseline-audit.md)) |

---

## 3. Current Development Checkpoint

- **V01 (urGameForge Branded Shell & Responsive Workspaces — `TD-112`):** **Implemented & Integrated (2026-11-30)**, awaiting human interactive walkthrough ([`reports/v01-shell-and-branding.md`](reports/v01-shell-and-branding.md)).
  - `STUDIO` layout is default (`79.0%` collapsed viewport share at `1280x720`, `0` horizontal overflow); `WORLD` (`TD-107`) remains selectable fallback until `V09`.
  - Next authorized milestone on the critical path: **`V02`**.

---

## 4. Active & Mandatory Visual Transformation Track (`V01`–`V09`)

Inserted ahead of final Unified Alpha acceptance (`A20`). Every V-gate preserves all `A03`–`A15` functionality and requires automated tests + live captures + honest status reporting.

| Gate | Deliverable | Dependencies | Approval Gate | Current Status |
|---|---|---|---|---|
| **V00** | Reference audit, command map, render baseline, `TD-112` & `TD-113` | A00/A01 | Owner approval (Granted 2026-11-30) | **COMPLETE (Approved)** |
| **V01** | urGameForge branded shell & responsive workspaces (`TD-112`) | V00 (`TD-112`) | `TD-112` approved; human walkthrough pending | **IMPLEMENTED & INTEGRATED** |
| **V02** | Camera, selection, gizmos & contextual inspector | V01, A03/A04 | Standard milestone review | **NOT STARTED (Next)** |
| **V03** | Terrain geometry & tiled PBR material splatting (`TD-113`) | V02, A03/A11 | `TD-113` approved; texture provenance if new packs added | **NOT STARTED** |
| **V04** | Lighting, shadows, sky & atmosphere (`TD-113`) | V03 | `TD-113` approved; SSAO gated on profiling | **NOT STARTED** |
| **V05** | Water, shoreline blending & visual waterfalls (`TD-113`) | V03/V04 | `TD-113` approved | **NOT STARTED** |
| **V06** | Licensed vegetation, rocks, buildings & asset browser | V02/V03 | Legal/owner approval required before any new downloads | **NOT STARTED** |
| **V07** | Editable 64×64 reference valley & first-run gallery | V03–V06, A08 | Template gallery & immutability verified | **NOT STARTED** |
| **V08** | Babylon web visual adaptation & bidirectional round trip | V01–V07, A12–A15 | Preserve `TD-106`/`TD-110`/`TD-111` | **NOT STARTED** |
| **V09** | Visual, functional, performance & human acceptance | V01–V08 | **Owner visual & performance sign-off**; retires `WORLD` fallback only on sign-off | **NOT STARTED** |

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

#### <a id="v06"></a>V06 — Licensed Vegetation, Rocks, Buildings & Asset Browser
- Audit local licensed starter assets (`assets/thirdparty/`, `assets/licenses/manifest.json`) for cohesive trees, rocks, houses, foliage, and characters.
- Searchable thumbnail library, category filters, placement ghost, rotate/scale controls, deterministic seeded scatter with single-step undo, and instancing/LOD where measurements justify.
- Preserve individual editable entity instances, stable IDs, collisions, and source provenance; **no unapproved asset downloads** and no proprietary game art.
- Test missing-asset reporting, cache behavior, licence manifest verification, selection, and save/reopen.

#### <a id="v07"></a>V07 — Editable Reference Valley & First-Run Gallery
- Author an original, fully editable `64 × 64` logical-map valley sample (mountains/cliffs, forest, grass, paths, houses, lake, island, waterfall) inspired by `urGameForge-target-2026-11-27.png` using licensed assets and real engine rendering (no baked image substitution).
- Include spawn point, terrain/object collisions, Action RPG + 3D profile, and an editable scenario objective (`TD-108`/`TD-109`).
- Expose in Template Gallery with immutable original (`Play Sample` and `Use as Template`).
- Verify terrain edit, house geometry `Customize` (3D Modeling), object ownership, rule edit, Play/Stop, save/reopen, and game export; preserve existing 2D/2.5D samples.

#### <a id="v08"></a>V08 — Babylon Web Visual Adaptation & Round Trip
- Adapt `engine-babylon` editor to match `TD-112` visual hierarchy, isometric camera ergonomics, and `TD-113` core terrain/material/water/asset appearance within WebGL capabilities.
- Responsive inspector/drawers and keyboard/pointer controls; preserve unsupported desktop features losslessly or refuse destructive save (`TD-106`).
- Run real Chromium Playwright canvas tests and bidirectional desktop↔web valley round-trip checks (terrain, materials, water, asset references, rules, Play profile); report visual parity gaps honestly.

#### <a id="v09"></a>V09 — Visual, Functional & Performance Acceptance
- Capture side-by-side desktop and web screenshots of the reference valley (same camera, empty project, terrain tool, object inspector, asset drawer, scenario controls, Play).
- Measure median & p95 frame times, memory, startup, and load time on owner hardware (aiming for 30+ FPS interactive at `1280x720` with scalable quality presets; obtain owner approval of final budgets); verify `1920x1080`, DPI scaling, and browser resize.
- Execute real human walkthrough: sculpt/paint, place/reposition assets, edit ownership/rules, `Customize`, Play/Stop, save/reopen, export/preview.
- Refresh `A09`/`A10`/`A13`–`A15` acceptance evidence; retire `WORLD` fallback only upon owner sign-off.

---

## 5. Outstanding Unified Alpha Milestones (`A08`–`A21`)

| ID | Deliverable | Dependencies | Status | Blockers / Notes |
|---|---|---|---|---|
| **A08** | Templates, Audio & Packaging | A06, A07, owner audio decision | **PARTIAL / BLOCKED** | Template gallery & Windows `jpackage` exist; blocked on owner audio decision (`M8.1` listening + `M8.5` legal/TD) & Linux/macOS host verification |
| **A09** | Desktop End-to-End Verification & Regression Suite | V07, A08 | **NOT STARTED** | Refreshed against V01–V07 shell & reference valley; resolves/audits 4 pre-existing `dd39218` failures with owner approval |
| **A10** | Desktop Performance & Human Acceptance | A09, V09 | **NOT STARTED** | Combined with V09 human walkthrough & perf budgets |
| **A15** | Cross-Platform Desktop↔Web Journey | V08, A12–A14 | **PARTIAL** | Automated tests exist (1 pre-existing `dd39218` byte-drift failure in `JourneyInteropTest`); refresh against V07 valley & V08 web shell |
| **A16** | UrConnex Cloud Persistence & Auth Integration | A12, A15, external UrConnex API | **BLOCKED** | External UrConnex API contract & live service contract required |
| **A17** | VPS GPU Offload / Async Jobs | A16, external VPS contract | **BLOCKED** | External VPS contract & security review required |
| **A18** | Shared AI Gateway & Read-Only Assistant | A16, external UDX AI contract | **BLOCKED** | External UDX/UCX AI contract required; desktop `AI Assistant` tab stays disabled until ready |
| **A19** | Scoped AI Write Tools (Approval-Gated) | A18 | **BLOCKED** | Depends on A18; builds on existing 14 `AgentTool`s & `EditorCommand` approval gate |
| **A20** | Unified Alpha Release Gate | V09, A09, A10, A15, owner decisions | **BLOCKED** | Final human sign-off, TeaVM retirement decision, audio decision |
| **A21** | Remote Database Asset Storage (`urconnex-api`) | A16, owner unpause | **PAUSED / DEFERRED** | Explicitly paused by owner; bundled offline starter assets remain primary |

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
- **Repository Hygiene:** Removal of legacy unbuilt `core/` and `lwjgl3/` template directories (requires explicit owner approval to delete tracked files); fix configuration-time `generateAssetList` I/O loop in `build.gradle`.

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
| `V00`–`V09` (`docs/milestone-roadmap.md` Rev 27 Nov 2026) | **Active primary execution track** (`V00` approved, `V01` implemented/integrated, `V02` next) |

---

## 8. Final Production-Readiness Targets (Release Gate `A20` / `V09`)

1. **Visual Fidelity & Usability:** Owner sign-off on desktop & web captures of the `64 × 64` reference valley (`V07`) against `evidence/ui/urGameForge-target-2026-11-27.png`, with `>= 70%` viewport share (collapsed) and zero layout clipping across `1280x720`, `1920x1080`, and DPI scales.
2. **Interactive Performance:** Target 30+ FPS interactive on owner laptop (`Intel i7-1165G7` / `Intel Iris Xe`) at `1280x720` with scalable `RenderQuality3D` presets, backed by fresh `perfBaseline`/`perfCompare` measurements and zero unapproved regressions.
3. **Zero Unexplained Failures:** Full 24-module Java suite, Babylon Vitest suite, and Playwright Chromium E2E green (all 4 pre-existing `dd39218` audit/fixture failures reconciled with owner approval).
4. **Human Acceptance:** Completed hands-on walkthroughs for desktop authoring, Play/Stop, Customize, save/reopen, Windows export, and desktop↔web round trip.
5. **Legal & Governance Cleanliness:** Complete licence/attribution manifests (`assets/licenses/`), resolved TeaVM (`engine-web`) and audio (`A08`) owner decisions, and clean Git hygiene.
