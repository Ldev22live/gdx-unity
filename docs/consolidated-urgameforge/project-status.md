# urGameForge — Authoritative Project Status

- **Checkpoint Date:** 2026-11-30
- **Repository:** `C:\Users\lorean.devries\Documents\playground\gdx-unity`
- **Git Branch:** `phase-12-3d-foundation`
- **Git HEAD:** `dd39218` (`New Version work`, 2026-11-29) — uncommitted V00/V01 implementation and documentation consolidation exist in the working tree (no commits made without owner authorization)
- **Active Track:** Visual Transformation Track (`V00`–`V09`, mandatory before Unified Alpha `A20`)
- **Current Checkpoint:** **V01 Implemented & Integrated** (awaiting human walkthrough); **Next Authorized Implementation Milestone: V02**
- **Unified Alpha Release Readiness (`A20`):** **NOT READY**

---

## 1. Status Vocabulary (Binding)

| Term | Exact Meaning |
|---|---|
| **VERIFIED** | Implemented, integrated, automated tests pass, **and** interactively validated by a human on the target platform |
| **IMPLEMENTED** | Source code exists and automated tests pass |
| **MANUALLY NOT VERIFIED** | Automated tests and/or agent-captured still screenshots passed, but a human has not interactively tested mouse/keyboard/audio/resize flows |
| **PARTIAL** | Only a subset of milestone deliverables is built or verified |
| **BLOCKED** | Cannot proceed due to a verified technical, legal, external-contract, or owner-approval dependency |
| **NOT STARTED** | No implementation exists for this milestone's new deliverables |
| **DEFERRED** | Explicitly postponed to a later milestone or post-Alpha |
| **SUPERSEDED** | Replaced by a later owner-approved decision or milestone |

---

## 2. Current Checkpoint Verification (V01 — 2026-11-30)

Verified directly against repository source, Gradle XML reports, Vitest/Playwright output, and live screenshots (no implementation source code changed since the V01 report):

