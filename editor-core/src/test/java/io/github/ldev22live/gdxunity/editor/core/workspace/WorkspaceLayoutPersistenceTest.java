package io.github.ldev22live.gdxunity.editor.core.workspace;

import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.EditorTestHelper;
import io.github.ldev22live.gdxunity.editor.core.action.EditorActionRegistry;
import io.github.ldev22live.gdxunity.editor.core.workspace.PanelLayout.DetailsMode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Focused regression tests for V10-003 workspace persistence defects:
 * W-1 (smoke-test and testing-aid drawer override isolation),
 * W-2 (SplitPane divider position save, restore, validation, and fallback), and
 * W-3 (independent per-style STUDIO and WORLD layout file switching).
 */
class WorkspaceLayoutPersistenceTest {

    @TempDir
    Path tempDir;

    @BeforeAll
    static void initNatives() {
        EditorTestHelper.initNatives();
    }

    @Test
    void shouldNotPersistSmokeTestDrawerStateOnNormalOrExceptionExit() throws IOException {
        File settingsDir = tempDir.resolve("settings-smoke").toFile();
        File studioFile = WorkspaceLayoutPersistence.fileFor(settingsDir, WorldShell.Style.STUDIO);
        WorkspaceLayoutSerializer serializer = new WorkspaceLayoutSerializer();

        // Seed an existing clean user preference file on disk
        WorkspaceLayoutConfig userConfig = WorldShell.studioFirstRunLayout();
        userConfig.setSplitRatioRight(0.24f);
        assertTrue(serializer.saveToFile(userConfig, studioFile));
        String originalJson = Files.readString(studioFile.toPath());

        // Launch in smoke-test mode (smokeTest = true -> persistenceEnabled = false)
        WorkspaceLayoutPersistence smokeSession =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, true);
        assertFalse(smokeSession.isPersistenceEnabled());
        PanelLayout panels = smokeSession.getPanelLayout();

        // Simulate GDXUNITY_EDITOR_DRAWER=Assets,Layers,Console and an exception mid-override
        assertThrows(IllegalStateException.class, () -> smokeSession.runTestingOverride(() -> {
            panels.toggleBottomPanel();
            panels.toggleOutliner();
            panels.toggleConsole();
            panels.hideDetails();
            throw new IllegalStateException("simulated smoke-test failure");
        }));

        // Drawers opened for the smoke-test frame itself, and even layout switching + save() on dispose write nothing
        assertTrue(panels.isAssetLibraryShown());
        assertTrue(panels.isOutlinerShown());
        assertTrue(panels.isConsoleShown());
        smokeSession.captureSplitAmounts(0.35f, 0.65f, 0.60f, 0.50f);
        smokeSession.toggleStudioAndWorld();
        assertFalse(smokeSession.save(), "smoke-test mode must never write to disk");

        assertEquals(originalJson, Files.readString(studioFile.toPath()),
            "saved user Studio preferences must remain byte-for-byte identical after smoke test");
        assertFalse(WorkspaceLayoutPersistence.fileFor(settingsDir, WorldShell.Style.WORLD).exists(),
            "smoke-test layout toggle must not create workspace_layout_world.json on disk");

