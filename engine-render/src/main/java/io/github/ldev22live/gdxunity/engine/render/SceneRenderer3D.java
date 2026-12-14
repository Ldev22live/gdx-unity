package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.DirectionalLightsAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.PointLightsAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.SpotLightsAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.environment.SpotLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Frustum;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.Disposable;
import io.github.ldev22live.gdxunity.engine.core.EngineRenderer;
import io.github.ldev22live.gdxunity.engine.core.resource.ResourceDisposalException;
import io.github.ldev22live.gdxunity.engine.core.resource.ResourceManager;
import io.github.ldev22live.gdxunity.engine.material.MaterialLibrary;
import io.github.ldev22live.gdxunity.engine.render.camera.Camera;
import io.github.ldev22live.gdxunity.engine.render.components.DynamicMeshComponent;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.PostProcessSettings;
import io.github.ldev22live.gdxunity.engine.scene.environment.PostProcessVolumes;
import io.github.ldev22live.gdxunity.engine.scene.environment.TimeOfDayCycle;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.PointLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.mgsx.gltf.scene3d.attributes.FogAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import com.badlogic.gdx.graphics.g3d.shaders.DepthShader;
import net.mgsx.gltf.scene3d.lights.DirectionalShadowLight;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;
import net.mgsx.gltf.scene3d.shaders.PBRShaderProvider;

/**
 * 3D scene renderer using LibGDX {@link ModelBatch} with gdx-gltf's PBR shaders (TD-030, TD-032).
 *
 * <p>Draws {@link MeshPrimitiveComponent} shapes (box, sphere, plane) and imported glTF models
 * ({@link ModelComponent}, loaded through {@link ModelAssets} and posed by a {@link ModelPoser}) with one shading
 * model, lit by the scene's lights:
 * <ul>
 *   <li>{@link DirectionalLightComponent} and {@link PointLightComponent}. The first enabled directional light with
 *       {@link DirectionalLightComponent#isCastShadows()} casts shadows from a single shadow map that follows the
 *       camera ({@link ShadowBounds}).</li>
 *   <li>{@link SkyLightComponent}: image-based lighting from a two-color sky ({@link BakedSkyLightMaps}), rebuilt
 *       only when its colors or the quality preset change. Without one, the flat {@link #setAmbientLight ambient
 *       color} is used.</li>
 *   <li>{@link ToneMappingComponent}: exposure scales all light; the operator is compiled into the shader
 *       ({@link ToneMappingShader}). Without one: exposure 1, no tone mapping.</li>
 *   <li>{@link AtmosphereComponent} (roadmap M3.9, TD-090): a sky gradient behind everything, distance fog through the PBR
 *       shader's own fog, rain or snow in front, and a multiplier on every directional light.</li>
 * </ul>
 *
 * <p>{@link WaterBodyComponent}s are drawn as translucent, wave-animated surfaces after everything else; they cast no
 * shadow.
 *
 * <p>Colors in components are authored in sRGB, like any color picker; they are converted to linear before
 * lighting, and the shader converts back. Shadow and sky quality come from {@link RenderQuality3D}.
 *
 * <p>The shadow pass renders into its own frame buffer and then restores whatever frame buffer and viewport the
 * host had bound (LibGDX 1.14 frame buffers do not nest), so the renderer can draw into an editor's off-screen view.
 */
public class SceneRenderer3D implements EngineRenderer {
    /** Default width of the shadowed area in world units: 30 m at the editor's 100 units per meter. */
    public static final float DEFAULT_SHADOW_DISTANCE = 3000f;
    /**
     * Direct light multiplier. The PBR shader divides diffuse light by π (energy conservation); LibGDX's default
     * shader, used for primitives before Phase 13-B, did not. With this factor a white light of intensity 1 still
     * lights a white surface facing it to full white.
     */
    static final float PBR_DIRECT_LIGHT_SCALE = MathUtils.PI;
    /** Gamma of the sRGB-to-linear conversion; the same value as gdx-gltf's default output gamma. */
    static final float DISPLAY_GAMMA = 2.2f;
    /** Shadow depth comparison bias, in fractions of the shadow volume depth (2 × shadow distance). */
    static final float SHADOW_BIAS = 0.001f;
    /** Roughness of primitives: matte, with a soft sky highlight. */
    static final float PRIMITIVE_ROUGHNESS = 0.7f;
    /** Latitude/longitude segments of the unit sphere. */
    private static final int SPHERE_DIVISIONS_U = 32;
    private static final int SPHERE_DIVISIONS_V = 20;
    private static final Color DEFAULT_LIGHT_COLOR = new Color(0.85f, 0.85f, 0.82f, 1f);
    private static final Vector3 DEFAULT_LIGHT_DIRECTION = new Vector3(-0.4f, -1f, -0.6f).nor();
    /** Size of the glGetIntegerv result buffer; LibGDX requires room for 16 ints even for single values. */
    private static final int GL_INT_QUERY_SIZE = 16;
    /** Minimum hardware fragment texture image units required for V03 3-atlas PBR terrain + shadows + IBL. */
    static final int MIN_TERRAIN_PBR_TEXTURE_UNITS = 8;
    /** Testing aid (V03): set to 0 to compare against the vertex-colour terrain fallback. */
    private static final String TERRAIN_PBR_ENV = "GDXUNITY_TERRAIN_PBR";
    /** Testing aid (V03): set to low, medium, or high to override the default 3D render quality preset. */
    private static final String RENDER_QUALITY_ENV = "GDXUNITY_RENDER_QUALITY";
    /** Shader light slot counts shared by ordinary PBR meshes and V03 PBR terrain (V04). */
    static final int SHADER_MAX_DIRECTIONAL_LIGHTS = 2;
    static final int SHADER_MAX_POINT_LIGHTS = 8;
    static final int SHADER_MAX_SPOT_LIGHTS = 4;
    /** Hardware-aware shadow map cap on LOW quality for integrated GPUs. */
    static final int LOW_QUALITY_MAX_SHADOW_MAP = 1024;
    /** Shadow distance multiplier on LOW quality to reduce shadow draw calls and improve texel density. */
    static final float LOW_QUALITY_SHADOW_DISTANCE_SCALE = 0.7f;
    /** Per-channel sky/ground color delta required before rebaking IBL during continuous Time-of-Day playback. */
    private static final float TIME_OF_DAY_IBL_REBAKE_THRESHOLD = 0.035f;

    private Camera camera;
    private Scene activeScene;

    /** PBR batch for primitives and imported models, compiled for {@link #compiledOperator}. */
    private ModelBatch modelBatch;
    private ToneMappingComponent.Operator compiledOperator = ToneMappingComponent.Operator.NONE;
    private ModelBatch shadowBatch;
    private DirectionalShadowLight shadowLight;
    private SkyLightMaps skyLightMaps;
    private final Color bakedSkyColor = new Color();
    private final Color bakedGroundColor = new Color();
    private RenderQuality3D bakedQuality;
    private ModelAssets modelAssets;
    /** Where a Mesh Primitive's {@code .material} file is read from (TD-081); null: materials are ignored. */
    private MaterialLibrary materialLibrary;
    /** The textures those materials name, read from the same project; owned by this renderer, null without a library. */
    private MaterialTextures materialTextures;
    /** Where a Terrain component's {@code .terrain} file is read from (TD-082); null: terrain is not drawn. */
    private TerrainLibrary terrainLibrary;
    private Environment environment;

    private Color clearColor = new Color(0.12f, 0.14f, 0.18f, 1.0f);
    private Color ambientLight = new Color(0.2f, 0.2f, 0.2f, 1.0f);
    private boolean initialized = false;
    private boolean disposed = false;
    private boolean clearEnabled = true;
    private boolean defaultLightEnabled = false;
    private boolean shadowsEnabled = true;
    private float shadowDistance = DEFAULT_SHADOW_DISTANCE;
    private RenderQuality3D quality = RenderQuality3D.MEDIUM;

    // Scene lighting found by the last updateEnvironmentLights(); reused every frame
    private final List<DirectionalLightComponent> sceneDirectionalLights = new ArrayList<>();
    private DirectionalLightComponent shadowCaster;
    private SkyLightComponent skyLight;
    private float exposure = 1f;
    private boolean hasExplicitToneMapping;
    /** The scene's sky, fog and weather (roadmap M3.9), or null. */
    private AtmosphereComponent atmosphere;
    private ToneMappingComponent.Operator requestedOperator = ToneMappingComponent.Operator.NONE;

    // Environment content, reused every frame
    private final ColorAttribute ambientAttribute = new ColorAttribute(ColorAttribute.AmbientLight);
    private final DirectionalLightsAttribute directionalLightsAttribute = new DirectionalLightsAttribute();
    private final PointLightsAttribute pointLightsAttribute = new PointLightsAttribute();
    private final SpotLightsAttribute spotLightsAttribute = new SpotLightsAttribute();
    private final PBRFloatAttribute shadowBiasAttribute = new PBRFloatAttribute(PBRFloatAttribute.ShadowBias, SHADOW_BIAS);
    private final EnvironmentRenderAttribute envRenderAttribute = new EnvironmentRenderAttribute();
    private final EnvironmentRenderAttribute.NoShadowReceiveAttribute noShadowReceiveAttribute =
        new EnvironmentRenderAttribute.NoShadowReceiveAttribute();
    private final List<DirectionalLight> directionalLightPool = new ArrayList<>();
    private final List<PointLight> pointLightPool = new ArrayList<>();
    private final List<SpotLight> spotLightPool = new ArrayList<>();
    private final Color linearColor = new Color();
    private final ColorAttribute fogColorAttribute = new ColorAttribute(ColorAttribute.Fog);
    private final FogAttribute fogAttribute = FogAttribute.createFog(1f, 2f, 1f);
    private final Color atmosphereColor = new Color();
    private final Vector3 effectiveSunDirection = new Vector3(DEFAULT_LIGHT_DIRECTION);
    private final Color effectiveSunColor = new Color(Color.WHITE);
    private float effectiveSunIntensity = 1f;
    private TimeOfDayCycle.Sample timeOfDaySample;
    private int currentShadowMapSize;
    private long lastShadowPassNanos;
    private int shadowCastersDrawn;
    private final Vector3 spotDirScratch = new Vector3();
    private final Quaternion spotRotScratch = new Quaternion();
    private final List<Entity> pointLightEntities = new ArrayList<>();
    private final List<PointLightComponent> pointLightComponents = new ArrayList<>();
    private final List<Entity> spotLightEntities = new ArrayList<>();
    private final List<SpotLightComponent> spotLightComponents = new ArrayList<>();

    /** Sky and weather drawing, made the first time a scene has a Sky and Weather component (roadmap M3.9). */
    private AtmosphereRenderer atmosphereRenderer;
    private final Map<WaterBodyComponent, WaterBodyGpu> waterBodies = new IdentityHashMap<>();
    private final Map<WaterfallComponent, WaterfallGpu> waterfalls = new IdentityHashMap<>();
    private final List<ModelInstance> waterDraws = new ArrayList<>();
    private final List<ModelInstance> waterfallDraws = new ArrayList<>();
    private final List<WaterShorelineMath.TerrainSampleSource> activeTerrainSamples = new ArrayList<>();
    private WaterProceduralTextures waterTextures;
    private final Color waterShallowLinear = new Color();
    private final Color waterDeepLinear = new Color();
    private final Color waterReflectLinear = new Color();
    private final Color waterfallLinear = new Color();
    private boolean waterAnimationEnabled = true;
    private int activeTerrainSignature = 17;
    private int waterfallParticlesDrawn;
    /** Seconds rendered since this renderer started; moves the waves. */
    private float environmentSeconds;
    /** Drawn over the sky and under the scene, such as the editor's ground grid; null for nothing. */
    private Runnable skyOverlay;
    /** Post Process Volumes (roadmap M6.2): found every frame, drawn by a post-processor made the first time one is on. */
    private final PostProcessVolumes postVolumes = new PostProcessVolumes();
    private final PostProcessSettings postSettings = new PostProcessSettings();
    private PostProcessor postProcessor;
    private ModelBatch postDepthBatch;
    private boolean postProcessingEnabled = true;

