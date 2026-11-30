# urGameForge — Unified AI Agent Handover

**Single shared handover for all coding agents** (Antigravity, Claude Code, Codex, Windsurf, and future agents). Do not create separate per-agent handover documents. Update this file and [`todo-list.md`](todo-list.md) after every milestone or meaningful implementation change.

---

## 1. Project & Repository Snapshot

| Field | Value |
|---|---|
| **Project Name** | **urGameForge** (formerly Forgeroom / GdxUnity; root package `io.github.ldev22live.gdxunity` unchanged) |
| **Repository Location** | `C:\Users\lorean.devries\Documents\playground\gdx-unity` |
| **Active Git Branch** | `phase-12-3d-foundation` |
| **Current Git HEAD** | `dd39218` (`New Version work`, 2026-11-29) |
| **Last Updated** | 2026-11-30 (Documentation Consolidation & Legacy Cleanup complete after `V01`) |
| **Current Milestone** | **V01** — Implemented & Integrated (awaiting human walkthrough) |
| **Next Actionable Task** | **V02 — Camera, selection, gizmos and inspector** (`V02-001`..`V02-007` in [`todo-list.md`](todo-list.md), pending owner go-ahead) |

---

## 2. Uncommitted Working-Tree State (Preserve Untouched)

No `git add`, `git commit`, or `git push` has been performed (per `AGENTS.md` §3). The working tree currently contains:
1. **V01 Implementation (approved `TD-112`, tested & visually verified):**
   - `editor-core`: `WorldShell.java`, `EditorDrawers.java`, `PanelLayout.java`, `SceneFileController.java` + updated tests (`WorldShellTest`, `EditorDrawersTest`, `SceneFileControllerTest`).
   - `editor-desktop`: `EditorApplication.java`, `EditorLauncher.java`, `EditorSkinFactory.java`, `PropertiesPanel.java`, `LevelPalette.java` + new `StudioShellLayoutTest.java`.
2. **Documentation Consolidation (2026-11-30):**
   - Authoritative documentation established in `docs/consolidated-urgameforge/`; obsolete legacy docs safely backed up (outside active docs) and removed; test-bound compatibility files retained in `docs/` (`documentation-migration.md` §2); `AGENTS.md`, `README.md`, and `.windsurf/workflows/*` updated to point here.
3. **Pre-existing / External Files Left Untouched:**
   - `docs/reports/alpha-a14/world-shell-1280x720-placed.png` (Playwright E2E side-effect).
   - Unrelated UrConnex docs (`UCX-AI-roadmap.md`, `urconnex-ai-agent-roadmap.md`, `docs/urconnex-milestone-roadmap.md`, `docs/prompts/urconnex.txt`) untouched per strict project separation (`AGENTS.md` §2).

---

## 3. Completed Work & Last Verified Checkpoint

- **Historical Foundations (Claude Code, Codex, Windsurf):** 24 Gradle modules + `engine-babylon` Babylon.js web editor/player; 44 serialized components; Box2D 2D + Jolt 3D physics (JNI & WASM); `gdx-gltf` PBR rendering; Prefabs; Terrain/Level Editor/Holes/Paths/Scatter/LOD; 7 desktop & 2 web Genre Play Profiles (`TD-088`, `TD-110`); 3D Modeling (`.mesh`, `MeshDraftKeeper`); 2D Studio + Vector (`TD-104`); Animation + MakeHuman CC0 Character Creator; Music Studio; Visual Scripting; Local/Online CC0 Asset Library (`TD-094`/`TD-095`); Windows `jpackage`; Shared `TD-106` contract (`A11`/`A12`); Scenario Players (`TD-108`) & Rules (`TD-109`); Playwright Chromium E2E (`TD-111`).
- **V00 Audit (Antigravity, Owner Approved 2026-11-30):** Reference PNGs verified (`evidence/ui/`), 12 desktop/web/runtime captures (`evidence/v00/`), command map, Intel Iris Xe perf baseline, and **`TD-112` & `TD-113` approved by owner**.
- **V01 Shell & Branding (Antigravity, 2026-11-30):** Implemented default `STUDIO` layout (`urGameForge` branding, circular Play/Stop, 7-icon rail, disabled `AI Assistant` tab, zero-overflow compact `Properties`/`LevelPalette`, `World Settings` General/Players/Rules, shared `Assets | Layers | Console` + `Saved ✓`, hover isolation, `WORLD` fallback preserved). 5 live desktop smoke captures passed with 0 errors (`79.0%` collapsed viewport share at `1280x720`).
- **Documentation Consolidation (Antigravity, 2026-11-30):** Unified all roadmaps, status, vision, architecture, 113 TDs, TODOs, evidence, and handover into `docs/consolidated-urgameforge/` with full migration traceability.

