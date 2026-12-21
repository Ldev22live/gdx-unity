# urGameForge — Testing Strategy

Authoritative testing standards, commands, and verification gates for desktop (`Java 21 / JUnit 5`) and web (`TypeScript / Vitest / Playwright`).

---

## 1. Core Testing Principles

1. **Every behavior change ships with a failing-first test** that asserts observable behavior (not merely "no exception").
2. **Never infer success from silence:** `gradle.properties` sets `org.gradle.logging.level=quiet`. Always verify process exit codes AND parse `<module>/build/test-results/test/TEST-*.xml` counts and timestamps.
3. **Never disable, weaken, or delete tests** to get a green build. Distinguish **pre-existing failures** cleanly from **new regressions**.
4. **Honest verification labels:** Headless tests prove **Implemented**; app wiring + smoke tests prove **Integrated**; only hands-on human testing proves **Validated** (automated screenshots never replace human acceptance).

---

## 2. Test Levels & Naming Conventions

| Level | Scope | Framework / Runner | Location |
|---|---|---|---|
| **Unit Tests** | Pure headless engine & `editor-core` logic (ECS, transforms, serialization, gizmo math, commands, terrain math, audio DSP, contracts) | JUnit 5.10 + Mockito 5.14.2 (`TD-073`) with `GdxNativesLoader` / `EditorTestHelper.initNatives()` | `<module>/src/test/java` |
| **Integration Tests** | Real Jolt 3D physics (`*OnJoltTest`), Box2D 2D physics, Play Mode cloning, script compilation, template creation, scenario runtime, audit/matrix integrity | JUnit 5 (headless) | `engine-desktop`, `editor-core`, `editor-desktop` |
| **Desktop Smoke & Visual Captures** | Live LWJGL3 OpenGL launch of editor (`EditorLauncher`) and runtime (`DesktopLauncher`) with `--smoke-test=<frames>` and `GDXUNITY_SCREENSHOT` | Direct JDK 21 invocation on `installDist` libs (or `./gradlew :editor-desktop:run`) | Captured into `docs/consolidated-urgameforge/evidence/` |
| **Performance Baselines (`M9.5`)** | 11 benchmark scenes measured across 3 fresh JVM runs (`parseMs`, `startMs`, `firstFrameMs`, `frameMean/P50/P95/Max`, `terrainTriangles`, heap, audio) | `./gradlew :engine-desktop:perfBaseline` & `perfCompare` | Baseline: [`evidence/performance/baseline-windows.tsv`](evidence/performance/baseline-windows.tsv) |
| **Web Unit & Interop Tests** | Babylon scene builder, Jolt WASM physics, Planck 2D, terrain editing, scenario runtime, `TD-106` contract & round trip | Vitest 5.1 + `tsc --noEmit` | `engine-babylon/test/*.test.ts` |
| **Web Real-Browser E2E (`TD-111`)** | Headless Chromium WebGL canvas interactions (placement, rules, Play/Stop, screenshots) | Playwright 1.65 | `engine-babylon/e2e/*.spec.ts` |
| **Manual Human Acceptance** | Interactive mouse/keyboard editing, resizing, audio listening, visual review, game feel, export launch | Human tester checklist per milestone report | Recorded PASS / FAIL / BLOCKED / Manually Not Verified |

- **Class naming:** `{ClassName}Test.java` (Java), `{topic}.test.ts` / `{journey}.spec.ts` (TypeScript).
- **Java test method naming:** `should{ExpectedBehavior}[When{Condition}]`.
- **Headless boundary:** Unit tests must never require `Gdx.graphics` or `Gdx.gl`; GL-only UI/rendering paths must be isolated and tested via smoke captures + manual checklists.

---

## 3. Standard Verification Commands

### Windows Memory & Speed Rules (16 GB Host)
- Always pass `--max-workers=1` to Gradle (`org.gradle.daemon=false` is set in `gradle.properties`).
- **Never run Gradle and Node/Chromium concurrently** on a 16 GB machine.
- `DEBT-001` resolved (2026-11-30): `:generateAssetList` now runs once at execution time (`doLast`) with up-to-date tracking, so `-x generateAssetList` is no longer required.
- Prefer invoking JDK 21 directly against `editor-desktop/build/install/urGameForgeEditor/lib/*` for fast ~5s desktop smoke captures (Windows `.bat` wrapper hits the 8,192-char command line limit).

### Java Commands (Repository Root)

