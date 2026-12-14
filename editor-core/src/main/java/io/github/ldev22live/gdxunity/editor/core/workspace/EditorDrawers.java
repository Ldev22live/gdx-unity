package io.github.ldev22live.gdxunity.editor.core.workspace;

import java.util.List;
import java.util.Objects;

/**
 * The editor's tool drawers and workspace tabs (UI M3, TD-112): every tool the World offers, each opened and closed on its own so the map
 * stays the main view. Nothing here draws; it names the drawers, where each sits and the action that opens or closes it, so the toolbar,
 * the status bar, the Window menu and the tests agree on one list.
 *
 * <ul>
 *   <li>The map's tools, the first tabs of the tab row (from the World strip's sections): Terrain, Objects, Buildings and Characters.
 *       Each shows its settings in the Properties panel, and pressing it again closes it.</li>
 *   <li>Centre workspace tab: Scripts opens the visual scripting graph editor ({@code .graph} UVSG, TD-029/TD-114) and pressing it again
 *       returns to the World map.</li>
 *   <li>Docked, beside the map: Layers (the scene hierarchy) on the left; Properties and the AI Assistant on the right, one above
 *       the other when both are open; Assets and Console (the Output Log and Profiler) at the bottom, side by side when both are open.
 *       Docked drawers are resized by dragging their edge, and the editor remembers which are open.</li>
 * </ul>
 */
public final class EditorDrawers {
    /** Where a drawer or workspace tab opens. */
    public enum Place {
        /** Over the map, opened from the World strip. */
        MAP,
        /** In the centre workspace area (e.g. Visual Scripting). */
        CENTER,
        LEFT,
        RIGHT,
        BOTTOM
    }

    /**
     * One drawer.
     *
     * @param label    its name on its button
     * @param place    where it opens
     * @param actionId the editor action that opens and closes it; null for the World strip's drawers, opened by the strip itself
     * @param section  the World strip section that opens it, or null for a docked drawer
     */
    public record Drawer(String label, Place place, String actionId, WorldStrip.Section section) {
        public Drawer {
            Objects.requireNonNull(label, "label cannot be null");
            Objects.requireNonNull(place, "place cannot be null");
            if ((place == Place.MAP) != (section != null) || (place == Place.MAP) == (actionId != null)) {
                throw new IllegalArgumentException(label + ": a map drawer has a World strip section and no action, a docked one an action");
            }
        }
        /** Label shown on the bottom drawer shortcut bar (TD-112: Console for the log/profiler drawer, matching Assets | Layers | Console). */
        public String statusBarLabel() {
            return PanelLayout.TOGGLE_CONSOLE.equals(actionId) ? "Console" : label;
        }
    }

    /** The Visual Scripting workspace tab's open and close action (registered by the editor, which owns the centre tabs). */
    public static final String TOGGLE_SCRIPTS = "window.toggle-scripts";

    /** The AI Assistant's open and close action (registered by the editor, which owns the assistant). */
    public static final String TOGGLE_ASSISTANT = "window.toggle-assistant";

    /**
     * The drawers and workspace tabs in order (TD-112, UI M3b): the World strip's four, then top-bar tabs Assets, Layers, Scripts
     * (Visual Scripting) and AI Assistant, followed by status-bar-only docked drawers Console and Properties.
     */
    public static final List<Drawer> ALL = List.of(
        new Drawer("Terrain", Place.MAP, null, WorldStrip.Section.TERRAIN),
        new Drawer("Objects", Place.MAP, null, WorldStrip.Section.OBJECTS),
        new Drawer("Buildings", Place.MAP, null, WorldStrip.Section.BUILDINGS),
        new Drawer("Characters", Place.MAP, null, WorldStrip.Section.CHARACTERS),
        new Drawer("Assets", Place.BOTTOM, PanelLayout.TOGGLE_BOTTOM_PANEL, null),
        new Drawer("Layers", Place.LEFT, PanelLayout.TOGGLE_OUTLINER, null),
        new Drawer("Scripts", Place.CENTER, TOGGLE_SCRIPTS, null),
        new Drawer("AI Assistant", Place.RIGHT, TOGGLE_ASSISTANT, null),
        new Drawer("Console", Place.BOTTOM, PanelLayout.TOGGLE_CONSOLE, null),
        new Drawer("Properties", Place.RIGHT, PanelLayout.CYCLE_DETAILS, null));

    /** The Properties panel's drawer: shown or hidden from the status bar, not a tab. */
    public static final String PROPERTIES = "Properties";

    /** The Console drawer (Output Log &amp; Profiler): shown or hidden from the status bar, independent of Scripts. */
    public static final String CONSOLE = "Console";

    private EditorDrawers() {
    }

    /** The docked drawers around the viewport (Assets, Layers, AI Assistant, Console, Properties), excluding centre tabs. */
    public static List<Drawer> docked() {
        return ALL.stream().filter(d -> d.place() != Place.MAP && d.place() != Place.CENTER).toList();
    }

    /** The top workspace bar tabs after the map drawers: Assets, Layers, Scripts and AI Assistant. */
    public static List<Drawer> tabs() {
        return ALL.stream()
            .filter(d -> d.place() != Place.MAP && !d.label().equals(PROPERTIES) && !d.label().equals(CONSOLE))
            .toList();
    }
}
