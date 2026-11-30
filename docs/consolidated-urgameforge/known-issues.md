# urGameForge — Known Issues, Technical Debt & Blockers

Authoritative ledger of active defects, pre-existing test failures, deferred polish items, architectural debt, and external blockers as of 2026-11-30 (HEAD `dd39218` + V01 working tree).

---

## 1. Pre-Existing Automated Test Failures (at Baseline HEAD `dd39218`)

All 4 failures pre-date Antigravity handover and V00/V01 work. They stem from raw source-format asset deletions (`.fbx`, `.obj`, `.dae`, `.stl`) committed in `dd39218` without regenerating machine-checked audit tables and interop fixtures. **Status: Preserved honestly (not masked or disabled); awaiting owner approval to regenerate (`BUG-001`–`BUG-004`).**

| ID | Test (`editor-desktop`) | Observed Failure | Root Cause |
|---|---|---|---|
| `BUG-001` | `AssetSupportMatrixTest.shouldCallTheRefreshedValleysKenneyModelsWorkingOnTheWebAndTheirSourceFormatsNot` | `java.util.NoSuchElementException: No value present` | Test looks up a Kenney `.fbx` source file row that was deleted in commit `dd39218`. |
| `BUG-002` | `AssetSupportMatrixTest.shouldKeepTheRecordedMatrixUpToDate` | `docs/migration/asset-support.tsv is stale: run this test with GDXUNITY_UPDATE_AUDIT=1` | `docs/migration/asset-support.tsv` and `docs/ASSET_SUPPORT_MATRIX.md` were not regenerated after `dd39218` asset deletions. |
| `BUG-003` | `SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate` | `the tables in sample-asset-migration-inventory.md are stale: run this test with GDXUNITY_UPDATE_AUDIT=1` | `docs/reports/sample-asset-migration-inventory.md` drifted after `dd39218` / `bd2ba62`. |
| `BUG-004` | `JourneyInteropTest.stepJ1DesktopSavesTheJourneyProjectsFirstRevision` | `expected: <[]> but was: <[project-manifest.json]>` | `j1-desktop/project-manifest.json` bytes drifted from committed snapshot (needs `GDXUNITY_UPDATE_INTEROP=1` + diff audit). |

---

## 2. Broken / Degraded Subsystems

1. **`engine-web` (TeaVM `gdx-teavm 1.6.2`) Release Build Broken (`GATE-001`):**
   - Unit tests (9/9) pass, but `:engine-web:gdx_teavm_web_js_release_build` fails to compile against newer Java runtime code (audio, reflection, `ImageIO`, Jolt).
   - Operationally replaced by `engine-babylon` (`TD-041`), awaiting formal owner decision to retire or exclude from Alpha.
2. **Untextured Vertex-Colour Terrain & Flat Water (Visual Gap Addressed in `V03`–`V05` under Approved `TD-113`):**
   - Both desktop (`TerrainMeshBuilder`/`TerrainGpu`) and web (`TerrainLoader`) currently draw terrain with flat vertex colours (no UVs or PBR texture splatting).
   - Water (`WaterBodyGpu`) is a flat translucent sine plane without shoreline depth fade, shore foam, or waterfalls.
3. **Web Parity Gaps (`engine-babylon`, Documented in `TD-106` Capability Matrix):**
   - Web lacks `AtmosphereComponent`, `WaterBodyComponent`, `PostProcessVolumeComponent`, `TerrainPath`, `CircleCollider2DComponent`, perspective sprite depth sorting, glTF embedded clip playback, and some Music Studio instruments (sampled/sfxr/SoundFont).
   - Web preserves desktop-only components/fields losslessly (`preserve-unknown/1`) and hands off 3D mesh editing, 2D Studio, and Java scripts to desktop.

---

## 3. Deferred V01 Polish Items (Scheduled for `V02`)