---

## 4. Current Test Baseline

- **Java (`editor-core` + `editor-desktop` post-V01 + 22 modules at `dd39218`):** **2,675 total tests** — **2,670 passed**, **0 errors**, **1 expected Windows skip**, **4 pre-existing `dd39218` failures** in `editor-desktop` (`AssetSupportMatrixTest` ×2, `SampleInventoryTest` ×1, `JourneyInteropTest` ×1; see [`known-issues.md`](known-issues.md) §1).
- **Web (`engine-babylon`):** `tsc --noEmit` (0 errors), Vitest **567/567**, Playwright Chromium E2E **1/1**.
- **Live Desktop Smoke Captures (V01):** **5/5 exit 0**, 0 Output Log errors.

---

## 5. Binding Approved Technical Decisions (Quick Reference)

- **`TD-112` (Approved 2026-11-30):** `STUDIO` shell is default; `WORLD` (`TD-107`) stays selectable fallback until `V09` sign-off; visible UI rebrand to `urGameForge` only (no package/schema rename).
- **`TD-113` (Approved 2026-11-30):** Governs `V03` tiled PBR terrain splatting, `V04` sunlit lighting/shadows/quality presets, and `V05` depth-tinted shoreline water & visual waterfalls (backward-compatible `.terrain` v1).
- **`TD-106` / `TD-108` / `TD-109` / `TD-110` / `TD-111`:** Shared contract & lossless preservation, Players/ownership, deterministic Rules, 2 web Play profiles, dev-only Playwright E2E.
- Full 113-entry register: [`technical-decisions.md`](technical-decisions.md).

---

## 6. Known Blockers & Operations Requiring Owner Approval

1. **Human Interactive Acceptance (`V01-M01`..`M07`, `V09`, `A02`–`A15`):** No human desktop/browser walkthrough has been executed yet.
2. **Pre-existing `dd39218` Failures (`BUG-001`–`BUG-004`) & `build.gradle` `generateAssetList` Fix (`DEBT-001`):** Awaiting owner approval to regenerate stale audit tables/fixtures and wrap `generateAssetList` in `doLast`.
3. **Owner Decisions Pending (`GATE-001`–`GATE-005`):**
   - Authorize starting **`V02`** implementation.
   - Retire or repair broken `engine-web` (TeaVM).
   - Approve `A08` audio scope (`M8.1` listening + `M8.5` legal/TD) & review `TD-080` / `TD-086`.
   - External contracts for `A16` (UrConnex), `A17` (VPS), `A18`/`A19` (UDX AI), `A21` (paused remote DB).
4. **Always Requires Explicit Owner Approval:** Git staging/commits/pushes/branch changes, adding/removing Gradle modules or `core/`/`lwjgl3/`, dependency upgrades, asset downloads, changing approved `TD-xxx` records, and deployments.

---

## 7. Mandatory Startup Procedure for Next Agent

1. Read [`AGENTS.md`](../../AGENTS.md)
2. Read [`README.md`](README.md)
3. Read [`project-status.md`](project-status.md)
4. Read [`todo-list.md`](todo-list.md)
5. Read this file ([`agent-handover.md`](agent-handover.md))
6. Read the target milestone section in [`milestone-roadmap.md`](milestone-roadmap.md) (next: `#v02`) and applicable decisions in [`technical-decisions.md`](technical-decisions.md)
7. Execute the highest-priority authorized task, verify with tests + live captures, update `todo-list.md`, `project-status.md`, `feature-matrix.md`, and `agent-handover.md`, write the milestone report in `reports/`, and stop for review.
