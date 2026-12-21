# urGameForge (`gdx-unity`) — Current Project Status Analysis

- **Analysis Date:** 2026-12-15
- **Repository:** `gdx-unity` (**urGameForge**, formerly Forgeroom / GdxUnity; Java root package `io.github.ldev22live.gdxunity`)
- **Git Branch:** `phase-12-3d-foundation`
- **Verified Git HEAD:** `aa37a5b` (`UI advances`, 2026-12-14 08:29:23 +0200; parent `460ada3` `Interrupted`)
- **Working Tree:** `0` staged · `21` modified · `244` untracked (`265` total entries, preserved untouched; no Git write operations performed)
- **Active Strategic Framework:** `TD-116` Production-First 5-Phase Strategy (Approved 2026-12-08)
- **Unified Alpha Release Readiness (`A20`):** **NOT READY**

---

## 1. Executive Summary

urGameForge has a **large, feature-rich, and heavily unit/smoke-tested codebase** across both its desktop studio (Java 21 / LibGDX / LWJGL3 / Jolt 3D / Box2D) and web studio (TypeScript / Vite / Babylon.js / Jolt WASM / Planck.js). Over the past two weeks (2026-11-30 to 2026-12-14), implementation progressed rapidly through:

- The full Visual Transformation stack (`V00`–`V10`),
- Cross-platform project contract & valley journey verification (`A11`–`A15`),
- Desktop E2E regression & performance re-baselining (`A09`, `A10`, `TD-115`),
- Major usability and content upgrades (`PP` prefab placement & `TD-117` NPCs, `UI-MD3` Phases 1–5, `CART` cartoon asset library & `CART-003` morph-target safety, `TD-118` Test As, `TD-119`/`TD-120` 3D→2D Platformer genre conversion, `TD-121` movement-driven character animation), and
- Phase 1 desktop storage hardening (`PROD-003` `ProjectStore` seam, manifest rules, and Criterion 8 large-project save/reopen performance fix).

**Where the project actually stands right now:**
1. **Implementation is far ahead of human interactive verification.** Almost all recent work (`V02`–`V09`, `A15`, `PP`, `UI-MD3`, `CART`, `TD-118`–`TD-121`, `PROD-003`) is **Implemented & Integrated — Manually Not Verified**. Only `V00` (2026-11-30), `V01` (2026-12-10), `V07` (2026-12-07), `V10` (2026-12-07), and `A09` (2026-12-07, minus `A09-M01`) have owner sign-off.
2. **The primary critical-path gate is the Owner Acceptance Walkthrough for `V09` and `A15`** ([`consolidated-urgameforge/v09-a15-owner-acceptance-walkthrough.md`](consolidated-urgameforge/v09-a15-owner-acceptance-walkthrough.md) and [`consolidated-urgameforge/v09-a15-owner-execution-register.md`](consolidated-urgameforge/v09-a15-owner-execution-register.md)), where all manual checks are currently `NOT STARTED` (and 3 web project-save checks are `BLOCKED` on `D-W1`).
3. **The next major unstarted engineering milestone is Phase 2 `WEB-003`** (introducing `ProjectSource` and full browser UI `TD-106` project open/save in `engine-babylon` to close `D-W1`), which is gated on `V09`/`A15` review and explicit owner authorization.
4. **Web parity has accumulated recent drift** from desktop-only December 12–14 additions: `engine-babylon` has 3 pre-existing Vitest failures (from `TD-121` and `Valley.terrain` fixture drift), stale copies of the 4 upgraded cartoon samples, and no web runtime support yet for `CharacterAnimationComponent` (`TD-121`), `playAs` (`TD-118`), or `ParallaxLayerComponent` (`TD-119`).

---

## 2. Verified Architecture & Stack

Verified directly against [`settings.gradle`](../settings.gradle), [`gradle.properties`](../gradle.properties), and [`engine-babylon/package.json`](../engine-babylon/package.json):