```powershell
# Targeted module tests (recommended during iteration)
.\gradlew.bat :editor-core:test :editor-desktop:test --continue --max-workers=1 --offline --console=plain

# Single test class
.\gradlew.bat :editor-core:test --tests "*TransformSnapAndV02FlowTest" --max-workers=1 --offline --console=plain

# Full 24-module regression suite
.\gradlew.bat cleanTest test --continue --max-workers=1 --offline --console=plain

# Build local desktop distribution for fast live smoke captures
.\gradlew.bat :editor-desktop:installDist --offline --max-workers=1

# Performance baseline & regression check (>25% regression gate)
.\gradlew.bat :engine-desktop:perfBaseline --max-workers=1
.\gradlew.bat :engine-desktop:perfCompare --max-workers=1
```

### Desktop GPU Smoke Sweep (A09)

Draws every `assets/samples/*.json` in the game runtime and in editor Play, records exit code, first error line and a blank-frame check, and writes `results.tsv` plus screenshots and logs. Run it with no Gradle or Chromium job running at the same time; it takes about 15 minutes for 57 samples.

```powershell
.\gradlew.bat :editor-desktop:installDist :engine-desktop:installDist :engine-desktop:gameScriptsClasses --max-workers=1
python tools/desktop_smoke_sweep.py --java <JDK 21>\bin\java.exe --out <scratch folder> [--kinds runtime|editor] [--scenes samples/x.json ...]
```

### Desktop Smoke & Testing Aid Environment Variables (`TD-054`, `TD-076`, `TD-077`, `V01`–`V06`)

| Variable | Effect |
|---|---|
| `APPDATA=<clean dir>` | Forces clean first-run editor preferences & layout |
| `GDXUNITY_SCREENSHOT=<path.png>` | Saves final frame buffer at end of `--smoke-test=<N>` |
| `GDXUNITY_EDITOR_WINDOW=<W>x<H>` | Sets initial window size (min `1024x640`, targets `1280x720` & `1920x1080`) |
| `GDXUNITY_EDITOR_LAYOUT=<studio\|world\|classic>` | Selects shell composition (`studio` is default) |
| `GDXUNITY_EDITOR_DRAWER=<list>` | Opens drawers on frame 1 (e.g., `Terrain:Paint`, `Properties:off`, `Lighting`, `Water`, `Players`, `Rules`, `Assets:Import`, `Assets:Poly Haven`) |
| `GDXUNITY_EDITOR_SELECT=<entity>` | Selects the named entity on startup |
| `GDXUNITY_EDITOR_TOOL=<select\|move\|rotate\|scale>[:focus][:snap][:nogrid][:fitworld]` | Activates transform tool, optional framing, snapping, or grid toggle on frame 1 (`V02`) |
| `GDXUNITY_EDITOR_BRUSH_PREVIEW=<x>,<z>[,<radius>[,<falloff>]]` | Seeds the live terrain-conforming dual brush preview ring on frame 1 (`V03`) |
| `GDXUNITY_LIGHTING_PRESET=<Clear Day\|Golden Hour\|Overcast\|Night\|Indoor>` | Applies a named `V04` lighting preset on startup in `DesktopLauncher` or `EditorLauncher` (no-op when unset) |
| `GDXUNITY_TIME_OF_DAY=<hours>` | Sets `TimeOfDayCycle` hour (`0.0`–`24.0`) on startup in `DesktopLauncher` or `EditorLauncher` (`V04`) |
| `GDXUNITY_TERRAIN_PBR=<0\|1>` | Forces vertex-colour terrain fallback (`0`) or V03 PBR terrain splatting (`1`, default) |
| `GDXUNITY_RENDER_QUALITY=<low\|medium\|high>` | Overrides `RenderQuality3D` preset (`low` caps shadows/local lights & disables PBR terrain splatting; `medium` default balanced; `high` full-6 PBR & wide PCF) |
| `GDXUNITY_EDITOR_PROFILER=1` | Opens Profiler tab & prints frame breakdown at smoke-test end |
| `GDXUNITY_EDITOR_ASSET_CATEGORY=<name>` | Selects a `V06AssetCategory` in the STUDIO Asset Browser on startup (`V06`) |
| `GDXUNITY_EDITOR_ASSET_SEARCH=<query>` | Pre-fills the STUDIO Asset Browser search box on startup (`V06`) |
| `GDXUNITY_EDITOR_ASSET_VIEW=<Grid\|List>` | Sets STUDIO Asset Browser view mode on startup (`V06`) |
| `GDXUNITY_EDITOR_ASSET_SELECT=<pathOrFile>` | Selects matching asset and renders its 3D preview & provenance in `AssetPreviewWidget` on startup (`V06`) |
| `GDXUNITY_RENDER_STATS=1` | Prints GPU-finished frame cost & terrain triangles (game runtime) |

