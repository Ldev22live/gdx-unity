package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.project.contract.AssetInventory;
import io.github.ldev22live.gdxunity.editor.core.project.contract.CapabilityPolicy;
import io.github.ldev22live.gdxunity.editor.core.project.contract.LocalProjectStore;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectManifest;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectStore;
import io.github.ldev22live.gdxunity.editor.core.scenario.RulesEditor;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioEditor;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshPartEditor;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshSaveSession;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshWorkspace;
import io.github.ldev22live.gdxunity.engine.desktop.GameComponentSerializers;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.scenario.OwnerComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioValidator;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Roadmap A15 refreshed on the V07 Reference Valley: the desktop half of the cross-platform journey through the project contract
 * ({@code fixtures/contract-v1/valley-journey-project}, written by {@code tools/make_valley_journey_fixture.py}: the shipped valley
 * without its Poly Haven decorations):
 * <ol>
 *   <li>vj1 (here): the desktop opens the legacy valley project and saves its first revision, which makes the manifest;</li>
 *   <li>vj2 ({@code engine-babylon/test/valleyJourney.test.ts}): the web raises the meadow, places a lookout owned by the
 *       Mountain Scouts and changes the welcome rule;</li>
 *   <li>vj3 (here): the desktop finds every web edit, gives the cottage's back wall its own carved geometry and saves;</li>
 *   <li>vj4 (web): the web reopens it with both clients' edits, builds the valley and plays the scenario to victory.</li>
 * </ol>
 * Each step writes a folder under {@code fixtures/contract-v1/interop/} that must equal the committed one
 * ({@code GDXUNITY_UPDATE_INTEROP=1} rewrites it).
 */
class ValleyJourneyInteropTest {
    private static final Path START = Path.of("..", "fixtures", "contract-v1", "valley-journey-project");
    private static final Path INTEROP = Path.of("..", "fixtures", "contract-v1", "interop");
    private static final String SCENE = "scenes/reference-valley.json";
    private static final String TERRAIN = "terrains/ReferenceValley64.terrain";
    private static final String WALL = "thirdparty/kenney/building-kit/Models/GLB format/wall.glb";
    /** The meadow grid point the web raises (valleyJourney.test.ts MEADOW): (10, 54) of the 65 x 65 valley. */
    private static final int MEADOW_INDEX = 54 * 65 + 10;
    /** How much higher the web leaves the meadow, at least, in scene units. */
    private static final float MEADOW_RAISED_BY = 5f;
    /** The welcome text the web writes (valleyJourney.test.ts WELCOME). */
    private static final String WELCOME = "Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook.";
    private static final boolean UPDATE = "1".equals(System.getenv("GDXUNITY_UPDATE_INTEROP"));

    @TempDir
    Path temp;

    private final SceneSerializer serializer = new SceneSerializer(registry());

    @BeforeAll
    static void natives() {
        GdxNativesLoader.load();
    }

    private static ComponentSerializerRegistry registry() {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        GameComponentSerializers.registerAll(registry);
        return registry;
    }

    private static Supplier<String> ids(String step) {
        int[] next = {0};
        return () -> UUID.nameUUIDFromBytes((step + "-" + next[0]++).getBytes(StandardCharsets.UTF_8)).toString();
    }

    private static LocalProjectStore store(Path root, String step, String time) {
        return new LocalProjectStore(root, CapabilityPolicy.desktop(), "1.0.0-interop",
            Clock.fixed(Instant.parse(time), ZoneOffset.UTC), Map.of(), ids(step));
    }

    /** The capabilities the editor declares when it saves this scene (as {@code SceneFileController} does). */
    private static Set<String> editorCapabilities(Scene scene) {
        Set<String> needed = new LinkedHashSet<>(List.of("scene/1", "preserve-unknown/1"));
        if (scene.getScenarioJson() != null) {
            needed.add("scenario/1");
        }
        if (scene.getAllEntities().stream().anyMatch(e -> e.getComponent(OwnerComponent.class) != null)) {
            needed.add("ownership/1");
        }
        return needed;
    }

    private static float meadowHeight(Path project) throws IOException {
        return TerrainIO.fromJson(Files.readString(project.resolve(TERRAIN))).copyHeights()[MEADOW_INDEX];
    }

    @Test
    void stepVj1DesktopSavesTheValleyProjectsFirstRevision() throws IOException {
        Path project = copy(START, temp.resolve("vj1"));
        LocalProjectStore store = store(project, "vj1-desktop", "2026-12-07T19:00:00Z");
        ProjectStore.OpenResult opened = store.open();
        Scene scene = serializer.fromJson(Files.readString(project.resolve(SCENE)));
        assertEquals(List.of(), ScenarioValidator.validate(scene), "the valley's scenario is valid");

        ProjectManifest manifest = assertInstanceOf(ProjectStore.SaveResult.Saved.class, store.save(opened.revision(),
            Map.of(SCENE, serializer.toJson(scene)), editorCapabilities(scene), true)).manifest();

        List<String> assets = manifest.assets().stream().map(ProjectManifest.AssetEntry::path).toList();
        assertTrue(assets.containsAll(List.of(SCENE, TERRAIN, WALL)), "the manifest lists the scene, the ground and the models: " + assets);
        assertEquals(List.of("scene/1", "preserve-unknown/1", "ownership/1", "scenario/1"), manifest.required(),
            "only what the web supports too, so it can open and save the valley");
        assertEquals(List.of(), AssetInventory.verify(project, manifest));
        matchOrWrite(project, INTEROP.resolve("vj1-valley-desktop"));
    }