| Area | Verified Repository State |
|---|---|
| **Desktop Engine & Editor** | **24 active Gradle subprojects** in `settings.gradle` (`engine-core`, `engine-scene`, `engine-render`, `engine-visualscript`, `engine-animation`, `engine-desktop`, `engine-web`, `engine-sculpt`, `engine-audio`, `engine-physics`, `engine-character`, `engine-sprite`, `engine-vector`, `engine-material`, `engine-terrain`, `editor-terrain`, `editor-core`, `editor-visualscript`, `editor-animation`, `editor-sculpt`, `editor-audio`, `editor-character`, `editor-sprite`, `editor-desktop`) |
| **Desktop Runtime Stack** | Java 21, Gradle wrapper 9.6.1, LibGDX `1.14.2`, LWJGL `3.3.3` (`backendLwjglVersion`), `gdx-gltf 2.3.0`, Box2D (2D), Jolt Physics via `jolt-jni 6.2.0` (3D), JUnit 5 + Mockito `5.14.2` |
| **Web Studio & Player (`engine-babylon`)** | Standalone TypeScript `^7.0.2`, Vite `^8.3.5`, `@babylonjs/core` & `@babylonjs/loaders` `^9.33.2`, `jolt-physics ^1.1.1` (WASM), `planck ^1.5.1` (2D), Vitest `^5.1.0`, Playwright `^1.65.1` |
| **TeaVM Web Module (`engine-web`)** | `gdx-teavm 1.6.2` — unit tests pass (`9/9`), **release JS build broken** (`GATE-001`, read-only diagnosis complete, repair awaiting owner decision; zero impact on `engine-babylon`) |
| **Unused / Leftover Directories** | `core/` and `lwjgl3/` (unbuilt gdx-liftoff leftovers; deletion blocked on explicit owner approval `DEBT-003`), plus an empty `engine-babylonjs/` directory at repo root |

---

## 3. Position on the Binding `TD-116` Five-Phase Strategy

| Phase | Scope | Current Status | Blocking / Remaining Items |
|---|---|---|---|
| **Phase 1 — Desktop Production Readiness** | Desktop editor (`STUDIO` shell), authoring workflows, `ProjectStore` seam (`PROD-003`), manifest rules (`G5`/`G6`/`G10`), crash-safe save, performance (`TD-115`), packaging, human acceptance | **NEAR COMPLETE — Awaiting Human Acceptance** | Owner walkthrough (`V09`, `A09-M01`, `V10-003-M`, `PROD-003` Criterion 7 UI save, `A15` desktop), `A08` audio gate (`GATE-003`), non-Windows `jpackage` (`PROD-001`) |
| **Phase 2 — Web Production Readiness** | `engine-babylon` Studio UI, `ProjectSource` seam, full browser `TD-106` project open/save (`D-W1`), web gameplay & parity | **IN PROGRESS — Core Web Studio Built; `WEB-003` Gated** | `WEB-003` (closes `D-W1` & `O1`), web `V09`/`A15` human check, resolving 3 Vitest failures & syncing cartoon samples / `TD-121` to web, `GATE-001` TeaVM decision |
| **Phase 3 — UrConnex Integration (`A16`)** | Cloud project storage (PostgreSQL + VPS `BlobStore`), auth, `RemoteProjectStore` / `UrConnexProjectSource`, `409` conflict handling (`A21` shared asset DB paused) | **BLOCKED (Not Started)** | Gated on Phases 1–2 acceptance + external UrConnex OpenAPI specification (`GATE-004`) |
| **Phase 4 — Production Verification (`A20`)** | End-to-end desktop↔web cloud interop, security, performance, backup/recovery, release sign-off (zero AI dependency) | **BLOCKED (Not Started)** | Gated on Phases 1–3 |
| **Phase 5 — Future AI Integration (`A18`/`A19`)** | Single UrConnex-facing AI gateway, staging inbox, provenance/redistribution enforcement, activating desktop `AI Assistant` | **DEFERRED / BLOCKED** | Strictly post-Phases 1–4 (`TD-116`); `ModelProviderRegistry` frozen; `AI Assistant` tab stays disabled |

---

## 4. Milestone & Feature Track Status

### 4.1 Visual Transformation Track (`V00`–`V10`)

