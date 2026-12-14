package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.convert.ConversionRecord;
import io.github.ldev22live.gdxunity.editor.core.convert.PlatformerConversion;
import io.github.ldev22live.gdxunity.editor.core.convert.ConversionWriter;
import io.github.ldev22live.gdxunity.editor.core.convert.GenreConversionService;
import io.github.ldev22live.gdxunity.editor.core.convert.ModelSpriteBaker;
import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateGallery;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateProject;
import io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.NoDialogs;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.ColliderGeometry;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.render.camera.GameCameraRig;
import io.github.ldev22live.gdxunity.engine.render.components.CameraComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ParallaxLayerComponent;
import io.github.ldev22live.gdxunity.engine.render.components.SpriteAnimatorComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TilemapComponent;
import io.github.ldev22live.gdxunity.engine.render.play.GroundWalkMover;
import io.github.ldev22live.gdxunity.engine.render.play.PlaneRunMover;
import io.github.ldev22live.gdxunity.engine.render.play.Run2DMover;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.physics.RigidBody2DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.Collider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.InputAction;
import io.github.ldev22live.gdxunity.engine.scene.play.InputMapping;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteDocument;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteFile;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteTag;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import static io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.FRAME;
import static io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.newEditor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TD-119, the owner's Tests A to D on the Action RPG Valley sample: converted to 2D Platformer it is a new, native 2D scene (Box2D,
 * sprites, a tile map, an orthographic camera, parallax layers, no 3D model, collider or physics) in which the hero runs, jumps,
 * lands and changes animation; the original opens again unchanged and plays as 3D Action RPG; and the same original tests as
 * 2.5D. Model baking needs GL, so a {@link BoxBaker} stands in for it here; the editor's own baker is checked with screenshots.
 */
class GenreConversionAcceptanceTest {
    private static final File ASSETS = new File("../assets");
    private static final String SAMPLE = "samples/action-rpg-valley-3d.json";
    private static final String HERO = "Hero";
    /** The sample's hero model since TD-121, with its 12 clips. */
    private static final String KNIGHT = "thirdparty/kaykit/adventurers-animated/Knight.glb";
    private static final List<String> KNIGHT_CLIPS = List.of("Idle", "Walk", "Run", "Jump", "Fall", "Land", "Attack", "Block", "Shoot",
        "Interact", "Hit", "Death");
    /** A character model without a jump: the sample's hero before TD-121. */
    private static final String JUMPLESS = "thirdparty/gobkit/human010-pack/BloodironKnight.glb";
    private static final int SETTLE_FRAMES = 60;
    private static final int HOLD_FRAMES = 40;
    /** Smallest move that counts as moving, pixels. */
    private static final float MOVED = 20f;

    @TempDir
    Path temp;

