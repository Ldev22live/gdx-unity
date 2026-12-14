package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.model.MeshPart;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodePart;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;

import java.util.Arrays;
import java.util.List;

/**
 * The graphics copy of one {@link WaterBodyComponent} (roadmap M3.9 TD-090; V05 TD-113): a {@link WaterSurfaceBuilder}
 * grid carrying terrain-sampled signed depth in {@code a_waterData} (generic unit 2) shaded by {@link WaterPbrShader}.
 *
 * <p>Wave animation runs on the GPU, so the vertex buffer is rebuilt <em>only</em> when water dimensions, entity world
 * transform, depth transition distance, or any intersecting terrain's revision changes (zero per-frame CPU mesh uploads).
 * Uses depth-tested transparency with {@code depthMask = false} to prevent shoreline Z-fighting.
 */
final class WaterBodyGpu implements Disposable {
    /** Distinct vertex attribute unit for {@code a_waterData} (never collides with terrain {@code a_splat0}=0, {@code a_splat1}=1). */
    static final int WATER_DATA_UNIT = 2;

    private final float[] vertices = new float[WaterSurfaceBuilder.vertexCount() * WaterSurfaceBuilder.V05_VERTEX_SIZE];
    private final Model model;
    private final Mesh mesh;
    private final ModelInstance instance;
    private final WaterSurfaceAttribute waterAttr = new WaterSurfaceAttribute();
    private final float[] builtTransform = new float[16];
    private float builtWidth = Float.NaN;
    private float builtLength = Float.NaN;
    private float builtDepthTransition = Float.NaN;
    private int builtTerrainSignature = Integer.MIN_VALUE;
    private boolean disposed;

    WaterBodyGpu() {
        short[] indices = WaterSurfaceBuilder.indices();
        mesh = new Mesh(false, WaterSurfaceBuilder.vertexCount(), indices.length,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, ShaderProgram.POSITION_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Normal, 3, ShaderProgram.NORMAL_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Generic, 2, "a_waterData", WATER_DATA_UNIT));
        mesh.setIndices(indices);
        Material material = new Material(
            PBRColorAttribute.createBaseColorFactor(Color.WHITE),
            PBRFloatAttribute.createRoughness(0.15f),
            PBRFloatAttribute.createMetallic(0f),
            // Keep BlendingAttribute opacity at 1.0 so gdx-gltf does not square WaterPbrShader's per-pixel alpha
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 1.0f),
            new DepthTestAttribute(GL20.GL_LEQUAL, false),
            IntAttribute.createCullFace(GL20.GL_NONE),
            waterAttr);
        MeshPart part = new MeshPart("water", mesh, 0, indices.length, GL20.GL_TRIANGLES);
        Node node = new Node();
        node.id = "water";
        node.parts.add(new NodePart(part, material));
        model = new Model();
        model.nodes.add(node);
        model.meshes.add(mesh);
        model.meshParts.add(part);
        model.materials.add(material);
        model.manageDisposable(mesh);
        instance = new ModelInstance(model);
        // Replace the copied material attribute with our live mutable instance for zero-allocation per-frame uniform updates
        instance.materials.get(0).set(waterAttr);
    }

    /**
     * Brings terrain-sampled vertex depth and shader uniforms up to date for {@code water}.
     */
    ModelInstance sync(WaterBodyComponent water, Matrix4 worldTransform, float seconds,
                       Color shallowLinear, Color deepLinear, Color reflectLinear,
                       Texture normalFoamTexture, RenderQuality3D quality,
                       List<WaterShorelineMath.TerrainSampleSource> terrains, int terrainSignature) {
        boolean dirty = water.getWidth() != builtWidth
            || water.getLength() != builtLength
            || water.getDepthTransitionDistance() != builtDepthTransition
            || terrainSignature != builtTerrainSignature
            || !Arrays.equals(builtTransform, worldTransform.val);
        if (dirty) {
            WaterSurfaceBuilder.fillWithTerrainDepth(
                water.getWidth(), water.getLength(), water.getDepthTransitionDistance(),
                worldTransform, terrains, vertices);
            mesh.setVertices(vertices);
            builtWidth = water.getWidth();
            builtLength = water.getLength();
            builtDepthTransition = water.getDepthTransitionDistance();
            builtTerrainSignature = terrainSignature;
            System.arraycopy(worldTransform.val, 0, builtTransform, 0, 16);
        }

        waterAttr.shallowColorLinear.set(shallowLinear);
        waterAttr.deepColorLinear.set(deepLinear);
        waterAttr.reflectColorLinear.set(reflectLinear);
        waterAttr.opacity = water.getOpacity();
        waterAttr.depthTransitionDistance = water.getDepthTransitionDistance();
        waterAttr.normalStrength = water.getNormalStrength();
        waterAttr.roughness = water.getRoughness();
        waterAttr.waveHeight = WaterSurfaceBuilder.shownWaveHeight(water);
        waterAttr.waveLength = water.getWaveLength();
        waterAttr.waveSpeed = water.getWaveSpeed();
        waterAttr.timeSeconds = seconds;
        // Rotate local flow vector into world XZ space so rotated rivers/streams flow along their authored heading
        float m00 = worldTransform.val[Matrix4.M00];
        float m20 = worldTransform.val[Matrix4.M20];
        float m02 = worldTransform.val[Matrix4.M02];
        float m22 = worldTransform.val[Matrix4.M22];
        float wx = m00 * water.getFlowDirectionX() + m02 * water.getFlowDirectionZ();
        float wz = m20 * water.getFlowDirectionX() + m22 * water.getFlowDirectionZ();
        float wLen = (float) Math.hypot(wx, wz);
        waterAttr.flowDirX = wLen > 1e-5f ? wx / wLen : water.getFlowDirectionX();
        waterAttr.flowDirZ = wLen > 1e-5f ? wz / wLen : water.getFlowDirectionZ();
        waterAttr.flowSpeed = water.getFlowSpeed();
        waterAttr.foamIntensity = water.getFoamIntensity();
        waterAttr.reflectionStrength = water.getReflectionStrength();
        waterAttr.qualityTier = quality == RenderQuality3D.LOW ? 0 : (quality == RenderQuality3D.HIGH ? 2 : 1);
        waterAttr.normalFoamTexture = normalFoamTexture;

        Material material = instance.materials.get(0);
        ((PBRColorAttribute) material.get(PBRColorAttribute.BaseColorFactor)).color.set(deepLinear);
        ((PBRFloatAttribute) material.get(PBRFloatAttribute.Roughness)).value = water.getRoughness();
        // Keep BlendingAttribute.opacity = 1.0 (WaterPbrShader computes depth-aware final alpha directly)
        ((BlendingAttribute) material.get(BlendingAttribute.Type)).opacity = 1.0f;
        return instance;
    }

    /** Disposes the mesh. Idempotent. */
    @Override
    public void dispose() {
        if (!disposed) {
            disposed = true;
            model.dispose();
        }
    }
}
