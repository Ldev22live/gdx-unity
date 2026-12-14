package io.github.ldev22live.gdxunity.editor.core.workspace;

import java.io.File;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Headless coordinator for per-style {@link WorkspaceLayoutConfig} loading, SplitPane divider synchronization,
 * testing-aid persistence isolation, and atomic layout saving (V10-003: W-1, W-2, W-3).
 *
 * <ul>
 *   <li><b>W-1 (Smoke-test &amp; testing-aid isolation):</b> unattended {@code --smoke-test} runs operate in read-only
 *       mode and never write workspace preference files on any exit path. In addition, drawer/panel overrides executed
 *       through {@link #runTestingOverride(Runnable)} ({@code GDXUNITY_EDITOR_DRAWER}, {@code GDXUNITY_EDITOR_PROFILER},
 *       {@code GDXUNITY_EDITOR_LIBRARY_SEARCH}, {@code GDXUNITY_EDITOR_TOOL}) record pre-override panel flags and strip
 *       unmodified testing overrides before saving, while preserving genuine interactive user changes.</li>
 *   <li><b>W-2 (SplitPane divider persistence):</b> validates and restores left, right-outer, main-vertical, and
 *       bottom-drawer divider positions with safe default fallbacks, and captures live UI divider amounts only at
 *       lifecycle boundaries (theme rebuild, style switch, disposal) without continuous drag writes or uninitialised
 *       overwrites.</li>
 *   <li><b>W-3 (Per-style layout file switching):</b> maps {@link WorldShell.Style#STUDIO} to
 *       {@code workspace_layout_studio.json}, {@link WorldShell.Style#WORLD} to {@code workspace_layout_world.json},
 *       and {@link WorldShell.Style#CLASSIC} to {@code workspace_layout.json}, saving the outgoing style to its own
 *       file and loading the incoming style's file while rebinding the shared {@link PanelLayout}.</li>
 * </ul>
 */
public final class WorkspaceLayoutPersistence {
    /** File name used by the legacy {@link WorldShell.Style#CLASSIC} layout. */
    public static final String CLASSIC_LAYOUT_FILE_NAME = "workspace_layout.json";

    /** Minimum SplitPane amount for the left Layers (Outliner) split. */
    public static final float LEFT_SPLIT_MIN = 0.12f;
    /** Maximum SplitPane amount for the left Layers (Outliner) split. */
    public static final float LEFT_SPLIT_MAX = 0.40f;

    /** Minimum SplitPane amount for the outer center-vs-right Properties split ({@code 1 - RIGHT_RATIO_MAX}). */
    public static final float RIGHT_OUTER_SPLIT_MIN = 0.50f;
    /** Maximum SplitPane amount for the outer center-vs-right Properties split ({@code 1 - RIGHT_RATIO_MIN}). */
    public static final float RIGHT_OUTER_SPLIT_MAX = 0.88f;
    /** Minimum width share for the right Properties column. */
    public static final float RIGHT_RATIO_MIN = 1.0f - RIGHT_OUTER_SPLIT_MAX;
    /** Maximum width share for the right Properties column. */
    public static final float RIGHT_RATIO_MAX = 1.0f - RIGHT_OUTER_SPLIT_MIN;

    /** Minimum SplitPane amount for the main upper-vs-bottom vertical split. */
    public static final float MAIN_SPLIT_MIN = 0.55f;
    /** Maximum SplitPane amount for the main upper-vs-bottom vertical split (aligned with serializer upper bound). */
    public static final float MAIN_SPLIT_MAX = 0.90f;

    /** Minimum SplitPane amount for the horizontal Assets-vs-Console bottom split. */
    public static final float BOTTOM_DRAWERS_SPLIT_MIN = 0.20f;
    /** Maximum SplitPane amount for the horizontal Assets-vs-Console bottom split. */
    public static final float BOTTOM_DRAWERS_SPLIT_MAX = 0.80f;

    private final File settingsDir;
    private final WorkspaceLayoutSerializer serializer;
    private final boolean persistenceEnabled;
    private final PanelLayout panelLayout;
    private final Map<WorldShell.Style, WorkspaceLayoutConfig> inMemoryLayouts = new EnumMap<>(WorldShell.Style.class);

    private WorldShell.Style activeStyle;
    private WorkspaceLayoutConfig activeConfig;
    private Runnable beforeSaveSync;

    private int testingOverrideDepth;
    private boolean outlinerOverridden;
    private boolean savedOutlinerShown;
    private boolean bottomPanelOverridden;
    private boolean savedBottomPanelCollapsed;
    private boolean consoleOverridden;
    private boolean savedConsoleShown;
    private boolean detailsModeOverridden;
    private String savedDetailsMode;

    /**
     * Creates a workspace layout persistence session for {@code initialStyle}.
     *
     * @param settingsDir directory containing per-user {@code workspace_layout_*.json} files
     * @param initialStyle startup shell style ({@link WorldShell.Style#STUDIO}, {@link WorldShell.Style#WORLD}, or {@link WorldShell.Style#CLASSIC})
     * @param smokeTest true when running in automated {@code --smoke-test} mode (disables all disk writes)
     */
    public WorkspaceLayoutPersistence(File settingsDir, WorldShell.Style initialStyle, boolean smokeTest) {
        this(settingsDir, initialStyle, !smokeTest, new WorkspaceLayoutSerializer());
    }

    /**
     * Creates a workspace layout persistence session with explicit persistence control and serializer.
     *
     * @param settingsDir directory containing per-user {@code workspace_layout_*.json} files
     * @param initialStyle startup shell style
     * @param persistenceEnabled true to allow saving to disk; false for read-only automated smoke-test runs
     * @param serializer layout JSON serializer
     */
    public WorkspaceLayoutPersistence(File settingsDir, WorldShell.Style initialStyle, boolean persistenceEnabled,
                                      WorkspaceLayoutSerializer serializer) {
        this.settingsDir = Objects.requireNonNull(settingsDir, "settingsDir cannot be null");
        this.activeStyle = Objects.requireNonNull(initialStyle, "initialStyle cannot be null");
        this.serializer = Objects.requireNonNull(serializer, "serializer cannot be null");
        this.persistenceEnabled = persistenceEnabled;
        this.activeConfig = loadConfigForStyle(initialStyle);
        this.inMemoryLayouts.put(initialStyle, activeConfig.copy());
        this.panelLayout = new PanelLayout(activeConfig);
        this.panelLayout.setMutationListener(this::onPanelMutated);
    }

    /** Returns the settings JSON file name dedicated to {@code style}. */
    public static String fileNameFor(WorldShell.Style style) {
        Objects.requireNonNull(style, "style cannot be null");
        return switch (style) {
            case STUDIO -> WorldShell.STUDIO_LAYOUT_FILE_NAME;
            case WORLD -> WorldShell.LAYOUT_FILE_NAME;
            case CLASSIC -> CLASSIC_LAYOUT_FILE_NAME;
        };
    }

    /** Returns the settings JSON {@link File} inside {@code settingsDir} dedicated to {@code style}. */
    public static File fileFor(File settingsDir, WorldShell.Style style) {
        Objects.requireNonNull(settingsDir, "settingsDir cannot be null");
        return new File(settingsDir, fileNameFor(style));
    }

    /** Returns a fresh style-specific first-run default configuration without modifying disk state. */
    public static WorkspaceLayoutConfig defaultConfigFor(WorldShell.Style style) {
        Objects.requireNonNull(style, "style cannot be null");
        return switch (style) {
            case STUDIO -> WorldShell.studioFirstRunLayout();
            case WORLD -> WorldShell.firstRunLayout();
            case CLASSIC -> new WorkspaceLayoutSerializer().createDefaultConfig();
        };
    }

    /** Registers a hook invoked immediately before saving or switching styles to pull live UI SplitPane ratios. */
    public void setBeforeSaveSync(Runnable beforeSaveSync) {
        this.beforeSaveSync = beforeSaveSync;
    }

    /** True when layout changes may be written to disk; false during automated {@code --smoke-test} runs. */
    public boolean isPersistenceEnabled() {
        return persistenceEnabled;
    }

    /** Currently active shell style. */
    public WorldShell.Style getActiveStyle() {
        return activeStyle;
    }

    /** Target JSON file for the currently active shell style. */
    public File getActiveLayoutFile() {
        return fileFor(settingsDir, activeStyle);
    }

    /** Live in-memory configuration for the currently active shell style. */
    public WorkspaceLayoutConfig getActiveConfig() {
        return activeConfig;
    }

    /** Shared {@link PanelLayout} controller bound to {@link #getActiveConfig()}. */
    public PanelLayout getPanelLayout() {
        return panelLayout;
    }

    /**
     * Executes a testing-aid action (such as {@code GDXUNITY_EDITOR_DRAWER} or {@code GDXUNITY_EDITOR_PROFILER}) while
     * recording any panel visibility mutations so they never leak into saved user preferences. Interactive user toggles
     * performed outside this block clear the override for the touched panel and persist normally.
     */
    public void runTestingOverride(Runnable overrideAction) {
        Objects.requireNonNull(overrideAction, "overrideAction cannot be null");
        boolean beforeOutliner = activeConfig.isOutlinerShown();
        boolean beforeBottomCollapsed = activeConfig.isBottomPanelCollapsed();
        boolean beforeConsole = activeConfig.isConsoleShown();
        String beforeDetailsMode = activeConfig.getDetailsMode();
        int previousDepth = testingOverrideDepth++;
        try {
            overrideAction.run();
        } finally {
            testingOverrideDepth = previousDepth;
            if (activeConfig.isOutlinerShown() != beforeOutliner && !outlinerOverridden) {
                outlinerOverridden = true;
                savedOutlinerShown = beforeOutliner;
            }
            if (activeConfig.isBottomPanelCollapsed() != beforeBottomCollapsed && !bottomPanelOverridden) {
                bottomPanelOverridden = true;
                savedBottomPanelCollapsed = beforeBottomCollapsed;
            }
            if (activeConfig.isConsoleShown() != beforeConsole && !consoleOverridden) {
                consoleOverridden = true;
                savedConsoleShown = beforeConsole;
            }
            if (!Objects.equals(activeConfig.getDetailsMode(), beforeDetailsMode) && !detailsModeOverridden) {
                detailsModeOverridden = true;
                savedDetailsMode = beforeDetailsMode;
            }
        }
    }

    /** Validated SplitPane amount to restore onto the left Layers SplitPane. */
    public float restoredLeftSplitAmount() {
        return sanitizeSplit(activeConfig.getSplitRatioLeft(), LEFT_SPLIT_MIN, LEFT_SPLIT_MAX,
            defaultConfigFor(activeStyle).getSplitRatioLeft());
    }

    /** Validated SplitPane amount ({@code 1 - splitRatioRight}) to restore onto the outer center-vs-right SplitPane. */
    public float restoredRightOuterSplitAmount() {
        float rightRatio = sanitizeSplit(activeConfig.getSplitRatioRight(), RIGHT_RATIO_MIN, RIGHT_RATIO_MAX,
            defaultConfigFor(activeStyle).getSplitRatioRight());
        return 1.0f - rightRatio;
    }

    /** Validated SplitPane amount to restore onto the main upper-vs-bottom vertical SplitPane. */
    public float restoredMainSplitAmount() {
        return sanitizeSplit(activeConfig.getSplitRatioMain(), MAIN_SPLIT_MIN, MAIN_SPLIT_MAX,
            defaultConfigFor(activeStyle).getSplitRatioMain());
    }

    /** Validated SplitPane amount to restore onto the horizontal Assets-vs-Console bottom SplitPane. */
    public float restoredBottomDrawersSplitAmount() {
        return sanitizeSplit(activeConfig.getSplitRatioBottom(), BOTTOM_DRAWERS_SPLIT_MIN, BOTTOM_DRAWERS_SPLIT_MAX,
            defaultConfigFor(activeStyle).getSplitRatioBottom());
    }

    /**
     * Captures live UI SplitPane divider positions into the active configuration. Any {@code null} argument indicates an
     * uninitialised SplitPane and leaves that stored ratio untouched; any non-finite or out-of-unit-interval value falls
     * back safely to the last valid ratio or the active style's default.
     */
    public void captureSplitAmounts(Float leftSplitAmount, Float rightOuterSplitAmount,
                                    Float mainSplitAmount, Float bottomDrawersSplitAmount) {
        WorkspaceLayoutConfig styleDefaults = defaultConfigFor(activeStyle);
        if (leftSplitAmount != null) {
            float fallback = sanitizeSplit(activeConfig.getSplitRatioLeft(), LEFT_SPLIT_MIN, LEFT_SPLIT_MAX,
                styleDefaults.getSplitRatioLeft());
            activeConfig.setSplitRatioLeft(sanitizeCaptured(leftSplitAmount, LEFT_SPLIT_MIN, LEFT_SPLIT_MAX, fallback));
        }
        if (rightOuterSplitAmount != null) {
            float fallbackRight = sanitizeSplit(activeConfig.getSplitRatioRight(), RIGHT_RATIO_MIN, RIGHT_RATIO_MAX,
                styleDefaults.getSplitRatioRight());
            if (!Float.isFinite(rightOuterSplitAmount) || rightOuterSplitAmount <= 0.0f || rightOuterSplitAmount >= 1.0f) {
                activeConfig.setSplitRatioRight(fallbackRight);
            } else {
                float rightRatio = 1.0f - rightOuterSplitAmount;
                activeConfig.setSplitRatioRight(clamp(rightRatio, RIGHT_RATIO_MIN, RIGHT_RATIO_MAX));
            }
        }
        if (mainSplitAmount != null) {
            float fallback = sanitizeSplit(activeConfig.getSplitRatioMain(), MAIN_SPLIT_MIN, MAIN_SPLIT_MAX,
                styleDefaults.getSplitRatioMain());
            activeConfig.setSplitRatioMain(sanitizeCaptured(mainSplitAmount, MAIN_SPLIT_MIN, MAIN_SPLIT_MAX, fallback));
        }
        if (bottomDrawersSplitAmount != null) {
            float fallback = sanitizeSplit(activeConfig.getSplitRatioBottom(), BOTTOM_DRAWERS_SPLIT_MIN,
                BOTTOM_DRAWERS_SPLIT_MAX, styleDefaults.getSplitRatioBottom());
            activeConfig.setSplitRatioBottom(sanitizeCaptured(bottomDrawersSplitAmount, BOTTOM_DRAWERS_SPLIT_MIN,
                BOTTOM_DRAWERS_SPLIT_MAX, fallback));
        }
    }

    /**
     * Builds a validated copy of the active configuration with any unmodified testing-aid panel overrides reverted.
     */
    public WorkspaceLayoutConfig snapshotForSave() {
        WorkspaceLayoutConfig copy = activeConfig.copy();
        if (outlinerOverridden) {
            copy.setOutlinerShown(savedOutlinerShown);
        }
        if (bottomPanelOverridden) {
            copy.setBottomPanelCollapsed(savedBottomPanelCollapsed);
        }
        if (consoleOverridden) {
            copy.setConsoleShown(savedConsoleShown);
        }
        if (detailsModeOverridden) {
            copy.setDetailsMode(savedDetailsMode);
        }
        // Sanitize UI split bounds before serializer clamping so invalid in-memory floats recover style defaults
        WorkspaceLayoutConfig styleDefaults = defaultConfigFor(activeStyle);
        copy.setSplitRatioLeft(sanitizeSplit(copy.getSplitRatioLeft(), WorkspaceLayoutSerializerSplitBounds.SIDE_MIN,
            WorkspaceLayoutSerializerSplitBounds.SIDE_MAX, styleDefaults.getSplitRatioLeft()));
        copy.setSplitRatioRight(sanitizeSplit(copy.getSplitRatioRight(), WorkspaceLayoutSerializerSplitBounds.SIDE_MIN,
            WorkspaceLayoutSerializerSplitBounds.SIDE_MAX, styleDefaults.getSplitRatioRight()));
        copy.setSplitRatioMain(sanitizeSplit(copy.getSplitRatioMain(), WorkspaceLayoutSerializerSplitBounds.MAIN_MIN,
            WorkspaceLayoutSerializerSplitBounds.MAIN_MAX, styleDefaults.getSplitRatioMain()));
        copy.setSplitRatioBottom(sanitizeSplit(copy.getSplitRatioBottom(), BOTTOM_DRAWERS_SPLIT_MIN,
            BOTTOM_DRAWERS_SPLIT_MAX, styleDefaults.getSplitRatioBottom()));
        serializer.validateAndClamp(copy);
        return copy;
    }

    /**
     * Synchronizes live UI divider amounts and persists the active style's layout to its dedicated JSON file unless
     * persistence is disabled (smoke-test mode).
     *
     * @return true if the file was written; false when persistence is disabled or saving fails
     */
    public boolean save() {
        runBeforeSaveSync();
        WorkspaceLayoutConfig clean = snapshotForSave();
        inMemoryLayouts.put(activeStyle, clean.copy());
        if (!persistenceEnabled) {
            return false;
        }
        return serializer.saveToFile(clean, getActiveLayoutFile());
    }

    /**
     * Toggles between {@link WorldShell.Style#STUDIO} and {@link WorldShell.Style#WORLD}, saving the outgoing style to
     * its own file first and loading the incoming style's configuration.
     */
    public WorldShell.Style toggleStudioAndWorld() {
        WorldShell.Style target = activeStyle == WorldShell.Style.STUDIO ? WorldShell.Style.WORLD : WorldShell.Style.STUDIO;
        return switchStyle(target);
    }

    /**
     * Saves the outgoing style to its dedicated layout file (when persistence is enabled), switches the active target to
     * {@code nextStyle}, loads {@code nextStyle}'s layout configuration, and rebinds {@link #getPanelLayout()}.
     */
    public WorldShell.Style switchStyle(WorldShell.Style nextStyle) {
        Objects.requireNonNull(nextStyle, "nextStyle cannot be null");
        if (nextStyle == activeStyle) {
            return activeStyle;
        }
        save();
        clearTestingOverrides();
        this.activeStyle = nextStyle;
        if (persistenceEnabled) {
            this.activeConfig = loadConfigForStyle(nextStyle);
        } else {
            WorkspaceLayoutConfig cached = inMemoryLayouts.get(nextStyle);
            this.activeConfig = cached != null ? cached.copy() : loadConfigForStyle(nextStyle);
        }
        this.inMemoryLayouts.put(nextStyle, activeConfig.copy());
        this.panelLayout.setConfig(activeConfig);
        return activeStyle;
    }

    /**
     * Replaces the active style's in-memory layout with that style's first-run default ({@link #defaultConfigFor}): panel
     * visibility, Properties mode and divider ratios (V10-003-R, Settings → Panels → Reset Workspace Layout). Only the active
     * style is touched; the other style's file and cached state stay as they are. Pending testing-aid overrides are dropped, so
     * the default is what {@link #save()} writes next. Nothing is written here: the caller saves, after updating any live
     * SplitPanes so {@link #setBeforeSaveSync} cannot copy the old divider positions back.
     *
     * @return the new active configuration (also bound to {@link #getPanelLayout()})
     */
    public WorkspaceLayoutConfig resetActiveToDefaults() {
        WorkspaceLayoutConfig defaults = defaultConfigFor(activeStyle);
        defaults.setVersion(WorkspaceLayoutSerializer.CURRENT_VERSION);
        serializer.validateAndClamp(defaults);
        clearTestingOverrides();
        this.activeConfig = defaults;
        this.inMemoryLayouts.put(activeStyle, defaults.copy());
        this.panelLayout.setConfig(activeConfig);
        return activeConfig;
    }

    private void onPanelMutated(PanelLayout.PanelField field) {
        if (testingOverrideDepth > 0) {
            return;
        }
        switch (field) {
            case OUTLINER -> outlinerOverridden = false;
            case BOTTOM_PANEL -> bottomPanelOverridden = false;
            case CONSOLE -> consoleOverridden = false;
            case DETAILS_MODE -> detailsModeOverridden = false;
        }
    }

    private void clearTestingOverrides() {
        outlinerOverridden = false;
        bottomPanelOverridden = false;
        consoleOverridden = false;
        detailsModeOverridden = false;
        savedDetailsMode = null;
    }

    private void runBeforeSaveSync() {
        if (beforeSaveSync != null) {
            beforeSaveSync.run();
        }
    }

    private WorkspaceLayoutConfig loadConfigForStyle(WorldShell.Style style) {
        File file = fileFor(settingsDir, style);
        if (!file.isFile()) {
            WorkspaceLayoutConfig firstRun = defaultConfigFor(style);
            firstRun.setVersion(WorkspaceLayoutSerializer.CURRENT_VERSION);
            serializer.validateAndClamp(firstRun);
            return firstRun;
        }
        return serializer.loadFromFile(file, () -> defaultConfigFor(style));
    }

    private static float sanitizeSplit(float value, float min, float max, float fallback) {
        if (!Float.isFinite(value) || value <= 0.0f || value >= 1.0f) {
            return clamp(fallback, min, max);
        }
        return clamp(value, min, max);
    }

    private static float sanitizeCaptured(float value, float min, float max, float fallback) {
        if (!Float.isFinite(value) || value <= 0.0f || value >= 1.0f) {
            return fallback;
        }
        return clamp(value, min, max);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class WorkspaceLayoutSerializerSplitBounds {
        private static final float MAIN_MIN = 0.10f;
        private static final float MAIN_MAX = 0.90f;
        private static final float SIDE_MIN = 0.10f;
        private static final float SIDE_MAX = 0.50f;
    }
}
