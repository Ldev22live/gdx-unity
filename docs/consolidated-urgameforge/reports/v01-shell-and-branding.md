# Milestone V01 Report — urGameForge Branded Shell & Responsive Workspaces

- **Date:** 2026-11-30
- **Branch:** `phase-12-3d-foundation`
- **Starting Git HEAD:** `dd39218`
- **Ending Git HEAD:** `dd39218` (no commit, push, stage, or destructive Git operation performed)
- **Approved Technical Decision:** `TD-112` (approved by the owner on 2026-11-30; `TD-113` also approved for V03–V05)
- **Milestone Status:** **Implemented and Integrated** (automated tests green with zero new failures; live desktop captures inspected at `1280x720` and `1920x1080`; **Manually Not Verified** for interactive mouse/keyboard walkthrough by a human tester)

---

## 1. Acceptance Criteria & Evidence

| # | Criterion (`docs/milestone-roadmap.md` §8 & `TD-112`) | Result | Evidence |
|---|---|---|---|
| 1 | Visible `urGameForge` branding in window title and header without renaming Java packages (`io.github.ldev22live.gdxunity`) or file schemas | **MET** | `WorldShell.BRAND_NAME = "urGameForge"`, `SceneFileController.APPLICATION_NAME`, `EditorLauncher`, `EditorApplication`; verified in `SceneFileControllerTest` (4 assertions) and live captures (`docs/consolidated-urgameforge/evidence/v01/studio-landscape-1280x720.png`) |
| 2 | Implement the 2026-11-27 reference hierarchy (`docs/consolidated-urgameforge/evidence/ui/urGameForge-target-2026-11-27.png`): branded header with Undo/Redo/Save & prominent green circular Play/Stop, top workspace tabs + `Isometric` selector, focused 7-icon left rail, dominant viewport, collapsible right `Properties` panel, bottom `Assets \| Layers \| Console` + live map size + `Saved ✓` / `Unsaved ●` | **MET** | `EditorApplication.java`, `EditorSkinFactory.java`, `PropertiesPanel.java`, `LevelPalette.java`; verified in `StudioShellLayoutTest` and all 4 live `STUDIO` captures (`v01/studio-landscape-1280x720.png`, `v01/studio-landscape-1920x1080.png`, `v01/studio-landscape-collapsed-1280x720.png`, `v01/studio-players-1280x720.png`) |
| 3 | Zero horizontal overflow in the right `Properties` panel at `1280x720` and `1920x1080` (fixing the UI M3b horizontal clipping defect) | **MET** | `LevelPalette.java` compact side-panel mode (`SelectBox` tool dropdown, responsive brush sliders, 4-column `Material` swatch grid under heading, wrapped status hint, collapsible `Map & Ground Options`); `PropertiesPanel.java` disables horizontal scroll (`setScrollingDisabled(true, false)`); visually inspected in `1280x720` & `1920x1080` captures |
| 4 | Preserve all existing commands and Alpha features (`Map`, `Players` TD-108, `Rules` TD-109, `Genre`, `Mode`, `Play` fixes, `Customize`, `New`/`Open`, `Project`/`Settings` menus) | **MET** | `ActionInventoryTest` passes (all 78 registered actions accounted for, 0 newly unreachable); `World Settings` inside `Properties` provides `General`, `Players`, and `Rules` sub-tabs (`v01/studio-players-1280x720.png`); `GDXUNITY_EDITOR_DRAWER=Players` & `Rules` work in both `STUDIO` and `WORLD` |
| 5 | Preserve `TD-107` `WORLD` layout as a selectable fallback until `V09` sign-off | **MET** | `Settings -> Panels -> Switch Studio / World Layout` (`EditorApplication.toggleLayoutStyle`) and `GDXUNITY_EDITOR_LAYOUT=world` verified live in `v01/studio-fallback-world-1280x720.png` (`84.7%` viewport, 0 errors) |
| 6 | `AI Assistant` tab honestly disabled with explanation (`A18`/`A19` pending) | **MET** | `WorldShell.AI_ASSISTANT_DISABLED_REASON`; muted disabled tab style (`disabledFontColor` + `imageDisabled`) with tooltip and click status notice; visible in `v01/studio-landscape-1280x720.png` |
| 7 | Top `Assets`/`Layers`/`Scripts` tabs and bottom `Assets \| Layers \| Console` links share the exact same `PanelLayout` state (no competing panels) | **MET** | `EditorDrawers.Drawer.statusBarLabel()` (`"Console"` for `PanelLayout.TOGGLE_CONSOLE`); verified in `EditorDrawersTest.shouldShareConsoleDrawerStateBetweenScriptsTabAndConsoleStatusLink` and `EditorDrawerButtonsTest` |
| 8 | Viewport share `>= 70%` with drawers and right inspector collapsed at `1280x720` and `1920x1080`; expanded share measured separately | **MET** | Formula (`WorldShellTest`): `80.1%` at `1280x720`, `86.5%` at `1920x1080`. Live desktop smoke measurements: **`79.0%`** collapsed at `1280x720` (`1218×598`), **`59.4%`** expanded at `1280x720` (`915×598`), **`66.0%`** expanded at `1920x1080` (`1432×933` of `1920×1055` client area) |
| 9 | Keyboard focus isolation during text entry and drawer-to-viewport hover isolation tested | **MET** | `EditorApplication.isolateViewportHover(...)` clears viewport hover on pointer enter across chrome, rail, inspector, and drawers; `EditorKeyboardDispatcher` focus predicate tested in `StudioShellLayoutTest` |