    private final ShadowBounds shadowBounds = new ShadowBounds();
    private final List<ModelInstance> drawList = new ArrayList<>();
    private final List<Boolean> drawListCastsShadows = new ArrayList<>();
    /**
     * Terrain chunks in view while level of detail is on (roadmap M3.8), kept apart from {@link #drawList} with a bounding sphere each
     * (x, y, z, radius in world space), so the shadow pass draws only those inside the shadow map's area.
     */
    private final List<ModelInstance> terrainChunkDraws = new ArrayList<>();
    private float[] terrainChunkBounds = new float[4 * 64];
    /**
     * Shapes and models that may be culled (roadmap M3.6, TD-097), kept apart from {@link #drawList} with a world bounding sphere each
     * in {@link #objectBounds}: the lit and depth passes draw those in the camera's view, the shadow pass those in the shadow map's area.
     */
    private final List<ModelInstance> objectDraws = new ArrayList<>();
    private final List<Boolean> objectCastsShadows = new ArrayList<>();
    private float[] objectBounds = new float[ObjectCulling.STRIDE * 64];
    private final ObjectCulling objectCulling = new ObjectCulling();
    private boolean objectCullingEnabled = true;
    private int objectsDrawn;
    private IntBuffer glQuery;
    private int savedFrameBuffer;
    /** x, y, width, height of the viewport saved by {@link #saveRenderTarget()}. */
    private final int[] savedViewport = new int[4];

    private final Map<MeshPrimitiveComponent.Shape, Model> unitModels = new EnumMap<>(MeshPrimitiveComponent.Shape.class);
    private final Map<MeshPrimitiveComponent, CachedInstance> instances = new IdentityHashMap<>();
    private final Map<MeshPrimitiveComponent, AppliedMaterial> appliedMaterials = new IdentityHashMap<>();
    private final Map<ModelComponent, CachedModel> modelInstances = new IdentityHashMap<>();
    private final Map<TerrainComponent, TerrainGpu> terrainMeshes = new IdentityHashMap<>();
    /** Level of detail for terrain chunks (roadmap M3.8), and scratch for the camera in a terrain's own space. */
    private boolean terrainLod = true;
    /** V03 tiled PBR terrain splatting toggle (TD-113); falls back to vertex colours when false, LOW quality, or < 8 GL texture units. */
    private boolean terrainPbrEnabled = !"0".equals(System.getenv(TERRAIN_PBR_ENV));
    private boolean terrainHardwareChecked;
    private boolean terrainHardwareSupported = true;
    private TerrainTextureAtlas terrainAtlas;
    private final Matrix4 terrainInverse = new Matrix4();
    private final Vector3 terrainCamera = new Vector3();
    private final Vector3 terrainCenter = new Vector3();
    private final Vector3 terrainScale = new Vector3();
    private int terrainTriangles;
    private final Map<DynamicMeshComponent, DynamicMeshGpu<GlChunkTarget>> dynamicMeshes = new IdentityHashMap<>();
    private final BoundingBox dynamicBounds = new BoundingBox();
    /** Finds the geometry of {@link DynamicMeshComponent}s; null (the default) skips them. */
    private DynamicMeshSource dynamicMeshSource;

    /** A terrain to draw: its component and the entity's world transform. */
    public record TerrainDraw(TerrainComponent component, Matrix4 transform) {}

    /** A primitive to draw: its component and final world transform (entity world matrix scaled by size). */
    public record PrimitiveDraw(MeshPrimitiveComponent component, Matrix4 transform) {}

    /** An imported model to draw: its component and world transform (entity world matrix scaled by import scale). */
    public record ModelDraw(ModelComponent component, Matrix4 transform) {}

    /** A water body to draw: its component and the entity's world transform (roadmap M3.9, V05). */
    public record WaterDraw(WaterBodyComponent component, Matrix4 transform) {}

    /** A bounded visual waterfall to draw: its component and the entity's world transform (V05-006). */
    public record WaterfallDraw(WaterfallComponent component, Matrix4 transform) {}

    /** An editable mesh to draw: its component and the entity's world transform. */
    public record DynamicMeshDraw(DynamicMeshComponent component, Matrix4 transform) {}

    private record CachedInstance(MeshPrimitiveComponent.Shape shape, ModelInstance instance) {}

    /** The material a primitive's instance was last shaped by, and its revision then, so it is reapplied only when either changed. */
    private record AppliedMaterial(io.github.ldev22live.gdxunity.engine.material.Material material, int revision) {}

    private record CachedModel(Model model, ModelInstance instance, ModelPoser poser) {}

    public SceneRenderer3D() {
        this(null, null);
    }

    public SceneRenderer3D(Camera camera) {
        this(camera, null);
    }

