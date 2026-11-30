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
| **Performance Baselines (`M9.5`)** | 11 benchmark scenes measured across 3 fresh JVM runs (`parseMs`, `startMs`, `firstFrameMs`, `frameMean/P50/P95/Max`, `terrainTriangles`, heap, audio) | `./gradlew :engine-desktop:perfBaseline` & `perfCompare` | Baseline: `docs/performance/baseline-windows.tsv` (copy in `evidence/performance/`) |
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
- Use targeted module runs during iteration (`:editor-core:test :editor-desktop:test`) rather than full 24-module runs because of the `generateAssetList` configuration-time loop in `build.gradle` (`DEBT-001`).
- Prefer invoking JDK 21 directly against `editor-desktop/build/install/ForgeroomEditor/lib/*` for fast ~5s desktop smoke captures (Windows `.bat` wrapper hits the 8,192-char command line limit).

### Java Commands (Repository Root)

```powershell
# Targeted module tests (recommended during iteration)
.\gradlew.bat :editor-core:test :editor-desktop:test --continue --max-workers=1 --offline -x generateAssetList --console=plain

# Single test class
.\gradlew.bat :editor-core:test --tests "*WorldShellTest" --max-workers=1 --offline -x generateAssetList --console=plain

# Full 24-module regression suite
.\gradlew.bat cleanTest test --continue --max-workers=1 --offline -x generateAssetList --console=plain

# Build local desktop distribution for fast live smoke captures
.\gradlew.bat :editor-desktop:installDist --offline --max-workers=1 -x generateAssetList

# Performance baseline & regression check (>25% regression gate)
.\gradlew.bat :engine-desktop:perfBaseline --max-workers=1
.\gradlew.bat :engine-desktop:perfCompare --max-workers=1
```

### Desktop Smoke & Testing Aid Environment Variables (`TD-054`, `TD-076`, `TD-077`, `V01`)

| Variable | Effect |
|---|---|
| `APPDATA=<clean dir>` | Forces clean first-run editor preferences & layout |
| `GDXUNITY_SCREENSHOT=<path.png>` | Saves final frame buffer at end of `--smoke-test=<N>` |
| `GDXUNITY_EDITOR_WINDOW=<W>x<H>` | Sets initial window size (min `1024x640`, targets `1280x720` & `1920x1080`) |
| `GDXUNITY_EDITOR_LAYOUT=<studio\|world\|classic>` | Selects shell composition (`studio` is default) |
| `GDXUNITY_EDITOR_DRAWER=<list>` | Opens drawers on frame 1 (e.g., `Terrain:Paint`, `Properties:off`, `Players`, `Rules`, `Assets:Import`, `Assets:Poly Haven`) |
| `GDXUNITY_EDITOR_PROFILER=1` | Opens Profiler tab & prints frame breakdown at smoke-test end |
| `GDXUNITY_RENDER_STATS=1` | Prints GPU-finished frame cost & terrain triangles (game runtime) |

### Web Commands (`engine-babylon/`)

```powershell
Set-Location engine-babylon
npx tsc --noEmit
node node_modules/vitest/vitest.mjs run --maxWorkers=1
npx playwright test
```

*Note: Running `npx playwright test` updates `docs/reports/alpha-a14/world-shell-1280x720-placed.png` and `play-1280x720-rule-message.png`.*

---

## 4. Current Verified Baseline (Post-V01, 2026-11-30)

- **Java (24 modules):** **2,675 total tests** — **2,670 passed**, **4 pre-existing `dd39218` failures** (all in `editor-desktop`, see [`known-issues.md`](known-issues.md) §1), **0 errors**, **1 expected Windows skip** (`GameExporterTest.shouldKeepTheLauncherExecutableOnALinuxImage`).
- **Web (`engine-babylon`):** `tsc --noEmit` (0 errors), Vitest **567/567** across 50 files, Playwright Chromium E2E **1/1 passed**.

---

## 5. Scene Compatibility & Audit Tests

Automated tests guard repository invariants against drift:
- `ComponentCloningAndSerializationCoverageTest`: Every component clones & round-trips losslessly.
- `ActionInventoryTest`: All 78 registered editor actions remain reachable and synchronized with `docs/reports/world-first-ux-audit.md`.
- `BackendSupportMatrixTest`: Every engine component/feature recorded in `docs/BACKEND_SUPPORT_MATRIX.md`.
- `EditabilityAuditTest` & `TemplateMatrixTest`: Gallery editability ratings synchronized with `docs/FEATURE_TEST_MATRIX.md`.
- `WebUxContractTest`: Shared desktop/web UX vocabulary synchronized with `docs/web-ui-ux-spec.md`.
- `AssetSupportMatrixTest`, `SampleInventoryTest`, `SampleMigrationsTest`, `TemplateAuditTest`, `ThirdPartyAssetsTest`: Asset provenance, licensing, and migration ledgers verified.

---

## 6. Manual Visual & Interactive Acceptance Rules

- Every user-facing milestone must include a concrete manual smoke-test checklist (see `milestones/milestone-6-transform-gizmos.md` §7 and `reports/v01-shell-and-branding.md` §5).
- Visual milestones (`V01`–`V09`) require live captures at `1280x720` and `1920x1080`, visually inspected for clipping, overflow, contrast, and viewport share (`>= 70%` collapsed).
- Final release (`V09` / `A20`) cannot pass on automated tests or agent screenshots alone; a human tester must record explicit PASS/FAIL results across authoring, Play/Stop, Customize, save/reopen, export, and desktop↔web round trip.
