package io.github.ldev22live.gdxunity.editor.core.workspace;

import io.github.ldev22live.gdxunity.engine.scene.GameMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * The editor's World screen shell.
 *
 * <p>Under TD-112 (approved 2026-11-30; visual track V01), the default {@link Style#STUDIO} composition follows the owner's
 * 2026-11-27 reference ({@code docs/ui/urGameForge-target-2026-11-27.png}): branded urGameForge header, top workspace tabs with
 * camera selector, focused 7-icon left tool rail, dominant world viewport, collapsible right Properties inspector with World
 * Settings (preserving Map, Players, Rules, Genre, Mode and Customize), and bottom Assets | Layers | Console drawer bar with live
 * map size and save state. The prior TD-107 {@link Style#WORLD} composition remains selectable as a fallback until V09 sign-off.
 */
public final class WorldShell {
    /** Visible product brand shown in window titles and headers (TD-112; package and file formats remain unchanged). */
    public static final String BRAND_NAME = "urGameForge";
    /** Honest explanation shown for the disabled AI Assistant tab until approved UDX AI integration lands (roadmap A18/A19). */
    public static final String AI_ASSISTANT_DISABLED_REASON =
        "AI Assistant is disabled until approved UDX AI gateway integration is ready (roadmap A18/A19). Offline authoring works without AI.";

    /** Which composition the World screen uses. */
    public enum Style {
        /** TD-112 (V01): the 2026-11-27 urGameForge studio layout (the default). */
        STUDIO,
        /** TD-107 (A02): the 2026-11-25 scenario-editor bottom-bar layout, preserved as selectable fallback until V09 sign-off. */
        WORLD,
        /** The earlier UI M3b layout, kept as a compatibility alias. */
        CLASSIC;

        /** The style named by {@code value} ({@code studio}, {@code world} or {@code classic}, any case), or {@link #STUDIO} for null or blank. */
        public static Style parse(String value) {
            if (value == null || value.isBlank()) {
                return STUDIO;
            }
            return switch (value.trim().toLowerCase(Locale.ROOT)) {
                case "studio" -> STUDIO;
                case "world" -> WORLD;
                case "classic" -> CLASSIC;
                default -> throw new IllegalArgumentException("Unknown layout style '" + value + "' (expected studio, world or classic)");
            };
        }
    }

    /** A button of the category bar. */
    public record Category(String id, String label, WorldStrip.Section section, String notBuiltReason) {
        public Category {
            Objects.requireNonNull(id, "id cannot be null");
            Objects.requireNonNull(label, "label cannot be null");
        }

        /** The World strip section this category opens, if it is one. */
        public Optional<WorldStrip.Section> worldSection() {
            return Optional.ofNullable(section);
        }

        /** Why this category has nothing yet (shown instead of controls), or empty when it works. */
        public Optional<String> notBuilt() {
            return Optional.ofNullable(notBuiltReason);
        }
    }

    /** The Map category: the level itself (new level, size, lighting), the existing level actions. */
    public static final Category MAP = new Category("map", "Map", null, null);
    /** Player slots, map bounds and object ownership (roadmap A04, TD-108). */
    public static final Category PLAYERS = new Category("players", "Players", null, null);
    /** Triggers and objectives (roadmap A05, TD-109); advanced logic stays in visual scripts (Customize, Logic). */
    public static final Category RULES = new Category("rules", "Rules", null, null);

    /** Header height, in UI units (the reference's thin header). */
    public static final float HEADER_HEIGHT = 36f;
    /** Category bar height. */
    public static final float CATEGORY_BAR_HEIGHT = 34f;
    /** The palette row's height while a category with a palette is open. */
    public static final float PALETTE_ROW_HEIGHT = 96f;
    /** Footer height (Game Genre, Game Mode, Customize, Play) in the fallback {@link Style#WORLD} layout. */
    public static final float FOOTER_HEIGHT = 40f;
    /** Header height in {@link Style#STUDIO} (TD-112). */
    public static final float STUDIO_HEADER_HEIGHT = 44f;
    /** Top workspace tab bar height in {@link Style#STUDIO} (TD-112). */
    public static final float STUDIO_TAB_ROW_HEIGHT = 46f;
    /** Bottom drawer/status bar height in {@link Style#STUDIO} (TD-112). */
    public static final float STUDIO_STATUS_BAR_HEIGHT = 32f;
    /** Left 7-icon tool rail width in {@link Style#STUDIO} (TD-112). */
    public static final float STUDIO_RAIL_WIDTH = 48f;
    /** Default right Properties inspector width in {@link Style#STUDIO} when expanded (TD-112). */
    public static final float STUDIO_INSPECTOR_WIDTH = 280f;
    /** Default bottom drawer height in {@link Style#STUDIO} when Assets or Console is open (TD-112). */
    public static final float STUDIO_BOTTOM_DRAWER_HEIGHT = 200f;
    /** The share of the window the map must keep with drawers and inspector closed (TD-107, TD-112). */
    public static final float MIN_VIEWPORT_SHARE = 0.70f;
    /** The panel-state file of the {@link Style#STUDIO} style (TD-112). */
    public static final String STUDIO_LAYOUT_FILE_NAME = "workspace_layout_studio.json";
    /** The panel-state file of the {@link Style#WORLD} style, separate so layouts do not clobber each other. */
    public static final String LAYOUT_FILE_NAME = "workspace_layout_world.json";
    /** Selects the style for one run: {@code studio}, {@code world} or {@code classic}. */
    public static final String STYLE_VARIABLE = "GDXUNITY_EDITOR_LAYOUT";

    private WorldShell() {
    }

    /** The category bar for a scene in {@code mode}: Map, the World strip's sections for the mode, Players, Rules. */
    public static List<Category> categories(GameMode mode) {
        Objects.requireNonNull(mode, "mode cannot be null");
        List<Category> categories = new ArrayList<>();
        categories.add(MAP);
        for (WorldStrip.Section section : WorldStrip.sectionsFor(mode)) {
            categories.add(new Category(section.name().toLowerCase(Locale.ROOT), section.getLabel(), section, null));
        }
        categories.add(PLAYERS);
        categories.add(RULES);
        return categories;
    }

    /**
     * The share of a {@code width} × {@code height} window left to the map when the World style shows its header, category bar and
     * footer, plus the palette row when {@code paletteOpen}, with no side panel and no bottom drawer.
     */
    public static float viewportShare(float width, float height, boolean paletteOpen) {
        if (!(width > 0f) || !(height > 0f)) {
            throw new IllegalArgumentException("window size must be positive: " + width + " x " + height);
        }
        float bars = HEADER_HEIGHT + CATEGORY_BAR_HEIGHT + FOOTER_HEIGHT + (paletteOpen ? PALETTE_ROW_HEIGHT : 0f);
        return Math.max(0f, height - bars) / height;
    }

    /**
     * The share of a {@code width} × {@code height} window left to the world viewport in {@link Style#STUDIO} (TD-112), accounting
     * for the header, top workspace bar, bottom status bar, left 7-icon rail, optional expanded right inspector and optional open
     * bottom drawer.
     *
     * @throws IllegalArgumentException if {@code width} or {@code height} is not positive
     */
    public static float studioViewportShare(float width, float height, boolean inspectorOpen, boolean bottomDrawerOpen) {
        if (!(width > 0f) || !(height > 0f)) {
            throw new IllegalArgumentException("window size must be positive: " + width + " x " + height);
        }
        float verticalChrome = STUDIO_HEADER_HEIGHT + STUDIO_TAB_ROW_HEIGHT + STUDIO_STATUS_BAR_HEIGHT
            + (bottomDrawerOpen ? STUDIO_BOTTOM_DRAWER_HEIGHT : 0f);
        float horizontalChrome = STUDIO_RAIL_WIDTH + (inspectorOpen ? STUDIO_INSPECTOR_WIDTH : 0f);
        float viewW = Math.max(0f, width - horizontalChrome);
        float viewH = Math.max(0f, height - verticalChrome);
        return (viewW * viewH) / (width * height);
    }

    /**
     * The {@link Style#STUDIO} first-run panel state (TD-112): Layers (Outliner), Assets and Console drawers closed, right
     * Properties inspector open in {@link PanelLayout.DetailsMode#WITH_SELECTION} mode matching the 2026-11-27 reference.
     */
    public static WorkspaceLayoutConfig studioFirstRunLayout() {
        WorkspaceLayoutConfig config = new WorkspaceLayoutConfig();
        config.setOutlinerShown(false);
        config.setDetailsMode(PanelLayout.DetailsMode.WITH_SELECTION.name());
        config.setConsoleShown(false);
        config.setBottomPanelCollapsed(true);
        config.setSplitRatioRight(0.22f);
        return config;
    }

    /**
     * The World style's first-run panel state (TD-107 point 7): outliner, Details, console and the bottom drawer closed. Applied
     * when its own layout file does not exist yet; a classic layout file is never read for it.
     */
    public static WorkspaceLayoutConfig firstRunLayout() {
        WorkspaceLayoutConfig config = new WorkspaceLayoutConfig();
        config.setOutlinerShown(false);
        config.setDetailsMode(PanelLayout.DetailsMode.HIDDEN.name());
        config.setConsoleShown(false);
        config.setBottomPanelCollapsed(true);
        return config;
    }
}
