package io.github.ldev22live.gdxunity.editor.core.workspace;

import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.action.DefaultEditorActions;
import io.github.ldev22live.gdxunity.editor.core.action.EditorAction;
import io.github.ldev22live.gdxunity.editor.core.action.EditorActionRegistry;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Which of the editor's side and bottom panels are open (roadmap Appendix E1, milestones M1b.2 and M1b.4, TD-085). The World layout
 * has no permanent hierarchy, inspector or asset browser: the Outliner and the bottom panel (Content Browser and Output Log) start
 * closed, and Details shows while something is selected. Each can be opened at any time and the choice is saved with the layout
 * ({@link WorkspaceLayoutConfig}), so nothing becomes unreachable.
 */
public final class PanelLayout {
    /** Opens or closes the Outliner. */
    public static final String TOGGLE_OUTLINER = "window.toggle-outliner";
    /** Steps Details through {@link DetailsMode}. */
    public static final String CYCLE_DETAILS = "window.cycle-details";
    /** Opens or closes the Asset Library drawer (the Content Browser), at the bottom left (UI M3; its id predates the drawers). */
    public static final String TOGGLE_BOTTOM_PANEL = "window.toggle-bottom-panel";
    /** Opens or closes the Console drawer (Output Log and Profiler), at the bottom right (UI M3). */
    public static final String TOGGLE_CONSOLE = "window.toggle-console";
    private static final int GROUP_PANELS = 3;

    /** Persisted panel properties tracked for interactive vs. testing-aid mutation handling. */
    enum PanelField {
        OUTLINER,
        BOTTOM_PANEL,
        CONSOLE,
        DETAILS_MODE
    }

    /** When Details shows. */
    public enum DetailsMode {
        /** While an entity is selected (selection-aware, Appendix E1 and M1b.4). */
        WITH_SELECTION("with selection"),
        ALWAYS("always"),
        HIDDEN("hidden");

        private final String label;

