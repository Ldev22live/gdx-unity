package io.github.ldev22live.gdxunity.editor.desktop;

import io.github.ldev22live.gdxunity.editor.desktop.ui.PropertiesPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.world.MinimapView;
import io.github.ldev22live.gdxunity.editor.desktop.ui.world.PlayersPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.world.RulesPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.world.SelectionCard;
import io.github.ldev22live.gdxunity.editor.desktop.ui.world.WorldCategories;
import io.github.ldev22live.gdxunity.editor.core.scenario.RulesEditor;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshDraftKeeper;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioEditor;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorldShell;
import io.github.ldev22live.gdxunity.editor.core.action.HeaderMenus;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop;
import io.github.ldev22live.gdxunity.editor.core.profile.ProfilerReport;
import io.github.ldev22live.gdxunity.editor.core.asset.SpriteReload;
import io.github.ldev22live.gdxunity.editor.core.asset.AssetChangeWatcher;
import io.github.ldev22live.gdxunity.editor.core.asset.AssetPlacement;
import io.github.ldev22live.gdxunity.editor.core.agent.tools.MaterialAssignTool;
import io.github.ldev22live.gdxunity.editor.core.material.MaterialAssignment;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorkspaceNavigator;
import io.github.ldev22live.gdxunity.engine.core.profile.FrameProfiler;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetType;
import io.github.ldev22live.gdxunity.editor.core.component.ComponentCatalog;
import io.github.ldev22live.gdxunity.editor.core.inspector.ComponentEditorRegistry;
import io.github.ldev22live.gdxunity.editor.desktop.audit.EditabilityAudit;
import io.github.ldev22live.gdxunity.editor.desktop.audit.TemplateRatings;
import io.github.ldev22live.gdxunity.editor.desktop.ui.graph.GraphEditorPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.ScrollingBar;
import io.github.ldev22live.gdxunity.editor.desktop.ui.SkeletonOverlayRenderer;
import io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.AnimatorComponentEditorProvider;
import io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.ModelComponentEditorProvider;
import io.github.ldev22live.gdxunity.editor.desktop.ui.timeline.AnimationsPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.timeline.CharacterCreatorPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.timeline.TimelinePanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.music.MusicStudioPanel;
import io.github.ldev22live.gdxunity.editor.audio.MusicSession;
import io.github.ldev22live.gdxunity.engine.audio.song.Channel;
import io.github.ldev22live.gdxunity.editor.animation.AnimationAssets;
import io.github.ldev22live.gdxunity.editor.animation.ClipLibrary;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewKind;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportLayout;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.MultiViewportArea;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.ScenePaneFactory;
import io.github.ldev22live.gdxunity.editor.sculpt.SculptActions;
import io.github.ldev22live.gdxunity.editor.sculpt.SculptAssets;
import io.github.ldev22live.gdxunity.editor.sculpt.SculptSession;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainEditTool;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainHeightmapExportTool;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainPathTool;
import io.github.ldev22live.gdxunity.editor.terrain.LevelActions;
import io.github.ldev22live.gdxunity.editor.terrain.LevelSession;
import io.github.ldev22live.gdxunity.editor.terrain.LevelViewportInteraction;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainAssets;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainSession;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainViewportInteraction;
import io.github.ldev22live.gdxunity.editor.sculpt.SculptViewportInteraction;
import io.github.ldev22live.gdxunity.editor.animation.AnimationPlayModeExtension;
import io.github.ldev22live.gdxunity.editor.animation.TimelineSession;
import io.github.ldev22live.gdxunity.engine.animation.AnimatedProperties;
import io.github.ldev22live.gdxunity.engine.animation.AnimatorComponent;
import io.github.ldev22live.gdxunity.engine.desktop.GameComponentSerializers;
import io.github.ldev22live.gdxunity.engine.render.ModelAssets;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.GraphScriptComponentEditorProvider;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphAssets;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphExecutionTrace;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphPlayModeExtension;
import io.github.ldev22live.gdxunity.editor.visualscript.ProjectNodeCatalog;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphScriptComponent;
import io.github.ldev22live.gdxunity.engine.visualscript.NodeRegistry;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.ViewportMode;
import io.github.ldev22live.gdxunity.editor.core.action.DefaultEditorActions;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.editor.core.play.GameViewPlayModeExtension;
import io.github.ldev22live.gdxunity.editor.core.project.EditorLaunchOptions;
import io.github.ldev22live.gdxunity.editor.core.project.EditorProject;
import io.github.ldev22live.gdxunity.editor.core.project.EditorProjectLocator;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectStoreFactory;
import io.github.ldev22live.gdxunity.editor.core.file.RecentFiles;
import io.github.ldev22live.gdxunity.editor.core.project.GameExportCommand;
import io.github.ldev22live.gdxunity.editor.core.project.GameExporter;
import io.github.ldev22live.gdxunity.editor.core.project.PlatformDirectories;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateGallery;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateProject;
import io.github.ldev22live.gdxunity.editor.desktop.ui.TemplateGalleryScreen;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import io.github.ldev22live.gdxunity.editor.core.action.EditorAction;
import io.github.ldev22live.gdxunity.editor.core.action.EditorActionRegistry;
import io.github.ldev22live.gdxunity.editor.core.command.RenameEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.GameModeProfile;
import io.github.ldev22live.gdxunity.editor.core.file.EditorDialogService;
import io.github.ldev22live.gdxunity.editor.core.file.NonInteractiveDialogService;
import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import io.github.ldev22live.gdxunity.editor.core.input.EditorKeyboardDispatcher;
import io.github.ldev22live.gdxunity.editor.core.log.EditorLog;
import io.github.ldev22live.gdxunity.editor.core.input.ViewportCameraController3D;
import io.github.ldev22live.gdxunity.editor.core.viewport.ModeSwitchingViewportInteraction;
import io.github.ldev22live.gdxunity.editor.core.viewport.SceneViewportInteraction2D;
import io.github.ldev22live.gdxunity.editor.core.viewport.SceneViewportInteraction3D;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportFocus;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportInteraction;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeState;
import io.github.ldev22live.gdxunity.editor.desktop.ui.EditorSkinFactory;
import io.github.ldev22live.gdxunity.editor.desktop.ui.EditorFooter;
import io.github.ldev22live.gdxunity.editor.desktop.ui.EditorStatusBar;
import io.github.ldev22live.gdxunity.editor.core.ToolMode;
import io.github.ldev22live.gdxunity.editor.desktop.ui.ActionTextButton;
import io.github.ldev22live.gdxunity.editor.desktop.ui.EditorToolbar;
import io.github.ldev22live.gdxunity.editor.desktop.ui.HierarchyPanel;
import io.github.ldev22live.gdxunity.editor.desktop.file.TinyFileDialogService;
import io.github.ldev22live.gdxunity.editor.desktop.ui.InspectorPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.OutputLogPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.profiler.GlCounters;
import io.github.ldev22live.gdxunity.editor.desktop.ui.profiler.ProfilerPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.TabbedPanel;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.editor.core.convert.GenreConversionService;
import io.github.ldev22live.gdxunity.editor.core.convert.GenreSwitch;
import io.github.ldev22live.gdxunity.editor.desktop.convert.GlModelSpriteBaker;
import io.github.ldev22live.gdxunity.editor.desktop.ui.menu.ContextMenu;
import io.github.ldev22live.gdxunity.editor.desktop.ui.menu.CustomizeMenu;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.ModelingNoticePanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.menu.EditorMenuBar;
import io.github.ldev22live.gdxunity.editor.core.workspace.CustomizeGateway;
import io.github.ldev22live.gdxunity.editor.core.workspace.EditorDrawers;
import io.github.ldev22live.gdxunity.editor.core.workspace.PanelLayout;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorkspaceLayoutPersistence;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorldStrip;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.WorldStripBar;
import io.github.ldev22live.gdxunity.editor.core.workspace.Workspace;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.SceneViewportWidget;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.ViewportGridRenderer3D;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.SculptToolbar;
import io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.ViewportOverlayToolbar;
import com.badlogic.gdx.graphics.Color;
import io.github.ldev22live.gdxunity.engine.render.components.ShapeRendererComponent;
import io.github.ldev22live.gdxunity.engine.render.SceneRenderer2D;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.editor.desktop.ui.GameModeScreen;
import io.github.ldev22live.gdxunity.editor.desktop.ui.GameGenreSelector;
import io.github.ldev22live.gdxunity.editor.desktop.ui.PlayAsSelector;
import io.github.ldev22live.gdxunity.editor.core.play.PlayAsChoices;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;
import io.github.ldev22live.gdxunity.editor.desktop.ui.GameModeSelector;
import io.github.ldev22live.gdxunity.editor.desktop.ui.ProfileFixButtons;
import io.github.ldev22live.gdxunity.editor.desktop.ui.sprite.SpriteStudioPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.sprite.TilemapStudioPanel;
import io.github.ldev22live.gdxunity.engine.render.SceneRenderer3D;
import io.github.ldev22live.gdxunity.engine.render.camera.OrthographicCamera2D;
import io.github.ldev22live.gdxunity.engine.render.camera.PerspectiveCamera3D;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;

import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Main LibGDX Application for the desktop editor shell.
 * Coordinates scene view rendering (off-screen, TD-024) and scene2d UI panels on a single OpenGL window.
 */
public class EditorApplication extends ApplicationAdapter {
    /** World position the editor view centers on at startup and on Reset View (center of the sample scene). */
    static final float DEFAULT_VIEW_CENTER_X = 320f;
    static final float DEFAULT_VIEW_CENTER_Y = 240f;

    static final List<String> MENU_ORDER = List.of(
        DefaultEditorActions.MENU_FILE, DefaultEditorActions.MENU_EDIT, DefaultEditorActions.MENU_CREATE,
        DefaultEditorActions.MENU_TOOLS, DefaultEditorActions.MENU_WINDOW, DefaultEditorActions.MENU_HELP);

    /** Height of, and gap between, the labelled buttons in the top bar. */
    static final float BAR_BUTTON_HEIGHT = 26f;
    static final float BAR_BUTTON_GAP = 4f;

    static final String ACTION_RESET_VIEW = "view.reset";
    static final String ACTION_FIT_WORLD = "view.fit-world";
    static final String ACTION_TOGGLE_GRID = "window.toggle-grid";
    static final String ACTION_TOGGLE_SNAP = "window.toggle-snap";
    static final String ACTION_TOGGLE_PHYSICS_DEBUG = "window.toggle-physics-debug";
    /** The Visual Scripting workspace tab's action; the same id as {@link EditorDrawers#TOGGLE_SCRIPTS} (a test checks it). */
    static final String ACTION_TOGGLE_SCRIPTS = "window.toggle-scripts";
    /** The AI Assistant drawer's action; the same id as {@link EditorDrawers#TOGGLE_ASSISTANT} (a test checks it). */
    static final String ACTION_TOGGLE_ASSISTANT = "window.toggle-assistant";
    static final String ACTION_TOGGLE_THEME = "window.toggle-theme";
    static final String ACTION_RENAME = "edit.rename";
    /** Opens the mode screen: pick 2D, 2.5D or 3D for a new scene (TD-067). */
    static final String ACTION_NEW_SCENE_SCREEN = "file.new-scene-screen";
    /** Opens the template gallery: an empty start or a sample as a new project (roadmap M1.4, TD-086). */
    static final String ACTION_NEW_GAME = "file.new-game";
    static final String ACTION_FOCUS_SELECTION = "view.focus-selection";

    /** Actions in the Outliner right-click menu. */
    static final List<String> OUTLINER_CONTEXT_ACTIONS = List.of(
        DefaultEditorActions.CREATE_EMPTY_ENTITY, ACTION_RENAME,
        DefaultEditorActions.EDIT_DUPLICATE, DefaultEditorActions.EDIT_DELETE,
        DefaultEditorActions.PREFAB_CREATE, DefaultEditorActions.PREFAB_APPLY,
        DefaultEditorActions.PREFAB_REVERT, DefaultEditorActions.PREFAB_UNPACK);
    /** The Console drawer's first tab (UI M3). */
    private static final int CONSOLE_TAB_LOG = 0;
    /** Where the editor's frames go (roadmap M9.6); the editor records frames only while this tab of the Console is shown. */
    private static final int CONSOLE_TAB_PROFILER = 1;
    static final int CENTER_TAB_WORLD = 0;
    /** The game as it plays: Play switches to it and Stop switches back. */
    static final int CENTER_TAB_SCENE = 1;
    /** Clip library and Timeline (TD-044). */
    private static final int CENTER_TAB_ANIMATIONS = 2;
    /** The node graph editor, with code generation (TD-044). */
    static final int CENTER_TAB_GRAPH = 3;
    private static final int CENTER_TAB_MUSIC = 4;
    /** The Sprites tab (TD-066). */
    private static final int CENTER_TAB_SPRITES = 5;
    /** The Tiles tab (TD-066, milestone E). */
    private static final int CENTER_TAB_TILES = 6;
    /** The centre tabs' titles, in the index order above; the Customize gateway maps them to workspaces (M1b.7). */
    private static final List<String> CENTER_TAB_TITLES = List.of(Workspace.TAB_WORLD, Workspace.TAB_SCENE, Workspace.TAB_ANIMATIONS,
        Workspace.TAB_VISUAL_SCRIPTING, Workspace.TAB_MUSIC, Workspace.TAB_SPRITES, Workspace.TAB_TILES);
    /** System property naming a song to open at startup (a testing aid, not a user setting). */
    static final String OPEN_SONG_PROPERTY = "gdxunity.openSong";

    private static final float TOOLBAR_HEIGHT = 34f;
    /** The reference layout's header and tab row heights (UI M3b). */
    private static final float HEADER_HEIGHT = 44f;
    private static final float TAB_ROW_HEIGHT = 46f;
    /** The logo before "urGameForge" in the header: the window icon, from the classpath. */
    private static final String LOGO_RESOURCE = "urgameforge-icon-64.png";
    private static final float LOGO_SIZE = 26f;
    /** Size of the header's Save, Undo and Redo icon buttons. */
    private static final float HEADER_ICON_SIZE = 32f;
    /** Size of the circular Play / Stop button in the urGameForge studio header (TD-112, V01). */
    private static final float STUDIO_PLAY_BUTTON_SIZE = 34f;
    /** Height reserved for the tabbed World Settings drawer (General, Lighting, Water, Players, Rules) inside Properties (TD-112, V01, V04, V05). */
    private static final float STUDIO_WORLD_SETTINGS_HEIGHT = 240f;
    private static final int WORLD_SETTINGS_TAB_GENERAL = 0;
    private static final int WORLD_SETTINGS_TAB_LIGHTING = 1;
    private static final int WORLD_SETTINGS_TAB_WATER = 2;
    private static final int WORLD_SETTINGS_TAB_PLAYERS = 3;
    private static final int WORLD_SETTINGS_TAB_RULES = 4;
    /** Width of the tab row's view drop-down. */
    private static final float VIEW_SELECT_WIDTH = 150f;
    /** Size of a tool rail button, and the gap between the tools and the view toggles. */
    private static final float RAIL_BUTTON_SIZE = 36f;
    private static final float RAIL_GAP = 10f;
    private static final float STATUS_BAR_HEIGHT = 24f;
    /** The World-first footer's height (M1b.3): room for the 26-pixel play and mode buttons. */
    private static final float FOOTER_HEIGHT = 36f;
    private static final float RENAME_FIELD_WIDTH = 260f;

    // 3D view. Scene units are pixel-sized (the sample scene spans 640x480), so distances and speeds are large.
    private static final float VIEW3D_FIELD_OF_VIEW = 60f;
    private static final float VIEW3D_NEAR_PLANE = 1f;
    private static final float VIEW3D_FAR_PLANE = 50000f;
    /** Initial 3D camera offset from the view center: raised and pulled back to look slightly down at the scene. */
    private static final float VIEW3D_CAMERA_HEIGHT = 520f;
    private static final float VIEW3D_CAMERA_DISTANCE = 900f;
    /** Pan speed per pixel, scaled by camera distance / 10 inside ViewportCameraController3D. */
    private static final float VIEW3D_PAN_SENSITIVITY = 0.022f;
    /** Fly speed in world units per second. */
    private static final float VIEW3D_FLY_SPEED = 400f;
    /** Dolly distance per mouse-wheel notch. */
    private static final float VIEW3D_DOLLY_STEP = 60f;
    /** Ambient light in the editor views, brighter than the runtime default so unlit sides stay readable. */
    private static final Color EDITOR_AMBIENT_LIGHT = new Color(0.35f, 0.35f, 0.38f, 1f);
    /** Sky light intensity of the startup scene: about half, so sunlit and shaded sides stay distinct. */
    static final float INITIAL_SKY_INTENSITY = 0.5f;
    /** Classic editor layout file name, stored per user in {@link PlatformDirectories#settingsDir()} (TD-033). */
    static final String LAYOUT_FILE_NAME = WorkspaceLayoutPersistence.CLASSIC_LAYOUT_FILE_NAME;
    /** Where the arrangement of the 3D view panes is saved, next to the other editor settings. */
    static final String VIEWPORT_LAYOUT_FILE_NAME = "viewport_layout.json";
    /** Editor theme, stored per user in {@link PlatformDirectories#settingsDir()} (TD-033). */
    static final String THEME_FILE_NAME = "editor_theme.json";
    /** Output Log source name for startup and smoke-test messages. */
    private static final String LOG_SOURCE = "Editor";
    /** Folder of sample game scenes inside the project, offered by File → Open Sample (TD-034). */
    static final String SAMPLES_FOLDER = "samples";

    private final EditorState editorState;
    private final OrthographicCamera2D sceneCamera;
    private final SceneRenderer2D sceneRenderer;

    private final io.github.ldev22live.gdxunity.engine.core.asset.AssetCatalog assetCatalog;
    /** Notices assets edited, added or deleted on disk while the editor runs, and reloads the ones in use (Phase 13-C). */
    private final AssetChangeWatcher assetWatcher;
    /** Pictures of the project's models for the Content Browser, drawn on demand (Phase 13-C). */
    private final io.github.ldev22live.gdxunity.editor.desktop.ui.ModelThumbnails modelThumbnails;
    private io.github.ldev22live.gdxunity.editor.desktop.ui.AssetBrowserPanel assetBrowserPanel;
    private final io.github.ldev22live.gdxunity.engine.core.asset.AssetService assetService;

    private final PlayModeController playModeController;
    private final io.github.ldev22live.gdxunity.editor.core.gizmo.GizmoInteractionController gizmoController;
    private final io.github.ldev22live.gdxunity.editor.core.gizmo.ColliderGizmoController colliderController;
    private final io.github.ldev22live.gdxunity.editor.desktop.ui.TransformGizmoRenderer gizmoRenderer;
    private final io.github.ldev22live.gdxunity.editor.desktop.ui.PhysicsDebugRenderer physicsDebugRenderer;

    private final io.github.ldev22live.gdxunity.editor.core.workspace.WorkspaceManager workspaceManager;
    private final io.github.ldev22live.gdxunity.editor.desktop.workspaces.SceneEditorWorkspace sceneEditorWorkspace;
    private final WorkspaceLayoutPersistence layoutPersistence;
    /** Which World composition is shown (TD-107): chosen per run with GDXUNITY_EDITOR_LAYOUT, switched from Settings → Panels. */
    private WorldShell.Style layoutStyle;
    /** The World layout's minimap; disposed when the UI is rebuilt. */
    private MinimapView minimapView;
    /** The map's view in the current layout, measured at the end of a smoke test (A02). */
    private Actor worldViewActor;
    private final Vector3 viewCentreScratch = new Vector3();
    private final io.github.ldev22live.gdxunity.editor.core.input.EditorKeyboardDispatcher keyboardDispatcher;
    /** The open project (TD-033): asset root, scene dialogs and scripts are inside it. */
    private final EditorProject project;
    private final EditorLaunchOptions launchOptions;
    /** Last sculpt tool picked in the STUDIO shell so switching away and back to Sculpt resumes it (V02-003). */
    private LevelSession.Tool lastStudioSculptTool = LevelSession.Tool.RAISE;
    /** Testing aid (V02): optional tool mode (and :focus suffix) applied on first frame for live gizmo verification. */
    private String toolAid;
    /** Frames rendered so far; only counted in smoke-test mode. */
    private int smokeTestFramesRendered;
    /** Errors seen when a smoke test ended; read by the launcher after the application loop returns. */
    private List<EditorLog.Entry> smokeTestErrors = List.of();
    /** Set by {@code --play}: Play starts on the first frame, once the UI exists. */
    private boolean playOnFirstFrame;
    /** The drawers the testing aid {@link #DRAWER_VARIABLE} opens on the first frame, or null. */
    private String drawerAid;
    /** The World layout's category bar, or null in the studio and classic layouts. */
    private WorldCategories worldCategories;
    /** The Properties panel in the studio layout (TD-112), used to expand World Settings on demand. */
    private PropertiesPanel studioPropertiesPanel;
    /** Sub-tabs inside World Settings in the studio layout: General, Players and Rules (TD-112). */
    private TabbedPanel studioWorldSettingsTabs;

    private final io.github.ldev22live.gdxunity.editor.core.agent.service.AssistantService assistantService;
    private io.github.ldev22live.gdxunity.editor.desktop.ui.AssistantPanel assistantPanel;

    private final io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeManager themeManager;
    private EditorSkinFactory skinFactory;
    private Skin skin;
    private Stage uiStage;

    private final EditorActionRegistry actionRegistry = new EditorActionRegistry();
    private final PerspectiveCamera3D sceneCamera3D;
    private final ViewportCameraController3D cameraController3D;
    private final SceneRenderer3D sceneRenderer3D;
    private final SceneViewportInteraction3D viewportInteraction3D;
    private final ViewportInteraction viewportInteraction;
    private SceneViewportWidget sceneViewport;
    /** The Scene tab's view: the playing game through its camera, drawn by the same workspace as the Viewport. */
    private SceneViewportWidget gameViewport;
    /** The panes of the 3D scene view (TD-039); shown instead of the single view while editing in 3D. */
    private MultiViewportArea multiViewport;
    /** The Assets drawer's Import tab (UI M4); its worker thread is stopped with the editor. */
    private io.github.ldev22live.gdxunity.editor.desktop.ui.PackImportPanel packImportPanel;
    /** The Assets drawer's tabs: Project, Import (UI M4), Poly Haven (UI M5) and ambientCG (UI M6). */
    private TabbedPanel assetLibraryTabs;
    /** The level palette (TD-083); it owns the Objects and Buildings thumbnails (M2b.3), freed with the editor. */
    private io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.LevelPalette levelPaletteView;
    /** The see-through preview of the armed prefab in every view (PP-GHOST); owned here. */
    private io.github.ldev22live.gdxunity.editor.desktop.ui.PlacementGhostRenderer placementGhostRenderer;
    /** The Assets drawer's Poly Haven tab (UI M5, TD-095); its worker thread is stopped with the editor. */
    private io.github.ldev22live.gdxunity.editor.desktop.ui.ProviderLibraryPanel polyHavenPanel;
    /** Where online providers' catalogues are kept for offline use (TD-095): {@code <settings>/cache/asset-library}. */
    private final File assetLibraryCacheDir;
    /** Tab index of the Assets drawer's Poly Haven tab. */
    private static final int ASSET_TAB_POLY_HAVEN = 2;
    /** The Assets drawer's ambientCG tab (UI M6, TD-095); its worker thread is stopped with the editor. */
    private io.github.ldev22live.gdxunity.editor.desktop.ui.ProviderLibraryPanel ambientCgPanel;
    /** Tab index of the Assets drawer's ambientCG tab. */
    private static final int ASSET_TAB_AMBIENT_CG = 3;
    /**
     * Testing aid (UI M5, M6): GDXUNITY_EDITOR_LIBRARY_SEARCH=[textures:|ambientcg:]<words>[!] opens the Assets drawer's Poly Haven tab
     * (or the ambientCG tab) on the first frame, searches the words among Poly Haven's models (or textures, or ambientCG's materials) and
     * selects the first result; a final {@code !} also presses Download at its preferred resolution into the open project, and a final
     * {@code +} presses Place in world (a model) or Apply to selection (a material) once it is in the project (UI M7). It goes online,
     * as a person's search would.
     */
    private static final String LIBRARY_SEARCH_VARIABLE = "GDXUNITY_EDITOR_LIBRARY_SEARCH";
    private String librarySearchAid;
    /** The header's logo (UI M3b); created once, disposed with the editor. */
    private com.badlogic.gdx.graphics.Texture logoTexture;
    /** The scenes the full-map view has framed already; weak, so closed scenes are not kept (UI M2). */
    private final java.util.Set<Scene> worldFramedScenes = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private ViewportLayout viewportLayout;
    private File viewportLayoutFile;
    private ScenePaneFactory scenePaneFactory;