        // First-run smoke test with empty settings directory also creates zero files
        File emptySettings = tempDir.resolve("empty-smoke").toFile();
        WorkspaceLayoutPersistence firstRunSmoke =
            new WorkspaceLayoutPersistence(emptySettings, WorldShell.Style.STUDIO, true);
        firstRunSmoke.runTestingOverride(() -> firstRunSmoke.getPanelLayout().toggleBottomPanel());
        assertFalse(firstRunSmoke.save());
        assertFalse(WorkspaceLayoutPersistence.fileFor(emptySettings, WorldShell.Style.STUDIO).exists());
    }

    @Test
    void shouldRevertTestingAidOverridesWhilePersistingInteractiveDrawerChangesAndProfilerBehaviour() {
        File settingsDir = tempDir.resolve("settings-interactive").toFile();
        WorkspaceLayoutPersistence session =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        PanelLayout panels = session.getPanelLayout();
        EditorState state = new EditorState();
        EditorActionRegistry registry = new EditorActionRegistry();
        PanelLayout.registerActions(registry, state, panels);

        // 1. GDXUNITY_EDITOR_PROFILER=1 opens Console when closed, and GDXUNITY_EDITOR_DRAWER opens Assets
        session.runTestingOverride(() -> {
            if (!panels.isConsoleShown()) {
                panels.toggleConsole();
            }
        });
        session.runTestingOverride(() -> registry.execute(PanelLayout.TOGGLE_BOTTOM_PANEL));
        assertTrue(panels.isConsoleShown() && panels.isAssetLibraryShown());

        // 2. User interactively opens Layers and cycles Properties to ALWAYS, without touching Console or Assets
        assertTrue(registry.execute(PanelLayout.TOGGLE_OUTLINER));
        assertTrue(registry.execute(PanelLayout.CYCLE_DETAILS));
        assertTrue(panels.isOutlinerShown());
        assertEquals(DetailsMode.ALWAYS, panels.getDetailsMode());

        assertTrue(session.save());

        // 3. Reload next launch: interactive Layers + ALWAYS persisted, while testing-aid Console & Assets reverted
        WorkspaceLayoutPersistence reloaded =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        PanelLayout reloadedPanels = reloaded.getPanelLayout();
        assertTrue(reloadedPanels.isOutlinerShown(), "interactive Layers change must persist");
        assertEquals(DetailsMode.ALWAYS, reloadedPanels.getDetailsMode(), "interactive Properties mode must persist");
        assertFalse(reloadedPanels.isConsoleShown(), "GDXUNITY_EDITOR_PROFILER temporary dock must not persist");
        assertFalse(reloadedPanels.isAssetLibraryShown(), "GDXUNITY_EDITOR_DRAWER temporary Assets dock must not persist");

        // 4. If the user interactively opens Console and next session also sets GDXUNITY_EDITOR_PROFILER=1,
        //    the user's already-open Console preference stays true!
        reloadedPanels.toggleConsole();
        assertTrue(reloaded.save());

        WorkspaceLayoutPersistence withPreOpenedConsole =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        withPreOpenedConsole.runTestingOverride(() -> {
            if (!withPreOpenedConsole.getPanelLayout().isConsoleShown()) {
                withPreOpenedConsole.getPanelLayout().toggleConsole();
            }
        });
        assertTrue(withPreOpenedConsole.save());

        WorkspaceLayoutPersistence afterProfilerOnOpenConsole =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        assertTrue(afterProfilerOnOpenConsole.getPanelLayout().isConsoleShown(),
            "user's pre-existing open Console must remain open when profiler aid did not open it");
    }

    @Test
    void shouldSaveAndRestoreSplitPaneDividerPositionsAccurately() {
        File settingsDir = tempDir.resolve("settings-splits").toFile();
        File studioFile = WorkspaceLayoutPersistence.fileFor(settingsDir, WorldShell.Style.STUDIO);

        WorkspaceLayoutPersistence session =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        // Continuous dragging updates SplitPanes in memory without touching disk until save()
        session.captureSplitAmounts(0.28f, 0.70f, 0.66f, 0.45f);
        assertFalse(studioFile.exists(), "capturing divider amounts must not perform eager disk writes");

        assertTrue(session.save());
        assertTrue(studioFile.isFile());

        WorkspaceLayoutPersistence nextLaunch =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        assertEquals(0.28f, nextLaunch.restoredLeftSplitAmount(), 1e-4f);
        assertEquals(0.70f, nextLaunch.restoredRightOuterSplitAmount(), 1e-4f);
        assertEquals(0.30f, nextLaunch.getActiveConfig().getSplitRatioRight(), 1e-4f);
        assertEquals(0.66f, nextLaunch.restoredMainSplitAmount(), 1e-4f);
        assertEquals(0.45f, nextLaunch.restoredBottomDrawersSplitAmount(), 1e-4f);
    }

    @Test
    void shouldValidateInvalidAndUninitialisedDividerValuesAndFallbackSafely() throws IOException {
        File settingsDir = tempDir.resolve("settings-validation").toFile();
        WorkspaceLayoutPersistence session =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);

        // 1. Uninitialised (null) SplitPanes must not clobber existing configuration
        session.captureSplitAmounts(0.31f, 0.74f, 0.68f, 0.52f);
        session.captureSplitAmounts(null, null, null, null);
        assertEquals(0.31f, session.restoredLeftSplitAmount(), 1e-4f);
        assertEquals(0.74f, session.restoredRightOuterSplitAmount(), 1e-4f);
        assertEquals(0.68f, session.restoredMainSplitAmount(), 1e-4f);
        assertEquals(0.52f, session.restoredBottomDrawersSplitAmount(), 1e-4f);

        // 2. NaN / Infinite / negative / >= 1 values fall back safely instead of poisoning layoutConfig
        WorkspaceLayoutPersistence freshStudio =
            new WorkspaceLayoutPersistence(tempDir.resolve("settings-nan").toFile(), WorldShell.Style.STUDIO, false);
        freshStudio.getActiveConfig().setSplitRatioLeft(Float.NaN);
        freshStudio.getActiveConfig().setSplitRatioRight(Float.POSITIVE_INFINITY);
        freshStudio.getActiveConfig().setSplitRatioMain(-3.0f);
        freshStudio.getActiveConfig().setSplitRatioBottom(Float.NEGATIVE_INFINITY);

        assertEquals(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_LEFT, freshStudio.restoredLeftSplitAmount(), 1e-4f);
        assertEquals(1.0f - 0.22f, freshStudio.restoredRightOuterSplitAmount(), 1e-4f,
            "Studio style falls back to its 0.22 right inspector width ratio");
        assertEquals(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_MAIN, freshStudio.restoredMainSplitAmount(), 1e-4f);
        assertEquals(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_BOTTOM, freshStudio.restoredBottomDrawersSplitAmount(), 1e-4f);

        freshStudio.captureSplitAmounts(Float.NaN, Float.POSITIVE_INFINITY, 0.0f, 1.5f);
        assertTrue(freshStudio.save());
        WorkspaceLayoutPersistence reloadedNan =
            new WorkspaceLayoutPersistence(tempDir.resolve("settings-nan").toFile(), WorldShell.Style.STUDIO, false);
        assertEquals(0.20f, reloadedNan.restoredLeftSplitAmount(), 1e-4f);
        assertEquals(0.78f, reloadedNan.restoredRightOuterSplitAmount(), 1e-4f);
        assertEquals(0.72f, reloadedNan.restoredMainSplitAmount(), 1e-4f);
        assertEquals(0.60f, reloadedNan.restoredBottomDrawersSplitAmount(), 1e-4f);

        // 3. Out-of-bounds finite values clamp cleanly to UI SplitPane limits
        reloadedNan.captureSplitAmounts(0.02f, 0.99f, 0.99f, 0.05f);
        assertEquals(WorkspaceLayoutPersistence.LEFT_SPLIT_MIN, reloadedNan.restoredLeftSplitAmount(), 1e-4f);
        assertEquals(WorkspaceLayoutPersistence.RIGHT_OUTER_SPLIT_MAX, reloadedNan.restoredRightOuterSplitAmount(), 1e-4f);
        assertEquals(WorkspaceLayoutPersistence.MAIN_SPLIT_MAX, reloadedNan.restoredMainSplitAmount(), 1e-4f);
        assertEquals(WorkspaceLayoutPersistence.BOTTOM_DRAWERS_SPLIT_MIN, reloadedNan.restoredBottomDrawersSplitAmount(), 1e-4f);

        // 4. Corrupted JSON files recover style-specific defaults (STUDIO -> WITH_SELECTION 0.22; WORLD -> HIDDEN)
        File corruptDir = tempDir.resolve("settings-corrupt").toFile();
        corruptDir.mkdirs();
        Files.writeString(WorkspaceLayoutPersistence.fileFor(corruptDir, WorldShell.Style.STUDIO).toPath(), "{corrupt");
        Files.writeString(WorkspaceLayoutPersistence.fileFor(corruptDir, WorldShell.Style.WORLD).toPath(), "{corrupt");

        WorkspaceLayoutPersistence recoveredStudio =
            new WorkspaceLayoutPersistence(corruptDir, WorldShell.Style.STUDIO, false);
        assertEquals(DetailsMode.WITH_SELECTION, recoveredStudio.getPanelLayout().getDetailsMode());
        assertEquals(0.22f, recoveredStudio.getActiveConfig().getSplitRatioRight(), 1e-4f);

        WorkspaceLayoutPersistence recoveredWorld =
            new WorkspaceLayoutPersistence(corruptDir, WorldShell.Style.WORLD, false);
        assertEquals(DetailsMode.HIDDEN, recoveredWorld.getPanelLayout().getDetailsMode());
    }

    @Test
    void shouldKeepStudioAndWorldLayoutsIndependentAcrossRepeatedSwitchingAndDisposal() throws IOException {
        File settingsDir = tempDir.resolve("settings-switching").toFile();
        File studioFile = WorkspaceLayoutPersistence.fileFor(settingsDir, WorldShell.Style.STUDIO);
        File worldFile = WorkspaceLayoutPersistence.fileFor(settingsDir, WorldShell.Style.WORLD);

        WorkspaceLayoutPersistence session =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        EditorState state = new EditorState();
        EditorActionRegistry registry = new EditorActionRegistry();
        PanelLayout.registerActions(registry, state, session.getPanelLayout());

        // Configure STUDIO: Layers open, left = 0.32, rightOuter = 0.72 (right = 0.28), Details = ALWAYS
        assertTrue(registry.execute(PanelLayout.TOGGLE_OUTLINER));
        assertTrue(registry.execute(PanelLayout.CYCLE_DETAILS));
        session.captureSplitAmounts(0.32f, 0.72f, 0.75f, 0.58f);

        // Switch 1: STUDIO -> WORLD (saves STUDIO to workspace_layout_studio.json, loads clean WORLD first-run)
        assertEquals(WorldShell.Style.WORLD, session.toggleStudioAndWorld());
        assertEquals(worldFile, session.getActiveLayoutFile());
        assertTrue(studioFile.isFile(), "switching out of STUDIO must persist workspace_layout_studio.json");
        assertFalse(session.getPanelLayout().isOutlinerShown(), "WORLD starts with Outliner closed");
        assertEquals(DetailsMode.HIDDEN, session.getPanelLayout().getDetailsMode(), "WORLD starts with Details HIDDEN");

        // Configure WORLD via the same registered actions: Console open, main = 0.63, Layers stays closed
        assertTrue(registry.execute(PanelLayout.TOGGLE_CONSOLE));
        session.captureSplitAmounts(0.18f, 0.76f, 0.63f, 0.42f);

        // Switch 2: WORLD -> STUDIO (saves WORLD to workspace_layout_world.json, reloads STUDIO settings)
        assertEquals(WorldShell.Style.STUDIO, session.toggleStudioAndWorld());
        assertEquals(studioFile, session.getActiveLayoutFile());
        assertTrue(worldFile.isFile(), "switching out of WORLD must persist workspace_layout_world.json");
        assertTrue(session.getPanelLayout().isOutlinerShown(), "STUDIO Outliner state restored");
        assertFalse(session.getPanelLayout().isConsoleShown(), "STUDIO Console stayed closed");
        assertEquals(DetailsMode.ALWAYS, session.getPanelLayout().getDetailsMode(), "STUDIO DetailsMode restored");
        assertEquals(0.32f, session.restoredLeftSplitAmount(), 1e-4f);
        assertEquals(0.72f, session.restoredRightOuterSplitAmount(), 1e-4f);

        // Repeated switches STUDIO -> WORLD -> STUDIO -> WORLD without clobbering either file
        assertEquals(WorldShell.Style.WORLD, session.toggleStudioAndWorld());
        assertFalse(session.getPanelLayout().isOutlinerShown());
        assertTrue(session.getPanelLayout().isConsoleShown());
        assertEquals(0.63f, session.restoredMainSplitAmount(), 1e-4f);

        assertEquals(WorldShell.Style.STUDIO, session.toggleStudioAndWorld());
        assertTrue(session.getPanelLayout().isOutlinerShown());
        assertFalse(session.getPanelLayout().isConsoleShown());

        assertEquals(WorldShell.Style.WORLD, session.toggleStudioAndWorld());
        String studioBytesBeforeWorldDispose = Files.readString(studioFile.toPath());

        // Dispose while active style is WORLD: targets workspace_layout_world.json, leaving studio file untouched
        session.getPanelLayout().toggleBottomPanel(); // also open Assets in WORLD before disposal
        assertTrue(session.save());
        assertEquals(studioBytesBeforeWorldDispose, Files.readString(studioFile.toPath()),
            "disposing in WORLD must not overwrite workspace_layout_studio.json");

        // Verify independent reload of both files from scratch
        WorkspaceLayoutPersistence freshStudio =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        assertTrue(freshStudio.getPanelLayout().isOutlinerShown());
        assertFalse(freshStudio.getPanelLayout().isConsoleShown());
        assertFalse(freshStudio.getPanelLayout().isAssetLibraryShown());
        assertEquals(DetailsMode.ALWAYS, freshStudio.getPanelLayout().getDetailsMode());
        assertEquals(0.32f, freshStudio.restoredLeftSplitAmount(), 1e-4f);

        WorkspaceLayoutPersistence freshWorld =
            new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.WORLD, false);
        assertFalse(freshWorld.getPanelLayout().isOutlinerShown());
        assertTrue(freshWorld.getPanelLayout().isConsoleShown());
        assertTrue(freshWorld.getPanelLayout().isAssetLibraryShown());
        assertEquals(DetailsMode.HIDDEN, freshWorld.getPanelLayout().getDetailsMode());
        assertEquals(0.63f, freshWorld.restoredMainSplitAmount(), 1e-4f);
    }

    /** Opens Layers, Assets and Console, sets Properties to ALWAYS and drags every divider, as a used layout would have. */
    private static void customize(WorkspaceLayoutPersistence session) {
        PanelLayout panels = session.getPanelLayout();
        if (!panels.isOutlinerShown()) {
            panels.toggleOutliner();
        }
        if (!panels.isAssetLibraryShown()) {
            panels.toggleBottomPanel();
        }
        if (!panels.isConsoleShown()) {
            panels.toggleConsole();
        }
        while (panels.getDetailsMode() != DetailsMode.ALWAYS) {
            panels.cycleDetails();
        }
        session.captureSplitAmounts(0.33f, 0.66f, 0.62f, 0.41f);
    }

    private static void assertFirstRunDefaults(WorkspaceLayoutPersistence session, DetailsMode details, float rightRatio) {
        PanelLayout panels = session.getPanelLayout();
        assertFalse(panels.isOutlinerShown(), "Layers closed");
        assertFalse(panels.isAssetLibraryShown(), "Assets closed");
        assertFalse(panels.isConsoleShown(), "Console closed");
        assertEquals(details, panels.getDetailsMode());
        assertEquals(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_LEFT, session.restoredLeftSplitAmount(), 1e-4f);
        assertEquals(1.0f - rightRatio, session.restoredRightOuterSplitAmount(), 1e-4f);
        assertEquals(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_MAIN, session.restoredMainSplitAmount(), 1e-4f);
        assertEquals(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_BOTTOM, session.restoredBottomDrawersSplitAmount(), 1e-4f);
    }

    @Test
    void shouldResetStudioToFirstRunDefaultsWithoutTouchingWorldAndPersistAcrossRestart() throws IOException {
        File settingsDir = tempDir.resolve("settings-reset-studio").toFile();
        File worldFile = WorkspaceLayoutPersistence.fileFor(settingsDir, WorldShell.Style.WORLD);
        WorkspaceLayoutPersistence session = new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.WORLD, false);
        customize(session);
        session.toggleStudioAndWorld(); // saves the customized WORLD, now in STUDIO
        String worldBytes = Files.readString(worldFile.toPath());
        customize(session);
        assertTrue(session.save());

        session.resetActiveToDefaults();
        assertFirstRunDefaults(session, DetailsMode.WITH_SELECTION, 0.22f);
        assertTrue(session.save());
        assertEquals(worldBytes, Files.readString(worldFile.toPath()), "resetting STUDIO must not modify the WORLD file");

        WorkspaceLayoutPersistence restartedStudio = new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        assertFirstRunDefaults(restartedStudio, DetailsMode.WITH_SELECTION, 0.22f);
        WorkspaceLayoutPersistence restartedWorld = new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.WORLD, false);
        assertTrue(restartedWorld.getPanelLayout().isConsoleShown(), "WORLD keeps its customized Console");
        assertEquals(0.33f, restartedWorld.restoredLeftSplitAmount(), 1e-4f);
    }

    @Test
    void shouldResetWorldToFirstRunDefaultsWithoutTouchingStudioAfterSwitching() throws IOException {
        File settingsDir = tempDir.resolve("settings-reset-world").toFile();
        File studioFile = WorkspaceLayoutPersistence.fileFor(settingsDir, WorldShell.Style.STUDIO);
        WorkspaceLayoutPersistence session = new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        customize(session);
        session.toggleStudioAndWorld(); // STUDIO saved, now in WORLD
        customize(session);
        session.toggleStudioAndWorld(); // WORLD saved, back in STUDIO
        session.toggleStudioAndWorld(); // STUDIO saved again, in WORLD
        String studioBytes = Files.readString(studioFile.toPath());

        session.resetActiveToDefaults();
        assertFirstRunDefaults(session, DetailsMode.HIDDEN, WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_RIGHT);
        assertTrue(session.save());
        assertEquals(studioBytes, Files.readString(studioFile.toPath()), "resetting WORLD must not modify the STUDIO file");

        // Switching back shows the untouched STUDIO, and WORLD stays reset after a restart
        session.toggleStudioAndWorld();
        assertTrue(session.getPanelLayout().isConsoleShown());
        assertEquals(DetailsMode.ALWAYS, session.getPanelLayout().getDetailsMode());
        WorkspaceLayoutPersistence restartedWorld = new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.WORLD, false);
        assertFirstRunDefaults(restartedWorld, DetailsMode.HIDDEN, WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_RIGHT);
    }

    @Test
    void shouldDropPendingTestingOverridesWhenReset() {
        File settingsDir = tempDir.resolve("settings-reset-override").toFile();
        WorkspaceLayoutPersistence session = new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false);
        customize(session);
        assertTrue(session.save());
        // A testing aid closed Layers; a reset afterwards must save the default, not the pre-aid value (open)
        session.runTestingOverride(() -> session.getPanelLayout().toggleOutliner());
        session.resetActiveToDefaults();
        assertTrue(session.save());
        assertFalse(new WorkspaceLayoutPersistence(settingsDir, WorldShell.Style.STUDIO, false).getPanelLayout().isOutlinerShown());
    }

    @Test
    void shouldPreserveDefaultStudioAndWorldFirstRunPresets() {
        WorkspaceLayoutConfig studio = WorldShell.studioFirstRunLayout();
        PanelLayout studioPanels = new PanelLayout(studio);
        assertFalse(studioPanels.isOutlinerShown(), "STUDIO first-run keeps Layers closed");
        assertFalse(studioPanels.isAssetLibraryShown(), "STUDIO first-run keeps Assets closed");
        assertFalse(studioPanels.isConsoleShown(), "STUDIO first-run keeps Console closed");
        assertEquals(DetailsMode.WITH_SELECTION, studioPanels.getDetailsMode(), "STUDIO first-run sets WITH_SELECTION");
        assertEquals(0.22f, studio.getSplitRatioRight(), 1e-4f);
        assertTrue(WorldShell.studioViewportShare(1280f, 720f, false, false) >= WorldShell.MIN_VIEWPORT_SHARE);

        WorkspaceLayoutConfig world = WorldShell.firstRunLayout();
        PanelLayout worldPanels = new PanelLayout(world);
        assertFalse(worldPanels.isOutlinerShown());
        assertFalse(worldPanels.isAssetLibraryShown());
        assertFalse(worldPanels.isConsoleShown());
        assertEquals(DetailsMode.HIDDEN, worldPanels.getDetailsMode());
    }
}
