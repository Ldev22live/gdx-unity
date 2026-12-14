# urGameForge — Technical Debt Verification & Read-Only TeaVM Investigation Report

- **Date:** 2026-11-30 *(Re-verified: 2026-12-01 with all audit-update env vars unset)*
- **Repository:** `C:\Users\lorean.devries\Documents\playground\gdx-unity`
- **Git Branch:** `phase-12-3d-foundation`
- **Starting / Ending Git HEAD (This Continuation):** `460ada3` (`Interrupted`, child of owner commits `739c8db` `Consolidated documents` and `dd39218` `New Version work`) — no commits, staging, pushes, resets, or stashes performed by the agent (`AGENTS.md` §3).
- **Authorized Scope:** Documentation reconciliation, `GATE-002` (`BUG-001`–`BUG-004`), `DEBT-001`, `DEBT-002`, and read-only `GATE-001` TeaVM (`engine-web`) failure diagnosis (do not retire TeaVM).

---

## 1. Documentation Reconciliation Results

Before making code changes, the consolidated documentation state (`docs/consolidated-urgameforge/`) was verified directly against the repository filesystem:

| Check | Result | Evidence |
|---|---|---|
| Reported 88 authoritative files (pre-`DEBT-002`) | **VERIFIED (88)** | Exact file count in `docs/consolidated-urgameforge/` before migrating `DEBT-002` fixtures and adding V02 captures/reports. |
| Reported 50 outstanding TODO items (pre-work) | **VERIFIED (50 unchecked / 0 checked)** | Counted all `- [ ]` entries in [`todo-list.md`](../todo-list.md); `V01-M01`..`V01-M07` and `TST-001` remained unchecked. |
| Milestone count reconciliation | **RECONCILED** | Visual track `V00`–`V09` (10 milestones: 1 approved `V00`, 1 implemented `V01`, 8 previously not started → `V02` now implemented, 7 not started `V03`–`V09`); Unified Alpha `A00`–`A21` (22 milestones: 12 implemented/superseded, 10 outstanding `A08`–`A10`, `A15`–`A21`); Post-Alpha deferred tracks (9 tracks in [`milestone-roadmap.md`](../milestone-roadmap.md) §6); all historical IDs traceable in [`milestone-roadmap.md`](../milestone-roadmap.md) §7. |
| Retained legacy compatibility files (pre-`DEBT-002`) | **VERIFIED (21 + 3 UrConnex)** | `21` documented compatibility fixtures in `docs/` + `3` out-of-scope UrConnex files (`docs/urconnex-milestone-roadmap.md`, `docs/prompts/urconnex.txt`, `docs/reports/migration-to-urconnex-report.md`) left untouched per `AGENTS.md` §2. |
| Pre-deletion documentation backup | **VERIFIED RECOVERABLE** | External backup directory contains **599 files** (`docs-backup-2026-11-30`). |
| Broken relative markdown links in consolidated docs | **FIXED** | Repaired relative links in [`specifications/contracts/capability-matrix.md`](../specifications/contracts/capability-matrix.md), [`evidence/licenses/asset-attribution.md`](../evidence/licenses/asset-attribution.md), and [`evidence/licenses/THIRD_PARTY_ASSETS.md`](../evidence/licenses/THIRD_PARTY_ASSETS.md). |

---

## 2. `BUG-001` through `BUG-004` — Investigation & Verification

Each pre-existing `dd39218` failure was investigated to root cause before modifying code or fixtures. No assertions were weakened, no tests were disabled, and no deleted raw source assets were restored.

