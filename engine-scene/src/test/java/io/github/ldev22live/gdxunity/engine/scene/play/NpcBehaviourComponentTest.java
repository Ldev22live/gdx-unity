package io.github.ldev22live.gdxunity.engine.scene.play;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.navigation.NavAgent3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.navigation.NavMeshBoundsComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.BoxCollider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.NpcBehaviourComponent.Behaviour;
import io.github.ldev22live.gdxunity.engine.scene.play.serialization.NpcBehaviourComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.play.serialization.PlayerComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TD-117: the fixed NPC behaviours, how they walk (straight or by navigation), and how they are saved. */
class NpcBehaviourComponentTest {
    private static final float FRAME = 1f / 60f;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    private static NpcBehaviourComponent npc(Scene scene, Behaviour behaviour, float x, float z) {
        Entity entity = scene.createEntity("NPC");
        entity.getTransform().setLocalPosition(x, 0f, z);
        NpcBehaviourComponent npc = new NpcBehaviourComponent();
        npc.setBehaviour(behaviour);
        entity.addComponent(npc);
        return npc;
    }

    private static Entity player(Scene scene, float x, float z) {
        Entity player = scene.createEntity("Player");
        player.getTransform().setLocalPosition(x, 0f, z);
        player.addComponent(new PlayerComponent());
        return player;
    }

    private static void run(Scene scene, float seconds) {
        for (float t = 0f; t < seconds; t += FRAME) {
            scene.update(FRAME);
        }
    }

    private static Vector3 at(NpcBehaviourComponent npc) {
        return npc.getEntity().getTransform().getWorldPosition();
    }

    private static float flatDistance(Vector3 a, Vector3 b) {
        return (float) Math.hypot(a.x - b.x, a.z - b.z);
    }

    @Test
    void shouldStandStillWhenIdleEvenWithThePlayerClose() {
        Scene scene = new Scene("Idle");
        NpcBehaviourComponent npc = npc(scene, Behaviour.IDLE, 100f, 100f);
        player(scene, 150f, 100f);

        run(scene, 2f);

        assertEquals(new Vector3(100f, 0f, 100f), at(npc));
        assertFalse(npc.isWalking());
    }

    @Test
    void shouldWanderWithinItsRadiusOfWhereItStarted() {
        Scene scene = new Scene("Wander");
        NpcBehaviourComponent npc = npc(scene, Behaviour.WANDER, 500f, -300f);
        npc.setRange(300f);
        npc.setPause(0.2f);
        Vector3 home = new Vector3(500f, 0f, -300f);
        float farthest = 0f;

        for (int second = 0; second < 30; second++) {
            run(scene, 1f);
            farthest = Math.max(farthest, flatDistance(at(npc), home));
            assertTrue(flatDistance(at(npc), home) <= 300f + 1f, "stays within its radius: " + at(npc));
        }

        assertTrue(farthest > 50f, "it walks about, " + farthest + " at most");
    }

    @Test
    void shouldPatrolToTheFarEndAndBack() {
        Scene scene = new Scene("Patrol");
        NpcBehaviourComponent npc = npc(scene, Behaviour.PATROL, 0f, 0f);
        npc.setPatrolOffsetX(400f);
        npc.setPatrolOffsetZ(0f);
        npc.setSpeed(200f);
        npc.setPause(0.5f);

        run(scene, 2.1f);
        assertEquals(400f, at(npc).x, NpcBehaviourComponent.ARRIVE_DISTANCE + 1f, "at the far end after 2 s of walking, waiting");
        assertEquals(90f, npc.getEntity().getTransform().getLocalRotation().getYaw(), 0.5f, "facing +X, where it walked");

        float nearestHome = Float.MAX_VALUE;
        for (float t = 0f; t < 3f; t += FRAME) {
            scene.update(FRAME);
            nearestHome = Math.min(nearestHome, Math.abs(at(npc).x));
        }
        assertTrue(nearestHome <= NpcBehaviourComponent.ARRIVE_DISTANCE + 1f, "and back where it started: " + nearestHome);
    }

    @Test
    void shouldFollowThePlayerInRangeAndStopShortOfIt() {
        Scene scene = new Scene("Follow");
        NpcBehaviourComponent npc = npc(scene, Behaviour.FOLLOW_PLAYER, 0f, 0f);
        npc.setRange(800f);
        Entity player = player(scene, 600f, 0f);

        run(scene, 5f);

        float gap = flatDistance(at(npc), player.getTransform().getWorldPosition());
        assertEquals(NpcBehaviourComponent.FOLLOW_STOP_DISTANCE, gap, 5f, "stops a little way short of the player");
        player.getTransform().setLocalPosition(3000f, 0f, 0f);
        Vector3 before = at(npc);
        run(scene, 1f);
        assertEquals(before, at(npc), "a player out of range is not followed");
    }

