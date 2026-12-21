package io.github.ldev22live.gdxunity.engine.desktop;

import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine;
import io.github.ldev22live.gdxunity.engine.render.components.CharacterAnimationComponent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.core.asset.ThirdPartyManifest;
import io.github.ldev22live.gdxunity.engine.render.SceneRenderer3D;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.Transform;
import io.github.ldev22live.gdxunity.engine.scene.prefab.PrefabInstanceComponent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The four samples upgraded with the cartoon-style CC0 library (tools/make_cartoon_samples.py; report
 * {@code reports/cartoon-asset-library-upgrade.md}): no gameplay entity became invisible when its box stopped drawing, every model they
 * show is in the project with a licence record, the heroes' models can be drawn (no morph targets, which overflow the vertex attributes
 * of the PBR shader) and have the clips a character needs, and the placed scenery is linked to library prefabs.
 */
class CartoonSampleUpgradeTest {
    private static final Path ASSETS = Path.of("..", "assets");
    /** Each upgraded sample, with the entities whose boxes stopped drawing and the model now drawn for its hero (null: none). */
    private static final Map<String, Upgraded> SAMPLES = Map.of(
        "samples/action-rpg-valley-3d.json", new Upgraded(Set.of("Hero", "Crate"), "Hero",
            "thirdparty/kaykit/adventurers-animated/Knight.glb"),
        "samples/action-rpg-iso-25d.json", new Upgraded(Set.of("Hero", "Crate", "Pillar", "North Wall", "South Wall", "East Wall",
            "West Wall"), "Hero", "thirdparty/kaykit/adventurers-animated/Barbarian.glb"),
        "samples/third-person-yard-3d.json", new Upgraded(Set.of("Gunner", "Crate Left", "Crate Middle", "Crate Right", "North Wall",
            "South Wall", "East Wall", "West Wall"), "Gunner", "thirdparty/kaykit/adventurers-animated/Ranger.glb"),
        "samples/platformer-profile-3d.json", new Upgraded(Set.of("Start Platform", "Stone 1", "Stone 2", "Stone 3", "Goal Platform",
            "Flag Pole", "Flag"), "Jumper", "thirdparty/kaykit/adventurers-animated/Rogue.glb"),
        "samples/first-person-range-3d.json", new Upgraded(Set.of("Crate Left", "Crate Middle", "Crate Right", "North Wall",
            "South Wall", "East Wall", "West Wall"), null, null));
    /** The flag's cloth is drawn by the one flag model under its pole. */
    private static final Map<String, String> DRAWN_BY = Map.of("Flag", "Flag Pole");
    private static final Set<String> LICENCES = Set.of("CC0-1.0", "CC-BY-3.0");
    private static final int GLB_HEADER = 12;
    private static final int GLB_MAGIC = 0x46546C67;

    private record Upgraded(Set<String> hidden, String hero, String heroModel) {
    }

    private final AssetSource project = AssetSource.directory(ASSETS.toFile());

    @BeforeAll
    static void init() {
        GdxNativesLoader.load();
    }

    @Test
    void shouldDrawAModelForEveryGameplayEntityWhoseBoxStoppedDrawing() throws IOException {
        for (Map.Entry<String, Upgraded> sample : SAMPLES.entrySet()) {
            Scene scene = GameSession.loadScene(project, sample.getKey());
            Set<String> hidden = new HashSet<>();
            for (Entity entity : scene.getAllEntities()) {
                MeshPrimitiveComponent box = entity.getComponent(MeshPrimitiveComponent.class);
                if (box != null && !box.isEnabled()) {
                    hidden.add(entity.getName());
                    assertNotNull(box.getSize(), "the scripts that read a box's size still find it");
                    Entity drawnBy = DRAWN_BY.containsKey(entity.getName()) ? scene.findEntityByName(DRAWN_BY.get(entity.getName())) : entity;
                    assertTrue(childModels(drawnBy).stream().anyMatch(ModelComponent::isEnabled),
                        sample.getKey() + ": '" + entity.getName() + "' stopped drawing its box but has no model");
                }
            }
            assertEquals(sample.getValue().hidden(), hidden, sample.getKey() + ": the boxes that a model replaces");
            Set<MeshPrimitiveComponent> drawnBoxes = new HashSet<>();
            SceneRenderer3D.collectPrimitives(scene).forEach(draw -> drawnBoxes.add(draw.component()));
            for (String name : hidden) {
                assertFalse(drawnBoxes.contains(scene.findEntityByName(name).getComponent(MeshPrimitiveComponent.class)),
                    sample.getKey() + ": '" + name + "' is still drawn as a box");
            }
            Set<ModelComponent> drawnModels = new HashSet<>();
            SceneRenderer3D.collectModels(scene).forEach(draw -> drawnModels.add(draw.component()));
            for (String name : hidden) {
                Entity drawnBy = DRAWN_BY.containsKey(name) ? scene.findEntityByName(DRAWN_BY.get(name)) : scene.findEntityByName(name);
                assertTrue(childModels(drawnBy).stream().anyMatch(drawnModels::contains), sample.getKey() + ": '" + name + "' model is drawn");
            }
        }
    }