| Milestone | Status | Key Notes |
|---|---|---|
| **V00** — Baseline Audit, `TD-112`/`TD-113` | **VERIFIED (Owner Approved 2026-11-30)** | Reference targets & 12 baseline captures locked |
| **V01** — urGameForge `STUDIO` Shell & Branding | **VALIDATED (Owner Accepted 2026-12-10)** | `WORLD` layout preserved as fallback until `V09` sign-off |
| **V02** — Camera, Selection, Gizmos & Inspector | **IMPLEMENTED — MANUALLY NOT VERIFIED** | Isometric zoom, Fit, independent Grid/Snap, 3D outlines, 7 captures |
| **V03** — Terrain PBR Splatting (`TD-113`) | **IMPLEMENTED — MANUALLY NOT VERIFIED** | 6-layer PBR splat, triplanar cliffs, brush falloff, `.terrain` v1 interop |
| **V04** — Lighting, Shadows, Sky & Atmosphere | **IMPLEMENTED — MANUALLY NOT VERIFIED** | Unified `EnvironmentPbrShader`, `SpotLight`, 5 presets, Time of Day, PCF shadows |
| **V05** — Water, Shoreline & Waterfalls | **IMPLEMENTED — MANUALLY NOT VERIFIED** | `WaterBodyComponent` (7+2 presets), visual-only `WaterfallComponent`, mist particles |
| **V06** — Licensed Assets & Asset Browser | **IMPLEMENTED — MANUALLY NOT VERIFIED** | 15 CC0-1.0 Poly Haven packs, 3D preview widget, provenance, bounded scatter, 5 scenes |
| **V07** — Editable 64×64 Reference Valley & Gallery | **ACCEPTED by Owner (2026-12-07); Walkthrough Open** | 75-entity valley, first gallery template, `V07-002` visual fixes applied (`V07-M01`..`M07` open) |
| **V08** — Babylon Web Studio & Round Trip | **IMPLEMENTED — MANUALLY NOT VERIFIED** | Web Studio default, splat terrain, sky/sun/ripples/Fresnel/waterfall spray & curtain foam (`V08-002`) |
| **V09** — Visual, Functional & Perf Acceptance | **PARTIAL — MANUALLY NOT VERIFIED** | Agent automation done; awaiting owner walkthrough (`V09-M01`..`M13`) & `WORLD` retirement decision |
| **V10** — Release Readiness & Stabilisation | **APPROVED by Owner (2026-12-07)** | `AtomicFiles`, Windows path fix, `V10-003` workspace persistence & reset (`V10-003-M` open) |

### 4.2 Unified Alpha Track (`A00`–`A21`)

- **Implemented & Integrated (Manually Not Verified):** `A00`–`A07`, `A11`–`A14` (shared `TD-106` contract, Players `TD-108`, Rules `TD-109`, Customize `MeshDraftKeeper`, Play/Stop, Babylon web authoring & Playwright E2E).
- **Accepted by Owner:** `A09` Desktop E2E & GPU 57-sample sweep `114/114` (2026-12-07; manual close-dialog check `A09-M01` open).
- **In Progress:** `A10` Desktop Performance & Human Acceptance (`TD-115` baseline approved 2026-12-07; awaiting `V09` walkthrough & `A09-M01`).
- **Ready for Owner Review:** `A15` Cross-Platform Valley Journey (`vj1`–`vj4` passing in automated desktop & web suites; browser UI project open/save blocked by `D-W1` until `WEB-003`).
- **Deferred / Blocked:** `A08` (audio listening & legal gate `GATE-003`, non-Windows packaging `PROD-001`), `A16` (Phase 3 UrConnex), `A17` (VPS GPU offload), `A18`/`A19` (Phase 5 AI), `A20` (Unified Alpha gate), `A21` (shared remote asset DB, paused).

### 4.3 Recent Feature & Hardening Work (2026-12-09 to 2026-12-14)

All items below are **Implemented & Integrated — Manually Not Verified** unless noted:

| Track / ID | Summary | Current Gap |
|---|---|---|
| **Prefab Placement (`PP-1`..`PP-6`, `TD-117`)** | Starter library copy-on-first-place, Characters thumbnail browser, `[`/`]` 15° rotation, footprint/overlap guard, 18 library prefabs, `NpcBehaviourComponent` (desktop & web) | Owner walkthrough `PP-M01`; optional ghost mesh (`PP-GHOST`) |
| **Editor UI Modernisation (`UI-MD3`)** | All 5 phases implemented (MD3 tokens, shared `PanelHeader`, inspector switches/foldables, asset browser cards/list, outlined menus with hover) | Human check in running editor |
| **Cartoon Assets (`CART-001`–`CART-006`)** | 61 archives catalogued, CC0 KayKit/Gobkit packs imported, Characters (230) & Buildings (109) drawers, `CART-003` morph-target guard (`>8` morph attrs / `>16` vertex attrs rejected cleanly), **371/372** prefab thumbnails generated, **5 samples upgraded** (`action-rpg-valley-3d`, `action-rpg-iso-25d`, `third-person-yard-3d`, `platformer-profile-3d`, `first-person-range-3d`) | Interactive play check; `CART-004` web sync confirmation; `Spawn Point.prefab` is sole non-drawable thumbnail exception |
| **Genre Switching & Conversion (`TD-118`–`TD-120`)** | `Test As` (`playAs`) 2D orthographic side-view over 3D worlds; native 3D→2D Platformer conversion (`converted/`, baked sprites, Box2D, `ParallaxLayerComponent`); Game Genre dropdown triggers conversion/original switch | Human keyboard play; no 2D→3D conversion; web does not read `playAs` or draw `ParallaxLayerComponent` |
| **Character Animation (`TD-121`)** | `CharacterAnimationComponent` + `CharacterAnimationStateMachine` + cross-fades (`Idle`/`Walk`/`Run`/`Jump`/`Fall`/`Land`/`Attack`/`Death`), Shift walk, F attack, 12 merged KayKit clips across 4 cartoon hero samples | Human visual check; web runtime does not play `CharacterAnimationComponent` and web sample copies are stale |
| **Desktop Storage & Perf (`PROD-003`)** | `ProjectStore` seam in `SceneFileController`, `TD-116` manifest rules (`G5`/`G6`/`G10`), and **Criterion 8 perf fix (2026-12-14)** cutting large-project (11,288 files) save from `61–95 s` to **`5.74–8.74 s`** (~16× faster/file) and reopen to **`5.86–8.75 s`** | Criterion 7 running-editor UI save check by owner |
| **Visual Scripting (`VS-M1`–`VS-M2`, `TD-114`)** | Audit & UVSG `.graph` v3 design + technical review completed (parallel track, does not block `A20`) | Verdict C: **Blocked on owner decisions `VS-D1`..`VS-D5`** before `VS-M4` |

---

## 5. Uncommitted Working Tree State (On Top of `aa37a5b`)

Commit `aa37a5b` (`UI advances`, 2026-12-14) committed `4,482` files covering the bulk of V02–V10, A09–A15, PP, UI-MD3, TD-118–TD-121, and cartoon asset packs. Sitting uncommitted on top of `aa37a5b` are **265 entries** (`21` modified, `244` untracked) from the 2026-12-14 sessions:

- **`PROD-003` Criterion 8 performance fix:** `AssetInventory.java`, `LocalProjectStore.java`, `ProjectPaths.java`, `LocalProjectStoreTest.java`, `ProjectContractTest.java`, plus reports `prod-003-criterion-7-verification-preflight.md` and `prod-003-criterion-8-performance-fix.md`.
- **`CART-003` & Cartoon Asset Completion:** `ModelAssets.java`, `ModelPreview.java`, `MorphTargetCompatibilityTest.java`, `CartoonSampleUpgradeTest.java`, `tools/make_cartoon_samples.py`, `tools/make_palette_thumbnails.py`, `assets/licenses/originals.json`, `assets/samples/{README.md,action-rpg-valley-3d.json,first-person-range-3d.json}`, `232` generated prefab `.png` thumbnails under `assets/prefabs/`, 5 after-screenshots in `evidence/cartoon-assets/`, and `docs/cartoon-asset-recovery-final-acceptance-report.md`.
- **Owner Acceptance Packs & Doc Updates:** `v09-a15-owner-acceptance-walkthrough.md`, `v09-a15-owner-execution-register.md`, `v09-a15-owner-acceptance-follow-up.md`, refreshed audit tables (`asset-support.tsv`, `asset-support-matrix.md`, `sample-asset-migration-inventory.md`, `feature-test-matrix.md`), and updated `project-status.md`, `todo-list.md`, `agent-handover.md`.

