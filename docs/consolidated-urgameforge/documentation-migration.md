# urGameForge — Documentation Migration & Consolidation Audit

- **Date:** 2026-11-30
- **Branch / HEAD:** `phase-12-3d-foundation` at `dd39218` (no commit/push performed)
- **Authoritative Destination:** `docs/consolidated-urgameforge/`
- **Recoverable Pre-Deletion Backup (outside active docs):** `C:\Users\lorean.devries\.gemini\antigravity-cli\brain\59fb122b-b563-489d-9295-9295ec6edb7e\scratch\docs-backup-2026-11-30\` (**599 files** backed up prior to any deletion, including all untracked `docs/agent-handover/`, `docs/ui/`, `docs/reports/v00/`, and `docs/reports/v01/`).

---

## 1. Consolidation Totals (Verified)

| Metric | Count |
|---|---:|
| Pre-consolidation files in `docs/` (`592`) + `project-roadmap/` (`1`) + root/module/workflow docs (`17`, excl. vendor/build/assets) | **610** |
| Authoritative files created/preserved in `docs/consolidated-urgameforge/` | **88** |
| Legacy files removed from `docs/` (`568`) and `project-roadmap/` (`1`) after backup & reconciliation | **569** |
| Test / build / E2E compatibility files retained in `docs/` (documented exceptions, §2) | **21** |
| Out-of-scope UrConnex files left untouched (strict project separation, §3) | **5** (`2` root + `3` in `docs/`) |
| Module READMEs & legal/license files outside `docs/` preserved untouched (`AGENTS.md`, `README.md`, `.windsurf/workflows/*` updated) | **15** |

---

## 2. Retained Compatibility & Test-Fixture Exceptions (Phase 13)

Under documentation-only authorization (no Java/TypeScript/Gradle source edits permitted), the following **21 files** remain at their legacy `docs/` paths strictly because automated tests, Gradle build tasks, or Playwright E2E read/write those exact paths. Relocating them requires a small authorized code PR (`DEBT-002` in [`todo-list.md`](todo-list.md)):

| Retained Path | Classification | Hard Dependency | Consolidated Companion |
|---|---|---|---|
| `docs/FEATURE_TEST_MATRIX.md` | REQUIRED REFERENCE (Test Fixture) | `EditabilityAuditTest.java:42`, `TemplateMatrixTest.java:39` | [`feature-matrix.md`](feature-matrix.md) |
| `docs/BACKEND_SUPPORT_MATRIX.md` | REQUIRED REFERENCE (Build/Test Fixture) | `engine-desktop/build.gradle:51`, `BackendSupportMatrixTest.java:36` | [`feature-matrix.md`](feature-matrix.md), [`reports/m9-4-backend-support-matrix.md`](reports/m9-4-backend-support-matrix.md) |
| `docs/ASSET_SUPPORT_MATRIX.md` | REQUIRED REFERENCE (Test Fixture) | `AssetSupportMatrixTest.java:39` *(pre-existing `dd39218` drift)* | [`known-issues.md`](known-issues.md) §1 |
| `docs/migration/asset-support.tsv` | REQUIRED REFERENCE (Test Fixture) | `AssetSupportMatrixTest.java:38` *(pre-existing `dd39218` drift)* | [`known-issues.md`](known-issues.md) §1 |
| `docs/migration/sample-migrations.json` | REQUIRED REFERENCE (Test Fixture) | `SampleInventoryTest.java:43`, `SampleMigrationsTest.java:59` | [`milestone-roadmap.md`](milestone-roadmap.md) §7 |
| `docs/migration/m2b-6-performance.tsv`, `m3-10-performance.tsv`, `mp-3-performance.tsv` *(3 files)* | REQUIRED REFERENCE (Test Fixture) | `SampleMigrationsTest.shouldFindEveryEvidenceASliceNames` (`sample-migrations.json`) | Referenced by `SampleMigrationsTest` |
| `docs/reports/m2b-6/after-runtime.png`, `before-runtime.png` *(2 files)* | REQUIRED REFERENCE (Test Fixture) | `SampleMigrationsTest.shouldFindEveryEvidenceASliceNames` (`sample-migrations.json`) | Referenced by `SampleMigrationsTest` |
| `docs/reports/mp-3/platformer-2d.png`, `platformer-profile-25d.png`, `platformer-profile-terrain-25d.png`, `platformer-tiles-2d.png` *(4 files)* | REQUIRED REFERENCE (Test Fixture) | `SampleMigrationsTest.shouldFindEveryEvidenceASliceNames` (`sample-migrations.json`) | Referenced by `SampleMigrationsTest` |
| `docs/performance/baseline-windows.tsv` | REQUIRED REFERENCE (Gradle/Test Fixture) | `engine-desktop/build.gradle:106`, `AssetSupportMatrixTest.java:64`, `SampleInventoryTest.java:278`, `TemplateAuditTest.java:188` | Copy in [`evidence/performance/baseline-windows.tsv`](evidence/performance/baseline-windows.tsv) |
| `docs/reports/world-first-ux-audit.md` | REQUIRED REFERENCE (Test Fixture) | `ActionInventoryTest.java:38` | [`feature-matrix.md`](feature-matrix.md) |
| `docs/reports/sample-asset-migration-inventory.md` | REQUIRED REFERENCE (Test Fixture) | `SampleInventoryTest.java:36` *(pre-existing `dd39218` drift)* | [`known-issues.md`](known-issues.md) §1 |
| `docs/reports/fully-editable-template-audit.md` | REQUIRED REFERENCE (Test Fixture) | `TemplateAuditTest.java:34` | [`milestone-roadmap.md`](milestone-roadmap.md) §6 |
| `docs/web-ui-ux-spec.md` | REQUIRED REFERENCE (Test Fixture) | `WebUxContractTest.java:46` | [`architecture.md`](architecture.md) |
| `docs/reports/alpha-a14/world-shell-1280x720-placed.png`, `play-1280x720-rule-message.png` *(2 files)* | REQUIRED REFERENCE (Playwright E2E Output) | `engine-babylon/e2e/worldJourney.spec.ts:84,100` *(preserves existing working-tree modification)* | Copies in [`evidence/alpha-a14/`](evidence/alpha-a14/) |

---

## 3. Out-of-Scope Files Preserved Untouched (`AGENTS.md` §2 Separation)

| Path | Classification | Reason Retained Untouched |
|---|---|---|
| `UCX-AI-roadmap.md` | OUT OF SCOPE (UrConnex) | Unrelated UrConnex roadmap at repository root; never read, merged, or modified |
| `urconnex-ai-agent-roadmap.md` | OUT OF SCOPE (UrConnex) | Unrelated UrConnex AI roadmap at repository root; never read, merged, or modified |
| `docs/urconnex-milestone-roadmap.md` | OUT OF SCOPE (UrConnex) | UrConnex Creative Suite / UCX roadmap; preserved untouched outside urGameForge scope |
| `docs/prompts/urconnex.txt` | OUT OF SCOPE (UrConnex) | UrConnex prompt artifact; preserved untouched outside urGameForge scope |
| `docs/reports/migration-to-urconnex-report.md` | OUT OF SCOPE (UrConnex) | UrConnex migration report; preserved untouched outside urGameForge scope |

---

## 4. Complete Document Disposition Ledger (Consolidated & Removed)

Every legacy urGameForge document audited across `docs/` and `project-roadmap/` is accounted for below:

| Original Path(s) | Classification | Consolidated Destination | Removed? | Rationale & Preserved Unique Content |
|---|---|---|---|---|
| `docs/INDEX.md` | SUPERSEDED | [`README.md`](README.md), [`project-status.md`](project-status.md) | Yes | Replaced by single authoritative `README.md` & `project-status.md`; all milestone summaries preserved |
| `docs/PROJECT_VISION.md`, `docs/design-doc.md.txt` | PARTIALLY CURRENT | [`project-vision.md`](project-vision.md), [`development-guidelines.md`](development-guidelines.md) | Yes | Core engine/editor vision, non-goals, and principles reconciled with `TD-020` and `TD-112` |
| `docs/ARCHITECTURE.md`, `docs/ARCHITECTURE_ASSESSMENT_AND_ROADMAP.md`, `docs/PHASE_9_ARCHITECTURE_AUDIT.md`, `docs/PHASE_10A_PHYSICS_ARCHITECTURE_AND_INTEGRATION_DESIGN.md` | SUPERSEDED / PARTIALLY CURRENT | [`architecture.md`](architecture.md), [`pseudocode/engine-and-rendering-pseudocode.md`](pseudocode/engine-and-rendering-pseudocode.md) | Yes | Verified against live `build.gradle`, `gradle.properties`, `settings.gradle`, and 24-module + `engine-babylon` codebase |
| `docs/TECHNICAL_DECISIONS.md` (`TD-001`–`TD-113`) | CURRENT (Migrated) | [`technical-decisions.md`](technical-decisions.md) | Yes | All 113 decision IDs, statuses, dates, supersessions (`TD-112` over `TD-107`, `TD-113`), and compatibility rules preserved |
| `docs/adr/0000-adr-template.md` | REQUIRED REFERENCE | [`specifications/adr-template.md`](specifications/adr-template.md) | Yes | Moved cleanly into `specifications/` |
| `docs/milestone-roadmap.md`, `docs/urGameForge-roadmap-and-references/*`, `docs/urGameForge-roadmap-and-references.zip`, `docs/ROADMAP.md`, `docs/ALL_IN_ONE_STUDIO_ROADMAP.md`, `docs/13-nov-forgeroom-roadmap.md`, `docs/forgeroom-roadmap-revised-2026-11-14.md`, `docs/ForgeRoom_Master_Roadmap_2026-11-14_*.md`, `docs/ForgeRoom_Master_Roadmap_2026-11-15_Desktop_Web_Scoped.md`, `docs/milestone-chart.md`, `docs/milestone-chart - Copy.md`, `docs/forgeroom-milestone-chart-*.md` | SUPERSEDED / DUPLICATE | [`milestone-roadmap.md`](milestone-roadmap.md), [`todo-list.md`](todo-list.md) | Yes | Eliminated 14 competing roadmap/chart copies & duplicate zip; preserved `V00`–`V09`, `A00`–`A21`, post-Alpha `R4`/`R5`/`R8`/`R10`, and full cross-reference table |
| `docs/agent-handover/*` (`antigravity-handover.md`, `architecture-baseline.md`, `milestone-reconciliation.md`, `verification-baseline.md`) | SUPERSEDED (Migrated) | [`agent-handover.md`](agent-handover.md), [`architecture.md`](architecture.md), [`project-status.md`](project-status.md), [`testing-strategy.md`](testing-strategy.md) | Yes | Replaced agent-specific handover folder with single shared `agent-handover.md` for all coding agents |
| `docs/TEST_STRATEGY.md`, `docs/12-nov-test-plan.md`, `docs/19-nov-test-plan.md`, `docs/reports/e2e-checklist-2026-11-19.md`, `docs/reports/visual-check-checklist.md` | PARTIALLY CURRENT / SUPERSEDED | [`testing-strategy.md`](testing-strategy.md), [`todo-list.md`](todo-list.md) | Yes | Unified desktop JUnit 5, smoke captures, performance baselines, Babylon Vitest/Playwright, and manual acceptance rules |
| `docs/PERFORMANCE_BASELINES.md` | CURRENT (Migrated) | [`specifications/performance-baselines.md`](specifications/performance-baselines.md) | Yes | Moved cleanly with updated links to retained `docs/performance/baseline-windows.tsv` & evidence copy |
| `docs/ASSET_LIBRARY_GUIDE.md` | CURRENT (Migrated) | [`specifications/asset-library-guide.md`](specifications/asset-library-guide.md) | Yes | Moved cleanly with updated relative links |
| `docs/AI_AGENT_ARCHITECTURE_AUDIT.md` | PARTIALLY CURRENT (Migrated) | [`specifications/ai-agent-architecture.md`](specifications/ai-agent-architecture.md), [`todo-list.md`](todo-list.md) (`AI-001`) | Yes | Preserved decoupled editor-only AI tool architecture reference |
| `docs/contracts/*` (`project-manifest.schema.json`, `scenario.schema.json`, `capability-matrix.md`) | CURRENT (Migrated) | [`specifications/contracts/`](specifications/contracts/) | Yes | Verified zero code/test runtime reads of `docs/contracts/` (fixtures live in `fixtures/contract-v1/`) |
| `docs/deploy-steps.md`, `docs/editor-streaming.md` | PARTIALLY CURRENT / DEFERRED | [`build-and-deployment.md`](build-and-deployment.md), [`known-issues.md`](known-issues.md) | Yes | TeaVM broken status and unverified VPS/noVNC scripts (`TD-037`) accurately recorded |
| `docs/ui/*`, `docs/Screenshot 2026-11-25 113907.png`, `docs/ForgeRoom Isometric World Editor.png`, `docs/screen.png` | HISTORICAL EVIDENCE / REQUIRED REFERENCE | [`evidence/ui/`](evidence/ui/) | Yes | Verified SHA-256 visual targets preserved (`screen.png` was a byte-duplicate of `urGameForge-current-2026-11-27.png`) |
| `docs/reports/v00/*`, `docs/reports/v01/*`, `docs/reports/v00-visual-baseline-audit.md`, `docs/reports/v01-shell-and-branding.md` | CURRENT / REQUIRED REFERENCE | [`reports/`](reports/), [`evidence/v00/`](evidence/v00/), [`evidence/v01/`](evidence/v01/) | Yes | Moved with updated internal relative links; all 17 live captures preserved intact |
| `docs/reports/alpha-a00`..`a15*.md`, `m9-4`..`m9-6*.md`, `ui-m8*.md`, `m3c-5*.md`, `m3c-7*.md`, `m7a-5*.md`, `mc-2`..`mc-4*.md`, `phase-11a*.md` | HISTORICAL EVIDENCE (Preserved) | [`reports/`](reports/) | Yes | 26 authoritative verification reports copied into `consolidated-urgameforge/reports/` |
| `docs/milestones/milestone-5..9.md`, `phase-15..20.md` | REQUIRED REFERENCE (Checklists) | [`milestones/`](milestones/) | Yes | 11 foundational specs & smoke checklists moved into `consolidated-urgameforge/milestones/` |
| `docs/milestones/phase-12b..14.md`, `td-068-component-nodes.md` | HISTORICAL / SUPERSEDED | Summarized in [`milestone-roadmap.md`](milestone-roadmap.md) & [`technical-decisions.md`](technical-decisions.md) | Yes | Historical milestone drafts superseded by implemented codebase & TD register |
| `docs/assets/asset-license-manifest.json`, `docs/assets/THIRD_PARTY_ASSETS.md`, `docs/assets/asset-attribution.md` | REQUIRED REFERENCE (Legal) | [`evidence/licenses/`](evidence/licenses/) | Yes | Legal/attribution manifests preserved in `evidence/licenses/` (runtime manifests in `assets/licenses/` untouched) |
| `docs/assets/*.md` & `docs/assets/*-frames/*.png`, `docs/assets/screenshots/*.png` | HISTORICAL EVIDENCE / SUPERSEDED | Summarized in [`feature-matrix.md`](feature-matrix.md) & [`technical-decisions.md`](technical-decisions.md) (`TD-094`–`TD-103`) | Yes | Legacy sample upgrade snapshots superseded by current `v00`/`v01` evidence and `assets/licenses/` |
| `docs/10-nov-current-status.md`, `docs/20-nov-progress.md`, `docs/25-nov-forgeroom-current.md`, `docs/Oct28-current-state.md`, `docs/October24-*.md`, `docs/phase-0-current-state.md`, `docs/phase-8-current-state.md`, `docs/progress/*`, `project-roadmap/current-status-9Nov.md` | OBSOLETE / SUPERSEDED | [`project-status.md`](project-status.md) | Yes | Superseded point-in-time status snapshots replaced by single verified `project-status.md` |
| `docs/milestone-1..4-implementation-report.md`, `docs/PHASE_9A..11*.md`, `docs/reports/phase-11b..20*.md`, `docs/reports/m0-*..m7a-4*.md`, `docs/reports/td-050..079*.md`, `docs/reports/ui-m1..m7*.md`, `docs/reports/images/*`, `docs/reports/img/*`, `docs/reports/alpha-a01..a03/*`, `docs/reports/r0..r3*.md`, `docs/reports/3d-physics-evaluation.md`, `docs/reports/gdx-gltf-evaluation.md`, `docs/reports/web-3d-physics-evaluation.md`, `docs/reports/web-runtime-spike-report.md`, `docs/reports/sample-games-report.md`, `docs/reports/viewport-layout-report.md`, `docs/reports/opengameart-sample-integration.md`, `docs/reports/asset-integration-report.md`, `docs/reports/authoring-sample-source-audit.md`, `docs/reports/cc-by-sample-art.md`, `docs/reports/mp-*`, `docs/reports/mt-*`, `docs/reports/mc-7*`, `docs/reports/m2-*`, `docs/reports/m2b-*`, `docs/reports/m3-*`, `docs/reports/m3b-*`, `docs/reports/m3c-1..4,6,8*`, `docs/reports/m6-*`, `docs/reports/m9-3*`, `docs/reports/alpha-a02-a11-a13-proposals.md`, `docs/reports/alpha-a12-*` (non-final), `docs/migration/m*-performance.tsv` | HISTORICAL EVIDENCE / SUPERSEDED | Summarized in [`milestone-roadmap.md`](milestone-roadmap.md), [`technical-decisions.md`](technical-decisions.md), [`feature-matrix.md`](feature-matrix.md); full backup retained outside repo | Yes | Legacy interim reports & intermediate screenshots superseded by final reports (`reports/`) and consolidated registers |
| `docs/swgb.md`, `docs/blender-report.md`, `docs/create-meshy-clone.md`, `docs/meshy-additional.txt`, `docs/filmcraft.md`, `docs/characters-download.md`, `docs/gameforge-dataset.md`, `docs/project-suggestions.md`, `docs/porject-suggestions.md` | OBSOLETE / NON-SPEC RESEARCH | Noted in [`project-vision.md`](project-vision.md) §3–§4 (non-approved research / proposals) | Yes | Non-binding research/brainstorming/duplicate suggestion mirror (`porject-suggestions.md`); backed up externally |

---

## 5. Conflicts Reconciled During Consolidation

1. **Competing Default Shell Specs (`UI M3b` vs. `TD-107 WORLD` vs. `TD-112 STUDIO`):** Resolved unambiguously to **`TD-112` `STUDIO`** as default, **`TD-107` `WORLD`** as selectable fallback until `V09`, and `UI M3b` `CLASSIC` as compatibility alias.
2. **Competing Roadmaps (14 roadmap/chart files across Nov 13–27):** Reconciled into one [`milestone-roadmap.md`](milestone-roadmap.md) with `V00`–`V09` mandatory before `A20`, preserving all `A00`–`A21` and post-Alpha `R4`/`R5`/`R8`/`R10` commitments via explicit cross-reference mapping.
3. **Competing Branding (`GdxUnity` vs. `Forgeroom` vs. `urGameForge`):** Resolved per `TD-112`: visible product name is **`urGameForge`**, while Java package `io.github.ldev22live.gdxunity` and file schemas remain unchanged.
4. **Unresolved Owner-Level Conflicts / Decisions (Preserved, Not Silently Resolved):**
   - `engine-web` (TeaVM) retirement vs. repair (`GATE-001`).
   - 4 pre-existing `dd39218` asset-audit/fixture failures (`BUG-001`–`BUG-004` / `GATE-002`).
   - `A08` audio quality/legal gate & formal sign-off on `TD-080` / `TD-086` (`GATE-003`).
   - External contracts for `A16`–`A19` and paused `A21` (`GATE-004`).
