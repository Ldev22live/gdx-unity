package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.engine.desktop.GameComponentSerializers;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V08's bidirectional Reference Valley round trip, the desktop half (the web half is {@code engine-babylon/test/v08ValleyRoundTrip.test.ts}):
 * <ol>
 *   <li>v1 (web): raises and paints a meadow with a soft brush, moves the lake and saves;</li>
 *   <li>v2 (here): the desktop reads the web's save, finds every edit, lengthens the fog and saves;</li>
 *   <li>v3 (web): the web reopens the desktop's save and finds both clients' edits.</li>
 * </ol>
 * The step's folder under {@code fixtures/contract-v1/interop/} must equal the committed one ({@code GDXUNITY_UPDATE_INTEROP=1} rewrites it).
 */
class ValleyRoundTripInteropTest {
    private static final Path INTEROP = Path.of("..", "fixtures", "contract-v1", "interop");
    private static final Path ORIGINAL_TERRAIN = Path.of("..", "assets", "terrains", "ReferenceValley64.terrain");
    private static final String SCENE = "scenes/reference-valley-64-3d.json";
    private static final String TERRAIN = "terrains/ReferenceValley64.terrain";
    private static final boolean UPDATE = "1".equals(System.getenv("GDXUNITY_UPDATE_INTEROP"));
    /** The meadow grid point the web raised and painted (v8ValleyRoundTrip.test.ts MEADOW). */
    private static final int MEADOW_X = 10;
    private static final int MEADOW_Z = 54;
    /** Where the web moved the lake along x. */
    private static final float LAKE_X = 700f;
    /** The fog end the desktop sets (the valley's own is 28000). */
    private static final float FOG_END = 30000f;

    @TempDir
    Path temp;

    @BeforeAll
    static void natives() {
        GdxNativesLoader.load();
    }

    @Test
    void shouldFindTheWebsValleyEditsThenSaveTheDesktopsFogEdit() throws IOException {
        Path web = INTEROP.resolve("v1-valley-web");
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        GameComponentSerializers.registerAll(registry);
        SceneSerializer serializer = new SceneSerializer(registry);

        Scene scene = serializer.fromJson(Files.readString(web.resolve(SCENE)));
        assertEquals(75, scene.getAllEntities().size());
        Entity lake = scene.findEntityByName("Valley Lake");
        assertNotNull(lake, "the web's save keeps the lake");
        assertEquals(LAKE_X, lake.getTransform().getLocalPosition().x, 1e-4f, "the web moved the lake");

        Terrain original = TerrainIO.fromJson(Files.readString(ORIGINAL_TERRAIN));
        Terrain ground = TerrainIO.fromJson(Files.readString(web.resolve(TERRAIN)));
        assertTrue(ground.getHeight(MEADOW_X, MEADOW_Z) > original.getHeight(MEADOW_X, MEADOW_Z) + 5f, "the web raised the meadow");
        assertTrue(ground.getLayerWeight(MEADOW_X, MEADOW_Z, Surface.SAND) > original.getLayerWeight(MEADOW_X, MEADOW_Z, Surface.SAND),
            "the web painted sand on the meadow");

        Entity sky = scene.findEntityByName("Sky & Atmosphere");
        assertNotNull(sky);
        AtmosphereComponent atmosphere = sky.getComponent(AtmosphereComponent.class);
        assertNotNull(atmosphere, "the web kept the atmosphere it now draws");
        assertEquals(28000f, atmosphere.getFogEnd(), 1e-3f);
        atmosphere.setFogRange(atmosphere.getFogStart(), FOG_END);

        Path produced = temp.resolve("v2");
        Files.createDirectories(produced.resolve("scenes"));
        Files.createDirectories(produced.resolve("terrains"));
        Files.writeString(produced.resolve(SCENE), serializer.toJson(scene));
        Files.writeString(produced.resolve(TERRAIN), TerrainIO.toJson(ground));
        matchOrWrite(produced, INTEROP.resolve("v2-valley-desktop"));
    }

    private static void matchOrWrite(Path produced, Path committed) throws IOException {
        Map<String, byte[]> files = files(produced);
        if (UPDATE) {
            if (Files.exists(committed)) {
                try (Stream<Path> walk = Files.walk(committed)) {
                    for (Path path : walk.sorted((a, b) -> b.compareTo(a)).toList()) {
                        Files.delete(path);
                    }
                }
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
            String now = new String(files.get(name), StandardCharsets.UTF_8).replace("\r\n", "\n");
            String recorded = new String(expected.get(name), StandardCharsets.UTF_8).replace("\r\n", "\n");
            if (!now.equals(recorded)) {
                differing.add(name);
            }
        }
        assertEquals(List.of(), differing, "the step now writes different bytes: run with GDXUNITY_UPDATE_INTEROP=1 and review");
    }

    private static Map<String, byte[]> files(Path root) throws IOException {
        Map<String, byte[]> out = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                out.put(root.relativize(file).toString().replace('\\', '/'), Files.readAllBytes(file));
            }
        }
        return out;
    }
}
