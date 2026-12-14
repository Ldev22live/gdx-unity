package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.Renderable;
import net.mgsx.gltf.scene3d.shaders.PBRShader;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;
import net.mgsx.gltf.scene3d.shaders.PBRShaderProvider;

import java.util.Objects;

/**
 * {@link PBRShaderProvider} extension routing specialized V03–V05 renderables cleanly while sharing one unified V04
 * environment lighting, shadow, fog, and tone-mapping pipeline (TD-113):
 * <ul>
 *   <li>{@link TerrainSplatAttribute} → {@link TerrainPbrShader} (V03 6-layer PBR terrain splatting)</li>
 *   <li>{@link WaterSurfaceAttribute} → {@link WaterPbrShader} (V05 animated shoreline water)</li>
 *   <li>{@link WaterfallAttribute} → {@link WaterfallPbrShader} (V05 bounded waterfall curtain, splash &amp; mist)</li>
 *   <li>All other meshes → {@link EnvironmentPbrShader}</li>
 * </ul>
 * Compiles zero-local-light variants when a scene has no point or spotlights so integrated GPUs pay zero unused GGX
 * light-loop cost.
 */
final class TerrainShaderProvider extends PBRShaderProvider {
    private final PBRShaderConfig standardNoLocalConfig;
    private final PBRShaderConfig terrainConfig;
    private final PBRShaderConfig terrainNoLocalConfig;
    private final PBRShaderConfig waterConfig;
    private final PBRShaderConfig waterNoLocalConfig;
    private final PBRShaderConfig waterfallConfig;
    private final PBRShaderConfig waterfallNoLocalConfig;

    TerrainShaderProvider(PBRShaderConfig standardConfig, PBRShaderConfig standardNoLocalConfig,
                          PBRShaderConfig terrainConfig, PBRShaderConfig terrainNoLocalConfig,
                          PBRShaderConfig waterConfig, PBRShaderConfig waterNoLocalConfig,
                          PBRShaderConfig waterfallConfig, PBRShaderConfig waterfallNoLocalConfig) {
        super(Objects.requireNonNull(standardConfig, "standardConfig cannot be null"));
        this.standardNoLocalConfig = Objects.requireNonNull(standardNoLocalConfig, "standardNoLocalConfig cannot be null");
        this.terrainConfig = Objects.requireNonNull(terrainConfig, "terrainConfig cannot be null");
        this.terrainNoLocalConfig = Objects.requireNonNull(terrainNoLocalConfig, "terrainNoLocalConfig cannot be null");
        this.waterConfig = Objects.requireNonNull(waterConfig, "waterConfig cannot be null");
        this.waterNoLocalConfig = Objects.requireNonNull(waterNoLocalConfig, "waterNoLocalConfig cannot be null");
        this.waterfallConfig = Objects.requireNonNull(waterfallConfig, "waterfallConfig cannot be null");
        this.waterfallNoLocalConfig = Objects.requireNonNull(waterfallNoLocalConfig, "waterfallNoLocalConfig cannot be null");
    }

    /** Creates a provider sharing {@code standardConfig}'s bone count, light counts, and V04/tone-mapping patches. */
    static TerrainShaderProvider create(PBRShaderConfig standardConfig) {
        PBRShaderConfig standardNoLocal = copyWithoutLocalLights(standardConfig);

        PBRShaderConfig terrain = copyBase(standardConfig);
        terrain.vertexShader = TerrainPbrShader.patchVertexShader(standardConfig.vertexShader);
        terrain.fragmentShader = TerrainPbrShader.patchFragmentShader(standardConfig.fragmentShader);
        PBRShaderConfig terrainNoLocal = copyWithoutLocalLights(terrain);

        PBRShaderConfig water = copyBase(standardConfig);
        water.vertexShader = WaterPbrShader.patchVertexShader(standardConfig.vertexShader);
        water.fragmentShader = WaterPbrShader.patchFragmentShader(standardConfig.fragmentShader);
        PBRShaderConfig waterNoLocal = copyWithoutLocalLights(water);

        PBRShaderConfig waterfall = copyBase(standardConfig);
        waterfall.vertexShader = WaterfallPbrShader.patchVertexShader(standardConfig.vertexShader);
        waterfall.fragmentShader = WaterfallPbrShader.patchFragmentShader(standardConfig.fragmentShader);
        PBRShaderConfig waterfallNoLocal = copyWithoutLocalLights(waterfall);

        return new TerrainShaderProvider(
            standardConfig, standardNoLocal,
            terrain, terrainNoLocal,
            water, waterNoLocal,
            waterfall, waterfallNoLocal);
    }

    private static PBRShaderConfig copyBase(PBRShaderConfig source) {
        PBRShaderConfig copy = PBRShaderProvider.createDefaultConfig();
        copy.numBones = source.numBones;
        copy.numDirectionalLights = source.numDirectionalLights;
        copy.numPointLights = source.numPointLights;
        copy.numSpotLights = source.numSpotLights;
        return copy;
    }

    private static PBRShaderConfig copyWithoutLocalLights(PBRShaderConfig source) {
        PBRShaderConfig copy = PBRShaderProvider.createDefaultConfig();
        copy.numBones = source.numBones;
        copy.numDirectionalLights = source.numDirectionalLights;
        copy.numPointLights = 0;
        copy.numSpotLights = 0;
        copy.vertexShader = source.vertexShader;
        copy.fragmentShader = source.fragmentShader;
        return copy;
    }

    @Override
    protected PBRShader createShader(Renderable renderable, PBRShaderConfig config, String prefix) {
        boolean localLights = EnvironmentPbrShader.hasLocalLights(renderable);
        String effectivePrefix = localLights
            ? prefix
            : prefix.replace("#define numPointLights " + config.numPointLights, "#define numPointLights 0")
                .replace("#define numSpotLights " + config.numSpotLights, "#define numSpotLights 0");
        if (renderable != null && renderable.material != null) {
            if (renderable.material.has(TerrainSplatAttribute.Type)) {
                PBRShaderConfig chosen = localLights ? terrainConfig : terrainNoLocalConfig;
                return new TerrainPbrShader(renderable, chosen, effectivePrefix);
            }
            if (renderable.material.has(WaterSurfaceAttribute.Type)) {
                PBRShaderConfig chosen = localLights ? waterConfig : waterNoLocalConfig;
                return new WaterPbrShader(renderable, chosen, effectivePrefix);
            }
            if (renderable.material.has(WaterfallAttribute.Type)) {
                PBRShaderConfig chosen = localLights ? waterfallConfig : waterfallNoLocalConfig;
                return new WaterfallPbrShader(renderable, chosen, effectivePrefix);
            }
        }
        PBRShaderConfig chosen = localLights ? config : standardNoLocalConfig;
        return new EnvironmentPbrShader(renderable, chosen, effectivePrefix);
    }
}