    private final EditorLog editorLog = new EditorLog();
    private SceneFileController sceneFiles;
    /** Draws models into sprites for Convert to 2D Platformer (TD-119); made with the first conversion, owned here. */
    private GlModelSpriteBaker spriteBaker;
    private GenreConversionService genreConversion;
    /** The Game Genre drop-downs' switch (TD-120), made on first use. */
    private GenreSwitch genreSwitch;
    /** Testing aid {@link #CONVERT_VARIABLE}, waiting for its frame. */
    private String convertAid = System.getenv(CONVERT_VARIABLE);
    private int convertAidFrames;
    /** Native file dialogs, or a non-interactive stand-in in smoke tests; also used by the Visual Scripting import (TD-045). */
    private EditorDialogService editorDialogs;
    private ContextMenu renamePopup;
    /** The header's Create menu and its Project / Settings menus, rebuilt with the UI. */
    private EditorMenuBar createMenuBar;
    private EditorMenuBar headerMenuBar;
    /** The menu {@link #OPEN_MENU_VARIABLE} still has to open, or null. */
    private String pendingMenuAid = System.getenv(OPEN_MENU_VARIABLE);
    private int menuAidFrames;
    /** The entries of {@link #PLAY_AS_VARIABLE} still to apply, and the frames counted towards the next one. */
    private final ArrayDeque<String> playAsAid = playAsAidEntries(System.getenv(PLAY_AS_VARIABLE));
    private int playAsAidFrames;
    private GameModeScreen gameModeScreen;
    /** Project > New Game... (roadmap M1.4); owns its preview texture. */
    private TemplateGalleryScreen templateGallery;
    /** The Details editors, which the gallery's ratings (roadmap M1.7) judge editability by; set when the panels are built. */
    private ComponentEditorRegistry<Table> detailEditors;
    /** The user's projects folder, where the gallery makes new projects. */
    private final File projectsDir;
    /** Testing aid: {@value #SHOW_GALLERY_VARIABLE} opens the gallery on the first frame, with this template selected (null: the first). */
    private boolean galleryOnFirstFrame;
    /**
     * Testing aid: frames left before {@value #EDIT_MODEL_VARIABLE} runs Customize > Edit 3D Model on the selection (M3c.4); negative
     * when it is not set.
     */
    private int editModelAidFrames = -1;
    private String galleryAidSelection;
    private int selectedConsoleTab = CONSOLE_TAB_LOG;
    /** The Profiler's record of recent frames (roadmap M9.6). */
    private final FrameProfiler frameProfiler = new FrameProfiler();
    private final int editorUpdateSection = frameProfiler.section("Editor update", FrameProfiler.ROOT);
    private final int sceneViewSection = frameProfiler.section("Scene view", FrameProfiler.ROOT);
    private final int editorUiSection = frameProfiler.section("Editor UI", FrameProfiler.ROOT);
    private final int entitiesValue = frameProfiler.value("Entities");
    /** Draw call counts for the Profiler; made on the first frame that counts, since it needs the GL context. */
    private GlCounters glCounters;
    private ProfilerPanel profilerPanel;
    /** Testing aid: {@value #PROFILER_VARIABLE} opens the Profiler tab and prints the newest frame at the end of a smoke test. */
    private boolean profilerAid;

    /** Share of the right column Details keeps while the AI Assistant is open. */
    private static final float DETAILS_SPLIT_WITH_ASSISTANT = 0.55f;
    /** Least of the right column Details keeps when the divider is dragged. */
    private static final float ASSISTANT_SPLIT_MIN = 0.2f;
    private boolean isAssistantVisible = false;
    private com.badlogic.gdx.scenes.scene2d.ui.SplitPane leftOuterSplit;
    private com.badlogic.gdx.scenes.scene2d.ui.SplitPane rightOuterSplit;
    private com.badlogic.gdx.scenes.scene2d.ui.SplitPane mainBottomSplit;
    private com.badlogic.gdx.scenes.scene2d.ui.SplitPane bottomDrawersSplit;
    private com.badlogic.gdx.scenes.scene2d.ui.SplitPane rightSplit;
    /** Which panels are open (TD-085), backed by {@link #layoutPersistence}. */
    private final PanelLayout panelLayout;

    // Visual scripting (TD-029)
    private final NodeRegistry nodeRegistry = NodeRegistry.createDefault();
    /** Method nodes of the project's catalog file and compiled scripts (TD-060); read again by the Graph tab's Refresh Nodes. */
    private final ProjectNodeCatalog projectNodes;
    private final GraphAssets graphAssets;
    private final GraphExecutionTrace graphTrace = new GraphExecutionTrace();
    private GraphEditorPanel graphEditorPanel;
    /** Imported glTF models, shared by the 3D renderer and the Details panel (TD-030); disposed after the renderer. */
    private final ModelAssets modelAssets;
    /** The project's materials, shared by the viewport, Play and the Details editor (TD-081). */
    private final io.github.ldev22live.gdxunity.engine.material.MaterialLibrary materialLibrary;
    private final File projectRoot;
    /** The sculpts open in the editor and the sculpt brush (TD-038); also the source of their geometry. */
    private final SculptSession sculptSession;
    /** Terrain painting (TD-082): the project's terrains and the brush. */
    private final TerrainSession terrainSession;
    private final LevelSession levelSession;
    /** Scenario players, bounds and ownership (TD-108, roadmap A04): the Players category and the selection card's Owner. */
    private final ScenarioEditor scenarioEditor;
    /** Scenario rules and objectives (TD-109, roadmap A05): the Rules category. */
    private final RulesEditor rulesEditor;
    /** 3D Modeling's mesh drafts, kept across Back to World and selection changes (roadmap A06). */
    private final MeshDraftKeeper meshDrafts = new MeshDraftKeeper();
    /** Customize and Back to World, built on first use (M1b.5). */
    private WorkspaceNavigator workspaceNavigator;
    private final TimelineSession timelineSession;
    private TimelinePanel timelinePanel;
    private AnimationsPanel animationsPanel;
    /** The open song of the music editor (TD-040); it outlives UI rebuilds. */
    private final MusicSession musicSession;
    private MusicStudioPanel musicPanel;
    private SpriteStudioPanel spritePanel;
    private TilemapStudioPanel tilemapPanel;
    private final io.github.ldev22live.gdxunity.editor.desktop.ui.SpriteThumbnails spriteThumbnails;
    /** The Console drawer: Output Log and Profiler (UI M3). */
    private TabbedPanel consoleTabs;
    private TabbedPanel centerTabs;
    /** The "Press Play" hint of the Scene tab; hidden while a game plays. */
    private Container<Label> sceneHintContainer;
    private int selectedCenterTab = CENTER_TAB_WORLD;

    /**
     * @param project     the project to open; its folder is the asset root
     * @param directories per-user folders; layout and theme are stored in {@link PlatformDirectories#settingsDir()}
     */
    public EditorApplication(EditorProject project, PlatformDirectories directories, EditorLaunchOptions launchOptions) {
        this(project, directories, launchOptions, WorldShell.Style.parse(System.getenv(WorldShell.STYLE_VARIABLE)));
    }

    EditorApplication(EditorProject project, PlatformDirectories directories, EditorLaunchOptions launchOptions,
                      WorldShell.Style initialStyle) {
        this.project = Objects.requireNonNull(project, "project cannot be null");
        this.projectNodes = new ProjectNodeCatalog(nodeRegistry, project.getRoot(), project.getScriptsBuildDir());
        projectNodes.refresh();
        Objects.requireNonNull(directories, "directories cannot be null");
        this.projectsDir = directories.projectsDir();
        this.launchOptions = Objects.requireNonNull(launchOptions, "launchOptions cannot be null");
        this.layoutStyle = Objects.requireNonNull(initialStyle, "initialStyle cannot be null");
        this.assetLibraryCacheDir = new File(new File(directories.settingsDir(), "cache"), "asset-library");
        this.editorState = new EditorState();
        this.sceneCamera = OrthographicCamera2D.createScreenFilling(DEFAULT_VIEW_CENTER_X, DEFAULT_VIEW_CENTER_Y);

        File assetRoot = project.getRoot();
        this.assetCatalog = new io.github.ldev22live.gdxunity.engine.core.asset.AssetCatalog(assetRoot);
        this.assetService = new io.github.ldev22live.gdxunity.engine.core.asset.AssetService(assetCatalog);
        this.assetWatcher = new AssetChangeWatcher(assetCatalog, AssetChangeWatcher.DEFAULT_INTERVAL_SECONDS);
        assetWatcher.addListener(this::onAssetsChangedOnDisk);
        this.modelThumbnails = new io.github.ldev22live.gdxunity.editor.desktop.ui.ModelThumbnails(assetCatalog);
        this.spriteThumbnails = new io.github.ldev22live.gdxunity.editor.desktop.ui.SpriteThumbnails(assetCatalog);

        this.editorState.setAssetService(assetService);
        this.editorState.setPrefabService(new PrefabService(editorState, assetRoot));
        this.graphAssets = new GraphAssets(assetRoot);
        registerComponentSerializers(editorState.getSerializer().getRegistry());
        this.modelAssets = new ModelAssets(assetRoot);
        this.materialLibrary = new io.github.ldev22live.gdxunity.engine.material.MaterialLibrary(
            io.github.ldev22live.gdxunity.engine.core.asset.AssetSource.directory(assetRoot));
        this.projectRoot = assetRoot;
        this.sculptSession = new SculptSession(new SculptAssets(assetRoot));
        this.terrainSession = new TerrainSession(new io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary(
            io.github.ldev22live.gdxunity.engine.core.asset.AssetSource.directory(assetRoot)));
        this.levelSession = new LevelSession(editorState, terrainSession, assetRoot);
        // Projects without their own palette prefabs offer the built-in library's (PP-1)
        String bundledSample = System.getProperty(EditorLauncher.SAMPLE_PROJECT_PROPERTY);
        Optional<File> starterLibrary = EditorProjectLocator.starterLibrary(new File(System.getProperty("user.dir")),
                bundledSample == null || bundledSample.isBlank() ? null : new File(bundledSample));
        starterLibrary.ifPresent(levelSession::setStarterLibrary);
        this.scenarioEditor = new ScenarioEditor(editorState);
        this.rulesEditor = new RulesEditor(editorState);
        this.musicSession = new MusicSession(assetRoot.toPath());
        // Testing aid: -Dgdxunity.openSong=music/demo.song opens that song and shows the Music tab at startup
        String openSong = System.getProperty(OPEN_SONG_PROPERTY);
        if (openSong != null && musicSession.open(openSong)) {
            selectedCenterTab = CENTER_TAB_MUSIC;
        }
        // Testing aid (TD-076): GDXUNITY_EDITOR_SONG=music/instruments-demo.song opens that song in the Music tab (like the property above),
        // and GDXUNITY_EDITOR_CHANNEL=<channel name or its number, from 1> selects that channel, so its instrument panel shows
        String songAid = System.getenv(OPEN_SONG_VARIABLE);
        if (songAid != null && !songAid.isBlank() && musicSession.open(songAid)) {
            selectedCenterTab = CENTER_TAB_MUSIC;
        }
        String channelAid = System.getenv(SELECT_CHANNEL_VARIABLE);
        if (channelAid != null && !channelAid.isBlank() && musicSession.hasSong()) {
            selectChannelByNameOrNumber(channelAid.trim());
        }
        // Testing aid (TD-054): GDXUNITY_EDITOR_TAB=Animations starts on that center tab (Viewport, Scene, Animations, Graph, Music)
        String startTab = System.getenv(START_TAB_VARIABLE);
        if (startTab != null && !startTab.isBlank()) {
            selectedCenterTab = centerTabIndex(startTab);
        }
        this.timelineSession = new TimelineSession(editorState, new AnimationAssets(assetRoot), AnimatedProperties.createDefault());
        this.sceneRenderer = new SceneRenderer2D(sceneCamera, assetService);
        // SceneViewportWidget clears the frame buffer; the workspace draws the grid before the scene
        this.sceneRenderer.setClearEnabled(false);


        // Script sources in <project>/scripts, compiled classes in <project>/build/scripts
        io.github.ldev22live.gdxunity.editor.core.scripting.ScriptManager scriptManager =
            new io.github.ldev22live.gdxunity.editor.core.scripting.ScriptManager(
                project.getScriptsDir(), project.getScriptsBuildDir());
        this.editorState.setScriptManager(scriptManager);

        this.playModeController = new PlayModeController(editorState);
        this.editorState.setPlayModeController(playModeController);
        // Scenario rules write one Output Log line per rule that fires (TD-109)
        playModeController.getScenarioStep().setLog(line -> editorLog.info("Rules", line));
        // Graphs run from their files: save the one being edited before play loads them
        playModeController.addExtension(new PlayModeController.Extension() {
            @Override
            public List<String> onPlay(Scene runtimeScene, PlayModeController controller) {
                return graphEditorPanel == null || graphEditorPanel.saveIfDirty()
                    ? List.of() : List.of("the open graph could not be saved");
            }

            @Override
            public void onStop(Scene runtimeScene) {
            }
        });
        playModeController.addExtension(new GraphPlayModeExtension(editorState, graphAssets, nodeRegistry, editorLog, graphTrace));
        // Ends the Timeline preview before the scene is copied, saves the open clip, binds Animators (TD-031)
        playModeController.addExtension(new AnimationPlayModeExtension(timelineSession, editorLog));
        // A scene with a Camera component plays through it, in the matching 2D or 3D view (TD-034)
        playModeController.addExtension(new GameViewPlayModeExtension(editorState));
        // Audio Sources play their sound effects while the scene plays (TD-043)
        playModeController.addExtension(new AudioPlayModeExtension(editorLog, io.github.ldev22live.gdxunity.engine.core.asset.AssetSource.directory(project.getRoot())));
        // The game plays in the Scene tab: Play opens it from the Viewport, Stop goes back
        playModeController.addListener((oldState, newState) -> {
            if (centerTabs == null) {
                return;
            }
            if (newState == PlayModeState.PLAYING && selectedCenterTab == CENTER_TAB_WORLD) {
                showCenterTab(CENTER_TAB_SCENE);
            } else if (newState == PlayModeState.STOPPED && selectedCenterTab == CENTER_TAB_SCENE) {
                showCenterTab(CENTER_TAB_WORLD);
            }
        });

        this.gizmoController = new io.github.ldev22live.gdxunity.editor.core.gizmo.GizmoInteractionController(editorState);
        this.colliderController = new io.github.ldev22live.gdxunity.editor.core.gizmo.ColliderGizmoController(editorState);
        this.gizmoRenderer = new io.github.ldev22live.gdxunity.editor.desktop.ui.TransformGizmoRenderer(
            editorState, gizmoController, sceneCamera
        );
        this.physicsDebugRenderer = new io.github.ldev22live.gdxunity.editor.desktop.ui.PhysicsDebugRenderer(
            editorState, playModeController, colliderController, sceneCamera
        );
        // 3D view: perspective camera with editor navigation; input is routed by the current viewport mode
        this.sceneCamera3D = new PerspectiveCamera3D(VIEW3D_FIELD_OF_VIEW, 800f, 600f, VIEW3D_NEAR_PLANE, VIEW3D_FAR_PLANE);
        this.cameraController3D = new ViewportCameraController3D(sceneCamera3D);
        cameraController3D.setPanSensitivity(VIEW3D_PAN_SENSITIVITY);
        cameraController3D.setFlyMoveSpeed(VIEW3D_FLY_SPEED);
        cameraController3D.setZoomSensitivity(VIEW3D_DOLLY_STEP);
        reset3DView();
        // 3D primitives draw in both views; the frame buffer is cleared by SceneViewportWidget
        this.sceneRenderer3D = new SceneRenderer3D(sceneCamera3D);
        sceneRenderer3D.setClearEnabled(false);
        sceneRenderer3D.setDefaultLightEnabled(true);
        sceneRenderer3D.setAmbientLight(EDITOR_AMBIENT_LIGHT);
        sceneRenderer3D.setModelAssets(modelAssets);
        sceneRenderer3D.setMaterialLibrary(materialLibrary);
        sceneRenderer3D.setDynamicMeshSource(sculptSession);
        sceneRenderer3D.setTerrainLibrary(terrainSession.getLibrary());
        this.viewportInteraction3D = new SceneViewportInteraction3D(editorState, sceneCamera3D, cameraController3D, gizmoController);
        this.viewportInteraction = new ModeSwitchingViewportInteraction(editorState,
            // The Tiles tab can paint in this view (TD-066); with it off this is the ordinary 2D interaction
            new io.github.ldev22live.gdxunity.editor.sprite.TilePaintInteraction(
                new SceneViewportInteraction2D(editorState, sceneCamera, gizmoController, colliderController),
                () -> tilemapPanel == null ? null : tilemapPanel.getPaintTarget()),
            new LevelViewportInteraction(levelSession, sceneCamera3D,
                new TerrainViewportInteraction(editorState, terrainSession, sceneCamera3D,
                    new SculptViewportInteraction(editorState, sculptSession, sceneCamera3D, viewportInteraction3D))));
        // Workspace and Layout initialization (V10-003: per-style targets, SplitPane sync, and smoke-test isolation)
        this.workspaceManager = new io.github.ldev22live.gdxunity.editor.core.workspace.DefaultWorkspaceManager(() -> editorState);
        this.layoutPersistence = new WorkspaceLayoutPersistence(
            directories.settingsDir(), this.layoutStyle, launchOptions.isSmokeTest());
        this.layoutPersistence.setBeforeSaveSync(this::syncSplitPanesToLayout);
        this.panelLayout = this.layoutPersistence.getPanelLayout();
        this.themeManager = new io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeManager(
            new File(directories.settingsDir(), THEME_FILE_NAME));

        // Register default SceneEditorWorkspace with physics debug renderer
        this.sceneEditorWorkspace = new io.github.ldev22live.gdxunity.editor.desktop.workspaces.SceneEditorWorkspace(
            sceneRenderer, sceneCamera, gizmoRenderer, new io.github.ldev22live.gdxunity.editor.desktop.ui.ViewportGridRenderer(sceneCamera), physicsDebugRenderer
        );
        this.sceneEditorWorkspace.configure3DView(sceneCamera3D,
            new io.github.ldev22live.gdxunity.editor.desktop.ui.TransformGizmoRenderer(editorState, gizmoController, sceneCamera3D),
            new ViewportGridRenderer3D(sceneCamera3D));
        this.sceneEditorWorkspace.setSelectionOutlines(
            new io.github.ldev22live.gdxunity.editor.desktop.ui.SelectionOutlineRenderer(editorState, sceneCamera),
            new io.github.ldev22live.gdxunity.editor.desktop.ui.SelectionOutlineRenderer(editorState, sceneCamera3D));
        this.sceneEditorWorkspace.setSceneRenderer3D(sceneRenderer3D);
        this.sceneEditorWorkspace.setProfiler(frameProfiler, sceneViewSection);
        this.playModeController.setProfiler(frameProfiler);
        this.sceneEditorWorkspace.setSkeletonOverlay3D(new SkeletonOverlayRenderer(editorState, sceneCamera3D, sceneRenderer3D));
        this.sceneEditorWorkspace.setColliderRenderer3D(new io.github.ldev22live.gdxunity.editor.desktop.ui.Collider3DRenderer(
            editorState, sceneCamera3D, physicsDebugRenderer::isDebugVisible));
        this.viewportLayoutFile = new File(directories.settingsDir(), VIEWPORT_LAYOUT_FILE_NAME);
        this.viewportLayout = loadViewportLayout();
        this.scenePaneFactory = new ScenePaneFactory(editorState, gizmoController, sculptSession, terrainSession, levelSession, sceneRenderer3D,
            sceneEditorWorkspace, physicsDebugRenderer::isDebugVisible,
            new ScenePaneFactory.MainPerspective(sceneCamera3D, cameraController3D,
                new LevelViewportInteraction(levelSession, sceneCamera3D,
                    new TerrainViewportInteraction(editorState, terrainSession, sceneCamera3D,
                        new SculptViewportInteraction(editorState, sculptSession, sceneCamera3D, viewportInteraction3D))),
                this::reset3DView),
            new Vector3(DEFAULT_VIEW_CENTER_X, DEFAULT_VIEW_CENTER_Y, 0f));
        if (placementGhostRenderer != null) {
            placementGhostRenderer.dispose();
        }
        this.placementGhostRenderer = new io.github.ldev22live.gdxunity.editor.desktop.ui.PlacementGhostRenderer(levelSession,
            sceneRenderer3D.getModelAssets());
        scenePaneFactory.setPlacementGhost(placementGhostRenderer);
        // The editor starts in the 3D view with its four panes: perspective, X axis, Y axis, Z axis
        editorState.setViewportMode(ViewportMode.VIEW_3D);
        this.workspaceManager.registerWorkspace(sceneEditorWorkspace);

        // Centralized keyboard shortcut dispatcher
        this.keyboardDispatcher = new io.github.ldev22live.gdxunity.editor.core.input.EditorKeyboardDispatcher(() -> {
            if (uiStage != null && uiStage.getKeyboardFocus() != null) {
                // Text fields take typing; the graph editor handles its own Delete and Ctrl+Z / Ctrl+Y
                Actor focus = uiStage.getKeyboardFocus();
                return focus instanceof com.badlogic.gdx.scenes.scene2d.ui.TextField
                    || (graphEditorPanel != null && focus.isDescendantOf(graphEditorPanel))
                    || (timelinePanel != null && focus.isDescendantOf(timelinePanel));
            }
            return false;
        });

        // Like most 3D editors, start with the Move tool so a selection immediately shows its gizmo
        this.editorState.setToolMode(io.github.ldev22live.gdxunity.editor.core.ToolMode.MOVE);

        // Populate with initial demo scene
        Scene initialScene = createInitialScene();
        this.editorState.setActiveScene(initialScene);
        this.sceneRenderer.setActiveScene(initialScene);
        this.sceneRenderer3D.setActiveScene(initialScene);

        // Keep renderer synchronized with editor state's active scene
        this.editorState.addListener(new EditorState.Listener() {
            @Override
            public void onActiveSceneChanged(Scene oldScene, Scene newScene) {
                sceneRenderer.setActiveScene(newScene);
                sceneRenderer3D.setActiveScene(newScene);
                // UI M2: a scene opened for editing is shown whole in the full-map view, once; Play's copy and the return
                // from Play keep the view the user had
                if (newScene != null && !editorState.isPlayModeActive() && worldFramedScenes.add(newScene) && multiViewport != null) {
                    multiViewport.frameWorld();
                }
            }

            @Override
            public void onGameModeChanged(GameMode oldMode, GameMode newMode) {
                // 2.5D: the 3D view looks side-on and only pans and zooms
                cameraController3D.setSideViewLocked(GameModeProfile.of(newMode).isSideViewLocked());
            }
        });

        // Output Log records every status message from here on
        editorLog.captureStatusMessages(editorState);
        // Testing aid: GDXUNITY_EDITOR_TRACE=<file> writes the log, undo steps and uncaught exceptions to that file as they happen
        EditorTrace.install(System.getenv("GDXUNITY_EDITOR_TRACE"), editorLog, editorState.getCommandHistory());

        // Scene files (TD-022). Created after the initial scene is set so the document starts clean.
        // Smoke tests run unattended: a modal dialog would wait forever (errors still reach the Output Log)
        EditorDialogService dialogs = launchOptions.isSmokeTest() ? new NonInteractiveDialogService() : new TinyFileDialogService();
        this.editorDialogs = dialogs;
        this.sceneFiles = new SceneFileController(editorState, dialogs, project.getRoot());
        // TD-116 G6: the built-in library's licence records cover unchanged copies of its third-party files in a project
        sceneFiles.setProjectStoreFactory(ProjectStoreFactory.desktop(starterLibrary.map(File::toPath).orElse(null)));
        // The Project menu's recent files (EDT-002), kept per user; a smoke test keeps its own list in memory
        sceneFiles.setRecentFiles(loadRecentFiles(new File(directories.settingsDir(), RecentFiles.FILE_NAME), launchOptions.isSmokeTest()));
        sceneFiles.setAssetOpener(this::openAssetFromFile);
        editorLog.info(LOG_SOURCE, "Project: " + project.getRoot().getPath());
        sceneFiles.addListener(files -> {
            if (Gdx.graphics != null) {
                Gdx.graphics.setTitle(files.getWindowTitle());
            }
        });
        // A Timeline preview pose is never written to the scene file
        sceneFiles.addBeforeSaveHook(timelineSession::endPreview);
        // Shipped samples are originals: set before any scene is opened, so one opened at launch is a copy too (roadmap R1)
        sceneFiles.setReadOnlyFolder(new File(project.getRoot(), SAMPLES_FOLDER));
        if (launchOptions.scene() != null) {
            File scene = launchOptions.scene().isAbsolute()
                ? launchOptions.scene() : new File(project.getRoot(), launchOptions.scene().getPath());
            // A failure is reported in the Output Log (and fails a smoke test)
            sceneFiles.openFile(scene);
        } else if (launchOptions.project() != null) {
            try {
                Optional<File> startScene = project.resolveStartScene();
                if (startScene.isPresent()) {
                    sceneFiles.openFile(startScene.get());
                }
            } catch (IOException | IllegalArgumentException e) {
                String message = "Could not open project start scene: " + e.getMessage();
                editorLog.error(LOG_SOURCE, message);
                editorState.setStatusMessage(message, true);
            }
        }
        this.playOnFirstFrame = launchOptions.play();
        String drawers = System.getenv(DRAWER_VARIABLE);
        this.drawerAid = drawers == null || drawers.isBlank() ? null : drawers;
        String librarySearch = System.getenv(LIBRARY_SEARCH_VARIABLE);
        this.librarySearchAid = librarySearch == null || librarySearch.isBlank() ? null : librarySearch.trim();
        String galleryAid = System.getenv(SHOW_GALLERY_VARIABLE);
        this.galleryOnFirstFrame = galleryAid != null && !galleryAid.isBlank() && !galleryAid.equals("0");
        this.galleryAidSelection = galleryOnFirstFrame && !galleryAid.equals("1") ? galleryAid : null;
        this.editModelAidFrames = "1".equals(System.getenv(EDIT_MODEL_VARIABLE)) ? EDIT_MODEL_AID_DELAY_FRAMES : -1;
        // Testing aid (TD-054): GDXUNITY_EDITOR_SELECT=<entity name> selects that entity once the scene is open
        String selectName = System.getenv(SELECT_VARIABLE);
        if (selectName != null && !selectName.isBlank()) {
            Entity toSelect = editorState.getActiveScene().findEntityByName(selectName);
            if (toSelect == null) {
                editorLog.error(LOG_SOURCE, SELECT_VARIABLE + ": no entity named " + selectName);
            } else {
                editorState.setSelectedEntity(toSelect);
            }
        }
        String toolEnv = System.getenv(TOOL_VARIABLE);
        this.toolAid = toolEnv == null || toolEnv.isBlank() ? null : toolEnv.trim();

        // Editor actions drive menus, toolbars, shortcuts and automation
        DefaultEditorActions.registerFileActions(actionRegistry, editorState, sceneFiles, () -> {
            if (saveSculptsBeforeClose() && saveMusicBeforeClose()) {
                Gdx.app.exit();
            }
        });
        DefaultEditorActions.registerSampleActions(actionRegistry, editorState, sceneFiles,
            new File(project.getRoot(), SAMPLES_FOLDER));
        DefaultEditorActions.registerTemplateAction(actionRegistry, editorState, sceneFiles, project.getRoot(),
            new File(project.getRoot(), SAMPLES_FOLDER), directories.projectsDir());
        DefaultEditorActions.registerImportAction(actionRegistry, editorState, editorDialogs, project.getRoot(), this::onAssetImported);
        DefaultEditorActions.registerDefaults(actionRegistry, editorState);
        DefaultEditorActions.registerCreate3DActions(actionRegistry, editorState, this::spawnPosition);
        SculptActions.register(actionRegistry, editorState, sculptSession, this::spawnPosition);
        SculptActions.registerExport(actionRegistry, editorState, sculptSession, this::onSculptExported);
        SculptActions.registerFromSelected(actionRegistry, editorState, sculptSession,
            new io.github.ldev22live.gdxunity.engine.render.ColliderGeometry(modelAssets));
        LevelActions.register(actionRegistry, editorState, levelSession, on -> {
            if (on) {
                // The level editor takes the mouse in the 3D view; sculpting would too, so only one of them is on
                sculptSession.setSculptMode(false);
                if (centerTabs != null) {
                    centerTabs.select(0);
                }
                if (panelLayout != null && layoutStyle == WorldShell.Style.STUDIO) {
                    panelLayout.revealDetails();
                }
            }
        });
        // Heightmap PNG import and export for the level ground (roadmap M3.5)
        LevelActions.registerHeightmaps(actionRegistry, editorState, levelSession, editorDialogs,
            new File(project.getRoot(), TerrainAssets.FOLDER));
        DefaultEditorActions.registerLightingActions(actionRegistry, editorState, sceneRenderer3D);
        PanelLayout.registerActions(actionRegistry, editorState, panelLayout);
        registerDesktopActions();
        actionRegistry.bindShortcuts(keyboardDispatcher);

        // Initialize AI tool registry, provider registry, and assistant service
        io.github.ldev22live.gdxunity.editor.core.agent.AgentToolRegistry toolRegistry =
            io.github.ldev22live.gdxunity.editor.core.agent.DefaultAgentTools.createDefaultRegistry();
        toolRegistry.registerTool(new MaterialAssignTool(materialLibrary));
        // The level's ground: sculpt, paint, holes and water as single undo steps (roadmap M3.4)
        toolRegistry.registerTool(new TerrainEditTool(levelSession));
        toolRegistry.registerTool(new TerrainHeightmapExportTool(levelSession));
        toolRegistry.registerTool(new TerrainPathTool(levelSession));
        io.github.ldev22live.gdxunity.editor.core.agent.provider.ModelProviderRegistry providerRegistry =
            new io.github.ldev22live.gdxunity.editor.core.agent.provider.ModelProviderRegistry();
        providerRegistry.registerProvider(new io.github.ldev22live.gdxunity.editor.core.agent.provider.MockModelProvider());
        providerRegistry.registerProvider(new io.github.ldev22live.gdxunity.editor.core.agent.provider.OllamaModelProvider());

        this.assistantService = new io.github.ldev22live.gdxunity.editor.core.agent.service.AssistantService(
            editorState, toolRegistry, providerRegistry
        );
    }

