package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.MeshPrimitiveComponentSerializer;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.TerrainComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.serialization.CharacterController3DComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.serialization.TerrainCollider3DComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayerComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.serialization.PlayerComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.play.serialization.SpawnPointComponentSerializer;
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

import java.io.IOException;
import java.nio.file.Files;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PP-1: a project with no prefabs in a palette folder is offered the built-in library's, and the first placement copies the prefab
 * into the project.
 */
class LevelSessionStarterLibraryTest {
    private static final String COTTAGE = LevelSession.BUILDING_FOLDER + "/Cottage.prefab";
    private static final String THUMBNAIL = LevelSession.BUILDING_FOLDER + "/Cottage.png";
    private static final String PREFAB_TEXT = """
        {"schemaVersion": 1, "kind": "prefab", "name": "Cottage", "rootId": "22222222-2222-2222-2222-222222222222",
         "entities": [{"id": "22222222-2222-2222-2222-222222222222", "parentId": null, "name": "Cottage", "active": true,
           "transform": {"position": {"x": 0, "y": 0, "z": 0}, "rotation": {"x": 0, "y": 0, "z": 0, "w": 1},
                         "scale": {"x": 1, "y": 1, "z": 1}}, "components": []}]}
        """;

    @TempDir
    Path project;
    @TempDir
    Path library;
    private EditorState editorState;
    private LevelSession level;
    private Scene scene;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    @BeforeEach
    void setUp() throws IOException {
        TerrainSession terrainSession = new TerrainSession(new TerrainLibrary(AssetSource.directory(project.toFile())));
        editorState = new EditorState(new SceneSerializer());
        scene = new Scene("Level");
        editorState.setActiveScene(scene);
        editorState.setPrefabService(new PrefabService(editorState, project.toFile()));
        level = new LevelSession(editorState, terrainSession, project.toFile());
        Files.createDirectories(library.resolve(LevelSession.BUILDING_FOLDER));
        Files.writeString(library.resolve(COTTAGE), PREFAB_TEXT);
        Files.write(library.resolve(THUMBNAIL), new byte[] {1, 2, 3});
        level.setStarterLibrary(library.toFile());
        level.createLevel(Surface.GRASS);
        level.setFocus(LevelSession.Focus.BUILDINGS);
        level.setTool(LevelSession.Tool.PLACE);
        level.setActive(true);
    }

    @Test
    void shouldOfferTheBuiltInLibraryWhenTheProjectHasNoBuildings() {
        assertEquals(List.of(COTTAGE), level.listObjects());
        assertTrue(level.isShowingStarterLibrary(LevelSession.BUILDING_FOLDER));
        assertEquals(library.toFile(), level.sourceRootOf(THUMBNAIL), "the thumbnail is read from the library");
        assertFalse(Files.exists(project.resolve(COTTAGE)), "listing copies nothing");
    }

    @Test
    void shouldCopyTheLibraryPrefabIntoTheProjectWhenFirstPlacedAndPlaceIt() throws IOException {
        level.setObjectPath(COTTAGE);

        Entity placed = level.placeObject(0f, 0f, 0f);

        assertNotNull(placed, editorState.getStatusMessage());
        assertEquals(PREFAB_TEXT, Files.readString(project.resolve(COTTAGE)), "the prefab is now the project's own");
        assertTrue(Files.isRegularFile(project.resolve(THUMBNAIL)), "with its thumbnail");
        PrefabInstanceComponent link = placed.getComponent(PrefabInstanceComponent.class);
        assertNotNull(link);
        assertEquals(COTTAGE, link.getPrefabPath(), "the instance links to the project copy's path");
        assertFalse(level.isShowingStarterLibrary(LevelSession.BUILDING_FOLDER), "from now on the project's own buildings are listed");
        assertEquals(project.toFile(), level.sourceRootOf(THUMBNAIL));

        assertTrue(editorState.getCommandHistory().undo());
        assertTrue(Files.isRegularFile(project.resolve(COTTAGE)), "undo removes the instance, not the added prefab file");
    }

    @Test
    void shouldListTheProjectsOwnPrefabsWithTheLibrarysOthersInNameOrder() throws IOException {
        String house = LevelSession.BUILDING_FOLDER + "/House.prefab";
        Files.createDirectories(project.resolve(LevelSession.BUILDING_FOLDER));
        Files.writeString(project.resolve(house), PREFAB_TEXT.replace("\"Cottage\"", "\"House\""));

        assertEquals(List.of(COTTAGE, house), level.listObjects(), "the library's cottage beside the project's own house (PP-4)");
        assertTrue(level.isFromLibrary(COTTAGE));
        assertFalse(level.isFromLibrary(house));
        assertTrue(level.isShowingStarterLibrary(LevelSession.BUILDING_FOLDER));
    }

