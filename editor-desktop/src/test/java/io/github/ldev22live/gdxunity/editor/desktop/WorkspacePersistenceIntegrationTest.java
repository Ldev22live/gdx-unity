package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.SplitPane;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.file.EditorDialogService;
import io.github.ldev22live.gdxunity.editor.core.file.NonInteractiveDialogService;
import io.github.ldev22live.gdxunity.editor.core.project.EditorLaunchOptions;
import io.github.ldev22live.gdxunity.editor.core.project.EditorProject;
import io.github.ldev22live.gdxunity.editor.core.project.PlatformDirectories;
import io.github.ldev22live.gdxunity.editor.core.workspace.PanelLayout;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorkspaceLayoutConfig;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorkspaceLayoutPersistence;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorkspaceLayoutSerializer;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorldShell;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless end-to-end integration tests verifying {@link EditorApplication} workspace persistence across
 * smoke-test drawer overrides (W-1), real scene2d {@link SplitPane} divider save/restore (W-2), and
 * live {@code STUDIO <-> WORLD} layout switching and disposal (W-3) using isolated {@link TempDir} directories.
 */
class WorkspacePersistenceIntegrationTest {

    @TempDir
    Path tempDir;

    @BeforeAll
    static void initNatives() {
        GdxNativesLoader.load();
    }

    private PlatformDirectories createDirectories(String name) throws IOException {
        Path base = tempDir.resolve(name);
        Path settings = base.resolve("settings");
        Path logs = base.resolve("logs");
        Path projects = base.resolve("projects");
        Files.createDirectories(settings);
        Files.createDirectories(logs);
        Files.createDirectories(projects);
        return new PlatformDirectories(settings.toFile(), logs.toFile(), projects.toFile());
    }

    private EditorProject createProject(String name) throws IOException {
        Path root = tempDir.resolve(name).resolve("project");
        Files.createDirectories(root);
        Files.writeString(root.resolve(EditorProject.MARKER_FILE), "");
        return new EditorProject(root.toFile());
    }

    private static SplitPane newSplitPane(boolean vertical) {
        return new SplitPane(new Actor(), new Actor(), vertical, new SplitPane.SplitPaneStyle(new BaseDrawable()));
    }

    @Test
    void shouldNotPersistSmokeTestDrawerOverridesWhenEditorApplicationDisposes() throws IOException {
        PlatformDirectories dirs = createDirectories("w1-smoke");
        EditorProject project = createProject("w1-smoke");
        File studioFile = WorkspaceLayoutPersistence.fileFor(dirs.settingsDir(), WorldShell.Style.STUDIO);

        WorkspaceLayoutSerializer serializer = new WorkspaceLayoutSerializer();
        WorkspaceLayoutConfig cleanUserLayout = WorldShell.studioFirstRunLayout();
        assertTrue(serializer.saveToFile(cleanUserLayout, studioFile));
        String beforeBytes = Files.readString(studioFile.toPath());

        EditorLaunchOptions smokeOptions = new EditorLaunchOptions(project.getRoot(), null, false, null, 30);
        EditorApplication app = new EditorApplication(project, dirs, smokeOptions, WorldShell.Style.STUDIO);
        try {
            app.applyDrawerAidForTesting("Assets,Layers,Console");
            PanelLayout panels = app.getLayoutPersistence().getPanelLayout();
            assertTrue(panels.isAssetLibraryShown() && panels.isOutlinerShown() && panels.isConsoleShown(),
                "smoke-test drawer aid opens the requested drawers for the active capture");
        } finally {
            app.dispose();
        }

        assertEquals(beforeBytes, Files.readString(studioFile.toPath()),
            "EditorApplication smoke-test disposal must leave user workspace_layout_studio.json untouched");
    }

