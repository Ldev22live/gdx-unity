package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodePart;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.utils.Disposable;
import io.github.ldev22live.gdxunity.editor.terrain.LevelSession;
import io.github.ldev22live.gdxunity.engine.core.resource.ResourceDisposalException;
import io.github.ldev22live.gdxunity.editor.terrain.PlacementGhost;
import io.github.ldev22live.gdxunity.engine.render.ModelAssets;
import io.github.ldev22live.gdxunity.engine.render.camera.Camera;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Draws the armed prefab see-through where a click would place it (PP-GHOST), next to {@link PlacementPreviewRenderer}'s ring: its
 * shapes and models, unlit, tinted green when the spot is allowed and red when it is refused. The meshes are the prefab's own
 * ({@link PlacementGhost}); skinned parts (characters) are left out, because the plain shader used here does not pose bones, so a
 * character shows its ring and footprint only. One instance owns this; it is shared by every view.
 */
public class PlacementGhostRenderer implements Disposable {
    /** How opaque the preview is: enough to read the shape, little enough to see the ground and objects through it. */
    static final float OPACITY = 0.35f;
    private static final Color VALID = new Color(0.30f, 0.95f, 0.45f, OPACITY);
    private static final Color REFUSED = new Color(1f, 0.30f, 0.25f, OPACITY);
    private static final int SPHERE_DIVISIONS = 16;

    private final LevelSession level;
    private final ModelAssets models;
    private final Map<MeshPrimitiveComponent.Shape, Model> unitShapes = new EnumMap<>(MeshPrimitiveComponent.Shape.class);
    private ModelBatch batch;
    /** The parts the instances were built for; rebuilt when another prefab is armed. */
    private List<PlacementGhost.Part> builtFor;
    private final List<ModelInstance> instances = new ArrayList<>();
    private final List<PlacementGhost.Part> instanceParts = new ArrayList<>();
    private Boolean tintedValid;
    private boolean disposed;

    public PlacementGhostRenderer(LevelSession level, ModelAssets models) {
        this.level = Objects.requireNonNull(level, "level cannot be null");
        this.models = Objects.requireNonNull(models, "models cannot be null");
    }

    /** Draws the preview for {@code camera}; nothing while no prefab is armed, no spot is under the mouse, or Play is on. */
    public void render(Camera camera) {
        Objects.requireNonNull(camera, "camera cannot be null");
        if (disposed) {
            throw new IllegalStateException("PlacementGhostRenderer has been disposed");
        }
        LevelSession.PlacementPreview preview = level.getPlacementPreview();
        if (preview == null || level.getEditorState().isPlayModeActive()) {
            return;
        }
        List<PlacementGhost.Part> parts = level.getPlacementGhost();
        if (parts.isEmpty()) {
            return;
        }
        if (parts != builtFor) {
            rebuild(parts);
        }
        if (instances.isEmpty()) {
            return;
        }
        if (tintedValid == null || tintedValid != preview.valid()) {
            tint(preview.valid() ? VALID : REFUSED);
            tintedValid = preview.valid();
        }
        for (int i = 0; i < instances.size(); i++) {
            instances.get(i).transform.set(PlacementGhost.placed(instanceParts.get(i), preview.position(), preview.yawDegrees()));
        }
        if (batch == null) {
            batch = new ModelBatch();
        }
        batch.begin(camera.getGdxCamera());
        for (ModelInstance instance : instances) {
            batch.render(instance);
        }
        batch.end();
    }

    private void rebuild(List<PlacementGhost.Part> parts) {
        instances.clear();
        instanceParts.clear();
        tintedValid = null;
        builtFor = parts;
        for (PlacementGhost.Part part : parts) {
            Model model;
            if (part.shape() != null) {
                model = unitShapes.computeIfAbsent(part.shape(), PlacementGhostRenderer::createUnitShape);
            } else {
                ModelAssets.LoadedModel loaded = models.get(part.modelPath());
                // A model that failed to load has no preview; the ring and the status line still say what happens on a click
                model = loaded == null ? null : loaded.model();
            }
            if (model == null) {
                continue;
            }
            ModelInstance instance = new ModelInstance(model);
            hideSkinnedParts(instance.nodes);
            instances.add(instance);
            instanceParts.add(part);
        }
    }

    private void tint(Color color) {
        for (ModelInstance instance : instances) {
            for (Material material : instance.materials) {
                material.clear();
                material.set(ColorAttribute.createDiffuse(color));
                material.set(new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, color.a));
                // Drawn over the ground it stands in, and seen from inside too
                material.set(new DepthTestAttribute(GL20.GL_LEQUAL, false));
                material.set(IntAttribute.createCullFace(GL20.GL_NONE));
            }
        }
    }

    private static void hideSkinnedParts(Iterable<Node> nodes) {
        for (Node node : nodes) {
            for (NodePart part : node.parts) {
                if (part.bones != null && part.bones.length > 0) {
                    part.enabled = false;
                }
            }
            hideSkinnedParts(node.getChildren());
        }
    }

    /** A shape of size 1, as the scene renderer's primitives are, so a part's transform scales it to its size. */
    private static Model createUnitShape(MeshPrimitiveComponent.Shape shape) {
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        Material material = new Material();
        return switch (shape) {
            case BOX -> builder.createBox(1f, 1f, 1f, material, attributes);
            case SPHERE -> builder.createSphere(1f, 1f, 1f, SPHERE_DIVISIONS, SPHERE_DIVISIONS, material, attributes);
            case PLANE -> builder.createRect(-0.5f, 0f, 0.5f, 0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, -0.5f, 0f, -0.5f, 0f, 1f, 0f,
                material, attributes);
        };
    }

    /** Frees the batch and the unit shapes (TD-008: every one is tried, failures reported together). Models belong to {@link ModelAssets}. */
    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        instances.clear();
        instanceParts.clear();
        builtFor = null;
        RuntimeException failure = null;
        List<Disposable> owned = new ArrayList<>(unitShapes.values());
        unitShapes.clear();
        if (batch != null) {
            owned.add(batch);
            batch = null;
        }
        for (Disposable resource : owned) {
            try {
                resource.dispose();
            } catch (RuntimeException e) {
                if (failure == null) {
                    failure = new ResourceDisposalException("Could not free every placement preview resource");
                }
                failure.addSuppressed(e);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