---

## 6. Verified Automated Test & Performance Baseline

*(Reported from the most recent recorded runs in authoritative reports; no new full test sweep was executed during this read-only status audit.)*

- **Full 24-Module Java Suite (last complete all-module run, 2026-12-08):** **2,824 tests** (`2,823` passed, `0` failures, `1` expected Windows POSIX skip).
- **Targeted Java Module Runs (2026-12-13 / 2026-12-14, post-`TD-121`, `CART-003`, `PROD-003`):**
  - `editor-core`: **765 / 0** (1 expected Windows POSIX skip)
  - `editor-desktop`: **310** (audit tables refreshed & 24/0 in normal mode; interop 8/0)
  - `engine-scene`: **293 / 0**
  - `engine-render`: **277 / 0** (incl. `MorphTargetCompatibilityTest` 4/0)
  - `engine-desktop`: **187 / 0** (incl. `CartoonSampleUpgradeTest`)
  - `editor-terrain`: **102 / 0**
  - *Note:* A fresh single-shot full `./gradlew test --continue` across all 24 modules has not been re-run since the 2026-12-13/14 additions (earlier runs were segmented due to low host RAM).
- **Web (`engine-babylon`, 2026-12-14):**
  - `tsc --noEmit`: **0 errors**
  - Vitest: **669 / 672 passed** — **3 pre-existing failures** caused by `TD-121` and `Valley.terrain` drift (0 regressions from `CART-003`).
  - Playwright Chromium E2E: last full clean-machine run **7/7 passed** (V10); latest targeted runs (`v05Water`, `v08Studio`) **2/2 passed** (2026-12-08).
- **Performance (`TD-115` Approved Baseline + `PROD-003` Benchmark):**
  - Reference Valley (`1280×720`, default `MEDIUM`, Intel Iris Xe, AC power): **`11.73 ms` mean / `14.68 ms` p95** vs approved budget **`≤ 16.7 ms` mean / `≤ 20.0 ms` p95** (`perfCompare` exit `0`).
  - Large-project save/reopen (`SaveBench.java`, 11,288 files): save **`5.74–8.74 s`**, reopen **`5.86–8.75 s`** (full SHA-256 verification intact).

---

## 7. Key Blockers, Open Defects & Pending Owner Decisions

1. **Human Interactive Acceptance (`V09`, `A15`, `A09-M01`, `V10-003-M`, `PROD-003` Criterion 7, `PP-M01`, `UI-MD3`, `TD-118`–`TD-121`):** Zero post-V01 milestones have completed hands-on owner walkthroughs. All checks in [`v09-a15-owner-execution-register.md`](consolidated-urgameforge/v09-a15-owner-execution-register.md) are `NOT STARTED`.
2. **Web Studio Project Open/Save Gap (`D-W1` → `WEB-003`):** `engine-babylon` implements `TD-106` in `contract.ts` (tested in Node), but the browser Studio UI cannot yet open/save multi-file `TD-106` projects.
3. **Web Parity & Stale Sample Drift:**
   - 3 Vitest failures in `engine-babylon` (`TD-121` / `Valley.terrain`).
   - Web copies of the 4 cartoon samples are stale, and web Play does not yet support `CharacterAnimationComponent` (`TD-121`), `playAs` (`TD-118`), or `ParallaxLayerComponent` (`TD-119`).
