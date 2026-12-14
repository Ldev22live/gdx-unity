package io.github.ldev22live.gdxunity.engine.render.components;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine.State;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.CharacterAnimationComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.PreservedFields;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.CharacterController3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.InputMapping;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayerComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntime;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntimeComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;
import com.badlogic.gdx.Input.Keys;
import org.junit.jupiter.api.Test;

import java.io.StringWriter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link CharacterAnimationComponent} (TD-121) on a hero whose model is a child, as in the samples: clips found by name, fallbacks
 * for clips a model lacks, attack, death (also when the scenario is lost), and the saved settings. Ground and air states with real
 * physics are covered by the editor's sample acceptance test.
 */
class CharacterAnimationComponentTest {
    private static final float FRAME = 1f / 60f;
    /** The clips of a KayKit hero after tools/merge_kaykit_clips.py. */
    private static final Map<String, Float> KAYKIT = Map.of("Idle", 2f, "Walk", 1f, "Run", 0.8f, "Jump", 0.6f, "Fall", 0.7f,
        "Land", 0.5f, "Attack", 0.9f, "Death", 1.5f, "Shoot", 1f);
    /** The clips of a Gobkit character: no Jump, Fall or Land. */
    private static final Map<String, Float> GOBKIT = Map.of("Idle", 2f, "Walk", 1f, "Run", 0.8f, "Attack", 0.9f, "Death", 1.5f,
        "Hit", 0.4f, "Special", 1.2f);

    private final Scene scene = new Scene("Yard");
    private final Entity hero = scene.createEntity("Hero");
    private final Entity look = scene.createEntity("Hero Look");
    private final ModelComponent model = new ModelComponent("models/hero.glb");
    private final CharacterAnimationComponent animation = new CharacterAnimationComponent();

