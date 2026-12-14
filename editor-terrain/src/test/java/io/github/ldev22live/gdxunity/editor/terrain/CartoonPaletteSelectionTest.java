package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.core.asset.ThirdPartyManifest;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.ModelComponentSerializer;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.TerrainComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.Transform;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.serialization.BoxCollider3DComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.serialization.TerrainCollider3DComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.prefab.PrefabInstanceComponent;
import io.github.ldev22live.gdxunity.engine.scene.prefab.PrefabInstanceComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CART-006: a character and a building of the cartoon asset library, chosen from the Characters and Buildings drawers, are placed
 * with the existing workflow, keep their model, clip and prefab link through save and reopen, and their files are copied into the
 * project once, however many are placed.
 */
class CartoonPaletteSelectionTest {
    private static final File SHIPPED = new File("../assets");
    private static final String KNIGHT = LevelSession.CHARACTER_FOLDER + "/Knight (model).prefab";
    private static final String KNIGHT_MODEL = "thirdparty/kaykit/adventurers-animated/Knight.glb";
    private static final String CASTLE = LevelSession.BUILDING_FOLDER + "/Medieval Castle (Blue).prefab";

    @TempDir
    Path project;
    private SceneSerializer serializer;
    private EditorState editorState;
    private LevelSession level;
    private Scene scene;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    @BeforeEach
    void setUp() {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        registry.register(new TerrainComponentSerializer());
        registry.register(new TerrainCollider3DComponentSerializer());
        registry.register(new ModelComponentSerializer());
        registry.register(new BoxCollider3DComponentSerializer());
        registry.register(new PrefabInstanceComponentSerializer());
        serializer = new SceneSerializer(registry);
        TerrainLibrary terrains = new TerrainLibrary(AssetSource.directory(project.toFile()));
        editorState = new EditorState(serializer);
        scene = new Scene("Cartoon");
        scene.setGameMode(GameMode.MODE_3D);
        scene.setHeightFields(new TerrainHeightFields(terrains));
        editorState.setActiveScene(scene);
        editorState.setPrefabService(new PrefabService(editorState, project.toFile()));
        level = new LevelSession(editorState, new TerrainSession(terrains), project.toFile());
        level.setStarterLibrary(SHIPPED);
        level.createLevel(Surface.GRASS);
        level.setTool(LevelSession.Tool.PLACE);
        level.setActive(true);
    }

    @Test
    void shouldPlaceAnAnimatedCartoonCharacterThatKeepsItsModelAndClipThroughSaveAndReopen() throws IOException {
        level.setFocus(LevelSession.Focus.CHARACTERS);
        assertTrue(level.listObjects().contains(KNIGHT), "the Characters drawer offers the library's knight");
        level.setObjectPath(KNIGHT);

        Entity placed = level.placeObject(0f, 0f, 0f);

        assertNotNull(placed, editorState.getStatusMessage());
        assertTrue(Files.isRegularFile(project.resolve(KNIGHT_MODEL)), "its model is copied into the project");
        assertArrayEquals(Files.readAllBytes(SHIPPED.toPath().resolve(KNIGHT_MODEL)), Files.readAllBytes(project.resolve(KNIGHT_MODEL)),
            "unchanged: its materials, textures and clips are inside the .glb");
        assertTrue(Files.isRegularFile(project.resolve(KNIGHT.replace(".prefab", ".palette.json"))), "with its palette entry");
        assertTrue(ThirdPartyManifest.read(project.toFile()).find(KNIGHT_MODEL).isPresent(), "and its licence record");

        Scene reopened = serializer.fromJson(serializer.toJson(scene));

        Entity knight = instanceOf(reopened, KNIGHT);
        ModelComponent model = modelUnder(reopened, knight);
        assertEquals(KNIGHT_MODEL, model.getModelPath());
        assertEquals("Idle", model.getAnimation(), "it still plays its idle clip");
        assertTrue(model.getImportScale() > 0f);
    }

    @Test
    void shouldPlaceACartoonBuildingTwiceButCopyItsFilesIntoTheProjectOnce() throws IOException {
        level.setFocus(LevelSession.Focus.BUILDINGS);
        assertTrue(level.listObjects().contains(CASTLE), "the Buildings drawer offers the library's castle");
        level.setObjectPath(CASTLE);

        assertNotNull(level.placeObject(0f, 0f, 0f), editorState.getStatusMessage());
        List<Path> filesAfterFirst = projectFiles();
        assertNotNull(level.placeObject(2000f, 0f, 2000f), editorState.getStatusMessage());

        assertEquals(filesAfterFirst, projectFiles(), "the second castle reuses the project's copy: nothing is copied again");
        String castleModel = modelUnder(scene, instanceOf(scene, CASTLE)).getModelPath();
        assertTrue(Files.isRegularFile(project.resolve(castleModel)), castleModel);

        Scene reopened = serializer.fromJson(serializer.toJson(scene));

        // Every entity of a placed prefab carries its link; an instance's root is the one whose parent is not part of it
        long castles = reopened.getAllEntities().stream().filter(e -> isInstanceOf(e, CASTLE))
            .filter(e -> e.getTransform().getParent() == null || !isInstanceOf(e.getTransform().getParent().getEntity(), CASTLE)).count();
        assertEquals(2, castles, "both castles are saved as links to the one prefab");
        assertEquals(castleModel, modelUnder(reopened, instanceOf(reopened, CASTLE)).getModelPath());
    }

    private List<Path> projectFiles() throws IOException {
        try (Stream<Path> files = Files.walk(project)) {
            return files.filter(Files::isRegularFile).filter(f -> !f.toString().endsWith(".terrain")).sorted().toList();
        }
    }

    private static boolean isInstanceOf(Entity entity, String prefab) {
        PrefabInstanceComponent link = entity.getComponent(PrefabInstanceComponent.class);
        return link != null && prefab.equals(link.getPrefabPath());
    }

    private static Entity instanceOf(Scene scene, String prefab) {
        return scene.getAllEntities().stream().filter(e -> isInstanceOf(e, prefab)).findFirst()
            .orElseThrow(() -> new AssertionError("no instance of " + prefab));
    }

    /** The model of {@code root} or of the nearest part under it. */
    private static ModelComponent modelUnder(Scene scene, Entity root) {
        if (root.getComponent(ModelComponent.class) != null) {
            return root.getComponent(ModelComponent.class);
        }
        return scene.getAllEntities().stream().filter(e -> isUnder(e, root)).map(e -> e.getComponent(ModelComponent.class))
            .filter(m -> m != null).findFirst().orElseThrow(() -> new AssertionError(root.getName() + " places no model"));
    }

    private static boolean isUnder(Entity entity, Entity root) {
        for (Transform parent = entity.getTransform().getParent(); parent != null; parent = parent.getParent()) {
            if (parent.getEntity() == root) {
                return true;
            }
        }
        return false;
    }
}
