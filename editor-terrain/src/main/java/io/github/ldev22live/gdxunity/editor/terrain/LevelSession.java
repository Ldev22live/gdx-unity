package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.editor.core.project.StarterPalette;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.command.CompoundCommand;
import io.github.ldev22live.gdxunity.editor.core.command.CreateEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.DeleteEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.EditorCommand;
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.editor.core.command.SceneSnapshotCommand;
import io.github.ldev22live.gdxunity.editor.core.picking.ViewportPicker;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabDocument;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioSetup;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TerrainPathComponent;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.Transform;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.BoxCollider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.TerrainCollider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayerComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.SpawnPointComponent;
import io.github.ldev22live.gdxunity.engine.scene.prefab.PrefabInstanceComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.OwnerComponent;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainBrush;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainDelta;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainPath;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;
import java.util.Random;

/**
 * The level editor's state and operations (TD-083): the tool in hand, the ground being shaped, the objects that can be placed, and
 * the edits that are not brush strokes (a new level, a new base surface, placing and erasing objects). The look and feel of the
 * original campaign editors is the model: pick a ground, shape it, paint other ground on it, drop trees and rocks.
 *
 * <p>The level's ground is the first entity with a Terrain component, so the viewport knows where strokes go even after placing an
 * object has changed the selection. Everything that changes the scene is one undo step.
 */
public final class LevelSession {
    /** The level editor's tools. */
    public enum Tool {
        RAISE("Raise"), LOWER("Lower"), SMOOTH("Smooth"), FLATTEN("Flatten"), NOISE("Rough"), PAINT("Ground"),
        /** Cuts holes in the ground; Ctrl fills them (roadmap M3.4, TD-089). */
        HOLE("Hole"),
        /** Wears steep ground into slopes (roadmap M3.5). */
        ERODE("Erode"),
        /** Drag from one point to another: an even ramp between their heights, as wide as the brush (roadmap M3.5). */
        RAMP("Ramp"),
        /**
         * Each click adds a point to the selected Terrain Path (a new one when none is selected); Apply carves the road, river or cliff
         * along it (roadmap M3.7).
         */
        PATH("Path"),
        /** Drops the chosen object where the mouse is clicked. */
        PLACE("Place"),
        /** Removes the placed object nearest the click. */
        ERASE("Erase"),
        /**
         * Drag over the ground to scatter the chosen object inside the brush, up to a density, on ground the slope and height limits
         * allow; Ctrl-drag removes copies of it. One stroke is one undo step (roadmap M3.6, TD-097).
         */
        SCATTER("Scatter");

        private final String label;

        Tool(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        /** True for the tools that are brush strokes on the terrain. */
        public boolean isBrush() {
            return this != PLACE && this != ERASE && this != PATH && this != SCATTER;
        }

        /** True for the tools that shape the ground: the brushes and the Path tool (roadmap M3.7). */
        public boolean isGround() {
            return isBrush() || this == PATH;
        }
    }

    /**
     * Which of the level editor's tools are offered (roadmap M1b.2 and M1b.4): the World strip's Terrain shows the ground tools, its
     * Objects the place and erase tools, its Characters only Place (roadmap M3c.2), and the Level button all of them. Unrelated tools
     * are then not shown together.
     */
    public enum Focus {
        ALL("Level"), TERRAIN("Terrain"), OBJECTS("Objects"), CHARACTERS("Characters"),
        /** The World strip's Buildings drawer (UI M3): place and erase prefabs from {@link #BUILDING_FOLDER}. */
        BUILDINGS("Buildings");

        private final String label;

        Focus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        /** Whether {@code tool} belongs to this focus. */
        public boolean offers(Tool tool) {
            return switch (this) {
                case ALL -> true;
                case TERRAIN -> tool.isGround();
                case OBJECTS -> tool == Tool.PLACE || tool == Tool.ERASE || tool == Tool.SCATTER;
                case BUILDINGS -> tool == Tool.PLACE || tool == Tool.ERASE;
                case CHARACTERS -> tool == Tool.PLACE;
            };
        }

        /** The tool chosen when this focus is entered with a tool it does not offer in hand. */
        Tool firstTool() {
            return this == OBJECTS || this == CHARACTERS || this == BUILDINGS ? Tool.PLACE : Tool.RAISE;
        }
    }

    /** Folder (project relative) whose prefabs are the level editor's objects. */
    public static final String OBJECT_FOLDER = StarterPalette.LEVEL_FOLDER;
    /** Folder (project relative) whose prefabs the World strip's Characters places: the player and the spawn point (roadmap M3c.2). */
    public static final String CHARACTER_FOLDER = StarterPalette.CHARACTER_FOLDER;
    /** Folder (project relative) whose prefabs are the World strip's Buildings (UI M3). */
    public static final String BUILDING_FOLDER = StarterPalette.BUILDING_FOLDER;
    /** A placed character's capsule starts this far above the ground, so it is not placed touching it. */
    private static final float CHARACTER_CLEARANCE = 1f;
    private static final String CHARACTER_TYPE = "CharacterController3DComponent";
    private static final String PLAYER_TYPE = "PlayerComponent";
    private static final String SPAWN_TYPE = "SpawnPointComponent";
    /** Each placed object is scaled by 1 plus or minus up to this, so a forest does not look copied. */
    public static final float SCALE_JITTER = 0.2f;
    /** How far from the click, in world units, the erase tool looks for an object. */
    public static final float ERASE_RADIUS = 160f;
    /** A scatter dab is skipped until the mouse has moved this fraction of the brush radius from the last one. */
    public static final float SCATTER_DAB_SPACING = 0.5f;
    /** Nothing is scattered this near the player or the spawn point, in world units, so the start stays clear. */
    public static final float CHARACTER_KEEP_OUT = 150f;
    /** How far [ and ] turn the next placement, in degrees (PP-3). */
    public static final float PLACEMENT_TURN_STEP = 15f;
    /** How deep two buildings may reach into each other before placing is refused, in world units, so walls can touch (PP-3). */
    public static final float OVERLAP_TOLERANCE = 1f;
    /** Below this determinant a root's matrix (a zero scale) cannot be turned back, and its footprint is unknown. */
    private static final float SINGULAR_EPSILON = 1e-9f;

    private final EditorState editorState;
    private final TerrainSession terrainSession;
    private final File assetRoot;
    private final Random random = new Random(1234);
    private final ScatterSettings scatterSettings = new ScatterSettings();
    /** The scatter stroke in progress, recorded as one undo step; null between strokes. */
    private SceneSnapshotCommand.Recording scatterRecording;
    private boolean scatterErasing;
    private boolean scatterHasDab;
    private float lastDabX;
    private float lastDabZ;
    /** Objects placed (or removed) by the stroke in progress. */
    private int scatterCount;
    private boolean active;
    private Tool tool = Tool.RAISE;
    private Focus focus = Focus.ALL;
    private String objectPath = "";
    /**
     * The editor's built-in prefab library (PP-1): offered for a palette folder the project has no prefabs in, and copied into the
     * project on first placement; null when there is none.
     */
    private File starterLibrary;
    /** The turn about the up axis the next building, character, or object (without a random turn) gets, in degrees (PP-3). */
    private float placementYaw;
    /** Whether placed Objects get a random turn and size, as before PP-3; Buildings and Characters never do. */
    private boolean randomTurn = true;
    /** Where the Place tool would drop the chosen object now (roadmap A03 ghost preview); null when not hovering the ground. */
    private PlacementPreview preview;
    /** The prefab whose root roles (player, spawn point) {@link #characterRoles} last read, so hovering does not reread the file. */
    private String rolesReadFor;
    /** The armed prefab the see-through preview was read for (PP-GHOST), and its parts. */
    private String ghostReadFor;
    private List<PlacementGhost.Part> ghostParts = List.of();
    private boolean rolesPlayer;
    private boolean rolesSpawn;
    /** The scenario player that owns what is placed next (TD-108); null for Unowned, the default. */
    private String placementOwner;
    /** The scenario text and owner {@link #ownerRefusal} last checked, so hovering does not reparse the scenario every frame. */
    private String ownerCheckedScenario;
    private String ownerCheckedId;
    private String ownerCheckedRefusal;

    /**
     * Where the Place tool would put the chosen object if the mouse were clicked now, and why it would be refused (roadmap A03).
     * The view draws it green when {@link #refusal} is null and red otherwise; the click goes through the same check, so the
     * preview and the click agree.
     *
     * @param position   the point on the ground, in world space
     * @param refusal    why a click would place nothing, or null when it would place the object
     * @param yawDegrees the turn the object would get about the up axis (PP-3)
     * @param footprint  the object's footprint on the ground, or null while its size is not known yet
     */
    public record PlacementPreview(Vector3 position, String refusal, float yawDegrees, Footprint footprint) {
        public PlacementPreview {
            position = new Vector3(Objects.requireNonNull(position, "position cannot be null"));
        }