1. **`Brush Size` Label Padding (`V02-004`):** In `LevelPalette.java`, `Brush Size` sits ~1 px from the left edge of the slider track at `1280x720`; adjust `COMPACT_LABEL_WIDTH` (`66f → 74f`) and `COMPACT_SLIDER_WIDTH` (`112f → 104f`).
2. **`PlayersPanel` Compact Stacking (`V02-005`):** Inside `World Settings → Players` (280 px wide), `PlayersPanel`'s inherited horizontal card layout triggers a horizontal scrollbar for the semantics note; add vertical compact stacking.
3. **Single-Pane Viewport Corner Overlay (`V02-006`):** `MultiViewportArea` still displays the bottom-left `Isometric < > | - Max x` chip in single-pane isometric mode, partially overlapping the camera selector concept.

---

## 4. Recorded Technical Debt

1. **`build.gradle` Configuration-Time `generateAssetList` I/O Storm (`DEBT-001`):** Lines 33–48 delete and append `assets.txt` line-by-line during Gradle configuration across all 24 subprojects (~10 minutes overhead even with `-x generateAssetList`). Moving the body inside `doLast { ... }` eliminates this bottleneck (requires owner approval to edit `build.gradle`).
2. **Retained Legacy Test-Fixture Compatibility Files (`DEBT-002`):** 21 documentation/inventory/evidence paths in `docs/` (`FEATURE_TEST_MATRIX.md`, `BACKEND_SUPPORT_MATRIX.md`, `ASSET_SUPPORT_MATRIX.md`, `migration/asset-support.tsv`, `migration/sample-migrations.json`, 3 `migration/*-performance.tsv`, 6 `reports/{m2b-6,mp-3}/*.png`, `performance/baseline-windows.tsv`, `reports/world-first-ux-audit.md`, `reports/sample-asset-migration-inventory.md`, `reports/fully-editable-template-audit.md`, `web-ui-ux-spec.md`, and 2 `reports/alpha-a14/*.png`) are hard-coded in tests/Gradle/Playwright and retained until a small authorized code PR updates their paths.
3. **Dual Layout Code in `EditorApplication.java` (`EDT-001`):** Carries `STUDIO`, `WORLD`, and `CLASSIC` builders inline until `WORLD` fallback retires at `V09`.
4. **Legacy Disposal Swallowing (`ENG-001`):** `SceneRenderer2D.dispose()` and `SceneRenderer3D.dispose()` swallow disposal exceptions instead of following `TD-008`.
5. **Unbuilt Template Leftovers (`DEBT-003`):** `core/` and `lwjgl3/` remain in the repo outside `settings.gradle` awaiting explicit deletion approval.
6. **Playwright E2E Side-Effect:** Running `npx playwright test` overwrites tracked `docs/reports/alpha-a14/world-shell-1280x720-placed.png`.

---

## 5. External & Governance Blockers

| Blocker | Affected Milestones | Requirement |
|---|---|---|
| **Human Interactive Validation** | `V01`, `V09`, `A02`–`A15`, `A20` | Zero recent milestones have completed hands-on human desktop/browser walkthroughs. |
| **Audio Quality & Legal Gate** | `A08`, `M8.1`, `M8.5`, `MC.5`, `M3c.9` | Needs human listening check and owner decision on CC0 sound sources + `TD-080`. |
| **CC0 2D Character Sprite Pack** | `M3c.7`, `M2b.5` | Needs manual human download (provider `robots.txt` blocks AI agents) and licence check. |
| **Non-Windows Host OS** | `A08`, `TD-047`, `M9.4` | Linux & macOS `jpackage` packaging and signing untested on Windows-only host. |
| **External UrConnex / VPS / UDX AI Contracts** | `A16`, `A17`, `A18`, `A19` | External API, auth, GPU worker, and AI gateway contracts outside this repository. |
| **Remote Asset Database Storage** | `A21` | Explicitly paused by owner; bundled offline starter assets remain primary. |