4. **External & Governance Gates Requiring Owner Decisions:**
   - `DEC-WORLD`: Retire or retain `TD-107` `WORLD` fallback layout upon `V09` sign-off.
   - `WEB-003`: Explicit go-ahead for Phase 2 Web `ProjectSource` & browser `TD-106` open/save.
   - `GATE-001`: Approve repair scope (or policy) for broken `engine-web` TeaVM release build.
   - `GATE-003`: `A08` audio listening (`M8.1`), legal policy (`M8.5`), and `TD-080`/`TD-086` review.
   - `VS-D1`..`VS-D5`: Decisions needed to unblock UVSG `.graph` v3 (`VS-M4`).
   - `GATE-004`: External UrConnex OpenAPI specification for Phase 3 (`A16`).
   - `DEBT-003`: Approval to delete unused `core/` and `lwjgl3/` template directories (and empty `engine-babylonjs/`).
   - `PROD-001`: Linux & macOS hosts needed for cross-OS `jpackage` validation and code signing.

---

## 8. Documentation vs. Repository Discrepancies Found

Per [`AGENTS.md`](../AGENTS.md) §0, discrepancies between authoritative documents and the live repository are reported here without silent alteration:

1. **Stale Git HEAD & Checkpoint Dates in Headers:** [`project-status.md`](consolidated-urgameforge/project-status.md) (lines 3–6), [`agent-handover.md`](consolidated-urgameforge/agent-handover.md) (§1), [`known-issues.md`](consolidated-urgameforge/known-issues.md) (line 3), and [`feature-matrix.md`](consolidated-urgameforge/feature-matrix.md) (line 3) still list **Checkpoint Date `2026-12-08`** and **HEAD `460ada3` (`Interrupted`)**, whereas actual Git HEAD is **`aa37a5b` (`UI advances`, 2026-12-14)**.
2. **Stale Open Checkboxes in [`todo-list.md`](consolidated-urgameforge/todo-list.md):**
   - `CART-003` (line 479) is still marked `OPEN` even though it was fixed and verified on 2026-12-14 (`MorphTargetCompatibilityTest` 4/0 + 60-frame `OfficeLady.glb` GPU smoke).
   - `CART-006` (line 487) still says *"233 thumbnails not rendered"*, whereas 232/233 were generated on 2026-12-14 (`371/372` covered; `Spawn Point.prefab` documented exception).
   - `UI-MD3` (line 496) still says *"Phases 2, 3, 4, 5 not started"* directly underneath line 495 which states all 5 phases are implemented.
   - `V07-002` (line 330) has checkbox `[x]` and says *"Done 2026-12-06"* while its Status field still says `NOT STARTED`.
3. **Duplicate `A10` Row in [`project-status.md`](consolidated-urgameforge/project-status.md):** Lines 255 and 256 both list `A10` (line 255 as `IN PROGRESS`, line 256 as a stale `NOT STARTED` row).
4. **Header Range Drift in [`technical-decisions.md`](consolidated-urgameforge/technical-decisions.md):** Title states `TD-001`–`TD-119`, while the document contains approved records through **`TD-121`** (and `README.md` still says `TD-001`–`TD-116`).
5. **Empty `engine-babylonjs/` Directory:** Exists at repository root alongside active `engine-babylon/` and is not documented in `architecture.md`.

---

## 9. Recommended Immediate Next Steps

1. **Execute the Owner Walkthrough (`V09` & `A15` + `PROD-003` Criterion 7)** using [`consolidated-urgameforge/v09-a15-owner-acceptance-walkthrough.md`](consolidated-urgameforge/v09-a15-owner-acceptance-walkthrough.md) and record results in [`consolidated-urgameforge/v09-a15-owner-execution-register.md`](consolidated-urgameforge/v09-a15-owner-execution-register.md).
2. **Run one clean full-repo verification sweep** (`./gradlew test --continue` + `engine-babylon` `npm test`) once ≥ 4 GB RAM is free, and decide whether to commit the 2026-12-14 working tree (`PROD-003` Criterion 8, `CART-003`, thumbnails, sample upgrades).
3. **Reconcile the 3 `engine-babylon` Vitest failures & stale cartoon sample copies** (and decide web support scope for `TD-121` `CharacterAnimationComponent`).
4. **Authorize Phase 2 `WEB-003`** (`ProjectSource` abstraction + browser Studio `TD-106` project open/save to close `D-W1`) once `V09`/`A15` review is complete.
5. **Clean up the minor doc drifts listed in §8** in the next authorized documentation pass.
