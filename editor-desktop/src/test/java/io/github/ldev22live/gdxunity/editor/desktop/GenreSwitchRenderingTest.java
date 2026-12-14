package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.convert.ConversionWriter;
import io.github.ldev22live.gdxunity.editor.core.convert.GenreConversionService;
import io.github.ldev22live.gdxunity.editor.core.convert.GenreSwitch;
import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateGallery;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateProject;
import io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.NoDialogs;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.ColliderGeometry;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.SpriteAnimatorComponent;
import io.github.ldev22live.gdxunity.engine.render.play.Run2DMover;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import static io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.FRAME;
import static io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.newEditor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TD-120: choosing a genre in the Game Genre drop-down draws the scene the way the genre is made. On the Action RPG Valley sample,
 * choosing Platformer opens a native 2D version (Test A) that plays as a 2D platformer; choosing Action RPG there opens the
 * unchanged 3D original again (Tests B and D); choosing Platformer once more reopens the same 2D version instead of making another;
 * a genre whose mode the scene is already in only sets the genre; and a genre with no conversion to its mode says so and keeps the
 * scene's mode. Test C (2.5D) is Test As, unchanged by this decision ({@code GenreConversionAcceptanceTest}).
 */
class GenreSwitchRenderingTest {
    private static final File ASSETS = new File("../assets");
    private static final String SAMPLE = "samples/action-rpg-valley-3d.json";
    private static final int PLAY_FRAMES = 30;

    @TempDir
    Path temp;

    private static Input previousInput;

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
    void shouldDrawTheSceneTheWayTheChosenGenreIsMadeWithoutChangingTheOriginal() throws Exception {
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
        GameGenres genres = GameGenres.standard();
        GenreSwitch genreSwitch = new GenreSwitch(editor, genres, new GenreConversionService(editor, files, root,
            new TerrainLibrary(AssetSource.directory(root)), new GenreConversionAcceptanceTest.BoxBaker()));

        // Action RPG on the 3D sample: already its mode, so only the genre
        assertEquals(GenreSwitch.Action.SET_GENRE, genreSwitch.plan(GameGenres.ACTION_RPG).action());
        assertEquals(GenreSwitch.Action.SET_GENRE, genreSwitch.plan(GameGenres.PUZZLE).action(), "a genre with no mode keeps the scene's");
        assertEquals(GenreSwitch.Action.SET_GENRE, genreSwitch.plan(null).action());

        // Test A: choosing Platformer makes and opens a native 2D version
        assertEquals(GenreSwitch.Action.CONVERT, genreSwitch.plan(GameGenres.PLATFORMER).action());
        assertTrue(genreSwitch.choose(GameGenres.PLATFORMER), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().startsWith("Platformer / Side-scroller is made in 2D, so this is a 2D Platformer version"),
            editor.getStatusMessage());
        File converted = files.getSourceFile();
        assertTrue(converted.getPath().replace('\\', '/').contains("/" + ConversionWriter.CONVERTED_FOLDER + "/"), converted.getPath());
        Scene twoD = editor.getActiveScene();
        assertEquals(GameMode.MODE_2D, twoD.getGameMode());
        assertEquals(GameGenres.PLATFORMER, twoD.getGameGenre());
        assertEquals(0, count(twoD, ModelComponent.class), "drawn with sprites, not models");
        assertTrue(count(twoD, SpriteAnimatorComponent.class) > 0);
        PlayModeController play = new PlayModeController(editor);
        editor.setPlayModeController(play);
        give3DData(twoD, root);
        assertTrue(play.play(), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().startsWith("Playing as Platformer / Side-scroller + 2D."), editor.getStatusMessage());
        assertEquals(1, count(play.getRuntimeScene(), Run2DMover.class));
        for (int i = 0; i < PLAY_FRAMES; i++) {
            play.update(FRAME);
        }
        assertTrue(play.isPlaying());
        play.stop();

        // Tests B and D: choosing Action RPG on the 2D version opens the unchanged 3D original
        assertEquals(GenreSwitch.Action.OPEN_ORIGINAL, genreSwitch.plan(GameGenres.ACTION_RPG).action());
        assertTrue(genreSwitch.choose(GameGenres.ACTION_RPG), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().startsWith("Action RPG is made in 3D, so the original scene is open again."),
            editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().contains("the same file that was converted."), editor.getStatusMessage());
        assertEquals(sceneFile, files.getSourceFile());
        assertEquals(GameMode.MODE_3D, editor.getGameMode());
        assertEquals(GameGenres.ACTION_RPG, editor.getGameGenre());
        assertTrue(count(editor.getActiveScene(), ModelComponent.class) > 0, "the 3D models are back");
        give3DData(editor.getActiveScene(), root);
        assertTrue(play.play(), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().startsWith("Playing as Action RPG + 3D."), editor.getStatusMessage());
        play.stop();

        // Platformer again: the same 2D version opens, no second conversion
        GenreSwitch.Plan again = genreSwitch.plan(GameGenres.PLATFORMER);
        assertEquals(GenreSwitch.Action.OPEN_CONVERSION, again.action());
        assertEquals(converted.getCanonicalFile(), again.conversion().getCanonicalFile());
        assertTrue(genreSwitch.choose(GameGenres.PLATFORMER), editor.getStatusMessage());
        assertEquals(converted.getCanonicalFile(), files.getSourceFile().getCanonicalFile());
        assertEquals(GameMode.MODE_2D, editor.getGameMode());
        assertEquals(1, new File(root, ConversionWriter.CONVERTED_FOLDER).listFiles(File::isDirectory).length, "one conversion only");

        // A native 2D scene and a 3D genre: there is no 2D -> 3D conversion, so the scene stays 2D and the message says so
        assertTrue(files.openFile(new File(ASSETS, "samples/platformer-2d.json")), editor.getStatusMessage());
        assertEquals(GameMode.MODE_2D, editor.getGameMode());
        assertEquals(GenreSwitch.Action.NO_CONVERSION, genreSwitch.plan(GameGenres.ACTION_RPG).action());
        assertTrue(genreSwitch.choose(GameGenres.ACTION_RPG), editor.getStatusMessage());
        assertEquals(GameGenres.ACTION_RPG, editor.getGameGenre());
        assertEquals(GameMode.MODE_2D, editor.getGameMode(), "not pretended to be 3D");
        assertTrue(editor.getStatusMessage().contains("no conversion from 2D to 3D yet, so the scene is still drawn in 2D."),
            editor.getStatusMessage());

        // Nothing in the project was changed or removed; everything new is under converted/
        Map<String, String> after = checksums(root);
        for (Map.Entry<String, String> file : before.entrySet()) {
            assertEquals(file.getValue(), after.get(file.getKey()), "unchanged: " + file.getKey());
        }
        for (String added : after.keySet()) {
            assertTrue(before.containsKey(added) || added.startsWith(ConversionWriter.CONVERTED_FOLDER + "/"), "new file " + added);
        }
        assertNotEquals(before.size(), after.size(), "the 2D version was written");
    }

    /** What the editor's renderer supplies before Play: terrain heights and collider shapes. */
    private static void give3DData(Scene scene, File root) {
        scene.setHeightFields(new TerrainHeightFields(new TerrainLibrary(AssetSource.directory(root))));
        scene.setColliderGeometry(new ColliderGeometry(null));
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