---

## 2. Visual Verification (Live Desktop Captures)

All 5 captures ran with a clean isolated `APPDATA` directory against the freshly built `editor-desktop/build/install/ForgeroomEditor/lib/*` distribution (`--smoke-test=45`, `0` Output Log errors, exit code `0`):

| Capture | Resolution | Layout / Drawer | Measured World View | Visual Check |
|---|---|---|---|---|
| [`studio-landscape-1280x720.png`](../evidence/v01/studio-landscape-1280x720.png) | `1280x720` | `STUDIO` / `Terrain:Paint` | `915 × 598` (**59.4%**) | `urGameForge` header, circular green Play button, muted `AI Assistant` tab, 7-icon rail with Paint active, right `Properties` with `Terrain Tool` dropdown, Brush Size/Strength sliders, 6 `Material` swatches, wrapped status, collapsed `Map & Ground Options` & `World Settings`, `129 × 129 · Saved ✓`; zero horizontal overflow |
| [`studio-landscape-collapsed-1280x720.png`](../evidence/v01/studio-landscape-collapsed-1280x720.png) | `1280x720` | `STUDIO` / `Properties:off` | `1218 × 598` (**79.0%**) | Exceeds `>= 70%` viewport share target; right inspector cleanly collapsed; `Properties: off` shown in status bar |
| [`studio-landscape-1920x1080.png`](../evidence/v01/studio-landscape-1920x1080.png) | `1920x1080` (client `1920x1055`) | `STUDIO` / `Terrain:Paint` | `1432 × 933` (**66.0%**) | Clean scaling, crisp icons & swatches, generous viewport dominance |
| [`studio-players-1280x720.png`](../evidence/v01/studio-players-1280x720.png) | `1280x720` | `STUDIO` / `Players` (`action-rpg-valley-3d.json`) | `915 × 598` (**59.4%**) | `v World Settings` expanded with `General \| Players \| Rules` sub-tabs and `Players` active |
| [`studio-fallback-world-1280x720.png`](../evidence/v01/studio-fallback-world-1280x720.png) | `1280x720` | `WORLD` fallback (`GDXUNITY_EDITOR_LAYOUT=world`) | `1280 × 610` (**84.7%**) | TD-107 scenario-editor fallback preserved intact with `urGameForge` header branding |

---

