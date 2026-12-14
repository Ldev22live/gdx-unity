package io.github.ldev22live.gdxunity.editor.core.convert;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.convert.ConversionRecord.Item;
import io.github.ldev22live.gdxunity.editor.core.convert.ConversionRecord.Outcome;
import io.github.ldev22live.gdxunity.editor.core.convert.ModelSpriteBaker.Clip;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.render.components.CameraComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ParallaxLayerComponent;
import io.github.ldev22live.gdxunity.engine.render.components.SpriteAnimatorComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TextComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TilemapComponent;
import io.github.ldev22live.gdxunity.engine.render.play.Run2DMover;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.Transform;
import io.github.ldev22live.gdxunity.engine.scene.physics.BoxCollider2DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics.PhysicsUnits2D;
import io.github.ldev22live.gdxunity.engine.scene.physics.RigidBody2DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.BoxCollider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.CharacterController3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.PhysicsSystem3D;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayerComponent;
import io.github.ldev22live.gdxunity.engine.sprite.AutoTileRule;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteDocument;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteFile;
import io.github.ldev22live.gdxunity.engine.sprite.TileMapData;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Makes a native 2D Platformer scene from a 3D world (TD-119): a new scene, never a change to the source. The source's terrain
 * along the player's line becomes ground tiles with Box2D collision; its models become sprites drawn side-on from the models
 * themselves ({@link ModelSpriteBaker}); low solid obstacles become platforms; what stands near the player's line is scenery and
 * what stands behind it goes into two parallax background layers over hills drawn from the terrain's own rows; the player gets a
 * Rigid Body 2D, a box collider and an animated sprite with idle, run and jump tags. Everything it could not make, or chose to
 * leave out, is in the {@link ConversionRecord} with the reason.
 *
 * <p>Units: one source unit (a centimetre) is {@value #PIXELS_PER_SOURCE_UNIT} 2D pixels, and every sprite pixel shows
 * {@value #PIXELS_PER_SPRITE_PIXEL} 2D pixels, so all the art has the same pixel size.
 */
public final class PlatformerConversion {
    /** 2D pixels per source world unit: a 1.8 m hero becomes 90 pixels, near the Platformer + 2D tuning. */
    public static final float PIXELS_PER_SOURCE_UNIT = 0.5f;
    /** 2D pixels per sprite pixel, for every sprite the conversion makes. */
    public static final int PIXELS_PER_SPRITE_PIXEL = 2;
    /** Source units each baked sprite pixel shows. */
    public static final float SOURCE_UNITS_PER_SPRITE_PIXEL = PIXELS_PER_SPRITE_PIXEL / PIXELS_PER_SOURCE_UNIT;
    /** Side of a ground tile in 2D pixels. */
    public static final float TILE_SIZE = GeneratedArt.TILE_PIXELS * PIXELS_PER_SPRITE_PIXEL;
    /** How far in front of or behind the player's line (source units) a thing still stands on the line. */
    public static final float PLAY_BAND = 350f;
    /** Depth behind the play band (source units) up to which things go into the near background layer; deeper is far. */
    public static final float NEAR_LAYER_DEPTH = 1500f;
    /** Tiles of ground under the lowest point of the line: more than half the view, so the camera never sees under it. */
    public static final int GROUND_DEPTH_TILES = 10;
    /** Tiles the walls at both ends of the level rise above the highest ground, so the player cannot run off it. */
    public static final int WALL_TILES = 8;
    /** Height of the 2D camera's view in pixels. */
    public static final float VIEW_HEIGHT = 540f;
    /** Width the backdrop is made to cover around the view: wide screens up to 21:9 with room to spare. */
    public static final float VIEW_WIDTH_COVERED = 1400f;
    /**
     * Share of the highest jump an obstacle may be drawn and still be a platform; taller ones are scenery. Well under the full
     * jump, so a platform is an easy hop (a rock), not something only just reached at the top of a jump (a tree).
     */
    public static final float PLATFORM_JUMP_SHARE = 0.6f;
    /** Colour of the sky at the top of the screen. */
    public static final int SKY_TOP = 0x5FA8E8FF;
    /** Colour of the sky at the horizon, and the haze far layers fade toward. */
    public static final int SKY_HAZE = 0xD2EAF6FF;
    /** Seen from -x: a model facing +z shows in profile facing right (see {@code ModelPreview.renderSide}). */
    public static final float SIDE_YAW = -90f;

    /** A parallax background layer. */
    private record Layer(String name, float factor, float scale, float tint, float lift, float depth) {
    }

    /** Behind the line: half the camera's travel, three quarters of the size, a little haze. */
    private static final Layer NEAR = new Layer("near", 0.5f, 0.75f, 0.3f, 50f, PLAY_BAND + NEAR_LAYER_DEPTH / 2f);
    /** Far behind: most of the camera's travel, about half the size, more haze. */
    private static final Layer FAR = new Layer("far", 0.8f, 0.55f, 0.55f, 130f, PLAY_BAND + NEAR_LAYER_DEPTH * 1.5f);

    /** Tag of a sprite drawn in the model's rest pose. */
    public static final String TAG_STILL = "still";
    /** One frame in the rest pose. */
    private static final List<Clip> STILL = List.of(new Clip(TAG_STILL, null, 1, 180, 0f));
    /** Frames and pace of the player's tags. */
    private static final int IDLE_FRAMES = 4;
    private static final int IDLE_FRAME_MS = 180;
    private static final int RUN_FRAMES = 8;
    private static final int RUN_FRAME_MS = 80;
    private static final int SCENERY_IDLE_FRAMES = 4;
    /** Where in the run the stand-in jump pose is taken: legs apart. */
    private static final float JUMP_STAND_IN_AT = 0.25f;
    /** Room left between the player and the ground at the start, pixels. */
    private static final float START_CLEARANCE = 4f;
    /** Share of a sprite's opaque width a platform's collider is, so edges are forgiving. */
    private static final float PLATFORM_COLLIDER_WIDTH_SHARE = 0.9f;
    /** Share of the player's capsule width its 2D box is, so it fits between things as it looked. */
    private static final float PLAYER_BOX_WIDTH_SHARE = 0.9f;
    /** Steps an entity's own scale is rounded to, so similar sizes share a sprite. */
    private static final float SCALE_STEP = 0.1f;

    private final ModelSpriteBaker baker;
    private final TerrainLibrary terrains;

    /** The scene made and everything that goes with it. */
    public record Result(Scene scene, String scenePath, Map<String, SpriteDocument> sprites, ConversionRecord record) {
    }

    public PlatformerConversion(ModelSpriteBaker baker, TerrainLibrary terrains) {
        this.baker = Objects.requireNonNull(baker, "baker cannot be null");
        this.terrains = Objects.requireNonNull(terrains, "terrains cannot be null");
    }

    /** Why {@code source} cannot be made into a 2D Platformer, or empty when it can. */
    public Optional<String> refusal(Scene source) {
        Objects.requireNonNull(source, "source cannot be null");
        if (source.getGameMode() == GameMode.MODE_2D) {
            return Optional.of(source.getName() + " is already a 2D scene.");
        }
        if (findPlayer(source) == null) {
            return Optional.of(source.getName() + " has no player (Player component): the 2D game would have no one to run.");
        }
        Entity ground = findTerrain(source);
        if (ground == null) {
            return Optional.of(source.getName() + " has no terrain to make the 2D ground from.");
        }
        if (terrainOf(ground) == null) {
            return Optional.of("The terrain of " + source.getName() + " cannot be read: "
                + terrains.getError(ground.getComponent(TerrainComponent.class).getTerrainPath()));
        }
        return Optional.empty();
    }

    /**
     * Converts {@code source}.
     *
     * @param sourcePath   the source scene, relative to the project's assets
     * @param sourceSha256 the source file's SHA-256, for the record
     * @param folder       the folder the new scene and its sprites go in, relative to the project's assets (see
     *                     {@link ConversionWriter#freeFolder})
     * @throws IllegalStateException when {@link #refusal} has a reason
     * @throws IOException           when a model cannot be baked
     */
    public Result convert(Scene source, String sourcePath, String sourceSha256, String folder) throws IOException {
        Objects.requireNonNull(sourcePath, "sourcePath cannot be null");
        Objects.requireNonNull(sourceSha256, "sourceSha256 cannot be null");
        Objects.requireNonNull(folder, "folder cannot be null");
        Optional<String> refused = refusal(source);
        if (refused.isPresent()) {
            throw new IllegalStateException(refused.get());
        }
        return new Run(source, folder).convert(sourcePath, sourceSha256);
    }

    private static Entity findPlayer(Scene scene) {
        for (Entity entity : scene.getAllEntities()) {
            if (entity.getComponent(PlayerComponent.class) != null) {
                return entity;
            }
        }
        return null;
    }

    private static Entity findTerrain(Scene scene) {
        for (Entity entity : scene.getAllEntities()) {
            TerrainComponent terrain = entity.getComponent(TerrainComponent.class);
            if (terrain != null && !terrain.getTerrainPath().isEmpty()) {
                return entity;
            }
        }
        return null;
    }

    private Terrain terrainOf(Entity entity) {
        return terrains.get(entity.getComponent(TerrainComponent.class).getTerrainPath());
    }

    /** The highest a Platformer + 2D jump reaches, pixels: v² / 2g with Box2D's gravity in pixels, as it is while rising. */
    static float jumpReach() {
        float gravity = -PhysicsSystem3D.DEFAULT_GRAVITY.y * PhysicsUnits2D.PIXELS_PER_METER * GameGenres.PLATFORMER_2D_RISE_GRAVITY_SCALE;
        return GameGenres.PLATFORMER_2D_JUMP_SPEED * GameGenres.PLATFORMER_2D_JUMP_SPEED / (2f * gravity);
    }

    /** One conversion's working state. */
    private final class Run {
        private final Scene source;
        private final String folder;
        private final Scene target;
        private final Map<String, SpriteDocument> sprites = new LinkedHashMap<>();
        private final Map<String, List<String>> spriteSources = new LinkedHashMap<>();
        private final Map<String, ModelSpriteBaker.Result> bakes = new HashMap<>();
        /** Sprite name to the bake it holds, so two different bakes never share a file. */
        private final Map<String, String> bakeNames = new HashMap<>();
        private final List<Item> items = new ArrayList<>();
        private final Entity player;
        private final Entity terrainEntity;
        private final Terrain terrain;
        private final String terrainPath;
        private final float lineZ;
        private float levelLeft;
        private float levelWidth;
        private float mapBottom;
        private int[] surfaceTiles;
        private float levelCentre;

        Run(Scene source, String folder) {
            this.source = source;
            this.folder = folder.endsWith("/") ? folder.substring(0, folder.length() - 1) : folder;
            this.player = findPlayer(source);
            this.terrainEntity = findTerrain(source);
            this.terrain = terrainOf(terrainEntity);
            this.terrainPath = terrainEntity.getComponent(TerrainComponent.class).getTerrainPath();
            this.lineZ = player.getTransform().getWorldPosition().z;
            this.target = new Scene(source.getName() + " (2D Platformer)");
            target.setGameMode(GameMode.MODE_2D);
            target.setGameGenre(GameGenres.PLATFORMER);
        }

        Result convert(String sourcePath, String sourceSha256) throws IOException {
            buildGround();
            Entity camera = makeCamera();
            makeSky(camera);
            List<Entity> roots = new ArrayList<>(source.getRootEntities());
            Map<Layer, List<Entity>> background = new LinkedHashMap<>();
            background.put(FAR, new ArrayList<>());
            background.put(NEAR, new ArrayList<>());
            List<Entity> scenery = new ArrayList<>();
            List<Entity> platforms = new ArrayList<>();
            for (Entity root : roots) {
                classify(root, background, scenery, platforms);
            }
            for (Entity root : new ArrayList<>(platforms)) {
                BakedSprite still = bake(modelsOf(root).get(0), 1f, 0f, "", STILL);
                int[] box = opaqueBounds(still.result().sprite());
                float drawn = (box[3] - box[1] + 1) * PIXELS_PER_SPRITE_PIXEL;
                if (drawn > jumpReach() * PLATFORM_JUMP_SHARE) {
                    platforms.remove(root);
                    scenery.add(root);
                    items.add(new Item(root.getName(), Outcome.SCENERY, "Its collider is low, but it is drawn " + Math.round(drawn)
                        + " pixels high, too tall to jump onto: scenery on the player's line, without collision."));
                } else {
                    items.add(new Item(root.getName(), Outcome.PLATFORM, "A solid on the player's line at x " + Math.round(xOf(root))
                        + ", drawn " + Math.round(drawn) + " pixels high: low enough to jump onto."));
                }
            }
            for (Map.Entry<Layer, List<Entity>> layer : background.entrySet()) {
                makeHills(layer.getKey());
                for (Entity entity : sortedByX(layer.getValue())) {
                    for (Entity model : modelsOf(entity)) {
                        makeBackgroundSprite(entity, model, layer.getKey());
                    }
                }
            }
            makeGroundEntity();
            for (Entity entity : sortedByX(scenery)) {
                for (Entity model : modelsOf(entity)) {
                    makeScenerySprite(entity, model);
                }
            }
            makePlatforms(sortedByX(platforms));
            makePlayer();
            String scenePath = folder + "/" + fileStem(sourcePath) + "-platformer-2d.json";
            ConversionRecord record = new ConversionRecord(sourcePath, sourceSha256, GameGenres.PLATFORMER, "2d", scenePath, items,
                spriteSources);
            return new Result(target, scenePath, sprites, record);
        }

        // ---- ground ----

        private void buildGround() {
            Vector3 offset = terrainEntity.getTransform().getWorldPosition();
            float sourceTile = TILE_SIZE / PIXELS_PER_SOURCE_UNIT;
            int cols = Math.max(3, (int) Math.floor(terrain.getSizeX() / sourceTile));
            levelLeft = offset.x + terrain.xAt(0);
            levelWidth = cols * TILE_SIZE;
            levelCentre = levelLeft * PIXELS_PER_SOURCE_UNIT + levelWidth / 2f;
            float[] heights = new float[cols];
            float lowest = Float.MAX_VALUE;
            float localZ = Math.max(terrain.zAt(0), Math.min(-terrain.zAt(0), lineZ - offset.z));
            for (int c = 0; c < cols; c++) {
                float top = -Float.MAX_VALUE;
                boolean hole = true;
                for (float t : new float[] {0.15f, 0.5f, 0.85f}) {
                    float localX = levelLeft - offset.x + (c + t) * sourceTile;
                    float h = terrain.heightAt(localX, localZ);
                    if (!Float.isNaN(h) && !terrain.isHoleAt(localX, localZ)) {
                        top = Math.max(top, h + offset.y);
                        hole = false;
                    }
                }
                heights[c] = hole ? Float.NaN : top;
                if (!hole) {
                    lowest = Math.min(lowest, top);
                }
            }
            mapBottom = (lowest - GROUND_DEPTH_TILES * sourceTile) * PIXELS_PER_SOURCE_UNIT;
            surfaceTiles = new int[cols];
            for (int c = 0; c < cols; c++) {
                surfaceTiles[c] = Float.isNaN(heights[c]) ? 0
                    : Math.max(1, Math.round((heights[c] * PIXELS_PER_SOURCE_UNIT - mapBottom) / TILE_SIZE));
            }
            int highest = 0;
            for (int s : surfaceTiles) {
                highest = Math.max(highest, s);
            }
            surfaceTiles[0] = highest + WALL_TILES;
            surfaceTiles[cols - 1] = highest + WALL_TILES;
            items.add(new Item(terrainEntity.getName(), Outcome.CONVERTED, "Ground tiles along the player's line (z "
                + Math.round(lineZ) + "): " + cols + " columns of " + Math.round(TILE_SIZE) + "-pixel tiles with Box2D collision; "
                + "slopes became steps, holes became pits, and walls close both ends."));
        }

        private float groundTop(float x) {
            int c = (int) Math.floor((x - levelLeft * PIXELS_PER_SOURCE_UNIT) / TILE_SIZE);
            c = Math.max(1, Math.min(surfaceTiles.length - 2, c));
            return mapBottom + surfaceTiles[c] * TILE_SIZE;
        }

        private void makeGroundEntity() {
            int cols = surfaceTiles.length;
            int rows = 0;
            for (int s : surfaceTiles) {
                rows = Math.max(rows, s);
            }
            rows += 2;
            TileMapData map = new TileMapData(cols, rows);
            AutoTileRule rule = GeneratedArt.groundRule();
            map.putRule(rule);
            for (int t : rule.tiles()) {
                map.setSolid(t, true);
            }
            for (int c = 0; c < cols; c++) {
                for (int k = 0; k < surfaceTiles[c]; k++) {
                    map.paintAuto(0, c, rows - 1 - k, rule);
                }
            }
            String tilesPath = addSprite("ground-tiles", GeneratedArt.groundTiles(GeneratedArt.MEADOW), List.of(terrainPath));
            Entity ground = target.createEntity("Ground");
            ground.getTransform().setLocalPosition(levelLeft * PIXELS_PER_SOURCE_UNIT, mapBottom, 0f);
            TilemapComponent tiles = new TilemapComponent(new AssetReference(tilesPath));
            tiles.setTileSize(TILE_SIZE, TILE_SIZE);
            tiles.setCollides(true);
            tiles.setMap(map);
            ground.addComponent(tiles);
        }

        // ---- camera and backdrop ----

        private Entity makeCamera() {
            Entity camera = target.createEntity("Main Camera");
            Vector3 start = player.getTransform().getWorldPosition();
            float x = start.x * PIXELS_PER_SOURCE_UNIT;
            camera.getTransform().setLocalPosition(x, groundTop(x) + VIEW_HEIGHT / 4f, 0f);
            CameraComponent component = new CameraComponent(CameraComponent.Projection.ORTHOGRAPHIC);
            component.setOrthographicHeight(VIEW_HEIGHT);
            camera.addComponent(component);
            items.add(new Item(cameraName(), Outcome.CONVERTED, "An orthographic 2D camera " + Math.round(VIEW_HEIGHT)
                + " pixels high; Play's Platformer + 2D profile makes it follow the player."));
            return camera;
        }

        private String cameraName() {
            for (Entity entity : source.getAllEntities()) {
                if (entity.getComponent(CameraComponent.class) != null) {
                    return entity.getName();
                }
            }
            return "Camera";
        }

        private void makeSky(Entity camera) {
            String path = addSprite("sky", GeneratedArt.sky(SKY_TOP, SKY_HAZE), List.of());
            Vector3 at = camera.getTransform().getLocalPosition();
            Entity sky = target.createEntity("Sky");
            sky.getTransform().setLocalPosition(at.x, at.y, 0f);
            sky.addComponent(sprite(path, VIEW_WIDTH_COVERED * 2f, VIEW_HEIGHT * 1.5f, null));
            sky.addComponent(new ParallaxLayerComponent(1f, 1f, at.x, at.y));
        }

        private float layerWidth(Layer layer) {
            return levelWidth * (1f - layer.factor()) + 2f * VIEW_WIDTH_COVERED;
        }

        /** Where a source x shows in a layer that is narrower than the level (it moves less). */
        private float layerX(Layer layer, float sourceX) {
            return levelCentre + (sourceX * PIXELS_PER_SOURCE_UNIT - levelCentre) * layerWidth(layer) / levelWidth;
        }

        private float layerReferenceY() {
            return groundTop(levelCentre) + VIEW_HEIGHT / 4f;
        }

        private int[] hillHeights(Layer layer) {
            int width = Math.min(SpriteDocument.MAX_SIZE, Math.round(layerWidth(layer) / PIXELS_PER_SPRITE_PIXEL));
            Vector3 offset = terrainEntity.getTransform().getWorldPosition();
            float localZ = Math.max(terrain.zAt(0), Math.min(-terrain.zAt(0), lineZ - layer.depth() - offset.z));
            int[] heights = new int[width];
            for (int x = 0; x < width; x++) {
                // The layer's pixel x back to a source x across the terrain
                float sourceX = levelLeft + (x + 0.5f) / width * (levelWidth / PIXELS_PER_SOURCE_UNIT);
                float h = terrain.heightAt(sourceX - offset.x, localZ);
                float pixels = (Float.isNaN(h) ? 0f : (h + offset.y) * PIXELS_PER_SOURCE_UNIT - mapBottom) * layer.scale() + layer.lift();
                heights[x] = Math.max(1, Math.round(pixels / PIXELS_PER_SPRITE_PIXEL));
            }
            return heights;
        }

        private float hillTop(Layer layer, float layerPixelX) {
            int[] heights = hillHeights(layer);
            float left = levelCentre - layerWidth(layer) / 2f;
            int i = Math.max(0, Math.min(heights.length - 1, (int) ((layerPixelX - left) / PIXELS_PER_SPRITE_PIXEL)));
            return mapBottom + heights[i] * PIXELS_PER_SPRITE_PIXEL;
        }

        private void makeHills(Layer layer) {
            int[] heights = hillHeights(layer);
            int tallest = 1;
            for (int h : heights) {
                tallest = Math.max(tallest, h);
            }
            int fill = PixelArt.lerp(GeneratedArt.MEADOW.grassDark(), SKY_HAZE, layer.tint() + 0.15f);
            SpriteDocument hills = GeneratedArt.hills(heights, Math.min(SpriteDocument.MAX_SIZE, tallest + 2), fill);
            String path = addSprite("hills-" + layer.name(), hills, List.of(terrainPath));
            Entity entity = target.createEntity("Hills (" + layer.name() + ")");
            float width = hills.getWidth() * PIXELS_PER_SPRITE_PIXEL;
            float height = hills.getHeight() * PIXELS_PER_SPRITE_PIXEL;
            entity.getTransform().setLocalPosition(levelCentre, mapBottom + height / 2f, 0f);
            entity.addComponent(sprite(path, width, height, null));
            entity.addComponent(new ParallaxLayerComponent(layer.factor(), layer.factor(), levelCentre, layerReferenceY()));
        }

        // ---- sorting the source ----

        private void classify(Entity root, Map<Layer, List<Entity>> background, List<Entity> scenery, List<Entity> platforms) {
            if (root == player || root == terrainEntity) {
                return;
            }
            List<Entity> models = modelsOf(root);
            if (models.isEmpty()) {
                omitNonVisual(root);
                return;
            }
            float depth = root.getTransform().getWorldPosition().z - lineZ;
            BoxCollider3DComponent collider = colliderOf(root);
            String behaviour = hasNpcBehaviour(root) ? " Its NPC behaviour walks on 3D navigation, which a 2D level has not: "
                + "it stands in place." : "";
            if (collider != null && colliderHeight(root, collider) * PIXELS_PER_SOURCE_UNIT <= jumpReach() * PLATFORM_JUMP_SHARE) {
                // Decided once its sprite is drawn: a tree's trunk collider is low, but the tree is not something to stand on
                platforms.add(root);
            } else if (Math.abs(depth) <= PLAY_BAND) {
                scenery.add(root);
                items.add(new Item(root.getName(), Outcome.SCENERY, (collider != null ? "Too tall to jump onto, so scenery: "
                    : "") + "drawn on the player's line, behind the player, without collision." + behaviour));
            } else if (depth < 0f) {
                Layer layer = -depth <= PLAY_BAND + NEAR_LAYER_DEPTH ? NEAR : FAR;
                background.get(layer).add(root);
                items.add(new Item(root.getName(), Outcome.BACKGROUND, "Behind the line by " + Math.round(-depth)
                    + ": the " + layer.name() + " parallax layer." + behaviour));
            } else {
                items.add(new Item(root.getName(), Outcome.OMITTED, "In front of the player's line by " + Math.round(depth)
                    + ": in a side view it would stand in front of the player and hide it."));
            }
        }

        private void omitNonVisual(Entity root) {
            String kind = root.getAllComponents().stream().map(c -> c.getClass().getSimpleName()).toList().toString();
            if (root.getComponent(CameraComponent.class) != null) {
                return;
            }
            String reason;
            if (root.getComponent(TextComponent.class) != null) {
                reason = "On-screen text written for the source genre's keys; the 2D game's keys are A/D (or the arrows) and Space.";
            } else if (kind.contains("Light") || kind.contains("Atmosphere") || kind.contains("ToneMapping")) {
                reason = "3D lighting and sky: sprites are not lit; the generated sky gradient stands in.";
            } else {
                reason = "Nothing to draw in 2D (" + kind + ").";
            }
            items.add(new Item(root.getName(), Outcome.OMITTED, reason));
        }

        private boolean hasNpcBehaviour(Entity root) {
            for (Entity entity : subtree(root)) {
                for (Component component : entity.getAllComponents()) {
                    if (component.getClass().getSimpleName().startsWith("NpcBehaviour")) {
                        return true;
                    }
                }
            }
            return false;
        }

        private BoxCollider3DComponent colliderOf(Entity root) {
            for (Entity entity : subtree(root)) {
                BoxCollider3DComponent collider = entity.getComponent(BoxCollider3DComponent.class);
                if (collider != null && collider.isEnabled() && !collider.isTrigger()) {
                    return collider;
                }
            }
            return null;
        }

        private float colliderHeight(Entity root, BoxCollider3DComponent collider) {
            return collider.getSize().y * Math.abs(collider.getEntity().getTransform().getWorldScale().y);
        }

        private float xOf(Entity entity) {
            return entity.getTransform().getWorldPosition().x;
        }

        private List<Entity> sortedByX(List<Entity> entities) {
            List<Entity> sorted = new ArrayList<>(entities);
            sorted.sort(Comparator.comparingDouble(this::xOf));
            return sorted;
        }

        // ---- sprites ----

        private SpriteAnimatorComponent sprite(String path, float width, float height, String tag) {
            SpriteAnimatorComponent sprite = new SpriteAnimatorComponent(new AssetReference(path));
            sprite.setWidth(width);
            sprite.setHeight(height);
            sprite.setCentered(true);
            sprite.setLoop(true);
            sprite.setPlayOnStart(true);
            sprite.setTag(tag);
            return sprite;
        }

        private String addSprite(String name, SpriteDocument doc, List<String> from) {
            String path = folder + "/sprites/" + name + ".sprite";
            sprites.put(path, doc);
            spriteSources.put(path, from);
            return path;
        }

        private float scaleOf(Entity model) {
            ModelComponent component = model.getComponent(ModelComponent.class);
            float size = Math.max(SCALE_STEP, Math.round(Math.abs(model.getTransform().getWorldScale().y) / SCALE_STEP) * SCALE_STEP);
            return component.getImportScale() * size;
        }

        /** Bakes (once per model, size, layer and clips) and records the sprite. */
        private BakedSprite bake(Entity model, float layerScale, float tint, String layerName, List<Clip> clips) throws IOException {
            ModelComponent component = model.getComponent(ModelComponent.class);
            float scale = scaleOf(model) * layerScale;
            String key = component.getModelPath() + "|" + scale + "|" + layerName + "|" + clips;
            String name = slug(fileStem(component.getModelPath())) + "-" + String.format(Locale.ROOT, "%.2f", scale).replace('.', '_')
                + (layerName.isEmpty() ? "" : "-" + layerName);
            ModelSpriteBaker.Result baked = bakes.get(key);
            if (baked == null) {
                baked = baker.bake(new ModelSpriteBaker.Request(component.getModelPath(), scale, SOURCE_UNITS_PER_SPRITE_PIXEL,
                    SIDE_YAW, clips));
                if (tint > 0f) {
                    SpriteDocument hazed = copy(baked.sprite());
                    for (int f = 0; f < hazed.getFrameCount(); f++) {
                        int[] cel = hazed.copyCel(0, f);
                        PixelArt.tint(cel, SKY_HAZE, tint);
                        hazed.setCel(0, f, cel);
                    }
                    baked = new ModelSpriteBaker.Result(hazed, baked.footRow(), baked.worldUnitsPerPixel());
                }
                bakes.put(key, baked);
            }
            String taken = bakeNames.putIfAbsent(name, key);
            for (int n = 2; taken != null && !taken.equals(key); n++) {
                String numbered = name + "-" + n;
                taken = bakeNames.putIfAbsent(numbered, key);
                if (taken == null || taken.equals(key)) {
                    name = numbered;
                }
            }
            String path = addSprite(name, baked.sprite(), List.of(component.getModelPath()));
            return new BakedSprite(path, baked);
        }

        private record BakedSprite(String path, ModelSpriteBaker.Result result) {
            float width() {
                return result.sprite().getWidth() * PIXELS_PER_SPRITE_PIXEL;
            }

            float height() {
                return result.sprite().getHeight() * PIXELS_PER_SPRITE_PIXEL;
            }

            /** Centre y that puts the model's lowest point on {@code ground}. */
            float centreOn(float ground) {
                return ground + height() / 2f - result.footRow() * PIXELS_PER_SPRITE_PIXEL;
            }
        }

        private List<Clip> stillOrIdle(Entity model, int frames) throws IOException {
            ModelComponent component = model.getComponent(ModelComponent.class);
            String idle = findAnimation(component.getModelPath(), "Idle");
            if (idle != null) {
                return List.of(new Clip(Run2DMover.TAG_IDLE, idle, frames,
                    IDLE_FRAME_MS, 0f));
            }
            return STILL;
        }

        private String findAnimation(String modelPath, String wanted) throws IOException {
            for (String name : baker.animationNames(modelPath)) {
                if (name.equalsIgnoreCase(wanted)) {
                    return name;
                }
            }
            return null;
        }

        private void makeBackgroundSprite(Entity root, Entity model, Layer layer) throws IOException {
            BakedSprite baked = bake(model, layer.scale(), layer.tint(), layer.name(), stillOrIdle(model, 1));
            float x = layerX(layer, model.getTransform().getWorldPosition().x);
            Entity entity = target.createEntity(root.getName() + " (" + layer.name() + ")");
            entity.getTransform().setLocalPosition(x, baked.centreOn(hillTop(layer, x)), 0f);
            entity.addComponent(sprite(baked.path(), baked.width(), baked.height(), baked.result().sprite().getTags().isEmpty() ? null
                : baked.result().sprite().getTags().get(0).name()));
            entity.addComponent(new ParallaxLayerComponent(layer.factor(), layer.factor(), levelCentre, layerReferenceY()));
        }

        private void makeScenerySprite(Entity root, Entity model) throws IOException {
            BakedSprite baked = bake(model, 1f, 0f, "", stillOrIdle(model, SCENERY_IDLE_FRAMES));
            float x = model.getTransform().getWorldPosition().x * PIXELS_PER_SOURCE_UNIT;
            Entity entity = target.createEntity(root.getName());
            entity.getTransform().setLocalPosition(x, baked.centreOn(groundTop(x)), 0f);
            entity.addComponent(sprite(baked.path(), baked.width(), baked.height(), baked.result().sprite().getTags().get(0).name()));
        }

        private void makePlatforms(List<Entity> roots) throws IOException {
            List<float[]> placed = new ArrayList<>();
            for (Entity root : roots) {
                Entity model = modelsOf(root).get(0);
                BakedSprite baked = bake(model, 1f, 0f, "", STILL);
                int[] box = opaqueBounds(baked.result().sprite());
                float width = (box[2] - box[0] + 1) * PIXELS_PER_SPRITE_PIXEL;
                float height = (box[3] - box[1] + 1) * PIXELS_PER_SPRITE_PIXEL;
                float x = model.getTransform().getWorldPosition().x * PIXELS_PER_SOURCE_UNIT;
                float base = groundTop(x);
                for (float[] other : placed) {
                    if (Math.abs(other[0] - x) < (other[1] + width) / 2f) {
                        base = Math.max(base, other[2]);
                    }
                }
                Entity entity = target.createEntity(root.getName());
                float centreY = baked.centreOn(base);
                entity.getTransform().setLocalPosition(x, centreY, 0f);
                entity.addComponent(sprite(baked.path(), baked.width(), baked.height(), TAG_STILL));
                entity.addComponent(new RigidBody2DComponent(RigidBody2DComponent.BodyType.STATIC));
                // The collider covers the drawn pixels: what the player sees is what it stands on
                float spriteBottom = centreY - baked.height() / 2f;
                float boxCentreY = spriteBottom + (baked.result().sprite().getHeight() - 1 - box[3]) * PIXELS_PER_SPRITE_PIXEL
                    + height / 2f;
                float boxCentreX = x - baked.width() / 2f + box[0] * PIXELS_PER_SPRITE_PIXEL + width / 2f;
                entity.addComponent(new BoxCollider2DComponent(width * PLATFORM_COLLIDER_WIDTH_SHARE, height,
                    new Vector2(boxCentreX - x, boxCentreY - centreY)));
                placed.add(new float[] {x, width, boxCentreY + height / 2f});
            }
        }

        private void makePlayer() throws IOException {
            Entity look = modelsOf(player).isEmpty() ? null : modelsOf(player).get(0);
            Entity hero = target.createEntity(player.getName());
            float x = player.getTransform().getWorldPosition().x * PIXELS_PER_SOURCE_UNIT;
            CharacterController3DComponent capsule = player.getComponent(CharacterController3DComponent.class);
            float height = (capsule != null ? capsule.getTotalHeight() : 180f) * PIXELS_PER_SOURCE_UNIT;
            float width = (capsule != null ? capsule.getRadius() * 2f : 60f) * PIXELS_PER_SOURCE_UNIT * PLAYER_BOX_WIDTH_SHARE;
            if (look == null) {
                items.add(new Item(player.getName(), Outcome.MISSING, "The player has no model to draw a sprite from; it is shown "
                    + "as its collision box only."));
            } else {
                String modelPath = look.getComponent(ModelComponent.class).getModelPath();
                List<Clip> clips = new ArrayList<>();
                String idle = findAnimation(modelPath, "Idle");
                String run = findAnimation(modelPath, "Run");
                if (run == null) {
                    run = findAnimation(modelPath, "Walk");
                }
                String jump = findAnimation(modelPath, "Jump");
                clips.add(new Clip(Run2DMover.TAG_IDLE, idle, idle != null
                    ? IDLE_FRAMES : 1, IDLE_FRAME_MS, 0f));
                if (run != null) {
                    clips.add(new Clip(Run2DMover.TAG_RUN, run, RUN_FRAMES,
                        RUN_FRAME_MS, 0f));
                }
                if (jump != null) {
                    clips.add(new Clip(Run2DMover.TAG_JUMP, jump, 1, RUN_FRAME_MS,
                        0.3f));
                } else {
                    String standIn = run != null ? run : idle;
                    clips.add(new Clip(Run2DMover.TAG_JUMP, standIn, 1, RUN_FRAME_MS,
                        JUMP_STAND_IN_AT));
                    items.add(new Item(player.getName() + ": jump animation", Outcome.MISSING, "The model " + modelPath + " has no "
                        + "Jump animation" + (standIn != null ? "; the jump tag holds one frame of " + standIn + " instead" : "")
                        + ". Make or import a jump to replace it."));
                }
                if (idle == null) {
                    items.add(new Item(player.getName() + ": idle animation", Outcome.MISSING, "The model has no Idle animation; "
                        + "the idle tag is its rest pose."));
                }
                BakedSprite baked = bake(look, 1f, 0f, "", clips);
                hero.addComponent(sprite(baked.path(), baked.width(), baked.height(),
                    Run2DMover.TAG_IDLE));
                // The collider's bottom is where the model's feet are drawn
                float feet = -baked.height() / 2f + baked.result().footRow() * PIXELS_PER_SPRITE_PIXEL;
                hero.addComponent(new RigidBody2DComponent(RigidBody2DComponent.BodyType.DYNAMIC));
                hero.addComponent(new BoxCollider2DComponent(width, height, new Vector2(0f, feet + height / 2f)));
                hero.getTransform().setLocalPosition(x, groundTop(x) - feet + START_CLEARANCE, 0f);
                hero.addComponent(new PlayerComponent());
                items.add(new Item(player.getName(), Outcome.CONVERTED, "Sprite drawn from " + modelPath + " with tags idle, run "
                    + "and jump; Rigid Body 2D (dynamic) and a " + Math.round(width) + " by " + Math.round(height) + " box "
                    + "collider; Play runs it with Platformer + 2D (A/D or the arrows, Space)."));
                return;
            }
            hero.addComponent(new RigidBody2DComponent(RigidBody2DComponent.BodyType.DYNAMIC));
            hero.addComponent(new BoxCollider2DComponent(width, height));
            hero.getTransform().setLocalPosition(x, groundTop(x) + height / 2f + START_CLEARANCE, 0f);
            hero.addComponent(new PlayerComponent());
        }

        // ---- helpers ----

        private List<Entity> subtree(Entity root) {
            List<Entity> all = new ArrayList<>();
            List<Transform> queue = new ArrayList<>(List.of(root.getTransform()));
            while (!queue.isEmpty()) {
                Transform t = queue.remove(0);
                all.add(t.getEntity());
                queue.addAll(t.getChildren());
            }
            return all;
        }

        private List<Entity> modelsOf(Entity root) {
            List<Entity> models = new ArrayList<>();
            for (Entity entity : subtree(root)) {
                ModelComponent model = entity.getComponent(ModelComponent.class);
                if (model != null && model.isEnabled() && model.getModelPath() != null && !model.getModelPath().isEmpty()) {
                    models.add(entity);
                }
            }
            return models;
        }
    }

    /** The opaque pixels' bounds in frame 0: left, top, right, bottom (inclusive, rows from the top). */
    static int[] opaqueBounds(SpriteDocument doc) {
        int[] px = doc.flatten(0);
        int left = doc.getWidth();
        int top = doc.getHeight();
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < doc.getHeight(); y++) {
            for (int x = 0; x < doc.getWidth(); x++) {
                if ((px[y * doc.getWidth() + x] & 0xFF) != 0) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < 0) {
            return new int[] {0, 0, doc.getWidth() - 1, doc.getHeight() - 1};
        }
        return new int[] {left, top, right, bottom};
    }

    private static SpriteDocument copy(SpriteDocument doc) {
        try {
            return SpriteFile.read(SpriteFile.write(doc));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot copy a sprite: " + e.getMessage(), e);
        }
    }

    static String fileStem(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    static String slug(String text) {
        String slug = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return slug.isEmpty() ? "model" : slug;
    }
}