    @Test
    void shouldShowOnlyModelsThatAreInTheProjectWithALicenceRecord() throws IOException {
        ThirdPartyManifest manifest = ThirdPartyManifest.read(ASSETS.toFile());
        for (String sample : SAMPLES.keySet()) {
            Scene scene = GameSession.loadScene(project, sample);
            boolean cartoon = false;
            for (Entity entity : scene.getAllEntities()) {
                ModelComponent model = entity.getComponent(ModelComponent.class);
                if (model == null) {
                    continue;
                }
                String path = model.getModelPath();
                assertTrue(Files.isRegularFile(ASSETS.resolve(path)), sample + ": " + path + " is not in the project");
                ThirdPartyManifest.Entry entry = manifest.find(path).orElse(null);
                assertNotNull(entry, sample + ": " + path + " has no record in licenses/manifest.json");
                assertTrue(LICENCES.contains(entry.licence()), path + ": " + entry.licence());
                cartoon |= path.startsWith("thirdparty/kaykit/") || path.startsWith("thirdparty/gobkit/");
            }
            assertTrue(cartoon, sample + " shows the cartoon library");
        }
    }

    @Test
    void shouldLinkThePlacedSceneryToLibraryPrefabsThatExist() throws IOException {
        Set<String> library = new HashSet<>();
        for (JsonValue path : new JsonReader().parse(Files.readString(ASSETS.resolve("prefabs/library.json"))).get("libraryOnly")) {
            library.add(path.asString());
        }
        int placed = 0;
        for (String sample : SAMPLES.keySet()) {
            for (Entity entity : GameSession.loadScene(project, sample).getAllEntities()) {
                PrefabInstanceComponent link = entity.getComponent(PrefabInstanceComponent.class);
                if (link != null && link.isRoot()) {
                    assertTrue(library.contains(link.getPrefabPath()), sample + ": " + link.getPrefabPath() + " is a library prefab");
                    assertFalse(entity.getTransform().getChildren().isEmpty(), sample + ": '" + entity.getName() + "' has its parts");
                    placed++;
                }
            }
        }
        assertTrue(placed >= 80, "the samples place the library's scenery as prefabs: " + placed);
    }

    @Test
    void shouldGiveEachHeroADrawableModelWithTheClipsACharacterNeeds() throws IOException {
        for (Map.Entry<String, Upgraded> sample : SAMPLES.entrySet()) {
            Upgraded upgraded = sample.getValue();
            if (upgraded.hero() == null) {
                continue;
            }
            Entity hero = GameSession.loadScene(project, sample.getKey()).findEntityByName(upgraded.hero());
            List<ModelComponent> looks = childModels(hero);
            assertEquals(1, looks.size(), sample.getKey() + ": one model for the hero");
            ModelComponent look = looks.getFirst();
            assertEquals(upgraded.heroModel(), look.getModelPath());
            assertEquals("Idle", look.getAnimation(), "the hero stands in its idle clip");
            JsonValue gltf = glbJson(ASSETS.resolve(look.getModelPath()));
            Set<String> clips = new HashSet<>();
            for (JsonValue animation : gltf.get("animations")) {
                clips.add(animation.getString("name"));
            }
            // TD-121: every state the hero's Character Animation plays has a real clip in the model, found by name
            CharacterAnimationComponent animation = look.getEntity().getComponent(CharacterAnimationComponent.class);
            assertNotNull(animation, sample.getKey() + ": the hero's look plays its clips by how it moves");
            for (CharacterAnimationStateMachine.State state : CharacterAnimationStateMachine.State.values()) {
                assertTrue(animation.clipFor(state, clips).isPresent(), look.getModelPath() + " has no clip for " + state + ": " + clips);
            }
            for (JsonValue mesh : gltf.get("meshes")) {
                for (JsonValue primitive : mesh.get("primitives")) {
                    assertFalse(primitive.has("targets"), look.getModelPath() + " has morph targets, which the PBR shader cannot draw");
                }
            }
        }
    }

    private static List<ModelComponent> childModels(Entity entity) {
        List<ModelComponent> models = new ArrayList<>();
        for (Transform child : entity.getTransform().getChildren()) {
            ModelComponent model = child.getEntity().getComponent(ModelComponent.class);
            if (model != null) {
                models.add(model);
            }
        }
        return models;
    }

    /** The JSON chunk of a binary glTF file. */
    private static JsonValue glbJson(Path file) throws IOException {
        ByteBuffer data = ByteBuffer.wrap(Files.readAllBytes(file)).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(GLB_MAGIC, data.getInt(0), file + " is a binary glTF file");
        int length = data.getInt(GLB_HEADER);
        String json = new String(data.array(), GLB_HEADER + 8, length, StandardCharsets.UTF_8);
        return new JsonReader().parse(json);
    }
}