    @Test
    void shouldPersistInteractiveDrawersAndSplitPanePositionsAcrossEditorApplicationRestarts() throws IOException {
        PlatformDirectories dirs = createDirectories("w2-splits");
        EditorProject project = createProject("w2-splits");
        EditorLaunchOptions interactiveOptions = new EditorLaunchOptions(project.getRoot(), null, false, null, 0);

        // Session 1: configure real scene2d SplitPanes, drag dividers, toggle drawers interactively, and dispose
        EditorApplication first = new EditorApplication(project, dirs, interactiveOptions, WorldShell.Style.STUDIO);
        SplitPane left1 = newSplitPane(false);
        SplitPane rightOuter1 = newSplitPane(false);
        SplitPane main1 = newSplitPane(true);
        SplitPane bottom1 = newSplitPane(false);
        first.configureLayoutSplits(left1, rightOuter1, main1, bottom1);

        // Verify initial STUDIO defaults on the SplitPanes
        assertEquals(0.20f, left1.getSplitAmount(), 1e-4f);
        assertEquals(0.78f, rightOuter1.getSplitAmount(), 1e-4f);
        assertEquals(0.72f, main1.getSplitAmount(), 1e-4f);
        assertEquals(0.60f, bottom1.getSplitAmount(), 1e-4f);

        // Simulate user opening Layers + Assets and dragging all four SplitPanes
        assertTrue(first.getActionRegistry().execute(PanelLayout.TOGGLE_OUTLINER));
        assertTrue(first.getActionRegistry().execute(PanelLayout.TOGGLE_BOTTOM_PANEL));
        left1.setSplitAmount(0.29f);
        rightOuter1.setSplitAmount(0.73f); // right inspector ratio = 0.27f
        main1.setSplitAmount(0.67f);
        bottom1.setSplitAmount(0.48f);
        first.dispose();

        // Session 2: launch fresh EditorApplication on the same settings directory and bind new SplitPanes
        EditorApplication second = new EditorApplication(project, dirs, interactiveOptions, WorldShell.Style.STUDIO);
        try {
            SplitPane left2 = newSplitPane(false);
            SplitPane rightOuter2 = newSplitPane(false);
            SplitPane main2 = newSplitPane(true);
            SplitPane bottom2 = newSplitPane(false);
            second.configureLayoutSplits(left2, rightOuter2, main2, bottom2);

            PanelLayout restoredPanels = second.getLayoutPersistence().getPanelLayout();
            assertTrue(restoredPanels.isOutlinerShown(), "Layers open state restored");
            assertTrue(restoredPanels.isAssetLibraryShown(), "Assets open state restored");
            assertFalse(restoredPanels.isConsoleShown(), "Console remained closed");

            assertEquals(0.29f, left2.getSplitAmount(), 1e-4f, "leftOuterSplit position restored");
            assertEquals(0.73f, rightOuter2.getSplitAmount(), 1e-4f, "rightOuterSplit position restored");
            assertEquals(0.67f, main2.getSplitAmount(), 1e-4f, "mainBottomSplit position restored");
            assertEquals(0.48f, bottom2.getSplitAmount(), 1e-4f, "bottomDrawersSplit position restored");
        } finally {
            second.dispose();
        }
    }

