package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Camera;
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
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;

import java.util.List;

/**
 * GPU owner for one {@link WaterfallComponent} (V05-006, TD-113): curved falling-water curtain, churning plunge-pool
 * base splash ring, and bounded camera-facing mist/spray billboards — all shaded by {@link WaterfallPbrShader} so
 * lighting, fog, and tone mapping stay 100% unified with the V04 environment pipeline.
 */
final class WaterfallGpu implements Disposable {
    /** Distinct vertex attribute unit for {@code a_wfUv} (terrain=0,1; water=2; waterfall=3). */
    static final int WATERFALL_UV_UNIT = 3;
    /** Position(3) + Normal(3) + WaterfallUvAlpha(3: u, v, alpha). */
    private static final int PARTICLE_VERTEX_SIZE = 9;

    private final float[] curtainVerts = new float[WaterfallMeshBuilder.curtainVertexCount() * WaterfallMeshBuilder.VERTEX_SIZE];
    private final float[] splashVerts = new float[WaterfallMeshBuilder.baseSplashVertexCount() * WaterfallMeshBuilder.VERTEX_SIZE];
    private final float[] particleVerts = new float[WaterfallComponent.MAX_PARTICLES_LIMIT * 4 * PARTICLE_VERTEX_SIZE];

    private final Model curtainModel;
    private final Mesh curtainMesh;
    private final ModelInstance curtainInstance;
    private final WaterfallAttribute curtainAttr = new WaterfallAttribute(WaterfallAttribute.MODE_CURTAIN);

    private final Model splashModel;
    private final Mesh splashMesh;
    private final ModelInstance splashInstance;
    private final WaterfallAttribute splashAttr = new WaterfallAttribute(WaterfallAttribute.MODE_BASE_SPLASH);

    private final Model mistModel;
    private final Mesh mistMesh;
    private final MeshPart mistPart;
    private final ModelInstance mistInstance;
    private final WaterfallAttribute mistAttr = new WaterfallAttribute(WaterfallAttribute.MODE_MIST_PARTICLE);

    private final WaterfallParticles particles = new WaterfallParticles();
    private final Vector3 camRight = new Vector3();
    private final Vector3 camUp = new Vector3();
    private final Vector3 camForward = new Vector3();
    private final Vector3 worldCenter = new Vector3();

    private float builtWidth = Float.NaN;
    private float builtHeight = Float.NaN;
    private float builtFlowX = Float.NaN;
    private float builtFlowZ = Float.NaN;
    private boolean disposed;

    WaterfallGpu() {
        short[] cIdx = WaterfallMeshBuilder.curtainIndices();
        curtainMesh = new Mesh(false, WaterfallMeshBuilder.curtainVertexCount(), cIdx.length,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, ShaderProgram.POSITION_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Normal, 3, ShaderProgram.NORMAL_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Generic, 3, "a_wfUv", WATERFALL_UV_UNIT));
        curtainMesh.setIndices(cIdx);
        curtainModel = buildModel("wf_curtain", curtainMesh, cIdx.length, curtainAttr);
        curtainInstance = new ModelInstance(curtainModel);
        curtainInstance.materials.get(0).set(curtainAttr);