### Web Commands (`engine-babylon/`)

```powershell
Set-Location engine-babylon
npx tsc --noEmit
node node_modules/vitest/vitest.mjs run --maxWorkers=1
npx playwright test
```

*Note: Running `npx playwright test` writes `docs/consolidated-urgameforge/evidence/alpha-a14/world-shell-1280x720-placed.png` and `play-1280x720-rule-message.png`.*

---

## 4. Current Verified Baseline (Post-V06 Licensed Vegetation, Rocks, Buildings & Asset Browser, 2026-12-03)

- **Java (24 modules, 444 suites, post-V08 + `V07-002`, 2026-12-06):** **2,749 tests** — **2,748 passed**, **0 failures**, **0 errors**, **1 expected Windows skip** (`./gradlew test --continue`, exit 0). Per module: `editor-core` 688 (1 skip), `editor-desktop` 248, `engine-desktop` 175, `engine-render` 234, `engine-scene` 278, `engine-audio` 233, others unchanged. **Vitest:** 600/600 (57 files), `tsc --noEmit` 0 errors. **Playwright:** 6/6 (V08 run; not rerun after `V07-002`, which changed no web code).
- **Previous (post-V06) — Java (24 modules, 440 suites):** **2,739 total tests** — **2,738 passed**, **0 failures** (`+10` new V06 tests over V05; `ThirdPartyAssetsTest`, `AssetSupportMatrixTest`, `SampleInventoryTest`, `V06AssetBrowserAndProvenanceTest`, `V06EnvironmentalScatterAndPlacementTest`, `StudioV06AssetBrowserUiTest` all green), **0 errors**, **1 expected Windows skip** (`GameExporterTest.shouldKeepTheLauncherExecutableOnALinuxImage`).
- **Web (`engine-babylon`):** `tsc --noEmit` (0 errors), Vitest **572/572** across 53 files (`v06AssetInterop.test.ts`), Playwright Chromium E2E **3/3 passed** (`v05Water.spec.ts` + `v06Assets.spec.ts` + `worldJourney.spec.ts`).

---

## 5. Scene Compatibility & Audit Tests

Automated tests guard repository invariants against drift (all paths migrated into `docs/consolidated-urgameforge/` via `DEBT-002`):
- `ComponentCloningAndSerializationCoverageTest`: Every component clones & round-trips losslessly.
- `ActionInventoryTest`: All 82 registered editor actions remain reachable and synchronized with [`reports/world-first-ux-audit.md`](reports/world-first-ux-audit.md).
- `BackendSupportMatrixTest`: Every engine component/feature recorded in [`specifications/backend-support-matrix.md`](specifications/backend-support-matrix.md).
- `EditabilityAuditTest` & `TemplateMatrixTest`: Gallery editability ratings synchronized with [`specifications/feature-test-matrix.md`](specifications/feature-test-matrix.md).
- `WebUxContractTest`: Shared desktop/web UX vocabulary synchronized with [`specifications/web-ui-ux-spec.md`](specifications/web-ui-ux-spec.md).
- `AssetSupportMatrixTest`, `SampleInventoryTest`, `SampleMigrationsTest`, `TemplateAuditTest`, `ThirdPartyAssetsTest`: Asset provenance, licensing, and migration ledgers verified in [`specifications/asset-support-matrix.md`](specifications/asset-support-matrix.md), [`evidence/migration/`](evidence/migration/), [`reports/sample-asset-migration-inventory.md`](reports/sample-asset-migration-inventory.md), and [`reports/fully-editable-template-audit.md`](reports/fully-editable-template-audit.md).

---

## 6. Manual Visual & Interactive Acceptance Rules

- Every user-facing milestone must include a concrete manual smoke-test checklist (see `milestones/milestone-6-transform-gizmos.md` §7 and `reports/v01-shell-and-branding.md` §5).
- Visual milestones (`V01`–`V09`) require live captures at `1280x720` and `1920x1080`, visually inspected for clipping, overflow, contrast, and viewport share (`>= 70%` collapsed).
- Final release (`V09` / `A20`) cannot pass on automated tests or agent screenshots alone; a human tester must record explicit PASS/FAIL results across authoring, Play/Stop, Customize, save/reopen, export, and desktop↔web round trip.
