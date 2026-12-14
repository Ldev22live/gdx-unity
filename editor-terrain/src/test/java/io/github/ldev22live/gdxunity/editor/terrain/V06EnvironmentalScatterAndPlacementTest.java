package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.ModelComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.serialization.WaterBodyComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V06 environmental asset placement, bounded deterministic scattering, terrain-normal alignment, V05 water avoidance,
 * erase mode, and undo/redo verification (TD-097, TD-112, V06-001).
 */
class V06EnvironmentalScatterAndPlacementTest {
    private static final int RES = 33;
    private static final float CELL = 80f;

    @TempDir
    Path project;

    private TerrainLibrary library;
    private TerrainSession terrainSession;
    private EditorState editorState;
    private LevelSession level;
    private Scene scene;
    private Terrain terrain;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    @BeforeEach
    void setUp() throws IOException {
        library = new TerrainLibrary(AssetSource.directory(project.toFile()));
        terrainSession = new TerrainSession(library);
        SceneSerializer serializer = new SceneSerializer();
        serializer.getRegistry().register(new ModelComponentSerializer());
        serializer.getRegistry().register(new WaterBodyComponentSerializer());
        editorState = new EditorState(serializer);
        scene = new Scene("V06 Scatter Test");
        editorState.setActiveScene(scene);
        editorState.setPrefabService(new PrefabService(editorState, project.toFile()));
        level = new LevelSession(editorState, terrainSession, project.toFile());

        level.createLevel(Surface.GRASS, TerrainAssets.MapSize.SMALL);
        terrain = level.findTerrain();
        level.setActive(true);
    }

    @Test
    void shouldValidateBoundedScatterSettingsAndEnforceMaxInstancesDeterministically() {
        ScatterSettings settings = new ScatterSettings();
        assertThrows(IllegalArgumentException.class, () -> settings.setMaxInstances(0));
        assertThrows(IllegalArgumentException.class, () -> settings.setMaxInstances(ScatterSettings.MAX_INSTANCES_CAP + 1));

        settings.setDensity(ScatterSettings.MAX_DENSITY);
        settings.setSpacing(0f);
        settings.setMaxInstances(5);
        settings.setSeed(98765L);
        settings.setRandomRotation(false);

        ScatterPlanner.Plan a = ScatterPlanner.plan(terrain, 0f, 0f, 600f, settings, List.of(), new Random(settings.getSeed()));
        ScatterPlanner.Plan b = ScatterPlanner.plan(terrain, 0f, 0f, 600f, settings, List.of(), new Random(settings.getSeed()));

        assertEquals(5, a.placements().size(), "maxInstances must strictly cap placement count");
        assertEquals(a.placements(), b.placements(), "identical seed must yield deterministic placements");
        for (ScatterPlanner.Placement p : a.placements()) {
            assertEquals(0f, p.yawDegrees(), 1e-5f, "fixed rotation mode must keep yaw at 0");
        }
    }

    @Test
    void shouldRefuseUnderwaterPlacementsAgainstV05WaterBodyUnlessAllowed() {
        ScatterSettings settings = new ScatterSettings();
        settings.setDensity(10f);
        settings.setSpacing(40f);
        settings.setAllowUnderwater(false);

        // Flat terrain at y=0, external V05 water body at y=50 -> all points underwater
        ScatterPlanner.Plan refused = ScatterPlanner.plan(terrain, 0f, 0f, 400f, settings, List.of(), new Random(42L), 50f);
        assertTrue(refused.placements().isEmpty(), "underwater terrain must refuse placements when allowUnderwater=false");
        assertTrue(refused.refused().getOrDefault(ScatterPlanner.Refusal.WATER, 0) > 0);

        // Allowing underwater permits placements
        settings.setAllowUnderwater(true);
        ScatterPlanner.Plan allowed = ScatterPlanner.plan(terrain, 0f, 0f, 400f, settings, List.of(), new Random(42L), 50f);
        assertFalse(allowed.placements().isEmpty());
    }

    @Test
    void shouldAlignScatteredRotationToSlopedTerrainNormal() {
        Terrain sloped = new Terrain(RES, RES, CELL);
        float rise = (float) Math.tan(Math.toRadians(20.0));
        for (int iz = 0; iz < RES; iz++) {
            for (int ix = 0; ix < RES; ix++) {
                sloped.setHeight(ix, iz, ix * CELL * rise);
            }
        }
        Quaternion rot = ScatterPlanner.alignedRotation(sloped, 0f, 0f, 45f);
        Vector3 up = new Vector3(Vector3.Y).mul(rot).nor();
        assertTrue(up.x < -0.25f, "aligned up vector should tilt opposite the +X slope: " + up);
        assertTrue(up.y > 0.85f && up.y < 0.99f, "aligned up vector should be tilted ~20 degrees from vertical: " + up);
    }