        short[] sIdx = WaterfallMeshBuilder.baseSplashIndices();
        splashMesh = new Mesh(false, WaterfallMeshBuilder.baseSplashVertexCount(), sIdx.length,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, ShaderProgram.POSITION_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Normal, 3, ShaderProgram.NORMAL_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Generic, 3, "a_wfUv", WATERFALL_UV_UNIT));
        splashMesh.setIndices(sIdx);
        splashModel = buildModel("wf_splash", splashMesh, sIdx.length, splashAttr);
        splashInstance = new ModelInstance(splashModel);
        splashInstance.materials.get(0).set(splashAttr);

        int maxP = WaterfallComponent.MAX_PARTICLES_LIMIT;
        short[] pIdx = new short[maxP * 6];
        for (int i = 0; i < maxP; i++) {
            short v0 = (short) (i * 4);
            int base = i * 6;
            pIdx[base] = v0;
            pIdx[base + 1] = (short) (v0 + 1);
            pIdx[base + 2] = (short) (v0 + 2);
            pIdx[base + 3] = v0;
            pIdx[base + 4] = (short) (v0 + 2);
            pIdx[base + 5] = (short) (v0 + 3);
        }
        mistMesh = new Mesh(false, maxP * 4, pIdx.length,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, ShaderProgram.POSITION_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Normal, 3, ShaderProgram.NORMAL_ATTRIBUTE),
            new VertexAttribute(VertexAttributes.Usage.Generic, 3, "a_wfUv", WATERFALL_UV_UNIT));
        mistMesh.setIndices(pIdx);
        mistModel = buildModel("wf_mist", mistMesh, 0, mistAttr);
        mistPart = mistModel.meshParts.get(0);
        mistInstance = new ModelInstance(mistModel);
        mistInstance.materials.get(0).set(mistAttr);
    }

    private static Model buildModel(String id, Mesh mesh, int indexCount, WaterfallAttribute attr) {
        Material mat = new Material(
            PBRColorAttribute.createBaseColorFactor(Color.WHITE),
            PBRFloatAttribute.createRoughness(0.5f),
            PBRFloatAttribute.createMetallic(0f),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 1.0f),
            new DepthTestAttribute(GL20.GL_LEQUAL, false),
            IntAttribute.createCullFace(GL20.GL_NONE),
            attr);
        MeshPart part = new MeshPart(id, mesh, 0, indexCount, GL20.GL_TRIANGLES);
        Node node = new Node();
        node.id = id;
        node.parts.add(new NodePart(part, mat));
        Model model = new Model();
        model.nodes.add(node);
        model.meshes.add(mesh);
        model.meshParts.add(part);
        model.materials.add(mat);
        model.manageDisposable(mesh);
        return model;
    }

    /** Updates geometry (only when dimensions/flow change), uniforms, and bounded mist particles, appending drawables. */
    void sync(WaterfallComponent wf, Matrix4 worldTransform, Camera gdxCamera, float seconds,
              Color colorLinear, Texture noiseTexture, RenderQuality3D quality, List<ModelInstance> outDraws) {
        if (wf.getWidth() != builtWidth || wf.getHeight() != builtHeight
            || wf.getFlowDirectionX() != builtFlowX || wf.getFlowDirectionZ() != builtFlowZ) {
            WaterfallMeshBuilder.fillCurtain(wf, curtainVerts);
            curtainMesh.setVertices(curtainVerts);
            WaterfallMeshBuilder.fillBaseSplash(wf, splashVerts);
            splashMesh.setVertices(splashVerts);
            builtWidth = wf.getWidth();
            builtHeight = wf.getHeight();
            builtFlowX = wf.getFlowDirectionX();
            builtFlowZ = wf.getFlowDirectionZ();
        }
        int qTier = quality == RenderQuality3D.LOW ? 0 : (quality == RenderQuality3D.HIGH ? 2 : 1);
        syncAttr(curtainAttr, wf, colorLinear, noiseTexture, seconds, qTier);
        syncAttr(splashAttr, wf, colorLinear, noiseTexture, seconds, qTier);
        syncAttr(mistAttr, wf, colorLinear, noiseTexture, seconds, qTier);

        curtainInstance.transform.set(worldTransform);
        outDraws.add(curtainInstance);

        if (wf.getSplashIntensity() > 0.001f) {
            splashInstance.transform.set(worldTransform);
            outDraws.add(splashInstance);
        }

        particles.evaluate(wf, quality, seconds);
        int count = particles.count();
        if (count > 0 && gdxCamera != null) {
            camForward.set(gdxCamera.direction).nor();
            camRight.set(camForward).crs(gdxCamera.up).nor();
            if (camRight.len2() < 1e-5f) {
                camRight.set(1f, 0f, 0f);
            }
            camUp.set(camRight).crs(camForward).nor();
            // Build world-space billboards directly so instance transform is identity
            int at = 0;
            for (int i = 0; i < count; i++) {
                worldCenter.set(particles.x(i), particles.y(i), particles.z(i)).mul(worldTransform);
                float r = particles.size(i);
                float a = particles.alpha(i);
                at = writeBillboardVertex(at, worldCenter, -r, -r, 0f, 1f, a);
                at = writeBillboardVertex(at, worldCenter, r, -r, 1f, 1f, a);
                at = writeBillboardVertex(at, worldCenter, r, r, 1f, 0f, a);
                at = writeBillboardVertex(at, worldCenter, -r, r, 0f, 0f, a);
            }
            mistMesh.setVertices(particleVerts, 0, at);
            mistPart.size = count * 6;
            mistInstance.nodes.get(0).parts.get(0).meshPart.size = count * 6;
            mistInstance.transform.idt();
            outDraws.add(mistInstance);
        }
    }

    private int writeBillboardVertex(int at, Vector3 center, float dx, float dy, float u, float v, float alpha) {
        particleVerts[at++] = center.x + camRight.x * dx + camUp.x * dy;
        particleVerts[at++] = center.y + camRight.y * dx + camUp.y * dy;
        particleVerts[at++] = center.z + camRight.z * dx + camUp.z * dy;
        particleVerts[at++] = -camForward.x;
        particleVerts[at++] = Math.max(0.35f, -camForward.y);
        particleVerts[at++] = -camForward.z;
        particleVerts[at++] = u;
        particleVerts[at++] = v;
        particleVerts[at++] = alpha;
        return at;
    }

    private static void syncAttr(WaterfallAttribute attr, WaterfallComponent wf, Color colorLinear,
                                 Texture noiseTexture, float seconds, int qTier) {
        attr.colorLinear.set(colorLinear);
        attr.opacity = wf.getOpacity();
        attr.flowSpeed = wf.getFlowSpeed();
        attr.foamIntensity = wf.getFoamIntensity();
        attr.splashIntensity = wf.getSplashIntensity();
        attr.mistIntensity = wf.getMistIntensity();
        attr.timeSeconds = seconds;
        attr.qualityTier = qTier;
        attr.noiseTexture = noiseTexture;
    }

    int lastParticleCount() {
        return particles.count();
    }

    @Override
    public void dispose() {
        if (!disposed) {
            disposed = true;
            curtainModel.dispose();
            splashModel.dispose();
            mistModel.dispose();
        }
    }
}
