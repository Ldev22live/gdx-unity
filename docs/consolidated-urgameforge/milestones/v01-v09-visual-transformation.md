# Visual Transformation Track (`V01`–`V09`) — Operational Specification

Quick operational guide for executing the active visual transformation milestones against [`../evidence/ui/urGameForge-target-2026-11-27.png`](../evidence/ui/urGameForge-target-2026-11-27.png) under approved decisions **`TD-112`** and **`TD-113`**. Full dependency and acceptance context lives in [`../milestone-roadmap.md`](../milestone-roadmap.md) §4.

## Milestone Sequence & Primary Target Modules

| Milestone | Scope | Primary Modules | Binding TDs | Status |
|---|---|---|---|---|
| **V01** | Branded `urGameForge` `STUDIO` shell, 7-icon rail, zero-overflow `Properties`, shared drawers, `WORLD` fallback | `editor-core`, `editor-desktop` | `TD-112`, `TD-107` | Implemented & Integrated ([report](../reports/v01-shell-and-branding.md)) |
| **V02** | Isometric orthographic camera ergonomics, Fit World/Selection, independent grid/snapping, 7-tool flows, contextual inspector & V01 polish | `editor-core`, `editor-terrain`, `editor-desktop` | `TD-016`, `TD-039`, `TD-112` | Implemented & Integrated ([report](../reports/v02-camera-selection-gizmos-inspector.md)) |
| **V03** | World-space tiled PBR terrain splatting (albedo/normal/roughness, slope rock cliffs, normals, brush preview) | `engine-terrain`, `engine-render`, `editor-terrain` | `TD-113`, `TD-082`, `TD-087`, `TD-089` | **Next** (requires owner authorization) |
| **V04** | Sunlit `AtmospherePreset`s, `SkyLightComponent`, `ShadowBounds` stability, measurable `RenderQuality3D` presets, optional SSAO study | `engine-scene`, `engine-render` | `TD-113`, `TD-032`, `TD-090`, `TD-091` | Planned |
| **V05** | Depth-tinted shoreline water, animated ripples/foam, editable bounded visual waterfall | `engine-scene`, `engine-render`, `editor-terrain` | `TD-113`, `TD-090` | Planned |
| **V06** | Cohesive licensed starter vegetation/rocks/houses, searchable thumbnails, placement ghost, deterministic seeded scatter, measured instancing/LOD | `editor-core`, `editor-terrain`, `engine-render`, `editor-desktop` | `TD-094`, `TD-095`, `TD-096`, `TD-097`, `TD-103` | Planned |
| **V07** | Original editable `64 × 64` reference valley sample in Template Gallery (`Play Sample` & `Use as Template`) with Action RPG + 3D & scenario objective | `assets/samples/`, `editor-core`, `editor-desktop` | `TD-086`, `TD-088`, `TD-108`, `TD-109` | Planned |
| **V08** | Babylon.js web shell, camera, terrain/water/asset adaptation & bidirectional Chromium round trip | `engine-babylon` | `TD-106`, `TD-110`, `TD-111`, `TD-112`, `TD-113` | Planned |
| **V09** | Side-by-side desktop/web captures, Intel Iris Xe perf budgets (aim 30+ FPS at `1280x720`), human walkthrough, `A09`/`A10`/`A13`–`A15` refresh | All desktop & web modules | `TD-112` (retires `WORLD` fallback on sign-off) | Planned |

## Mandatory Per-Milestone Evidence

1. Headless/integration automated tests (zero regressions; pre-existing `dd39218` failures explicitly separated).
2. Live desktop (`1280x720` & `1920x1080`) and/or Chromium screenshots stored under `docs/consolidated-urgameforge/evidence/<vNN>/` and visually inspected.
3. Milestone report written to `docs/consolidated-urgameforge/reports/<vNN>-<topic>.md` with explicit manual checklist (`Manually Not Verified` until a human runs it).
4. Updates to `project-status.md`, `todo-list.md`, `milestone-roadmap.md`, `feature-matrix.md`, and `agent-handover.md`.