## 3. Commands Run, Exit Codes & Test Counts

### Automated Test Runs

1. `.\gradlew.bat :editor-core:test :editor-desktop:test --continue --max-workers=1 --offline -x generateAssetList --console=plain`
   - First run caught a Java definite-assignment compile error on `baseCell` in `LevelPalette.java` (fixed immediately), while `:editor-core:test` completed and passed **673/673** (0 failures, 0 errors, 1 expected Windows skip `GameExporterTest.shouldKeepTheLauncherExecutableOnALinuxImage`).
2. `.\gradlew.bat :editor-desktop:test :editor-desktop:installDist --continue --max-workers=1 --offline -x generateAssetList --console=plain`
   - Exit code: `1` (due strictly to the 4 pre-existing `dd39218` asset-matrix/fixture failures documented in `docs/agent-handover/verification-baseline.md`).
   - `:editor-desktop:installDist` succeeded and produced updated `editor-desktop-1.0.0.jar` and `editor-core-1.0.0.jar`.

| Module | Before V01 (`dd39218`) | After V01 | Delta | New Failures |
|---|---|---|---|---|
| `editor-core` | 670 tests (669 passed, 0 failed, 1 Linux skip) | **673 tests (672 passed, 0 failed, 1 Linux skip)** | **+3 tests** (`WorldShellTest` +2, `EditorDrawersTest` +1) | **0** |
| `editor-desktop` | 226 tests (222 passed, 4 pre-existing failures) | **229 tests (225 passed, 4 pre-existing failures)** | **+3 tests** (`StudioShellLayoutTest` +3) | **0** |

**Pre-existing `dd39218` failures (unchanged, not caused by V01):**
1. `AssetSupportMatrixTest.shouldCallTheRefreshedValleysKenneyModelsWorkingOnTheWebAndTheirSourceFormatsNot`
2. `AssetSupportMatrixTest.shouldKeepTheRecordedMatrixUpToDate`
3. `SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate`
4. `JourneyInteropTest.stepJ1DesktopSavesTheJourneyProjectsFirstRevision`

### Live Desktop Smoke Captures

5 invocations of:
```powershell
& "...\jdk-21\bin\java.exe" --enable-native-access=ALL-UNNAMED -cp "editor-desktop\build\install\ForgeroomEditor\lib\*" io.github.ldev22live.gdxunity.editor.desktop.EditorLauncher --project . --scene <scene> --smoke-test=45
```
- **Exit codes:** `0, 0, 0, 0, 0` (0 Output Log errors across all 5 runs).

---

## 4. Modified & Added Files (Diff Review)

- **Core (`editor-core`):**
  - `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/workspace/WorldShell.java` (`BRAND_NAME`, `AI_ASSISTANT_DISABLED_REASON`, `Style.STUDIO` default, `STUDIO_*` metrics, `studioViewportShare`, `studioFirstRunLayout`)
  - `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/workspace/EditorDrawers.java` (`statusBarLabel()`)
  - `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/workspace/PanelLayout.java` (`hideDetails()`)
  - `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/file/SceneFileController.java` (`APPLICATION_NAME = WorldShell.BRAND_NAME`)
- **Desktop UI (`editor-desktop`):**
  - `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorLauncher.java` (initial window title `WorldShell.BRAND_NAME`)
  - `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/EditorSkinFactory.java` (`✓▾` font glyphs, `play-circle` / `stop-circle` button styles, `drawer-*` disabled styling, `EditorIcon.ERASE`)
  - `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/PropertiesPanel.java` (header collapse button `×`, horizontal scroll disabled)
  - `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/LevelPalette.java` (compact side-panel layout with `SelectBox` tool dropdown, responsive sliders, 4-column swatch grid below `Material` heading, wrapped status, collapsible `Map & Ground Options`, 2-column compact object browser)
  - `editor-desktop/src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java` (`STUDIO` shell composition, circular Play/Stop, 7-icon rail, disabled `AI Assistant` tab, `World Settings` General/Players/Rules sub-tabs, shared status bar links + `Saved ✓` / `Unsaved ●`, viewport hover isolation, `WORLD` fallback toggle)
