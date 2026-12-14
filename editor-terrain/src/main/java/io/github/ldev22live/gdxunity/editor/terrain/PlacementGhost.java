package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabDocument;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * What the Place tool's see-through preview draws (PP-GHOST): the armed prefab's shapes and imported models, each with its transform
 * relative to the prefab's root, read from the prefab file. The root's own transform is left out, because placing replaces it with
 * the spot, turn and size of the click. Pure: the viewport's renderer turns the parts into see-through meshes.
 */
public final class PlacementGhost {
    private static final String MODEL_TYPE = "ModelComponent";
    private static final String PRIMITIVE_TYPE = "MeshPrimitiveComponent";

    /**
     * One drawable part of the prefab: exactly one of {@code modelPath} and {@code shape} is set.
     *
     * @param modelPath the project path of an imported model, or null for a shape
     * @param shape     a box, sphere or plane, or null for a model
     * @param transform from the part's unit mesh (a shape of size 1, or the model as imported) to the prefab root's space: the entity's
     *                  transforms down from the root, then the shape's size or the model's import scale
     */
    public record Part(String modelPath, MeshPrimitiveComponent.Shape shape, Matrix4 transform) {
        public Part {
            if ((modelPath == null) == (shape == null)) {
                throw new IllegalArgumentException("A ghost part is a model or a shape: " + modelPath + ", " + shape);
            }
            transform = new Matrix4(Objects.requireNonNull(transform, "transform cannot be null"));
        }

        @Override
        public Matrix4 transform() {
            return new Matrix4(transform);
        }
    }

    private PlacementGhost() {
    }

    /**
     * The drawable parts of {@code document}: enabled shapes and models of active entities (an entity under an inactive one is not
     * drawn), in the document's order. Empty for a prefab with nothing to draw, a spawn point say.
     */
    public static List<Part> partsOf(PrefabDocument document) {
        Objects.requireNonNull(document, "document cannot be null");
        Map<UUID, Matrix4> toRoot = new HashMap<>();
        Map<UUID, Boolean> active = new HashMap<>();
        List<Part> parts = new ArrayList<>();
        for (UUID id : document.getEntityIds()) {
            if (!isActive(document, id, active)) {
                continue;
            }
            Matrix4 entity = toRoot(document, id, toRoot);
            JsonValue components = document.getEntity(id).get("components");
            for (JsonValue component = components == null ? null : components.child; component != null; component = component.next) {
                if (!component.getBoolean("enabled", true)) {
                    continue;
                }
                JsonValue data = component.get("data");
                String type = component.getString("type", "");
                if (MODEL_TYPE.equals(type) && data != null) {
                    String model = data.getString("model", "");
                    if (!model.isBlank()) {
                        float scale = data.getFloat("importScale", ModelComponent.DEFAULT_IMPORT_SCALE);
                        parts.add(new Part(model, null, new Matrix4(entity).scale(scale, scale, scale)));
                    }
                } else if (PRIMITIVE_TYPE.equals(type) && data != null) {
                    MeshPrimitiveComponent.Shape shape = shapeOf(data.getString("shape", ""));
                    if (shape != null) {
                        parts.add(new Part(null, shape, new Matrix4(entity).scale(
                            data.getFloat("sizeX", 1f), data.getFloat("sizeY", 1f), data.getFloat("sizeZ", 1f))));
                    }
                }
            }
        }
        return parts;
    }

    /**
     * Where a part is drawn for a placement at {@code position} turned by {@code yawDegrees} about the up axis: the placement's
     * transform, then the part's.
     */
    public static Matrix4 placed(Part part, Vector3 position, float yawDegrees) {
        Objects.requireNonNull(part, "part cannot be null");
        Objects.requireNonNull(position, "position cannot be null");
        return new Matrix4().setToTranslation(position).rotate(Vector3.Y, yawDegrees).mul(part.transform);
    }

    private static boolean isActive(PrefabDocument document, UUID id, Map<UUID, Boolean> known) {
        Boolean cached = known.get(id);
        if (cached != null) {
            return cached;
        }
        UUID parent = document.getParent(id);
        boolean active = document.getEntity(id).getBoolean("active", true)
            && (parent == null || !document.contains(parent) || isActive(document, parent, known));
        known.put(id, active);
        return active;
    }

    private static Matrix4 toRoot(PrefabDocument document, UUID id, Map<UUID, Matrix4> known) {
        Matrix4 cached = known.get(id);
        if (cached != null) {
            return cached;
        }
        Matrix4 result;
        UUID parent = document.getParent(id);
        if (id.equals(document.getRootId()) || parent == null || !document.contains(parent)) {
            // The root's own transform is replaced by the placement
            result = new Matrix4();
        } else {
            result = new Matrix4(toRoot(document, parent, known)).mul(local(document.getEntity(id).get("transform")));
        }
        known.put(id, result);
        return result;
    }

    private static Matrix4 local(JsonValue transform) {
        if (transform == null) {
            return new Matrix4();
        }
        JsonValue p = transform.get("position");
        JsonValue r = transform.get("rotation");
        JsonValue s = transform.get("scale");
        Vector3 position = p == null ? new Vector3() : new Vector3(p.getFloat("x", 0f), p.getFloat("y", 0f), p.getFloat("z", 0f));
        Quaternion rotation = r == null ? new Quaternion()
            : new Quaternion(r.getFloat("x", 0f), r.getFloat("y", 0f), r.getFloat("z", 0f), r.getFloat("w", 1f));
        if (MathUtils.isZero(rotation.len2())) {
            rotation.idt();
        }
        Vector3 scale = s == null ? new Vector3(1f, 1f, 1f) : new Vector3(s.getFloat("x", 1f), s.getFloat("y", 1f), s.getFloat("z", 1f));
        return new Matrix4().set(position, rotation.nor(), scale);
    }

    private static MeshPrimitiveComponent.Shape shapeOf(String name) {
        try {
            return name.isBlank() ? null : MeshPrimitiveComponent.Shape.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknownShape) {
            // A shape this editor does not know (a newer file): that part is not previewed; the ring still is
            return null;
        }
    }
}