        /** A preview without a turn or a known footprint. */
        public PlacementPreview(Vector3 position, String refusal) {
            this(position, refusal, 0f, null);
        }

        /** True when a click here would place the object. */
        public boolean valid() {
            return refusal == null;
        }
    }

    /**
     * A placed object's ground footprint (PP-3): a box in the object's own space before it is turned, measured from an instance of
     * the same prefab already in the scene.
     *
     * @param centerX centre of the box along the object's own X axis, relative to its root
     * @param centerZ centre of the box along the object's own Z axis, relative to its root
     * @param halfX   half its width along X
     * @param halfZ   half its depth along Z
     */
    public record Footprint(float centerX, float centerZ, float halfX, float halfZ) {
        public Footprint {
            if (!(halfX >= 0f) || !(halfZ >= 0f)) {
                throw new IllegalArgumentException("A footprint has no negative size: " + halfX + " x " + halfZ);
            }
        }

        /**
         * The box's four ground corners in world space for an object standing at {@code at} turned by {@code yawDegrees}, as x, z
         * pairs in order around the box.
         */
        public float[] corners(Vector3 at, float yawDegrees) {
            float cos = MathUtils.cosDeg(yawDegrees);
            float sin = MathUtils.sinDeg(yawDegrees);
            float[] local = {centerX - halfX, centerZ - halfZ, centerX + halfX, centerZ - halfZ,
                centerX + halfX, centerZ + halfZ, centerX - halfX, centerZ + halfZ};
            float[] world = new float[local.length];
            for (int i = 0; i < local.length; i += 2) {
                // A turn about the up axis, as the transform's rotation applies it
                world[i] = at.x + local[i] * cos + local[i + 1] * sin;
                world[i + 1] = at.z - local[i] * sin + local[i + 1] * cos;
            }
            return world;
        }
    }

    public LevelSession(EditorState editorState, TerrainSession terrainSession, File assetRoot) {
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.terrainSession = Objects.requireNonNull(terrainSession, "terrainSession cannot be null");
        this.assetRoot = Objects.requireNonNull(assetRoot, "assetRoot cannot be null");
    }

    public TerrainSession getTerrainSession() {
        return terrainSession;
    }

    /** The editor this level is edited in; the palette's Sky row runs its preset steps there (roadmap M3.9). */
    public EditorState getEditorState() {
        return editorState;
    }

    /** The project folder files are read from and written to. */
    public File getAssetRoot() {
        return assetRoot;
    }

    /** True while the level editor is on: the palette shows and the mouse works the tool in hand. */
    public boolean isActive() {
        return active;
    }

    /** Turns the level editor on or off; turning it off also returns the focus to {@link Focus#ALL}, the Level button's. */
    public void setActive(boolean active) {
        this.active = active;
        if (!active) {
            focus = Focus.ALL;
        }
        terrainSession.setLevelTarget(active ? this::findGround : null);
        preview = null;
        applyTool();
    }

    public Focus getFocus() {
        return focus;
    }

    /**
     * Offers only the tools of {@code focus}; when the tool in hand is not one of them, the focus's first tool is taken (Raise for
     * Terrain, Place for Objects). Does not turn the level editor on.
     */
    public void setFocus(Focus focus) {
        this.focus = Objects.requireNonNull(focus, "focus cannot be null");
        if (!focus.offers(tool)) {
            tool = focus.firstTool();
        }
        if (!objectPath.isEmpty() && !listObjects().contains(objectPath)) {
            // A tree chosen under Objects is not a character, and the other way round
            objectPath = "";
        }
        preview = null;
        applyTool();
    }

    public Tool getTool() {
        return tool;
    }

    /**
     * @throws IllegalArgumentException when the current focus does not offer {@code tool}
     */
    public void setTool(Tool tool) {
        Objects.requireNonNull(tool, "tool cannot be null");
        if (!focus.offers(tool)) {
            throw new IllegalArgumentException(tool + " is not offered in the " + focus.getLabel() + " focus");
        }
        this.tool = tool;
        preview = null;
        applyTool();
    }

    /** The brush follows the tool, and terrain strokes are on only for the brush tools while the level editor is on. */
    private void applyTool() {
        TerrainBrush brush = terrainSession.getBrush();
        switch (tool) {
            case RAISE -> brush.setType(TerrainBrush.Type.RAISE);
            case LOWER -> brush.setType(TerrainBrush.Type.LOWER);
            case SMOOTH -> brush.setType(TerrainBrush.Type.SMOOTH);
            case FLATTEN -> brush.setType(TerrainBrush.Type.FLATTEN);
            case NOISE -> brush.setType(TerrainBrush.Type.NOISE);
            case PAINT -> brush.setType(TerrainBrush.Type.PAINT);
            case HOLE -> brush.setType(TerrainBrush.Type.HOLE);
            case ERODE -> brush.setType(TerrainBrush.Type.ERODE);
            case RAMP -> brush.setType(TerrainBrush.Type.RAMP);
            default -> { }
        }
        terrainSession.setPaintMode(active && tool.isBrush());
    }

    /** The ground the {@link Tool#PAINT} tool lays down. */
    public Surface getPaintSurface() {
        return terrainSession.getBrush().getSurface();
    }

    public void setPaintSurface(Surface surface) {
        terrainSession.getBrush().setSurface(Objects.requireNonNull(surface, "surface cannot be null"));
    }

    /** Project-relative path of the object that {@link Tool#PLACE} drops; empty when none is chosen. */
    public String getObjectPath() {
        return objectPath;
    }

    public void setObjectPath(String objectPath) {
        this.objectPath = objectPath == null ? "" : objectPath;
        preview = null;
    }

    /**
     * Updates the placement preview for the mouse over a point of the ground's own space (the Place tool's hover), or clears it when
     * the level editor is off or another tool is in hand.
     *
     * @return the preview, or null when none is shown
     */
    public PlacementPreview previewPlacement(float localX, float localY, float localZ) {
        Entity ground = findGround();
        if (!active || tool != Tool.PLACE || ground == null) {
            preview = null;
            return null;
        }
        Vector3 world = new Vector3(localX, localY, localZ).mul(ground.getTransform().getWorldMatrix());
        String refusal = placementRefusal();
        if (refusal == null) {
            refusal = overlapRefusal(world);
        }
        preview = new PlacementPreview(world, refusal, previewYaw(), footprintOf(objectPath));
        return preview;
    }

    /** Hides the placement preview (the mouse left the view, or left the ground). */
    public void clearPlacementPreview() {
        preview = null;
    }

    /** The placement preview, or null when none is shown. */
    public PlacementPreview getPlacementPreview() {
        return preview;
    }

    /** The turn the next placement gets about the up axis, in degrees from 0 up to 360 (PP-3). */
    public float getPlacementYaw() {
        return placementYaw;
    }

    /** Sets the turn the next placement gets, in degrees; any value is brought into 0 up to 360. */
    public void setPlacementYaw(float degrees) {
        if (!Float.isFinite(degrees)) {
            throw new IllegalArgumentException("A turn must be a number of degrees: " + degrees);
        }
        float wrapped = degrees % 360f;
        placementYaw = wrapped < 0f ? wrapped + 360f : wrapped;
        if (preview != null) {
            preview = new PlacementPreview(preview.position(), preview.refusal(), previewYaw(), preview.footprint());
        }
    }

    /**
     * Turns the next placement by {@code steps} of {@link #PLACEMENT_TURN_STEP} ([ and ] while placing). Turning an Object switches
     * its random turn off, so the chosen turn is the one it gets.
     */
    public void turnPlacement(int steps) {
        if (focus != Focus.BUILDINGS && focus != Focus.CHARACTERS) {
            randomTurn = false;
        }
        setPlacementYaw(placementYaw + steps * PLACEMENT_TURN_STEP);
        editorState.setStatusMessage("Placing turned to " + Math.round(placementYaw) + "°", false);
    }

    /** Whether placed Objects get a random turn and size (the default); Buildings and Characters always use the chosen turn. */
    public boolean isRandomTurn() {
        return randomTurn;
    }

    public void setRandomTurn(boolean randomTurn) {
        this.randomTurn = randomTurn;
    }

    /** The turn a placement of the armed prefab gets: the chosen one, or 0 shown for a random one. */
    private float previewYaw() {
        return usesRandomTurn() ? 0f : placementYaw;
    }

    private boolean usesRandomTurn() {
        return randomTurn && !objectPath.startsWith(BUILDING_FOLDER + "/") && !objectPath.startsWith(CHARACTER_FOLDER + "/");
    }

    /**
     * Stops placing (Esc): nothing is armed any more and no ring follows the mouse. The Place tool stays in hand.
     *
     * @return false when nothing was armed
     */
    public boolean stopPlacing() {
        if (objectPath.isEmpty()) {
            return false;
        }
        objectPath = "";
        preview = null;
        editorState.setStatusMessage("Stopped placing. Choose a tile to place again.", false);
        return true;
    }