    @Test
    void stepVj3DesktopFindsTheWebsValleyEditsCarvesTheCottageWallAndSaves() throws IOException {
        Path webSaved = INTEROP.resolve("vj2-valley-web");
        assertTrue(Files.isDirectory(webSaved), "run the web test first: " + webSaved);
        Path project = copy(webSaved, temp.resolve("vj3"));
        LocalProjectStore store = store(project, "vj3-desktop", "2026-12-07T19:20:00Z");
        ProjectStore.OpenResult opened = store.open();
        assertEquals(List.of(), opened.notes(), "hashes, marker and capabilities agree after the web's save");
        assertEquals("web", opened.manifest().revision().client());

        // The web's three edits arrived: the raised meadow, a lookout owned by the Mountain Scouts, the new welcome
        float before = meadowHeight(INTEROP.resolve("vj1-valley-desktop"));
        float after = meadowHeight(project);
        assertTrue(after > before + MEADOW_RAISED_BY, "the web raised the meadow: " + before + " -> " + after);
        Scene scene = serializer.fromJson(Files.readString(project.resolve(SCENE)));
        assertEquals(List.of(), ScenarioValidator.validate(scene), "the scenario is still valid after the web's edits");
        Entity lookout = scene.findEntityByName("Scouts Lookout");
        assertNotNull(lookout, "the web's placed object");
        EditorState editorState = new EditorState(serializer);
        editorState.setActiveScene(scene);
        String scouts = new ScenarioEditor(editorState).current().orElseThrow().players().get(1).id();
        assertEquals(scouts, lookout.getComponent(OwnerComponent.class).getPlayerId());
        assertEquals(WELCOME, new RulesEditor(editorState).rules().get(0).get("then").get(0).getString("text"));

        // The desktop's edit: the cottage's back wall gets its own carved geometry; the outbuilding's identical wall keeps the original
        Entity wall = scene.findEntityByName("Main Valley Cottage Back Wall");
        MeshSaveSession session = new MeshSaveSession(project, new MeshWorkspace(project, wall).open(wall));
        assertTrue(session.drafts().getFirst().apply(MeshPartEditor.Tool.Extrude, MeshPartEditor.Kind.Face, 0, 0.2f, 0f, 0f));
        String unique = session.save(MeshSaveSession.Mode.UNIQUE, "Cottage wall carved", editorState, false);
        assertEquals(unique, wall.getComponent(ModelComponent.class).getModelPath());
        assertEquals(WALL, scene.findEntityByName("Village Outbuilding Back Wall").getComponent(ModelComponent.class).getModelPath(),
            "a unique mesh changes this wall only");
        assertTrue(Files.exists(project.resolve(WALL)), "the original model is kept");

        ProjectManifest manifest = assertInstanceOf(ProjectStore.SaveResult.Saved.class,
            store.save(opened.revision(), Map.of(SCENE, serializer.toJson(scene)), editorCapabilities(scene), false)).manifest();
        assertTrue(manifest.assets().stream().anyMatch(a -> a.path().equals(unique)), "the new model is in the manifest");
        assertEquals(opened.manifest().required(), manifest.required(), "the desktop's save needs nothing new");
        assertEquals(List.of(), AssetInventory.verify(project, manifest));
        matchOrWrite(project, INTEROP.resolve("vj3-valley-desktop"));
    }

    // ---- the same folder helpers as JourneyInteropTest ---------------------------------------------------------------------

    private static void matchOrWrite(Path produced, Path committed) throws IOException {
        Map<String, byte[]> files = files(produced);
        if (UPDATE) {
            if (Files.exists(committed)) {
                deleteTree(committed);
            }
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                Path target = committed.resolve(file.getKey());
                Files.createDirectories(target.getParent());
                Files.write(target, file.getValue());
            }
            return;
        }
        assertTrue(Files.isDirectory(committed), committed + " is missing: run with GDXUNITY_UPDATE_INTEROP=1");
        Map<String, byte[]> expected = files(committed);
        assertEquals(expected.keySet(), files.keySet(), "the step's files changed: run with GDXUNITY_UPDATE_INTEROP=1");
        List<String> differing = new ArrayList<>();
        for (String name : files.keySet()) {
            if (name.endsWith(".png") || name.endsWith(".glb")) {
                assertArrayEquals(expected.get(name), files.get(name), name);
                continue;
            }
            if (!new String(files.get(name), StandardCharsets.UTF_8).equals(new String(expected.get(name), StandardCharsets.UTF_8)
                .replace("\r\n", "\n"))) {
                differing.add(name);
            }
        }
        assertEquals(List.of(), differing, "the step now writes different bytes: run with GDXUNITY_UPDATE_INTEROP=1 and review");
    }

    private static Map<String, byte[]> files(Path root) throws IOException {
        Map<String, byte[]> out = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                String name = root.relativize(file).toString().replace('\\', '/');
                if (!name.equals(LocalProjectStore.LOCK)) {
                    out.put(name, Files.readAllBytes(file));
                }
            }
        }
        return out;
    }

    private static Path copy(Path from, Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, to.resolve(from.relativize(file).toString()));
                return FileVisitResult.CONTINUE;
            }
        });
        return to;
    }

    private static void deleteTree(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path path : walk.sorted((a, b) -> b.compareTo(a)).toList()) {
                Files.delete(path);
            }
        }
    }
}