- **V00 Audit:** **APPROVED** by owner on 2026-11-30 ([`reports/v00-visual-baseline-audit.md`](reports/v00-visual-baseline-audit.md)).
- **`TD-112` (urGameForge Studio Shell):** **APPROVED** by owner on 2026-11-30.
- **`TD-113` (PBR Terrain Splatting, Lighting & Shoreline Water for V03–V05):** **APPROVED** by owner on 2026-11-30.
- **V01 Implementation:** **IMPLEMENTED / INTEGRATED — MANUALLY NOT VERIFIED** ([`reports/v01-shell-and-branding.md`](reports/v01-shell-and-branding.md)):
  - `WorldShell.Style.STUDIO` is the default desktop layout (`workspace_layout_studio.json`).
  - `TD-107` `WORLD` layout remains selectable via `Settings → Panels → Switch Studio / World Layout` and `GDXUNITY_EDITOR_LAYOUT=world` until `V09` sign-off.
  - Visible `urGameForge` branding implemented in window title and header; Java packages (`io.github.ldev22live.gdxunity`) and file schemas unchanged.
  - Header carries logo, `urGameForge / <world>`, `Create`, `Undo`, `Redo`, `Save`, prominent green circular `Play` / red `Stop`, and `Project | Settings`.
  - Top workspace bar carries `Terrain`, `Objects`, `Buildings`, `Characters`, `Assets`, `Layers`, `Scripts`, honestly disabled `AI Assistant` (`A18`/`A19` pending), and `Isometric` camera dropdown.
  - Left contextual tool rail has 7 focused icons (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`).
  - Right `Properties` panel uses compact `LevelPalette` (`SelectBox` tool dropdown, responsive sliders, 4-column `Material` swatch grid, collapsible `Map & Ground Options`), one-click header collapse (`×`), horizontal-scroll disabled, and collapsible `World Settings` with `General`, `Players` (`TD-108`), and `Rules` (`TD-109`) sub-tabs.
  - Bottom status bar shares `PanelLayout` state (`Assets | Layers | Console` + `Properties` mode + live map size + `Saved ✓` / `Unsaved ●`); pointer-enter hover isolation clears viewport hover previews over UI chrome/drawers.
  - All 78 registered editor actions accounted for in `ActionInventoryTest` (zero newly unreachable actions).
  - Live desktop smoke captures (5/5 exit `0`, `0` Output Log errors, visually inspected in [`evidence/v01/`](evidence/v01/)):
    - `1280x720` collapsed (`Properties:off`): **`79.0%`** viewport share (`>= 70%` target met)
    - `1280x720` expanded (`Terrain:Paint`): **`59.4%`**, zero horizontal overflow
    - `1920x1080` expanded (`Terrain:Paint`, `1920x1055` client): **`66.0%`**, zero horizontal overflow
    - `1280x720` `Players` (`action-rpg-valley-3d.json`): **`59.4%`**
    - `1280x720` `WORLD` fallback: **`84.7%`**

---

## 3. Verified Automated Test Baseline

| Suite | Scope | Passed | Failed | Errors | Skipped | Status |
|---|---|---:|---:|---:|---:|---|
| `editor-core` (post-V01) | 98+ test suites | **672** | **0** | 0 | 1 *(Linux-only POSIX skip on Windows)* | **PASS** |
| `editor-desktop` (post-V01) | 57 test suites | **225** | **4** *(pre-existing `dd39218`)* | 0 | 0 | **4 PRE-EXISTING FAILURES (0 V01 regressions)** |
| Remaining 22 Java modules (HEAD `dd39218`) | 269 test suites | **1,773** | **0** | 0 | 0 | **PASS** *(23/24 Gradle modules green; `engine-web` unit tests pass, TeaVM release build broken)* |
| **Total Java (24 modules, post-V01)** | **424 test suites** | **2,670** | **4** *(pre-existing)* | **0** | **1** | **2,675 total tests** |
| `engine-babylon` Vitest (HEAD `dd39218`) | 50 test files | **567** | **0** | 0 | 0 | **PASS** (`tsc --noEmit` 0 errors) |
| `engine-babylon` Playwright E2E (HEAD `dd39218`) | 1 Chromium WebGL spec | **1** | **0** | 0 | 0 | **PASS** |

**Four pre-existing `dd39218` failures in `editor-desktop`** (caused by raw `.fbx`/source asset deletions committed in `dd39218` without regenerating audit tables/fixtures; NOT caused by V01):
1. `AssetSupportMatrixTest.shouldCallTheRefreshedValleysKenneyModelsWorkingOnTheWebAndTheirSourceFormatsNot`
2. `AssetSupportMatrixTest.shouldKeepTheRecordedMatrixUpToDate`
3. `SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate`
4. `JourneyInteropTest.stepJ1DesktopSavesTheJourneyProjectsFirstRevision`

---

## 4. Milestone Status Summary

### Visual Transformation Track (`V00`–`V09`)

| Milestone | Status | Notes |
|---|---|---|
| **V00** — Audit, command map, render baseline, `TD-112`/`TD-113` | **VERIFIED (Owner Approved 2026-11-30)** | References in `evidence/ui/`, 12 captures in `evidence/v00/`, report in `reports/v00-visual-baseline-audit.md` |
| **V01** — urGameForge branded shell & responsive workspaces | **IMPLEMENTED — MANUALLY NOT VERIFIED** | Default `STUDIO` layout + `WORLD` fallback; 5 live captures; human walkthrough pending |
| **V02** — Camera, selection, gizmos & inspector | **NOT STARTED (Next)** | Ready to begin on owner authorization |
| **V03** — Terrain geometry & PBR material splatting (`TD-113`) | **NOT STARTED** | Depends on V02 (`TD-113` approved) |
| **V04** — Lighting, shadows, sky & atmosphere (`TD-113`) | **NOT STARTED** | Depends on V03 (`TD-113` approved) |
| **V05** — Water, shoreline & waterfalls (`TD-113`) | **NOT STARTED** | Depends on V03/V04 (`TD-113` approved) |
| **V06** — Licensed vegetation, rocks, buildings & asset browser | **NOT STARTED** | Depends on V02/V03 |
| **V07** — Editable 64×64 reference valley & first-run gallery | **NOT STARTED** | Depends on V03–V06, A08 |
| **V08** — Babylon web visual adaptation & round trip | **NOT STARTED** | Depends on V01–V07, A12–A15 |
| **V09** — Visual, functional & performance acceptance | **NOT STARTED** | Final visual gate before A20; includes human sign-off |

### Unified Alpha Track (`A00`–`A21`)

| Milestone(s) | Status | Notes |
|---|---|---|
| **A00, A01** — Baseline & initial UX audit | **IMPLEMENTED** (A01 visual target superseded by V00/`TD-112`) | Evidence preserved |
| **A11, A12** — Shared project contract (`TD-106`) & adapters | **IMPLEMENTED — MANUALLY NOT VERIFIED** | Schemas, fixtures, `LocalProjectStore`, lossless preservation passing |
| **A02** — World shell (`TD-107`) | **SUPERSEDED AS DEFAULT** (retained as fallback until V09) | Superseded by `TD-112` / V01 |
| **A03–A07** — Map/terrain/placement, Players (`TD-108`), Rules (`TD-109`), Customize (`MeshDraftKeeper`), Play/Stop | **IMPLEMENTED — MANUALLY NOT VERIFIED** | Integrated into both `STUDIO` (V01) and `WORLD` fallback |
| **A13, A14** — Web World shell & Web authoring (`TD-110`, `TD-111`) | **IMPLEMENTED — MANUALLY NOT VERIFIED** | Automated Vitest + Playwright E2E passing; visual refresh scheduled in V08 |
| **A15** — Cross-platform desktop↔web journey | **PARTIAL** | Automated journey tests built (`JourneyInteropTest` has 1 pre-existing `dd39218` byte-drift failure); human browser/desktop round trip & V08 refresh pending |
| **A08** — Templates, Audio & Packaging | **BLOCKED / PARTIAL** | Template gallery & Windows packaging exist; blocked on owner audio decision (`M8.1`/`M8.5`) and non-Windows host testing |
| **A09, A10** — Desktop E2E verification, regression, perf & human acceptance | **NOT STARTED / DEFERRED TO V09** | Must be refreshed against the V01–V07 shell & valley |
| **A16, A17, A18, A19** — UrConnex persistence, VPS GPU jobs, UDX AI | **BLOCKED** | External UrConnex / VPS / UDX contracts & infrastructure required |
| **A20** — Unified Alpha release gate | **BLOCKED** | Requires V09 + A09/A10 + A15 + human acceptance |
| **A21** — Remote database asset storage | **DEFERRED / PAUSED** | Explicitly paused by owner; bundled offline starter assets remain primary |
