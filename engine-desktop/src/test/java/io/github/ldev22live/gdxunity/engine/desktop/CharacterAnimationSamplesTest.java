package io.github.ldev22live.gdxunity.engine.desktop;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine.State;
import io.github.ldev22live.gdxunity.engine.render.components.CharacterAnimationComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.Transform;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.BoxCollider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntime;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntimeComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The four simplified cartoon samples (TD-121) in the game runtime, each saved and opened again first, as a user would: the KayKit
 * hero plays its own Idle, then Run with the movement keys, Walk with Shift, and Attack (the Yard's Ranger: Shoot) with F; each has
 * one goal, a trigger area that the scenario rules end in victory; nothing fails. Jolt physics, no graphics (the clip lengths are those
 * of the files, given because a headless session loads no model).
 */
class CharacterAnimationSamplesTest {
    private static final float FRAME = 1f / 60f;
    /** The clips tools/merge_kaykit_clips.py gives every KayKit adventurer, with lengths of about theirs. */
    private static final Map<String, Float> KAYKIT_CLIPS = Map.ofEntries(Map.entry("Idle", 2f), Map.entry("Walk", 1.07f),
        Map.entry("Run", 0.73f), Map.entry("Jump", 0.73f), Map.entry("Fall", 0.67f), Map.entry("Land", 0.53f),
        Map.entry("Attack", 1.07f), Map.entry("Block", 1f), Map.entry("Shoot", 1.2f), Map.entry("Interact", 1.4f),
        Map.entry("Hit", 0.6f), Map.entry("Death", 1.6f));

    private final AssetSource project = AssetSource.directory(new File("../assets"));
    private final Set<Integer> held = new HashSet<>();
    private GameSession session;

    @BeforeAll
    static void init() {
        GdxNativesLoader.load();
    }

    @AfterEach
    void tearDown() {
        if (session != null) {
            session.dispose();
        }
    }

    @Test
    void shouldPlayTheValleyKnightsClipsAfterSavingAndOpeningAgain() throws IOException {
        check("samples/action-rpg-valley-3d.json", "Hero", "Attack", "Chest Area");
    }

    @Test
    void shouldPlayTheCourtyardBarbariansClipsAfterSavingAndOpeningAgain() throws IOException {
        check("samples/action-rpg-iso-25d.json", "Hero", "Attack", "Treasure Area");
    }

    @Test
    void shouldPlayTheYardRangersClipsWithShootAsItsAttackAfterSavingAndOpeningAgain() throws IOException {
        check("samples/third-person-yard-3d.json", "Gunner", "Shoot", "Target Range Area");
    }

    @Test
    void shouldPlayThePlatformerRoguesClipsAfterSavingAndOpeningAgain() throws IOException {
        check("samples/platformer-profile-3d.json", "Jumper", "Attack", "Flag Area");
    }

    private void check(String sample, String heroName, String attackClip, String goalArea) throws IOException {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        GameComponentSerializers.registerAll(registry);
        SceneSerializer serializer = new SceneSerializer(registry);
        String saved = serializer.toJson(GameSession.loadScene(project, sample));
        Scene scene = serializer.fromJson(saved);
        assertEquals(saved, serializer.toJson(scene), sample + ": saving again changes nothing");

        session = new GameSession(project, scene, new ScriptRegistry(), GameSession.CONSOLE);
        session.setInput(held::contains);
        assertEquals(List.of(), session.start(), sample + " plays with its genre and mode alone");
        Entity hero = scene.findEntityByName(heroName);
        ModelComponent look = lookOf(hero);
        look.setModelInfo(new ModelComponent.ModelInfo(KAYKIT_CLIPS, null, 23, null));
        CharacterAnimationComponent animation = look.getEntity().getComponent(CharacterAnimationComponent.class);
        assertNotNull(animation, sample + ": the hero's look has a Character Animation");
        assertEquals(List.of(), animation.missingStates(), sample + ": the KayKit hero has a clip for every state");
        run(40);
        assertEquals(State.IDLE, animation.getState(), sample);
        assertEquals("Idle", look.getAnimation(), sample);

        held.add(Keys.W);
        run(25);
        assertEquals(State.RUN, animation.getState(), sample + ": moving at the profile's speed runs");
        assertEquals("Run", look.getAnimation(), sample);
        held.add(Keys.SHIFT_LEFT);
        run(25);
        assertEquals(State.WALK, animation.getState(), sample + ": Shift walks");
        assertEquals("Walk", look.getAnimation(), sample);
        held.clear();
        run(30);
        assertEquals(State.IDLE, animation.getState(), sample);

        held.add(Keys.F);
        run(3);
        assertEquals(State.ATTACK, animation.getState(), sample + ": F attacks");
        assertEquals(attackClip, look.getAnimation(), sample);
        held.clear();
        run(100);
        assertEquals(State.IDLE, animation.getState(), sample + ": the attack plays once");

        Entity area = scene.findEntityByName(goalArea);
        assertNotNull(area, sample + ": its goal area");
        assertTrue(area.getComponent(BoxCollider3DComponent.class).isTrigger(), sample + ": the goal area is a trigger");
        ScenarioRuntime rules = scene.findEntityByName(ScenarioRuntimeComponent.ENTITY_NAME).getComponent(ScenarioRuntimeComponent.class)
            .getRuntime();
        assertEquals(List.of(), rules.getSkipped(), sample + ": every rule runs");
        assertEquals(1, rules.getObjectives().size(), sample + ": one goal");
        assertFalse(rules.getObjectives().getFirst().complete(), sample + ": not reached by standing at the start");
        assertEquals(null, rules.getResult(), sample + ": the game is still on");
        assertEquals(List.of(), session.getRuntimeErrors(), sample);
    }

    private void run(int frames) {
        for (int i = 0; i < frames; i++) {
            session.update(FRAME);
        }
    }

    private static ModelComponent lookOf(Entity hero) {
        for (Transform child : hero.getTransform().getChildren()) {
            ModelComponent model = child.getEntity().getComponent(ModelComponent.class);
            if (model != null) {
                return model;
            }
        }
        throw new AssertionError(hero.getName() + " has no model below it");
    }
}