    @Test
    void shouldPersistToActiveLayoutFileWhenSwitchingRepeatedlyBetweenStudioAndWorld() throws IOException {
        PlatformDirectories dirs = createDirectories("w3-switch");
        EditorProject project = createProject("w3-switch");
        EditorLaunchOptions interactiveOptions = new EditorLaunchOptions(project.getRoot(), null, false, null, 0);
        File studioFile = WorkspaceLayoutPersistence.fileFor(dirs.settingsDir(), WorldShell.Style.STUDIO);
        File worldFile = WorkspaceLayoutPersistence.fileFor(dirs.settingsDir(), WorldShell.Style.WORLD);

        EditorApplication app = new EditorApplication(project, dirs, interactiveOptions, WorldShell.Style.STUDIO);
        SplitPane left = newSplitPane(false);
        SplitPane rightOuter = newSplitPane(false);
        SplitPane main = newSplitPane(true);
        SplitPane bottom = newSplitPane(false);
        app.configureLayoutSplits(left, rightOuter, main, bottom);

        // Edit STUDIO: open Layers and widen left split to 0.33
        assertTrue(app.getActionRegistry().execute(PanelLayout.TOGGLE_OUTLINER));
        left.setSplitAmount(0.33f);

        // Switch STUDIO -> WORLD
        app.toggleLayoutStyle();
        assertEquals(WorldShell.Style.WORLD, app.getLayoutStyle());
        assertTrue(studioFile.isFile(), "STUDIO file saved on switch");
        app.configureLayoutSplits(left, rightOuter, main, bottom);
        assertFalse(app.getLayoutPersistence().getPanelLayout().isOutlinerShown(), "WORLD has independent Outliner");

        // Edit WORLD: open Console and adjust main split to 0.61
        assertTrue(app.getActionRegistry().execute(PanelLayout.TOGGLE_CONSOLE));
        main.setSplitAmount(0.61f);

        // Switch WORLD -> STUDIO -> WORLD and dispose in WORLD
        app.toggleLayoutStyle();
        assertEquals(WorldShell.Style.STUDIO, app.getLayoutStyle());
        app.configureLayoutSplits(left, rightOuter, main, bottom);
        assertEquals(0.33f, left.getSplitAmount(), 1e-4f, "STUDIO left split survived round-trip");
        assertTrue(app.getLayoutPersistence().getPanelLayout().isOutlinerShown());
        assertFalse(app.getLayoutPersistence().getPanelLayout().isConsoleShown());

        app.toggleLayoutStyle();
        assertEquals(WorldShell.Style.WORLD, app.getLayoutStyle());
        app.configureLayoutSplits(left, rightOuter, main, bottom);
        assertEquals(0.61f, main.getSplitAmount(), 1e-4f, "WORLD main split survived round-trip");
        String studioContentBeforeDispose = Files.readString(studioFile.toPath());
        app.dispose();

        assertTrue(worldFile.isFile(), "WORLD file saved on disposal");
        assertEquals(studioContentBeforeDispose, Files.readString(studioFile.toPath()),
            "disposing while in WORLD must save only to workspace_layout_world.json");

        WorkspaceLayoutSerializer serializer = new WorkspaceLayoutSerializer();
        WorkspaceLayoutConfig savedStudio = serializer.loadFromFile(studioFile);
        WorkspaceLayoutConfig savedWorld = serializer.loadFromFile(worldFile);

        assertTrue(savedStudio.isOutlinerShown());
        assertFalse(savedStudio.isConsoleShown());
        assertEquals(0.33f, savedStudio.getSplitRatioLeft(), 1e-4f);

        assertFalse(savedWorld.isOutlinerShown());
        assertTrue(savedWorld.isConsoleShown());
        assertEquals(0.61f, savedWorld.getSplitRatioMain(), 1e-4f);
    }

    /** A dialog service that answers every confirmation with {@code answer} and counts the questions. */
    private static final class ScriptedConfirmations implements EditorDialogService {
        private final boolean answer;
        private int asked;

        ScriptedConfirmations(boolean answer) {
            this.answer = answer;
        }

        @Override
        public Optional<File> chooseOpenFile(String title, File initialDirectory, String filterDescription, String extension) {
            return Optional.empty();
        }

        @Override
        public Optional<File> chooseSaveFile(String title, File suggestedFile, String filterDescription, String extension) {
            return Optional.empty();
        }

        @Override
        public UnsavedChangesChoice askUnsavedChanges(String documentName) {
            return UnsavedChangesChoice.CANCEL;
        }

        @Override
        public void showError(String title, String message) {
        }

        @Override
        public boolean confirm(String title, String message) {
            asked++;
            return answer;
        }
    }