    @Test
    void shouldListTheProjectsOwnCopyWhereBothHaveTheSamePrefab() throws IOException {
        Files.createDirectories(project.resolve(LevelSession.BUILDING_FOLDER));
        Files.writeString(project.resolve(COTTAGE), PREFAB_TEXT.replace("\"Cottage\"", "\"My Cottage\""));

        assertEquals(List.of(COTTAGE), level.listObjects(), "listed once");
        assertFalse(level.isFromLibrary(COTTAGE), "the project's own copy wins");
        assertFalse(level.isShowingStarterLibrary(LevelSession.BUILDING_FOLDER));
        level.setObjectPath(COTTAGE);
        assertNotNull(level.placeObject(0f, 0f, 0f));
        assertTrue(Files.readString(project.resolve(COTTAGE)).contains("My Cottage"), "placing never overwrites the project's file");
    }

    @Test
    void shouldIgnoreALibraryThatIsTheProjectItself() {
        level.setStarterLibrary(project.toFile());

        assertTrue(level.listObjects().isEmpty());
        assertFalse(level.isShowingStarterLibrary(LevelSession.BUILDING_FOLDER));
    }

    /** PP-GHOST: the see-through preview is read from the armed prefab, also when it is still only in the built-in library. */
    @Test
    void shouldReadTheArmedLibraryPrefabsPartsForThePreview() throws IOException {
        assertTrue(level.getPlacementGhost().isEmpty(), "nothing armed, nothing to preview");
        String boulder = LevelSession.BUILDING_FOLDER + "/Boulder.prefab";
        Files.writeString(library.resolve(boulder), Files.readString(Path.of("../assets/prefabs/level/Boulder.prefab")));
        level.setObjectPath(boulder);

        assertFalse(level.getPlacementGhost().isEmpty(), "the boulder's sphere is previewed");
        assertFalse(Files.exists(project.resolve(boulder)), "previewing copies nothing into the project");
        assertSame(level.getPlacementGhost(), level.getPlacementGhost(), "read once per armed prefab");

        level.setObjectPath(COTTAGE);
        assertTrue(level.getPlacementGhost().isEmpty(), "the cottage here has nothing to draw");
    }

    @Test
    void shouldTreatNothingChosenAsAHintNotAnError() {
        level.setStarterLibrary(null);
        level.setObjectPath("");

        assertNull(level.placeObject(0f, 0f, 0f));

        assertEquals("Choose an object to place first", editorState.getStatusMessage());
        assertFalse(editorState.isStatusError(), "an empty choice is guidance, not an error");
    }

    @Test
    void shouldOfferTheShippedPlayerAndSpawnPointUnderCharactersAndKeepTheOnePlayerRule() {
        // The shipped assets as the library, with the serializers the character prefabs need
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        registry.register(new MeshPrimitiveComponentSerializer());
        registry.register(new TerrainComponentSerializer());
        registry.register(new TerrainCollider3DComponentSerializer());
        registry.register(new CharacterController3DComponentSerializer());
        registry.register(new PlayerComponentSerializer());
        registry.register(new SpawnPointComponentSerializer());
        registry.register(new PrefabInstanceComponentSerializer());
        TerrainLibrary terrains = new TerrainLibrary(AssetSource.directory(project.toFile()));
        EditorState characters = new EditorState(new SceneSerializer(registry));
        Scene world = new Scene("Characters");
        world.setGameMode(GameMode.MODE_3D);
        world.setHeightFields(new TerrainHeightFields(terrains));
        characters.setActiveScene(world);
        characters.setPrefabService(new PrefabService(characters, project.toFile()));
        LevelSession session = new LevelSession(characters, new TerrainSession(terrains), project.toFile());
        session.setStarterLibrary(new File("../assets"));
        session.createLevel(Surface.GRASS);
        session.setFocus(LevelSession.Focus.CHARACTERS);
        String player = LevelSession.CHARACTER_FOLDER + "/Player.prefab";

        List<String> tiles = session.listObjects();
        assertTrue(tiles.containsAll(List.of(player, LevelSession.CHARACTER_FOLDER + "/Spawn Point.prefab")),
            "Player and Spawn Point stay Characters tiles: " + tiles);
        assertTrue(tiles.contains(LevelSession.CHARACTER_FOLDER + "/Fox (model).prefab"), "beside the library's character models (PP-4)");
        session.setObjectPath(player);
        Entity placed = session.placeObject(0f, 0f, 0f);

        assertNotNull(placed, characters.getStatusMessage());
        assertNotNull(placed.getComponent(PlayerComponent.class));
        assertTrue(Files.isRegularFile(project.resolve(player)), "the player prefab was added to the project");
        assertNull(session.placeObject(200f, 0f, 200f), "a scene still has one player");
        assertTrue(characters.getStatusMessage().contains("already the player"), characters.getStatusMessage());
    }
}