    public static Scene createInitialScene() {
        Scene scene = new Scene("Editor Sample Scene");

        // 1. Root Entity: Sun / Parent Core (Center of 640x480 screen = 320, 240)
        Entity parentCore = scene.createEntity("ParentCore");
        parentCore.getTransform().setLocalPosition(320f, 240f, 0f);
        parentCore.addComponent(new ShapeRendererComponent(120f, 120f, new Color(0.2f, 0.7f, 0.9f, 1.0f)));

        // 2. Child Entity 1: Orbiting Planet (Inherits parent transform + offset (100, 50))
        Entity childPlanet = scene.createEntity("ChildPlanet");
        childPlanet.getTransform().setLocalPosition(100f, 50f, 0f);
        childPlanet.getTransform().setParent(parentCore.getTransform());
        childPlanet.addComponent(new ShapeRendererComponent(50f, 50f, new Color(0.9f, 0.4f, 0.2f, 1.0f)));

        // 3. Child Entity 2: Moon (Child of planet, offset (40, 20), inherits multi-level world transform)
        Entity moon = scene.createEntity("Moon");
        moon.getTransform().setLocalPosition(40f, 20f, 0f);
        moon.getTransform().setParent(childPlanet.getTransform());
        moon.addComponent(new ShapeRendererComponent(20f, 20f, new Color(0.9f, 0.9f, 0.3f, 1.0f)));

        // 4. Independent Entity: Ground Platform (Bottom center = 320, 40)
        Entity ground = scene.createEntity("GroundPlatform");
        ground.getTransform().setLocalPosition(320f, 40f, 0f);
        ground.addComponent(new ShapeRendererComponent(400f, 30f, new Color(0.3f, 0.8f, 0.4f, 1.0f)));

        add3DSampleContent(scene);
        return scene;
    }

    /** Path of the sample clip the startup scene's ball plays (shipped in {@code assets/animations}). */
    static final String SAMPLE_BALL_CLIP = "animations/BallBounce.anim";
    /** Path of the sample skinned model shipped in {@code assets/models}. */
    static final String SAMPLE_MODEL = "models/BendingStrip.gltf";