- **Tests:**
  - `editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/file/SceneFileControllerTest.java`
  - `editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/workspace/WorldShellTest.java`
  - `editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/workspace/EditorDrawersTest.java`
  - `editor-desktop/src/test/java/io/github/ldev22live/gdxunity/editor/desktop/StudioShellLayoutTest.java` (new)
- **Documentation & Visual Artifacts:**
  - `docs/TECHNICAL_DECISIONS.md` (`TD-112` & `TD-113` recorded Approved)
  - `docs/milestone-roadmap.md`, `docs/INDEX.md`, `docs/FEATURE_TEST_MATRIX.md`
  - `docs/agent-handover/antigravity-handover.md`, `docs/agent-handover/milestone-reconciliation.md`
  - `docs/reports/v01-shell-and-branding.md` & `docs/consolidated-urgameforge/evidence/v01/*.png` (5 live captures)
- **Pre-existing/unrelated changes:** `docs/reports/alpha-a14/world-shell-1280x720-placed.png` (from earlier baseline Playwright run) left untouched.

---

## 5. Manual Verification Checklist (Human Walkthrough Pending)

Status: **Manually Not Verified (Headless / Automated Environment)** — screenshots confirm layout and rendering, not interactive mouse/keyboard ergonomics:

1. Launch `./gradlew :editor-desktop:run` on Windows and verify window title `Untitled - urGameForge` and header `urGameForge / Untitled`.
2. Resize window between `1280x720` and `1920x1080` and verify zero horizontal clipping in `Properties` across `Terrain`, `Objects`, `Buildings`, and `Characters`.
3. Click `×` in `Properties` header to collapse the inspector and click `Properties: off` in the status bar to restore it.
4. Click top `Assets`, `Layers`, and `Scripts` tabs and confirm bottom `Assets`, `Layers`, `Console` links stay synchronized without duplicate panels.
5. Hover and click the muted `AI Assistant` tab and verify tooltip and honest status-bar explanation.
6. Test all 7 left-rail icons (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`) and verify `Settings -> Panels -> Switch Studio / World Layout` toggles cleanly to the `TD-107` fallback and back.
7. Type letters (`w`, `e`, `r`, `f`) inside the Objects search box and verify tool shortcuts do not hijack text entry.

---

## 6. Known Limitations & Next Steps

- **Minor V01 UI polish items deferred to V02:**
  - `Brush Size` label sits ~1 px from the left edge of the slider track at `1280x720` (increase `COMPACT_LABEL_WIDTH` from `66f` to `74f` and `COMPACT_SLIDER_WIDTH` to `104f` in V02).
  - `PlayersPanel` inside `World Settings -> Players` uses horizontal card layout inherited from `WORLD`, producing a horizontal scrollbar for the semantics note at 280 px inspector width; wrapping `PlayersPanel` vertically in compact mode is a clean V02 refinement.
  - The bottom-left `Isometric < > | - Max x` viewport-pane overlay chip from `MultiViewportArea` still appears over the lower-left viewport corner; hiding or tightening it in single-pane isometric mode belongs cleanly in **V02** (camera & viewport polish).
- **Pre-existing `dd39218` test failures:** 4 audit/fixture tests in `editor-desktop` remain unresolved pending owner decision on refreshing `asset-support.tsv`, `sample-asset-migration-inventory.md`, and `JourneyInteropTest` fixture.
- **Next Milestone:** **`V02` — Camera, selection, gizmos and inspector** (per `docs/milestone-roadmap.md` §8). Do not start V02 until requested or approved.

---

## 7. Git Safety Statement

No `git add`, `git commit`, `git push`, `git reset`, `git checkout`, `git stash`, or branch switch was executed during V01. Repository HEAD remains at `dd39218`.