        DetailsMode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        /** The mode after this one: with selection, always, hidden, and round again. */
        public DetailsMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        /** The mode with this name, or empty for null or an unknown name. */
        public static Optional<DetailsMode> parse(String name) {
            if (name == null) {
                return Optional.empty();
            }
            try {
                return Optional.of(valueOf(name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }
    }

    private WorkspaceLayoutConfig config;
    private Consumer<PanelField> mutationListener;

    /** Reads and writes the panel state of {@code config}, which is what the editor saves. */
    public PanelLayout(WorkspaceLayoutConfig config) {
        this.config = Objects.requireNonNull(config, "config cannot be null");
    }

    /** Returns the backing layout configuration currently bound to this panel controller. */
    public WorkspaceLayoutConfig getConfig() {
        return config;
    }

    /** Rebinds this panel controller to a different style's {@link WorkspaceLayoutConfig} on layout switch (V10-003 W-3). */
    public void setConfig(WorkspaceLayoutConfig config) {
        this.config = Objects.requireNonNull(config, "config cannot be null");
    }

    void setMutationListener(Consumer<PanelField> mutationListener) {
        this.mutationListener = mutationListener;
    }

    private void notifyMutated(PanelField field) {
        if (mutationListener != null) {
            mutationListener.accept(field);
        }
    }

    public boolean isOutlinerShown() {
        return config.isOutlinerShown();
    }

    /** Whether the Asset Library drawer is open. */
    public boolean isAssetLibraryShown() {
        return !config.isBottomPanelCollapsed();
    }

    /** Whether the Console drawer is open. */
    public boolean isConsoleShown() {
        return config.isConsoleShown();
    }

    /** Whether anything at the bottom is open: the Asset Library, the Console, or both side by side. */
    public boolean isBottomPanelShown() {
        return isAssetLibraryShown() || isConsoleShown();
    }

    public DetailsMode getDetailsMode() {
        return DetailsMode.parse(config.getDetailsMode()).orElse(DetailsMode.WITH_SELECTION);
    }

    /** Whether Details is open now. */
    public boolean isDetailsShown(boolean somethingSelected) {
        return switch (getDetailsMode()) {
            case WITH_SELECTION -> somethingSelected;
            case ALWAYS -> true;
            case HIDDEN -> false;
        };
    }

    public void toggleOutliner() {
        config.setOutlinerShown(!config.isOutlinerShown());
        notifyMutated(PanelField.OUTLINER);
    }

    /** Opens or closes the Asset Library drawer (the Content Browser); the Console is not touched. */
    public void toggleBottomPanel() {
        config.setBottomPanelCollapsed(!config.isBottomPanelCollapsed());
        notifyMutated(PanelField.BOTTOM_PANEL);
    }

    /** Opens or closes the Console drawer; the Asset Library is not touched. */
    public void toggleConsole() {
        config.setConsoleShown(!config.isConsoleShown());
        notifyMutated(PanelField.CONSOLE);
    }

    /**
     * Makes sure Details shows for a selection, for an action that leads there (Customize > Edit Material, M1b.4): a hidden Details
     * goes back to "with selection"; "always" is kept.
     *
     * @return whether the mode changed
     */
    public boolean revealDetails() {
        if (getDetailsMode() != DetailsMode.HIDDEN) {
            return false;
        }
        config.setDetailsMode(DetailsMode.WITH_SELECTION.name());
        notifyMutated(PanelField.DETAILS_MODE);
        return true;
    }

    /**
     * Hides the right Details / Properties panel in one step (TD-112 collapse button).
     *
     * @return whether the mode changed
     */
    public boolean hideDetails() {
        if (getDetailsMode() == DetailsMode.HIDDEN) {
            return false;
        }
        config.setDetailsMode(DetailsMode.HIDDEN.name());
        notifyMutated(PanelField.DETAILS_MODE);
        return true;
    }

    /** Steps Details to its next mode and returns it. */
    public DetailsMode cycleDetails() {
        DetailsMode next = getDetailsMode().next();
        config.setDetailsMode(next.name());
        notifyMutated(PanelField.DETAILS_MODE);
        return next;
    }

    /**
     * Registers the four panel actions in the Window menu (Outliner, Details, Asset Library, Console). Each reports the new state in the status bar. They change the editor's
     * layout, not the scene, so they are not undo steps.
     */
    public static void registerActions(EditorActionRegistry registry, EditorState editorState, PanelLayout panels) {
        Objects.requireNonNull(registry, "registry cannot be null");
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(panels, "panels cannot be null");
        // The drawers' names of the reference layout (UI M3b): Layers, Properties, Assets and Scripts
        registry.register(EditorAction.builder(TOGGLE_OUTLINER, "Layers", () -> {
                panels.toggleOutliner();
                editorState.setStatusMessage("Layers " + (panels.isOutlinerShown() ? "open" : "closed"), false);
            })
            .menu(DefaultEditorActions.MENU_WINDOW, GROUP_PANELS)
            .build());
        registry.register(EditorAction.builder(CYCLE_DETAILS, "Properties", () -> {
                DetailsMode mode = panels.cycleDetails();
                editorState.setStatusMessage("Properties: " + mode.getLabel(), false);
            })
            .menu(DefaultEditorActions.MENU_WINDOW, GROUP_PANELS)
            .build());
        registry.register(EditorAction.builder(TOGGLE_BOTTOM_PANEL, "Assets", () -> {
                panels.toggleBottomPanel();
                editorState.setStatusMessage("Assets " + (panels.isAssetLibraryShown() ? "open" : "closed"), false);
            })
            .menu(DefaultEditorActions.MENU_WINDOW, GROUP_PANELS)
            .build());
        registry.register(EditorAction.builder(TOGGLE_CONSOLE, "Scripts", () -> {
                panels.toggleConsole();
                editorState.setStatusMessage("Scripts " + (panels.isConsoleShown() ? "open" : "closed"), false);
            })
            .menu(DefaultEditorActions.MENU_WINDOW, GROUP_PANELS)
            .build());
    }
}