    /**
     * 3D objects for the 3D view: they stand on the grid (y = 0) in front of the 2D sample, where the default 3D
     * camera looks. Press Play to see the ball bounce (Animator, Timeline clip) and the strip bend (its own clip).
     */
    static void add3DSampleContent(Scene scene) {
        Entity floor = scene.createEntity("Floor");
        floor.getTransform().setLocalPosition(320f, 0f, 150f);
        floor.addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.PLANE, 900f, 1f, 500f,
            new Color(0.32f, 0.34f, 0.38f, 1f)));

        Entity crate = scene.createEntity("Crate");
        crate.getTransform().setLocalPosition(130f, 50f, 220f);
        crate.getTransform().setLocalEulerAngles(30f, 0f, 0f);
        crate.addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.BOX, 100f, 100f, 100f,
            new Color(0.25f, 0.5f, 0.85f, 1f)));

        Entity ball = scene.createEntity("Ball");
        ball.getTransform().setLocalPosition(510f, 50f, 220f);
        ball.addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.SPHERE, 100f, 100f, 100f,
            new Color(0.9f, 0.3f, 0.3f, 1f)));
        ball.addComponent(new AnimatorComponent(SAMPLE_BALL_CLIP));

        Entity strip = scene.createEntity("BendingStrip");
        strip.getTransform().setLocalPosition(270f, 0f, 260f);
        io.github.ldev22live.gdxunity.engine.render.components.ModelComponent model =
            new io.github.ldev22live.gdxunity.engine.render.components.ModelComponent(SAMPLE_MODEL);
        model.setAnimation("Bend");
        strip.addComponent(model);

        Entity sun = scene.createEntity("Sun");
        sun.getTransform().setLocalPosition(320f, 600f, 300f);
        sun.addComponent(new io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent());

        // Sky light and filmic tone mapping (Phase 13-B); the sky is dimmed so the sun still models the shapes
        Entity lighting = scene.createEntity("Sky Light");
        SkyLightComponent sky = new SkyLightComponent();
        sky.setIntensity(INITIAL_SKY_INTENSITY);
        lighting.addComponent(sky);
        lighting.addComponent(new ToneMappingComponent());
    }

    @Override
    public void create() {
        // 1. Initialize renderers (they need the GL context)
        sceneRenderer.initialize();
        sceneRenderer3D.initialize();

        // 2. Build UI skin and Stage
        this.skinFactory = new EditorSkinFactory();
        this.skin = skinFactory.createSkin(themeManager.getCurrentPalette());
        this.uiStage = new Stage(new ScreenViewport());

        // 3. Scene view widget lives across UI rebuilds (theme switches) because it owns a frame buffer
        this.sceneViewport = new SceneViewportWidget(viewportInteraction, workspaceManager::resize);
        if (gameViewport != null) {
            gameViewport.dispose();
        }
        this.gameViewport = new SceneViewportWidget(new NoInteraction(), workspaceManager::resize);
        if (multiViewport != null) {
            multiViewport.dispose();
        }
        this.multiViewport = new MultiViewportArea(skin, viewportLayout, scenePaneFactory);
        multiViewport.setOnLayoutChanged(this::saveViewportLayout);
        multiViewport.setCompactSinglePaneOverlay(layoutStyle == WorldShell.Style.STUDIO);

        // 4. Build UI layout
        buildUi();
        Gdx.graphics.setTitle(sceneFiles.getWindowTitle());

        // 5. Configure input handling: UI stage (including the scene view) first, then global shortcuts
        InputMultiplexer multiplexer = new InputMultiplexer();
        multiplexer.addProcessor(uiStage);
        multiplexer.addProcessor(new KeyboardShortcutProcessor());
        Gdx.input.setInputProcessor(multiplexer);
    }

    /**
     * Registers a serializer for every component type the editor can save, load and copy into Play mode.
     * Shared with tests that load scene files the way the editor does.
     */
    static void registerComponentSerializers(ComponentSerializerRegistry registry) {
        // The game runtime loads scenes with the same list (TD-035)
        GameComponentSerializers.registerAll(registry);
    }

    /**
     * Every Details editor the editor offers: the ones that need nothing ({@link InspectorPanel#createDefaultRegistry()}) plus the
     * ones that open or export assets and so need the editor's collaborators. One list for the editor and for the editability audit
     * (roadmap R1), so a component type that gets an editor here is seen by the audit, and one that loses its editor fails it.
     */
    public static ComponentEditorRegistry<Table> createDetailEditors(
        java.util.function.Consumer<AssetReference> openGraph, ModelAssets modelAssets,
        java.util.function.BiConsumer<AssetReference, io.github.ldev22live.gdxunity.engine.scene.Entity> openClip,
        SculptSession sculptSession, java.util.function.Consumer<AssetReference> onSculptExported,
        io.github.ldev22live.gdxunity.engine.material.MaterialLibrary materialLibrary, TerrainSession terrainSession, File assetRoot) {
        ComponentEditorRegistry<Table> detailEditors = InspectorPanel.createDefaultRegistry();
        detailEditors.register(new GraphScriptComponentEditorProvider(openGraph));
        detailEditors.register(new ModelComponentEditorProvider(modelAssets));
        detailEditors.register(new AnimatorComponentEditorProvider(openClip));
        detailEditors.register(new io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.SpriteAnimatorComponentEditorProvider());
        detailEditors.register(new io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.TilemapComponentEditorProvider());
        detailEditors.register(new io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.DynamicMeshComponentEditorProvider(sculptSession, onSculptExported));
        // Replaces the plain Mesh Primitive editor with the one that also edits materials
        detailEditors.register(new io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.MeshPrimitiveComponentEditorProvider(
            materialLibrary, assetRoot));
        detailEditors.register(new io.github.ldev22live.gdxunity.editor.desktop.ui.inspector.TerrainComponentEditorProvider(terrainSession, assetRoot));
        return detailEditors;
    }

    /**
     * Files changed on disk: textures, models and sprites that changed or went away are dropped from their caches so the next draw
     * reads the file again, and the Content Browser lists what is there now.
     */
    private void onAssetsChangedOnDisk(AssetChangeWatcher.Changes changes) {
        int reloaded = 0;
        List<AssetReference> stale = new ArrayList<>(changes.modified());
        stale.addAll(changes.removed());
        for (AssetReference asset : stale) {
            AssetType type = AssetType.fromPath(asset.getPath());
            if (type == AssetType.TEXTURE) {
                assetService.unload(asset);
                reloaded++;
            } else if (type == AssetType.MODEL) {
                modelAssets.reload(asset.getPath());
                reloaded++;
            } else if (type == AssetType.SPRITE) {
                // A sprite saved from 2D Studio (or changed outside) shows in the World at once, and in the scene Stop returns to (M3c.8)
                reloaded += SpriteReload.reloadUsers(editorState.getActiveScene(), asset.getPath());
                if (editorState.isPlayModeActive()) {
                    reloaded += SpriteReload.reloadUsers(playModeController.getAuthoredScene(), asset.getPath());
                }
            }
        }
        if (assetBrowserPanel != null) {
            assetBrowserPanel.onAssetsChanged();
        }
        editorState.setStatusMessage("Assets changed on disk: " + changes.added().size() + " added, " + changes.removed().size()
            + " removed, " + changes.modified().size() + " changed" + (reloaded > 0 ? "; " + reloaded + " reloaded" : ""), false);
    }

    /** A sculpt was exported as a model: list it in the Content Browser, and show the new shape if it was already loaded. */
    private void onSculptExported(AssetReference model) {
        modelAssets.reload(model.getPath());
        assetCatalog.scan();
    }

    private void switchTheme(io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeMode newMode) {
        themeManager.setThemeMode(newMode);
        if (skinFactory != null) {
            skinFactory.dispose();
        }
        skinFactory = new EditorSkinFactory();
        skin = skinFactory.createSkin(themeManager.getCurrentPalette());
        if (uiStage != null) {
            syncSplitPanesToLayout();
            uiStage.clear();
            buildUi();
            editorState.setStatusMessage("Theme switched to: " + newMode.getDisplayName(), false);
        }
    }

    private void buildUi() {
        // TD-112 (approved 2026-11-30): urGameForge studio shell is the default; TD-107 WORLD stays available as a fallback; CLASSIC is UI M3b
        boolean studio = layoutStyle == WorldShell.Style.STUDIO;
        boolean world = layoutStyle == WorldShell.Style.WORLD;
        this.worldCategories = null;
        this.studioPropertiesPanel = null;
        this.studioWorldSettingsTabs = null;
        this.leftOuterSplit = null;
        this.rightOuterSplit = null;
        this.mainBottomSplit = null;
        this.bottomDrawersSplit = null;
        Table root = new Table();
        root.setFillParent(true);
        uiStage.addActor(root);

        // 1. The header (TD-112, UI M3b): logo, "urGameForge / <world>", and on the right Create, Undo, Redo, Save,
        //    prominent Play/Stop, Project and Settings. Filled in below once the toolbar exists.
        Table menuRow = new Table(skin);
        menuRow.setBackground("header-bg");
        isolateViewportHover(menuRow);
        if (logoTexture == null) {
            logoTexture = new com.badlogic.gdx.graphics.Texture(Gdx.files.classpath(LOGO_RESOURCE));
            logoTexture.setFilter(com.badlogic.gdx.graphics.Texture.TextureFilter.Linear,
                com.badlogic.gdx.graphics.Texture.TextureFilter.Linear);
        }
        menuRow.add(new com.badlogic.gdx.scenes.scene2d.ui.Image(logoTexture)).size(LOGO_SIZE).padLeft(10).padRight(8);
        Label brand = new Label(WorldShell.BRAND_NAME, skin, "app-title");
        menuRow.add(brand).padRight(6);

        // 3. Outliner | Scene view | Details (+ optional AI Assistant), Content Browser below
        HierarchyPanel hierarchyPanel = new HierarchyPanel(editorState, skin, actionRegistry, OUTLINER_CONTEXT_ACTIONS);

        SculptToolbar sculptBar = new SculptToolbar(actionRegistry, sculptSession, skin);
        Table overlayColumn = new Table();
        // The tool strip lives in the toolbar now (as in the web editor); only the sculpt brush panel floats over the view
        overlayColumn.add(sculptBar).left().row();
        // What 3D Modeling can do for the selection, while 3D Modeling is on screen (roadmap M3c.4)
        overlayColumn.add(new ModelingNoticePanel(skin, editorState, sculptSession::isSculptMode, projectRoot.toPath(), modelAssets::reload,
            meshDrafts))
            .left().padTop(4).row();
        // The map tools' settings are in the Properties panel now (UI M3b), not over the map
        if (levelPaletteView != null) {
            levelPaletteView.dispose();
        }
        io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.LevelPalette levelPalette =
            new io.github.ldev22live.gdxunity.editor.desktop.ui.viewport.LevelPalette(skin, levelSession, actionRegistry::execute, world);
        this.levelPaletteView = levelPalette;
        // Only the strips take clicks; the rest of the column lets the mouse through to the viewport
        overlayColumn.setTouchable(Touchable.childrenOnly);
        Container<Table> overlayContainer = new Container<>(overlayColumn);
        overlayContainer.top().left().pad(6f);
        // The container covers the whole scene view; only the toolbar itself should take clicks
        overlayContainer.setTouchable(Touchable.childrenOnly);
        // The World strip's sections are the first tabs of the tab row now (UI M3b; Appendix E1, M1b.2, TD-085), not over the map
        WorldStripBar worldStrip = new WorldStripBar(skin, editorState, levelSession, () -> actionRegistry.execute(LevelActions.TOGGLE),
            Map.of(WorldStrip.Section.TILES, () -> showCenterTab(CENTER_TAB_TILES),
                WorldStrip.Section.SPRITES, () -> showCenterTab(CENTER_TAB_SPRITES)), true,
            () -> selectedCenterTab == CENTER_TAB_WORLD, this::backToWorld) {
            @Override
            public void act(float delta) {
                setVisible(!editorState.isPlayModeActive() && !sculptSession.isSculptMode()
                    && (!world || currentWorkspace().showsWorldTools()));
                super.act(delta);
            }
        };
        Stack sceneView = new Stack(sceneViewport, multiViewport, overlayContainer);
        if (world) {
            sceneView.add(worldOverlay());
        }
        this.worldViewActor = sceneView;

        // Graph tab beside the viewport; a rebuilt UI reopens the graph that was open (saved first)
        AssetReference openGraph = null;
        if (graphEditorPanel != null) {
            graphEditorPanel.saveIfDirty();
            openGraph = graphEditorPanel.getDocument() != null ? graphEditorPanel.getDocument().getAsset() : null;
            graphEditorPanel.dispose();
        }
        this.graphEditorPanel = new GraphEditorPanel(skin, editorState, graphAssets, nodeRegistry, graphTrace, editorDialogs, project.getRoot(), assetCatalog::scan,
            () -> projectNodes.refresh().summary());
        if (openGraph != null) {
            graphEditorPanel.open(openGraph);
        }
        if (musicPanel != null) {
            musicPanel.dispose();
        }
        this.musicPanel = new MusicStudioPanel(skin, musicSession);
        if (tilemapPanel == null) {
            tilemapPanel = new TilemapStudioPanel(skin, editorState);
        }
        if (spritePanel == null) {
            // Created once: it holds the sprite being edited, which must survive a rebuild of the layout
            spritePanel = new SpriteStudioPanel(skin, project.getRoot(), assetCatalog::scan);
            if (System.getenv("GDXUNITY_EDITOR_SPRITE_DEMO") != null) {
                spritePanel.drawDemo();
            }
        }
        Label sceneHint = new Label("Press Play to run the scene here", skin, "muted");
        sceneHint.setTouchable(Touchable.disabled);
        Container<Label> sceneHintContainer = new Container<>(sceneHint);
        sceneHintContainer.setTouchable(Touchable.disabled);
        this.sceneHintContainer = sceneHintContainer;
        Stack gameView = new Stack(gameViewport, sceneHintContainer);
        if (animationsPanel != null) {
            animationsPanel.dispose();
        }
        this.timelinePanel = new TimelinePanel(skin, editorState, timelineSession);
        CharacterCreatorPanel characterCreator = new CharacterCreatorPanel(skin, editorState, project.getRoot(), model -> modelAssets.reload(model.getPath()));
        this.animationsPanel = new AnimationsPanel(skin, project.getRoot(), timelinePanel, this::previewLibraryClip, this::useLibraryClip,
            characterCreator);
        // Testing aid (TD-054): GDXUNITY_EDITOR_CREATOR=1 opens the character creator in the Animations tab
        String creatorAid = System.getenv(SHOW_CREATOR_VARIABLE);
        if (creatorAid != null && !creatorAid.isBlank()) {
            animationsPanel.showCreator(true);
            if (!"1".equals(creatorAid)) {
                // GDXUNITY_EDITOR_CREATOR=<character>[:<preview animation>] also opens that saved character
                String[] parts = creatorAid.split(":", 2);
                characterCreator.open(parts[0], parts.length > 1 ? parts[1] : null);
            }
        }
        // Testing aid (TD-069): GDXUNITY_EDITOR_GRAPH=graphs/samples/ShooterShip.graph opens that graph in the Visual Scripting tab;
        // GDXUNITY_EDITOR_PALETTE=<text> types that into the node palette's search
        String graphAid = System.getenv(SHOW_GRAPH_VARIABLE);
        if (graphAid != null && !graphAid.isBlank()) {
            graphEditorPanel.open(new AssetReference(graphAid));
            // GDXUNITY_EDITOR_GRAPH_FUNCTION=<name> then shows that function's body (TD-070)
            String functionAid = System.getenv(SHOW_FUNCTION_VARIABLE);
            if (functionAid != null && !functionAid.isBlank() && graphEditorPanel.getDocument() != null) {
                graphEditorPanel.getDocument().openFunction(functionAid);
            }
        }
        String paletteAid = System.getenv(PALETTE_SEARCH_VARIABLE);
        if (paletteAid != null && !paletteAid.isBlank()) {
            graphEditorPanel.searchPalette(paletteAid);
        }
        this.centerTabs = new TabbedPanel(skin, CENTER_TAB_TITLES,
            List.of(sceneView, gameView, animationsPanel, graphEditorPanel, musicPanel, ScrollingBar.panel(spritePanel, skin),
                ScrollingBar.panel(tilemapPanel, skin)),
            selectedCenterTab, index -> selectedCenterTab = index, false);

        // The thin header of Appendix E1 (M1b.2, approved 2026-11-14): the context ("World / Untitled ●") on the left, and Save,
        // Undo, Redo, Project, Settings and Create on the right. The centre tabs are no longer shown: Customize and Back to World
        // switch workspaces (TD-084). The tools moved to the view's own row below; New and Open are in Project (and Ctrl+N, Ctrl+O).
        // "/ <world>" after the name, the unsaved marker, and the workspace when it is not the World (Customize, TD-084)
        Label contextLabel = new Label("", skin, "muted") {
            @Override
            public void act(float delta) {
                super.act(delta);
                Workspace workspace = currentWorkspace();
                String text = "/ " + sceneFiles.getDocumentName() + (sceneFiles.isDirty() ? " ●" : "")
                    + (workspace.showsWorldTools() && workspace.getLabel().equals("World") ? "" : "   " + workspace.getLabel());
                if (!text.contentEquals(getText())) {
                    setText(text);
                }
            }
        };
        menuRow.add(contextLabel).padRight(10);

        // The toolbar now holds only Compile Scripts and the play controls (UI M3b): the tools are on the rail, the drawers in the tab
        // row, the AI Assistant is a drawer tab
        EditorToolbar toolbar = new EditorToolbar(editorState, playModeController, editorLog, skin, null, null,
            null, false);
        toolbar.setBackground((com.badlogic.gdx.scenes.scene2d.utils.Drawable) null);
        // The header's right side: Create, Save, Undo, Redo, Compile Scripts and Play, then Project and Settings (which hold every
        // file, graphics, theme and about action, M1.5 and Appendix E). Save, Undo and Redo are icons with their names as tool tips
        menuRow.add().expandX();
        if (world) {
            menuRow.add(new ActionTextButton(skin, actionRegistry, ACTION_NEW_GAME, "New", null)).height(BAR_BUTTON_HEIGHT).padRight(4);
            menuRow.add(new ActionTextButton(skin, actionRegistry, DefaultEditorActions.FILE_OPEN_SCENE, "Open", null))
                .height(BAR_BUTTON_HEIGHT).padRight(10);
        }
        createMenuBar = new EditorMenuBar(actionRegistry, List.of(DefaultEditorActions.MENU_CREATE), skin);
        menuRow.add(createMenuBar).padRight(8);
        if (studio) {
            menuRow.add(headerIcon(DefaultEditorActions.EDIT_UNDO, "undo")).size(HEADER_ICON_SIZE).padRight(2);
            menuRow.add(headerIcon(DefaultEditorActions.EDIT_REDO, "redo")).size(HEADER_ICON_SIZE).padRight(2);
            menuRow.add(headerIcon(DefaultEditorActions.FILE_SAVE_SCENE, "save")).size(HEADER_ICON_SIZE).padRight(10);
            menuRow.add(studioPlayControls()).padRight(10);
        } else {
            menuRow.add(headerIcon(DefaultEditorActions.FILE_SAVE_SCENE, "save")).size(HEADER_ICON_SIZE).padRight(2);
            menuRow.add(headerIcon(DefaultEditorActions.EDIT_UNDO, "undo")).size(HEADER_ICON_SIZE).padRight(2);
            menuRow.add(headerIcon(DefaultEditorActions.EDIT_REDO, "redo")).size(HEADER_ICON_SIZE).padRight(8);
            if (!world) {
                // The World layout's footer holds Play (TD-107 point 2); Play compiles scripts, Settings -> Tools compiles on demand
                menuRow.add(toolbar).padRight(4);
                menuRow.add(toolbar.getPlayControls()).padRight(8);
            }
        }
        headerMenuBar = EditorMenuBar.header(actionRegistry, skin);
        menuRow.add(headerMenuBar).padRight(8);
        root.add(ScrollingBar.around(menuRow, skin)).growX().minWidth(0)
            .height(studio ? WorldShell.STUDIO_HEADER_HEIGHT : world ? WorldShell.HEADER_HEIGHT : HEADER_HEIGHT).row();

        // 2. The tab row (TD-112, UI M3b): the map's drawers (the World strip's sections for the scene's game mode), then Assets,
        //    Layers, Scripts and AI Assistant (EditorDrawers.tabs()), each lit while open; the view drop-down at the right.
        if (!world) {
            Table tabRow = new Table(skin);
            tabRow.setBackground("subheader-bg");
            isolateViewportHover(tabRow);
            tabRow.add(worldStrip).left().padLeft(8);
            for (EditorDrawers.Drawer drawer : EditorDrawers.tabs()) {
                tabRow.add(drawerTab(drawer, studio)).height(WorldStripBar.TAB_HEIGHT).padRight(WorldStripBar.TAB_GAP);
            }
            tabRow.add().expandX();
            if (studio) {
                tabRow.add(studioViewToggle("Grid", ACTION_TOGGLE_GRID, () -> editorState.isGridVisible()))
                    .height(WorldStripBar.TAB_HEIGHT).padRight(4);
                tabRow.add(studioViewToggle("Snap", ACTION_TOGGLE_SNAP, () -> editorState.getSnapSettings().isEnabled()))
                    .height(WorldStripBar.TAB_HEIGHT).padRight(4);
                tabRow.add(studioViewToggle("Fit", ACTION_FIT_WORLD, null))
                    .height(WorldStripBar.TAB_HEIGHT).padRight(6);
            }
            tabRow.add(viewSelector()).height(WorldStripBar.TAB_HEIGHT).width(VIEW_SELECT_WIDTH).padRight(8);
            root.add(ScrollingBar.around(tabRow, skin)).growX().minWidth(0)
                .height(studio ? WorldShell.STUDIO_TAB_ROW_HEIGHT : TAB_ROW_HEIGHT).row();
        }

        // Game Genre and Game Mode are fed by the genre registry Play uses (M3b.4, TD-088), so they cannot disagree about what plays.
        // They, Play's fixes and Customize are in the Properties panel's World Settings (UI M3b, TD-112).
        GameGenres genres = playModeController.getProfileStep().getProfiles().getGenres();
        // TD-120: choosing a genre opens the scene in the mode the genre is made in (a converted or the original scene)
        GameGenreSelector genreSelector = new GameGenreSelector(editorState, genres, skin, id -> genreSwitch().choose(id));
        Table worldSettings = new Table(skin);
        worldSettings.top().left();
        worldSettings.defaults().left().padBottom(4);
        worldSettings.add(new Label("Game Genre", skin, "muted")).padRight(6);
        worldSettings.add(genreSelector).growX().row();
        worldSettings.add(genreSelector.getStatusLabel()).colspan(2).row();
        worldSettings.add(new Label("Game Mode", skin, "muted")).padRight(6);
        worldSettings.add(new GameModeSelector(editorState, genres, skin)).row();
        // TD-118: what Play tests the scene as, apart from its own genre and mode; works during Play by restarting it
        PlayAsSelector playAsSelector = new PlayAsSelector(editorState, playModeController, skin);
        worldSettings.add(new Label("Test As", skin, "muted")).padRight(6);
        worldSettings.add(playAsSelector).growX().row();
        worldSettings.add(playAsSelector.getSummaryLabel()).colspan(2).width(PlayAsSelector.summaryWidth()).row();
        worldSettings.add(new ProfileFixButtons(editorState, playModeController.getProfileStep(), skin)).colspan(2).row();
        worldSettings.add(createCustomizeGateway()).colspan(2).row();

        Actor studioWorldSettingsContent = null;
        if (studio) {
            ScrollPane generalScroll = new ScrollPane(worldSettings, skin);
            generalScroll.setFadeScrollBars(false);
            generalScroll.setScrollingDisabled(true, false);
            io.github.ldev22live.gdxunity.editor.desktop.ui.EnvironmentLightingPanel studioLighting =
                new io.github.ldev22live.gdxunity.editor.desktop.ui.EnvironmentLightingPanel(
                    skin, editorState,
                    () -> sceneRenderer3D != null ? sceneRenderer3D.getQuality() : io.github.ldev22live.gdxunity.engine.render.RenderQuality3D.MEDIUM,
                    q -> {
                        if (sceneRenderer3D != null) {
                            sceneRenderer3D.setQuality(q);
                            editorState.setStatusMessage("3D Render Quality: " + q.name(), false);
                        }
                    },
                    () -> new Vector3(viewCentre()));
            ScrollPane lightingScroll = new ScrollPane(studioLighting, skin);
            lightingScroll.setFadeScrollBars(false);
            lightingScroll.setScrollingDisabled(true, false);
            io.github.ldev22live.gdxunity.editor.desktop.ui.EnvironmentWaterPanel studioWater =
                new io.github.ldev22live.gdxunity.editor.desktop.ui.EnvironmentWaterPanel(
                    skin, editorState,
                    () -> sceneRenderer3D == null || sceneRenderer3D.isWaterAnimationEnabled(),
                    enabled -> {
                        if (sceneRenderer3D != null) {
                            sceneRenderer3D.setWaterAnimationEnabled(enabled);
                        }
                    },
                    () -> new Vector3(viewCentre()));
            ScrollPane waterScroll = new ScrollPane(studioWater, skin);
            waterScroll.setFadeScrollBars(false);
            waterScroll.setScrollingDisabled(true, false);
            PlayersPanel studioPlayers = new PlayersPanel(skin, editorState, scenarioEditor, levelSession, true);
            ScrollPane playersScroll = new ScrollPane(studioPlayers, skin);
            playersScroll.setFadeScrollBars(false);
            playersScroll.setScrollingDisabled(true, false);
            RulesPanel studioRules = new RulesPanel(skin, editorState, rulesEditor, () -> new Vector3(viewCentre()), true);
            ScrollPane rulesScroll = new ScrollPane(studioRules, skin);
            rulesScroll.setFadeScrollBars(false);
            rulesScroll.setScrollingDisabled(true, false);
            TabbedPanel wsTabs = new TabbedPanel(skin, List.of("General", "Lighting", "Water", "Players", "Rules"),
                List.of(generalScroll, lightingScroll, waterScroll, playersScroll, rulesScroll),
                0, null, false);
            this.studioWorldSettingsTabs = wsTabs;
            Table wsBox = new Table(skin);
            wsBox.add(ScrollingBar.around(wsTabs.getTabRow(), skin)).growX().minWidth(0f).height(26f).row();
            wsBox.add(wsTabs).grow().minWidth(0f).height(STUDIO_WORLD_SETTINGS_HEIGHT - 26f);
            studioWorldSettingsContent = wsBox;
        }

        // 3. The tool rail at the left of the map (TD-112: 7 focused icons in STUDIO; UI M3b: 11 icons in CLASSIC).
        Table rail = new Table(skin);
        rail.setBackground("card-bg");
        rail.top();
        isolateViewportHover(rail);
        if (studio) {
            buildStudioRail(rail);
        } else {
            railButton(rail, DefaultEditorActions.TOOL_SELECT, "select", () -> editorState.getToolMode() == ToolMode.SELECT);
            railButton(rail, DefaultEditorActions.TOOL_MOVE, "move", () -> editorState.getToolMode() == ToolMode.MOVE);
            railButton(rail, DefaultEditorActions.TOOL_ROTATE, "rotate", () -> editorState.getToolMode() == ToolMode.ROTATE);
            railButton(rail, DefaultEditorActions.TOOL_SCALE, "scale", () -> editorState.getToolMode() == ToolMode.SCALE);
            railButton(rail, ACTION_FOCUS_SELECTION, "focus", null);
            railButton(rail, SculptActions.TOGGLE_MODE, "sculpt", sculptSession::isSculptMode);
            railButton(rail, LevelActions.TOGGLE, "level", levelSession::isActive);
            rail.add(new Label("", skin)).height(RAIL_GAP).row();
            railButton(rail, ACTION_TOGGLE_GRID, "grid", null);
            railButton(rail, ACTION_TOGGLE_PHYSICS_DEBUG, "physics", null);
            railButton(rail, ACTION_RESET_VIEW, "reset_view", null);
            railButton(rail, DefaultEditorActions.VIEW_TOGGLE_2D_3D, "view_mode", null);
        }
        Table mapWithRail = new Table(skin) {
            private final Cell<Table> railCell = add(rail).top().padRight(6f).padLeft(4f).padTop(4f);
            private final Cell<TabbedPanel> mapCell = add(centerTabs).grow();

            @Override
            public void act(float delta) {
                boolean show = !world && currentWorkspace().showsWorldTools() && !editorState.isPlayModeActive();
                if ((railCell.getActor() != null) != show) {
                    railCell.setActor(show ? rail : null);
                    railCell.padRight(show ? 6f : 0f).padLeft(show ? 4f : 0f);
                    invalidate();
                }
                super.act(delta);
            }
        };

        isolateViewportHover(hierarchyPanel);
        com.badlogic.gdx.scenes.scene2d.ui.SplitPane leftSplit =
            new com.badlogic.gdx.scenes.scene2d.ui.SplitPane(hierarchyPanel, mapWithRail, false, skin);

        detailEditors = createDetailEditors(this::openGraph, modelAssets, this::openClip,
            sculptSession, this::onSculptExported, materialLibrary, terrainSession, projectRoot);
        ComponentCatalog componentCatalog = ComponentCatalog.createDefault();
        componentCatalog.register(new ComponentCatalog.Entry("Graph Script", "Scripting", GraphScriptComponent.class, true,
            this::createGraphScript));
        componentCatalog.register(new ComponentCatalog.Entry("Animator", "Animation", AnimatorComponent.class, false,
            this::createAnimator));
        InspectorPanel inspectorPanel = new InspectorPanel(editorState, skin, detailEditors, componentCatalog);
        // The Properties panel (TD-112, UI M3b): the open map tool's settings, else the selection's components; World Settings below
        PropertiesPanel propertiesPanel = world
            ? new PropertiesPanel(skin, new Table(), inspectorPanel, () -> false, new Table())
            : studio
                ? new PropertiesPanel(skin, levelPalette, inspectorPanel,
                    () -> showsMapToolSettings(levelSession.isActive(), selectedCenterTab), studioWorldSettingsContent)
                : new PropertiesPanel(skin, levelPalette, inspectorPanel,
                    () -> showsMapToolSettings(levelSession.isActive(), selectedCenterTab), worldSettings);
        isolateViewportHover(propertiesPanel);
        if (studio) {
            this.studioPropertiesPanel = propertiesPanel;
            propertiesPanel.setWorldSettingsOpen(false);
            propertiesPanel.setOnCollapse(() -> {
                if (panelLayout.hideDetails()) {
                    editorState.setStatusMessage("Properties: hidden", false);
                }
            });
        }
        this.assistantPanel = new io.github.ldev22live.gdxunity.editor.desktop.ui.AssistantPanel(assistantService, skin);
        this.rightSplit = new com.badlogic.gdx.scenes.scene2d.ui.SplitPane(propertiesPanel,
            new com.badlogic.gdx.scenes.scene2d.ui.Container<>(assistantPanel).minHeight(0f).fill(), true, skin);
        this.rightSplit.setSplitAmount(detailsSplitAmount());
        this.rightSplit.setMinSplitAmount(ASSISTANT_SPLIT_MIN);
        this.rightSplit.setMaxSplitAmount(1.0f);

        com.badlogic.gdx.scenes.scene2d.ui.SplitPane centerRightSplit =
            new com.badlogic.gdx.scenes.scene2d.ui.SplitPane(leftSplit,
                "0".equals(System.getenv(ASSISTANT_VARIABLE)) ? propertiesPanel : rightSplit, false, skin);

        // Content Browser rows can be dragged into the scene view; the drop lands under the mouse
        DragAndDrop assetDragAndDrop = new DragAndDrop();
        assetDragAndDrop.addTarget(new DragAndDrop.Target(sceneViewport) {
            @Override
            public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                return payload.getObject() instanceof AssetReference;
            }

            @Override
            public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                AssetReference asset = (AssetReference) payload.getObject();
                if (AssetType.fromPath(asset.getPath()) == AssetType.MATERIAL) {
                    // A material goes on the shape under the mouse (roadmap M2.2), not into the scene as a new entity
                    MaterialAssignment.assign(editorState, materialLibrary, viewportInteraction.entityAt(x, y, sceneViewport.getWidth(),
                        sceneViewport.getHeight()).orElse(null), asset.getPath());
                    return;
                }
                Vector3 position = viewportInteraction.worldPointAt(x, y, sceneViewport.getWidth(), sceneViewport.getHeight());
                AssetPlacement.place(editorState, asset, position);
            }
        });
        // In the multi-pane view the drop lands at the orbit target, since no single pane is under the mouse
        assetDragAndDrop.addTarget(new DragAndDrop.Target(multiViewport) {
            @Override
            public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                return payload.getObject() instanceof AssetReference;
            }

            @Override
            public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                AssetReference asset = (AssetReference) payload.getObject();
                if (AssetType.fromPath(asset.getPath()) == AssetType.MATERIAL) {
                    // No single pane is under the mouse here, so a material goes on the selection
                    MaterialAssignment.assign(editorState, materialLibrary, editorState.getSelectedEntity(), asset.getPath());
                    return;
                }
                AssetPlacement.place(editorState, asset, spawnPosition());
            }
        });
        // A material dropped on Details goes on the selected entity's material slot (roadmap M2.2)
        assetDragAndDrop.addTarget(new DragAndDrop.Target(inspectorPanel) {
            @Override
            public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                return payload.getObject() instanceof AssetReference asset && AssetType.fromPath(asset.getPath()) == AssetType.MATERIAL;
            }

            @Override
            public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                MaterialAssignment.assign(editorState, materialLibrary, editorState.getSelectedEntity(),
                    ((AssetReference) payload.getObject()).getPath());
            }
        });
        if (assetBrowserPanel != null) {
            assetBrowserPanel.dispose();
        }
        io.github.ldev22live.gdxunity.editor.desktop.ui.AssetBrowserPanel assetBrowser =
            new io.github.ldev22live.gdxunity.editor.desktop.ui.AssetBrowserPanel(editorState, assetCatalog, skin, assetDragAndDrop);
        this.assetBrowserPanel = assetBrowser;
        assetBrowser.setModelThumbnails(modelThumbnails);
        assetBrowser.setSpriteThumbnails(spriteThumbnails);
        assetBrowser.setOnPlaceAsset(meta -> {
            Vector3 centre = spawnPosition();
            if (meta.type() == AssetType.MODEL) {
                levelSession.placeModelOnGround(meta.getPath(), centre.x, centre.z, centre.y);
            } else if (meta.type() == AssetType.PREFAB && editorState.getPrefabService() != null) {
                if (editorState.getPrefabService().instantiate(meta.reference(), centre) != null) {
                    editorState.setStatusMessage("Placed prefab " + meta.reference().getFileName(), false);
                }
            }
        });
        assetBrowser.setOnScatterAsset(meta -> {
            if (!levelSession.isActive()) {
                actionRegistry.execute(LevelActions.TOGGLE);
            }
            levelSession.setFocus(io.github.ldev22live.gdxunity.editor.terrain.LevelSession.Focus.OBJECTS);
            levelSession.setTool(io.github.ldev22live.gdxunity.editor.terrain.LevelSession.Tool.SCATTER);
            levelSession.setObjectPath(meta.getPath());
            editorState.setStatusMessage("Scatter ready: " + meta.reference().getFileName(), false);
        });
        // Testing aids (TD-054, V06): folder, category, search, view mode, and selected asset
        String startFolder = System.getenv(START_FOLDER_VARIABLE);
        if (startFolder != null && !startFolder.isBlank()) {
            assetBrowser.showFolder(startFolder);
        }
        String startAssetCat = System.getenv("GDXUNITY_EDITOR_ASSET_CATEGORY");
        if (startAssetCat != null && !startAssetCat.isBlank()) {
            io.github.ldev22live.gdxunity.editor.core.asset.V06AssetCategory cat =
                io.github.ldev22live.gdxunity.editor.core.asset.V06AssetCategory.find(startAssetCat);
            if (cat != null) {
                assetBrowser.selectCategory(cat);
            }
        }
        String startAssetSearch = System.getenv("GDXUNITY_EDITOR_ASSET_SEARCH");
        if (startAssetSearch != null && !startAssetSearch.isBlank()) {
            assetBrowser.setSearchQuery(startAssetSearch);
        }
        String startAssetView = System.getenv("GDXUNITY_EDITOR_ASSET_VIEW");
        if ("list".equalsIgnoreCase(startAssetView)) {
            assetBrowser.setGridView(false);
        } else if ("grid".equalsIgnoreCase(startAssetView)) {
            assetBrowser.setGridView(true);
        }
        String startAssetSelect = System.getenv("GDXUNITY_EDITOR_ASSET_SELECT");
        if (startAssetSelect != null && !startAssetSelect.isBlank()) {
            assetBrowser.selectAssetPath(startAssetSelect);
        }
        assetBrowser.setOnOpen(this::openAssetInItsEditor);

        // The Asset Library and the Console are separate drawers (UI M3); when both are open they share the bottom, side by side
        // The Assets drawer (UI M4): the project's files, and the curated packs a person downloads and imports (TD-094, TD-095)
        if (packImportPanel != null) {
            packImportPanel.dispose();
        }
        this.packImportPanel = new io.github.ldev22live.gdxunity.editor.desktop.ui.PackImportPanel(skin,
            io.github.ldev22live.gdxunity.editor.core.asset.library.KenneyPacks.ALL, project.getRoot(), editorState, editorLog, editorDialogs,
            assetCatalog::scan);
        // Poly Haven (UI M5, TD-095): online only when this tab is opened or a person searches or downloads
        if (polyHavenPanel != null) {
            polyHavenPanel.dispose();
        }
        io.github.ldev22live.gdxunity.editor.core.asset.library.JdkHttpSource http =
            new io.github.ldev22live.gdxunity.editor.core.asset.library.JdkHttpSource(urGameForgeVersion(),
                io.github.ldev22live.gdxunity.editor.core.asset.library.PolyHavenProvider.HOSTS);
        // UI M7: previews come from the same cache folder; downloads are placed on the ground or applied to the selection
        io.github.ldev22live.gdxunity.editor.desktop.ui.ProviderLibraryPanel.Placement placement =
            new io.github.ldev22live.gdxunity.editor.desktop.ui.ProviderLibraryPanel.Placement() {
                @Override
                public void placeModel(String path) {
                    Vector3 centre = spawnPosition();
                    levelSession.placeModelOnGround(path, centre.x, centre.z, centre.y);
                }

                @Override
                public void applyMaterial(String path) {
                    MaterialAssignment.assign(editorState, materialLibrary, editorState.getSelectedEntity(), path);
                }
            };
        this.polyHavenPanel = new io.github.ldev22live.gdxunity.editor.desktop.ui.ProviderLibraryPanel(skin,
            new io.github.ldev22live.gdxunity.editor.core.asset.library.PolyHavenProvider(http, assetLibraryCacheDir), http,
            new io.github.ldev22live.gdxunity.editor.core.asset.library.ThumbnailCache(http, assetLibraryCacheDir), placement,
            project.getRoot(), editorState, editorLog, assetCatalog::scan);
        // ambientCG (UI M6, TD-095): materials only, the same tab, checks and installer as Poly Haven
        if (ambientCgPanel != null) {
            ambientCgPanel.dispose();
        }
        io.github.ldev22live.gdxunity.editor.core.asset.library.JdkHttpSource ambientHttp =
            new io.github.ldev22live.gdxunity.editor.core.asset.library.JdkHttpSource(urGameForgeVersion(),
                io.github.ldev22live.gdxunity.editor.core.asset.library.AmbientCgProvider.HOSTS);
        this.ambientCgPanel = new io.github.ldev22live.gdxunity.editor.desktop.ui.ProviderLibraryPanel(skin,
            new io.github.ldev22live.gdxunity.editor.core.asset.library.AmbientCgProvider(ambientHttp, assetLibraryCacheDir), ambientHttp,
            new io.github.ldev22live.gdxunity.editor.core.asset.library.ThumbnailCache(ambientHttp, assetLibraryCacheDir), placement,
            project.getRoot(), editorState, editorLog, assetCatalog::scan);
        TabbedPanel assetLibrary = new TabbedPanel(skin, List.of("Project", "Import", "Poly Haven", "ambientCG"),
            List.of(assetBrowser, packImportPanel, polyHavenPanel, ambientCgPanel), 0, index -> {
                if (index == ASSET_TAB_POLY_HAVEN) {
                    polyHavenPanel.onShown();
                } else if (index == ASSET_TAB_AMBIENT_CG) {
                    ambientCgPanel.onShown();
                }
            });
        this.assetLibraryTabs = assetLibrary;
        isolateViewportHover(assetLibrary);
        TabbedPanel console = createConsole();
        isolateViewportHover(console);
        com.badlogic.gdx.scenes.scene2d.ui.SplitPane bottomSplit =
            new com.badlogic.gdx.scenes.scene2d.ui.SplitPane(assetLibrary, console, false, skin);
        com.badlogic.gdx.scenes.scene2d.ui.SplitPane mainSplit =
            new com.badlogic.gdx.scenes.scene2d.ui.SplitPane(centerRightSplit, bottomSplit, true, skin);
        configureLayoutSplits(leftSplit, centerRightSplit, mainSplit, bottomSplit);

        // 3. The panels around the centre tabs, open or closed as PanelLayout says (World layout, TD-085). A closed panel is taken
        //    out of the split rather than squeezed to nothing, so the centre gets the whole room; the panels keep their state.
        Actor rightColumn = "0".equals(System.getenv(ASSISTANT_VARIABLE)) ? propertiesPanel : rightSplit;
        Container<Actor> panelsArea = new Container<Actor>() {
            private int arranged = -1;

            @Override
            public void act(float delta) {
                boolean outliner = panelLayout.isOutlinerShown();
                // The Properties panel is always there (the reference layout, UI M3b) unless hidden from the status bar; the AI
                // Assistant shares the right column, so an open Assistant keeps the column open
                boolean right = panelLayout.getDetailsMode() != PanelLayout.DetailsMode.HIDDEN || isAssistantVisible;
                boolean assets = panelLayout.isAssetLibraryShown();
                boolean consoleOpen = panelLayout.isConsoleShown();
                int key = (outliner ? 1 : 0) | (right ? 2 : 0) | (assets ? 4 : 0) | (consoleOpen ? 8 : 0);
                if (key != arranged) {
                    Actor middle = mapWithRail;
                    if (outliner) {
                        leftSplit.setFirstWidget(hierarchyPanel);
                        leftSplit.setSecondWidget(middle);
                        middle = leftSplit;
                    }
                    if (right) {
                        centerRightSplit.setFirstWidget(middle);
                        centerRightSplit.setSecondWidget(rightColumn);
                        middle = centerRightSplit;
                    }
                    if (assets || consoleOpen) {
                        Actor bottom = assetLibrary;
                        if (assets && consoleOpen) {
                            bottomSplit.setFirstWidget(assetLibrary);
                            bottomSplit.setSecondWidget(console);
                            bottom = bottomSplit;
                        } else if (consoleOpen) {
                            bottom = console;
                        }
                        mainSplit.setFirstWidget(middle);
                        mainSplit.setSecondWidget(bottom);
                        middle = mainSplit;
                    }
                    setActor(middle);
                    arranged = key;
                }
                super.act(delta);
            }
        };
        panelsArea.fill();
        panelsArea.minSize(0f);
        root.add(panelsArea).grow().row();
        if (world) {
            WorldCategories categories = new WorldCategories(skin, editorState, levelSession, () -> actionRegistry.execute(LevelActions.TOGGLE),
                worldStrip, levelPalette, new PlayersPanel(skin, editorState, scenarioEditor, levelSession),
                new RulesPanel(skin, editorState, rulesEditor, () -> new Vector3(viewCentre())), new EditorStatusBar(editorState, skin),
                () -> currentWorkspace().showsWorldTools() && !editorState.isPlayModeActive() && !sculptSession.isSculptMode());
            worldCategories = categories;
            root.add(categories.getBar()).growX().minWidth(0).height(WorldShell.CATEGORY_BAR_HEIGHT).row();
            root.add(categories.getPaletteRow()).growX().minWidth(0).row();
            GameGenreSelector footerGenre = new GameGenreSelector(editorState, genres, skin, id -> genreSwitch().choose(id));
            EditorFooter footer = new EditorFooter(skin, footerGenre, new GameModeSelector(editorState, genres, skin),
                footerGenre.getStatusLabel(), new ProfileFixButtons(editorState, playModeController.getProfileStep(), skin),
                createCustomizeGateway(), toolbar.getPlayControls());
            root.add(footer).growX().minWidth(0).height(WorldShell.FOOTER_HEIGHT);
            return;
        }

        // 4. The status bar (TD-112, UI M3b): links that open Assets, Layers, Console/Scripts and Properties, the status line,
        //    and on the right the ground's size and whether the world is saved
        Table statusRow = new Table(skin);
        statusRow.setBackground("header-bg");
        isolateViewportHover(statusRow);
        for (EditorDrawers.Drawer drawer : EditorDrawers.docked()) {
            if (!drawer.actionId().equals(EditorDrawers.TOGGLE_ASSISTANT)) {
                statusRow.add(drawerButton(drawer, studio)).height(BAR_BUTTON_HEIGHT).padLeft(4);
            }
        }
        statusRow.add(new EditorStatusBar(editorState, skin)).growX().minWidth(0).padLeft(8);
        statusRow.add(playAsSelector.getBadge()).padLeft(8);
        statusRow.add(new Label("", skin, "muted") {
            @Override
            public void act(float delta) {
                super.act(delta);
                String text = worldSummary();
                if (!text.contentEquals(getText())) {
                    setText(text);
                    setColor(skin.getColor(sceneFiles.isDirty() ? "warning" : "success"));
                }
            }
        }).padLeft(8).padRight(10);
        root.add(statusRow).growX().minWidth(0).height(studio ? WorldShell.STUDIO_STATUS_BAR_HEIGHT : FOOTER_HEIGHT);
    }

    /**
     * The World layout's map overlays (TD-107 point 3): "World / <scene>" at the top left, the camera choice at the top right, the
     * minimap at the bottom left and the selection card at the bottom right. Only the overlays take clicks.
     */
    private Table worldOverlay() {
        Table overlay = new Table();
        overlay.setTouchable(Touchable.childrenOnly);
        Label context = new Label("", skin) {
            @Override
            public void act(float delta) {
                super.act(delta);
                String text = "World / " + (editorState.getActiveScene() == null ? "" : editorState.getActiveScene().getName());
                if (!text.contentEquals(getText())) {
                    setText(text);
                }
            }
        };
        Container<Label> contextChip = new Container<>(context);
        contextChip.setBackground(skin.getDrawable("card-bg"));
        contextChip.pad(4f, 10f, 4f, 10f);
        Container<Actor> cameraChip = new Container<>(viewSelector());
        cameraChip.width(VIEW_SELECT_WIDTH).height(WorldStripBar.TAB_HEIGHT - 6f);
        if (minimapView != null) {
            minimapView.dispose();
        }
        minimapView = new MinimapView(editorState, this::viewCentre, this::centreViewOn);
        SelectionCard selectionCard = new SelectionCard(skin, editorState, actionRegistry,
            entity -> CustomizeGateway.editSelected(entity, editorState.getSerializer().getRegistry()), this::runEditOffer, scenarioEditor);
        overlay.add(contextChip).top().left().pad(8f).expandX();
        overlay.add(cameraChip).top().right().pad(8f).row();
        overlay.add(minimapView).bottom().left().pad(8f).expandY();
        overlay.add(selectionCard).bottom().right().pad(8f);
        return overlay;
    }

    /** Where the editor's view is centred: the 3D orbit target, or the 2D camera's position (the minimap's mark). */
    private Vector3 viewCentre() {
        if (editorState.getViewportMode() == ViewportMode.VIEW_3D) {
            return viewCentreScratch.set(cameraController3D.getTarget());
        }
        return viewCentreScratch.set(sceneCamera.getPosition().x, sceneCamera.getPosition().y, 0f);
    }

    /** Centres the editor's view on {@code point} (a minimap click), keeping the 3D camera's angle and distance. */
    private void centreViewOn(Vector3 point) {
        if (editorState.getViewportMode() == ViewportMode.VIEW_3D) {
            Vector3 offset = new Vector3(sceneCamera3D.getPosition()).sub(cameraController3D.getTarget());
            sceneCamera3D.setPosition(new Vector3(point).add(offset));
            sceneCamera3D.update();
            cameraController3D.setTarget(point);
        } else {
            sceneCamera.setPosition(point.x, point.y, 0f);
        }
    }

    /**
     * Restores persisted divider positions onto the workspace SplitPanes after configuring min/max bounds, and binds
     * them for lifecycle synchronization before theme rebuilds, layout switches, and disposal (V10-003 W-2).
     */
    void configureLayoutSplits(com.badlogic.gdx.scenes.scene2d.ui.SplitPane left,
                               com.badlogic.gdx.scenes.scene2d.ui.SplitPane rightOuter,
                               com.badlogic.gdx.scenes.scene2d.ui.SplitPane mainBottom,
                               com.badlogic.gdx.scenes.scene2d.ui.SplitPane bottomDrawers) {
        left.setMinSplitAmount(WorkspaceLayoutPersistence.LEFT_SPLIT_MIN);
        left.setMaxSplitAmount(WorkspaceLayoutPersistence.LEFT_SPLIT_MAX);
        left.setSplitAmount(layoutPersistence.restoredLeftSplitAmount());

        rightOuter.setMinSplitAmount(WorkspaceLayoutPersistence.RIGHT_OUTER_SPLIT_MIN);
        rightOuter.setMaxSplitAmount(WorkspaceLayoutPersistence.RIGHT_OUTER_SPLIT_MAX);
        rightOuter.setSplitAmount(layoutPersistence.restoredRightOuterSplitAmount());

        bottomDrawers.setMinSplitAmount(WorkspaceLayoutPersistence.BOTTOM_DRAWERS_SPLIT_MIN);
        bottomDrawers.setMaxSplitAmount(WorkspaceLayoutPersistence.BOTTOM_DRAWERS_SPLIT_MAX);
        bottomDrawers.setSplitAmount(layoutPersistence.restoredBottomDrawersSplitAmount());

        mainBottom.setMinSplitAmount(WorkspaceLayoutPersistence.MAIN_SPLIT_MIN);
        mainBottom.setMaxSplitAmount(WorkspaceLayoutPersistence.MAIN_SPLIT_MAX);
        mainBottom.setSplitAmount(layoutPersistence.restoredMainSplitAmount());

        this.leftOuterSplit = left;
        this.rightOuterSplit = rightOuter;
        this.mainBottomSplit = mainBottom;
        this.bottomDrawersSplit = bottomDrawers;
    }

    /** Captures initialised SplitPane divider amounts back into the active {@link WorkspaceLayoutPersistence} state. */
    void syncSplitPanesToLayout() {
        layoutPersistence.captureSplitAmounts(
            leftOuterSplit != null ? leftOuterSplit.getSplitAmount() : null,
            rightOuterSplit != null ? rightOuterSplit.getSplitAmount() : null,
            mainBottomSplit != null ? mainBottomSplit.getSplitAmount() : null,
            bottomDrawersSplit != null ? bottomDrawersSplit.getSplitAmount() : null);
    }

    /** Settings -> Panels -> Switch Studio / World Layout: switches between the TD-112 studio layout and TD-107 world fallback. */
    void toggleLayoutStyle() {
        layoutStyle = layoutPersistence.toggleStudioAndWorld();
        if (multiViewport != null) {
            multiViewport.setCompactSinglePaneOverlay(layoutStyle == WorldShell.Style.STUDIO);
        }
        if (uiStage != null) {
            uiStage.clear();
            buildUi();
        }
        editorState.setStatusMessage("Layout: " + (layoutStyle == WorldShell.Style.STUDIO ? "urGameForge Studio" : "World (scenario fallback)"), false);
    }

    /**
     * Settings -> Panels -> Reset Workspace Layout (V10-003-R): after {@code dialogs} confirms, resets the active layout (Studio or
     * World, never the other one) to its first-run default: panels, Properties mode, divider positions and the Console's tab. Saves it
     * to the active layout's own file and rebuilds the UI. Cancelling, or a dialog service that cannot ask, changes nothing.
     *
     * @return true when the layout was reset
     */
    boolean resetWorkspaceLayout(EditorDialogService dialogs) {
        String name = layoutStyle == WorldShell.Style.STUDIO ? "urGameForge Studio" : layoutStyle == WorldShell.Style.WORLD
            ? "World" : "Classic";
        boolean confirmed = dialogs != null && dialogs.confirm("Reset Workspace Layout",
            "Reset the " + name + " layout to its default panels and divider positions? The other layout is not changed.");
        if (!confirmed) {
            editorState.setStatusMessage("Workspace layout not reset", false);
            return false;
        }
        layoutPersistence.resetActiveToDefaults();
        // The live panes would otherwise copy the old divider positions back on save
        applyRestoredSplitAmounts();
        selectedConsoleTab = CONSOLE_TAB_LOG;
        layoutPersistence.save();
        if (uiStage != null) {
            uiStage.clear();
            buildUi();
        }
        editorState.setStatusMessage("Workspace layout reset: " + name, false);
        return true;
    }

    /** Sets every built workspace SplitPane to the active layout's validated stored amount. */
    private void applyRestoredSplitAmounts() {
        if (leftOuterSplit != null) {
            leftOuterSplit.setSplitAmount(layoutPersistence.restoredLeftSplitAmount());
        }
        if (rightOuterSplit != null) {
            rightOuterSplit.setSplitAmount(layoutPersistence.restoredRightOuterSplitAmount());
        }
        if (mainBottomSplit != null) {
            mainBottomSplit.setSplitAmount(layoutPersistence.restoredMainSplitAmount());
        }
        if (bottomDrawersSplit != null) {
            bottomDrawersSplit.setSplitAmount(layoutPersistence.restoredBottomDrawersSplitAmount());
        }
    }

    WorkspaceLayoutPersistence getLayoutPersistence() {
        return layoutPersistence;
    }

    WorldShell.Style getLayoutStyle() {
        return layoutStyle;
    }

    /** Settings → Tools → Compile Scripts: compiles the project's scripts now (Play also compiles them). */
    private void compileScriptsNow() {
        boolean compiled = editorState.getScriptManager().compileAll();
        editorState.setStatusMessage(compiled ? "Scripts compiled" : "Scripts did not compile: see the Console", !compiled);
    }

    /** Adds labelled top-bar buttons for the {@code {actionId, label}} pairs. */
    private void addBarButtons(Table bar, String[][] buttons) {
        for (String[] button : buttons) {
            bar.add(new ActionTextButton(skin, actionRegistry, button[0], button[1], null))
                .height(BAR_BUTTON_HEIGHT).padRight(BAR_BUTTON_GAP);
        }
    }

    /** A top-bar button for a transform tool, drawn selected while that tool is the active one. */
    private void addToolButton(Table bar, String actionId, String label, ToolMode mode) {
        bar.add(new ActionTextButton(skin, actionRegistry, actionId, label, () -> editorState.getToolMode() == mode))
            .height(BAR_BUTTON_HEIGHT).padRight(BAR_BUTTON_GAP);
    }

    /** The Console drawer (UI M3): the Output Log and the Profiler (M9.6). The Timeline moved to the Animations tab (TD-044). */
    private TabbedPanel createConsole() {
        this.profilerPanel = new ProfilerPanel(frameProfiler, skin);
        this.profilerAid = "1".equals(System.getenv(PROFILER_VARIABLE));
        if (profilerAid) {
            selectedConsoleTab = CONSOLE_TAB_PROFILER;
            layoutPersistence.runTestingOverride(() -> {
                if (!panelLayout.isConsoleShown()) {
                    panelLayout.toggleConsole();
                }
            });
        }
        this.consoleTabs = new TabbedPanel(skin,
            List.of("Console", "Profiler"),
            List.of(new OutputLogPanel(editorLog, skin), profilerPanel),
            Math.min(selectedConsoleTab, CONSOLE_TAB_PROFILER), index -> selectedConsoleTab = index);
        return consoleTabs;
    }

    /** Applies {@link #DRAWER_VARIABLE} inside the testing-override persistence guard (V10-003 W-1). */
    void applyDrawerAidForTesting(String names) {
        layoutPersistence.runTestingOverride(() -> openDrawersForTesting(names));
    }

    /** Opens the drawers the testing aid names, as their tabs would; see {@link #DRAWER_VARIABLE}. */
    private void openDrawersForTesting(String names) {
        for (String name : names.split(",")) {
            // "Terrain:Paint" opens the Terrain drawer with the Paint tool in hand
            String[] parts = name.trim().split(":", 2);
            String label = parts[0].trim();
            Optional<EditorDrawers.Drawer> drawer = EditorDrawers.ALL.stream().filter(d -> d.label().equalsIgnoreCase(label)).findFirst();
            if (label.equalsIgnoreCase("General")) {
                // TD-118: World Settings' General tab, where Game Genre, Game Mode and Test As are
                if (studioPropertiesPanel != null && studioWorldSettingsTabs != null) {
                    panelLayout.revealDetails();
                    studioPropertiesPanel.setWorldSettingsOpen(true);
                    studioWorldSettingsTabs.select(WORLD_SETTINGS_TAB_GENERAL);
                } else {
                    editorLog.error(LOG_SOURCE, DRAWER_VARIABLE + ": General World Settings tab requires Studio layout");
                }
            } else if (label.equalsIgnoreCase("Lighting") || label.equalsIgnoreCase("Environment")) {
                if (studioPropertiesPanel != null && studioWorldSettingsTabs != null) {
                    panelLayout.revealDetails();
                    studioPropertiesPanel.setWorldSettingsOpen(true);
                    studioWorldSettingsTabs.select(WORLD_SETTINGS_TAB_LIGHTING);
                } else {
                    editorLog.error(LOG_SOURCE, DRAWER_VARIABLE + ": Lighting World Settings tab requires Studio layout");
                }
            } else if (label.equalsIgnoreCase("Water") || label.equalsIgnoreCase("Waterfall")) {
                if (studioPropertiesPanel != null && studioWorldSettingsTabs != null) {
                    panelLayout.revealDetails();
                    studioPropertiesPanel.setWorldSettingsOpen(true);
                    studioWorldSettingsTabs.select(WORLD_SETTINGS_TAB_WATER);
                } else {
                    editorLog.error(LOG_SOURCE, DRAWER_VARIABLE + ": Water World Settings tab requires Studio layout");
                }
            } else if (label.equalsIgnoreCase(WorldShell.RULES.label())) {
                if (worldCategories != null) {
                    worldCategories.openRules();
                } else if (studioPropertiesPanel != null && studioWorldSettingsTabs != null) {
                    panelLayout.revealDetails();
                    studioPropertiesPanel.setWorldSettingsOpen(true);
                    studioWorldSettingsTabs.select(WORLD_SETTINGS_TAB_RULES);
                } else {
                    editorLog.error(LOG_SOURCE, DRAWER_VARIABLE + ": Rules is not available in the Classic layout");
                }
            } else if (label.equalsIgnoreCase(WorldShell.PLAYERS.label())) {
                // Available in both the Studio World Settings drawer (TD-112) and the World layout category bar (A04)
                if (worldCategories != null) {
                    worldCategories.openPlayers();
                } else if (studioPropertiesPanel != null && studioWorldSettingsTabs != null) {
                    panelLayout.revealDetails();
                    studioPropertiesPanel.setWorldSettingsOpen(true);
                    studioWorldSettingsTabs.select(WORLD_SETTINGS_TAB_PLAYERS);
                } else {
                    editorLog.error(LOG_SOURCE, DRAWER_VARIABLE + ": Players is not available in the Classic layout");
                }
            } else if (drawer.isEmpty()) {
                editorLog.error(LOG_SOURCE, DRAWER_VARIABLE + ": no drawer named " + label);
            } else if (drawer.get().section() != null) {
                if (!levelSession.isActive()) {
                    actionRegistry.execute(LevelActions.TOGGLE);
                }
                levelSession.setFocus(io.github.ldev22live.gdxunity.editor.terrain.LevelSession.Focus.valueOf(drawer.get().section().name()));
                if (parts.length == 2) {
                    String arg = parts[1].trim();
                    if ("NewLevel".equalsIgnoreCase(arg) || "New".equalsIgnoreCase(arg)) {
                        if (levelSession.findGround() == null) {
                            levelSession.createLevel(io.github.ldev22live.gdxunity.engine.terrain.Surface.GRASS);
                        }
                    } else {
                        try {
                            levelSession.setTool(io.github.ldev22live.gdxunity.editor.terrain.LevelSession.Tool.valueOf(
                                arg.toUpperCase(java.util.Locale.ROOT)));
                        } catch (IllegalArgumentException e) {
                            editorLog.error(LOG_SOURCE, DRAWER_VARIABLE + ": no level tool named " + arg);
                        }
                    }
                }
            } else if (drawer.get().actionId().equals(PanelLayout.CYCLE_DETAILS) && parts.length == 2
                && ("off".equalsIgnoreCase(parts[1].trim()) || "hidden".equalsIgnoreCase(parts[1].trim()))) {
                panelLayout.hideDetails();
            } else {
                if (!drawerOpenState(drawer.get()).getAsBoolean()) {
                    actionRegistry.execute(drawer.get().actionId());
                }
                // "Scripts:graphs/Greeter.graph" also opens that graph asset in the Visual Scripting editor
                if (parts.length == 2 && drawer.get().actionId().equals(EditorDrawers.TOGGLE_SCRIPTS) && graphEditorPanel != null) {
                    graphEditorPanel.open(new AssetReference(parts[1].trim()));
                }
                // "Assets:Import" shows the Import tab (UI M4), "Assets:Poly Haven" the Poly Haven tab (UI M5)
                if (parts.length == 2 && drawer.get().actionId().equals(PanelLayout.TOGGLE_BOTTOM_PANEL) && assetLibraryTabs != null) {
                    String tab = parts[1].trim().replace(" ", "");
                    int index = tab.equalsIgnoreCase("import") ? 1 : tab.equalsIgnoreCase("polyhaven") ? ASSET_TAB_POLY_HAVEN
                        : tab.equalsIgnoreCase("ambientcg") ? ASSET_TAB_AMBIENT_CG : 0;
                    assetLibraryTabs.select(index);
                    if (index == ASSET_TAB_POLY_HAVEN) {
                        polyHavenPanel.onShown();
                    } else if (index == ASSET_TAB_AMBIENT_CG) {
                        ambientCgPanel.onShown();
                    }
                }
            }
        }
    }

    /**
     * The status bar's world summary (TD-112, UI M3b): the size of the ground's grid when the scene has a terrain, then
     * "Saved ✓" or "Unsaved ●".
     */
    private String worldSummary() {
        String size = "";
        Scene scene = editorState.getActiveScene();
        if (scene != null) {
            for (io.github.ldev22live.gdxunity.engine.scene.Entity entity : scene.getAllEntities()) {
                io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent terrain =
                    entity.getComponent(io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent.class);
                if (terrain != null) {
                    io.github.ldev22live.gdxunity.engine.terrain.Terrain ground = terrainSession.getLibrary().get(terrain.getTerrainPath());
                    if (ground != null) {
                        size = mapSizeLabel(ground) + "  ·  ";
                    }
                    break;
                }
            }
        }
        return size + (sceneFiles.isDirty() ? "Unsaved ●" : "Saved ✓");
    }

    /**
     * The map size the status bar shows (V07-002): the ground's cells across and deep, so a 64 x 64-cell map with 65 x 65 height
     * points reads "64 × 64", as its title and the web editor say.
     */
    static String mapSizeLabel(Terrain ground) {
        Objects.requireNonNull(ground, "ground cannot be null");
        return (ground.getResolutionX() - 1) + " × " + (ground.getResolutionZ() - 1);
    }

    /** A drawer tab of the tab row (TD-112, UI M3b): its icon and name; it runs the drawer's action and is lit while open. */
    private ImageTextButton drawerTab(EditorDrawers.Drawer drawer, boolean studio) {
        String icon = switch (drawer.actionId()) {
            case PanelLayout.TOGGLE_BOTTOM_PANEL -> "assets";
            case PanelLayout.TOGGLE_OUTLINER -> "layers";
            case EditorDrawers.TOGGLE_SCRIPTS, PanelLayout.TOGGLE_CONSOLE -> "scripts";
            case EditorDrawers.TOGGLE_ASSISTANT -> "assistant";
            default -> throw new IllegalStateException("No tab icon for the drawer " + drawer.label());
        };
        if (studio && EditorDrawers.TOGGLE_ASSISTANT.equals(drawer.actionId())) {
            // TD-112 / V01: keep AI Assistant honestly disabled in the studio tab row until A18/A19 local agent orchestration ships
            ImageTextButton disabledTab = new ImageTextButton(drawer.label(), skin, EditorSkinFactory.DRAWER_STYLE_PREFIX + icon);
            disabledTab.setDisabled(true);
            disabledTab.addListener(new TextTooltip(WorldShell.AI_ASSISTANT_DISABLED_REASON, skin));
            disabledTab.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    editorState.setStatusMessage(WorldShell.AI_ASSISTANT_DISABLED_REASON, false);
                }
            });
            return disabledTab;
        }
        java.util.function.BooleanSupplier open = drawerOpenState(drawer);
        ImageTextButton tab = new ImageTextButton(drawer.label(), skin, EditorSkinFactory.DRAWER_STYLE_PREFIX + icon) {
            @Override
            public void act(float delta) {
                setProgrammaticChangeEvents(false);
                setChecked(open.getAsBoolean());
                super.act(delta);
            }
        };
        tab.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                actionRegistry.execute(drawer.actionId());
            }
        });
        return tab;
    }

    /** Prominent green circular Play / red Stop button (with Pause while running) for the urGameForge header (TD-112, V01). */
    private Table studioPlayControls() {
        Table box = new Table(skin);
        ImageButton playButton = new ImageButton(skin, "play-circle");
        playButton.addListener(new TextTooltip("Play scene", skin));
        playButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (playModeController.isPaused()) {
                    playModeController.resume();
                } else if (playModeController.isStopped()) {
                    playModeController.play();
                }
            }
        });
        ImageButton stopButton = new ImageButton(skin, "stop-circle");
        stopButton.addListener(new TextTooltip("Stop scene", skin));
        stopButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                playModeController.stop();
            }
        });
        TextButton pauseButton = new TextButton("Pause", skin, "flat");
        pauseButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (playModeController.isPlaying()) {
                    playModeController.pause();
                } else if (playModeController.isPaused()) {
                    playModeController.resume();
                }
            }
        });
        Table holder = new Table(skin) {
            private PlayModeState shown;

            @Override
            public void act(float delta) {
                PlayModeState state = playModeController.getState();
                if (state != shown) {
                    shown = state;
                    clearChildren();
                    if (state == PlayModeState.STOPPED) {
                        add(playButton).size(STUDIO_PLAY_BUTTON_SIZE);
                    } else {
                        pauseButton.setText(state == PlayModeState.PAUSED ? "Resume" : "Pause");
                        add(pauseButton).height(BAR_BUTTON_HEIGHT).padRight(4f);
                        add(stopButton).size(STUDIO_PLAY_BUTTON_SIZE);
                    }
                    invalidateHierarchy();
                }
                super.act(delta);
            }
        };
        box.add(holder);
        return box;
    }

    /** Focused 7-icon contextual tool rail for the urGameForge studio shell (TD-112, V01/V02). */
    private void buildStudioRail(Table rail) {
        studioRailButton(rail, "select", actionTip(DefaultEditorActions.TOOL_SELECT),
            () -> !levelSession.isActive() && editorState.getToolMode() == ToolMode.SELECT,
            () -> activateStudioTransformTool(DefaultEditorActions.TOOL_SELECT));
        studioRailButton(rail, "level", "Paint Terrain Material",
            () -> levelSession.isActive() && levelSession.getTool() == LevelSession.Tool.PAINT,
            () -> activateStudioTerrainTool(LevelSession.Tool.PAINT));
        studioRailButton(rail, "terrain", "Sculpt Terrain",
            () -> levelSession.isActive() && isStudioSculptTool(levelSession.getTool()),
            this::activateStudioSculptTool);
        studioRailButton(rail, "move", actionTip(DefaultEditorActions.TOOL_MOVE),
            () -> !levelSession.isActive() && editorState.getToolMode() == ToolMode.MOVE,
            () -> activateStudioTransformTool(DefaultEditorActions.TOOL_MOVE));
        studioRailButton(rail, "rotate", actionTip(DefaultEditorActions.TOOL_ROTATE),
            () -> !levelSession.isActive() && editorState.getToolMode() == ToolMode.ROTATE,
            () -> activateStudioTransformTool(DefaultEditorActions.TOOL_ROTATE));
        studioRailButton(rail, "scale", actionTip(DefaultEditorActions.TOOL_SCALE),
            () -> !levelSession.isActive() && editorState.getToolMode() == ToolMode.SCALE,
            () -> activateStudioTransformTool(DefaultEditorActions.TOOL_SCALE));
        studioRailButton(rail, "erase", "Erase Object / Delete Selection",
            () -> levelSession.isActive() && levelSession.getTool() == LevelSession.Tool.ERASE,
            this::activateStudioErase);
    }

    /** True for terrain sculpt tools mapped to the Studio left-rail Sculpt button (V02-003). */
    public static boolean isStudioSculptTool(LevelSession.Tool tool) {
        return tool == LevelSession.Tool.RAISE
            || tool == LevelSession.Tool.LOWER
            || tool == LevelSession.Tool.SMOOTH
            || tool == LevelSession.Tool.FLATTEN
            || tool == LevelSession.Tool.NOISE
            || tool == LevelSession.Tool.RAMP
            || tool == LevelSession.Tool.HOLE;
    }

    private void activateStudioTransformTool(String toolActionId) {
        if (levelSession.isActive()) {
            if (isStudioSculptTool(levelSession.getTool())) {
                lastStudioSculptTool = levelSession.getTool();
            }
            levelSession.setActive(false);
        }
        actionRegistry.execute(toolActionId);
        if (editorState.getSelectedEntity() != null && panelLayout != null) {
            panelLayout.revealDetails();
        }
    }

    private void activateStudioSculptTool() {
        LevelSession.Tool target = (levelSession.isActive() && isStudioSculptTool(levelSession.getTool()))
            ? levelSession.getTool()
            : lastStudioSculptTool;
        activateStudioTerrainTool(target);
    }

    /** Compact view-control button in the STUDIO top tab bar beside the camera selector (V02-001, V02-002). */
    private TextButton studioViewToggle(String label, String actionId, java.util.function.BooleanSupplier lit) {
        TextButton button = new TextButton(label, skin, lit != null ? "bar" : "flat") {
            @Override
            public void act(float delta) {
                if (lit != null) {
                    setProgrammaticChangeEvents(false);
                    setChecked(lit.getAsBoolean());
                    setProgrammaticChangeEvents(true);
                }
                super.act(delta);
            }
        };
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                actionRegistry.execute(actionId);
            }
        });
        button.addListener(new TextTooltip(actionTip(actionId), skin));
        return button;
    }

    private void studioRailButton(Table rail, String icon, String tip, java.util.function.BooleanSupplier lit, Runnable action) {
        ImageButton button = new ImageButton(skin, EditorSkinFactory.TOOL_STYLE_PREFIX + icon) {
            @Override
            public void act(float delta) {
                setProgrammaticChangeEvents(false);
                setChecked(lit != null && lit.getAsBoolean());
                super.act(delta);
            }
        };
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        button.addListener(new TextTooltip(tip, skin));
        rail.add(button).size(RAIL_BUTTON_SIZE).pad(2f).row();
    }

    private void activateStudioTerrainTool(LevelSession.Tool tool) {
        if (!levelSession.isActive()) {
            actionRegistry.execute(LevelActions.TOGGLE);
        }
        levelSession.setFocus(LevelSession.Focus.TERRAIN);
        levelSession.setTool(tool);
        panelLayout.revealDetails();
    }

    private void activateStudioErase() {
        if (levelSession.isActive()) {
            levelSession.setFocus(LevelSession.Focus.OBJECTS);
            levelSession.setTool(LevelSession.Tool.ERASE);
            panelLayout.revealDetails();
        } else if (editorState.getSelectedEntity() != null) {
            actionRegistry.execute(DefaultEditorActions.EDIT_DELETE);
        } else {
            actionRegistry.execute(LevelActions.TOGGLE);
            levelSession.setFocus(LevelSession.Focus.OBJECTS);
            levelSession.setTool(LevelSession.Tool.ERASE);
            panelLayout.revealDetails();
        }
    }

    /** Clears active viewport hover previews whenever the pointer enters chrome, drawers or inspector panels (V01). */
    private void isolateViewportHover(Actor uiSurface) {
        uiSurface.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1 && viewportInteraction != null) {
                    viewportInteraction.hoverEnded();
                }
            }
        });
    }

    /** A tool rail button (UI M3b): the action's icon, its name and shortcut as a tool tip, lit while {@code lit} says so. */
    private void railButton(Table rail, String actionId, String icon, java.util.function.BooleanSupplier lit) {
        com.badlogic.gdx.scenes.scene2d.ui.ImageButton button = new com.badlogic.gdx.scenes.scene2d.ui.ImageButton(skin,
            EditorSkinFactory.TOOL_STYLE_PREFIX + icon) {
            @Override
            public void act(float delta) {
                setProgrammaticChangeEvents(false);
                setChecked(lit != null && lit.getAsBoolean());
                super.act(delta);
            }
        };
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                actionRegistry.execute(actionId);
            }
        });
        button.addListener(new com.badlogic.gdx.scenes.scene2d.ui.TextTooltip(actionTip(actionId), skin));
        rail.add(button).size(RAIL_BUTTON_SIZE).pad(2f).row();
    }

    /** A header icon button (UI M3b): the action's icon with its name and shortcut as a tool tip; greyed while it cannot run. */
    private com.badlogic.gdx.scenes.scene2d.ui.ImageButton headerIcon(String actionId, String icon) {
        com.badlogic.gdx.scenes.scene2d.ui.ImageButton button = new com.badlogic.gdx.scenes.scene2d.ui.ImageButton(skin,
            EditorSkinFactory.TOOL_STYLE_PREFIX + icon) {
            @Override
            public void act(float delta) {
                boolean enabled = actionRegistry.find(actionId).map(io.github.ldev22live.gdxunity.editor.core.action.EditorAction::isEnabled)
                    .orElse(false);
                setDisabled(!enabled);
                setColor(enabled ? Color.WHITE : skin.getColor("disabled"));
                super.act(delta);
            }
        };
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                actionRegistry.execute(actionId);
            }
        });
        button.addListener(new com.badlogic.gdx.scenes.scene2d.ui.TextTooltip(actionTip(actionId), skin));
        return button;
    }

    /** "Label (shortcut)" of an action, for a tool tip. */
    private String actionTip(String actionId) {
        return actionRegistry.find(actionId).map(action -> action.getLabel()
            + (action.getShortcutText().isEmpty() ? "" : "  (" + action.getShortcutText() + ")")).orElse(actionId);
    }

    /**
     * The view drop-down at the right of the tab row (UI M3b): the views of the map's first pane, Isometric first. It follows the
     * pane's header and is shown while the World is in 3D view.
     */
    private com.badlogic.gdx.scenes.scene2d.ui.SelectBox<String> viewSelector() {
        List<ViewKind> kinds = List.of(ViewKind.ISOMETRIC, ViewKind.PERSPECTIVE, ViewKind.Y_AXIS, ViewKind.X_AXIS, ViewKind.Z_AXIS);
        com.badlogic.gdx.scenes.scene2d.ui.SelectBox<String> select = new com.badlogic.gdx.scenes.scene2d.ui.SelectBox<>(skin) {
            @Override
            public void act(float delta) {
                setVisible(multiViewport != null && editorState.getViewportMode() == ViewportMode.VIEW_3D);
                if (multiViewport != null) {
                    String shown = multiViewport.getPrimaryKind().getDisplayName();
                    if (!shown.equals(getSelected())) {
                        getSelection().setProgrammaticChangeEvents(false);
                        setSelected(shown);
                        getSelection().setProgrammaticChangeEvents(true);
                    }
                }
                super.act(delta);
            }
        };
        select.setItems(kinds.stream().map(ViewKind::getDisplayName).toArray(String[]::new));
        select.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                for (ViewKind kind : kinds) {
                    if (kind.getDisplayName().equals(select.getSelected()) && multiViewport != null) {
                        multiViewport.setPrimaryKind(kind);
                    }
                }
            }
        });
        return select;
    }

    /** Whether a docked drawer or centre workspace tab is open, for its tab or status-bar link. */
    private java.util.function.BooleanSupplier drawerOpenState(EditorDrawers.Drawer drawer) {
        return switch (drawer.actionId()) {
            case PanelLayout.TOGGLE_OUTLINER -> panelLayout::isOutlinerShown;
            case PanelLayout.TOGGLE_BOTTOM_PANEL -> panelLayout::isAssetLibraryShown;
            case PanelLayout.TOGGLE_CONSOLE -> panelLayout::isConsoleShown;
            case EditorDrawers.TOGGLE_SCRIPTS -> () -> selectedCenterTab == CENTER_TAB_GRAPH;
            case EditorDrawers.TOGGLE_ASSISTANT -> () -> isAssistantVisible;
            case PanelLayout.CYCLE_DETAILS -> () -> panelLayout.getDetailsMode() != PanelLayout.DetailsMode.HIDDEN;
            default -> throw new IllegalStateException("No open state for the drawer " + drawer.label());
        };
    }

    /**
     * A docked drawer's button in the status bar (TD-112, UI M3): it runs the drawer's action and is lit while the drawer is open.
     * In the studio layout the Console drawer uses its status-bar label ("Console"), sharing the exact same PanelLayout toggle as the
     * top "Scripts" tab. Details steps through its modes ("Properties: auto", "Properties: on", "Properties: off").
     */
    private ActionTextButton drawerButton(EditorDrawers.Drawer drawer, boolean studio) {
        String actionId = drawer.actionId();
        String label = studio ? drawer.statusBarLabel() : drawer.label();
        if (PanelLayout.CYCLE_DETAILS.equals(actionId)) {
            return new ActionTextButton(skin, actionRegistry, actionId, label,
                () -> panelLayout.isDetailsShown(editorState.getSelectedEntity() != null)) {
                @Override
                public void act(float delta) {
                    super.act(delta);
                    String text = label + ": " + switch (panelLayout.getDetailsMode()) {
                        case WITH_SELECTION -> "auto";
                        case ALWAYS -> "on";
                        case HIDDEN -> "off";
                    };
                    if (!text.contentEquals(getText())) {
                        setText(text);
                    }
                }
            };
        }
        return new ActionTextButton(skin, actionRegistry, actionId, label, drawerOpenState(drawer));
    }

    /**
     * Records frames while the Profiler tab is on screen (its tab selected and the bottom dock open), and counts draw calls while it records, is not paused and counting is on
     * (M9.6). Runs between frames: the counter source cannot change during one.
     */
    private void updateProfiler() {
        boolean record = selectedConsoleTab == CONSOLE_TAB_PROFILER && panelLayout.isConsoleShown();
        if (record != frameProfiler.isRecording()) {
            frameProfiler.setRecording(record);
        }
        boolean count = record && profilerPanel != null && profilerPanel.isCountingDrawCalls();
        if (count != (frameProfiler.getCounterSource() != null)) {
            if (glCounters == null) {
                glCounters = new GlCounters(Gdx.graphics);
            }
            frameProfiler.setCounterSource(count ? glCounters : null);
        }
        if (glCounters != null) {
            glCounters.setEnabled(count && !frameProfiler.isPaused());
        }
    }

    /** A library clip's name button: previews it on the humanoid in the scene (the selection if it is one). */
    private void previewLibraryClip(AssetReference asset) {
        Entity humanoid = ClipLibrary.findHumanoid(editorState.getActiveScene(), editorState.getSelectedEntity());
        Entity target = humanoid != null ? humanoid : animatorEntityFor(asset);
        if (target == null) {
            timelineSession.open(asset, null);
            editorState.setStatusMessage("No humanoid in this scene to preview " + asset.getFileName()
                + " on. Open samples/humanoid-animations-3d.json, or give an entity a Hips child", true);
            return;
        }
        openClip(asset, target);
    }

    /** A library clip's Use button: the selected entity plays the clip (an Animator is added when it has none). */
    private void useLibraryClip(AssetReference asset) {
        Entity selected = editorState.getSelectedEntity();
        if (selected == null) {
            editorState.setStatusMessage("Select an entity in the Outliner to play " + asset.getFileName(), true);
            return;
        }
        if (ClipLibrary.assign(editorState, selected, asset)) {
            editorState.setStatusMessage(selected.getName() + " now plays " + asset.getFileName(), false);
            openClip(asset, selected);
        }
    }

    /**
     * Opens a graph, clip, sprite or song in the editor that belongs to it, as a double-click in the Content Browser and File > Open do.
     *
     * @return false when the asset's type has no editor to open it in
     */
    private boolean openAssetInItsEditor(AssetReference asset) {
        switch (AssetType.fromPath(asset.getPath())) {
            case GRAPH -> openGraph(asset);
            case ANIMATION -> openClip(asset, animatorEntityFor(asset));
            case SPRITE -> openSprite(asset);
            case SONG -> openSong(asset);
            default -> {
                // No editor of its own: say how this kind of file is used instead of doing nothing (roadmap M1.5)
                editorState.setStatusMessage(asset.getFileName() + ": "
                    + io.github.ldev22live.gdxunity.editor.core.asset.AssetOpening.guidance(AssetType.fromPath(asset.getPath())), false);
                return false;
            }
        }
        return true;
    }

    /** An asset was imported: list it in the Content Browser, show its folder and select it. */
    private void onAssetImported(String path) {
        assetCatalog.scan();
        AssetReference asset = new AssetReference(path);
        if (assetBrowserPanel != null) {
            assetBrowserPanel.onAssetsChanged();
            String folder = path.contains("/") ? path.substring(0, path.lastIndexOf('/')) : "";
            assetBrowserPanel.showFolder(folder);
        }
        editorState.setSelectedAsset(asset);
    }

    /**
     * File > Open of a song, graph, clip or sprite. The editors name only what the project holds, so a file outside the project's
     * assets folder is refused with the reason instead of being opened by an absolute path.
     *
     * @return null when the editor was started, otherwise why not
     */
    private String openAssetFromFile(File file, AssetType type) {
        java.util.Optional<String> relative = io.github.ldev22live.gdxunity.editor.core.file.ProjectPaths.relativeAssetPath(
            project.getRoot(), file);
        if (relative.isEmpty()) {
            return file.getName() + " is outside this project's assets folder (" + project.getRoot() + "), so the editor cannot open it. "
                + "Copy it into the project first.";
        }
        if (!file.isFile()) {
            return file.getName() + " does not exist.";
        }
        return openAssetInItsEditor(new AssetReference(relative.get())) ? null
            : "No editor opens " + type.name().toLowerCase(java.util.Locale.ROOT) + " files.";
    }

    /** Opens a clip in the Timeline to animate {@code entity} (the entity with the Animator) and shows the tab. */
    private void openClip(AssetReference asset, Entity entity) {
        if (timelineSession.open(asset, entity != null ? entity.getId() : null) && centerTabs != null) {
            showCenterTab(CENTER_TAB_ANIMATIONS);
            if (entity == null) {
                editorState.setStatusMessage("No entity's Animator uses " + asset.getFileName()
                    + ": keys can be edited, but there is nothing to preview", true);
            }
        }
    }

    /** The selected entity if its Animator plays {@code asset}, otherwise the first entity whose Animator does. */
    private Entity animatorEntityFor(AssetReference asset) {
        Entity selected = editorState.getSelectedEntity();
        if (selected != null && selected.getComponent(AnimatorComponent.class) != null
            && asset.getPath().equals(new AssetReference(selected.getComponent(AnimatorComponent.class).getClipPath()).getPath())) {
            return selected;
        }
        for (Entity entity : editorState.getActiveScene().getAllEntities()) {
            AnimatorComponent animator = entity.getComponent(AnimatorComponent.class);
            if (animator != null && asset.getPath().equals(new AssetReference(animator.getClipPath()).getPath())) {
                return entity;
            }
        }
        return null;
    }

    /**
     * Factory for Add Component → Animator: uses the clip selected in the Content Browser, otherwise creates a clip
     * named after the entity. The clip opens in the Timeline once the component is added.
     */
    private AnimatorComponent createAnimator(EditorState state) {
        Entity entity = state.getSelectedEntity();
        AssetReference selected = state.getSelectedAsset();
        AssetReference clip;
        if (selected != null && AssetType.fromPath(selected.getPath()) == AssetType.ANIMATION) {
            clip = selected;
        } else {
            try {
                clip = timelineSession.getAssets().create(entity != null ? entity.getName() : "Clip");
                assetCatalog.scan();
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot create animation clip: " + e.getMessage(), e);
            }
        }
        // Open after the add command has run, so the Timeline previews the entity that now has the Animator
        AssetReference toOpen = clip;
        Gdx.app.postRunnable(() -> openClip(toOpen, entity));
        return new AnimatorComponent(clip.getPath());
    }

    /** Opens a sprite asset in the Sprites tab and switches to it. */
    private void openSprite(AssetReference asset) {
        if (spritePanel != null && spritePanel.open(new File(project.getRoot(), asset.getPath())) && centerTabs != null) {
            centerTabs.select(CENTER_TAB_SPRITES);
        }
    }

    /** Opens a {@code .song} asset in the Music tab and switches to it; a failure is shown in the status bar. */
    private void openSong(AssetReference asset) {
        if (!musicSession.open(asset.getPath())) {
            editorState.setStatusMessage(musicSession.getLastError(), true);
            return;
        }
        editorState.setStatusMessage("Opened " + asset.getPath(), false);
        if (centerTabs != null) {
            centerTabs.select(CENTER_TAB_MUSIC);
        }
    }

    /** Opens a graph asset in the Visual Scripting tab and switches to it. */
    private void openGraph(AssetReference asset) {
        if (graphEditorPanel != null && graphEditorPanel.open(asset) && centerTabs != null) {
            centerTabs.select(CENTER_TAB_GRAPH);
        }
    }

    /**
     * Factory for Add Component → Graph Script: uses the graph selected in the Content Browser, otherwise creates
     * a new graph named after the entity and opens it.
     */
    private GraphScriptComponent createGraphScript(EditorState state) {
        AssetReference selected = state.getSelectedAsset();
        if (selected != null && AssetType.fromPath(selected.getPath()) == AssetType.GRAPH) {
            return new GraphScriptComponent(selected.getPath());
        }
        String name = state.getSelectedEntity() != null ? state.getSelectedEntity().getName() : "Graph";
        try {
            AssetReference created = graphAssets.create(name);
            assetCatalog.scan();
            openGraph(created);
            return new GraphScriptComponent(created.getPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create graph: " + e.getMessage(), e);
        }
    }

    /** Id of the File menu action that exports the project as a standalone game (Phase 18-C, TD-046). */
    private static final String ACTION_EXPORT_GAME = "file.export-game";
    /** Project > Convert to 2D Platformer... (TD-119). */
    static final String ACTION_CONVERT_PLATFORMER_2D = "file.convert-platformer-2d";
    /** Project > Open Original Scene (TD-119), on a scene a conversion made. */
    static final String ACTION_OPEN_ORIGINAL_SCENE = "file.open-original-scene";

    /** The conversion service, made on first use (its sprite baker needs the GL context). */
    private GenreConversionService genreConversion() {
        if (genreConversion == null) {
            spriteBaker = new GlModelSpriteBaker(AssetSource.directory(project.getRoot()));
            genreConversion = new GenreConversionService(editorState, sceneFiles, project.getRoot(), terrainSession.getLibrary(),
                spriteBaker);
        }
        return genreConversion;
    }

    /** What the Game Genre drop-downs do with a choice (TD-120); made on first use, with the conversion service. */
    private GenreSwitch genreSwitch() {
        if (genreSwitch == null) {
            genreSwitch = new GenreSwitch(editorState, playModeController.getProfileStep().getProfiles().getGenres(), genreConversion());
        }
        return genreSwitch;
    }

    /**
     * Testing aid {@link #CONVERT_VARIABLE}: once the UI is up, runs its comma-separated steps in order: {@code platformer:2d}
     * converts the open scene (TD-119), {@code original} opens the original of a converted scene, {@code genre:<id>} (or
     * {@code genre:none}) chooses a genre as the Game Genre drop-down does (TD-120), and {@code play} starts Play. It stops at the
     * first step that fails, with the reason in the log.
     */
    private void applyConvertAid() {
        if (convertAid == null || convertAid.isBlank() || uiStage == null || ++convertAidFrames < CONVERT_AID_FRAME) {
            return;
        }
        List<String> steps = List.of(convertAid.trim().split("\\s*,\\s*"));
        convertAid = null;
        for (String step : steps) {
            boolean done;
            if ("platformer:2d".equals(step)) {
                done = genreConversion().convertToPlatformer2D().isPresent();
            } else if ("original".equals(step)) {
                done = genreConversion().openOriginal();
            } else if (step.startsWith(CONVERT_AID_GENRE)) {
                String genreId = step.substring(CONVERT_AID_GENRE.length());
                done = genreSwitch().choose("none".equals(genreId) ? null : genreId);
            } else if ("play".equals(step)) {
                done = playModeController.play();
            } else {
                editorLog.error(LOG_SOURCE, CONVERT_VARIABLE + ": unknown step " + step
                    + " (platformer:2d, original, genre:<id>, play)");
                return;
            }
            if (!done) {
                editorLog.error(LOG_SOURCE, CONVERT_VARIABLE + " " + step + ": " + editorState.getStatusMessage());
                return;
            }
            editorLog.info(LOG_SOURCE, CONVERT_VARIABLE + " " + step + ": " + editorState.getStatusMessage());
        }
    }
    /** Menu group of Export Game in the File menu: with Save, before Exit. */
    private static final int EXPORT_GAME_MENU_GROUP = 1;

    /**
     * File &gt; Export Game: asks for a new folder, compiles the scripts and writes the game, starting with the scene that
     * is open (it must be saved). Works from the packaged editor only; the status line says why when it cannot.
     */
    private void exportGame() {
        File scene = sceneFiles.getCurrentFile();
        if (scene == null || sceneFiles.isDirty()) {
            editorState.setStatusMessage("Save the scene first: the game starts with the saved scene", true);
            return;
        }
        File template = GameExporter.locateTemplate();
        if (template == null) {
            editorState.setStatusMessage("Export Game works from the packaged editor (urGameForgeEditor.exe); this is a development run", true);
            return;
        }
        String startScene = project.getRoot().toPath().relativize(scene.toPath().toAbsolutePath()).toString();
        File suggested = new File(project.getRoot().getParentFile(), GameExporter.safeName(project.getRoot().getName()) + " Game");
        Optional<File> chosen = editorDialogs.chooseSaveFile("Export Game: name the new game folder", suggested, "Game folder", "*");
        if (chosen.isEmpty()) {
            return;
        }
        try {
            GameExporter.Result result = GameExportCommand.run(project, startScene, template, chosen.get());
            editorState.setStatusMessage("Exported the game to " + result.folder() + ": start " + result.executable().getName(), false);
        } catch (IOException | RuntimeException e) {
            editorState.setStatusMessage("Cannot export the game: " + e.getMessage(), true);
        }
    }

    private void registerDesktopActions() {
        // TD-119: a native 2D Platformer made from the open 3D scene, as a new scene; and back to the scene it came from
        actionRegistry.register(EditorAction.builder(ACTION_CONVERT_PLATFORMER_2D, "Convert to 2D Platformer...",
                () -> genreConversion().convertToPlatformer2D())
            .menu(DefaultEditorActions.MENU_FILE, EXPORT_GAME_MENU_GROUP)
            .enabledWhen(() -> genreConversion().canConvert())
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_OPEN_ORIGINAL_SCENE, "Open Original Scene",
                () -> genreConversion().openOriginal())
            .menu(DefaultEditorActions.MENU_FILE, EXPORT_GAME_MENU_GROUP)
            .enabledWhen(() -> genreConversion().canOpenOriginal())
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_EXPORT_GAME, "Export Game...", this::exportGame)
            .menu(DefaultEditorActions.MENU_FILE, EXPORT_GAME_MENU_GROUP)
            .enabledWhen(() -> !editorState.isPlayModeActive())
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_FOCUS_SELECTION, "Focus Selection", this::focusSelection)
            .menu(DefaultEditorActions.MENU_TOOLS, 1)
            .shortcut(Input.Keys.F, 0)
            .enabledWhen(() -> editorState.getSelectedEntity() != null)
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_NEW_SCENE_SCREEN, "New Scene...", this::showGameModeScreen)
            .menu(DefaultEditorActions.MENU_FILE, 0)
            .enabledWhen(() -> !editorState.isPlayModeActive())
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_NEW_GAME, "New Game...", this::showTemplateGallery)
            .menu(DefaultEditorActions.MENU_FILE, 0)
            .enabledWhen(() -> !editorState.isPlayModeActive())
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_RENAME, "Rename", this::showRenamePopup)
            .menu(DefaultEditorActions.MENU_EDIT, 1)
            .shortcut(Input.Keys.F2, 0)
            .enabledWhen(() -> !editorState.isPlayModeActive() && editorState.getSelectedEntity() != null)
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_RESET_VIEW, "Reset View", this::resetView)
            .menu(DefaultEditorActions.MENU_TOOLS, 1)
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_FIT_WORLD, "Fit World", this::fitWorld)
            .menu(DefaultEditorActions.MENU_TOOLS, 1)
            .shortcut(Input.Keys.HOME, 0)
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_TOGGLE_GRID, "Grid", this::toggleGrid)
            .menu(DefaultEditorActions.MENU_WINDOW, 0)
            .shortcut(Input.Keys.G, 0)
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_TOGGLE_SNAP, "Snap", this::toggleSnap)
            .menu(DefaultEditorActions.MENU_WINDOW, 0)
            .shortcut(Input.Keys.X, 0)
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_TOGGLE_PHYSICS_DEBUG, "Physics Debug", this::togglePhysicsDebug)
            .menu(DefaultEditorActions.MENU_WINDOW, 0)
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_TOGGLE_SCRIPTS, "Visual Scripting", this::toggleScriptsWorkspace)
            .menu(DefaultEditorActions.MENU_WINDOW, 1)
            .enabledWhen(() -> !editorState.isPlayModeActive())
            .build());
        actionRegistry.register(EditorAction.builder(ACTION_TOGGLE_ASSISTANT, "AI Assistant", this::toggleAssistantPanel)
            .menu(DefaultEditorActions.MENU_WINDOW, 1)
            .build());
        // Rebuilding the UI from inside a menu click would remove the actor handling the event; defer it
        actionRegistry.register(EditorAction.builder(ACTION_TOGGLE_THEME, "Toggle Dark/Light Theme",
                () -> Gdx.app.postRunnable(this::toggleTheme))
            .menu(DefaultEditorActions.MENU_WINDOW, 2)
            .build());
        // TD-112 / TD-107: the TD-107 World layout stays one click away until V09 sign-off; deferred like theme (the UI is rebuilt)
        actionRegistry.register(EditorAction.builder(HeaderMenus.LAYOUT_TOGGLE_CLASSIC, "Switch Studio / World Layout",
                () -> Gdx.app.postRunnable(this::toggleLayoutStyle))
            .menu(DefaultEditorActions.MENU_WINDOW, 3)
            .build());
        // V10-003-R: asks first, then resets only the active layout; deferred like the switch because the UI is rebuilt
        actionRegistry.register(EditorAction.builder(HeaderMenus.LAYOUT_RESET, "Reset Workspace Layout...",
                () -> Gdx.app.postRunnable(() -> resetWorkspaceLayout(editorDialogs)))
            .menu(DefaultEditorActions.MENU_WINDOW, 3)
            .build());
        actionRegistry.register(EditorAction.builder(HeaderMenus.SCRIPTS_COMPILE, "Compile Scripts", this::compileScriptsNow)
            .menu(DefaultEditorActions.MENU_TOOLS, 2)
            .build());
    }

    private void toggleTheme() {
        io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeMode next =
            (themeManager.getCurrentMode() == io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeMode.DARK)
                ? io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeMode.LIGHT
                : io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeMode.DARK;
        switchTheme(next);
    }

    /** The mode screen: three cards, one per game mode, each starting a new scene in that mode (TD-067). */
    private void showGameModeScreen() {
        if (uiStage == null) {
            return;
        }
        if (gameModeScreen == null) {
            gameModeScreen = new GameModeScreen(skin);
        }
        gameModeScreen.show(uiStage, editorState.getGameMode(), sceneFiles::newScene);
    }

    /**
     * Project > New Game... (roadmap M1.4): the template gallery. A catalog that cannot be read is reported, never shown half-filled.
     */
    private void showTemplateGallery() {
        showTemplateGallery(null);
    }

    /** The gallery with the template of this title selected (null: the first); an unknown title is reported. */
    private void showTemplateGallery(String selectTitle) {
        if (uiStage == null) {
            return;
        }
        if (templateGallery == null) {
            templateGallery = new TemplateGalleryScreen(skin, project.getRoot());
        }
        try {
            templateGallery.show(uiStage, new TemplateGalleryScreen.Actions() {
                @Override
                public void playSample(String scene) {
                    // Open Sample: the shipped file is read-only, so this works on an untitled copy
                    if (sceneFiles.confirmDiscardChanges()) {
                        sceneFiles.openFile(new File(project.getRoot(), scene));
                    }
                }

                @Override
                public TemplateProject.Result create(
                    TemplateGallery.Choice choice, String name) throws IOException {
                    TemplateProject.Result result =
                        TemplateGallery.create(choice, project.getRoot(), projectsDir,
                            name, editorState.getSerializer());
                    editorLog.info(LOG_SOURCE, "New Game: made the project " + result.folder() + " from " + choice.title());
                    return result;
                }

                @Override
                public void openProject(TemplateProject.Result made) {
                    openProjectByRestarting(made.folder(), made.startScene());
                }

                @Override
                public TemplateRatings.Rating rating(TemplateGallery.Choice choice) throws IOException {
                    // Read from the matrix each time, with this editor's own serializers and Details editors (roadmap M1.7)
                    return new TemplateRatings(project.getRoot(), new EditabilityAudit(project.getRoot(),
                        editorState.getSerializer().getRegistry(), detailEditors)).rate(choice);
                }
            }, selectTitle);
        } catch (IOException | IllegalArgumentException e) {
            String message = "Cannot show the template gallery: " + e.getMessage();
            editorLog.error(LOG_SOURCE, message);
            editorState.setStatusMessage(message, true);
        }
    }

    /**
     * Hands over to a new project (TD-086): the usual unsaved-changes questions first, then a second editor is started on it and
     * this one closes. If the second editor cannot be started, this one stays open and says why.
     */
    private void openProjectByRestarting(File folder, String startScene) {
        if (!confirmClose()) {
            return;
        }
        try {
            EditorRelaunch.start(folder, startScene);
        } catch (IOException e) {
            String message = "Could not start the editor on " + folder + ": " + e.getMessage()
                + ". Start it with --project \"" + folder.getAbsolutePath() + "\".";
            editorLog.error(LOG_SOURCE, message);
            editorState.setStatusMessage(message, true);
            return;
        }
        editorLog.info(LOG_SOURCE, "Opening " + folder + " in a new editor; this one closes");
        Gdx.app.exit();
    }

    /**
     * urGameForge's version for the Asset Library's User-Agent (TD-095): the packaged launcher's {@code jpackage.app-version}, or
     * {@value #DEVELOPMENT_VERSION} in a development run.
     */
    static String urGameForgeVersion() {
        return System.getProperty("jpackage.app-version", DEVELOPMENT_VERSION);
    }

    /** The version a development run (not the packaged editor) reports. */
    private static final String DEVELOPMENT_VERSION = "1.0.0-dev";

    /** Small popup with the selected entity's name; Enter or OK renames it as one undoable command. */
    private void showRenamePopup() {
        Entity selected = editorState.getSelectedEntity();
        if (selected == null || uiStage == null) {
            return;
        }
        if (renamePopup == null) {
            renamePopup = new ContextMenu(skin);
        }
        TextField nameField = new TextField(selected.getName(), skin);
        TextButton okButton = new TextButton("Rename", skin, "primary");
        Runnable apply = () -> {
            String newName = nameField.getText().trim();
            renamePopup.close();
            if (!newName.isEmpty() && !newName.equals(selected.getName())) {
                editorState.executeCommand(new RenameEntityCommand(editorState, selected.getId(), selected.getName(), newName));
            }
        };
        nameField.setTextFieldListener((field, c) -> {
            if (c == '\r' || c == '\n') {
                apply.run();
            }
        });
        okButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                apply.run();
            }
        });
        Table content = new Table(skin);
        content.add(new Label("Rename " + selected.getName(), skin, "section")).left().padBottom(4).row();
        content.add(nameField).width(RENAME_FIELD_WIDTH).height(24).padBottom(4).row();
        content.add(okButton).right().height(24);
        renamePopup.showContent(uiStage, uiStage.getWidth() / 2f - RENAME_FIELD_WIDTH / 2f, uiStage.getHeight() * 0.6f, content);
        uiStage.setKeyboardFocus(nameField);
        nameField.selectAll();
    }

    /**
     * Called when the window close button is pressed. Offers to save unsaved changes.
     *
     * @return true to let the window close
     */
    public boolean confirmClose() {
        return confirmDiscardMeshEdits(meshDrafts, editorDialogs, editorState)
            && saveSculptsBeforeClose() && saveMusicBeforeClose() && (sceneFiles == null || sceneFiles.confirmDiscardChanges());
    }

    /**
     * Asks before closing loses the Customize mesh edits that are kept but not saved (A09-D2): they live only in this editor
     * session. With none, or when the user agrees, the close goes on; otherwise (or when no dialog can be shown) the editor stays
     * open and the status bar says where to save them.
     *
     * @return true to let the window close
     */
    static boolean confirmDiscardMeshEdits(MeshDraftKeeper drafts, EditorDialogService dialogs, EditorState state) {
        List<String> unsaved = drafts.unsavedParts();
        if (unsaved.isEmpty()) {
            return true;
        }
        String parts = String.join(", ", unsaved);
        boolean discard = dialogs != null && dialogs.confirm("Unsaved Mesh Edits",
            "The mesh edits of " + parts + " are not saved and will be lost if the editor closes. Close anyway?\n\n"
                + "Cancel keeps the editor open: Save them in Customize > Edit 3D Model.");
        if (!discard) {
            state.setStatusMessage("Not closed: the mesh edits of " + parts
                + " are not saved. Save or Discard them in Customize > Edit 3D Model.", true);
        }
        return discard;
    }

    /**
     * Writes sculpts with unsaved strokes before the editor closes, so hours of sculpting are not lost the way an
     * unsaved scene can be re-opened. A sculpt that cannot be written stops the close, with the reason in the status
     * bar.
     */
    private boolean saveSculptsBeforeClose() {
        try {
            int saved = sculptSession.saveAllModified();
            if (saved > 0) {
                editorState.setStatusMessage("Saved " + saved + " sculpt" + (saved == 1 ? "" : "s"), false);
            }
            return true;
        } catch (IOException e) {
            editorState.setStatusMessage("Cannot close: a sculpt could not be saved. " + e.getMessage(), true);
            return false;
        }
    }

    /** Saves the open song before the editor closes; a song that cannot be written stops the close. */
    private boolean saveMusicBeforeClose() {
        if (musicSession.saveIfDirty()) {
            return true;
        }
        editorState.setStatusMessage("Cannot close: " + musicSession.getLastError(), true);
        return false;
    }

    public SceneFileController getSceneFiles() {
        return sceneFiles;
    }

    public EditorLog getEditorLog() {
        return editorLog;
    }

    private void resetView() {
        sceneCamera.setPosition(DEFAULT_VIEW_CENTER_X, DEFAULT_VIEW_CENTER_Y, 0f);
        sceneCamera.setZoom(1.0f);
        sceneCamera.update();
        reset3DView();
        if (multiViewport != null) {
            multiViewport.resetAll();
        }
        editorState.setStatusMessage("Camera view reset", false);
    }

    /** Frames the selected entity: the 3D camera backs off along its view direction, the 2D view zooms to fit. */
    private void focusSelection() {
        focusSelection(true);
    }

    private void focusSelection(boolean frameOtherPanes) {
        Entity selected = editorState.getSelectedEntity();
        if (selected == null) {
            return;
        }
        Vector3 center = ViewportFocus.focusCenter(selected);
        float radius = ViewportFocus.boundingRadius(selected);
        if (editorState.getViewportMode() == ViewportMode.VIEW_3D) {
            float distance = ViewportFocus.perspectiveDistance(radius, sceneCamera3D.getFieldOfView());
            Vector3 direction = sceneCamera3D.getDirection().nor();
            sceneCamera3D.setPosition(new Vector3(center).mulAdd(direction, -distance));
            sceneCamera3D.update();
            cameraController3D.setTarget(center);
            if (frameOtherPanes && multiViewport != null) {
                multiViewport.frameAll(center, radius);
            }
        } else {
            sceneCamera.setPosition(center.x, center.y, sceneCamera.getPosition().z);
            if (sceneViewport != null && sceneViewport.getWidth() > 0f && sceneViewport.getHeight() > 0f) {
                sceneCamera.setZoom(ViewportFocus.orthographicZoom(2f * radius, 2f * radius,
                    sceneViewport.getWidth(), sceneViewport.getHeight()));
            }
            sceneCamera.update();
        }
        editorState.setStatusMessage("Focused on " + selected.getName(), false);
    }

    /** Where Create menu entities appear: the orbit target in 3D, the center of the 2D view otherwise. */
    private Vector3 spawnPosition() {
        if (editorState.getViewportMode() == ViewportMode.VIEW_3D) {
            return cameraController3D.getTarget();
        }
        Vector3 center = sceneCamera.getPosition();
        return new Vector3(center.x, center.y, 0f);
    }

    /** Places the 3D camera in front of and above the view center, looking at it. */
    private ViewportLayout loadViewportLayout() {
        ViewportLayout.LoadResult result = ViewportLayout.loadOrMigrate(viewportLayoutFile.toPath());
        if (result.statusMessage() != null) {
            editorState.setStatusMessage(result.statusMessage(), result.warning());
        }
        return result.layout();
    }

    private void saveViewportLayout() {
        try {
            File parent = viewportLayoutFile.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("Could not create " + parent);
            }
            Files.writeString(viewportLayoutFile.toPath(), viewportLayout.toJson());
        } catch (IOException e) {
            editorState.setStatusMessage("Could not save the viewport layout: " + e.getMessage(), true);
        }
    }

    private void reset3DView() {
        sceneCamera3D.setPosition(DEFAULT_VIEW_CENTER_X, VIEW3D_CAMERA_HEIGHT, VIEW3D_CAMERA_DISTANCE);
        sceneCamera3D.setUp(Vector3.Y);
        sceneCamera3D.lookAt(DEFAULT_VIEW_CENTER_X, DEFAULT_VIEW_CENTER_Y, 0f);
        sceneCamera3D.update();
        cameraController3D.setTarget(DEFAULT_VIEW_CENTER_X, DEFAULT_VIEW_CENTER_Y, 0f);
    }

    /**
     * The right column's split amount, the share Details keeps. The assistant sits in a container without a minimum height:
     * SplitPane keeps the second widget at its own minimum, which left Details about 150 px high while it was minimized (TD-055).
     */
    private float detailsSplitAmount() {
        return isAssistantVisible ? DETAILS_SPLIT_WITH_ASSISTANT : 1f;
    }

    /**
     * The user's recent files list, or one kept in memory for a smoke test. A list that cannot be read starts empty and the status line
     * says why; it is written again at the next open or save.
     */
    private RecentFiles loadRecentFiles(File store, boolean smokeTest) {
        if (smokeTest) {
            return RecentFiles.inMemory();
        }
        try {
            return RecentFiles.load(store);
        } catch (IOException e) {
            editorState.setStatusMessage("Could not read the recent files list " + store + ": " + e.getMessage(), true);
            return RecentFiles.emptyAt(store);
        }
    }

    /**
     * Whether the Properties panel shows the open map tool's settings: only while a map drawer is open and the map itself is on
     * screen. On another tab (Visual Scripting, say) the terrain brush's settings mean nothing, so the selection's components are
     * shown instead (E2E finding X1b).
     */
    static boolean showsMapToolSettings(boolean mapToolOpen, int centerTab) {
        return mapToolOpen && (centerTab == CENTER_TAB_WORLD || centerTab == CENTER_TAB_SCENE);
    }

    /**
     * Toggles the top Scripts tab between the Visual Scripting graph editor ({@code CENTER_TAB_GRAPH}) and the World map view.
     * When entering Visual Scripting with no graph open yet, automatically opens the selected {@code .graph} asset or the selected
     * entity's {@link GraphScriptComponent} if present.
     */
    public void toggleScriptsWorkspace() {
        if (editorState.isPlayModeActive()) {
            return;
        }
        if (selectedCenterTab == CENTER_TAB_GRAPH) {
            backToWorld();
            return;
        }
        openWorkspace(new Workspace.Destination(Workspace.LOGIC.getLabel(), Workspace.LOGIC, Workspace.TAB_VISUAL_SCRIPTING));
        if (graphEditorPanel != null && graphEditorPanel.getDocument() == null) {
            AssetReference selectedAsset = editorState.getSelectedAsset();
            if (selectedAsset != null && AssetType.fromPath(selectedAsset.getPath()) == AssetType.GRAPH) {
                graphEditorPanel.open(selectedAsset);
                return;
            }
            Entity selectedEntity = editorState.getSelectedEntity();
            if (selectedEntity != null) {
                GraphScriptComponent script = selectedEntity.getComponent(GraphScriptComponent.class);
                if (script != null && script.getGraphPath() != null && !script.getGraphPath().isBlank()) {
                    File graphFile = new File(project.getRoot(), script.getGraphPath());
                    if (graphFile.isFile()) {
                        graphEditorPanel.open(new AssetReference(script.getGraphPath()));
                    }
                }
            }
        }
    }

    public void toggleAssistantPanel() {
        isAssistantVisible = !isAssistantVisible;
        if (rightSplit != null) {
            rightSplit.setSplitAmount(detailsSplitAmount());
        }
        editorState.setStatusMessage(isAssistantVisible ? "AI Assistant panel opened" : "AI Assistant panel minimized", false);
    }

    /** Fits the entire active world into the current viewport (Isometric, Perspective, Axis, or 2D; V02-001). */
    public void fitWorld() {
        if (editorState.getViewportMode() == ViewportMode.VIEW_3D) {
            if (multiViewport != null) {
                multiViewport.frameWorld();
            } else {
                reset3DView();
            }
        } else {
            List<com.badlogic.gdx.math.collision.BoundingBox> boxes =
                io.github.ldev22live.gdxunity.editor.core.viewport.WorldBounds.boxes(
                    editorState.getActiveScene(), terrainSession.getLibrary()::get);
            if (boxes.isEmpty()) {
                sceneCamera.setPosition(DEFAULT_VIEW_CENTER_X, DEFAULT_VIEW_CENTER_Y, 0f);
                sceneCamera.setZoom(1.0f);
            } else {
                com.badlogic.gdx.math.collision.BoundingBox union = new com.badlogic.gdx.math.collision.BoundingBox(boxes.get(0));
                for (int i = 1; i < boxes.size(); i++) {
                    union.ext(boxes.get(i));
                }
                Vector3 center = union.getCenter(new Vector3());
                Vector3 dims = union.getDimensions(new Vector3());
                sceneCamera.setPosition(center.x, center.y, sceneCamera.getPosition().z);
                if (sceneViewport != null && sceneViewport.getWidth() > 0f && sceneViewport.getHeight() > 0f) {
                    sceneCamera.setZoom(ViewportFocus.orthographicZoom(
                        Math.max(dims.x, ViewportFocus.DEFAULT_FOCUS_RADIUS * 2f),
                        Math.max(dims.y, ViewportFocus.DEFAULT_FOCUS_RADIUS * 2f),
                        sceneViewport.getWidth(), sceneViewport.getHeight()));
                }
            }
            sceneCamera.update();
        }
        editorState.setStatusMessage("Fitted world to view", false);
    }

    public void toggleGrid() {
        boolean newState = editorState.toggleGridVisible();
        if (sceneEditorWorkspace != null && sceneEditorWorkspace.getGridRenderer() != null) {
            sceneEditorWorkspace.getGridRenderer().setEnabled(newState);
        }
        editorState.setStatusMessage("Scene View grid " + (newState ? "enabled" : "disabled"), false);
    }

    /** Toggles transform and placement snapping independently of viewport grid visibility (V02-002). */
    public void toggleSnap() {
        boolean newState = editorState.getSnapSettings().toggle();
        editorState.setStatusMessage("Transform & placement snapping " + (newState ? "enabled" : "disabled"), false);
    }

    public void togglePhysicsDebug() {
        if (physicsDebugRenderer != null) {
            physicsDebugRenderer.toggleDebugVisible();
            editorState.setStatusMessage("Physics debug overlay " + (physicsDebugRenderer.isDebugVisible() ? "enabled" : "disabled"), false);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;

        // The scene view sizes its own camera from its panel (SceneViewportWidget), so only the UI follows the window
        if (uiStage != null) {
            uiStage.getViewport().update(width, height, true);
        }
    }

    @Override
    public void render() {
        if (galleryOnFirstFrame && uiStage != null) {
            galleryOnFirstFrame = false;
            showTemplateGallery(galleryAidSelection);
        }
        if (editModelAidFrames >= 0 && uiStage != null && editModelAidFrames-- == 0) {
            if (!navigator().editModel(editorState.getSelectedEntity())) {
                editorLog.error(LOG_SOURCE, EDIT_MODEL_VARIABLE + ": " + editorState.getStatusMessage());
            }
        }
        applyPlayAsAid();
        applyConvertAid();
        if (playOnFirstFrame) {
            playOnFirstFrame = false;
            if (!playModeController.play()) {
                editorLog.error(LOG_SOURCE, "--play: the scene could not enter Play mode");
            }
        }
        if (drawerAid != null) {
            String names = drawerAid;
            drawerAid = null;
            applyDrawerAidForTesting(names);
            applyBrushPreviewAidForTesting(System.getenv("GDXUNITY_EDITOR_BRUSH_PREVIEW"));
            applyLightingAidForTesting(System.getenv("GDXUNITY_LIGHTING_PRESET"), System.getenv("GDXUNITY_TIME_OF_DAY"));
        }
        if (toolAid != null) {
            String spec = toolAid;
            toolAid = null;
            layoutPersistence.runTestingOverride(() -> applyToolAidForTesting(spec));
        }
        if (librarySearchAid != null && polyHavenPanel != null) {
            String words = librarySearchAid;
            librarySearchAid = null;
            // The Assets drawer itself: the bottom may already be open for the Console or Profiler alone
            layoutPersistence.runTestingOverride(() -> {
                if (!panelLayout.isAssetLibraryShown()) {
                    actionRegistry.execute(PanelLayout.TOGGLE_BOTTOM_PANEL);
                }
            });
            String lower = words.toLowerCase(java.util.Locale.ROOT);
            boolean ambient = lower.startsWith("ambientcg:");
            boolean textures = ambient || lower.startsWith("textures:");
            boolean use = words.endsWith("+");
            String withoutUse = use ? words.substring(0, words.length() - 1) : words;
            boolean download = withoutUse.endsWith("!");
            String query = withoutUse.substring(ambient ? "ambientcg:".length() : textures ? "textures:".length() : 0).replace("!", "")
                .trim();
            assetLibraryTabs.select(ambient ? ASSET_TAB_AMBIENT_CG : ASSET_TAB_POLY_HAVEN);
            (ambient ? ambientCgPanel : polyHavenPanel).searchForTesting(textures
                ? io.github.ldev22live.gdxunity.editor.core.asset.library.AssetType.TEXTURE
                : io.github.ldev22live.gdxunity.editor.core.asset.library.AssetType.MODEL, query, download, use);
        }
        Color background = themeManager.getCurrentPalette().getBackground();
        float delta = Gdx.graphics.getDeltaTime();
        updateProfiler();
        frameProfiler.beginFrame();
        if (editorState.getActiveScene() != null) {
            // The scene shown: the Play copy while playing
            frameProfiler.set(entitiesValue, editorState.getActiveScene().getEntityCount());
        }

        // 1. Advance Play Mode simulation if active (Play times itself in the Profiler)
        if (playModeController.isPlaying()) {
            playModeController.update(delta);
        }
        frameProfiler.begin(editorUpdateSection);
        viewportInteraction.update(delta);
        timelineSession.update(delta);
        assetWatcher.update(delta);

        // 2. Render the active workspace off-screen into the scene view panel
        workspaceManager.update(delta);
        frameProfiler.end(editorUpdateSection);
        // Editing in 3D shows the panes; 2D and Play show the single view
        boolean showPanes = multiViewport != null && editorState.getViewportMode() == ViewportMode.VIEW_3D
            && !editorState.isPlayModeActive();
        if (multiViewport != null) {
            multiViewport.setVisible(showPanes);
        }
        if (sceneViewport != null) {
            sceneViewport.setVisible(!showPanes);
        }
        boolean showGame = gameViewport != null && editorState.isPlayModeActive() && selectedCenterTab == CENTER_TAB_SCENE;
        if (sceneHintContainer != null) {
            sceneHintContainer.setVisible(!editorState.isPlayModeActive());
        }
        frameProfiler.begin(sceneViewSection);
        if (showGame) {
            gameViewport.renderScene(background, () -> workspaceManager.render(delta));
        } else if (showPanes) {
            multiViewport.renderPanes(background, delta);
        } else if (sceneViewport != null) {
            sceneViewport.renderScene(background, () -> workspaceManager.render(delta));
        }
        frameProfiler.end(sceneViewSection);

        // 3. Clear the window and draw the editor UI (which shows the scene view texture)
        frameProfiler.begin(editorUiSection);
        Gdx.gl.glClearColor(background.r, background.g, background.b, 1.0f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if (uiStage != null) {
            uiStage.act(delta);
            applyOpenMenuAid();
            uiStage.getViewport().apply();
            uiStage.draw();
        }
        frameProfiler.end(editorUiSection);
        frameProfiler.endFrame();
        if (launchOptions.isSmokeTest() && ++smokeTestFramesRendered == launchOptions.smokeTestFrames()) {
            finishSmokeTest();
        }
    }

    private static ArrayDeque<String> playAsAidEntries(String value) {
        ArrayDeque<String> entries = new ArrayDeque<>();
        if (value != null) {
            for (String entry : value.split(",")) {
                if (!entry.isBlank()) {
                    entries.add(entry.trim());
                }
            }
        }
        return entries;
    }

    /** Testing aid {@link #PLAY_AS_VARIABLE}: the first entry at once, each further one {@link #PLAY_AS_AID_INTERVAL} frames on. */
    private void applyPlayAsAid() {
        if (playAsAid.isEmpty() || uiStage == null || playAsAidFrames++ % PLAY_AS_AID_INTERVAL != 0) {
            return;
        }
        String entry = playAsAid.poll();
        PlayAs playAs;
        try {
            playAs = PlayAsChoices.parse(entry);
        } catch (IllegalArgumentException e) {
            editorLog.error(LOG_SOURCE, PLAY_AS_VARIABLE + ": " + e.getMessage());
            return;
        }
        if (playModeController.isStopped()) {
            editorState.setPlayAs(playAs);
        } else {
            PlayAsChoices.choose(editorState, playModeController, playAs);
        }
        editorLog.info(LOG_SOURCE, PLAY_AS_VARIABLE + " " + entry + ": " + editorState.getStatusMessage());
    }

    /** Testing aid {@link #OPEN_MENU_VARIABLE}: opens the named header menu once, after {@link #OPEN_MENU_AID_FRAME} frames. */
    private void applyOpenMenuAid() {
        if (pendingMenuAid == null || pendingMenuAid.isBlank() || ++menuAidFrames < OPEN_MENU_AID_FRAME) {
            return;
        }
        String menu = pendingMenuAid.trim();
        pendingMenuAid = null;
        boolean opened = (createMenuBar != null && createMenuBar.openMenu(menu))
            || (headerMenuBar != null && headerMenuBar.openMenu(menu));
        if (!opened) {
            editorLog.error(LOG_SOURCE, OPEN_MENU_VARIABLE + ": no header menu called " + menu);
        }
    }

    private void showCenterTab(int tab) {
        selectedCenterTab = tab;
        centerTabs.select(tab);
    }

    /**
     * The Customize gateway (roadmap Appendix E2, M1b.7, TD-084): the name of the workspace on screen, Back to World when it is not the
     * World, and the Customize dropdown. Switching only changes what is shown: nothing is closed, saved, discarded or deselected, and
     * the scene view's camera is not touched. The centre tabs stay as a second way in until the World layout replaces them.
     */
    private Table createCustomizeGateway() {
        Table bar = new Table(skin);
        // The workspace name is in the header's context indicator (M1b.2), so the gateway is just its two buttons
        List<Cell<?>> backCell = new ArrayList<>(1);
        TextButton back = new TextButton("Back to World", skin) {
            @Override
            public void act(float delta) {
                super.act(delta);
                boolean show = currentWorkspace() != Workspace.WORLD;
                if (show != isVisible()) {
                    // A hidden actor keeps its cell's space; collapse it, so what stands left of Customize (a Play fix) sits beside it
                    setVisible(show);
                    Cell<?> cell = backCell.get(0);
                    if (show) {
                        cell.minWidth(Value.minWidth).prefWidth(Value.prefWidth).maxWidth(Value.zero).padRight(BAR_BUTTON_GAP);
                    } else {
                        cell.width(0f).padRight(0f);
                    }
                    bar.invalidateHierarchy();
                }
            }
        };
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                backToWorld();
            }
        });
        TextButton customize = new TextButton("Customize", skin);
        ContextMenu dropDown = new ContextMenu(skin);
        customize.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Entity selected = editorState.getSelectedEntity();
                List<CustomizeGateway.EditOffer> offers =
                    CustomizeGateway.editSelected(selected, editorState.getSerializer().getRegistry());
                Vector2 corner = customize.localToStageCoordinates(new Vector2(0f, 0f));
                dropDown.show(uiStage, corner.x, corner.y, CustomizeMenu.items(selected == null ? null : selected.getName(), offers,
                    currentWorkspace(), CENTER_TAB_TITLES.get(centerTabs.getSelectedIndex()), EditorApplication.this::runEditOffer,
                    EditorApplication.this::openWorkspace));
            }
        });
        // Back to World first, so Customize stays directly beside Play whether or not Back to World shows (Appendix E1, M1b.3)
        backCell.add(bar.add(back).height(BAR_BUTTON_HEIGHT).padRight(BAR_BUTTON_GAP));
        bar.add(customize).height(BAR_BUTTON_HEIGHT);
        return bar;
    }

    /** The workspace on screen: the centre tab shown, and sculpt mode for 3D Modeling. */
    private Workspace currentWorkspace() {
        return navigator().current();
    }

    /** Customize > a workspace. Only what is shown changes (TD-084); the rules are in {@link WorkspaceNavigator} (M1b.5). */
    private void openWorkspace(Workspace.Destination destination) {
        navigator().open(destination);
    }

    /**
     * Back to World: the scene view (the game view while playing), with sculpt mode off. The selection, open documents, unsaved changes
     * and the camera stay as they are (TD-084).
     */
    private void backToWorld() {
        navigator().backToWorld();
        // Unsaved mesh edits are kept, neither saved nor dropped (A06): say so rather than leave them unseen
        meshDrafts.backToWorldNotice().ifPresent(notice -> editorState.setStatusMessage(notice, false));
    }

    private WorkspaceNavigator navigator() {
        if (workspaceNavigator == null) {
            workspaceNavigator = new WorkspaceNavigator(editorState, new WorkspaceNavigator.View() {
                @Override
                public String centerTab() {
                    return centerTabs == null ? Workspace.TAB_WORLD : CENTER_TAB_TITLES.get(centerTabs.getSelectedIndex());
                }

                @Override
                public void showCenterTab(String title) {
                    EditorApplication.this.showCenterTab(CENTER_TAB_TITLES.indexOf(title));
                }

                @Override
                public boolean isSculptMode() {
                    return sculptSession.isSculptMode();
                }

                @Override
                public boolean runAction(String actionId) {
                    return actionRegistry.execute(actionId);
                }

                @Override
                public void showContentBrowser() {
                    // The Asset Library is its own drawer (UI M3): open it if it is closed
                    if (!panelLayout.isAssetLibraryShown()) {
                        panelLayout.toggleBottomPanel();
                    }
                }

                @Override
                public void frameSelection() {
                    focusSelection(false);
                }

                @Override
                public Runnable captureWorldCamera() {
                    Vector3 position = sceneCamera3D.getPosition();
                    Vector3 direction = sceneCamera3D.getDirection();
                    Vector3 up = sceneCamera3D.getUp();
                    Vector3 target = cameraController3D.getTarget();
                    return () -> {
                        sceneCamera3D.setPosition(position);
                        sceneCamera3D.setDirection(direction);
                        sceneCamera3D.setUp(up);
                        cameraController3D.setTarget(target);
                        sceneCamera3D.update();
                    };
                }
            });
        }
        return workspaceNavigator;
    }

    /** Customize > an "Edit Selected" entry. */
    private void runEditOffer(CustomizeGateway.EditOffer offer) {
        switch (offer.kind()) {
            case OPEN_ASSET -> openAssetInItsEditor(new AssetReference(offer.assetPath()));
            case RUN_ACTION -> {
                showCenterTab(CENTER_TAB_WORLD);
                if (!actionRegistry.execute(offer.actionId())) {
                    editorState.setStatusMessage(offer.label() + " is not available now" + (editorState.isPlayModeActive()
                        ? " (stop Play first)" : ""), true);
                }
            }
            case SHOW_DETAILS -> {
                backToWorld();
                panelLayout.revealDetails();
                editorState.setStatusMessage("Details: the Material section of " + selectedName() + " edits " + offer.assetPath()
                    + ", which every surface using it shares", false);
            }
            case OPEN_TERRAIN_TOOLS -> {
                backToWorld();
                if (!levelSession.isActive()) {
                    actionRegistry.execute(LevelActions.TOGGLE);
                }
                if (levelSession.isActive()) {
                    levelSession.setFocus(LevelSession.Focus.TERRAIN);
                    editorState.setStatusMessage("Terrain: sculpt and paint " + offer.assetPath() + " in the World", false);
                } else {
                    editorState.setStatusMessage("The Terrain tools are not available now" + (editorState.isPlayModeActive()
                        ? " (stop Play first)" : ""), true);
                }
            }
            case OPEN_MODELING -> navigator().editModel(editorState.getSelectedEntity());
            case UNAVAILABLE -> editorState.setStatusMessage(offer.label() + ": " + offer.unavailableReason(), false);
        }
    }

    private String selectedName() {
        Entity selected = editorState.getSelectedEntity();
        return selected == null ? "the selection" : selected.getName();
    }

    /** The Scene tab shows the game and takes no editing input: clicks and keys do nothing there. */
    private static final class NoInteraction implements ViewportInteraction {
        @Override
        public boolean touchDown(float localX, float localY, float panelWidth, float panelHeight, int button, int modifiers) {
            return false;
        }

        @Override
        public boolean touchDragged(float localX, float localY, float panelWidth, float panelHeight) {
            return false;
        }

        @Override
        public boolean touchUp(int button) {
            return false;
        }

        @Override
        public boolean scrolled(float amountY) {
            return false;
        }

        @Override
        public Vector3 worldPointAt(float localX, float localY, float panelWidth, float panelHeight) {
            throw new UnsupportedOperationException("The Scene tab has no editing input");
        }
    }

    /** Testing aid (TD-076): selects the open song's channel with this name (any case) or, for a number, that channel counted from 1. */
    private void selectChannelByNameOrNumber(String nameOrNumber) {
        List<Channel> channels = musicSession.getDocument().getSong().getChannels();
        for (Channel channel : channels) {
            if (channel.getName().equalsIgnoreCase(nameOrNumber)) {
                musicSession.selectChannel(channel.getId());
                return;
            }
        }
        try {
            int number = Integer.parseInt(nameOrNumber);
            if (number >= 1 && number <= channels.size()) {
                musicSession.selectChannel(channels.get(number - 1).getId());
                return;
            }
        } catch (NumberFormatException e) {
            // Not a number: it was a name, and none matched
        }
        throw new IllegalArgumentException("GDXUNITY_EDITOR_CHANNEL '" + nameOrNumber + "' is no channel of the open song");
    }

    /** Testing aid (TD-054): GDXUNITY_EDITOR_ASSISTANT=0 leaves the AI Assistant out of the layout, so Details gets the whole right column. */
    private static final String ASSISTANT_VARIABLE = "GDXUNITY_EDITOR_ASSISTANT";
    private static final String START_TAB_VARIABLE = "GDXUNITY_EDITOR_TAB";
    private static final String START_FOLDER_VARIABLE = "GDXUNITY_EDITOR_FOLDER";
    private static final String SELECT_VARIABLE = "GDXUNITY_EDITOR_SELECT";
    /** Testing aid (V02): GDXUNITY_EDITOR_TOOL=<select|move|rotate|scale>[:focus][:snap][:nogrid] activates a tool on frame 1. */
    private static final String TOOL_VARIABLE = "GDXUNITY_EDITOR_TOOL";
    /**
     * Testing aid (UI M3b): GDXUNITY_EDITOR_DRAWER=<label>[:<tool>][,<label>...] opens those drawers on the first frame, by their tab
     * names (Terrain, Objects, Buildings, Characters, Assets, Layers, Scripts, AI Assistant), a map drawer with that level tool in
     * hand (Terrain:Paint), or the World layout's Players category (A04); an unknown name is an error in the Output Log.
     */
    private static final String DRAWER_VARIABLE = "GDXUNITY_EDITOR_DRAWER";
    private static final String SHOW_CREATOR_VARIABLE = "GDXUNITY_EDITOR_CREATOR";
    private static final String OPEN_SONG_VARIABLE = "GDXUNITY_EDITOR_SONG";
    private static final String SELECT_CHANNEL_VARIABLE = "GDXUNITY_EDITOR_CHANNEL";
    private static final String SHOW_GRAPH_VARIABLE = "GDXUNITY_EDITOR_GRAPH";
    private static final String PALETTE_SEARCH_VARIABLE = "GDXUNITY_EDITOR_PALETTE";
    /**
     * Testing aid (TD-118): {@code GDXUNITY_EDITOR_PLAY_AS=<genre>:<2d|2.5d|3d>|scene[,...]}. The first entry is set before
     * {@code --play} starts Play; each further one is chosen during Play {@link #PLAY_AS_AID_INTERVAL} frames later, restarting it.
     */
    private static final String PLAY_AS_VARIABLE = "GDXUNITY_EDITOR_PLAY_AS";
    /** Testing aid (TD-119): {@code GDXUNITY_EDITOR_CONVERT=<platformer:2d|original>[,original][,play]}; see {@link #applyConvertAid}. */
    private static final String CONVERT_VARIABLE = "GDXUNITY_EDITOR_CONVERT";
    /** The {@link #CONVERT_VARIABLE} step that chooses a genre the way the Game Genre drop-down does (TD-120). */
    private static final String CONVERT_AID_GENRE = "genre:";
    /** Frame the conversion aid runs on: after the first scene is shown. */
    private static final int CONVERT_AID_FRAME = 5;
    /** Frames between the entries of {@link #PLAY_AS_VARIABLE}. */
    private static final int PLAY_AS_AID_INTERVAL = 90;
    /** Testing aid (UI-MD3 phase 5): {@code GDXUNITY_EDITOR_MENU=<Create|Project|Settings>} opens that header menu once the UI is laid out. */
    private static final String OPEN_MENU_VARIABLE = "GDXUNITY_EDITOR_MENU";
    /** Frames drawn before {@link #OPEN_MENU_VARIABLE} opens its menu, so the header buttons have their places. */
    private static final int OPEN_MENU_AID_FRAME = 10;
    private static final String SHOW_FUNCTION_VARIABLE = "GDXUNITY_EDITOR_GRAPH_FUNCTION";
    private static final String SCREENSHOT_VARIABLE = "GDXUNITY_SCREENSHOT";
    /** Testing aid (M1.4): any value but 0 opens the template gallery on the first frame; a template's title also selects it. */
    private static final String SHOW_GALLERY_VARIABLE = "GDXUNITY_EDITOR_GALLERY";
    /** Testing aid (M3c.4): 1 runs Customize > Edit 3D Model on the selection (GDXUNITY_EDITOR_SELECT) once the view is drawn. */
    private static final String EDIT_MODEL_VARIABLE = "GDXUNITY_EDITOR_EDIT_MODEL";
    /** Testing aid (M9.6): 1 opens the Profiler tab, and a smoke test prints the last full frame's breakdown at its end. */
    private static final String PROFILER_VARIABLE = "GDXUNITY_EDITOR_PROFILER";
    /** Frames the Edit 3D Model aid waits, so the view is laid out and drawn first, as it is when a person clicks Customize. */
    private static final int EDIT_MODEL_AID_DELAY_FRAMES = 10;

    /** Testing aid (V04): applies GDXUNITY_LIGHTING_PRESET and/or GDXUNITY_TIME_OF_DAY on frame 1 in the editor. */
    private void applyLightingAidForTesting(String presetName, String timeStr) {
        if ((presetName == null || presetName.isBlank()) && (timeStr == null || timeStr.isBlank())) {
            return;
        }
        if (editorState == null || editorState.getActiveScene() == null) {
            return;
        }
        if (presetName != null && !presetName.isBlank()) {
            io.github.ldev22live.gdxunity.engine.scene.environment.LightingPreset.find(presetName).ifPresent(preset ->
                io.github.ldev22live.gdxunity.editor.core.environment.EnvironmentPresets
                    .applyLightingPresetToScene(editorState.getActiveScene(), preset));
        }
        if (timeStr != null && !timeStr.isBlank()) {
            try {
                float hours = Float.parseFloat(timeStr.trim());
                Entity skyEntity = io.github.ldev22live.gdxunity.editor.core.environment.EnvironmentPresets
                    .findSkyEntity(editorState.getActiveScene());
                if (skyEntity == null) {
                    io.github.ldev22live.gdxunity.editor.core.environment.EnvironmentPresets
                        .applyLightingPresetToScene(editorState.getActiveScene(),
                            io.github.ldev22live.gdxunity.engine.scene.environment.LightingPreset.CLEAR_DAY);
                    skyEntity = io.github.ldev22live.gdxunity.editor.core.environment.EnvironmentPresets
                        .findSkyEntity(editorState.getActiveScene());
                }
                if (skyEntity != null) {
                    io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent atmo =
                        skyEntity.getComponent(io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent.class);
                    if (atmo != null) {
                        atmo.setTimeOfDayEnabled(true);
                        atmo.setTimeOfDayPlaying(false);
                        atmo.setTimeOfDayHours(hours);
                    }
                }
            } catch (NumberFormatException ignored) {
                // Ignore invalid testing env var
            }
        }
        editorState.notifyHierarchyModified();
    }

    /** Testing aid (V03): GDXUNITY_EDITOR_BRUSH_PREVIEW=<x>,<z>[,<radius>[,<falloff>]] places a live brush preview ring. */
    private void applyBrushPreviewAidForTesting(String spec) {
        if (spec == null || spec.isBlank() || levelSession == null) {
            return;
        }
        io.github.ldev22live.gdxunity.engine.scene.Entity ground = levelSession.findGround();
        io.github.ldev22live.gdxunity.engine.terrain.Terrain terrain = levelSession.findTerrain();
        if (ground == null || terrain == null) {
            return;
        }
        String[] parts = spec.split(",");
        float lx = parts.length > 0 ? Float.parseFloat(parts[0].trim()) : 0f;
        float lz = parts.length > 1 ? Float.parseFloat(parts[1].trim()) : 0f;
        if (parts.length > 2) {
            terrainSession.getBrush().setRadius(Float.parseFloat(parts[2].trim()));
        }
        if (parts.length > 3) {
            terrainSession.getBrush().setFalloff(Float.parseFloat(parts[3].trim()));
        }
        float ly = terrain.heightAt(lx, lz);
        if (!Float.isNaN(ly)) {
            Vector3 world = new Vector3(lx, ly, lz).mul(ground.getTransform().getWorldMatrix());
            io.github.ldev22live.gdxunity.engine.terrain.TerrainBrush b = terrainSession.getBrush();
            terrainSession.setBrushPreview(new io.github.ldev22live.gdxunity.editor.terrain.TerrainSession.BrushPreview(
                world, lx, lz, b.getRadius(), b.getFalloff(), b.getType(), b.getSurface(), ground));
        }
    }

    /** Applies {@value #TOOL_VARIABLE} on the first rendered frame for live V02 gizmo/inspector captures. */
    private void applyToolAidForTesting(String spec) {
        String[] parts = spec.toLowerCase(java.util.Locale.ROOT).split(":");
        String tool = parts[0].trim();
        switch (tool) {
            case "select" -> activateStudioTransformTool(DefaultEditorActions.TOOL_SELECT);
            case "move" -> activateStudioTransformTool(DefaultEditorActions.TOOL_MOVE);
            case "rotate" -> activateStudioTransformTool(DefaultEditorActions.TOOL_ROTATE);
            case "scale" -> activateStudioTransformTool(DefaultEditorActions.TOOL_SCALE);
            default -> editorLog.error(LOG_SOURCE, TOOL_VARIABLE + ": unknown tool " + tool);
        }
        for (int i = 1; i < parts.length; i++) {
            String opt = parts[i].trim();
            if ("focus".equals(opt) && editorState.getSelectedEntity() != null) {
                focusSelection(true);
            } else if ("snap".equals(opt)) {
                editorState.getSnapSettings().setEnabled(true);
            } else if ("nogrid".equals(opt) && editorState.isGridVisible()) {
                toggleGrid();
            } else if ("fitworld".equals(opt)) {
                fitWorld();
            }
        }
    }

    private static int centerTabIndex(String name) {
        return switch (name.trim().toLowerCase(java.util.Locale.ROOT)) {
            // "viewport" is the tab's name before owner decision 11 (2026-11-15), kept so older test scripts still work
            case "world", "viewport" -> CENTER_TAB_WORLD;
            case "scene" -> CENTER_TAB_SCENE;
            case "animations" -> CENTER_TAB_ANIMATIONS;
            case "graph", "visual scripting" -> CENTER_TAB_GRAPH;
            case "music" -> CENTER_TAB_MUSIC;
            case "sprites" -> CENTER_TAB_SPRITES;
            case "tiles" -> CENTER_TAB_TILES;
            default -> throw new IllegalArgumentException(START_TAB_VARIABLE + " must be World, Scene, Animations, Graph or Music: " + name);
        };
    }

    /** Saves this window's last drawn frame to the file named by {@value #SCREENSHOT_VARIABLE}, if set (TD-054); reads only our own frame buffer. */
    private void saveScreenshotIfRequested() {
        String path = System.getenv(SCREENSHOT_VARIABLE);
        if (path == null || path.isBlank()) {
            return;
        }
        com.badlogic.gdx.graphics.Pixmap pixmap = com.badlogic.gdx.graphics.Pixmap.createFromFrameBuffer(0, 0,
            Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            File file = new File(path).getAbsoluteFile();
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            com.badlogic.gdx.graphics.PixmapIO.writePNG(new com.badlogic.gdx.files.FileHandle(file), pixmap,
                java.util.zip.Deflater.DEFAULT_COMPRESSION, true);
        } finally {
            pixmap.dispose();
        }
    }

    /** Records the Output Log errors and closes the editor; the launcher turns the result into an exit code. */
    private void finishSmokeTest() {
        saveScreenshotIfRequested();
        smokeTestErrors = editorLog.getEntries(EditorLog.Severity.ERROR);
        if (profilerAid && frameProfiler.getFrameCount() > 0) {
            // The frame before the newest: the newest has no period yet, since no frame follows it
            int frame = Math.min(1, frameProfiler.getFrameCount() - 1);
            Gdx.app.log(LOG_SOURCE, "Profiler:" + System.lineSeparator()
                + ProfilerReport.toText(frameProfiler, frame, ProfilerReport.DEFAULT_AVERAGE_FRAMES));
        }
        if (worldViewActor != null && worldViewActor.getStage() != null && uiStage.getWidth() > 0f && uiStage.getHeight() > 0f) {
            float share = worldViewActor.getWidth() * worldViewActor.getHeight() / (uiStage.getWidth() * uiStage.getHeight());
            Gdx.app.log(LOG_SOURCE, String.format(java.util.Locale.ROOT, "World view %.0f x %.0f of %.0f x %.0f (%.1f%% of the window), "
                + "layout %s", worldViewActor.getWidth(), worldViewActor.getHeight(), uiStage.getWidth(), uiStage.getHeight(),
                share * 100f, layoutStyle));
        }
        Gdx.app.log(LOG_SOURCE, "Smoke test rendered " + smokeTestFramesRendered + " frames, "
            + smokeTestErrors.size() + " error(s) in the Output Log");
        Gdx.app.exit();
    }

    /**
     * Output Log errors at the end of a smoke test; empty when there were none or no smoke test ran to its end.
     * Valid after the application loop has returned.
     */
    public List<EditorLog.Entry> getSmokeTestErrors() {
        return smokeTestErrors;
    }

    /** True once a smoke test has rendered all its frames. */
    public boolean isSmokeTestFinished() {
        return launchOptions.isSmokeTest() && smokeTestFramesRendered >= launchOptions.smokeTestFrames();
    }

    @Override
    public void dispose() {
        try {
            if (spriteBaker != null) {
                spriteBaker.dispose();
                spriteBaker = null;
            }
            if (logoTexture != null) {
                logoTexture.dispose();
                logoTexture = null;
            }
            if (minimapView != null) {
                minimapView.dispose();
                minimapView = null;
            }
            if (packImportPanel != null) {
                packImportPanel.dispose();
            }
            if (polyHavenPanel != null) {
                polyHavenPanel.dispose();
            }
            if (ambientCgPanel != null) {
                ambientCgPanel.dispose();
            }
            if (levelPaletteView != null) {
                levelPaletteView.dispose();
                levelPaletteView = null;
            }
            if (glCounters != null) {
                glCounters.setEnabled(false);
            }
            if (profilerPanel != null) {
                profilerPanel.dispose();
            }
            if (templateGallery != null) {
                templateGallery.dispose();
            }
            if (tilemapPanel != null) {
                tilemapPanel.dispose();
            }
            if (spritePanel != null) {
                // The sprite being edited is saved under its name, like the graph and the Timeline
                if (spritePanel.isDirty()) {
                    spritePanel.save();
                }
                spritePanel.dispose();
            }
            if (musicPanel != null) {
                musicPanel.dispose();
            }
            musicSession.close();
            if (graphEditorPanel != null) {
                graphEditorPanel.saveIfDirty();
                graphEditorPanel.dispose();
            }
            timelineSession.saveIfDirty();
            timelineSession.close();
            if (timelinePanel != null) {
                timelinePanel.dispose();
            }
        } finally {
            // Save active workspace layout configuration on every exit path while respecting smoke-test & testing-aid guards (V10-003)
            try {
                if (layoutPersistence != null) {
                    layoutPersistence.save();
                }
            } catch (RuntimeException e) {
                if (Gdx.app != null) {
                    Gdx.app.error("urGameForgeEditor", "Workspace layout save failed", e);
                }
            }

            // Stop simulation first before disposing shared renderer and resources
            if (playModeController != null) {
                playModeController.stop();
            }
            if (workspaceManager != null) {
                workspaceManager.dispose();
            }
            if (sceneRenderer != null) {
                sceneRenderer.dispose();
            }
            if (sceneRenderer3D != null) {
                sceneRenderer3D.dispose();
            }
            try {
                modelAssets.dispose();
            } catch (RuntimeException e) {
                // Keep shutting down; the failures are listed in the exception (TD-008)
                if (Gdx.app != null) {
                    Gdx.app.error("urGameForgeEditor", "Model disposal failed", e);
                }
            }
            if (assetBrowserPanel != null) {
                assetBrowserPanel.dispose();
            }
            modelThumbnails.dispose();
            spriteThumbnails.dispose();
            if (assetService != null) {
                assetService.dispose();
            }
            if (editorState.getScriptManager() != null) {
                editorState.getScriptManager().dispose();
            }
            if (assistantPanel != null) {
                assistantPanel.dispose();
            }
            if (assistantService != null) {
                assistantService.dispose();
            }
            if (physicsDebugRenderer != null) {
                physicsDebugRenderer.dispose();
            }
            if (placementGhostRenderer != null) {
                try {
                    placementGhostRenderer.dispose();
                } catch (RuntimeException e) {
                    // Keep shutting down; the failures are listed in the exception (TD-008)
                    if (Gdx.app != null) {
                        Gdx.app.error("urGameForgeEditor", "Placement preview disposal failed", e);
                    }
                }
                placementGhostRenderer = null;
            }
            if (sceneViewport != null) {
                sceneViewport.dispose();
            }
            if (gameViewport != null) {
                gameViewport.dispose();
            }
            if (multiViewport != null) {
                multiViewport.dispose();
            }
            if (uiStage != null) {
                uiStage.dispose();
            }
            if (skinFactory != null) {
                skinFactory.dispose();
            }
        }
    }

    public io.github.ldev22live.gdxunity.editor.core.theme.EditorThemeManager getThemeManager() {
        return themeManager;
    }

    public Skin getSkin() {
        return skin;
    }

    public EditorState getEditorState() {
        return editorState;
    }

    public PlayModeController getPlayModeController() {
        return playModeController;
    }

    public io.github.ldev22live.gdxunity.editor.core.gizmo.GizmoInteractionController getGizmoController() {
        return gizmoController;
    }

    public OrthographicCamera2D getSceneCamera() {
        return sceneCamera;
    }

    public SceneRenderer2D getSceneRenderer() {
        return sceneRenderer;
    }

    public io.github.ldev22live.gdxunity.editor.core.workspace.WorkspaceManager getWorkspaceManager() {
        return workspaceManager;
    }

    public io.github.ldev22live.gdxunity.editor.core.input.EditorKeyboardDispatcher getKeyboardDispatcher() {
        return keyboardDispatcher;
    }

    public EditorActionRegistry getActionRegistry() {
        return actionRegistry;
    }

    public io.github.ldev22live.gdxunity.editor.core.agent.service.AssistantService getAssistantService() {
        return assistantService;
    }

    public io.github.ldev22live.gdxunity.editor.desktop.ui.AssistantPanel getAssistantPanel() {
        return assistantPanel;
    }

    // --- Global keyboard shortcuts (pointer input is handled by SceneViewportWidget) ---

    private class KeyboardShortcutProcessor extends InputAdapter {
        @Override
        public boolean keyDown(int keycode) {
            int modifiers = 0;
            if (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT)) {
                modifiers |= EditorKeyboardDispatcher.MOD_CTRL;
            }
            if (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)) {
                modifiers |= EditorKeyboardDispatcher.MOD_SHIFT;
            }
            if (Gdx.input.isKeyPressed(Input.Keys.ALT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.ALT_RIGHT)) {
                modifiers |= EditorKeyboardDispatcher.MOD_ALT;
            }
            return keyboardDispatcher.dispatch(keycode, modifiers);
        }
    }
}