    /**
     * The ground footprint of {@code prefabPath} (PP-3), measured from the first instance of it in the scene whose shapes or models
     * have a size; null when there is none yet, or when none of them has loaded.
     */
    public Footprint footprintOf(String prefabPath) {
        Objects.requireNonNull(prefabPath, "prefabPath cannot be null");
        Scene scene = editorState.getActiveScene();
        if (scene == null || prefabPath.isEmpty()) {
            return null;
        }
        for (Entity entity : scene.getAllEntities()) {
            PrefabInstanceComponent link = entity.getComponent(PrefabInstanceComponent.class);
            if (link == null || !link.isRoot() || !prefabPath.equals(link.getPrefabPath())) {
                continue;
            }
            BoundingBox local = localBoundsOf(entity);
            if (local != null) {
                return new Footprint((local.min.x + local.max.x) / 2f, (local.min.z + local.max.z) / 2f,
                    (local.max.x - local.min.x) / 2f, (local.max.z - local.min.z) / 2f);
            }
        }
        return null;
    }

    /**
     * Why a building or character may not stand at {@code world}: it would overlap a building already placed from the palette
     * (PP-3). Null when it may, and always for Objects, which are meant to stand close together.
     */
    String overlapRefusal(Vector3 world) {
        if (!objectPath.startsWith(BUILDING_FOLDER + "/") && !objectPath.startsWith(CHARACTER_FOLDER + "/")) {
            return null;
        }
        Scene scene = editorState.getActiveScene();
        if (scene == null) {
            return null;
        }
        Footprint own = footprintOf(objectPath);
        float minX = world.x;
        float maxX = world.x;
        float minZ = world.z;
        float maxZ = world.z;
        if (own != null) {
            float[] corners = own.corners(world, previewYaw());
            for (int i = 0; i < corners.length; i += 2) {
                minX = Math.min(minX, corners[i]);
                maxX = Math.max(maxX, corners[i]);
                minZ = Math.min(minZ, corners[i + 1]);
                maxZ = Math.max(maxZ, corners[i + 1]);
            }
        }
        for (Entity entity : scene.getAllEntities()) {
            PrefabInstanceComponent link = entity.getComponent(PrefabInstanceComponent.class);
            if (link == null || !link.isRoot() || !link.getPrefabPath().startsWith(BUILDING_FOLDER + "/")
                || !entity.isActiveInHierarchy()) {
                continue;
            }
            BoundingBox box = worldBoundsOf(entity);
            if (box == null) {
                continue;
            }
            // Touching is allowed: walls may stand side by side
            if (minX < box.max.x - OVERLAP_TOLERANCE && maxX > box.min.x + OVERLAP_TOLERANCE
                && minZ < box.max.z - OVERLAP_TOLERANCE && maxZ > box.min.z + OVERLAP_TOLERANCE) {
                return "Overlaps " + entity.getName() + ": move it, turn it ([ and ]), or place it elsewhere";
            }
        }
        return null;
    }

    /** The world box around the shapes and models of {@code root} and everything under it; null when none has a size. */
    private static BoundingBox worldBoundsOf(Entity root) {
        BoundingBox union = null;
        List<Entity> pending = new ArrayList<>(List.of(root));
        while (!pending.isEmpty()) {
            Entity entity = pending.remove(pending.size() - 1);
            for (Transform child : entity.getTransform().getChildren()) {
                pending.add(child.getEntity());
            }
            BoundingBox box = ViewportPicker.computeMeshBounds(entity);
            if (box != null) {
                union = union == null ? new BoundingBox(box) : union.ext(box);
            }
        }
        return union;
    }

    /** {@link #worldBoundsOf} brought back into {@code root}'s own space, so it does not depend on where the root stands. */
    private static BoundingBox localBoundsOf(Entity root) {
        BoundingBox world = worldBoundsOf(root);
        if (world == null) {
            return null;
        }
        Matrix4 toLocal = new Matrix4(root.getTransform().getWorldMatrix());
        if (Math.abs(toLocal.det()) < SINGULAR_EPSILON) {
            return null;
        }
        return world.mul(toLocal.inv());
    }

    /** The scenario player id that owns objects placed next (TD-108), or null for Unowned (the default). */
    public String getPlacementOwner() {
        return placementOwner;
    }

    /**
     * Chooses who owns objects placed from now on: a scenario player's id, or null for Unowned. It applies to new placements only;
     * objects already in the scene keep their owner. A player removed afterwards makes placement refuse until another is chosen.
     *
     * @throws IllegalArgumentException when {@code playerId} is not a UUID
     */
    public void setPlacementOwner(String playerId) {
        if (playerId != null) {
            new OwnerComponent(playerId); // validates the id the same way the saved component does
        }
        placementOwner = playerId;
    }

    /** Why the chosen owner cannot own a new placement (it is not a player of the scenario now), or null when it can. */
    String ownerRefusal() {
        if (placementOwner == null) {
            return null;
        }
        Scene scene = editorState.getActiveScene();
        String scenario = scene == null ? null : scene.getScenarioJson();
        // Identity check on purpose: the scene keeps the same text object until the scenario changes
        if (scenario != ownerCheckedScenario || !placementOwner.equals(ownerCheckedId)) {
            ownerCheckedScenario = scenario;
            ownerCheckedId = placementOwner;
            ScenarioSetup setup = scenario == null ? null : ScenarioSetup.parse(scenario);
            boolean known = setup != null && !setup.isReadOnly() && setup.player(placementOwner).isPresent();
            ownerCheckedRefusal = known ? null
                : "The owner chosen for placing is not a player of this scene any more: choose another in Players";
        }
        return ownerCheckedRefusal;
    }

    /**
     * Why the Place tool would place nothing now, or null when it would place the chosen object. The same rules as
     * {@link #placeObject}: an object must be chosen, there must be ground, and a scene has one player and one spawn point.
     */
    public String placementRefusal() {
        if (objectPath.isEmpty()) {
            return "Choose an object to place first";
        }
        String owner = ownerRefusal();
        if (owner != null) {
            return owner;
        }
        if (editorState.getPrefabService() == null || findGround() == null) {
            return "There is no ground yet: press New Level";
        }
        if (!objectPath.startsWith(CHARACTER_FOLDER + "/")) {
            return null;
        }
        try {
            characterRoles();
        } catch (IOException | RuntimeException e) {
            return "Cannot place " + objectLabel(objectPath) + ": " + e.getMessage();
        }
        Scene scene = editorState.getActiveScene();
        if (rolesPlayer) {
            Entity existing = firstWith(scene, PlayerComponent.class);
            if (existing != null) {
                return existing.getName() + " is already the player, and a scene has one. Select it and move it, or remove its Player first.";
            }
        }
        if (rolesSpawn) {
            Entity existing = firstWith(scene, SpawnPointComponent.class);
            if (existing != null) {
                return existing.getName() + " is already the spawn point, and a scene has one. Select it and move it instead.";
            }
        }
        return null;
    }

    /**
     * The armed prefab's shapes and models for the see-through placement preview (PP-GHOST), read once per prefab; empty when nothing
     * is armed, the prefab has nothing to draw, or its file cannot be read (the ring and its refusal still show then).
     */
    public List<PlacementGhost.Part> getPlacementGhost() {
        if (objectPath.isEmpty()) {
            return List.of();
        }
        if (!objectPath.equals(ghostReadFor)) {
            ghostReadFor = objectPath;
            try {
                ghostParts = PlacementGhost.partsOf(prefabDocument(objectPath));
            } catch (IOException | RuntimeException e) {
                // No preview mesh for a prefab that cannot be read; placing it reports the same problem in the status line
                ghostParts = List.of();
            }
        }
        return ghostParts;
    }

    /** The prefab at {@code path}: the project's own copy, else the built-in library's (as {@link #characterRoles} reads it). */
    private PrefabDocument prefabDocument(String path) throws IOException {
        return sourceRootOf(path).equals(assetRoot)
            ? editorState.getPrefabService().getDocument(path)
            : PrefabDocument.parse(Files.readString(new File(starterLibrary, path).toPath()));
    }

    /** Reads whether the chosen character prefab's root is the player or a spawn point, once per prefab. */
    private void characterRoles() throws IOException {
        if (objectPath.equals(rolesReadFor)) {
            return;
        }
        PrefabDocument document = prefabDocument(objectPath);
        JsonValue root = document.getEntity(document.getRootId());
        rolesPlayer = rootComponent(root, PLAYER_TYPE) != null;
        rolesSpawn = rootComponent(root, SPAWN_TYPE) != null;
        rolesReadFor = objectPath;
    }

    /**
     * The folder the palette lists for the current focus: {@link #CHARACTER_FOLDER} for Characters, {@link #BUILDING_FOLDER} for
     * Buildings, else {@link #OBJECT_FOLDER}.
     */
    public String getObjectFolder() {
        return switch (focus) {
            case CHARACTERS -> CHARACTER_FOLDER;
            case BUILDINGS -> BUILDING_FOLDER;
            default -> OBJECT_FOLDER;
        };
    }

