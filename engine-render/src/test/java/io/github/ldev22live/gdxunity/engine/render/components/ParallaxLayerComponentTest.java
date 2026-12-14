package io.github.ldev22live.gdxunity.engine.render.components;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.ParallaxLayerComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;
import org.junit.jupiter.api.Test;
import java.io.StringWriter;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** TD-119: a parallax layer follows the camera by its factors, from where it was placed, and saves its settings. */
class ParallaxLayerComponentTest {

    @Test
    void shouldFollowTheCameraByItsFactorsFromWhereItWasPlaced() {
        Scene scene = new Scene("Level");
        Entity camera = scene.createEntity("Camera");
        camera.addComponent(new CameraComponent(CameraComponent.Projection.ORTHOGRAPHIC));
        camera.getTransform().setLocalPosition(100f, 50f, 0f);
        Entity hills = scene.createEntity("Hills");
        hills.getTransform().setLocalPosition(10f, 20f, 0f);
        hills.addComponent(new ParallaxLayerComponent(0.5f, 0.25f, 100f, 50f));

        for (int frame = 0; frame < 5; frame++) {
            scene.update(1f / 60f);
        }
        assertEquals(10f, hills.getTransform().getLocalPosition().x, 1e-4f, "at the reference it stays where it was placed");
        assertEquals(20f, hills.getTransform().getLocalPosition().y, 1e-4f);

        camera.getTransform().setLocalPosition(500f, 150f, 0f);
        for (int frame = 0; frame < 5; frame++) {
            scene.update(1f / 60f);
        }
        assertEquals(10f + 400f * 0.5f, hills.getTransform().getLocalPosition().x, 1e-3f, "half the camera's 400 across");
        assertEquals(20f + 100f * 0.25f, hills.getTransform().getLocalPosition().y, 1e-3f, "a quarter of its 100 up, not more each frame");
    }

    @Test
    void shouldRefuseFactorsOutsideZeroToOne() {
        assertThrows(IllegalArgumentException.class, () -> new ParallaxLayerComponent(1.5f, 0f, 0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> new ParallaxLayerComponent(0f, -0.1f, 0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> new ParallaxLayerComponent(Float.NaN, 0f, 0f, 0f));
    }

    @Test
    void shouldSaveAndReadItsSettings() {
        ParallaxLayerComponentSerializer serializer = new ParallaxLayerComponentSerializer();
        StringWriter text = new StringWriter();
        Json json = new Json(JsonWriter.OutputType.json);
        json.setWriter(new JsonWriter(text));
        json.writeObjectStart();
        serializer.serialize(new ParallaxLayerComponent(0.8f, 0.6f, 1280f, -40f), json);
        json.writeObjectEnd();
        JsonValue read = new JsonReader().parse(text.toString());
        ParallaxLayerComponent copy = serializer.deserialize(read, json);
        assertEquals(0.8f, copy.getFactorX());
        assertEquals(0.6f, copy.getFactorY());
        assertEquals(1280f, copy.getReferenceX());
        assertEquals(-40f, copy.getReferenceY());
        assertThrows(SceneSerializationException.class,
            () -> serializer.deserialize(new JsonReader().parse("{\"factorX\": 3}"), json));
    }
}