| ID | Failing Test | Root Cause Classification | Original Failing Assertion | Fix Applied & Files Modified | Final Normal-Mode Result (no `GDXUNITY_UPDATE_AUDIT`) |
|---|---|---|---|---|---|
| **`BUG-001`** | `AssetSupportMatrixTest.shouldCallTheRefreshedValleysKenneyModelsWorkingOnTheWebAndTheirSourceFormatsNot` | **Stale test assumption** after intentional asset cleanup in `dd39218` | `NoSuchElementException`: test searched `realRows` for a `.fbx` file under `assets/`, but commit `dd39218` deleted all 737 `.fbx` source files (part of 2,712 removed raw source files: `737 .fbx`, `658 .stl`, `658 .dae`, `329 .obj`, `329 .mtl`, `1 colormap.png`). Meanwhile **816** `.obj`/`.mtl` files (`408 .obj`, `408 .mtl` under `assets/kenney_building-kit/Models/OBJ format/`) still ship in `assets/`. | Updated [`AssetSupportMatrixTest.java`](../../../editor-desktop/src/test/java/io/github/ldev22live/gdxunity/editor/desktop/audit/AssetSupportMatrixTest.java) to assert that remaining shipped source-format files in `realRows` still classify as `Status.NO` on both desktop and web, **and** explicitly verify `.fbx` classification (`Status.NO` / `Status.NO`) via an isolated `@TempDir` fixture without restoring deleted `.fbx` assets. | **PASS** (`AssetSupportMatrixTest` **6/6**) |
| **`BUG-002`** | `AssetSupportMatrixTest.shouldKeepTheRecordedMatrixUpToDate` | **Stale audit documentation** | Recorded `asset-support.tsv` and `ASSET_SUPPORT_MATRIX.md` differed from current `assets/` by **exactly 2,712 removed rows** (`0` added rows), matching `dd39218` 1-for-1. | Migrated outputs to [`evidence/migration/asset-support.tsv`](../evidence/migration/asset-support.tsv) and [`specifications/asset-support-matrix.md`](../specifications/asset-support-matrix.md), regenerated with `GDXUNITY_UPDATE_AUDIT=1`, then unset the flag and verified in normal mode. | **PASS** (`AssetSupportMatrixTest` **6/6**) |
| **`BUG-003`** | `SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate` | **Stale audit documentation** | Recorded `sample-asset-migration-inventory.md` differed from current `assets/models/` by **exactly 987 removed `.dae`/`.fbx`/`.mtl`/`.obj`/`.stl` rows** (`0` new rows, `0` non-source drift; all 56 sample scenes load with `0` missing files). | Migrated report to [`reports/sample-asset-migration-inventory.md`](sample-asset-migration-inventory.md), updated [`SampleInventoryTest.java`](../../../editor-desktop/src/test/java/io/github/ldev22live/gdxunity/editor/desktop/audit/SampleInventoryTest.java), regenerated with `GDXUNITY_UPDATE_AUDIT=1`, then verified in normal mode without the env var. | **PASS** (`SampleInventoryTest` **10/10**) |
| **`BUG-004`** | `JourneyInteropTest.stepJ1DesktopSavesTheJourneyProjectsFirstRevision` | **ACTUAL `editor-core` IMPLEMENTATION BUG** (non-deterministic `Set.of` iteration order) | `project-manifest.json` bytes drifted unpredictably across JVM runs (~50% failure rate): `capabilities.required` alternated between `["scene/1", "preserve-unknown/1", "scenario/1", "ownership/1"]` and other permutations because `CapabilityPolicy.requiredAfterSave` iterated directly over an immutable `Set<String>` returned by `Set.of(...)` (`CapabilityPolicy.java:89-93`). | Fixed [`CapabilityPolicy.java`](../../../editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/project/contract/CapabilityPolicy.java) to preserve existing `current` ordering while sorting newly added capability IDs deterministically (`added.stream().sorted().forEach(out::add)`). Added regression test `shouldOrderNewlyAddedCapabilitiesDeterministicallyRegardlessOfSetOrder` in [`ProjectContractTest.java`](../../../editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/project/contract/ProjectContractTest.java). Committed golden fixture `fixtures/contract-v1/interop/j1-desktop/project-manifest.json` was **preserved untouched**. | **PASS** (`ProjectContractTest` **10/10**, `JourneyInteropTest` **2/2**) |

---

## 3. `DEBT-001` — Gradle `generateAssetList` Lifecycle Correction

- **Problem:** Root `build.gradle` previously scanned `assets/` and rewrote `assets/assets.txt` during Gradle **configuration** inside `subprojects { ... }`, causing 24 redundant filesystem walks per invocation (~10 minutes overhead) and forcing `-x generateAssetList` workarounds.
- **Fix Applied ([`build.gradle`](../../../build.gradle)):**
  - Replaced configuration-time I/O with a single root `:generateAssetList` task executing inside `doLast { ... }`.
  - Declared `inputs.files(fileTree(assetsFolder) { exclude 'assets.txt' })` and `outputs.file(assetsFile)` for Gradle incremental UP-TO-DATE checks.
  - Kept subproject `generateAssetList` tasks delegating via `dependsOn rootProject.tasks.named('generateAssetList')` so existing task wiring (`processResources`, etc.) remains backward-compatible.
