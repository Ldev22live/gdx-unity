package io.github.ldev22live.gdxunity.editor.core.workspace;

/**
 * Serializable data model for workspace layout configuration.
 */
public class WorkspaceLayoutConfig {
    /** Default active workspace identifier. */
    public static final String DEFAULT_WORKSPACE_ID = "scene-editor";
    /** Default vertical share given to the upper viewport/side-panel area above the bottom dock. */
    public static final float DEFAULT_SPLIT_RATIO_MAIN = 0.72f;
    /** Default horizontal share given to the left Layers (Outliner) panel when open. */
    public static final float DEFAULT_SPLIT_RATIO_LEFT = 0.20f;
    /** Default horizontal share given to the right Properties (Details) panel when open. */
    public static final float DEFAULT_SPLIT_RATIO_RIGHT = 0.25f;
    /** Default horizontal share given to the Assets drawer when Assets and Console share the bottom dock. */
    public static final float DEFAULT_SPLIT_RATIO_BOTTOM = 0.60f;

    private int version = 1;
    private String activeWorkspaceId = DEFAULT_WORKSPACE_ID;
    private float splitRatioMain = DEFAULT_SPLIT_RATIO_MAIN;
    private float splitRatioLeft = DEFAULT_SPLIT_RATIO_LEFT;
    private float splitRatioRight = DEFAULT_SPLIT_RATIO_RIGHT;
    private float splitRatioBottom = DEFAULT_SPLIT_RATIO_BOTTOM;
    /** The World layout (roadmap M1b.2, TD-085) starts with the Asset Library (the Content Browser) closed. */
    private boolean bottomPanelCollapsed = true;
    /**
     * The Console drawer (Output Log and Profiler; UI M3) is open. A file from before UI M3 has no such field and reads as closed: the
     * Output Log used to share the bottom panel with the Content Browser, whose open state stays in {@code bottomPanelCollapsed}.
     */
    private boolean consoleShown = false;
    /** The World layout starts with the Outliner closed (TD-085). */
    private boolean outlinerShown = false;
    /** A {@link PanelLayout.DetailsMode} name; the World layout shows Details while something is selected (TD-085). */
    private String detailsMode = PanelLayout.DetailsMode.WITH_SELECTION.name();

    public WorkspaceLayoutConfig() {}

    /** Returns an independent shallow copy of all persisted workspace layout fields. */
    public WorkspaceLayoutConfig copy() {
        WorkspaceLayoutConfig copy = new WorkspaceLayoutConfig();
        copy.version = this.version;
        copy.activeWorkspaceId = this.activeWorkspaceId;
        copy.splitRatioMain = this.splitRatioMain;
        copy.splitRatioLeft = this.splitRatioLeft;
        copy.splitRatioRight = this.splitRatioRight;
        copy.splitRatioBottom = this.splitRatioBottom;
        copy.bottomPanelCollapsed = this.bottomPanelCollapsed;
        copy.consoleShown = this.consoleShown;
        copy.outlinerShown = this.outlinerShown;
        copy.detailsMode = this.detailsMode;
        return copy;
    }

    public boolean isOutlinerShown() { return outlinerShown; }
    public void setOutlinerShown(boolean outlinerShown) { this.outlinerShown = outlinerShown; }

    public String getDetailsMode() { return detailsMode; }
    public void setDetailsMode(String detailsMode) { this.detailsMode = detailsMode; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public String getActiveWorkspaceId() { return activeWorkspaceId; }
    public void setActiveWorkspaceId(String activeWorkspaceId) { this.activeWorkspaceId = activeWorkspaceId; }

    public float getSplitRatioMain() { return splitRatioMain; }
    public void setSplitRatioMain(float splitRatioMain) { this.splitRatioMain = splitRatioMain; }

    public float getSplitRatioLeft() { return splitRatioLeft; }
    public void setSplitRatioLeft(float splitRatioLeft) { this.splitRatioLeft = splitRatioLeft; }

    public float getSplitRatioRight() { return splitRatioRight; }
    public void setSplitRatioRight(float splitRatioRight) { this.splitRatioRight = splitRatioRight; }

    public float getSplitRatioBottom() { return splitRatioBottom; }
    public void setSplitRatioBottom(float splitRatioBottom) { this.splitRatioBottom = splitRatioBottom; }

    public boolean isConsoleShown() { return consoleShown; }
    public void setConsoleShown(boolean consoleShown) { this.consoleShown = consoleShown; }

    public boolean isBottomPanelCollapsed() { return bottomPanelCollapsed; }
    public void setBottomPanelCollapsed(boolean bottomPanelCollapsed) { this.bottomPanelCollapsed = bottomPanelCollapsed; }
}