    /** Opens Layers, Assets and Console through the editor's actions and drags all four dividers. */
    private static void customize(EditorApplication app, SplitPane left, SplitPane rightOuter, SplitPane main, SplitPane bottom) {
        PanelLayout panels = app.getLayoutPersistence().getPanelLayout();
        if (!panels.isOutlinerShown()) {
            assertTrue(app.getActionRegistry().execute(PanelLayout.TOGGLE_OUTLINER));
        }
        if (!panels.isAssetLibraryShown()) {
            assertTrue(app.getActionRegistry().execute(PanelLayout.TOGGLE_BOTTOM_PANEL));
        }
        if (!panels.isConsoleShown()) {
            assertTrue(app.getActionRegistry().execute(PanelLayout.TOGGLE_CONSOLE));
        }
        left.setSplitAmount(0.31f);
        rightOuter.setSplitAmount(0.70f);
        main.setSplitAmount(0.64f);
        bottom.setSplitAmount(0.44f);
    }

    @Test
    void shouldLeaveLayoutUnchangedWhenResetIsCancelledOrCannotAsk() throws IOException {
        PlatformDirectories dirs = createDirectories("reset-cancel");
        EditorProject project = createProject("reset-cancel");
        File studioFile = WorkspaceLayoutPersistence.fileFor(dirs.settingsDir(), WorldShell.Style.STUDIO);
        EditorLaunchOptions options = new EditorLaunchOptions(project.getRoot(), null, false, null, 0);
        EditorApplication app = new EditorApplication(project, dirs, options, WorldShell.Style.STUDIO);
        SplitPane left = newSplitPane(false);
        SplitPane rightOuter = newSplitPane(false);
        SplitPane main = newSplitPane(true);
        SplitPane bottom = newSplitPane(false);
        app.configureLayoutSplits(left, rightOuter, main, bottom);
        customize(app, left, rightOuter, main, bottom);
        assertTrue(app.getLayoutPersistence().save());
        String savedBytes = Files.readString(studioFile.toPath());

        ScriptedConfirmations cancel = new ScriptedConfirmations(false);
        assertFalse(app.resetWorkspaceLayout(cancel));
        assertEquals(1, cancel.asked, "the reset asks before doing anything");
        assertFalse(app.resetWorkspaceLayout(new NonInteractiveDialogService()), "a service that cannot ask never resets");
        assertFalse(app.resetWorkspaceLayout(null));

        PanelLayout panels = app.getLayoutPersistence().getPanelLayout();
        assertTrue(panels.isOutlinerShown() && panels.isAssetLibraryShown() && panels.isConsoleShown());
        assertEquals(0.31f, left.getSplitAmount(), 1e-4f);
        assertEquals(0.70f, rightOuter.getSplitAmount(), 1e-4f);
        assertEquals(savedBytes, Files.readString(studioFile.toPath()), "a cancelled reset writes nothing");
        app.dispose();
        assertEquals(savedBytes, Files.readString(studioFile.toPath()), "the customized layout is what is saved on exit");
    }