    public SceneRenderer3D(Camera camera, Scene activeScene) {
        this.camera = camera;
        this.activeScene = activeScene;
        String envQuality = System.getenv(RENDER_QUALITY_ENV);
        if (envQuality != null && !envQuality.isBlank()) {
            try {
                this.quality = RenderQuality3D.valueOf(envQuality.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Keep default MEDIUM when env var is unrecognized
            }
        }
    }

    @Override
    public void initialize() {
        if (initialized || disposed) {
            return;
        }

        this.modelBatch = createModelBatch();
        this.environment = createEnvironment();
        updateEnvironmentLights();
        this.initialized = true;
    }

    /**
     * PBR batch for primitives, imported models, and V03 PBR splatted terrain: skinning for up to
     * {@link ModelAssets#MAX_BONES} bones, unified directional/point/spot light slots, V04 shadow &amp; height-fog
     * shader patches, and the tone mapping operator of {@link #getToneMappingOperator()}.
     */
    protected ModelBatch createModelBatch() {
        PBRShaderConfig config = PBRShaderProvider.createDefaultConfig();
        config.numBones = ModelAssets.MAX_BONES;
        config.numDirectionalLights = SHADER_MAX_DIRECTIONAL_LIGHTS;
        config.numPointLights = SHADER_MAX_POINT_LIGHTS;
        config.numSpotLights = SHADER_MAX_SPOT_LIGHTS;
        config.vertexShader = EnvironmentShaderPatch.patchVertexShader(config.vertexShader);
        config.fragmentShader = EnvironmentShaderPatch.patchFragmentShader(config.fragmentShader);
        config.fragmentShader = ToneMappingShader.apply(config.fragmentShader, compiledOperator);
        return new RecoverableModelBatch(TerrainShaderProvider.create(config));
    }

    /** Depth-only batch for the shadow pass, with the same bone limit as {@link #createModelBatch()}. */
    protected ModelBatch createShadowBatch() {
        return new ModelBatch(PBRShaderProvider.createDefaultDepth(ModelAssets.MAX_BONES));
    }

    /**
     * Depth batch for post-processing (roadmap M6.2): gdx-gltf's packed-depth shader with each pixel's exact depth
     * ({@link PostProcessor#exactDepthFragment}) and the same bone limit as {@link #createModelBatch()}.
     */
    protected ModelBatch createPostDepthBatch() {
        DepthShader.Config config = PBRShaderProvider.createDefaultDepthConfig();
        config.numBones = ModelAssets.MAX_BONES;
        config.fragmentShader = PostProcessor.exactDepthFragment(config.fragmentShader);
        return new ModelBatch(PBRShaderProvider.createDefaultDepth(config));
    }

    /** Shadow-casting light with a square shadow map of {@code mapSize} texels. Needs a GL context. */
    protected DirectionalShadowLight createShadowLight(int mapSize) {
        return new DirectionalShadowLight(mapSize, mapSize);
    }

    /** Builds the image-based lighting maps for {@code sky}. Needs a GL context. */
    protected SkyLightMaps bakeSkyLight(SkyLightComponent sky, Vector3 sunDirection, RenderQuality3D quality) {
        return BakedSkyLightMaps.bake(sky.getSkyColor(), sky.getGroundColor(), sunDirection, quality);
    }

    protected Environment createEnvironment() {
        Environment env = new Environment();
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, ambientLight.r, ambientLight.g, ambientLight.b, ambientLight.a));
        return env;
    }

    /**
     * Collects the enabled primitives of active entities with their world transforms. Pure scene traversal,
     * usable without a graphics context.
     */
    public static List<PrimitiveDraw> collectPrimitives(Scene scene) {
        List<PrimitiveDraw> draws = new ArrayList<>();
        if (scene == null || !scene.isActive()) {
            return draws;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && comp instanceof MeshPrimitiveComponent primitive) {
                    Vector3 size = primitive.getSize();
                    Matrix4 transform = new Matrix4(entity.getTransform().getWorldMatrix()).scale(size.x, size.y, size.z);
                    draws.add(new PrimitiveDraw(primitive, transform));
                }
            }
        }
        return draws;
    }

    /**
     * Collects the enabled imported models of active entities with their world transforms. Pure scene traversal,
     * usable without a graphics context.
     */
    public static List<ModelDraw> collectModels(Scene scene) {
        List<ModelDraw> draws = new ArrayList<>();
        if (scene == null || !scene.isActive()) {
            return draws;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && comp instanceof ModelComponent model) {
                    float scale = model.getImportScale();
                    Matrix4 transform = new Matrix4(entity.getTransform().getWorldMatrix()).scale(scale, scale, scale);
                    draws.add(new ModelDraw(model, transform));
                }
            }
        }
        return draws;
    }

    /**
     * Collects the enabled terrains of active entities with their world transforms. Pure scene traversal, usable without a graphics
     * context.
     */
    public static List<TerrainDraw> collectTerrains(Scene scene) {
        List<TerrainDraw> draws = new ArrayList<>();
        if (scene == null || !scene.isActive()) {
            return draws;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && comp instanceof TerrainComponent terrain) {
                    draws.add(new TerrainDraw(terrain, new Matrix4(entity.getTransform().getWorldMatrix())));
                }
            }
        }
        return draws;
    }

    /**
     * Collects the enabled water bodies of active entities with their world transforms (roadmap M3.9). Pure scene traversal,
     * usable without a graphics context.
     */
    public static List<WaterDraw> collectWaterBodies(Scene scene) {
        List<WaterDraw> draws = new ArrayList<>();
        if (scene == null || !scene.isActive()) {
            return draws;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && comp instanceof WaterBodyComponent water) {
                    draws.add(new WaterDraw(water, new Matrix4(entity.getTransform().getWorldMatrix())));
                }
            }
        }
        return draws;
    }

    /**
     * Collects the enabled waterfalls of active entities with their world transforms (V05-006). Pure scene traversal,
     * usable without a graphics context.
     */
    public static List<WaterfallDraw> collectWaterfalls(Scene scene) {
        List<WaterfallDraw> draws = new ArrayList<>();
        if (scene == null || !scene.isActive()) {
            return draws;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && comp instanceof WaterfallComponent waterfall) {
                    draws.add(new WaterfallDraw(waterfall, new Matrix4(entity.getTransform().getWorldMatrix())));
                }
            }
        }
        return draws;
    }

    /**
     * The scene's first enabled Sky and Weather component on an active entity (roadmap M3.9), or null. Pure scene
     * traversal, usable without a graphics context.
     */
    public static AtmosphereComponent findAtmosphere(Scene scene) {
        if (scene == null || !scene.isActive()) {
            return null;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && comp instanceof AtmosphereComponent found) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Collects the enabled dynamic meshes of active entities with their world transforms. Pure scene traversal,
     * usable without a graphics context.
     */
    public static List<DynamicMeshDraw> collectDynamicMeshes(Scene scene) {
        List<DynamicMeshDraw> draws = new ArrayList<>();
        if (scene == null || !scene.isActive()) {
            return draws;
        }
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && comp instanceof DynamicMeshComponent mesh) {
                    draws.add(new DynamicMeshDraw(mesh, new Matrix4(entity.getTransform().getWorldMatrix())));
                }
            }
        }
        return draws;
    }

    /**
     * Sets where {@link DynamicMeshComponent}s get their geometry, such as the sculpts open in the editor. The
     * source is asked every frame, so the geometry may change while it is displayed. Null stops drawing them.
     */
    public void setDynamicMeshSource(DynamicMeshSource source) {
        this.dynamicMeshSource = source;
    }

    /** Builds the shared unit-sized model for a shape (box/sphere of size 1, 1x1 plane facing +Y). */
    protected Model createUnitModel(MeshPrimitiveComponent.Shape shape) {
        ModelBuilder builder = new ModelBuilder();
        // Texture coordinates let a material's textures be drawn (TD-081): each box face and the plane map to 0..1, the sphere wraps once
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal | VertexAttributes.Usage.TextureCoordinates;
        Material material = new Material(
            PBRColorAttribute.createBaseColorFactor(Color.WHITE),
            PBRFloatAttribute.createMetallic(0f),
            PBRFloatAttribute.createRoughness(PRIMITIVE_ROUGHNESS));
        return switch (shape) {
            case BOX -> builder.createBox(1f, 1f, 1f, material, attributes);
            case SPHERE -> builder.createSphere(1f, 1f, 1f, SPHERE_DIVISIONS_U, SPHERE_DIVISIONS_V, material, attributes);
            case PLANE -> {
                // Visible from both sides
                material.set(IntAttribute.createCullFace(GL20.GL_NONE));
                yield builder.createRect(
                    -0.5f, 0f, 0.5f,
                    0.5f, 0f, 0.5f,
                    0.5f, 0f, -0.5f,
                    -0.5f, 0f, -0.5f,
                    0f, 1f, 0f, material, attributes);
            }
        };
    }

    private ModelInstance instanceFor(MeshPrimitiveComponent component) {
        CachedInstance cached = instances.get(component);
        if (cached == null || cached.shape() != component.getShape()) {
            Model model = unitModels.computeIfAbsent(component.getShape(), this::createUnitModel);
            cached = new CachedInstance(component.getShape(), new ModelInstance(model));
            instances.put(component, cached);
            appliedMaterials.remove(component);
        }
        return cached.instance();
    }

    /**
     * Rebuilds the 3D environment from the active scene: lights, shadow caster, sky light and exposure (see the
     * class description). With {@link #setDefaultLightEnabled(boolean)} a fallback directional light without
     * shadows is added when the scene has none, so primitives are visible in an unlit scene.
     *
     * <p>Light objects and environment attributes are reused across calls.
     */
    public void updateEnvironmentLights() {
        if (environment == null) {
            return;
        }
        scanSceneLighting();
        environment.clear();
        environment.shadowMap = null;

        // Time-of-day evaluation (V04-005): drives sun, sky, fog, and IBL smoothly without mutating authored defaults
        timeOfDaySample = (atmosphere != null && atmosphere.isTimeOfDayEnabled())
            ? TimeOfDayCycle.evaluate(atmosphere.getTimeOfDayHours(), atmosphere.getSunAzimuthDegrees())
            : null;
        if (timeOfDaySample != null && !hasExplicitToneMapping) {
            exposure = timeOfDaySample.exposure();
        }

        // Directional lights; the shadow caster goes first because the PBR shader shadows only light 0
        directionalLightsAttribute.lights.clear();
        boolean casting = shadowCaster != null && shadowsEnabled && shadowLight != null;
        int pooled = 0;
        boolean primarySet = false;
        if (shadowCaster != null) {
            DirectionalLight light = casting ? shadowLight : pooledDirectionalLight(pooled++);
            if (timeOfDaySample != null) {
                setDirectionalLightDirect(light, timeOfDaySample.lightColor(), timeOfDaySample.lightIntensity(),
                    timeOfDaySample.lightDirection());
                effectiveSunDirection.set(timeOfDaySample.lightDirection());
                effectiveSunColor.set(timeOfDaySample.lightColor());
                effectiveSunIntensity = timeOfDaySample.lightIntensity();
            } else {
                setDirectionalLight(light, shadowCaster.getColor(), shadowCaster.getIntensity(), shadowCaster.getDirection());
                effectiveSunDirection.set(shadowCaster.getDirection());
                effectiveSunColor.set(shadowCaster.getColor());
                effectiveSunIntensity = shadowCaster.getIntensity() * (atmosphere == null ? 1f : atmosphere.getSunlight());
            }
            primarySet = true;
        }
        for (DirectionalLightComponent component : sceneDirectionalLights) {
            if (component != shadowCaster) {
                if (!primarySet && timeOfDaySample != null) {
                    setDirectionalLightDirect(pooledDirectionalLight(pooled++), timeOfDaySample.lightColor(),
                        timeOfDaySample.lightIntensity(), timeOfDaySample.lightDirection());
                    effectiveSunDirection.set(timeOfDaySample.lightDirection());
                    effectiveSunColor.set(timeOfDaySample.lightColor());
                    effectiveSunIntensity = timeOfDaySample.lightIntensity();
                    primarySet = true;
                } else {
                    setDirectionalLight(pooledDirectionalLight(pooled++), component.getColor(), component.getIntensity(),
                        component.getDirection());
                    if (!primarySet) {
                        effectiveSunDirection.set(component.getDirection());
                        effectiveSunColor.set(component.getColor());
                        effectiveSunIntensity = component.getIntensity() * (atmosphere == null ? 1f : atmosphere.getSunlight());
                        primarySet = true;
                    }
                }
            }
        }
        if (sceneDirectionalLights.isEmpty()) {
            if (timeOfDaySample != null) {
                setDirectionalLightDirect(pooledDirectionalLight(pooled), timeOfDaySample.lightColor(),
                    timeOfDaySample.lightIntensity(), timeOfDaySample.lightDirection());
                effectiveSunDirection.set(timeOfDaySample.lightDirection());
                effectiveSunColor.set(timeOfDaySample.lightColor());
                effectiveSunIntensity = timeOfDaySample.lightIntensity();
            } else if (defaultLightEnabled) {
                setDirectionalLight(pooledDirectionalLight(pooled), DEFAULT_LIGHT_COLOR, 1f, DEFAULT_LIGHT_DIRECTION);
                effectiveSunDirection.set(DEFAULT_LIGHT_DIRECTION);
                effectiveSunColor.set(DEFAULT_LIGHT_COLOR);
                effectiveSunIntensity = atmosphere == null ? 1f : atmosphere.getSunlight();
            } else {
                effectiveSunIntensity = 0f;
            }
        }
        if (directionalLightsAttribute.lights.size > 0) {
            environment.set(directionalLightsAttribute);
        }

        // Shadow bias, normal bias, and PCF quality mode (V04-002)
        int shadowRes = effectiveShadowMapSize();
        float effShadowDist = effectiveShadowDistance();
        float texelWorld = effShadowDist / Math.max(1, shadowRes);
        shadowBiasAttribute.value = shadowCaster != null ? shadowCaster.getShadowBias() : SHADOW_BIAS;
        envRenderAttribute.shadowNormalBiasWorld = shadowCaster != null ? shadowCaster.getShadowNormalBias() * texelWorld : 0f;
        envRenderAttribute.shadowSoftMode = resolveShadowSoftMode();
        if (casting) {
            environment.shadowMap = shadowLight;
            environment.set(shadowBiasAttribute);
        }

        // Point lights & spotlights at their entity positions, capped by quality tier (V04-001, V04-008)
        pointLightsAttribute.lights.clear();
        spotLightsAttribute.lights.clear();
        pointLightEntities.clear();
        pointLightComponents.clear();
        spotLightEntities.clear();
        spotLightComponents.clear();
        if (activeScene != null && activeScene.isActive()) {
            for (Entity entity : activeScene.getAllEntities()) {
                if (!entity.isActiveInHierarchy()) continue;
                for (Component comp : entity.getAllComponents()) {
                    if (!comp.isEnabled()) continue;
                    if (comp instanceof PointLightComponent pointLight) {
                        pointLightEntities.add(entity);
                        pointLightComponents.add(pointLight);
                    } else if (comp instanceof SpotLightComponent spotLight) {
                        spotLightEntities.add(entity);
                        spotLightComponents.add(spotLight);
                    }
                }
            }
        }
        int maxPoints = maxPointLightsForQuality();
        int pointCount = Math.min(pointLightComponents.size(), maxPoints);
        int[] pointOrder = selectNearestLights(pointLightEntities, pointCount);
        for (int i = 0; i < pointOrder.length; i++) {
            int idx = pointOrder[i];
            Entity entity = pointLightEntities.get(idx);
            PointLightComponent pointLight = pointLightComponents.get(idx);
            PointLight light = pooledPointLight(i);
            float range = pointLight.getRange();
            // Compensate gdx-gltf's 1/(1+dist^2) for 100-unit/m worlds while keeping light.intensity == range
            float rangeScale = Math.max(1f, range * 0.16f) / pointLight.getAttenuation();
            float scale = pointLight.getIntensity() * exposure * PBR_DIRECT_LIGHT_SCALE * rangeScale;
            toLinear(pointLight.getColor(), scale);
            light.set(linearColor, entity.getTransform().getWorldPosition(), range);
            pointLightsAttribute.lights.add(light);
        }
        if (pointLightsAttribute.lights.size > 0) {
            environment.set(pointLightsAttribute);
        }

        int maxSpots = maxSpotLightsForQuality();
        int spotCount = Math.min(spotLightComponents.size(), maxSpots);
        int[] spotOrder = selectNearestLights(spotLightEntities, spotCount);
        for (int i = 0; i < spotOrder.length; i++) {
            int idx = spotOrder[i];
            Entity entity = spotLightEntities.get(idx);
            SpotLightComponent spotLight = spotLightComponents.get(idx);
            SpotLight light = pooledSpotLight(i);
            spotDirScratch.set(spotLight.getDirection());
            spotRotScratch.set(entity.getTransform().getWorldRotation());
            spotRotScratch.transform(spotDirScratch).nor();
            float cosInner = (float) Math.cos(Math.toRadians(spotLight.getInnerAngleDegrees()));
            float cosOuter = (float) Math.cos(Math.toRadians(spotLight.getOuterAngleDegrees()));
            float angleScale = 1f / Math.max(0.001f, cosInner - cosOuter);
            float angleOffset = -cosOuter * angleScale;
            float range = spotLight.getRange();
            float rangeScale = Math.max(1f, range * 0.18f) / spotLight.getAttenuation();
            float scale = spotLight.getIntensity() * exposure * PBR_DIRECT_LIGHT_SCALE * rangeScale;
            toLinear(spotLight.getColor(), scale);
            // gdx-gltf lights.glsl reads cutoffAngle as lightAngleOffset and exponent as lightAngleScale (KHR_lights_punctual)
            light.set(linearColor, entity.getTransform().getWorldPosition(), spotDirScratch, range, angleOffset, angleScale);
            spotLightsAttribute.lights.add(light);
        }
        if (spotLightsAttribute.lights.size > 0) {
            environment.set(spotLightsAttribute);
        }

        // Sky light (image-based) or flat ambient, modulated by AtmosphereComponent.ambientIntensity & Time-of-Day
        float ambientMul = atmosphere != null ? atmosphere.getAmbientIntensity() : 1f;
        if (skyLight != null && ensureSkyLightMaps()) {
            float todAmbient = timeOfDaySample != null ? timeOfDaySample.ambientIntensity() : 1f;
            float level = skyLight.getIntensity() * exposure * ambientMul * todAmbient;
            // With image-based lighting the PBR shader uses the ambient color as the sky light's multiplier
            // (assigned per field: Color.set clamps to 1)
            ambientAttribute.color.r = level;
            ambientAttribute.color.g = level;
            ambientAttribute.color.b = level;
            ambientAttribute.color.a = 1f;
            skyLightMaps.applyTo(environment);
        } else {
            releaseSkyLightMaps();
            float todAmbient = timeOfDaySample != null ? timeOfDaySample.ambientIntensity() : 1f;
            toLinear(ambientLight, exposure * ambientMul * todAmbient);
            ambientAttribute.color.set(linearColor);
        }
        environment.set(ambientAttribute);

        // Distance fog & optional height-based valley fog (V04-003)
        if (atmosphere != null && atmosphere.isFogEnabled()) {
            if (timeOfDaySample != null) {
                fogColorAttribute.color.set(timeOfDaySample.fogColor());
            } else {
                fogColorAttribute.color.set(atmosphere.getFogColor(atmosphereColor));
            }
            fogColorAttribute.color.a = 1f;
            fogAttribute.value.set(atmosphere.getFogStart(), atmosphere.getFogEnd(), 1f);
            environment.set(fogColorAttribute);
            environment.set(fogAttribute);
            if (atmosphere.isHeightFogEnabled() && quality != RenderQuality3D.LOW) {
                envRenderAttribute.heightFogBase = atmosphere.getHeightFogBase();
                envRenderAttribute.heightFogFalloff = atmosphere.getHeightFogFalloff();
                envRenderAttribute.heightFogStrength = 0.55f;
            } else {
                envRenderAttribute.heightFogStrength = 0f;
            }
        } else {
            envRenderAttribute.heightFogStrength = 0f;
        }
        environment.set(envRenderAttribute);
    }

    /** Finds the scene's directional lights, shadow caster, sky light and tone mapping. */
    private void scanSceneLighting() {
        sceneDirectionalLights.clear();
        shadowCaster = null;
        skyLight = null;
        atmosphere = null;
        ToneMappingComponent toneMapping = null;
        if (activeScene != null && activeScene.isActive()) {
            for (Entity entity : activeScene.getAllEntities()) {
                if (!entity.isActiveInHierarchy()) continue;
                for (Component comp : entity.getAllComponents()) {
                    if (!comp.isEnabled()) continue;
                    if (comp instanceof DirectionalLightComponent light) {
                        sceneDirectionalLights.add(light);
                        if (shadowCaster == null && light.isCastShadows()) {
                            shadowCaster = light;
                        }
                    } else if (comp instanceof SkyLightComponent sky && skyLight == null) {
                        skyLight = sky;
                    } else if (comp instanceof ToneMappingComponent tone && toneMapping == null) {
                        toneMapping = tone;
                    } else if (comp instanceof AtmosphereComponent sky && atmosphere == null) {
                        atmosphere = sky;
                    }
                }
            }
        }
        hasExplicitToneMapping = toneMapping != null;
        exposure = toneMapping == null ? 1f : toneMapping.getExposure();
        requestedOperator = toneMapping == null ? ToneMappingComponent.Operator.NONE : toneMapping.getOperator();
    }

    private void setDirectionalLight(DirectionalLight light, Color color, float intensity, Vector3 direction) {
        float sunlight = atmosphere == null ? 1f : atmosphere.getSunlight();
        toLinear(color, intensity * sunlight * exposure * PBR_DIRECT_LIGHT_SCALE);
        light.set(linearColor, direction);
        directionalLightsAttribute.lights.add(light);
    }

    /** Direct directional light setter used when TimeOfDayCycle already computes intensity. */
    private void setDirectionalLightDirect(DirectionalLight light, Color color, float intensity, Vector3 direction) {
        toLinear(color, intensity * exposure * PBR_DIRECT_LIGHT_SCALE);
        light.set(linearColor, direction);
        directionalLightsAttribute.lights.add(light);
    }

    private DirectionalLight pooledDirectionalLight(int index) {
        while (directionalLightPool.size() <= index) {
            directionalLightPool.add(new DirectionalLight());
        }
        return directionalLightPool.get(index);
    }

    private PointLight pooledPointLight(int index) {
        while (pointLightPool.size() <= index) {
            pointLightPool.add(new PointLight());
        }
        return pointLightPool.get(index);
    }

    private SpotLight pooledSpotLight(int index) {
        while (spotLightPool.size() <= index) {
            spotLightPool.add(new SpotLight());
        }
        return spotLightPool.get(index);
    }

    /** Quality-aware active point-light budget (LOW: 2, MEDIUM: 6, HIGH: 8). */
    int maxPointLightsForQuality() {
        return switch (quality) {
            case LOW -> 2;
            case MEDIUM -> 6;
            case HIGH -> SHADER_MAX_POINT_LIGHTS;
        };
    }

    /** Quality-aware active spotlight budget (LOW: 1, MEDIUM: 4, HIGH: 4). */
    int maxSpotLightsForQuality() {
        return quality == RenderQuality3D.LOW ? 1 : SHADER_MAX_SPOT_LIGHTS;
    }

    /** Selects up to {@code count} entity indices, keeping those closest to the active camera when capped. */
    private int[] selectNearestLights(List<Entity> entities, int count) {
        int n = entities.size();
        if (count <= 0) {
            return new int[0];
        }
        if (n <= count || camera == null) {
            int[] order = new int[count];
            for (int i = 0; i < count; i++) {
                order[i] = i;
            }
            return order;
        }
        Vector3 camPos = camera.getPosition();
        float[] distSq = new float[n];
        Integer[] indices = new Integer[n];
        for (int i = 0; i < n; i++) {
            Vector3 p = entities.get(i).getTransform().getWorldPosition();
            distSq[i] = p.dst2(camPos);
            indices[i] = i;
        }
        Arrays.sort(indices, (a, b) -> Float.compare(distSq[a], distSq[b]));
        int[] selected = new int[count];
        for (int i = 0; i < count; i++) {
            selected[i] = indices[i];
        }
        return selected;
    }

    /** Effective shadow-map resolution honoring explicit light override and LOW-quality GPU cap. */
    public int getEffectiveShadowMapSize() {
        return effectiveShadowMapSize();
    }

    private int effectiveShadowMapSize() {
        int base = (shadowCaster != null && shadowCaster.getShadowMapResolution() > 0)
            ? shadowCaster.getShadowMapResolution()
            : quality.getShadowMapSize();
        return quality == RenderQuality3D.LOW ? Math.min(base, LOW_QUALITY_MAX_SHADOW_MAP) : base;
    }

    /** Effective shadow distance honoring explicit light override and LOW-quality GPU scaling. */
    public float getEffectiveShadowDistance() {
        return effectiveShadowDistance();
    }

    private float effectiveShadowDistance() {
        float base = (shadowCaster != null && shadowCaster.getShadowDistance() > 0f)
            ? shadowCaster.getShadowDistance()
            : this.shadowDistance;
        return quality == RenderQuality3D.LOW ? base * LOW_QUALITY_SHADOW_DISTANCE_SCALE : base;
    }

    private float resolveShadowSoftMode() {
        if ((shadowCaster != null && !shadowCaster.isSoftShadows()) || quality == RenderQuality3D.LOW) {
            return EnvironmentRenderAttribute.SHADOW_MODE_HARD;
        }
        return quality == RenderQuality3D.HIGH
            ? EnvironmentRenderAttribute.SHADOW_MODE_PCF9
            : EnvironmentRenderAttribute.SHADOW_MODE_PCF4;
    }

    /**
     * Sets {@link #linearColor} to the linear-space version of the sRGB {@code color}, times {@code scale}. Fields
     * are assigned directly: {@code Color.set(r, g, b, a)} clamps to 1, which would cap light above white.
     */
    private void toLinear(Color color, float scale) {
        linearColor.r = (float) Math.pow(color.r, DISPLAY_GAMMA) * scale;
        linearColor.g = (float) Math.pow(color.g, DISPLAY_GAMMA) * scale;
        linearColor.b = (float) Math.pow(color.b, DISPLAY_GAMMA) * scale;
        linearColor.a = 1f;
    }

    /** Bakes the sky light maps when there are none or the sky colors or quality changed. */
    private boolean ensureSkyLightMaps() {
        Color sky = timeOfDaySample != null ? timeOfDaySample.skyLightColor() : skyLight.getSkyColor();
        Color ground = timeOfDaySample != null ? timeOfDaySample.groundLightColor() : skyLight.getGroundColor();
        boolean playingTod = atmosphere != null && atmosphere.isTimeOfDayEnabled() && atmosphere.isTimeOfDayPlaying();
        if (skyLightMaps != null && quality == bakedQuality) {
            if (!playingTod && sky.equals(bakedSkyColor) && ground.equals(bakedGroundColor)) {
                return true;
            }
            if (playingTod && colorWithin(sky, bakedSkyColor, TIME_OF_DAY_IBL_REBAKE_THRESHOLD)
                && colorWithin(ground, bakedGroundColor, TIME_OF_DAY_IBL_REBAKE_THRESHOLD)) {
                return true;
            }
        }
        releaseSkyLightMaps();
        Vector3 sunDirection = effectiveSunDirection.isZero() ? DEFAULT_LIGHT_DIRECTION : effectiveSunDirection;
        SkyLightComponent bakeSource = skyLight;
        if (timeOfDaySample != null) {
            bakeSource = skyLight.copy();
            bakeSource.setSkyColor(sky);
            bakeSource.setGroundColor(ground);
        }
        // Baking renders into the builder's own frame buffers, which rebinds the default one
        saveRenderTarget();
        try {
            skyLightMaps = bakeSkyLight(bakeSource, sunDirection, quality);
        } finally {
            restoreRenderTarget();
        }
        bakedSkyColor.set(sky);
        bakedGroundColor.set(ground);
        bakedQuality = quality;
        return skyLightMaps != null;
    }

    private static boolean colorWithin(Color a, Color b, float tolerance) {
        return Math.abs(a.r - b.r) <= tolerance
            && Math.abs(a.g - b.g) <= tolerance
            && Math.abs(a.b - b.b) <= tolerance;
    }

    private void releaseSkyLightMaps() {
        if (skyLightMaps != null) {
            SkyLightMaps maps = skyLightMaps;
            skyLightMaps = null;
            maps.dispose();
        }
    }

    @Override
    public void resize(int width, int height) {
        if (camera != null) {
            camera.resize(width, height);
        }
    }

    @Override
    public void render(float deltaTime) {
        if (!initialized || disposed) {
            return;
        }

        // 1. Clear. With clearing disabled the host has drawn a background (e.g. a grid); only depth is reset.
        if (Gdx.gl != null) {
            if (clearEnabled) {
                Gdx.gl.glClearColor(clearColor.r, clearColor.g, clearColor.b, clearColor.a);
                Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
            } else {
                Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
            }
        }

        // 2. Update camera projection and restore this camera's GL viewport (see SceneRenderer2D.render)
        if (camera != null) {
            camera.update();
            if (Gdx.gl != null && camera.getViewport() != null) {
                camera.getViewport().apply();
            }
        }

        // 3. Skip scene rendering if no scene or scene is inactive
        if (activeScene == null || !activeScene.isActive() || modelBatch == null || camera == null) {
            return;
        }

        // 4. Advance optional Time-of-Day clock (editor preview & Play), synchronize scene lights, ensure shadow map
        //    exists at the effective resolution, and recompile shaders when the tone mapping operator changed
        AtmosphereComponent activeAtmo = findAtmosphere(activeScene);
        if (activeAtmo != null) {
            TimeOfDayCycle.advance(activeAtmo, deltaTime);
        }
        updateEnvironmentLights();
        int desiredShadowSize = effectiveShadowMapSize();
        if (shadowCaster != null && shadowsEnabled) {
            if (shadowLight == null) {
                // Creating a frame buffer rebinds the default one; keep the host's target
                saveRenderTarget();
                try {
                    shadowLight = createShadowLight(desiredShadowSize);
                    currentShadowMapSize = desiredShadowSize;
                } finally {
                    restoreRenderTarget();
                }
                updateEnvironmentLights();
            } else if (desiredShadowSize != currentShadowMapSize) {
                saveRenderTarget();
                try {
                    shadowLight.setShadowMapSize(desiredShadowSize, desiredShadowSize);
                    currentShadowMapSize = desiredShadowSize;
                } finally {
                    restoreRenderTarget();
                }
            }
        }
        if (requestedOperator != compiledOperator) {
            recompileForOperator(requestedOperator);
        }

        // 5. Pose and place everything to draw
        List<PrimitiveDraw> draws = collectPrimitives(activeScene);
        List<ModelDraw> modelDraws = modelAssets != null ? collectModels(activeScene) : List.of();
        drawList.clear();
        drawListCastsShadows.clear();
        terrainChunkDraws.clear();
        objectDraws.clear();
        objectCastsShadows.clear();
        for (PrimitiveDraw draw : draws) {
            ModelInstance instance = instanceFor(draw.component());
            instance.transform.set(draw.transform());
            if (!applyMaterial(draw.component(), instance.materials.get(0))) {
                PBRColorAttribute baseColor = (PBRColorAttribute) instance.materials.get(0).get(PBRColorAttribute.BaseColorFactor);
                toLinear(draw.component().getColor(), 1f);
                baseColor.color.set(linearColor.r, linearColor.g, linearColor.b, draw.component().getColor().a);
            }
            syncReceiveShadows(instance, draw.component().isReceiveShadows());
            addObject(instance, draw.component().isCastShadows());
        }
        for (ModelDraw draw : modelDraws) {
            ModelInstance instance = posedInstanceFor(draw.component());
            if (instance != null) {
                instance.transform.set(draw.transform());
                syncReceiveShadows(instance, draw.component().isReceiveShadows());
                addObject(instance, draw.component().isCastShadows());
            }
        }
        terrainTriangles = 0;
        waterDraws.clear();
        waterfallDraws.clear();
        activeTerrainSamples.clear();
        activeTerrainSignature = 17;
        List<TerrainDraw> terrainDraws = terrainLibrary != null ? collectTerrains(activeScene) : List.of();
        for (TerrainDraw draw : terrainDraws) {
            Terrain terrain = draw.component().getTerrainPath().isEmpty() ? null : terrainLibrary.get(draw.component().getTerrainPath());
            if (terrain != null) {
                activeTerrainSamples.add(new WaterShorelineMath.TerrainSampleSource(terrain, draw.transform()));
                activeTerrainSignature = 31 * activeTerrainSignature + terrain.getRevision();
                activeTerrainSignature = 31 * activeTerrainSignature + Arrays.hashCode(draw.transform().val);
            }
        }
        if (waterAnimationEnabled) {
            environmentSeconds += deltaTime;
        }
        updateWaterReflectionTint();
        for (TerrainDraw draw : terrainDraws) {
            addTerrain(draw);
        }
        List<DynamicMeshDraw> dynamicDraws = dynamicMeshSource != null ? collectDynamicMeshes(activeScene) : List.of();
        for (DynamicMeshDraw draw : dynamicDraws) {
            addDynamicMesh(draw);
        }
        List<WaterDraw> waterBodyDraws = collectWaterBodies(activeScene);
        for (WaterDraw draw : waterBodyDraws) {
            addWaterBody(draw);
        }
        List<WaterfallDraw> waterfallDrawList = collectWaterfalls(activeScene);
        waterfallParticlesDrawn = 0;
        for (WaterfallDraw draw : waterfallDrawList) {
            addWaterfall(draw);
        }

        // 6. Shadow pass, then the sky, then the lit pass with depth testing (water last); depth test is switched off again for
        //    later 2D passes
        lastShadowPassNanos = 0L;
        shadowCastersDrawn = 0;
        if (environment.shadowMap != null && Gdx.gl != null && hasShadowCasters()) {
            renderShadowPass();
        }
        // With post-processing (roadmap M6.2) the sky, scene and weather are drawn off-screen, then the effects put the frame back
        boolean capturing = postProcessingEnabled && Gdx.gl != null && resolvePostProcess().isActive()
            && postProcessor().begin(!clearEnabled, clearColor);
        try {
            renderSkySceneAndWeather(deltaTime);
            if (capturing) {
                renderPostProcessDepth();
            }
        } finally {
            if (capturing) {
                postProcessor.finish(postSettings, camera.getGdxCamera());
            }
        }

        // 7. Drop instances of components that are no longer drawn (removed or disabled)
        if (instances.size() > draws.size()) {
            List<MeshPrimitiveComponent> drawn = new ArrayList<>(draws.size());
            for (PrimitiveDraw draw : draws) {
                drawn.add(draw.component());
            }
            instances.keySet().removeIf(component -> !drawn.contains(component));
        }
        releaseUndrawnDynamicMeshes(dynamicDraws);
        releaseUndrawnTerrains(terrainDraws);
        releaseUndrawnWaterBodies(waterBodyDraws);
        releaseUndrawnWaterfalls(waterfallDrawList);
        if (modelInstances.size() > modelDraws.size()) {
            List<ModelComponent> drawn = new ArrayList<>(modelDraws.size());
            for (ModelDraw draw : modelDraws) {
                drawn.add(draw.component());
            }
            modelInstances.keySet().removeIf(component -> !drawn.contains(component));
        }
    }

    /** The sky, then the lit pass with depth testing (water last), then the weather; depth test is off again afterwards. */
    private void renderSkySceneAndWeather(float deltaTime) {
        if (atmosphere != null) {
            Color zenithOverride = timeOfDaySample != null ? timeOfDaySample.skyZenith() : null;
            Color horizonOverride = timeOfDaySample != null ? timeOfDaySample.skyHorizon() : null;
            atmosphereRenderer().drawSky(camera.getGdxCamera(), atmosphere, zenithOverride, horizonOverride,
                effectiveSunDirection, effectiveSunColor, effectiveSunIntensity, quality);
            if (skyOverlay != null) {
                skyOverlay.run();
            }
        }
        if (!drawList.isEmpty() || !objectDraws.isEmpty() || !terrainChunkDraws.isEmpty() || !waterDraws.isEmpty() || !waterfallDraws.isEmpty()) {
            if (Gdx.gl != null) {
                Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
                Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
            }
            try {
                modelBatch.begin(camera.getGdxCamera());
                Throwable passFailure = null;
                try {
                    for (ModelInstance instance : drawList) {
                        modelBatch.render(instance, environment);
                    }
                    Frustum view = camera.getGdxCamera().frustum;
                    objectsDrawn = 0;
                    for (int i = 0; i < objectDraws.size(); i++) {
                        if (ObjectCulling.touches(view, objectBounds, i * ObjectCulling.STRIDE)) {
                            modelBatch.render(objectDraws.get(i), environment);
                            objectsDrawn++;
                        }
                    }
                    for (int i = 0; i < terrainChunkDraws.size(); i++) {
                        modelBatch.render(terrainChunkDraws.get(i), environment);
                    }
                    for (int i = 0; i < waterDraws.size(); i++) {
                        modelBatch.render(waterDraws.get(i), environment);
                    }
                    for (int i = 0; i < waterfallDraws.size(); i++) {
                        modelBatch.render(waterfallDraws.get(i), environment);
                    }
                } catch (RuntimeException | Error failure) {
                    passFailure = failure;
                }
                // Ends the pass, or drops it and rethrows the first failure so the next frame can begin again (A09-D1)
                RecoverableModelBatch.endPass(modelBatch, passFailure);
            } finally {
                if (Gdx.gl != null) {
                    Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
                }
            }
        }

        if (atmosphere != null) {
            atmosphereRenderer().drawWeather(camera.getGdxCamera(), atmosphere, deltaTime);
        }
    }

    /** Draws the scene's depth, packed into colours, for the post-processing effects and the host's depth buffer. */
    private void renderPostProcessDepth() {
        postProcessor.beginDepth();
        if (drawList.isEmpty() && objectDraws.isEmpty() && terrainChunkDraws.isEmpty() && waterDraws.isEmpty()) {
            return;
        }
        if (postDepthBatch == null) {
            postDepthBatch = createPostDepthBatch();
        }
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        try {
            postDepthBatch.begin(camera.getGdxCamera());
            try {
                for (ModelInstance instance : drawList) {
                    postDepthBatch.render(instance);
                }
                Frustum view = camera.getGdxCamera().frustum;
                for (int i = 0; i < objectDraws.size(); i++) {
                    if (ObjectCulling.touches(view, objectBounds, i * ObjectCulling.STRIDE)) {
                        postDepthBatch.render(objectDraws.get(i));
                    }
                }
                for (int i = 0; i < terrainChunkDraws.size(); i++) {
                    postDepthBatch.render(terrainChunkDraws.get(i));
                }
                for (int i = 0; i < waterDraws.size(); i++) {
                    postDepthBatch.render(waterDraws.get(i));
                }
            } finally {
                postDepthBatch.end();
            }
        } finally {
            Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        }
    }

    /**
     * Works out the post-processing the camera sees now from the scene's Post Process Volumes (roadmap M6.2) and returns it; neutral
     * without a scene or camera. Called by {@link #render} every frame; pure scene traversal, usable without a graphics context.
     */
    public PostProcessSettings resolvePostProcess() {
        if (camera == null) {
            return postSettings.reset();
        }
        return postVolumes.resolve(activeScene, camera.getGdxCamera().position, postSettings);
    }

    /** The post-processing found by the last {@link #resolvePostProcess()}. */
    public PostProcessSettings getPostProcessSettings() {
        return postSettings;
    }

    /** Whether Post Process Volumes change the frame; on by default. */
    public boolean isPostProcessingEnabled() {
        return postProcessingEnabled;
    }

    /** Switches post-processing on or off, such as for a view that must show the scene's plain colours. */
    public void setPostProcessingEnabled(boolean enabled) {
        this.postProcessingEnabled = enabled;
    }

    private PostProcessor postProcessor() {
        if (postProcessor == null) {
            postProcessor = new PostProcessor();
        }
        return postProcessor;
    }

    /** Brings the graphics copy of a terrain up to date and adds its chunks to the draw list. A missing or unreadable file draws nothing. */
    private void addTerrain(TerrainDraw draw) {
        TerrainComponent component = draw.component();
        Terrain terrain = component.getTerrainPath().isEmpty() ? null : terrainLibrary.get(component.getTerrainPath());
        TerrainGpu gpu = terrainMeshes.get(component);
        if (terrain == null) {
            if (gpu != null) {
                terrainMeshes.remove(component);
                gpu.dispose();
            }
            return;
        }
        if (gpu == null || gpu.getTerrain() != terrain) {
            if (gpu != null) {
                gpu.dispose();
            }
            gpu = new TerrainGpu(terrain);
            terrainMeshes.put(component, gpu);
        }
        if (terrain.hasWater()) {
            gpu.updateTerrainWaterUniforms(environmentSeconds, waterReflectLinear, waterProceduralTexture(), quality);
        }
        boolean lod = terrainLod && camera != null;
        TerrainSplatAttribute splat = resolveTerrainSplat(terrain);
        List<ModelInstance> chunks;
        if (lod) {
            // The camera in the terrain's own space decides each chunk's level of detail (roadmap M3.8)
            terrainInverse.set(draw.transform()).inv();
            chunks = gpu.sync(terrainCamera.set(camera.getPosition()).mul(terrainInverse), splat);
        } else {
            chunks = gpu.sync(null, splat);
        }
        Frustum frustum = lod ? camera.getGdxCamera().frustum : null;
        float scale = lod ? draw.transform().getScale(terrainScale).len() / (float) Math.sqrt(3) : 1f;
        for (int i = 0; i < chunks.size(); i++) {
            ModelInstance chunk = chunks.get(i);
            chunk.transform.set(draw.transform());
            if (i >= gpu.chunkCount()) {
                // Terrain water renders in the transparent water pass after opaque terrain & objects (V05-003)
                waterDraws.add(chunk);
                continue;
            }
            if (frustum == null) {
                drawList.add(chunk);
                drawListCastsShadows.add(true);
                terrainTriangles += chunk.nodes.get(0).parts.get(0).meshPart.size / 3;
                continue;
            }
            // A chunk wholly out of view is not drawn (roadmap M3.8)
            gpu.chunkCenter(i, terrainCenter).mul(draw.transform());
            float radius = gpu.chunkRadius(i) * scale;
            if (!frustum.sphereInFrustum(terrainCenter, radius)) {
                continue;
            }
            int at = terrainChunkDraws.size() * 4;
            if (at + 4 > terrainChunkBounds.length) {
                terrainChunkBounds = Arrays.copyOf(terrainChunkBounds, terrainChunkBounds.length * 2);
            }
            terrainChunkBounds[at] = terrainCenter.x;
            terrainChunkBounds[at + 1] = terrainCenter.y;
            terrainChunkBounds[at + 2] = terrainCenter.z;
            terrainChunkBounds[at + 3] = radius;
            terrainChunkDraws.add(chunk);
            terrainTriangles += chunk.nodes.get(0).parts.get(0).meshPart.size / 3;
        }
    }

    /** Brings the graphics copy of a water body up to date and adds it to the water draws (roadmap M3.9, V05). */
    private void addWaterBody(WaterDraw draw) {
        WaterBodyComponent water = draw.component();
        WaterBodyGpu gpu = waterBodies.get(water);
        if (gpu == null) {
            gpu = new WaterBodyGpu();
            waterBodies.put(water, gpu);
        }
        water.getShallowColor(atmosphereColor);
        toLinear(atmosphereColor, 1f);
        waterShallowLinear.set(linearColor);
        water.getColor(atmosphereColor);
        float opacity = atmosphereColor.a;
        toLinear(atmosphereColor, 1f);
        waterDeepLinear.set(linearColor);
        waterDeepLinear.a = opacity;
        ModelInstance instance = gpu.sync(
            water, draw.transform(), environmentSeconds,
            waterShallowLinear, waterDeepLinear, waterReflectLinear,
            waterProceduralTexture(), quality,
            activeTerrainSamples, activeTerrainSignature);
        instance.transform.set(draw.transform());
        waterDraws.add(instance);
    }

    /** Brings the graphics copy of a bounded waterfall up to date and adds curtain, base splash, and mist draws (V05-006). */
    private void addWaterfall(WaterfallDraw draw) {
        WaterfallComponent wf = draw.component();
        WaterfallGpu gpu = waterfalls.get(wf);
        if (gpu == null) {
            gpu = new WaterfallGpu();
            waterfalls.put(wf, gpu);
        }
        wf.getColor(atmosphereColor);
        float opacity = atmosphereColor.a;
        toLinear(atmosphereColor, 1f);
        waterfallLinear.set(linearColor);
        waterfallLinear.a = opacity;
        gpu.sync(wf, draw.transform(), camera != null ? camera.getGdxCamera() : null,
            environmentSeconds, waterfallLinear, waterProceduralTexture(), quality, waterfallDraws);
        waterfallParticlesDrawn += gpu.lastParticleCount();
    }

    private void releaseUndrawnWaterfalls(List<WaterfallDraw> draws) {
        if (waterfalls.size() <= draws.size()) {
            return;
        }
        List<WaterfallComponent> drawn = new ArrayList<>(draws.size());
        for (WaterfallDraw draw : draws) {
            drawn.add(draw.component());
        }
        for (Iterator<Map.Entry<WaterfallComponent, WaterfallGpu>> it = waterfalls.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<WaterfallComponent, WaterfallGpu> entry = it.next();
            if (!drawn.contains(entry.getKey())) {
                entry.getValue().dispose();
                it.remove();
            }
        }
    }

    private com.badlogic.gdx.graphics.Texture waterProceduralTexture() {
        if (Gdx.gl == null) {
            return null;
        }
        if (waterTextures == null) {
            waterTextures = WaterProceduralTextures.createGpu();
        }
        return waterTextures.getTexture();
    }

    /** Computes linear Fresnel reflection sky tint from the active TimeOfDay, Atmosphere, or SkyLight (V05-004, V05-007). */
    private void updateWaterReflectionTint() {
        if (timeOfDaySample != null) {
            Color h = timeOfDaySample.skyHorizon();
            Color z = timeOfDaySample.skyZenith();
            atmosphereColor.set(
                h.r * 0.65f + z.r * 0.35f,
                h.g * 0.65f + z.g * 0.35f,
                h.b * 0.65f + z.b * 0.35f, 1f);
            toLinear(atmosphereColor, Math.max(0.15f, exposure * 0.85f));
            waterReflectLinear.set(linearColor);
            return;
        }
        if (atmosphere != null) {
            Color h = atmosphere.getHorizonColor();
            Color z = atmosphere.getZenithColor();
            atmosphereColor.set(
                h.r * 0.65f + z.r * 0.35f,
                h.g * 0.65f + z.g * 0.35f,
                h.b * 0.65f + z.b * 0.35f, 1f);
            float scale = Math.max(0.12f, atmosphere.getSunlight() * 0.85f * exposure);
            toLinear(atmosphereColor, scale);
            waterReflectLinear.set(linearColor);
            return;
        }
        if (skyLight != null) {
            toLinear(skyLight.getSkyColor(), Math.max(0.15f, skyLight.getIntensity() * exposure));
            waterReflectLinear.set(linearColor);
            return;
        }
        waterReflectLinear.set(0.28f, 0.44f, 0.64f, 1f);
    }

    /** Enables or pauses live water and waterfall animation preview (V05-008). */
    public void setWaterAnimationEnabled(boolean enabled) {
        this.waterAnimationEnabled = enabled;
    }

    public boolean isWaterAnimationEnabled() {
        return waterAnimationEnabled;
    }

    /** Total waterfall mist &amp; splash particles drawn in the last frame, for profiling and tests. */
    public int getWaterfallParticlesDrawn() {
        return waterfallParticlesDrawn;
    }

    /** Frees the graphics copies of water bodies whose component is no longer drawn. */
    private void releaseUndrawnWaterBodies(List<WaterDraw> draws) {
        if (waterBodies.size() <= draws.size()) {
            return;
        }
        List<WaterBodyComponent> drawn = new ArrayList<>(draws.size());
        for (WaterDraw draw : draws) {
            drawn.add(draw.component());
        }
        for (Iterator<Map.Entry<WaterBodyComponent, WaterBodyGpu>> it = waterBodies.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<WaterBodyComponent, WaterBodyGpu> entry = it.next();
            if (!drawn.contains(entry.getKey())) {
                entry.getValue().dispose();
                it.remove();
            }
        }
    }

    private AtmosphereRenderer atmosphereRenderer() {
        if (atmosphereRenderer == null) {
            atmosphereRenderer = new AtmosphereRenderer();
        }
        return atmosphereRenderer;
    }

    /**
     * Sets what is drawn right after a Sky and Weather's sky and before the scene, such as the editor's ground grid, which the sky
     * would otherwise cover (roadmap M3.9). Only runs in frames that draw a sky; null for nothing.
     */
    public void setSkyOverlay(Runnable overlay) {
        this.skyOverlay = overlay;
    }

    /** The Sky and Weather component the last frame used (roadmap M3.9), or null when the scene has none. */
    public AtmosphereComponent getAtmosphere() {
        return atmosphere;
    }

    /** Rain drops or snow flakes drawn in the last frame (roadmap M3.9), for statistics; 0 without weather. */
    public int getWeatherParticles() {
        return atmosphereRenderer == null || atmosphere == null ? 0 : atmosphereRenderer.weatherParticles();
    }

    /**
     * Whether terrain chunks far from the camera are drawn with fewer triangles and chunks wholly out of view are not drawn (roadmap
     * M3.8; on by default). Off draws every chunk at full detail, for comparison. A culled chunk casts no shadow into the view, which
     * matters only for a hill just behind the camera.
     */
    public void setTerrainLod(boolean enabled) {
        this.terrainLod = enabled;
    }

    public boolean isTerrainLod() {
        return terrainLod;
    }

    /**
     * Draws only the shapes and models in view, and in the shadow pass only those in the shadow map's area (roadmap M3.6, TD-097; on
     * by default). Off draws every one in every pass, for comparison. Animated and skinned models are always drawn.
     */
    public void setObjectCulling(boolean enabled) {
        this.objectCullingEnabled = enabled;
    }

    public boolean isObjectCulling() {
        return objectCullingEnabled;
    }

    /** Shapes and models that could be culled and were drawn in the last frame's lit pass, for statistics. */
    public int getObjectsDrawn() {
        return objectsDrawn;
    }

    /** Shapes and models that could be culled in the last frame, drawn or not. */
    public int getCullableObjects() {
        return objectDraws.size();
    }

    /** An object to draw: culled by its bounding sphere when culling is on and it cannot move outside its rest pose. */
    private void addObject(ModelInstance instance, boolean castsShadows) {
        int at = objectDraws.size() * ObjectCulling.STRIDE;
        if (at + ObjectCulling.STRIDE > objectBounds.length) {
            objectBounds = Arrays.copyOf(objectBounds, objectBounds.length * 2);
        }
        if (objectCullingEnabled && objectCulling.worldSphere(instance, objectBounds, at)) {
            objectDraws.add(instance);
            objectCastsShadows.add(castsShadows);
        } else {
            drawList.add(instance);
            drawListCastsShadows.add(castsShadows);
        }
    }

    private void syncReceiveShadows(ModelInstance instance, boolean receiveShadows) {
        for (int i = 0; i < instance.materials.size; i++) {
            Material mat = instance.materials.get(i);
            if (receiveShadows) {
                if (mat.has(EnvironmentRenderAttribute.NoShadowReceiveAttribute.Type)) {
                    mat.remove(EnvironmentRenderAttribute.NoShadowReceiveAttribute.Type);
                }
            } else if (!mat.has(EnvironmentRenderAttribute.NoShadowReceiveAttribute.Type)) {
                mat.set(noShadowReceiveAttribute);
            }
        }
    }

    private boolean hasShadowCasters() {
        if (!terrainChunkDraws.isEmpty()) {
            return true;
        }
        for (int i = 0; i < drawListCastsShadows.size(); i++) {
            if (drawListCastsShadows.get(i)) {
                return true;
            }
        }
        for (int i = 0; i < objectCastsShadows.size(); i++) {
            if (objectCastsShadows.get(i)) {
                return true;
            }
        }
        return false;
    }

    /** Triangles of terrain drawn in the last frame (roadmap M3.8), for statistics. */
    public int getTerrainTriangles() {
        return terrainTriangles;
    }

    /** Frees the graphics copies of terrains whose component is no longer drawn. */
    private void releaseUndrawnTerrains(List<TerrainDraw> draws) {
        if (terrainMeshes.size() <= draws.size()) {
            return;
        }
        List<TerrainComponent> drawn = new ArrayList<>(draws.size());
        for (TerrainDraw draw : draws) {
            drawn.add(draw.component());
        }
        for (Iterator<Map.Entry<TerrainComponent, TerrainGpu>> it = terrainMeshes.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<TerrainComponent, TerrainGpu> entry = it.next();
            if (!drawn.contains(entry.getKey())) {
                entry.getValue().dispose();
                it.remove();
            }
        }
    }

    /** Brings the graphics copy of a dynamic mesh up to date and adds its chunks to the draw list. */
    private void addDynamicMesh(DynamicMeshDraw draw) {
        DynamicMeshComponent component = draw.component();
        DynamicMesh mesh = dynamicMeshSource.find(component.getMeshPath());
        if (mesh == null) {
            component.setBounds(null);
            DynamicMeshGpu<GlChunkTarget> stale = dynamicMeshes.remove(component);
            if (stale != null) {
                stale.dispose();
            }
            return;
        }
        DynamicMeshGpu<GlChunkTarget> gpu = dynamicMeshes.get(component);
        if (gpu == null || gpu.getSource() != mesh) {
            if (gpu != null) {
                gpu.dispose();
            }
            gpu = new DynamicMeshGpu<>(mesh, GlChunkTarget::new);
            dynamicMeshes.put(component, gpu);
        }
        gpu.sync();
        boolean wireframe = dynamicMeshSource.isWireframe();
        component.setBounds(mesh.getBounds(dynamicBounds));
        Color color = component.getColor();
        toLinear(color, 1f);
        for (int chunk = 0; chunk < gpu.getChunkCount(); chunk++) {
            GlChunkTarget target = gpu.getTarget(chunk);
            target.setColor(linearColor, color.a);
            target.getInstance().transform.set(draw.transform());
            drawList.add(target.getInstance());
            drawListCastsShadows.add(true);
            if (wireframe) {
                target.getWireInstance().transform.set(draw.transform());
                drawList.add(target.getWireInstance());
                drawListCastsShadows.add(false);
            }
        }
    }

    /** Disposes the graphics copies of dynamic meshes whose components are removed, disabled or inactive. */
    private void releaseUndrawnDynamicMeshes(List<DynamicMeshDraw> drawn) {
        if (dynamicMeshes.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<DynamicMeshComponent, DynamicMeshGpu<GlChunkTarget>>> entries =
            dynamicMeshes.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<DynamicMeshComponent, DynamicMeshGpu<GlChunkTarget>> entry = entries.next();
            boolean stillDrawn = false;
            for (DynamicMeshDraw draw : drawn) {
                stillDrawn |= draw.component() == entry.getKey();
            }
            if (!stillDrawn) {
                entries.remove();
                entry.getValue().dispose();
            }
        }
    }

    /** Renders scene depth from the shadow caster into the shadow map, then restores the host's frame buffer. */
    private void renderShadowPass() {
        long startNanos = System.nanoTime();
        if (shadowBatch == null) {
            shadowBatch = createShadowBatch();
        }
        var view = camera.getGdxCamera();
        int mapSize = effectiveShadowMapSize();
        float dist = effectiveShadowDistance();
        if (view instanceof OrthographicCamera ortho) {
            // Orthographic/isometric cameras sit at the viewed ground center (OrthographicViewCamera.focus);
            // fit shadows around that focus and expand to cover the visible span when zoomed out.
            float visibleSpan = Math.max(ortho.viewportWidth, ortho.viewportHeight) * ortho.zoom;
            float orthoDist = Math.min(DirectionalLightComponent.MAX_SHADOW_DISTANCE, Math.max(dist, visibleSpan * 1.15f));
            shadowBounds.fitCentered(view.position, shadowLight.direction, orthoDist, mapSize);
        } else {
            shadowBounds.fit(view.position, view.direction, shadowLight.direction, dist, mapSize);
        }
        shadowLight.setViewport(shadowBounds.getSize(), shadowBounds.getSize(), 0f, 2f * shadowBounds.getDepth());
        shadowLight.setCenter(shadowBounds.getCenter());

        int drawnCasters = 0;
        saveRenderTarget();
        shadowLight.begin();
        try {
            shadowBatch.begin(shadowLight.getCamera());
            try {
                for (int i = 0; i < drawList.size(); i++) {
                    if (drawListCastsShadows.get(i)) {
                        shadowBatch.render(drawList.get(i));
                        drawnCasters++;
                    }
                }
                // Only the terrain chunks inside the shadow map's area cast into it (roadmap M3.8); the map covers a small area
                // around the camera, and drawing every chunk in view into it cost a draw call each for nothing. Objects likewise
                // (roadmap M3.6): one behind the camera still casts into the view when it is inside the map's area
                Frustum shadowFrustum = shadowLight.getCamera().frustum;
                for (int i = 0; i < objectDraws.size(); i++) {
                    if (objectCastsShadows.get(i)
                        && ObjectCulling.touches(shadowFrustum, objectBounds, i * ObjectCulling.STRIDE)) {
                        shadowBatch.render(objectDraws.get(i));
                        drawnCasters++;
                    }
                }
                for (int i = 0; i < terrainChunkDraws.size(); i++) {
                    int at = i * 4;
                    if (shadowFrustum.sphereInFrustum(terrainChunkBounds[at], terrainChunkBounds[at + 1], terrainChunkBounds[at + 2],
                        terrainChunkBounds[at + 3])) {
                        shadowBatch.render(terrainChunkDraws.get(i));
                        drawnCasters++;
                    }
                }
            } finally {
                shadowBatch.end();
            }
        } finally {
            shadowLight.end();
            restoreRenderTarget();
            shadowCastersDrawn = drawnCasters;
            lastShadowPassNanos = System.nanoTime() - startNanos;
        }
    }

    /**
     * Remembers the bound frame buffer and viewport. LibGDX 1.14 frame buffers do not nest: creating one or calling
     * {@code end()} binds the default frame buffer, which would send the rest of the frame past a host's off-screen
     * target. No-op without a GL context.
     */
    private void saveRenderTarget() {
        if (Gdx.gl == null) {
            return;
        }
        if (glQuery == null) {
            glQuery = BufferUtils.newIntBuffer(GL_INT_QUERY_SIZE);
        }
        glQuery.clear();
        Gdx.gl.glGetIntegerv(GL20.GL_FRAMEBUFFER_BINDING, glQuery);
        savedFrameBuffer = glQuery.get(0);
        glQuery.clear();
        Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, glQuery);
        glQuery.get(savedViewport, 0, savedViewport.length);
    }

    /** Rebinds what {@link #saveRenderTarget()} remembered. */
    private void restoreRenderTarget() {
        if (Gdx.gl == null) {
            return;
        }
        Gdx.gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, savedFrameBuffer);
        Gdx.gl.glViewport(savedViewport[0], savedViewport[1], savedViewport[2], savedViewport[3]);
    }

    private void recompileForOperator(ToneMappingComponent.Operator operator) {
        ModelBatch previous = modelBatch;
        compiledOperator = operator;
        modelBatch = createModelBatch();
        if (previous != null) {
            previous.dispose();
        }
    }

    /**
     * Loads the component's model if needed, reports what was loaded back to the component, and poses the
     * instance at the component's clip and time.
     *
     * @return the posed instance, or null if the model failed to load (the reason is in the component's info)
     */
    ModelInstance posedInstanceFor(ModelComponent component) {
        ModelAssets.LoadedModel loaded = modelAssets.get(component.getModelPath());
        ModelComponent.ModelInfo info = loaded != null ? loaded.info() : modelAssets.info(component.getModelPath());
        if (!info.equals(component.getModelInfo())) {
            component.setModelInfo(info);
        }
        if (loaded == null) {
            modelInstances.remove(component);
            return null;
        }
        CachedModel cached = modelInstances.get(component);
        if (cached == null || cached.model() != loaded.model()) {
            ModelInstance instance = new ModelInstance(loaded.model());
            cached = new CachedModel(loaded.model(), instance, new ModelPoser(instance));
            modelInstances.put(component, cached);
        }
        // TD-121: while the component cross-fades, the pose blends the clip it fades out with the one it fades in
        cached.poser().pose(component.getFadeFromAnimation(), component.getFadeFromTime(), component.getAnimation(),
            component.getTime(), component.getFadeWeight());
        return cached.instance();
    }

    /**
     * The posed instance last drawn for {@code component} (for skeleton overlays), or null if it has not been
     * drawn. Owned by this renderer; callers must not keep it across frames.
     */
    public ModelInstance getModelInstance(ModelComponent component) {
        CachedModel cached = modelInstances.get(component);
        return cached == null ? null : cached.instance();
    }

    public ModelAssets getModelAssets() {
        return modelAssets;
    }

    /**
     * Where Mesh Primitives get their {@code .material} files from (TD-081); null (the default) ignores material paths. The library
     * hands out one shared material per file, so a change made to it shows on the next frame everywhere it is used. The caller keeps
     * ownership.
     */
    public void setMaterialLibrary(MaterialLibrary materialLibrary) {
        this.materialLibrary = materialLibrary;
        if (materialTextures != null) {
            materialTextures.dispose();
        }
        materialTextures = materialLibrary == null ? null : new MaterialTextures(materialLibrary.getSource());
        if (terrainAtlas != null) {
            terrainAtlas.dispose();
            terrainAtlas = null;
        }
        appliedMaterials.clear();
        // Instances may still carry textures just disposed; fresh copies of the unit models do not
        instances.clear();
    }

    /**
     * Where Terrain components get their {@code .terrain} files from (TD-082); null (the default) draws no terrain. The library hands out
     * one shared terrain per file, so a brush stroke shows on the next frame. The caller keeps ownership.
     */
    public void setTerrainLibrary(TerrainLibrary terrainLibrary) {
        this.terrainLibrary = terrainLibrary;
        terrainMeshes.values().forEach(TerrainGpu::dispose);
        terrainMeshes.clear();
        bindColliderGeometry();
    }

    /**
     * Why a texture a material names is not drawn (missing file, not an image), or null when it loaded or was never asked for. A
     * texture is read when its material is applied, which is when the material changes, so a fixed file shows after the next edit.
     */
    public String getTextureError(String path) {
        return materialTextures == null ? null : materialTextures.getError(path);
    }

    /**
     * Shapes a primitive's instance by its material. A primitive with no material path, or whose file cannot be read, keeps the
     * plain look (its own colour); the library records why a file could not be read, for the editor to show.
     *
     * @param surface the primitive instance's material, which the shading attributes are set on
     * @return true when the material decided the look, false when the component's own colour should be used
     */
    boolean applyMaterial(MeshPrimitiveComponent component, Material surface) {
        io.github.ldev22live.gdxunity.engine.material.Material material = null;
        if (materialLibrary != null && !component.getMaterialPath().isEmpty()) {
            material = materialLibrary.get(component.getMaterialPath());
        }
        AppliedMaterial applied = appliedMaterials.get(component);
        boolean twoSided = component.getShape() == MeshPrimitiveComponent.Shape.PLANE;
        if (material == null) {
            if (applied != null) {
                MaterialAttributes.reset(surface, PRIMITIVE_ROUGHNESS, twoSided);
                appliedMaterials.remove(component);
            }
            return false;
        }
        if (applied == null || applied.material() != material || applied.revision() != material.getRevision()) {
            MaterialAttributes.apply(material, surface, DISPLAY_GAMMA, twoSided, materialTextures);
            appliedMaterials.put(component, new AppliedMaterial(material, material.getRevision()));
        }
        return true;
    }

    /**
     * Source of imported models; null (the default) skips {@link ModelComponent}s. The caller keeps ownership and
     * disposes it after this renderer.
     */
    public void setModelAssets(ModelAssets modelAssets) {
        this.modelAssets = modelAssets;
        modelInstances.clear();
        bindColliderGeometry();
    }

    /**
     * Lets the active scene's mesh and convex hull colliders read the meshes this renderer shows (TD-052), and its terrain colliders
     * the terrains it draws (TD-087). It reads from this renderer's models and terrain library, so it is set whenever the scene, the
     * models or the library change.
     */
    private void bindColliderGeometry() {
        if (activeScene != null) {
            activeScene.setColliderGeometry(new ColliderGeometry(modelAssets));
            activeScene.setHeightFields(terrainLibrary != null ? new TerrainHeightFields(terrainLibrary) : null);
        }
    }

    public boolean isClearEnabled() {
        return clearEnabled;
    }

    /** Controls whether {@link #render(float)} clears color as well as depth. Default true. */
    public void setClearEnabled(boolean clearEnabled) {
        this.clearEnabled = clearEnabled;
    }

    public boolean isDefaultLightEnabled() {
        return defaultLightEnabled;
    }

    /** Adds a fallback directional light when the scene has none (editor convenience). Default false. */
    public void setDefaultLightEnabled(boolean defaultLightEnabled) {
        this.defaultLightEnabled = defaultLightEnabled;
    }

    public boolean isShadowsEnabled() {
        return shadowsEnabled;
    }

    /** Master switch for shadows, on top of each light's own setting. Default true. */
    public void setShadowsEnabled(boolean shadowsEnabled) {
        this.shadowsEnabled = shadowsEnabled;
    }

    public float getShadowDistance() {
        return shadowDistance;
    }

    /**
     * Width of the shadowed area in front of the camera, in world units. Larger values shadow more of the scene
     * with blurrier edges. Default {@link #DEFAULT_SHADOW_DISTANCE}.
     *
     * @throws IllegalArgumentException if not a finite value above 0
     */
    public void setShadowDistance(float shadowDistance) {
        if (!(shadowDistance > 0f) || Float.isInfinite(shadowDistance)) {
            throw new IllegalArgumentException("shadowDistance must be a finite value > 0: " + shadowDistance);
        }
        this.shadowDistance = shadowDistance;
    }

    public RenderQuality3D getQuality() {
        return quality;
    }

    /**
     * Lighting quality preset. Resizes the shadow map and rebuilds the sky light maps on the next frame. Default
     * {@link RenderQuality3D#MEDIUM}.
     */
    public void setQuality(RenderQuality3D quality) {
        this.quality = Objects.requireNonNull(quality, "quality cannot be null");
        if (shadowLight != null) {
            int size = effectiveShadowMapSize();
            saveRenderTarget();
            try {
                shadowLight.setShadowMapSize(size, size);
                currentShadowMapSize = size;
            } finally {
                restoreRenderTarget();
            }
        }
    }

    /** Whether V03 world-space PBR terrain splatting is enabled (default true unless {@code GDXUNITY_TERRAIN_PBR=0}). */
    public boolean isTerrainPbrEnabled() {
        return terrainPbrEnabled;
    }

    /** Enables or disables V03 PBR terrain splatting (falling back cleanly to vertex-colour terrain shading). */
    public void setTerrainPbrEnabled(boolean enabled) {
        this.terrainPbrEnabled = enabled;
    }

    /** True when terrain will draw with the V03 PBR splat shader on the current quality tier and GPU hardware. */
    public boolean isTerrainPbrActive() {
        return terrainPbrEnabled && terrainHardwareSupported && quality != RenderQuality3D.LOW;
    }

    /** Last terrain PBR texture atlas build time in milliseconds (0 before first build). */
    public double getTerrainAtlasBuildMillis() {
        return terrainAtlas == null ? 0.0 : terrainAtlas.getLastBuildNanos() / 1_000_000.0;
    }

    private TerrainSplatAttribute resolveTerrainSplat(Terrain terrain) {
        if (!terrainPbrEnabled || quality == RenderQuality3D.LOW || Gdx.gl20 == null) {
            return null;
        }
        if (!terrainHardwareChecked) {
            terrainHardwareChecked = true;
            IntBuffer units = BufferUtils.newIntBuffer(GL_INT_QUERY_SIZE);
            Gdx.gl20.glGetIntegerv(GL20.GL_MAX_TEXTURE_IMAGE_UNITS, units);
            int maxUnits = units.get(0);
            terrainHardwareSupported = maxUnits <= 0 || maxUnits >= MIN_TERRAIN_PBR_TEXTURE_UNITS;
        }
        if (!terrainHardwareSupported) {
            return null;
        }
        if (terrainAtlas == null) {
            terrainAtlas = new TerrainTextureAtlas();
        }
        io.github.ldev22live.gdxunity.engine.core.asset.AssetSource assetSource = materialLibrary != null
            ? materialLibrary.getSource()
            : (terrainLibrary != null ? terrainLibrary.getSource() : null);
        io.github.ldev22live.gdxunity.engine.terrain.TerrainMaterialConfig cfg = terrain.getMaterialConfig();
        terrainAtlas.ensureBuilt(cfg, materialLibrary, assetSource);
        int tier = quality == RenderQuality3D.HIGH ? TerrainSplatAttribute.QUALITY_HIGH : TerrainSplatAttribute.QUALITY_MEDIUM;
        return new TerrainSplatAttribute(
            terrainAtlas.getAlbedoAtlas(),
            terrainAtlas.getNormalAtlas(),
            terrainAtlas.getArmAtlas(),
            cfg.getWorldTileSize(),
            cfg.getTriplanarSharpness(),
            cfg.getNormalStrength(),
            tier
        );
    }

    /**
     * The light that casts shadows according to the last environment update: the first enabled, active directional
     * light with shadows on. Null when there is none. Shadows are drawn only when {@link #isShadowsEnabled()} too.
     */
    public DirectionalLightComponent getShadowCaster() {
        return shadowCaster;
    }

    /** Exposure found by the last environment update (1 without a {@link ToneMappingComponent}). */
    public float getExposure() {
        return exposure;
    }

    /** Tone mapping operator the scene asks for, as of the last environment update. */
    public ToneMappingComponent.Operator getToneMappingOperator() {
        return requestedOperator;
    }

    /** Sky light maps in use, or null when the scene has no sky light. Owned by this renderer. */
    public SkyLightMaps getSkyLightMaps() {
        return skyLightMaps;
    }

    /** Effective directional sun vector after Time-of-Day evaluation (a copy). */
    public Vector3 getEffectiveSunDirection() {
        return new Vector3(effectiveSunDirection);
    }

    /** Effective directional sun sRGB color after Time-of-Day evaluation (a copy). */
    public Color getEffectiveSunColor() {
        return new Color(effectiveSunColor);
    }

    /** Number of active point lights uploaded to the PBR environment during the last update. */
    public int getActivePointLightCount() {
        return pointLightsAttribute.lights.size;
    }

    /** Number of active spotlights uploaded to the PBR environment during the last update. */
    public int getActiveSpotLightCount() {
        return spotLightsAttribute.lights.size;
    }

    /** Last shadow pass CPU+GL submission time in nanoseconds (0 when shadow pass did not run). */
    public long getLastShadowPassNanos() {
        return lastShadowPassNanos;
    }

    /** Number of shadow-casting renderables submitted in the last shadow pass. */
    public int getShadowCastersDrawn() {
        return shadowCastersDrawn;
    }

    /**
     * Disposes all GPU resources this renderer owns. Every resource is attempted; failures are reported together
     * as a {@link ResourceDisposalException} (TD-008).
     * Idempotent.
     */
    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        initialized = false;

        instances.clear();
        appliedMaterials.clear();
        modelInstances.clear();
        drawList.clear();
        drawListCastsShadows.clear();
        terrainChunkDraws.clear();
        objectDraws.clear();
        objectCastsShadows.clear();
        currentShadowMapSize = 0;
        ResourceManager owned = new ResourceManager();
        terrainMeshes.values().forEach(owned::register);
        terrainMeshes.clear();
        waterBodies.values().forEach(owned::register);
        waterBodies.clear();
        waterDraws.clear();
        waterfalls.values().forEach(owned::register);
        waterfalls.clear();
        waterfallDraws.clear();
        activeTerrainSamples.clear();
        registerIfPresent(owned, waterTextures);
        waterTextures = null;
        registerIfPresent(owned, atmosphereRenderer);
        atmosphereRenderer = null;
        registerIfPresent(owned, postProcessor);
        postProcessor = null;
        registerIfPresent(owned, postDepthBatch);
        postDepthBatch = null;
        for (DynamicMeshGpu<GlChunkTarget> gpu : dynamicMeshes.values()) {
            owned.register(gpu);
        }
        dynamicMeshes.clear();
        for (Model model : unitModels.values()) {
            owned.register(model);
        }
        unitModels.clear();
        registerIfPresent(owned, modelBatch);
        registerIfPresent(owned, shadowBatch);
        registerIfPresent(owned, shadowLight);
        registerIfPresent(owned, skyLightMaps);
        registerIfPresent(owned, materialTextures);
        registerIfPresent(owned, terrainAtlas);
        materialTextures = null;
        terrainAtlas = null;
        modelBatch = null;
        shadowBatch = null;
        shadowLight = null;
        skyLightMaps = null;
        if (environment != null) {
            environment.shadowMap = null;
        }
        owned.dispose();
    }

    private static void registerIfPresent(ResourceManager owner, Disposable resource) {
        if (resource != null) {
            owner.register(resource);
        }
    }

    public Camera getCamera() {
        return camera;
    }

    public void setCamera(Camera camera) {
        this.camera = Objects.requireNonNull(camera, "camera cannot be null");
    }

    public Scene getActiveScene() {
        return activeScene;
    }

    public void setActiveScene(Scene activeScene) {
        this.activeScene = activeScene;
        bindColliderGeometry();
    }

    public Color getAmbientLight() {
        return new Color(ambientLight);
    }

    /** Flat ambient light (sRGB) used when the scene has no {@link SkyLightComponent}. */
    public void setAmbientLight(Color ambientLight) {
        this.ambientLight = Objects.requireNonNull(ambientLight, "ambientLight cannot be null");
        if (environment != null) {
            updateEnvironmentLights();
        }
    }

    public Environment getEnvironment() {
        return environment;
    }

    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    public Color getClearColor() {
        return clearColor;
    }

    public void setClearColor(Color clearColor) {
        this.clearColor = Objects.requireNonNull(clearColor, "clearColor cannot be null");
    }

    public ModelBatch getModelBatch() {
        return modelBatch;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isDisposed() {
        return disposed;
    }
}
