package io.github.ldev22live.gdxunity.engine.render.components;

import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine;
import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine.State;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Transform;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.CharacterController3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.PhysicsSystem3D;
import io.github.ldev22live.gdxunity.engine.scene.play.InputAction;
import io.github.ldev22live.gdxunity.engine.scene.play.InputMapping;
import io.github.ldev22live.gdxunity.engine.scene.play.InputSource;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayerComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntime;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntimeComponent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Plays a 3D character's own clips by what it does (TD-121): Idle, Walk, Run, Jump, Fall, Land, Attack and Death, blending from one
 * to the next ({@link ModelComponent#crossFadeTo}). Put it on a character's model, or on the character with its model below it; the
 * moving body is the nearest entity up the tree, itself included, with a Character Controller 3D. It works with any mover: a genre
 * profile's, a script's or a graph's.
 *
 * <p><b>Clips.</b> Each state uses the clip set for it, or else the model's clip named for it (case does not matter, and common
 * names are known: "Running", "Jump_Land", "dead"…). A clip the model does not have is never played. A state without a clip falls
 * back: Run walks faster, Walk runs slower, Jump and Fall stand in for each other, Land is skipped, Idle is the rest pose, and Attack
 * and Death do nothing; {@link #missingStates()} lists them.
 *
 * <p><b>Speed.</b> Walk and Run play at the character's ground speed over {@link #getWalkSpeed()} and {@link #getRunSpeed()} (the
 * speeds at which their clips' feet keep up), between {@link #MIN_PLAYBACK} and {@link #MAX_PLAYBACK} times.
 *
 * <p><b>Attack and Death.</b> {@link #attack()} and {@link #die()} are for scripts and graphs; during a genre profile's Play the
 * fire key attacks ({@link #setAttackInput}). A player character also dies when the scenario ends in defeat, and a profile that
 * puts a falling player back plays Death first. The settings are saved; the state is not.
 */
public class CharacterAnimationComponent extends BaseComponent {
    /** Ground speed, scene units per second, at which the Walk clip plays at its own rate (about 1.6 m/s). */
    public static final float DEFAULT_WALK_SPEED = 160f;
    /** Ground speed, scene units per second, at which the Run clip plays at its own rate (4 m/s). */
    public static final float DEFAULT_RUN_SPEED = 400f;
    /** Ground speed from which the character runs, scene units per second. */
    public static final float DEFAULT_RUN_FROM = 260f;
    /** How long a change of clip blends, seconds. */
    public static final float DEFAULT_FADE_SECONDS = 0.15f;
    /** Slowest rate a Walk or Run clip plays at. */
    public static final float MIN_PLAYBACK = 0.5f;
    /** Fastest rate a Walk or Run clip plays at. */
    public static final float MAX_PLAYBACK = 2.2f;
    /** The longest a fall respawn waits for Death to play before putting the player back, seconds. */
    public static final float MAX_DEATH_WAIT = 2f;

    /** Clip names looked for when a state has no clip set, lower case, in order. */
    private static final Map<State, List<String>> KNOWN_NAMES = new EnumMap<>(Map.of(
        State.IDLE, List.of("idle", "idle_a", "idle_b"),
        State.WALK, List.of("walk", "walking", "walking_a"),
        State.RUN, List.of("run", "running", "running_a"),
        State.JUMP, List.of("jump", "jump_start"),
        State.FALL, List.of("fall", "falling", "jump_idle"),
        State.LAND, List.of("land", "landing", "jump_land"),
        State.ATTACK, List.of("attack", "punch", "melee_1h_attack_chop"),
        State.DEATH, List.of("death", "dead", "die", "death_a")));

    private final EnumMap<State, String> clips = new EnumMap<>(State.class);
    private float walkSpeed = DEFAULT_WALK_SPEED;
    private float runSpeed = DEFAULT_RUN_SPEED;
    private float runFrom = DEFAULT_RUN_FROM;
    private float fadeSeconds = DEFAULT_FADE_SECONDS;

    // Runtime only
    private ModelComponent model;
    private Entity body;
    private CharacterAnimationStateMachine machine;
    private State applied;
    private InputMapping attackKeys;
    private InputSource attackInput;
    private boolean attackHeld;
    private boolean pendingDeath;
    private boolean defeatSeen;
    /** Each state's clip with its fallback (null: none), its own clip, and what they were worked out from; rebuilt on a change. */
    private final EnumMap<State, String> played = new EnumMap<>(State.class);
    private final EnumMap<State, String> own = new EnumMap<>(State.class);
    /** The model's info the clips were worked out from: a new one is set whenever the model is (re)loaded. */
    private ModelComponent.ModelInfo resolvedFrom;
    private int clipsRevision;
    private int resolvedRevision = -1;

    public CharacterAnimationComponent() {
    }

    // --- Settings (saved) ---

    /** The clip set for {@code state}, or null for the model's clip named for it. */
    public String getClip(State state) {
        return clips.get(Objects.requireNonNull(state, "state cannot be null"));
    }

    /** Sets the clip for {@code state}; null or blank goes back to the clip named for it. */
    public void setClip(State state, String clip) {
        Objects.requireNonNull(state, "state cannot be null");
        if (clip == null || clip.isBlank()) {
            clips.remove(state);
        } else {
            clips.put(state, clip.trim());
        }
        clipsRevision++;
    }

    public float getWalkSpeed() {
        return walkSpeed;
    }

    public void setWalkSpeed(float walkSpeed) {
        this.walkSpeed = positive("walkSpeed", walkSpeed);
    }

    public float getRunSpeed() {
        return runSpeed;
    }

    public void setRunSpeed(float runSpeed) {
        this.runSpeed = positive("runSpeed", runSpeed);
    }

    /** Ground speed from which the character runs rather than walks. */
    public float getRunFrom() {
        return runFrom;
    }

    public void setRunFrom(float runFrom) {
        if (!(runFrom > CharacterAnimationStateMachine.MOVING_SPEED) || !Float.isFinite(runFrom)) {
            throw new IllegalArgumentException("runFrom must be above " + CharacterAnimationStateMachine.MOVING_SPEED + ", got: " + runFrom);
        }
        this.runFrom = runFrom;
    }

    public float getFadeSeconds() {
        return fadeSeconds;
    }

    public void setFadeSeconds(float fadeSeconds) {
        if (!(fadeSeconds >= 0f) || !Float.isFinite(fadeSeconds)) {
            throw new IllegalArgumentException("fadeSeconds must be 0 or more, got: " + fadeSeconds);
        }
        this.fadeSeconds = fadeSeconds;
    }

    // --- Clips the model has ---

    /**
     * The clip {@code state} plays with a model whose clips are {@code available}: the clip set for it when the model has it, else
     * the model's clip named for it. Empty when there is none; a set clip the model lacks is not played.
     */
    public Optional<String> clipFor(State state, Collection<String> available) {
        Objects.requireNonNull(available, "available cannot be null");
        String chosen = getClip(state);
        if (chosen != null) {
            return available.contains(chosen) ? Optional.of(chosen) : Optional.empty();
        }
        return namedClip(state, available);
    }

    /** The model's clip named for {@code state}, case ignored ("Idle", "idle", "Idle_A", "Running"…). */
    public static Optional<String> namedClip(State state, Collection<String> available) {
        Objects.requireNonNull(state, "state cannot be null");
        for (String name : KNOWN_NAMES.get(state)) {
            for (String clip : available) {
                if (clip.toLowerCase(Locale.ROOT).equals(name)) {
                    return Optional.of(clip);
                }
            }
        }
        return Optional.empty();
    }

    /** The states the model has no clip for (a fallback plays instead), in order; empty until the model has loaded. */
    public List<State> missingStates() {
        List<State> missing = new ArrayList<>();
        Collection<String> available = availableClips();
        if (available.isEmpty()) {
            return missing;
        }
        for (State state : State.values()) {
            if (clipFor(state, available).isEmpty()) {
                missing.add(state);
            }
        }
        return missing;
    }

    /** A set clip the model does not have, for the Inspector to say so; empty when every set clip exists or nothing has loaded. */
    public List<String> unknownClips() {
        List<String> unknown = new ArrayList<>();
        Collection<String> available = availableClips();
        if (available.isEmpty()) {
            return unknown;
        }
        clips.forEach((state, clip) -> {
            if (!available.contains(clip)) {
                unknown.add(state.label() + ": " + clip);
            }
        });
        return unknown;
    }

    // --- Play ---

    /**
     * During a genre profile's Play: the keys and input with which {@link InputAction#FIRE} attacks. Runtime only.
     */
    public void setAttackInput(InputMapping keys, InputSource input) {
        this.attackKeys = Objects.requireNonNull(keys, "keys cannot be null");
        this.attackInput = Objects.requireNonNull(input, "input cannot be null");
    }

    /**
     * Plays Attack once, from the next frame the character stands on the ground.
     *
     * @return false when the model has no attack clip or the character is dead
     */
    public boolean attack() {
        CharacterAnimationStateMachine states = machine();
        if (states == null || states.isDead() || clipFor(State.ATTACK, availableClips()).isEmpty()) {
            return false;
        }
        states.requestAttack();
        return true;
    }

    /**
     * Plays Death and stays dead until {@link #revive()}.
     *
     * @return whether the model has a death clip (without one the character only stops)
     */
    public boolean die() {
        CharacterAnimationStateMachine states = machine();
        if (states == null) {
            pendingDeath = true;
            return true;
        }
        states.die();
        return clipFor(State.DEATH, availableClips()).isPresent();
    }

    /** Alive again, standing (after a respawn). */
    public void revive() {
        pendingDeath = false;
        if (machine != null) {
            machine.revive();
        }
    }

    public boolean isDead() {
        return pendingDeath || (machine != null && machine.isDead());
    }

    /** The state shown now; Idle before the first frame. */
    public State getState() {
        return machine == null ? State.IDLE : machine.getState();
    }

    /** The length of the death clip, seconds; 0 without one or before the model has loaded. */
    public float getDeathDuration() {
        Optional<String> clip = clipFor(State.DEATH, availableClips());
        Float duration = clip.isPresent() && model != null ? model.getModelInfo().animationDurations().get(clip.get()) : null;
        return duration == null ? 0f : duration;
    }

    @Override
    public void onStart() {
        super.onStart();
        model = null;
        body = null;
        machine = null;
        applied = null;
        attackHeld = false;
        defeatSeen = false;
        resolvedFrom = null;
    }

    @Override
    public void onUpdate(float deltaTime) {
        CharacterAnimationStateMachine states = machine();
        if (states == null) {
            return;
        }
        if (pendingDeath) {
            pendingDeath = false;
            states.die();
        }
        readAttackKey();
        checkDefeat(states);
        boolean grounded = true;
        float groundSpeed = 0f;
        float upward = 0f;
        Entity mover = body();
        PhysicsSystem3D physics = getEntity().getScene() != null ? getEntity().getScene().getPhysics3D() : null;
        if (mover != null && physics != null && physics.hasCharacter(mover)) {
            Vector3 velocity = physics.getCharacterVelocity(mover);
            grounded = physics.isCharacterGrounded(mover);
            groundSpeed = (float) Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
            upward = velocity.y;
        }
        boolean oneShotFinished = applied != null && applied.playsOnce() && !model.isPlaying();
        State state = states.update(deltaTime, grounded, groundSpeed, upward, oneShotFinished);
        play(state, groundSpeed);
    }

    /** Plays the clip of {@code state} (with its fallback) and keeps Walk and Run in step with the ground speed. */
    private void play(State state, float groundSpeed) {
        resolveClips();
        String clip = played.get(state);
        if (state != applied) {
            applied = state;
            if (clip == null) {
                if (state == State.IDLE) {
                    model.setAnimation(null);
                }
                // Attack and Death without a clip: the pose stays where it is
                model.setPlaying(state != State.DEATH && model.getAnimation() != null);
                return;
            }
            if (state.playsOnce() && clip.equals(model.getAnimation())) {
                // The same one-shot clip again (a second attack): from its start
                model.setTime(0f);
            } else {
                model.crossFadeTo(clip, fadeSeconds);
            }
            // A jump clip standing in for Fall is held at its end, not looped
            model.setLoop(!state.playsOnce() && !(state == State.FALL && own.get(State.FALL) == null));
            model.setSpeed(1f);
            model.setPlaying(true);
        }
        if ((state == State.WALK || state == State.RUN) && clip != null) {
            float reference = clip.equals(own.get(State.RUN)) ? runSpeed : walkSpeed;
            model.setSpeed(Math.max(MIN_PLAYBACK, Math.min(MAX_PLAYBACK, groundSpeed / reference)));
        }
    }

    /** Works out every state's clip once, and again only when the model's clips or the chosen clips change (no per-frame work). */
    private void resolveClips() {
        ModelComponent.ModelInfo info = model.getModelInfo();
        if (info == resolvedFrom && resolvedRevision == clipsRevision) {
            return;
        }
        Collection<String> available = info.animationDurations().keySet();
        for (State state : State.values()) {
            own.put(state, clipFor(state, available).orElse(null));
            played.put(state, clipWithFallback(state, available));
        }
        resolvedFrom = info;
        resolvedRevision = clipsRevision;
    }

    private String clipWithFallback(State state, Collection<String> available) {
        Optional<String> chosen = clipFor(state, available);
        if (chosen.isPresent()) {
            return chosen.get();
        }
        return switch (state) {
            case RUN -> clipFor(State.WALK, available).orElse(null);
            case WALK -> clipFor(State.RUN, available).orElse(null);
            case JUMP -> clipFor(State.FALL, available).orElse(null);
            // A jump clip held at its end stands in for falling
            case FALL -> clipFor(State.JUMP, available).orElse(null);
            case LAND, IDLE, ATTACK, DEATH -> null;
        };
    }

    private void readAttackKey() {
        if (attackKeys == null) {
            return;
        }
        boolean pressed = attackKeys.isActive(InputAction.FIRE, attackInput);
        if (pressed && !attackHeld) {
            attack();
        }
        attackHeld = pressed;
    }

    /** A player character dies once when the scenario ends in defeat. */
    private void checkDefeat(CharacterAnimationStateMachine states) {
        if (defeatSeen || getEntity().getScene() == null) {
            return;
        }
        Entity mover = body();
        if (mover == null || mover.getComponent(PlayerComponent.class) == null) {
            return;
        }
        Entity rules = getEntity().getScene().findEntityByName(ScenarioRuntimeComponent.ENTITY_NAME);
        ScenarioRuntimeComponent scenario = rules == null ? null : rules.getComponent(ScenarioRuntimeComponent.class);
        if (scenario != null && scenario.getRuntime().getResult() == ScenarioRuntime.Result.DEFEAT) {
            defeatSeen = true;
            states.die();
        }
    }

    /** The state machine, made once the model has loaded and its clips are known; null before. */
    private CharacterAnimationStateMachine machine() {
        if (machine != null) {
            return machine;
        }
        if (model == null) {
            model = findModel(getEntity());
        }
        Collection<String> available = availableClips();
        if (available.isEmpty()) {
            return null;
        }
        machine = new CharacterAnimationStateMachine(runFrom, clipFor(State.LAND, available).isPresent());
        return machine;
    }

    private Collection<String> availableClips() {
        if (model == null && getEntity() != null) {
            model = findModel(getEntity());
        }
        return model == null ? List.of() : model.getModelInfo().animationDurations().keySet();
    }

    /** The entity's own model, or the first below it. */
    private static ModelComponent findModel(Entity entity) {
        ModelComponent own = entity.getComponent(ModelComponent.class);
        if (own != null) {
            return own;
        }
        for (Transform child : entity.getTransform().getChildren()) {
            ModelComponent found = findModel(child.getEntity());
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** The nearest entity up the tree, this one included, with a Character Controller 3D; null when there is none. */
    private Entity body() {
        if (body == null) {
            for (Transform at = getEntity().getTransform(); at != null; at = at.getParent()) {
                if (at.getEntity().getComponent(CharacterController3DComponent.class) != null) {
                    body = at.getEntity();
                    break;
                }
            }
        }
        return body;
    }

    /** The model's clips, for the Inspector; empty until it has loaded. */
    public List<String> getAvailableClips() {
        return availableClips().stream().sorted().toList();
    }

    /** Every clip set for a state, for saving. */
    public Map<State, String> getClips() {
        return Map.copyOf(clips);
    }

    private static float positive(String name, float value) {
        if (!(value > 0f) || !Float.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be above 0, got: " + value);
        }
        return value;
    }
}