    @Test
    void shouldResetOnlyTheActiveLayoutAndRestoreSplitPanesAfterSwitching() throws IOException {
        PlatformDirectories dirs = createDirectories("reset-confirm");
        EditorProject project = createProject("reset-confirm");
        File studioFile = WorkspaceLayoutPersistence.fileFor(dirs.settingsDir(), WorldShell.Style.STUDIO);
        File worldFile = WorkspaceLayoutPersistence.fileFor(dirs.settingsDir(), WorldShell.Style.WORLD);
        EditorLaunchOptions options = new EditorLaunchOptions(project.getRoot(), null, false, null, 0);
        EditorApplication app = new EditorApplication(project, dirs, options, WorldShell.Style.STUDIO);
        SplitPane left = newSplitPane(false);
        SplitPane rightOuter = newSplitPane(false);
        SplitPane main = newSplitPane(true);
        SplitPane bottom = newSplitPane(false);
        app.configureLayoutSplits(left, rightOuter, main, bottom);
        customize(app, left, rightOuter, main, bottom);

        // Customize WORLD too, then come back to STUDIO
        app.toggleLayoutStyle();
        app.configureLayoutSplits(left, rightOuter, main, bottom);
        customize(app, left, rightOuter, main, bottom);
        app.toggleLayoutStyle();
        assertEquals(WorldShell.Style.STUDIO, app.getLayoutStyle());
        app.configureLayoutSplits(left, rightOuter, main, bottom);
        String worldBytes = Files.readString(worldFile.toPath());
        String studioBytesBefore = Files.readString(studioFile.toPath());

        ScriptedConfirmations yes = new ScriptedConfirmations(true);
        assertTrue(app.resetWorkspaceLayout(yes));
        assertEquals(1, yes.asked);

        // In memory at once: the panels and the live dividers show the STUDIO first-run layout
        PanelLayout panels = app.getLayoutPersistence().getPanelLayout();
        assertFalse(panels.isOutlinerShown());
        assertFalse(panels.isAssetLibraryShown());
        assertFalse(panels.isConsoleShown());
        assertEquals(PanelLayout.DetailsMode.WITH_SELECTION, panels.getDetailsMode());
        assertEquals(0.20f, left.getSplitAmount(), 1e-4f);
        assertEquals(0.78f, rightOuter.getSplitAmount(), 1e-4f);
        assertEquals(0.72f, main.getSplitAmount(), 1e-4f);
        assertEquals(0.60f, bottom.getSplitAmount(), 1e-4f);

        // Saved at once to the STUDIO file only
        assertNotEquals(studioBytesBefore, Files.readString(studioFile.toPath()));
        assertEquals(worldBytes, Files.readString(worldFile.toPath()), "resetting STUDIO must not modify the WORLD file");
        app.dispose();

        WorkspaceLayoutSerializer serializer = new WorkspaceLayoutSerializer();
        WorkspaceLayoutConfig savedStudio = serializer.loadFromFile(studioFile);
        assertFalse(savedStudio.isOutlinerShown());
        assertTrue(savedStudio.isBottomPanelCollapsed());
        assertFalse(savedStudio.isConsoleShown());
        assertEquals(0.22f, savedStudio.getSplitRatioRight(), 1e-4f);
        assertEquals(0.20f, savedStudio.getSplitRatioLeft(), 1e-4f);
        WorkspaceLayoutConfig savedWorld = serializer.loadFromFile(worldFile);
        assertTrue(savedWorld.isOutlinerShown() && savedWorld.isConsoleShown(), "WORLD keeps its own customized panels");
        assertEquals(0.31f, savedWorld.getSplitRatioLeft(), 1e-4f);
    }

    @Test
    void shouldNotResetOrWriteDuringSmokeTests() throws IOException {
        PlatformDirectories dirs = createDirectories("reset-smoke");
        EditorProject project = createProject("reset-smoke");
        File studioFile = WorkspaceLayoutPersistence.fileFor(dirs.settingsDir(), WorldShell.Style.STUDIO);
        WorkspaceLayoutConfig used = WorldShell.studioFirstRunLayout();
        used.setOutlinerShown(true);
        assertTrue(new WorkspaceLayoutSerializer().saveToFile(used, studioFile));
        String before = Files.readString(studioFile.toPath());

        EditorApplication app = new EditorApplication(project, dirs,
            new EditorLaunchOptions(project.getRoot(), null, false, null, 30), WorldShell.Style.STUDIO);
        try {
            // Even a confirmed reset in a smoke test changes only memory
            assertTrue(app.resetWorkspaceLayout(new ScriptedConfirmations(true)));
            assertFalse(app.getLayoutPersistence().getPanelLayout().isOutlinerShown());
        } finally {
            app.dispose();
        }
        assertEquals(before, Files.readString(studioFile.toPath()));
    }
}