    /** The prefabs in {@link #getObjectFolder()}, by name: what the palette offers to place. */
    public List<String> listObjects() {
        return listObjects(getObjectFolder());
    }

    /**
     * The prefabs in a project folder, by name, as project-relative paths, followed in the same name order by the prefabs of the same
     * folder of the built-in library ({@link #setStarterLibrary}) that the project does not have (PP-1, PP-4). A library prefab is
     * copied into the project when first placed; where the project has a prefab of the same path, the project's own is listed. Empty
     * when neither has any.
     */
    public List<String> listObjects(String folderPath) {
        Objects.requireNonNull(folderPath, "folderPath cannot be null");
        List<String> own = prefabsIn(assetRoot, folderPath);
        if (!hasSeparateLibrary()) {
            return own;
        }
        TreeSet<String> merged = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        merged.addAll(own);
        merged.addAll(prefabsIn(starterLibrary, folderPath));
        return List.copyOf(merged);
    }

    /** Whether {@code path} is offered from the built-in library: the project does not have it yet, and placing it copies it in. */
    public boolean isFromLibrary(String path) {
        Objects.requireNonNull(path, "path cannot be null");
        return hasSeparateLibrary() && !new File(assetRoot, path).isFile() && new File(starterLibrary, path).isFile();
    }

    /**
     * Sets the editor's built-in prefab library (PP-1), or null for none. A library that is this project's own folder is ignored.
     */
    public void setStarterLibrary(File library) {
        starterLibrary = library;
    }

    /** The built-in prefab library, or null when there is none. */
    public File getStarterLibrary() {
        return starterLibrary;
    }

    /** Whether the palette for {@code folderPath} shows any prefab from the built-in library that the project does not have yet. */
    public boolean isShowingStarterLibrary(String folderPath) {
        Objects.requireNonNull(folderPath, "folderPath cannot be null");
        return hasSeparateLibrary() && listObjects(folderPath).stream().anyMatch(this::isFromLibrary);
    }

    /**
     * The folder {@code path}'s thumbnail and licence are read from: the project when it has the prefab, else the built-in library
     * when that has it, else the project.
     */
    public File sourceRootOf(String path) {
        Objects.requireNonNull(path, "path cannot be null");
        if (new File(assetRoot, path).isFile() || !hasSeparateLibrary() || !new File(starterLibrary, path).isFile()) {
            return assetRoot;
        }
        return starterLibrary;
    }

    /**
     * Makes sure the project has {@code path} before it is placed: a prefab only in the built-in library is copied in with what it
     * needs and its licence records (PP-1). Copying is not undone by Undo; the files stay in the project, as an import does.
     *
     * @return false when the copy failed (the status bar says why)
     */
    boolean ensureInProject(String path) {
        if (path.isEmpty() || new File(assetRoot, path).isFile() || !hasSeparateLibrary()
            || !new File(starterLibrary, path).isFile()) {
            return true;
        }
        try {
            StarterPalette.copyPrefabs(starterLibrary, assetRoot, List.of(path));
        } catch (IOException | IllegalArgumentException e) {
            editorState.setStatusMessage("Cannot add " + objectLabel(path) + " to this project: " + e.getMessage(), true);
            return false;
        }
        return true;
    }

    private boolean hasSeparateLibrary() {
        if (starterLibrary == null) {
            return false;
        }
        return !starterLibrary.toPath().toAbsolutePath().normalize().equals(assetRoot.toPath().toAbsolutePath().normalize());
    }

