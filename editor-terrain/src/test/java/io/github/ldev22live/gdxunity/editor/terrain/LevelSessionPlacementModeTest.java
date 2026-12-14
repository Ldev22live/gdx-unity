package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportInteraction;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.camera.PerspectiveCamera3D;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.MeshPrimitiveComponentSerializer;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.TerrainComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.prefab.PrefabInstanceComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** PP-3: placement mode. Arming, turning before placing, the footprint, refusing overlaps, and Esc. */
class LevelSessionPlacementModeTest {
    private static final String HUT = LevelSession.BUILDING_FOLDER + "/Hut.prefab";
    private static final String ROCK = LevelSession.OBJECT_FOLDER + "/Rock.prefab";
    /** The hut is a 100 wide, 60 deep box: half sizes 50 and 30. */
    private static final String HUT_TEXT = """
        {"schemaVersion": 1, "kind": "prefab", "name": "Hut", "rootId": "33333333-3333-3333-3333-333333333333",
         "entities": [{"id": "33333333-3333-3333-3333-333333333333", "parentId": null, "name": "Hut", "active": true,
           "transform": {"position": {"x": 0, "y": 0, "z": 0}, "rotation": {"x": 0, "y": 0, "z": 0, "w": 1},
                         "scale": {"x": 1, "y": 1, "z": 1}},
           "components": [{"type": "MeshPrimitiveComponent", "enabled": true,
             "data": {"shape": "BOX", "sizeX": 100.0, "sizeY": 40.0, "sizeZ": 60.0,
                      "colorR": 1.0, "colorG": 1.0, "colorB": 1.0, "colorA": 1.0}}]}]}
        """;

    @TempDir
    Path project;
    private EditorState editorState;
    private LevelSession level;
    private boolean delegateGotKey;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    @BeforeEach
    void setUp() throws IOException {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        registry.register(new MeshPrimitiveComponentSerializer());
        registry.register(new TerrainComponentSerializer());
        registry.register(new PrefabInstanceComponentSerializer());
        TerrainLibrary terrains = new TerrainLibrary(AssetSource.directory(project.toFile()));
        editorState = new EditorState(new SceneSerializer(registry));
        editorState.setActiveScene(new Scene("Placing"));
        editorState.setPrefabService(new PrefabService(editorState, project.toFile()));
        level = new LevelSession(editorState, new TerrainSession(terrains), project.toFile());
        Files.createDirectories(project.resolve(LevelSession.BUILDING_FOLDER));
        Files.writeString(project.resolve(HUT), HUT_TEXT);
        Files.createDirectories(project.resolve(LevelSession.OBJECT_FOLDER));
        Files.writeString(project.resolve(ROCK), HUT_TEXT.replace("\"Hut\"", "\"Rock\""));
        level.createLevel(Surface.GRASS);
        level.setActive(true);
        level.setFocus(LevelSession.Focus.BUILDINGS);
        level.setTool(LevelSession.Tool.PLACE);
    }

    private Entity placeHut(float x, float z) {
        level.setObjectPath(HUT);
        return level.placeObject(x, 0f, z);
    }

    private static float yawOf(Entity entity) {
        return entity.getTransform().getLocalRotation().getYaw();
    }

    @Test
    void shouldPlaceABuildingWithTheTurnChosenBeforehand() {
        level.setObjectPath(HUT);
        level.turnPlacement(2);

        Entity hut = level.placeObject(0f, 0f, 0f);

        assertNotNull(hut, editorState.getStatusMessage());
        assertEquals(30f, level.getPlacementYaw(), 1e-4f);
        assertEquals(30f, yawOf(hut), 0.01f, "the building stands as turned in the preview");
        assertEquals(30f, level.getPlacementPreview() == null ? 30f : level.getPlacementPreview().yawDegrees(), 1e-4f);
    }

    @Test
    void shouldBringAnyTurnIntoOneCircle() {
        level.setPlacementYaw(-15f);
        assertEquals(345f, level.getPlacementYaw(), 1e-4f);
        level.setPlacementYaw(375f);
        assertEquals(15f, level.getPlacementYaw(), 1e-4f);
        assertThrows(IllegalArgumentException.class, () -> level.setPlacementYaw(Float.NaN));
    }

    @Test
    void shouldGiveObjectsARandomTurnUntilTheyAreTurnedByHand() {
        level.setFocus(LevelSession.Focus.OBJECTS);
        assertTrue(level.isRandomTurn(), "Objects keep their random turn by default");

        level.turnPlacement(1);
        level.setObjectPath(ROCK);
        Entity rock = level.placeObject(300f, 0f, 300f);

        assertFalse(level.isRandomTurn(), "turning by hand switches the random turn off");
        assertNotNull(rock, editorState.getStatusMessage());
        assertEquals(15f, yawOf(rock), 0.01f);
        assertEquals(1f, rock.getTransform().getLocalScale().x, 1e-5f, "and it keeps its own size");
    }