- **Verification Invariants (Observed Directly on `assets/assets.txt`):**
  - Entry count: **7,459** entries.
  - Uniqueness: **7,459** unique entries (**0** duplicates).
  - Path separators: **0** backslashes (`\`); all relative paths use forward slashes (`/`).
  - Self-exclusion: **0** occurrences of `assets.txt`.
  - Deterministic ordering: verified ordinal-sorted (`True`).
  - No configuration-time regeneration: `assets/assets.txt` `mtime` remained unchanged (`11/30/2026 22:07:01`) across a subsequent full 8-module `cleanTest test` Gradle run executed **without** `-x generateAssetList` and **without** `GDXUNITY_UPDATE_AUDIT`.
  - Repeated execution determinism & timing:
    - Command: `.\gradlew.bat :generateAssetList --rerun-tasks --offline --max-workers=1 --console=plain`
    - Result: **`BUILD SUCCESSFUL`** (exit `0`; `46s` on warm run, ~`162s` on fresh cold daemonless rerun — down from ~10 minutes configuration-time overhead)
    - SHA-256 identical across repeated executions: `86A1BC99D557757AFAFBB989942B7241D1363C1C7BC2823975142BAED1EC2D3F`.

---

## 4. `DEBT-002` — Legacy Compatibility Fixture Migration

All **21** legacy `docs/...` compatibility fixtures were migrated into `docs/consolidated-urgameforge/`, all **11** dependent test, build, and E2E files were updated, every dependent test suite was verified green in normal mode, and all **21** obsolete copies plus empty legacy directories (`docs/migration`, `docs/performance`, `docs/reports/alpha-a14`, `docs/reports/m2b-6`, `docs/reports/mp-3`) were removed.

- **Migrated Locations (21 files):**
  - `specifications/`: `feature-test-matrix.md`, `backend-support-matrix.md`, `asset-support-matrix.md`, `web-ui-ux-spec.md`
  - `reports/`: `world-first-ux-audit.md`, `sample-asset-migration-inventory.md`, `fully-editable-template-audit.md`
  - `evidence/migration/`: `asset-support.tsv`, `sample-migrations.json` (internal screenshot & performance TSV references updated)
  - `evidence/performance/`: `baseline-windows.tsv`, `m2b-6-performance.tsv`, `m3-10-performance.tsv`, `mp-3-performance.tsv`
  - `evidence/m2b-6/`: `after-runtime.png`, `before-runtime.png`
  - `evidence/mp-3/`: `platformer-2d.png`, `platformer-profile-25d.png`, `platformer-profile-terrain-25d.png`, `platformer-tiles-2d.png`
  - `evidence/alpha-a14/`: `world-shell-1280x720-placed.png`, `play-1280x720-rule-message.png` (verified byte-identical to legacy copies before deleting obsolete files)
- **Updated Dependent Code/Build/E2E Files (11 files):**
  1. `editor-desktop/.../EditabilityAuditTest.java`
  2. `editor-desktop/.../TemplateMatrixTest.java`
  3. `editor-desktop/.../AssetSupportMatrixTest.java`
  4. `editor-desktop/.../SampleInventoryTest.java`
  5. `editor-desktop/.../SampleMigrationsTest.java`
  6. `editor-desktop/.../TemplateAuditTest.java`
  7. `editor-desktop/.../ActionInventoryTest.java`
  8. `editor-desktop/.../WebUxContractTest.java`
  9. `engine-desktop/.../BackendSupportMatrixTest.java`
  10. `engine-desktop/build.gradle`
  11. `engine-babylon/e2e/worldJourney.spec.ts`
- **Remaining Legacy Files in `docs/` Outside `docs/consolidated-urgameforge/`:**
  - **0** urGameForge compatibility files remain.
  - Only **3** unrelated UrConnex files remain untouched per `AGENTS.md` §2 (`docs/urconnex-milestone-roadmap.md`, `docs/prompts/urconnex.txt`, `docs/reports/migration-to-urconnex-report.md`).
- Full migration ledger updated in [`documentation-migration.md`](../documentation-migration.md).

---

## 5. `GATE-001` — Read-Only TeaVM (`engine-web`) Build Failure Investigation

Per owner instruction, this investigation was strictly **read-only**; TeaVM was **not** retired and no `engine-web` source code was modified.

### Commands Executed
1. `.\gradlew.bat :engine-web:gdx_teavm_web_js_release_build --offline --max-workers=1 --console=plain` → **Exit 1**
2. `.\gradlew.bat :engine-web:gdx_teavm_web_js_release_compile -x stageWebAssets --offline --max-workers=1 --console=plain` → **Exit 1**

### Exact Failure Modes Found
1. **Build Configuration Failure (`:engine-web:generateGameCatalog`, `engine-web/build.gradle:154`):**
   - `generateGameCatalog` parses `assets/samples/README.md` for descriptions of every `.json` scene under `assets/samples/`.
   - Fails immediately because recently migrated scenes (e.g., `landscape-alpine-terrain-3d.json` and siblings) are present in `assets/samples/gallery.json` but do not have matching rows in `assets/samples/README.md`.
2. **TeaVM Bytecode/Class Compatibility Failures (10 missing classes/methods across 6 modules — mixed config + architectural):**
   - `engine-desktop/OggClips.java:35-44` → `com.badlogic.gdx.backends.lwjgl3.audio.OggInputStream` (explicitly excluded by `engine-web/build.gradle:20`)
   - `engine-sprite/PixelPng.java:38,42,47` → `javax.imageio.ImageIO`, `java.awt.image.BufferedImage` (Java AWT unavailable in TeaVM)
   - `engine-audio/SfxPlayer.java:28` → `java.util.concurrent.ConcurrentLinkedQueue` (not in TeaVM JCL subset)
   - `engine-audio/EngineSynth.java:104-194` → `java.util.SplittableRandom` (not in TeaVM JCL subset)
   - `engine-visualscript/JavaMethodNodes.java:246,261` → `java.lang.reflect.Parameter`, `java.lang.reflect.Executable.getParameters()` (reflection metadata unsupported in TeaVM)
   - `engine-visualscript/KeyNames.java:31` → `java.lang.reflect.Field.getInt(Object)` (reflection unsupported in TeaVM)
   - `engine-physics/JoltNatives.java:105` → `java.util.HexFormat` (Java 17+ API absent from TeaVM JCL)
   - `jolt-jni/NativeLibraryLoader.java:52` → `java.lang.System.load(String)` (JNI native loading is fundamentally impossible in browser JS)

### Impact & Proposed Repair Strategy (Awaiting Owner Approval)
- **Impact on `engine-babylon`:** **Zero.** `engine-babylon` is an independent TypeScript/Vite/Babylon.js + Jolt WASM codebase (`tsc --noEmit` 0 errors, Vitest 567/567 passing).
- **Recommended 3-Step Repair Plan (Estimated ~3–5 engineering days; requires separate owner approval before implementation):**
  1. **Catalog generator (`engine-web/build.gradle`):** Source sample metadata from `assets/samples/gallery.json` (with fallback description) instead of brittle `README.md` scraping.
  2. **Platform SPI decoupling (`engine-desktop` / `engine-web`):** Inject `PhysicsBackend3D` and OGG audio decoding via backend-specific providers so `engine-web` never pulls `engine-physics`/`jolt-jni` JNI loaders or LWJGL3 `OggInputStream` into the TeaVM classpath.
  3. **TeaVM-safe core utilities (`engine-sprite`, `engine-audio`, `engine-visualscript`):** Replace `ImageIO`/`BufferedImage` with LibGDX `Pixmap`/`PixmapIO`, replace `SplittableRandom`/`ConcurrentLinkedQueue` with TeaVM-supported deterministic PRNG and queue structures, and replace reflective `KeyNames`/`JavaMethodNodes` lookups with explicit tables / non-reflective adapters.

---

## 6. Technical-Debt Acceptance Gate Matrix

| Item | Classification | Evidence |
|---|---|---|
| **`BUG-001`** | **COMPLETE** | `AssetSupportMatrixTest` `6/6` PASS in normal mode (preserves shipped `.obj`/`.mtl` checks + `@TempDir` `.fbx` rule) |
| **`BUG-002`** | **COMPLETE** | `AssetSupportMatrixTest` `6/6` PASS in normal mode (`evidence/migration/asset-support.tsv` & `specifications/asset-support-matrix.md` reconciled to `dd39218`) |
| **`BUG-003`** | **COMPLETE** | `SampleInventoryTest` `10/10` PASS in normal mode (`reports/sample-asset-migration-inventory.md` reconciled to `dd39218`) |
| **`BUG-004`** | **COMPLETE** | Real `editor-core` non-determinism fixed in `CapabilityPolicy.requiredAfterSave`; `ProjectContractTest` `10/10` PASS, `JourneyInteropTest` `2/2` PASS, golden fixture untouched |
| **`DEBT-001`** | **COMPLETE** | Root execution-time `:generateAssetList` (`doLast`), 7,459 sorted unique forward-slash entries, 0 config-time I/O, 46s rerun, deterministic SHA-256 |
| **`DEBT-002`** | **COMPLETE** | All 21 fixtures migrated into `docs/consolidated-urgameforge/`, 11 files updated, all dependent suites green, 21 obsolete copies removed (`0` urGameForge legacy files left) |
| **`GATE-001`** | **OPEN (Read-Only Investigation Complete)** | Exact TeaVM failure causes and 3-step repair strategy documented above; TeaVM retained; awaits owner approval for implementation |

No unresolved regressions blocked V02 implementation.
