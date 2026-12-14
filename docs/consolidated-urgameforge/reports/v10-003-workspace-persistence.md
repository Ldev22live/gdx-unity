# V10-003 — Workspace Persistence Defect Remediation (W-1, W-2, W-3)

- **Date:** 2026-12-07 · **Agent:** Claude Code · **Branch:** `phase-12-3d-foundation`
- **HEAD at start and end:** `460ada3` (no commit, push or destructive Git operation performed)
- **Status:** **Implemented** (automated tests pass) and **Integrated** (wired into `EditorApplication`). **Manually Not Verified (Headless Environment)**: nobody has checked this in the running editor yet.
- **Source:** defects W-1..W-3 from [`pre-v09-v10-static-performance-and-usability-audit.md`](pre-v09-v10-static-performance-and-usability-audit.md) §5.1.

## 1. Provenance of the code

An earlier, interrupted agent session left most of the implementation uncommitted and undocumented:

- untracked `WorkspaceLayoutPersistence.java` and `WorkspaceLayoutPersistenceTest.java`
- uncommitted edits to `PanelLayout.java` and `EditorApplication.java`
- untracked `WorkspacePersistenceIntegrationTest.java`

This session reviewed that code, fixed the integration test, which did not compile (it called a `PlatformDirectories` two-argument constructor and an `EditorProject.openOrCreate` method that don't exist), ran the tests and wrote these documents. The other uncommitted changes to `EditorDrawers.java` (the TD-112 Scripts centre tab) belong to separate work, not V10-003.

## 2. Root causes and fixes

| Defect | Root cause | Fix |
|---|---|---|
| **W-1**: smoke-test drawers persisted | `dispose()` always saved `layoutConfig`. The `GDXUNITY_EDITOR_DRAWER` and `GDXUNITY_EDITOR_PROFILER` aids opened panels in that same config, so every `--smoke-test` capture wrote the open drawers into the user's Studio file. | `WorkspaceLayoutPersistence` is read-only when `launchOptions.isSmokeTest()`: `save()` returns false and writes nothing. Outside smoke tests, testing aids run inside `runTestingOverride(...)`, which records each panel flag before the aid changed it. `snapshotForSave()` restores those values unless the user later toggled that panel interactively; `PanelLayout` reports every interactive change through a mutation listener. The save in `dispose()` sits in `finally` and has its own `try`, so it runs and stays guarded on every exit path. |
| **W-2**: divider positions not saved | `buildUi()` read the split ratios into the `SplitPane`s but never wrote dragged amounts back before `saveToFile`. | `configureLayoutSplits(...)` restores validated amounts and keeps the four panes: `leftOuterSplit`, `rightOuterSplit`, `mainBottomSplit` and `bottomDrawersSplit`. `syncSplitPanesToLayout()` copies their amounts into the config only at lifecycle points: theme rebuild, style switch and the hook that runs before every save, including the one at disposal. There are no writes while dragging. A null pane (not built yet) leaves its stored value alone. NaN, infinity and values outside (0, 1) fall back to the last valid value or the style default, and finite values are clamped to the pane's min and max. |
| **W-3**: layout switch kept the startup file | `layoutConfigFile` was `final` and chosen from the startup style. | The target file is derived from the active style: `STUDIO` → `workspace_layout_studio.json`, `WORLD` → `workspace_layout_world.json`, `CLASSIC` → `workspace_layout.json`. `switchStyle` saves the outgoing style to its own file, loads the incoming style's file (or its first-run default) and rebinds the shared `PanelLayout`. In smoke mode the other style's state is cached in memory, so nothing touches disk. |

The default presets are unchanged. `WorldShell.studioFirstRunLayout()` still has Layers, Assets and Console closed, Properties `WITH_SELECTION` and right panel 0.22. `WorldShell.firstRunLayout()` (WORLD) is untouched, and `shouldPreserveDefaultStudioAndWorldFirstRunPresets` asserts both.

## 3. Files

- New (left by the earlier session, reviewed here):
  - `editor-core/.../workspace/WorkspaceLayoutPersistence.java`
  - `editor-core/src/test/.../workspace/WorkspaceLayoutPersistenceTest.java`
  - `editor-desktop/src/test/.../WorkspacePersistenceIntegrationTest.java` (compile errors fixed this session)
- Changed:
  - `editor-core/.../workspace/PanelLayout.java`: mutation listener, `setConfig`/`getConfig`
  - `editor-desktop/.../EditorApplication.java`: `layoutPersistence` replaces `layoutSerializer`, `layoutConfig` and `layoutConfigFile`; split restore and sync; testing-aid guards; guarded save in `dispose()`
- `WorkspaceLayoutConfig.java` and `WorkspaceLayoutSerializer.java` also have uncommitted changes, including `copy()` and the bottom split ratio, which this code uses.

## 4. Tests run (2026-12-07, focused only; no E2E, Playwright or performance runs)

| Command | Exit | Result (XML) |
|---|---|---|
| `./gradlew :editor-core:test --tests "*WorkspaceLayout*" --tests "*PanelLayoutTest" --tests "*WorldFirstNavigationTest"` | 0 | `WorkspaceLayoutPersistenceTest` 6/6, `WorkspaceLayoutSerializerTest` 5/5, `PanelLayoutTest` 6/6, `WorldFirstNavigationTest` 11/11 |
| `./gradlew :editor-desktop:test --tests "*WorkspacePersistenceIntegrationTest"` (first run) | 1 | compile errors in the test (§1) |
| same, after the fix | 0 | `WorkspacePersistenceIntegrationTest` 3/3 (real `EditorApplication` and scene2d `SplitPane`s, headless) |
| `./gradlew :editor-core:test --continue` | 0 | 103 suites, 702 tests, 0 failures, 0 errors, 1 skipped |
| `./gradlew :editor-desktop:test --tests "*StudioShellLayoutTest" --tests "*EditorDrawerButtonsTest"` | 0 | 3/3 and 2/2 |

What the tests cover:

- **Smoke-test drawers never saved:** the user file stays byte-identical, also after an exception and a style switch; a first-run smoke test creates no files.
- **Interactive changes persist** while testing-aid changes are reverted, including the Profiler aid when the Console was already open.
- **Divider save and restore:** across two `EditorApplication` sessions, for all four `SplitPane`s.
- **Invalid values:** null, NaN, ±infinity, out-of-range values and corrupt JSON fall back to the defaults.
- **Independent layouts:** STUDIO and WORLD stay independent over five switches, and disposing while in WORLD leaves the Studio file unchanged.
- **First-run presets** are unchanged.

The full `editor-desktop` module and the other modules were not run, to keep away from the scheduled 19:00 validation (task-47).

## 5. User preferences

No test or command wrote to `%APPDATA%\GdxUnity`, because the tests use `@TempDir`. The user's `workspace_layout_studio.json` was last modified at 10:34 SAST (08:34 UTC), before this session's first test run at 10:47 UTC, and still had that timestamp after the V10-003-R runs. It currently holds `outlinerShown: true`, `bottomPanelCollapsed: false` and `consoleShown: true`. That is very probably pollution from earlier smoke-test captures (W-1), and it is the main reason the 3D view was small in `evidence/v10/v10-01`..`04`. **The file was not reset.** The fix stops new pollution but does not clean existing files. Resetting it, or adding a Reset Workspace Layout action, needs owner approval.

## 6. Can this support workspace presets later? (Assessment only, not implemented)

The proposed presets are Game Development, Asset Management and Debugging. `WorkspaceLayoutPersistence` can carry them with moderate changes:

1. **Preset identity:** layouts are keyed by `WorldShell.Style` (an enum with `switch` statements for file name and defaults). A preset needs its own key, for example `(style, presetId)`. `WorkspaceLayoutConfig.activeWorkspaceId`, currently always `scene-editor`, is the natural field to store it.
2. **Preset registry:** replace `defaultConfigFor` and `fileNameFor` with a registry that maps a preset id to its default config factory and file name, so new presets need no new `switch` cases.
3. **More persisted fields:** `PanelLayout` covers only Layers, Assets, Console and the Properties mode. Asset Management and Debugging would also need the AI Assistant's visibility, the selected Console or Profiler tab, the centre tab and maybe the asset drawer tab. Each new field needs a serializer entry, a version bump and a migration test.
4. **Testing-override tracking:** this is hard-coded per field (four flag pairs). With more fields it should become a generic map from field to saved value.
5. **Apply and reset semantics:** applying a preset should be an undoable or explicit action that saves only through `save()`. It needs a Reset to preset default action, which would also give the owner a sanctioned way to clean files polluted before W-1 was fixed.

## 7. Remaining risks

- Divider amounts are captured from `SplitPane.getSplitAmount()`. libGDX clamps that amount during layout to fit widget minimum sizes, so a very small window could save a narrower panel than the user dragged.
- Drags and toggles since the last lifecycle save are lost if the JVM is killed. That was already true for drawer state.
- Switching to and from `CLASSIC` uses the same code path but has no dedicated test.
- Not checked in the running editor (needs a display): drag a divider, restart, then switch layouts from Settings → Panels.

## 8. Recommended next step (after the 19:00 validation, task-47)

The owner checks this manually as part of `V09-M04`:

1. Run `:editor-desktop:run`, drag the Layers and Properties dividers, then quit and relaunch: the positions should stay.
2. Switch to WORLD, change a drawer, switch back: the Studio layout should be intact.
3. Run a `--smoke-test` with `GDXUNITY_EDITOR_DRAWER=Assets,Layers,Console` and confirm `workspace_layout_studio.json` is unchanged.

Then decide whether to reset the polluted Studio file or add a Reset Workspace Layout action (§5).

## 9. V10-003-R — Reset Workspace Layout (2026-12-07, Claude Code)

**Status:** **Implemented & Integrated**, **Manually Not Verified (Headless Environment)**. HEAD is still `460ada3`; nothing was committed or pushed.

### Behaviour

- **Menu:** Settings → Panels → **Reset Workspace Layout...** (action `layout.reset`, `HeaderMenus.LAYOUT_RESET`), listed after Switch Studio / World Layout. It is also registered in the Window action group.
- **Confirmation:** the editor asks first, through `EditorDialogService.confirm` (a native yes/no box on the desktop). Cancelling changes nothing. A dialog service that cannot ask (`NonInteractiveDialogService` in `--smoke-test`, or none at all) never resets.
- **Scope:** only the **active** layout is reset, to its own existing first-run default:
  - STUDIO: `WorldShell.studioFirstRunLayout()`. Layers, Assets and Console closed; Properties `WITH_SELECTION`; right panel 0.22; other dividers at the `WorkspaceLayoutConfig` defaults (left 0.20, main 0.72, bottom 0.60).
  - WORLD: `WorldShell.firstRunLayout()`. Panels closed; Properties `HIDDEN`; default dividers.
  - No new defaults were added, and WORLD's minimap and selection card are untouched because the style does not change.
- **Order of steps:**
  1. `WorkspaceLayoutPersistence.resetActiveToDefaults()` replaces the in-memory config, rebinds `PanelLayout` and drops pending testing-aid overrides.
  2. The live `SplitPane`s are set to the default amounts, so the save that follows cannot copy the old positions back.
  3. The Console tab goes back to Output Log.
  4. `save()` writes only the active style's file (nothing in smoke-test mode).
  5. The UI is rebuilt.
- The other layout's file and cached state are not touched. The user's saved Studio file was **not** reset; only the owner can do that, through this action.

### Files changed (V10-003-R)

- `editor-core/.../workspace/WorkspaceLayoutPersistence.java`: `resetActiveToDefaults()`
- `editor-core/.../action/HeaderMenus.java`: `LAYOUT_RESET`, added to `SETTINGS_PANELS`
- `editor-desktop/.../EditorApplication.java`: action registration, `resetWorkspaceLayout(EditorDialogService)`, `applyRestoredSplitAmounts()`
- Tests: `WorkspaceLayoutPersistenceTest` (+3), `WorkspacePersistenceIntegrationTest` (+3)

### Tests (focused only; all exit 0)

| Command | Result (XML) |
|---|---|
| `./gradlew :editor-core:test --tests "*WorkspaceLayoutPersistenceTest" --tests "*WorkspaceLayoutSerializerTest" --tests "*PanelLayoutTest" --tests "*HeaderMenus*"` | `WorkspaceLayoutPersistenceTest` 9/9, `WorkspaceLayoutSerializerTest` 5/5, `PanelLayoutTest` 6/6, `HeaderMenusTest` 3/3 |
| `./gradlew :editor-desktop:test --tests "*WorkspacePersistenceIntegrationTest" --tests "*ActionInventoryTest" --tests "*StudioShellLayoutTest" --tests "*EditorDrawerButtonsTest"` | `WorkspacePersistenceIntegrationTest` 6/6, `ActionInventoryTest` 6/6, `StudioShellLayoutTest` 3/3, `EditorDrawerButtonsTest` 2/2 |

What the new tests cover:

- **Reset STUDIO:** restores its defaults, leaves the WORLD file byte-identical, and persists after a restart.
- **Reset WORLD:** done after repeated switching; restores the WORLD defaults, leaves the STUDIO file byte-identical, and switching back shows the untouched STUDIO.
- **Cancel:** a cancelled, non-interactive or missing dialog leaves the panels, the live dividers and the file unchanged.
- **Divider restore:** a confirmed reset restores the live `SplitPane` amounts and panel visibility immediately and saves them at once.
- **Smoke tests:** a reset in a smoke test writes nothing.
- **Testing aids:** pending testing-aid overrides do not survive a reset.

All tests use `@TempDir`. The full `editor-desktop` module, E2E and benchmarks were not run (task-47 boundary).

### Manual acceptance (owner, `V10-003-M`)

1. Run `./gradlew :editor-desktop:run` (STUDIO). Open Layers, Assets and Console and drag the dividers.
2. Choose Settings → Panels → Reset Workspace Layout... and pick **No**: nothing changes.
3. Run it again and pick **Yes**: Layers, Assets and Console close, the dividers return to their defaults, and the 3D view becomes dominant.
4. Quit and relaunch: the reset layout stays.
5. Switch to WORLD: its own panels and dividers are as you left them. Reset WORLD: its panels close and Properties is hidden. The minimap and selection card are still there.
6. Switch back to STUDIO: it is unchanged by the WORLD reset.

### Remaining risks

- The confirmation is the native tinyfd yes/no box, which blocks the render thread while it is open, the same as the editor's other confirmations.
- The reset is not undoable. That is deliberate: the confirmation stands in for undo, and layout changes are not scene edits.
- Only the Console tab is reset among tab selections. The other tabs (centre tab, asset drawer tab) are not part of the saved layout and have no first-run default to restore.