    @Test
    void shouldRefuseThePreviewUntilATileIsChosen() {
        level.setObjectPath("");

        assertFalse(level.previewPlacement(0f, 0f, 0f).valid(), "nothing armed: the ring stays red");

        level.setObjectPath(HUT);
        LevelSession.PlacementPreview preview = level.previewPlacement(0f, 0f, 0f);
        assertNotNull(preview);
        assertTrue(preview.valid(), String.valueOf(preview.refusal()));
        assertNull(preview.footprint(), "the hut's size is not known before one stands in the scene");
    }

    @Test
    void shouldMeasureTheFootprintFromAPlacedInstanceAndRefuseAnOverlappingBuilding() {
        assertNotNull(placeHut(0f, 0f), editorState.getStatusMessage());

        LevelSession.Footprint footprint = level.footprintOf(HUT);
        assertNotNull(footprint);
        assertEquals(50f, footprint.halfX(), 0.01f);
        assertEquals(30f, footprint.halfZ(), 0.01f);

        LevelSession.PlacementPreview over = level.previewPlacement(40f, 0f, 0f);
        assertFalse(over.valid(), "the preview turns red over the first hut");
        assertTrue(over.refusal().startsWith("Overlaps Hut"), over.refusal());
        assertNull(placeHut(40f, 0f), "and the click is refused the same way");
        assertTrue(editorState.isStatusError());

        assertNotNull(placeHut(100f, 0f), "a hut standing right beside it may touch it: " + editorState.getStatusMessage());
        assertNotNull(placeHut(400f, 0f), editorState.getStatusMessage());
    }

    @Test
    void shouldLetObjectsStandCloseToBuildings() {
        assertNotNull(placeHut(0f, 0f));
        level.setFocus(LevelSession.Focus.OBJECTS);
        level.setObjectPath(ROCK);

        assertNotNull(level.placeObject(10f, 0f, 10f), "trees and rocks may stand against a wall: " + editorState.getStatusMessage());
    }

    @Test
    void shouldTurnAFootprintAboutTheUpAxis() {
        LevelSession.Footprint footprint = new LevelSession.Footprint(0f, 0f, 50f, 30f);

        float[] straight = footprint.corners(new Vector3(), 0f);
        float[] turned = footprint.corners(new Vector3(), 90f);

        assertEquals(-50f, straight[0], 1e-3f);
        assertEquals(-30f, straight[1], 1e-3f);
        // A quarter turn swaps the box's width and depth
        float maxX = Math.max(Math.max(turned[0], turned[2]), Math.max(turned[4], turned[6]));
        float maxZ = Math.max(Math.max(turned[1], turned[3]), Math.max(turned[5], turned[7]));
        assertEquals(30f, maxX, 1e-3f);
        assertEquals(50f, maxZ, 1e-3f);
        assertThrows(IllegalArgumentException.class, () -> new LevelSession.Footprint(0f, 0f, -1f, 1f));
    }

    @Test
    void shouldTurnWithTheBracketKeysAndStopPlacingWithEscape() {
        ViewportInteraction delegate = new ViewportInteraction() {
            @Override
            public boolean touchDown(float x, float y, float w, float h, int button, int modifiers) {
                return false;
            }

            @Override
            public boolean touchDragged(float x, float y, float w, float h) {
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
            public boolean keyDown(int keycode) {
                delegateGotKey = true;
                return false;
            }

            @Override
            public Vector3 worldPointAt(float x, float y, float w, float h) {
                return new Vector3();
            }
        };
        LevelViewportInteraction keys = new LevelViewportInteraction(level,
            new PerspectiveCamera3D(60f, 800f, 600f, 1f, 20000f), delegate);
        level.setObjectPath(HUT);

        assertTrue(keys.keyDown(Input.Keys.RIGHT_BRACKET));
        assertTrue(keys.keyDown(Input.Keys.RIGHT_BRACKET));
        assertTrue(keys.keyDown(Input.Keys.LEFT_BRACKET));
        assertEquals(15f, level.getPlacementYaw(), 1e-4f);
        assertTrue(keys.keyDown(Input.Keys.ESCAPE), "Esc stops placing");
        assertEquals("", level.getObjectPath());
        assertFalse(editorState.isStatusError());
        assertFalse(delegateGotKey, "the placing keys stay with the level editor");

        keys.keyDown(Input.Keys.ESCAPE);
        assertTrue(delegateGotKey, "with nothing armed, Esc goes on as before");
    }
}
