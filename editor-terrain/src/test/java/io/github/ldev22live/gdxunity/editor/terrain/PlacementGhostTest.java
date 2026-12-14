package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabDocument;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** PP-GHOST: the parts of the armed prefab the see-through preview draws. */
class PlacementGhostTest {
    private static final float DELTA = 1e-3f;
    private static final String ROOT = "11111111-1111-1111-1111-111111111111";
    private static final String BODY = "22222222-2222-2222-2222-222222222222";
    private static final String ROOF = "33333333-3333-3333-3333-333333333333";
    private static final String HIDDEN = "44444444-4444-4444-4444-444444444444";
    private static final String UNDER_HIDDEN = "55555555-5555-5555-5555-555555555555";

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    @Test
    void shouldListTheShapesAndModelsWithTheirTransformsBelowTheRoot() {
        List<PlacementGhost.Part> parts = PlacementGhost.partsOf(PrefabDocument.parse(house()));

        assertEquals(2, parts.size(), parts.toString());
        PlacementGhost.Part body = parts.get(0);
        assertEquals(MeshPrimitiveComponent.Shape.BOX, body.shape());
        assertNull(body.modelPath());
        // The root's own (10, 0, 0) is replaced by the placement; the body's (0, 50, 0) and its size stay
        Vector3 top = new Vector3(0f, 0.5f, 0f).mul(body.transform());
        assertEquals(0f, top.x, DELTA);
        assertEquals(50f + 40f, top.y, DELTA, "half the 80-high box above the body's centre");

        PlacementGhost.Part roof = parts.get(1);
        assertEquals("models/roof.glb", roof.modelPath());
        Vector3 unit = new Vector3(1f, 0f, 0f).mul(roof.transform());
        // Under the body (y 50) at y 30 more, scaled by the model's import scale 2
        assertEquals(2f, unit.x, DELTA);
        assertEquals(80f, unit.y, DELTA);
    }

    @Test
    void shouldLeaveOutDisabledComponentsAndInactiveEntitiesAndTheirChildren() {
        List<PlacementGhost.Part> parts = PlacementGhost.partsOf(PrefabDocument.parse(house()));
        assertTrue(parts.stream().noneMatch(p -> p.shape() == MeshPrimitiveComponent.Shape.SPHERE), "the disabled sphere is not drawn");
        assertTrue(parts.stream().noneMatch(p -> "models/hidden.glb".equals(p.modelPath())), "nor what is under an inactive entity");
    }

    @Test
    void shouldPlaceAPartAtTheSpotTurnedAboutTheUpAxis() {
        PlacementGhost.Part part = new PlacementGhost.Part(null, MeshPrimitiveComponent.Shape.BOX, new Matrix4().setToTranslation(0f, 0f, -10f));

        Vector3 at = new Vector3().mul(PlacementGhost.placed(part, new Vector3(100f, 5f, 0f), 90f));

        // An unturned part 10 in front (-Z) ends up 10 along -X after a quarter turn
        assertEquals(90f, at.x, DELTA);
        assertEquals(5f, at.y, DELTA);
        assertEquals(0f, at.z, DELTA);
    }

    @Test
    void shouldReadTheShippedBoulderAsOneSphere() throws IOException {
        String boulder = Files.readString(Path.of("../assets/prefabs/level/Boulder.prefab"), StandardCharsets.UTF_8);
        List<PlacementGhost.Part> parts = PlacementGhost.partsOf(PrefabDocument.parse(boulder));
        assertTrue(parts.stream().anyMatch(p -> p.shape() == MeshPrimitiveComponent.Shape.SPHERE), parts.toString());
    }

    @Test
    void shouldRefuseAPartThatIsNeitherOrBoth() {
        assertThrows(IllegalArgumentException.class, () -> new PlacementGhost.Part(null, null, new Matrix4()));
        assertThrows(IllegalArgumentException.class,
            () -> new PlacementGhost.Part("a.glb", MeshPrimitiveComponent.Shape.BOX, new Matrix4()));
    }

    private static String house() {
        return """
            {"schemaVersion": 1, "kind": "prefab", "name": "House", "rootId": "%1$s", "entities": [
             {"id": "%1$s", "parentId": null, "name": "House", "active": true,
              "transform": {"position": {"x": 10, "y": 0, "z": 0}}, "components": []},
             {"id": "%2$s", "parentId": "%1$s", "name": "Body", "active": true,
              "transform": {"position": {"x": 0, "y": 50, "z": 0}},
              "components": [
                {"type": "MeshPrimitiveComponent", "enabled": true, "data": {"shape": "BOX", "sizeX": 100, "sizeY": 80, "sizeZ": 60}},
                {"type": "MeshPrimitiveComponent", "enabled": false, "data": {"shape": "SPHERE", "sizeX": 1, "sizeY": 1, "sizeZ": 1}}]},
             {"id": "%3$s", "parentId": "%2$s", "name": "Roof", "active": true,
              "transform": {"position": {"x": 0, "y": 30, "z": 0}},
              "components": [{"type": "ModelComponent", "enabled": true, "data": {"model": "models/roof.glb", "importScale": 2}}]},
             {"id": "%4$s", "parentId": "%1$s", "name": "Hidden", "active": false, "components": []},
             {"id": "%5$s", "parentId": "%4$s", "name": "Under hidden", "active": true,
              "components": [{"type": "ModelComponent", "enabled": true, "data": {"model": "models/hidden.glb"}}]}]}
            """.formatted(ROOT, BODY, ROOF, HIDDEN, UNDER_HIDDEN);
    }
}
