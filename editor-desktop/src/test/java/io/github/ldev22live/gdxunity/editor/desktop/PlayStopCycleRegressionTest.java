package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.ColliderGeometry;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayerComponent;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.reflect.Proxy;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A09 regression (follow-up of A07): many Play/Stop cycles in the editor's Play mode on the Reference Valley, a 3D scene with real
 * Jolt physics, a walking hero, scenario rules and water. Every cycle must start and stop cleanly and release its physics world, the
 * authored scene must come back unchanged, each cycle must replay the same way, and the Java heap kept after a cycle must not keep
 * growing. Native (Jolt) memory is not measured here.
 */
class PlayStopCycleRegressionTest {
    private static final File ASSETS = new File("../assets");
    private static final String SAMPLE = "samples/reference-valley-64-3d.json";
    private static final float FRAME = 1f / 60f;
    /** Cycles played; enough for a per-cycle leak of a runtime scene copy to show well above the bound below. */
    private static final int CYCLES = 25;
    /** Cycles played before the heap is first measured, so class loading and caches are warm. */
    private static final int WARM_UP_CYCLES = 5;
    /** Frames simulated per cycle (half a second). */
    private static final int FRAMES_PER_CYCLE = 30;
    /** Allowed growth of the retained heap between the warm-up and the last cycle. */
    private static final long MAX_RETAINED_GROWTH_BYTES = 48L * 1024 * 1024;
    /** How far the hero may end from where the first cycle left it, in scene units. */
    private static final float REPLAY_TOLERANCE = 0.01f;

    private static Input previousInput;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
        previousInput = Gdx.input;
        // No keys held: the profile step reads the keyboard through Gdx.input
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

    private static EditorState openSample() throws IOException {
        EditorState editor = new EditorState();
        EditorApplication.registerComponentSerializers(editor.getSerializer().getRegistry());
        Scene scene = editor.getSerializer().fromJson(Files.readString(new File(ASSETS, SAMPLE).toPath()));
        scene.setHeightFields(new TerrainHeightFields(new TerrainLibrary(AssetSource.directory(ASSETS))));
        scene.setColliderGeometry(new ColliderGeometry(null));
        editor.setActiveScene(scene);
        return editor;
    }

    private static long retainedHeapBytes() {
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        for (int i = 0; i < 3; i++) {
            System.gc();
        }
        return memory.getHeapMemoryUsage().getUsed();
    }

    @Test
    void shouldReplayTheValleyIdenticallyAndReleaseEveryCycleOverManyPlayStopCycles() throws IOException {
        EditorState editor = openSample();
        Scene authored = editor.getActiveScene();
        String authoredBefore = editor.getSerializer().toJson(authored);
        Entity hero = authored.getAllEntities().stream()
            .filter(entity -> entity.getComponent(PlayerComponent.class) != null).findFirst().orElse(null);
        assertNotNull(hero, "the valley has a player");
        PlayModeController play = new PlayModeController(editor);
        editor.setPlayModeController(play);

        Vector3 firstEnd = null;
        long heapAfterWarmUp = 0;
        for (int cycle = 0; cycle < CYCLES; cycle++) {
            assertTrue(play.play(), "cycle " + cycle + " starts: " + editor.getStatusMessage());
            assertNotNull(play.getPhysicsSystem3D(), "cycle " + cycle + " has a 3D physics world");
            for (int frame = 0; frame < FRAMES_PER_CYCLE; frame++) {
                play.update(FRAME);
            }
            Vector3 end = play.getRuntimeScene().findEntityById(hero.getId()).getTransform().getWorldPosition().cpy();
            play.stop();
            assertTrue(play.isStopped(), "cycle " + cycle + " stops");
            assertTrue(!editor.getStatusMessage().contains("disposal warning"),
                "cycle " + cycle + " disposes cleanly: " + editor.getStatusMessage());
            assertNull(play.getPhysicsSystem3D(), "cycle " + cycle + " releases its physics world");
            assertNull(play.getRuntimeScene(), "cycle " + cycle + " drops its runtime scene");

            if (firstEnd == null) {
                firstEnd = end;
            } else {
                assertTrue(end.epsilonEquals(firstEnd, REPLAY_TOLERANCE),
                    "cycle " + cycle + " replays like the first: " + end + " vs " + firstEnd);
            }
            if (cycle == WARM_UP_CYCLES - 1) {
                heapAfterWarmUp = retainedHeapBytes();
            }
        }
        long growth = retainedHeapBytes() - heapAfterWarmUp;
        System.out.printf("PlayStopCycleRegressionTest: retained heap growth over %d cycles after warm-up: %.1f MB%n",
            CYCLES - WARM_UP_CYCLES, growth / (1024.0 * 1024.0));

        assertTrue(growth < MAX_RETAINED_GROWTH_BYTES, "retained heap grew by " + growth / (1024 * 1024) + " MB over "
            + (CYCLES - WARM_UP_CYCLES) + " cycles");
        assertEquals(authoredBefore, editor.getSerializer().toJson(editor.getActiveScene()),
            "the authored valley is unchanged after " + CYCLES + " Play/Stop cycles");
    }
}