    @Test
    void shouldScatterEraseAndUndoDirectGltfModelsWhileAvoidingSceneWaterBodies() throws IOException {
        String modelPath = "models/thirdparty/polyhaven/quiver_tree_01/quiver_tree_01_1k.gltf";
        Files.createDirectories(project.resolve("models/thirdparty/polyhaven/quiver_tree_01"));
        Files.writeString(project.resolve(modelPath), "{}");

        // Place a V05 WaterBodyComponent covering x < 0 at y = 40 (above flat y=0 terrain)
        Entity lake = scene.createEntity("Lake");
        lake.getTransform().setLocalPosition(-600f, 40f, 0f);
        WaterBodyComponent water = new WaterBodyComponent();
        water.setSize(1000f, 1000f);
        lake.addComponent(water);

        level.setFocus(LevelSession.Focus.OBJECTS);
        level.setTool(LevelSession.Tool.SCATTER);
        level.setObjectPath(modelPath);
        terrainSession.getBrush().setRadius(300f);
        level.getScatterSettings().setDensity(12f);
        level.getScatterSettings().setSpacing(50f);
        level.getScatterSettings().setMaxInstances(6);
        level.getScatterSettings().setSeed(777L);
        level.getScatterSettings().setAlignToTerrain(true);

        // Dab inside the lake area -> refused
        assertTrue(level.beginScatter(false));
        assertEquals(0, level.scatterAt(-500f, 0f), "scatter over V05 WaterBodyComponent must be refused");
        assertEquals(0, level.endScatter());

        // Dab on dry ground -> places up to 6 direct ModelComponent entities
        assertTrue(level.beginScatter(false));
        int placed = level.scatterAt(500f, 0f);
        assertTrue(placed > 0 && placed <= 6, "expected 1..6 scattered models, got " + placed);
        assertEquals(placed, level.endScatter());

        long modelEntities = scene.getAllEntities().stream()
            .filter(e -> e.getComponent(ModelComponent.class) != null
                && modelPath.equals(e.getComponent(ModelComponent.class).getModelPath()))
            .count();
        assertEquals(placed, modelEntities);

        // Erase mode removes scattered copies in one undoable stroke
        level.getScatterSettings().setEraseMode(true);
        assertTrue(level.beginScatter(false));
        int erased = level.scatterAt(500f, 0f);
        assertEquals(placed, erased);
        assertEquals(placed, level.endScatter());
        assertEquals(0, scene.getAllEntities().stream().filter(e -> e.getComponent(ModelComponent.class) != null).count());

        // Undo erase restores all copies; second undo removes the scatter stroke cleanly
        assertTrue(editorState.undo());
        assertEquals(placed, scene.getAllEntities().stream().filter(e -> e.getComponent(ModelComponent.class) != null).count());
        assertTrue(editorState.undo());
        assertEquals(0, scene.getAllEntities().stream().filter(e -> e.getComponent(ModelComponent.class) != null).count());
    }

    @Test
    void shouldPlaceDuplicateTransformDeleteAndUndoDirectModelAsset() {
        String modelPath = "models/thirdparty/polyhaven/namaqualand_boulder_02/namaqualand_boulder_02_1k.gltf";
        Entity placed = level.placeModelOnGround(modelPath, 120f, -80f, 0f);
        assertNotNull(placed);
        assertEquals(modelPath, placed.getComponent(ModelComponent.class).getModelPath());
        assertEquals(120f, placed.getTransform().getLocalPosition().x, 1e-3f);
        assertEquals(0f, placed.getTransform().getLocalPosition().y, 1e-3f);

        editorState.setSelectedEntityId(placed.getId());
        Entity copy = editorState.duplicateSelectedEntity();
        assertNotNull(copy);
        assertNotEquals(placed.getId(), copy.getId());
        assertEquals(modelPath, copy.getComponent(ModelComponent.class).getModelPath());

        // Undo duplication removes copy; redo brings it back
        assertTrue(editorState.undo());
        assertNull(scene.findEntityById(copy.getId()));
        assertTrue(editorState.redo());
        assertNotNull(scene.findEntityById(copy.getId()));
    }
}