    private CharacterAnimationComponent hero(Map<String, Float> clips) {
        hero.addComponent(new CharacterController3DComponent());
        hero.addComponent(new PlayerComponent());
        look.getTransform().setParent(hero.getTransform());
        model.setModelInfo(new ModelComponent.ModelInfo(clips, null, 23, null));
        look.addComponent(model);
        hero.addComponent(animation);
        return animation;
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            scene.update(FRAME);
        }
    }

    @Test
    void shouldFindEachStatesClipByNameWithCommonSpellings() {
        List<String> clips = List.of("Idle_A", "Walking_A", "Running", "Jump_Start", "jump_idle", "Jump_Land", "Punch", "Dead");
        assertEquals(Optional.of("Idle_A"), CharacterAnimationComponent.namedClip(State.IDLE, clips));
        assertEquals(Optional.of("Walking_A"), CharacterAnimationComponent.namedClip(State.WALK, clips));
        assertEquals(Optional.of("Running"), CharacterAnimationComponent.namedClip(State.RUN, clips));
        assertEquals(Optional.of("Jump_Start"), CharacterAnimationComponent.namedClip(State.JUMP, clips));
        assertEquals(Optional.of("jump_idle"), CharacterAnimationComponent.namedClip(State.FALL, clips));
        assertEquals(Optional.of("Jump_Land"), CharacterAnimationComponent.namedClip(State.LAND, clips));
        assertEquals(Optional.of("Punch"), CharacterAnimationComponent.namedClip(State.ATTACK, clips));
        assertEquals(Optional.of("Dead"), CharacterAnimationComponent.namedClip(State.DEATH, clips));
    }

    @Test
    void shouldUseAChosenClipOnlyWhenTheModelHasIt() {
        CharacterAnimationComponent component = hero(KAYKIT);
        component.setClip(State.ATTACK, "Shoot");
        assertEquals(Optional.of("Shoot"), component.clipFor(State.ATTACK, KAYKIT.keySet()));
        component.setClip(State.DEATH, "Explode");
        assertEquals(Optional.empty(), component.clipFor(State.DEATH, KAYKIT.keySet()), "a clip the model lacks is never played");
        assertEquals(List.of("Death: Explode"), component.unknownClips());
        component.setClip(State.DEATH, " ");
        assertEquals(Optional.of("Death"), component.clipFor(State.DEATH, KAYKIT.keySet()), "blank goes back to automatic");
    }

    @Test
    void shouldStandInIdleAndReportNothingMissingForAKayKitHero() {
        hero(KAYKIT);
        frames(2);
        assertEquals(State.IDLE, animation.getState());
        assertEquals("Idle", model.getAnimation());
        assertTrue(model.isPlaying());
        assertTrue(model.isLoop());
        assertEquals(List.of(), animation.missingStates());
    }

    @Test
    void shouldReportTheJumpFallAndLandAGobkitCharacterDoesNotHave() {
        hero(GOBKIT);
        assertEquals(List.of(State.JUMP, State.FALL, State.LAND), animation.missingStates());
    }

    @Test
    void shouldAttackOncePerPressOfTheFireKeyAndReturnToIdle() {
        hero(KAYKIT);
        Set<Integer> held = new HashSet<>();
        animation.setAttackInput(InputMapping.defaults(), held::contains);
        frames(2);
        held.add(Keys.F);
        frames(2);
        assertEquals(State.ATTACK, animation.getState());
        assertEquals("Attack", model.getAnimation());
        assertFalse(model.isLoop(), "an attack plays once");
        frames((int) (0.9f / FRAME) + 5);
        assertEquals(State.IDLE, animation.getState(), "holding the key does not attack again");
        assertEquals("Idle", model.getAnimation());
        held.clear();
        frames(1);
        held.add(Keys.F);
        frames(2);
        assertEquals(State.ATTACK, animation.getState(), "a new press attacks again");
    }

    @Test
    void shouldRefuseToAttackWithoutAnAttackClip() {
        hero(Map.of("Idle", 1f, "Walk", 1f));
        frames(1);
        assertFalse(animation.attack());
        frames(2);
        assertEquals(State.IDLE, animation.getState());
    }

    @Test
    void shouldPlayDeathOnceAndHoldItUntilRevived() {
        hero(KAYKIT);
        frames(1);
        assertTrue(animation.die());
        frames(2);
        assertEquals(State.DEATH, animation.getState());
        assertEquals("Death", model.getAnimation());
        assertFalse(model.isLoop());
        assertEquals(1.5f, animation.getDeathDuration(), 1e-5f);
        frames(200);
        assertEquals(State.DEATH, animation.getState(), "death lasts");
        assertFalse(model.isPlaying(), "held on the clip's last pose");
        animation.revive();
        frames(2);
        assertEquals(State.IDLE, animation.getState());
        assertEquals("Idle", model.getAnimation());
    }

    @Test
    void shouldDieWhenTheScenarioIsLost() {
        hero(KAYKIT);
        scene.setPreservedFields(PreservedFields.of(Map.of(Scene.SCENARIO_MEMBER, """
            {"version": 1, "players": [{"id": "p1", "name": "One", "color": "#2f6fdf"}],
             "rules": [{"id": "6f1c2a4e-2b7d-4c55-9a51-0d6b1e7a3f10", "name": "Too slow", "enabled": true, "once": true,
                        "when": {"type": "timer", "seconds": 0.1}, "then": [{"type": "endScenario", "result": "defeat"}]}]}""")));
        ScenarioRuntime runtime = ScenarioRuntime.create(scene, message -> { });
        scene.createEntity(ScenarioRuntimeComponent.ENTITY_NAME).addComponent(new ScenarioRuntimeComponent(runtime));
        frames(2);
        assertEquals(State.IDLE, animation.getState());
        frames(20);
        assertEquals(ScenarioRuntime.Result.DEFEAT, runtime.getResult(), () -> "skipped: " + runtime.getSkipped());
        frames(2);
        assertEquals(State.DEATH, animation.getState());
    }

    @Test
    void shouldKeepTheRestPoseWithoutAnIdleClip() {
        hero(Map.of("Wave", 1f));
        model.setAnimation("Wave");
        frames(2);
        assertNull(model.getAnimation(), "no idle clip: the rest pose, not some other clip");
        assertEquals(List.of(State.values()), animation.missingStates());
    }

    @Test
    void shouldSaveOnlyTheChosenClipsAndTheSettings() {
        CharacterAnimationComponent component = new CharacterAnimationComponent();
        component.setClip(State.ATTACK, "Shoot");
        component.setWalkSpeed(150f);
        component.setRunSpeed(420f);
        component.setRunFrom(240f);
        component.setFadeSeconds(0.2f);
        CharacterAnimationComponentSerializer serializer = new CharacterAnimationComponentSerializer();

        String saved = write(serializer, component);
        CharacterAnimationComponent loaded = serializer.deserialize(new JsonReader().parse(saved), new Json());

        assertTrue(saved.contains("\"attack\":\"Shoot\""), saved);
        assertFalse(saved.contains("idle"), "automatic clips are not written: " + saved);
        assertEquals(Map.of(State.ATTACK, "Shoot"), loaded.getClips());
        assertEquals(150f, loaded.getWalkSpeed());
        assertEquals(420f, loaded.getRunSpeed());
        assertEquals(240f, loaded.getRunFrom());
        assertEquals(0.2f, loaded.getFadeSeconds());
        CharacterAnimationComponent defaults = serializer.deserialize(new JsonReader().parse("{}"), new Json());
        assertEquals(CharacterAnimationComponent.DEFAULT_RUN_FROM, defaults.getRunFrom());
        assertThrows(SceneSerializationException.class,
            () -> serializer.deserialize(new JsonReader().parse("{\"clips\": {\"dance\": \"Dance\"}}"), new Json()));
        assertThrows(SceneSerializationException.class,
            () -> serializer.deserialize(new JsonReader().parse("{\"runFrom\": 1}"), new Json()));
    }

    private static String write(CharacterAnimationComponentSerializer serializer, CharacterAnimationComponent component) {
        StringWriter out = new StringWriter();
        Json json = new Json(JsonWriter.OutputType.json);
        json.setWriter(out);
        json.writeObjectStart();
        serializer.serialize(component, json);
        json.writeObjectEnd();
        return out.toString();
    }
}