    private static List<String> prefabsIn(File root, String folderPath) {
        File folder = new File(root, folderPath);
        String[] names = folder.list((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(PrefabService.EXTENSION));
        if (names == null) {
            return List.of();
        }
        Arrays.sort(names, String.CASE_INSENSITIVE_ORDER);
        List<String> paths = new ArrayList<>();
        for (String name : names) {
            paths.add(folderPath + "/" + name);
        }
        return paths;
    }

    /** What to call an object in the palette: its file name without the extension. */
    public static String objectLabel(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        return name.endsWith(PrefabService.EXTENSION) ? name.substring(0, name.length() - PrefabService.EXTENSION.length()) : name;
    }

    // ---- the ground -------------------------------------------------------------------------------------------------------

    /** The entity whose terrain is the level's ground: the first with a Terrain component that names a readable terrain; null if none. */
    public Entity findGround() {
        Scene scene = editorState.getActiveScene();
        if (scene == null) {
            return null;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (terrainSession.getTerrainOf(entity) != null) {
                return entity;
            }
        }
        return null;
    }

    /** The ground's terrain, or null. */
    public Terrain findTerrain() {
        return terrainSession.getTerrainOf(findGround());
    }

    /**
     * Starts a level: a flat ground of this surface, as a new terrain file and an entity named "Level Ground" that characters can walk
     * on (a Terrain Collider 3D, TD-087), in one undo step.
     *
     * @return the new entity, or null when it could not be made (the reason is in the status bar)
     */
    public Entity createLevel(Surface base) {
        return createLevel(base, TerrainAssets.MapSize.STANDARD);
    }

    /** Starts a level with a new ground of the requested size, retaining existing grounds. */
    public Entity createLevel(Surface base, TerrainAssets.MapSize size) {
        Objects.requireNonNull(size, "size cannot be null");
        Objects.requireNonNull(base, "base cannot be null");
        if (findGround() != null) {
            editorState.setStatusMessage("This scene already has a level ground; change its Ground instead", true);
            return null;
        }
        String path = TerrainAssets.createNew(assetRoot, terrainSession.getLibrary(), "Level", true, base, size);
        CreateEntityCommand command = new CreateEntityCommand(editorState, "Level Ground", null,
            List.<Component>of(new TerrainComponent(path), new TerrainCollider3DComponent()));
        if (!editorState.executeCommand(command)) {
            return null;
        }
        editorState.setStatusMessage("New level on " + base.getLabel().toLowerCase(Locale.ROOT) + ": " + path, false);
        return command.getCreatedEntity();
    }

    /**
     * Changes the surface of the whole ground, as one undo step; ground painted by hand changes too, as in the editors this follows,
     * where the base is the ground everything else is painted on.
     *
     * @return false when there is no ground or it already is this surface everywhere
     */
    public boolean setBaseSurface(Surface base) {
        Objects.requireNonNull(base, "base cannot be null");
        Entity ground = findGround();
        Terrain terrain = terrainSession.getTerrainOf(ground);
        if (terrain == null) {
            editorState.setStatusMessage("There is no ground yet: press New Level", true);
            return false;
        }
        byte[] current = terrain.copySurfaces();
        int[] indices = new int[current.length];
        byte[] before = new byte[current.length];
        byte[] after = new byte[current.length];
        int count = 0;
        for (int i = 0; i < current.length; i++) {
            if (current[i] != base.code()) {
                indices[count] = i;
                before[count] = current[i];
                after[count] = base.code();
                count++;
            }
        }
        if (count == 0) {
            return false;
        }
        TerrainDelta delta = new TerrainDelta(new int[0], new float[0], new float[0], Arrays.copyOf(indices, count),
            Arrays.copyOf(before, count), Arrays.copyOf(after, count));
        String path = TerrainSession.componentOf(ground).getTerrainPath();
        TerrainStrokeCommand command = new TerrainStrokeCommand(terrainSession.getLibrary(), path, terrain, delta, "Level: Ground " + base.getLabel());
        return editorState.executeCommand(command);
    }

    // ---- paths: roads, rivers and cliffs (roadmap M3.7) -------------------------------------------------------------------

    /** How far beside a path's edge its meshes stand, in world units. */
    public static final float PATH_MESH_MARGIN = 40f;

    /** The selected entity when it holds a Terrain Path, else null. */
    public Entity selectedPath() {
        Entity selected = editorState.getSelectedEntity();
        return selected != null && selected.getComponent(TerrainPathComponent.class) != null ? selected : null;
    }

    /**
     * The Path tool's click: adds a point (in the ground's own space) to the selected path, or starts a new road there when no path is
     * selected. One undo step either way.
     *
     * @return the path entity, or null when there is no ground (the status bar says so)
     */
    public Entity addPathPoint(float localX, float localZ) {
        if (findGround() == null) {
            editorState.setStatusMessage("There is no ground yet: press New Level", true);
            return null;
        }
        Entity path = selectedPath();
        if (path == null) {
            TerrainPathComponent component = new TerrainPathComponent();
            component.setPoints(List.of(new Vector2(localX, localZ)));
            CreateEntityCommand create = new CreateEntityCommand(editorState, "Road", null, List.<Component>of(component));
            if (!editorState.executeCommand(create)) {
                return null;
            }
            editorState.setSelectedEntity(create.getCreatedEntity());
            editorState.setStatusMessage("Path started: click more points along it, then Apply", false);
            return create.getCreatedEntity();
        }
        TerrainPathComponent component = path.getComponent(TerrainPathComponent.class);
        List<Vector2> before = component.getPoints();
        List<Vector2> after = component.getPoints();
        after.add(new Vector2(localX, localZ));
        if (!editorState.executeCommand(new ModifyComponentPropertyCommand<>(editorState, path.getId(), component, before, after,
            component::setPoints, "Path: Add Point"))) {
            return null;
        }
        editorState.setStatusMessage(path.getName() + ": " + after.size() + " points" + (after.size() >= 2 ? "; Apply carves it" : ""), false);
        return path;
    }

    /** Lets the next Path click start a new path: the selection is cleared (nothing is changed or undone). */
    public void startNewPath() {
        editorState.clearSelection();
        editorState.setStatusMessage("Click the ground to start a new path", false);
    }

    /** Removes the selected path's last point, as one undo step; false when there is no point to remove. */
    public boolean removeLastPathPoint() {
        Entity path = selectedPath();
        if (path == null || path.getComponent(TerrainPathComponent.class).getPointCount() == 0) {
            return false;
        }
        TerrainPathComponent component = path.getComponent(TerrainPathComponent.class);
        List<Vector2> before = component.getPoints();
        List<Vector2> after = component.getPoints();
        after.remove(after.size() - 1);
        return editorState.executeCommand(new ModifyComponentPropertyCommand<>(editorState, path.getId(), component, before, after,
            component::setPoints, "Path: Remove Point"));
    }

    /** Makes the selected path a road, river or cliff, as one undo step; the entity's name follows. */
    public boolean setPathKind(TerrainPath.Kind kind) {
        Objects.requireNonNull(kind, "kind cannot be null");
        Entity path = selectedPath();
        if (path == null) {
            editorState.setStatusMessage("Select a path first, or click the ground with the Path tool to start one", true);
            return false;
        }
        TerrainPathComponent component = path.getComponent(TerrainPathComponent.class);
        if (component.getKind() == kind) {
            return false;
        }
        return editorState.executeCommand(new ModifyComponentPropertyCommand<>(editorState, path.getId(), component, component.getKind(),
            kind, component::setKind, "Path: " + kindLabel(kind)));
    }

    /** Sets the prefab placed beside the selected path (empty for none), as one undo step. */
    public boolean setPathPrefab(String prefabPath) {
        Entity path = selectedPath();
        if (path == null) {
            return false;
        }
        TerrainPathComponent component = path.getComponent(TerrainPathComponent.class);
        String chosen = prefabPath == null ? "" : prefabPath.trim();
        if (component.getPrefabPath().equals(chosen)) {
            return false;
        }
        return editorState.executeCommand(new ModifyComponentPropertyCommand<>(editorState, path.getId(), component,
            component.getPrefabPath(), chosen, component::setPrefabPath, "Path: Beside " + (chosen.isEmpty() ? "nothing" : objectLabel(chosen))));
    }

    /**
     * Carves the selected path into the ground, paints it and places its meshes, as one undo step.
     *
     * @return false when there is no path with two points or no ground, or nothing changed (the status bar says which)
     */
    public boolean applyPath() {
        Entity path = selectedPath();
        if (path == null) {
            editorState.setStatusMessage("Select a path first, or click the ground with the Path tool to start one", true);
            return false;
        }
        EditorCommand command = applyPathCommand(path.getComponent(TerrainPathComponent.class), path.getName());
        if (command == null) {
            return false;
        }
        if (!editorState.executeCommand(command)) {
            return false;
        }
        editorState.setStatusMessage(command.getDescription(), false);
        return true;
    }

    /**
     * What Apply does for {@code path}, not yet run: the carve of the level ground and a placement of the path's prefab every
     * {@link TerrainPathComponent#getSpacing()} units, alternately on each side, set on the carved ground and turned along the path.
     * The ground shows no change until the command runs.
     *
     * @return the command, or null when the path has fewer than two points, there is no ground, or the carve changes nothing
     */
    public EditorCommand applyPathCommand(TerrainPathComponent path, String name) {
        Objects.requireNonNull(path, "path cannot be null");
        Entity ground = findGround();
        Terrain terrain = findTerrain();
        if (ground == null || terrain == null) {
            editorState.setStatusMessage("There is no ground yet: press New Level", true);
            return null;
        }
        List<Vector2> points = path.getPoints();
        if (points.size() < 2) {
            editorState.setStatusMessage(name + " needs at least two points: click the ground with the Path tool", true);
            return null;
        }
        float[] xs = new float[points.size()];
        float[] zs = new float[points.size()];
        for (int i = 0; i < points.size(); i++) {
            xs[i] = points.get(i).x;
            zs[i] = points.get(i).y;
        }
        TerrainDelta delta = TerrainPath.carve(terrain, xs, zs, path.getKind(), path.getWidth(), path.getDepth(), path.getPaint());
        if (delta.isEmpty()) {
            editorState.setStatusMessage(name + " changes nothing here", false);
            return null;
        }
        CompoundCommand command = new CompoundCommand("Path: Apply " + kindLabel(path.getKind()) + " " + name);
        // Meshes stand on the carved ground: read it before putting the terrain back for the command to redo
        List<Vector3> spots = new ArrayList<>();
        List<Float> turns = new ArrayList<>();
        if (!path.getPrefabPath().isEmpty() && !ensureInProject(path.getPrefabPath())) {
            return null;
        }
        if (!path.getPrefabPath().isEmpty() && editorState.getPrefabService() != null) {
            TerrainPath.Samples line = TerrainPath.sample(xs, zs, path.getSpacing());
            float offset = path.getWidth() / 2f + PATH_MESH_MARGIN;
            for (int i = 0; i < line.size(); i++) {
                int a = Math.max(0, i - 1);
                int b = Math.min(line.size() - 1, i + 1);
                float tx = line.x()[b] - line.x()[a];
                float tz = line.z()[b] - line.z()[a];
                float length = (float) Math.hypot(tx, tz);
                if (length <= 0f) {
                    continue;
                }
                float side = i % 2 == 0 ? 1f : -1f;
                float x = line.x()[i] + tz / length * offset * side;
                float z = line.z()[i] - tx / length * offset * side;
                float y = terrain.heightAt(x, z);
                if (Float.isNaN(y)) {
                    continue; // off the ground
                }
                spots.add(new Vector3(x, y, z).mul(ground.getTransform().getWorldMatrix()));
                turns.add((float) Math.toDegrees(Math.atan2(-tz, tx)));
            }
        }
        terrain.apply(delta, false);
        command.addCommand(new TerrainStrokeCommand(terrainSession.getLibrary(), TerrainSession.componentOf(ground).getTerrainPath(), terrain,
            delta, "Path: Carve " + kindLabel(path.getKind())));
        for (int i = 0; i < spots.size(); i++) {
            EditorCommand place = editorState.getPrefabService().instantiateCommand(new AssetReference(path.getPrefabPath()), spots.get(i),
                turns.get(i), 1f, new Entity[1]);
            if (place == null) {
                return null; // the prefab cannot be read; the status bar says why
            }
            command.addCommand(place);
        }
        return command;
    }

    private static String kindLabel(TerrainPath.Kind kind) {
        String name = kind.name();
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }

    // ---- heightmaps (roadmap M3.5) ----------------------------------------------------------------------------------------

    /**
     * Writes the level ground's heights to {@code file} as a 16-bit PNG heightmap with their range ({@link Heightmaps#export}).
     *
     * @return false when there is no ground or the file cannot be written (the status bar says which)
     */
    public boolean exportHeightmap(File file) {
        Objects.requireNonNull(file, "file cannot be null");
        Terrain terrain = findTerrain();
        if (terrain == null) {
            editorState.setStatusMessage("There is no ground yet: press New Level", true);
            return false;
        }
        try {
            Files.write(file.toPath(), Heightmaps.export(terrain));
        } catch (IOException e) {
            editorState.setStatusMessage("Cannot write the heightmap " + file.getName() + ": " + e.getMessage(), true);
            return false;
        }
        editorState.setStatusMessage("Exported the heightmap " + file.getName() + " (" + terrain.getResolutionX() + " x "
            + terrain.getResolutionZ() + ", 16-bit)", false);
        return true;
    }

    /**
     * Puts the heights of a PNG heightmap on the level ground, resampled to its grid, as one undo step that writes the file.
     *
     * @return false when there is no ground, the image cannot be read, or nothing changed (the status bar says which)
     */
    public boolean importHeightmap(File file) {
        Objects.requireNonNull(file, "file cannot be null");
        Entity ground = findGround();
        Terrain terrain = findTerrain();
        if (ground == null || terrain == null) {
            editorState.setStatusMessage("There is no ground yet: press New Level", true);
            return false;
        }
        HeightmapPng.Heightmap map;
        try {
            map = HeightmapPng.read(Files.readAllBytes(file.toPath()));
        } catch (IOException e) {
            editorState.setStatusMessage("Cannot import " + file.getName() + ": " + e.getMessage(), true);
            return false;
        }
        TerrainDelta delta = Heightmaps.importInto(terrain, map);
        if (delta.isEmpty()) {
            editorState.setStatusMessage(file.getName() + " gives the ground the heights it already has", false);
            return false;
        }
        String path = TerrainSession.componentOf(ground).getTerrainPath();
        TerrainStrokeCommand command = new TerrainStrokeCommand(terrainSession.getLibrary(), path, terrain, delta,
            "Terrain: Import Heightmap");
        if (!editorState.executeCommand(command)) {
            terrain.apply(delta, false);
            return false;
        }
        editorState.setStatusMessage("Imported the heightmap " + file.getName() + " (" + map.width() + " x " + map.height()
            + (map.hasRange() ? ", its own height range" : ", read as 0 to " + (int) Heightmaps.DEFAULT_RANGE + " units") + ")", false);
        return true;
    }

    // ---- water (roadmap M3.4, TD-089) -------------------------------------------------------------------------------------

    /** How far Up and Down move the water, in world units. */
    public static final float WATER_STEP = 20f;
    /** Where Add puts new water: this share of the way from the lowest to the highest ground, so it fills the low parts. */
    public static final float WATER_START_SHARE = 0.25f;

    /**
     * Sets the level ground's water to {@code level}, or removes it with NaN, as one undo step that writes the file.
     *
     * @return false when there is no ground or nothing would change (the status bar says which)
     */
    public boolean setWaterLevel(float level) {
        Entity ground = findGround();
        Terrain terrain = findTerrain();
        if (ground == null || terrain == null) {
            editorState.setStatusMessage("There is no ground yet: press New Level", true);
            return false;
        }
        if (Float.compare(terrain.getWaterLevel(), level) == 0) {
            return false;
        }
        String path = TerrainSession.componentOf(ground).getTerrainPath();
        TerrainWaterCommand command = new TerrainWaterCommand(terrainSession.getLibrary(), path, terrain, level);
        if (!editorState.executeCommand(command)) {
            return false;
        }
        editorState.setStatusMessage(command.getDescription(), false);
        return true;
    }

    /** Adds water over the low ground ({@link #WATER_START_SHARE} of the height range up), or does nothing when there is water. */
    public boolean addWater() {
        Terrain terrain = findTerrain();
        if (terrain != null && terrain.hasWater()) {
            return false;
        }
        if (terrain == null) {
            return setWaterLevel(0f); // reports that there is no ground
        }
        float[] range = terrain.heightRange();
        return setWaterLevel(range[0] + (range[1] - range[0]) * WATER_START_SHARE);
    }

    /** Moves the water up ({@code steps} > 0) or down by {@link #WATER_STEP} per step; false when there is no water. */
    public boolean moveWater(int steps) {
        Terrain terrain = findTerrain();
        if (terrain == null || !terrain.hasWater()) {
            editorState.setStatusMessage("There is no water: press Add first", true);
            return false;
        }
        return setWaterLevel(terrain.getWaterLevel() + steps * WATER_STEP);
    }

    // ---- downloaded models (UI M7) ----------------------------------------------------------------------------------------

    /**
     * Places a glTF model (a download from the Asset Library, UI M7) standing on the ground at world point {@code x}, {@code z}: a new
     * entity with a Model component, at the glTF's metres-to-units scale ({@link ModelComponent#DEFAULT_IMPORT_SCALE}), selected, in
     * one undo step. With no ground in the scene, or a point beyond its edge, it is placed at height {@code fallbackY} and the status
     * bar says so; it is never silently floated.
     *
     * @param modelPath the glTF or GLB, relative to the project
     * @return the new entity, or null when it could not be made (the reason is in the status bar)
     */
    public Entity placeModelOnGround(String modelPath, float x, float z, float fallbackY) {
        Objects.requireNonNull(modelPath, "modelPath cannot be null");
        String lower = modelPath.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".gltf") && !lower.endsWith(".glb")) {
            editorState.setStatusMessage("Cannot place " + modelPath + ": only glTF and GLB models are placed this way", true);
            return null;
        }
        if (editorState.getActiveScene() == null) {
            editorState.setStatusMessage("Open a scene first to place " + objectLabel(modelPath), true);
            return null;
        }
        Vector3 position = new Vector3(x, fallbackY, z);
        String where;
        Entity ground = findGround();
        Terrain terrain = terrainSession.getTerrainOf(ground);
        if (terrain == null) {
            where = "at the view centre (this scene has no ground)";
        } else {
            Vector3 local = new Vector3(x, 0f, z).mul(ground.getTransform().getWorldMatrix().cpy().inv());
            float height = terrain.heightAt(local.x, local.z);
            if (Float.isNaN(height)) {
                where = "at the view centre (beyond the edge of the ground)";
            } else {
                position.set(local.x, height, local.z).mul(ground.getTransform().getWorldMatrix());
                where = "on the ground";
            }
        }
        String name = objectLabel(modelPath);
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot);
        }
        String ownerProblem = ownerRefusal();
        if (ownerProblem != null) {
            editorState.setStatusMessage(ownerProblem, true);
            return null;
        }
        List<Component> components = new ArrayList<>();
        components.add(new ModelComponent(modelPath));
        if (placementOwner != null) {
            components.add(new OwnerComponent(placementOwner));
        }
        CreateEntityCommand command = new CreateEntityCommand(editorState, name, position, components);
        if (!editorState.executeCommand(command)) {
            return null;
        }
        Entity placed = command.getCreatedEntity();
        editorState.setSelectedEntity(placed);
        editorState.setStatusMessage("Placed " + name + " " + where + ". Move or turn it with the tools.", false);
        return placed;
    }

    // ---- scatter (roadmap M3.6, TD-097) ------------------------------------------------------------------------------------

    /** The Scatter tool's density, scale, slope, height and spacing; the brush radius is the terrain brush's. */
    public ScatterSettings getScatterSettings() {
        return scatterSettings;
    }

    /** True while a scatter stroke is in progress. */
    public boolean isScattering() {
        return scatterRecording != null;
    }

    /**
     * Starts a scatter stroke with the chosen object: objects appear as the mouse drags and the stroke becomes one undo step at
     * {@link #endScatter()}.
     *
     * @param erase true to remove copies of the chosen object inside the brush instead (Ctrl)
     * @return false when there is nothing to scatter, no ground, or Play is on (the status bar says why)
     */
    public boolean beginScatter(boolean erase) {
        if (editorState.isPlayModeActive()) {
            editorState.setStatusMessage("Cannot scatter during Play/Pause mode", true);
            return false;
        }
        boolean isModelAsset = isScatterableModelPath(objectPath);
        if (objectPath.isEmpty() || (!objectPath.startsWith(OBJECT_FOLDER + "/") && !isModelAsset)) {
            editorState.setStatusMessage("Choose an object from Objects or a glTF/GLB model to scatter first", true);
            return false;
        }
        if (findGround() == null || findTerrain() == null || (!isModelAsset && editorState.getPrefabService() == null)) {
            editorState.setStatusMessage("There is no ground yet: press New Level", true);
            return false;
        }
        boolean effectiveErase = erase || scatterSettings.isEraseMode();
        if (!effectiveErase && !isModelAsset && !ensureInProject(objectPath)) {
            return false;
        }
        String ownerProblem = effectiveErase ? null : ownerRefusal();
        if (ownerProblem != null) {
            editorState.setStatusMessage(ownerProblem, true);
            return false;
        }
        random.setSeed(scatterSettings.getSeed());
        scatterRecording = SceneSnapshotCommand.begin(editorState);
        scatterErasing = effectiveErase;
        scatterHasDab = false;
        scatterCount = 0;
        return true;
    }

    private static boolean isScatterableModelPath(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.endsWith(".glb") || lower.endsWith(".gltf");
    }

    /**
     * One dab of the stroke at a point of the ground's own space. A dab nearer the last than {@link #SCATTER_DAB_SPACING} of the brush
     * radius is skipped, so a slow drag does not test the same circle again and again.
     *
     * @return how many objects this dab placed or removed
     */
    public int scatterAt(float localX, float localZ) {
        if (scatterRecording == null) {
            return 0;
        }
        float radius = terrainSession.getBrush().getRadius();
        float step = radius * SCATTER_DAB_SPACING;
        if (scatterHasDab && Vector2.dst2(localX, localZ, lastDabX, lastDabZ) < step * step) {
            return 0;
        }
        scatterHasDab = true;
        lastDabX = localX;
        lastDabZ = localZ;
        Entity ground = findGround();
        Terrain terrain = findTerrain();
        int changed = scatterErasing ? eraseCopies(ground, localX, localZ, radius) : scatterCopies(ground, terrain, localX, localZ, radius);
        scatterCount += changed;
        if (changed > 0) {
            editorState.notifyHierarchyModified();
        }
        return changed;
    }

    /**
     * Ends the stroke: when it changed anything it goes on the undo stack as one step.
     *
     * @return how many objects the stroke placed (or removed)
     */
    public int endScatter() {
        SceneSnapshotCommand.Recording recording = scatterRecording;
        scatterRecording = null;
        if (recording == null) {
            return 0;
        }
        String label = objectLabel(objectPath);
        if (scatterCount == 0) {
            editorState.setStatusMessage(scatterErasing ? "No " + label + " to remove there"
                : "Nothing scattered: the ground there is too steep, too high or low, under water, or already full", false);
            return 0;
        }
        String what = (scatterErasing ? "Remove " : "Scatter ") + label + " x " + scatterCount;
        editorState.executeCommand(recording.finish(what));
        editorState.setStatusMessage((scatterErasing ? "Removed " : "Scattered ") + scatterCount + " " + label
            + (scatterCount == 1 ? "" : "s") + ". Ctrl+Z undoes the stroke.", false);
        return scatterCount;
    }

    private int scatterCopies(Entity ground, Terrain terrain, float localX, float localZ, float radius) {
        int remainingBudget = scatterSettings.getMaxInstances() - scatterCount;
        if (remainingBudget <= 0) {
            return 0;
        }
        Matrix4 toWorld = ground.getTransform().getWorldMatrix();
        float sceneWaterY = highestWaterElevationAt(ground, localX, localZ, radius);
        ScatterPlanner.Plan plan = ScatterPlanner.plan(terrain, localX, localZ, radius, scatterSettings, obstacles(ground), random, sceneWaterY);
        boolean isModelAsset = isScatterableModelPath(objectPath);
        PrefabService prefabs = editorState.getPrefabService();
        AssetReference prefab = isModelAsset ? null : new AssetReference(objectPath);
        Scene scene = editorState.getActiveScene();
        int placed = 0;
        for (ScatterPlanner.Placement placement : plan.placements()) {
            if (placed >= remainingBudget) {
                break;
            }
            Vector3 world = new Vector3(placement.x(), placement.y(), placement.z()).mul(toWorld);
            try {
                Entity copy;
                if (isModelAsset) {
                    String name = objectLabel(objectPath);
                    int dot = name.lastIndexOf('.');
                    if (dot > 0) {
                        name = name.substring(0, dot);
                    }
                    copy = scene.createEntity(name);
                    copy.getTransform().setLocalPosition(world);
                    copy.getTransform().setLocalScale(placement.scale(), placement.scale(), placement.scale());
                    if (scatterSettings.isAlignToTerrain()) {
                        copy.getTransform().setLocalRotation(
                            ScatterPlanner.alignedRotation(terrain, placement.x(), placement.z(), placement.yawDegrees()));
                    } else {
                        copy.getTransform().setLocalRotation(new com.badlogic.gdx.math.Quaternion().setFromAxis(Vector3.Y, placement.yawDegrees()));
                    }
                    copy.addComponent(new ModelComponent(objectPath));
                } else {
                    copy = prefabs.placeUnrecorded(prefab, world, placement.yawDegrees(), placement.scale());
                    if (scatterSettings.isAlignToTerrain()) {
                        copy.getTransform().setLocalRotation(
                            ScatterPlanner.alignedRotation(terrain, placement.x(), placement.z(), placement.yawDegrees()));
                    }
                }
                if (placementOwner != null) {
                    copy.addComponent(new OwnerComponent(placementOwner));
                }
                placed++;
            } catch (IOException | RuntimeException e) {
                editorState.setStatusMessage("Cannot scatter " + objectLabel(objectPath) + ": " + e.getMessage(), true);
                break;
            }
        }
        return placed;
    }

    /** Highest V05 WaterBodyComponent elevation (in terrain local Y) overlapping the brush circle, or NaN if none. */
    private float highestWaterElevationAt(Entity ground, float localX, float localZ, float radius) {
        Scene scene = editorState.getActiveScene();
        if (scene == null) {
            return Float.NaN;
        }
        Vector3 worldCenter = new Vector3(localX, 0f, localZ).mul(ground.getTransform().getWorldMatrix());
        Matrix4 toLocal = new Matrix4(ground.getTransform().getWorldMatrix()).inv();
        float highest = Float.NaN;
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) {
                continue;
            }
            WaterBodyComponent water = entity.getComponent(WaterBodyComponent.class);
            if (water == null || !water.isEnabled()) {
                continue;
            }
            Vector3 wPos = entity.getTransform().getWorldPosition();
            float halfW = water.getWidth() * 0.5f + radius;
            float halfL = water.getLength() * 0.5f + radius;
            if (Math.abs(worldCenter.x - wPos.x) <= halfW && Math.abs(worldCenter.z - wPos.z) <= halfL) {
                Vector3 localWater = new Vector3(worldCenter.x, wPos.y, worldCenter.z).mul(toLocal);
                if (Float.isNaN(highest) || localWater.y > highest) {
                    highest = localWater.y;
                }
            }
        }
        return highest;
    }

    private int eraseCopies(Entity ground, float localX, float localZ, float radius) {
        Scene scene = editorState.getActiveScene();
        Matrix4 toLocal = new Matrix4(ground.getTransform().getWorldMatrix()).inv();
        boolean isModelAsset = isScatterableModelPath(objectPath);
        List<Entity> inside = new ArrayList<>();
        Vector3 at = new Vector3();
        for (Entity entity : scene.getAllEntities()) {
            boolean match;
            if (isModelAsset) {
                ModelComponent model = entity.getComponent(ModelComponent.class);
                match = model != null && objectPath.equals(model.getModelPath());
            } else {
                PrefabInstanceComponent link = PrefabService.linkOf(entity);
                match = link != null && link.isRoot() && link.getPrefabPath().equals(objectPath);
            }
            if (!match) {
                continue;
            }
            at.set(entity.getTransform().getWorldPosition()).mul(toLocal);
            if (Vector2.dst2(at.x, at.z, localX, localZ) <= radius * radius) {
                inside.add(entity);
            }
        }
        for (Entity entity : inside) {
            scene.removeEntity(entity, true);
        }
        if (!inside.isEmpty() && editorState.getSelectedEntityId() != null
            && scene.findEntityById(editorState.getSelectedEntityId()) == null) {
            editorState.clearSelection();
        }
        return inside.size();
    }

    /**
     * What already stands on the ground, in its own space: placed objects (copies of the chosen one count towards the density), and
     * keep-out circles around buildings (their colliders' footprint) and the player and spawn point.
     */
    private List<ScatterPlanner.Obstacle> obstacles(Entity ground) {
        Scene scene = editorState.getActiveScene();
        Matrix4 toLocal = new Matrix4(ground.getTransform().getWorldMatrix()).inv();
        List<ScatterPlanner.Obstacle> found = new ArrayList<>();
        Vector3 at = new Vector3();
        for (Entity entity : scene.getAllEntities()) {
            PrefabInstanceComponent link = PrefabService.linkOf(entity);
            boolean character = entity.getComponent(PlayerComponent.class) != null || entity.getComponent(SpawnPointComponent.class) != null;
            if (!character && (link == null || !link.isRoot())) {
                continue;
            }
            at.set(entity.getTransform().getWorldPosition()).mul(toLocal);
            if (character) {
                found.add(new ScatterPlanner.Obstacle(at.x, at.z, CHARACTER_KEEP_OUT, false));
            } else if (link.getPrefabPath().startsWith(BUILDING_FOLDER + "/")) {
                found.add(new ScatterPlanner.Obstacle(at.x, at.z, footprint(scene, entity), false));
            } else if (link.getPrefabPath().startsWith(OBJECT_FOLDER + "/")) {
                found.add(new ScatterPlanner.Obstacle(at.x, at.z, 0f, link.getPrefabPath().equals(objectPath)));
            }
        }
        return found;
    }

    /**
     * How far a building reaches across the ground from its origin: the farthest corner of any of its box colliders, or of its parts
     * when it has none, in world units.
     */
    private static float footprint(Scene scene, Entity building) {
        Vector3 origin = building.getTransform().getWorldPosition();
        float reach = 0f;
        Vector3 at = new Vector3();
        Vector3 scale = new Vector3();
        for (Entity entity : scene.getAllEntities()) {
            if (!isWithin(entity, building)) {
                continue;
            }
            at.set(entity.getTransform().getWorldPosition());
            float centre = Vector2.dst(at.x, at.z, origin.x, origin.z);
            BoxCollider3DComponent box = entity.getComponent(BoxCollider3DComponent.class);
            float half = 0f;
            if (box != null) {
                Vector3 size = box.getSize().scl(scale.set(entity.getTransform().getWorldScale()));
                Vector3 offset = box.getOffset().scl(scale);
                centre += Vector2.len(offset.x, offset.z);
                half = Vector2.len(size.x, size.z) / 2f;
            }
            reach = Math.max(reach, centre + half);
        }
        return reach;
    }

    private static boolean isWithin(Entity entity, Entity ancestor) {
        for (var at = entity.getTransform(); at != null; at = at.getParent()) {
            if (at == ancestor.getTransform()) {
                return true;
            }
        }
        return false;
    }

    // ---- objects ----------------------------------------------------------------------------------------------------------

    /**
     * Places the chosen object at a point of the ground's own space, turned and scaled a little at random so repeats differ.
     *
     * @return the new instance, or null (the reason is in the status bar)
     */
    public Entity placeObject(float localX, float localY, float localZ) {
        // The placement preview draws the same check (roadmap A03), so a red preview is always a refused click
        rolesReadFor = null; // the prefab file may have changed since the preview read it
        String refusal = placementRefusal();
        if (refusal != null) {
            // Nothing chosen yet is a hint, not an error
            editorState.setStatusMessage(refusal, !objectPath.isEmpty());
            return null;
        }
        if (!ensureInProject(objectPath)) {
            return null;
        }
        PrefabService prefabs = editorState.getPrefabService();
        Entity ground = findGround();
        Vector3 world = new Vector3(localX, localY, localZ)
            .mul(ground.getTransform().getWorldMatrix());
        if (editorState.getSnapSettings().isEnabled()) {
            world.x = editorState.getSnapSettings().snapTranslation(world.x);
            world.z = editorState.getSnapSettings().snapTranslation(world.z);
            TerrainComponent terrainComponent = ground.getComponent(TerrainComponent.class);
            Terrain terrain = terrainComponent != null && terrainComponent.getTerrainPath() != null
                ? terrainSession.getLibrary().get(terrainComponent.getTerrainPath()) : null;
            if (terrain != null) {
                Vector3 localSnapped = new Vector3(world).mul(new Matrix4(ground.getTransform().getWorldMatrix()).inv());
                float snappedHeight = terrain.heightAt(localSnapped.x, localSnapped.z);
                if (!Float.isNaN(snappedHeight)) {
                    localSnapped.y = snappedHeight;
                    world.set(localSnapped).mul(ground.getTransform().getWorldMatrix());
                }
            }
        }
        if (objectPath.startsWith(CHARACTER_FOLDER + "/")) {
            String overlap = overlapRefusal(world);
            if (overlap != null) {
                editorState.setStatusMessage(overlap, true);
                return null;
            }
            return placeCharacter(prefabs, world);
        }
        if (objectPath.startsWith(BUILDING_FOLDER + "/")) {
            // A building stands square at its own size, never turned or scaled at random, and is selected to be moved or turned next
            String overlap = overlapRefusal(world);
            if (overlap != null) {
                editorState.setStatusMessage(overlap, true);
                return null;
            }
            Entity building = instantiateOwned(prefabs, new AssetReference(objectPath), world, placementYaw, 1f, true);
            if (building != null) {
                editorState.setStatusMessage("Placed " + objectLabel(objectPath) + ". Move or turn it with the tools.", false);
            }
            return building;
        }
        if (!usesRandomTurn()) {
            return instantiateOwned(prefabs, new AssetReference(objectPath), world, placementYaw, 1f, false);
        }
        float yaw = random.nextFloat() * 360f;
        float scale = 1f + (random.nextFloat() * 2f - 1f) * SCALE_JITTER;
        return instantiateOwned(prefabs, new AssetReference(objectPath), world, yaw, scale, false);
    }

    /**
     * Places a prefab instance as {@link PrefabService#instantiate(AssetReference, Vector3, float, float, boolean)} does and, when an
     * owner is chosen, gives it that owner in the same undo step (TD-108).
     */
    private Entity instantiateOwned(PrefabService prefabs, AssetReference prefab, Vector3 world, float yaw, float scale,
                                    boolean select) {
        String owner = placementOwner;
        if (owner == null) {
            return prefabs.instantiate(prefab, world, yaw, scale, select);
        }
        Entity[] created = new Entity[1];
        EditorCommand place = prefabs.instantiateCommand(prefab, world, yaw, scale, created);
        if (place == null) {
            return null;
        }
        OwnerComponent component = new OwnerComponent(owner);
        EditorCommand own = new EditorCommand() {
            @Override
            public boolean execute() {
                created[0].addComponent(component);
                editorState.notifyHierarchyModified();
                return true;
            }

            @Override
            public boolean undo() {
                created[0].removeComponent(component);
                editorState.notifyHierarchyModified();
                return true;
            }

            @Override
            public String getDescription() {
                return "Set Owner";
            }
        };
        if (!editorState.executeCommand(new CompoundCommand(place.getDescription() + " (owned)", List.of(place, own)))) {
            return null;
        }
        if (select) {
            editorState.setSelectedEntity(created[0]);
        }
        editorState.setStatusMessage("Placed " + prefab.getFileName(), false);
        return created[0];
    }

    /**
     * Places a character or spawn point from {@link #CHARACTER_FOLDER} at a point on the ground (roadmap M3c.2): facing -Z at its own
     * size, never turned or scaled at random, and selected so it can be moved or turned next. A character (its root has a Character
     * Controller 3D, whose centre is the root) is lifted to stand on the ground. A scene has one player and one spawn point, so a
     * second is refused with the name of the first.
     */
    private Entity placeCharacter(PrefabService prefabs, Vector3 world) {
        JsonValue root;
        String name;
        try {
            PrefabDocument document = prefabs.getDocument(objectPath);
            root = document.getEntity(document.getRootId());
            name = document.getName();
        } catch (IOException | RuntimeException e) {
            editorState.setStatusMessage("Cannot place " + objectLabel(objectPath) + ": " + e.getMessage(), true);
            return null;
        }
        // The one-player and one-spawn-point rules were checked by placementRefusal
        JsonValue character = rootComponent(root, CHARACTER_TYPE);
        if (character != null) {
            world.y += character.getFloat("height", 0f) / 2f + character.getFloat("radius", 0f) + CHARACTER_CLEARANCE;
        }
        Entity placed = instantiateOwned(prefabs, new AssetReference(objectPath), world, placementYaw, 1f, true);
        if (placed != null && (character != null || rootComponent(root, SPAWN_TYPE) != null)) {
            editorState.setStatusMessage("Placed " + name + ". Move or turn it with the tools; in Play the player starts at the spawn "
                + "point.", false);
        } else if (placed != null) {
            // A character model with no behaviour (PP-4): it stands where it is placed
            editorState.setStatusMessage("Placed " + name + ": a model that stands and plays its idle animation; it has no behaviour.",
                false);
        }
        return placed;
    }

    /** The data of the root's enabled component of {@code type} in a prefab file, or null. */
    private static JsonValue rootComponent(JsonValue root, String type) {
        JsonValue components = root == null ? null : root.get("components");
        if (components == null) {
            return null;
        }
        for (JsonValue component = components.child; component != null; component = component.next) {
            if (type.equals(component.getString("type", "")) && component.getBoolean("enabled", true)) {
                JsonValue data = component.get("data");
                return data != null ? data : new JsonValue(JsonValue.ValueType.object);
            }
        }
        return null;
    }

    private static Entity firstWith(Scene scene, Class<? extends Component> type) {
        if (scene == null) {
            return null;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (entity.getComponent(type) != null) {
                return entity;
            }
        }
        return null;
    }

    /**
     * The placed object or building (a prefab instance root from {@link #OBJECT_FOLDER} or {@link #BUILDING_FOLDER}) nearest a world
     * point on the ground plane, within the erase radius.
     */
    public Entity objectNear(float worldX, float worldZ) {
        Scene scene = editorState.getActiveScene();
        if (scene == null) {
            return null;
        }
        Entity nearest = null;
        float best = ERASE_RADIUS * ERASE_RADIUS;
        for (Entity entity : scene.getAllEntities()) {
            PrefabInstanceComponent link = PrefabService.linkOf(entity);
            if (link == null || !link.isRoot() || !(link.getPrefabPath().startsWith(OBJECT_FOLDER + "/")
                || link.getPrefabPath().startsWith(BUILDING_FOLDER + "/"))) {
                continue;
            }
            Vector3 position = entity.getTransform().getWorldPosition();
            float dx = position.x - worldX;
            float dz = position.z - worldZ;
            float distance = dx * dx + dz * dz;
            if (distance <= best) {
                best = distance;
                nearest = entity;
            }
        }
        return nearest;
    }

    /** Deletes the object nearest a world point, if one is within reach. */
    public boolean eraseObjectNear(float worldX, float worldZ) {
        Entity target = objectNear(worldX, worldZ);
        if (target == null) {
            editorState.setStatusMessage("Nothing to erase there", false);
            return false;
        }
        return editorState.executeCommand(new DeleteEntityCommand(editorState, target.getId()));
    }
}