    @Test
    void shouldChaseThePlayerInRangeAllTheWayAndGoHomeWhenItGetsAway() {
        Scene scene = new Scene("Chase");
        NpcBehaviourComponent npc = npc(scene, Behaviour.CHASE_PLAYER, 0f, 0f);
        npc.setRange(500f);
        npc.setSpeed(300f);
        Entity player = player(scene, 700f, 0f);

        run(scene, 1f);
        assertEquals(new Vector3(), at(npc), "the player is out of range");
        assertFalse(npc.isChasing());

        player.getTransform().setLocalPosition(450f, 0f, 0f);
        run(scene, 2f);
        assertTrue(npc.isChasing());
        assertTrue(flatDistance(at(npc), player.getTransform().getWorldPosition()) <= NpcBehaviourComponent.ARRIVE_DISTANCE + 5f,
            "it runs all the way to the player: " + at(npc));

        player.getTransform().setLocalPosition(450f + 500f * NpcBehaviourComponent.CHASE_GIVE_UP_FACTOR + 400f, 0f, 0f);
        run(scene, 4f);
        assertFalse(npc.isChasing(), "the player got away");
        assertTrue(flatDistance(at(npc), new Vector3()) <= NpcBehaviourComponent.ARRIVE_DISTANCE + 5f, "it went home: " + at(npc));
    }

    @Test
    void shouldWalkRoundAWallThroughItsNavAgentWhenTheSceneHasNavigation() {
        Scene scene = new Scene("Room");
        Entity ground = scene.createEntity("Ground");
        ground.getTransform().setLocalPosition(0f, -10f, 0f);
        ground.addComponent(new BoxCollider3DComponent(new Vector3(2000f, 20f, 2000f)));
        scene.createEntity("Bounds").addComponent(new NavMeshBoundsComponent());
        Entity wall = scene.createEntity("Wall");
        wall.getTransform().setLocalPosition(0f, 100f, 0f);
        wall.addComponent(new BoxCollider3DComponent(new Vector3(40f, 200f, 800f)));
        NpcBehaviourComponent npc = npc(scene, Behaviour.CHASE_PLAYER, -500f, 0f);
        NavAgent3DComponent agent = npc.getEntity().addComponent(new NavAgent3DComponent());
        npc.setRange(1500f);
        npc.setSpeed(400f);
        Entity player = player(scene, 500f, 0f);

        for (float t = 0f; t < 8f; t += FRAME) {
            scene.update(FRAME);
            Vector3 now = at(npc);
            assertFalse(Math.abs(now.x) < 20f && Math.abs(now.z) < 400f, "never walks through the wall: " + now);
        }

        assertEquals(npc.getSpeed(), agent.getSpeed(), "the agent walks at the NPC's speed");
        assertTrue(flatDistance(at(npc), player.getTransform().getWorldPosition()) <= 60f, "reached the player round the wall: " + at(npc));
    }

    @Test
    void shouldRefuseSettingsOutOfRangeAndCopyEverySetting() {
        NpcBehaviourComponent npc = new NpcBehaviourComponent();
        assertThrows(IllegalArgumentException.class, () -> npc.setSpeed(0f));
        assertThrows(IllegalArgumentException.class, () -> npc.setRange(Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> npc.setPause(-1f));
        assertThrows(IllegalArgumentException.class, () -> npc.setPatrolOffsetX(Float.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> Behaviour.parse("dance"));
        assertEquals(Behaviour.FOLLOW_PLAYER, Behaviour.parse("follow_player"));

        npc.setBehaviour(Behaviour.PATROL);
        npc.setSpeed(123f);
        npc.setRange(456f);
        npc.setPatrolOffsetX(-70f);
        npc.setPatrolOffsetZ(80f);
        npc.setPause(3f);
        npc.setEnabled(false);
        NpcBehaviourComponent copy = npc.copy();

        assertEquals(Behaviour.PATROL, copy.getBehaviour());
        assertEquals(123f, copy.getSpeed());
        assertEquals(456f, copy.getRange());
        assertEquals(-70f, copy.getPatrolOffsetX());
        assertEquals(80f, copy.getPatrolOffsetZ());
        assertEquals(3f, copy.getPause());
        assertFalse(copy.isEnabled());
    }

    @Test
    void shouldSaveEverySettingAndRefuseAnUnknownBehaviour() {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        registry.register(new NpcBehaviourComponentSerializer());
        registry.register(new PlayerComponentSerializer());
        SceneSerializer serializer = new SceneSerializer(registry);
        Scene scene = new Scene("Saved");
        NpcBehaviourComponent npc = npc(scene, Behaviour.WANDER, 0f, 0f);
        npc.setSpeed(150f);
        npc.setRange(250f);
        npc.setPatrolOffsetZ(-30f);
        npc.setPause(1.5f);

        String json = serializer.toJson(scene);
        NpcBehaviourComponent loaded = serializer.fromJson(json).findEntityById(npc.getEntity().getId())
            .getComponent(NpcBehaviourComponent.class);

        assertNotNull(loaded);
        assertEquals(Behaviour.WANDER, loaded.getBehaviour());
        assertEquals(150f, loaded.getSpeed());
        assertEquals(250f, loaded.getRange());
        assertEquals(-30f, loaded.getPatrolOffsetZ());
        assertEquals(1.5f, loaded.getPause());
        assertTrue(json.contains("\"behaviour\":\"WANDER\"") || json.contains("\"behaviour\": \"WANDER\""), json);
        String broken = json.replace("WANDER", "DANCE");
        assertThrows(SceneSerializationException.class, () -> serializer.fromJson(broken));
    }
}
