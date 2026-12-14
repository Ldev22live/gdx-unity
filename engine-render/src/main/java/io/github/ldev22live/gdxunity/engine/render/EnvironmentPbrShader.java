package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.Attributes;
import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.attributes.PointLightsAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.SpotLightsAttribute;
import com.badlogic.gdx.graphics.g3d.shaders.BaseShader;
import net.mgsx.gltf.scene3d.shaders.PBRShader;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;

/**
 * {@link PBRShader} subclass binding the V04 {@link EnvironmentRenderAttribute} shadow and height-fog uniforms
 * ({@code u_envShadowParams} and {@code u_envHeightFog}) for both ordinary 3D meshes and {@link TerrainPbrShader} (TD-113).
 */
class EnvironmentPbrShader extends PBRShader {
    private final int uEnvShadowParams;
    private final int uEnvHeightFog;
    private final boolean compiledLocalLights;

    EnvironmentPbrShader(Renderable renderable, PBRShaderConfig config, String prefix) {
        super(renderable, config, prefix);
        this.compiledLocalLights = config.numPointLights > 0 || config.numSpotLights > 0;
        this.uEnvShadowParams = register(new Uniform("u_envShadowParams"), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                EnvironmentRenderAttribute envAttr = combinedAttributes != null
                    ? (EnvironmentRenderAttribute) combinedAttributes.get(EnvironmentRenderAttribute.Type) : null;
                boolean suppressReceive = combinedAttributes != null
                    && combinedAttributes.has(EnvironmentRenderAttribute.NoShadowReceiveAttribute.Type);
                float normalBias = envAttr != null ? envAttr.shadowNormalBiasWorld : 0f;
                float softMode = envAttr != null ? envAttr.shadowSoftMode : EnvironmentRenderAttribute.SHADOW_MODE_PCF4;
                shader.set(inputID, normalBias, softMode, suppressReceive ? 1f : 0f, 0f);
            }
        });
        this.uEnvHeightFog = register(new Uniform("u_envHeightFog"), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                EnvironmentRenderAttribute envAttr = combinedAttributes != null
                    ? (EnvironmentRenderAttribute) combinedAttributes.get(EnvironmentRenderAttribute.Type) : null;
                if (envAttr != null && envAttr.heightFogStrength > 0f) {
                    shader.set(inputID, envAttr.heightFogBase, envAttr.heightFogFalloff, envAttr.heightFogStrength, 0f);
                } else {
                    shader.set(inputID, 0f, 0.002f, 0f, 0f);
                }
            }
        });
    }

    protected boolean acceptsTerrainSplat() {
        return false;
    }

    protected boolean acceptsWaterSurface() {
        return false;
    }

    protected boolean acceptsWaterfall() {
        return false;
    }

    static boolean hasLocalLights(Renderable renderable) {
        return renderable != null && renderable.environment != null
            && (renderable.environment.has(PointLightsAttribute.Type)
                || renderable.environment.has(SpotLightsAttribute.Type));
    }

    @Override
    public boolean canRender(Renderable renderable) {
        if (renderable != null && renderable.material != null) {
            if (!acceptsTerrainSplat() && renderable.material.has(TerrainSplatAttribute.Type)) {
                return false;
            }
            if (!acceptsWaterSurface() && renderable.material.has(WaterSurfaceAttribute.Type)) {
                return false;
            }
            if (!acceptsWaterfall() && renderable.material.has(WaterfallAttribute.Type)) {
                return false;
            }
        }
        if (compiledLocalLights != hasLocalLights(renderable)) {
            return false;
        }
        return super.canRender(renderable);
    }
}