    private static Input previousInput;
    private final Set<Integer> held = new HashSet<>();

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
        previousInput = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> method.getReturnType() == boolean.class ? false
                : method.getReturnType() == int.class ? 0
                : method.getReturnType() == float.class ? 0f
                : method.getReturnType() == long.class ? 0L : null);
    }

    @AfterAll
    static void restoreInput() {
        Gdx.input = previousInput;
    }

    @Test
    void shouldConvertTheActionRpgSampleIntoANative2DPlatformerAndOpenTheUnchangedOriginalAgain() throws Exception {
        EditorState editor = newEditor();
        TemplateGallery.Choice valley = TemplateGallery.samples(ASSETS).stream().filter(c -> SAMPLE.equals(c.scene())).findFirst()
            .orElseThrow(() -> new AssertionError("the gallery offers the Action RPG Valley sample"));
        TemplateProject.Result made = TemplateGallery.create(valley, ASSETS, temp.resolve("projects").toFile(), "Valley",
            editor.getSerializer());
        File root = made.folder();
        File sceneFile = new File(root, made.startScene());
        SceneFileController files = new SceneFileController(editor, new NoDialogs(), root);
        assertTrue(files.openFile(sceneFile), editor.getStatusMessage());
        Map<String, String> before = checksums(root);
        TerrainLibrary terrains = new TerrainLibrary(AssetSource.directory(root));
        BoxBaker baker = new BoxBaker();
        GenreConversionService service = new GenreConversionService(editor, files, root, terrains, baker);
        assertTrue(service.canConvert());
        assertFalse(service.canOpenOriginal(), "the sample was not made by a conversion");

        // Test A: 3D Action RPG -> 2D Platformer
        File converted = service.convertToPlatformer2D().orElseThrow(() -> new AssertionError(editor.getStatusMessage()));
        assertTrue(editor.getStatusMessage().startsWith("Made a 2D Platformer version in converted/"), editor.getStatusMessage());
        assertEquals(converted, files.getSourceFile(), "the new scene is open");
        Scene scene = editor.getActiveScene();
        assertEquals(GameMode.MODE_2D, scene.getGameMode());
        assertEquals(GameGenres.PLATFORMER, scene.getGameGenre());
        assertNull(scene.getPlayAs());
        assertEquals(0, count(scene, ModelComponent.class), "no 3D model is drawn in the 2D game");
        assertEquals(0, count(scene, Collider3DComponent.class), "no 3D collider");
        assertEquals(0, count(scene, TerrainComponent.class), "no 3D terrain");
        assertEquals(1, count(scene, TilemapComponent.class), "the ground is a tile map");
        assertTrue(scene.findEntityByName("Ground").getComponent(TilemapComponent.class).isCollides());
        assertTrue(count(scene, ParallaxLayerComponent.class) >= 3, "sky and two background layers scroll at their own pace");
        assertTrue(count(scene, RigidBody2DComponent.class) >= 2, "the player and at least one platform have 2D bodies");
        assertEquals(CameraComponent.Projection.ORTHOGRAPHIC, GameCameraRig.findActiveCamera(scene).getProjection());
        Entity heroEntity = scene.findEntityByName(HERO);
        SpriteAnimatorComponent heroSprite = heroEntity.getComponent(SpriteAnimatorComponent.class);
        assertNotNull(heroSprite, "the hero is a sprite");
        assertTrue(baker.requests.stream().anyMatch(r -> r.modelPath().endsWith(KNIGHT)),
            "the hero's sprite is drawn from the hero's own model");

        ConversionRecord record = ConversionWriter.recordOf(converted).orElseThrow();
        assertEquals(made.startScene(), record.source());
        assertEquals(ConversionWriter.sha256(sceneFile.toPath()), record.sourceSha256());
        assertFalse(record.itemsWith(ConversionRecord.Outcome.PLATFORM).isEmpty(), "low obstacles became platforms");
        assertFalse(record.itemsWith(ConversionRecord.Outcome.BACKGROUND).isEmpty(), "what stood behind is in the background");
        assertFalse(record.itemsWith(ConversionRecord.Outcome.MISSING).stream().anyMatch(i -> i.detail().contains("no Jump animation")),
            "the KayKit knight jumps with its own clip (TD-121): " + record.itemsWith(ConversionRecord.Outcome.MISSING));
        assertTrue(record.itemsWith(ConversionRecord.Outcome.OMITTED).stream().anyMatch(i -> i.name().equals("Help Text")),
            "the Action RPG key help is left out, with the reason");
        for (String sprite : record.sprites().keySet()) {
            assertTrue(new File(root, sprite).isFile(), sprite);
        }

        // ... and it plays as a 2D platformer
        giveTerrain(scene, root);
        PlayModeController play = new PlayModeController(editor);
        editor.setPlayModeController(play);
        play.getProfileStep().setInput(held::contains);
        assertTrue(play.play(), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().startsWith("Playing as Platformer / Side-scroller + 2D."), editor.getStatusMessage());
        Scene runtime = play.getRuntimeScene();
        loadSprites(runtime, root);
        assertNull(runtime.getPhysics3D(), "no 3D physics runs");
        assertNotNull(runtime.getPhysics2D(), "Box2D runs");
        assertEquals(1, count(runtime, Run2DMover.class));
        assertEquals(0, count(runtime, GroundWalkMover.class) + count(runtime, PlaneRunMover.class));
        SpriteAnimatorComponent sprite = runtime.findEntityByName(HERO).getComponent(SpriteAnimatorComponent.class);
        Vector3 start = settle(play);
        assertEquals(Run2DMover.TAG_IDLE, sprite.getCurrentTag(), "standing: idle");
        Vector3 ran = hold(play, InputAction.MOVE_RIGHT, sprite, Run2DMover.TAG_RUN);
        assertTrue(ran.x - start.x > MOVED, "D runs right: " + start + " -> " + ran);
        assertFalse(sprite.isFlipX(), "facing right");
        Vector3 back = hold(play, InputAction.MOVE_LEFT, sprite, Run2DMover.TAG_RUN);
        assertTrue(ran.x - back.x > MOVED, "A runs left: " + ran + " -> " + back);
        assertTrue(sprite.isFlipX(), "facing left");
        float ground = settle(play).y;
        held.add(InputMapping.defaults().keysOf(InputAction.JUMP)[0]);
        float top = ground;
        boolean jumpTag = false;
        for (int i = 0; i < HOLD_FRAMES / 2; i++) {
            play.update(FRAME);
            top = Math.max(top, position(runtime).y);
            jumpTag |= Run2DMover.TAG_JUMP.equals(sprite.getCurrentTag());
        }
        held.clear();
        assertTrue(top - ground > MOVED * 2, "Space jumps: from " + ground + " to " + top);
        assertTrue(jumpTag, "in the air: the jump tag");
        assertEquals(ground, settle(play).y, 2f, "lands on the ground tiles again");
        // The sky stays on screen while the camera follows; the far layer lags behind the camera
        Entity camera = GameCameraRig.findActiveCamera(runtime).getEntity();
        Vector3 view = camera.getTransform().getWorldPosition();
        Vector3 sky = runtime.findEntityByName("Sky").getTransform().getWorldPosition();
        ParallaxLayerComponent skyLayer = runtime.findEntityByName("Sky").getComponent(ParallaxLayerComponent.class);
        assertEquals(view.x - skyLayer.getReferenceX(), sky.x - authoredX(scene, "Sky"), 1f, "the sky follows the camera");
        play.stop();
        assertEquals(GameMode.MODE_2D, editor.getActiveScene().getGameMode());

        // Tests B and D: back to the original, which is the same file and plays as 3D Action RPG
        assertTrue(service.canOpenOriginal());
        assertTrue(service.openOriginal(), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().endsWith("the same file that was converted."), editor.getStatusMessage());
        assertEquals(sceneFile, files.getSourceFile());
        Scene original = editor.getActiveScene();
        assertEquals(GameGenres.ACTION_RPG, original.getGameGenre());
        assertEquals(GameMode.MODE_3D, original.getGameMode());
        giveTerrain(original, root);
        assertTrue(play.play(), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().startsWith("Playing as Action RPG + 3D."), editor.getStatusMessage());
        assertEquals(1, count(play.getRuntimeScene(), GroundWalkMover.class));
        play.stop();

        // Test C: the original tested as 2.5D, a side view of its own 3D world
        assertTrue(editor.setPlayAs(new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_2_5D)));
        giveTerrain(editor.getActiveScene(), root);
        assertTrue(play.play(), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().contains("Platformer / Side-scroller + 2.5D"), editor.getStatusMessage());
        assertEquals(1, count(play.getRuntimeScene(), PlaneRunMover.class));
        play.stop();
        assertTrue(editor.setPlayAs(null));

        // Nothing that was there before was changed or removed; everything new is under converted/
        Map<String, String> after = checksums(root);
        for (Map.Entry<String, String> file : before.entrySet()) {
            assertEquals(file.getValue(), after.get(file.getKey()), "unchanged: " + file.getKey());
        }
        for (String added : after.keySet()) {
            assertTrue(before.containsKey(added) || added.startsWith(ConversionWriter.CONVERTED_FOLDER + "/"), "new file " + added);
        }

        // A second conversion goes into a new folder; the first one stays
        assertTrue(files.openFile(sceneFile));
        File second = service.convertToPlatformer2D().orElseThrow(() -> new AssertionError(editor.getStatusMessage()));
        assertNotEquals(converted.getParentFile(), second.getParentFile());
        assertTrue(converted.isFile());
    }

    /** Nothing is substituted silently: a player model without a jump is reported, and one frame of its run stands in. */
    @Test
    void shouldRecordAMissingJumpAndItsStandInWhenThePlayersModelHasNone() throws Exception {
        Scene source = newEditor().getSerializer().fromJson(Files.readString(new File(ASSETS, SAMPLE).toPath(), StandardCharsets.UTF_8));
        Entity hero = source.findEntityByName(HERO);
        ModelComponent look = hero.getTransform().getChildren().stream().map(t -> t.getEntity().getComponent(ModelComponent.class))
            .filter(Objects::nonNull).findFirst().orElseThrow();
        look.setModelPath(JUMPLESS);
        BoxBaker baker = new BoxBaker();

        PlatformerConversion.Result result = new PlatformerConversion(baker, new TerrainLibrary(AssetSource.directory(ASSETS)))
            .convert(source, SAMPLE, "0".repeat(64), ConversionWriter.CONVERTED_FOLDER + "/jumpless");

        List<ConversionRecord.Item> missing = result.record().itemsWith(ConversionRecord.Outcome.MISSING);
        assertTrue(missing.stream().anyMatch(i -> i.detail().contains("no Jump animation") && i.detail().contains("one frame of Run")),
            "the record says the jump is missing and what stands in: " + missing);
    }

    /** Stands in for the GL baker: a box the size of no model, one frame per clip frame, the tags as asked. */
    static final class BoxBaker implements ModelSpriteBaker {
        private static final int WIDTH = 12;
        private static final int HEIGHT = 24;
        final List<Request> requests = new ArrayList<>();

        @Override
        public Result bake(Request request) {
            requests.add(request);
            SpriteDocument doc = new SpriteDocument(WIDTH, HEIGHT);
            List<SpriteTag> tags = new ArrayList<>();
            int frame = 0;
            for (Clip clip : request.clips()) {
                int first = frame;
                for (int i = 0; i < clip.frames(); i++) {
                    if (frame > 0) {
                        doc.insertFrame(frame, -1);
                    }
                    for (int y = 0; y < HEIGHT; y++) {
                        for (int x = 0; x < WIDTH; x++) {
                            doc.setPixel(0, frame, x, y, 0x808080FF);
                        }
                    }
                    frame++;
                }
                tags.add(new SpriteTag(clip.tag(), first, frame - 1, SpriteTag.Direction.FORWARD));
            }
            doc.setTags(tags);
            return new Result(doc, 0, request.worldUnitsPerPixel());
        }

        @Override
        public List<String> animationNames(String modelPath) {
            return modelPath.endsWith(KNIGHT) ? KNIGHT_CLIPS
                : modelPath.endsWith(JUMPLESS) ? List.of("Attack", "Idle", "Run", "Walk") : List.of();
        }
    }

    private static float authoredX(Scene authored, String name) {
        return authored.findEntityByName(name).getTransform().getLocalPosition().x;
    }

    /** What the editor's renderer does when it first draws a sprite: read its file. */
    private static void loadSprites(Scene scene, File root) throws IOException {
        for (Entity entity : scene.getAllEntities()) {
            SpriteAnimatorComponent sprite = entity.getComponent(SpriteAnimatorComponent.class);
            if (sprite != null) {
                sprite.setDocument(SpriteFile.read(Files.readString(new File(root, sprite.getAssetReference().getPath()).toPath(),
                    StandardCharsets.UTF_8)));
            }
        }
    }

    private static void giveTerrain(Scene scene, File root) {
        scene.setHeightFields(new TerrainHeightFields(new TerrainLibrary(AssetSource.directory(root))));
        scene.setColliderGeometry(new ColliderGeometry(null));
    }

    private Vector3 settle(PlayModeController play) {
        held.clear();
        for (int i = 0; i < SETTLE_FRAMES; i++) {
            play.update(FRAME);
            assertTrue(play.isPlaying(), "Play stopped");
        }
        return position(play.getRuntimeScene());
    }

    private Vector3 hold(PlayModeController play, InputAction action, SpriteAnimatorComponent sprite, String expectedTag) {
        held.add(InputMapping.defaults().keysOf(action)[0]);
        boolean tagged = false;
        for (int i = 0; i < HOLD_FRAMES; i++) {
            play.update(FRAME);
            tagged |= expectedTag.equals(sprite.getCurrentTag());
        }
        held.clear();
        assertTrue(tagged, "while " + action + ": the " + expectedTag + " tag");
        return position(play.getRuntimeScene());
    }

    private static Vector3 position(Scene scene) {
        return new Vector3(scene.findEntityByName(HERO).getTransform().getWorldPosition());
    }

    private static int count(Scene scene, Class<? extends Component> type) {
        int found = 0;
        for (Entity entity : scene.getAllEntities()) {
            found += entity.getComponents(type).size();
        }
        return found;
    }

    private static Map<String, String> checksums(File root) throws IOException {
        Map<String, String> sums = new TreeMap<>();
        try (Stream<Path> paths = Files.walk(root.toPath())) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                sums.put(root.toPath().relativize(path).toString().replace('\\', '/'), ConversionWriter.sha256(path));
            }
        }
        return sums;
    }
}
