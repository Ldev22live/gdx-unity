package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.Attributes;
import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.shaders.BaseShader;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;

import java.util.Objects;

/**
 * Dedicated V05 waterfall shader extending {@link EnvironmentPbrShader} (V05-006, V05-007, TD-113).
 *
 * <p>Because it extends {@link EnvironmentPbrShader}, waterfalls automatically respond to V04 directional sunlight,
 * Clear Day / Golden Hour / Overcast / Night, ambient/IBL sky light, distance &amp; height fog, exposure, and tone
 * mapping without a separate lighting pipeline. Handles three modes in one compact shader:
 * <ol>
 *   <li>{@code mode 0}: animated falling-water curtain with lip crest foam, vertical flow streaks, and aerated plunge base;</li>
 *   <li>{@code mode 1}: churning radial base splash foam ring;</li>
 *   <li>{@code mode 2}: soft radial mist &amp; spray billboard puffs.</li>
 * </ol>
 */
public final class WaterfallPbrShader extends EnvironmentPbrShader {
    private static final String VS_POS_ANCHOR = "varying vec3 v_position;";
    private static final String VS_MAIN_ANCHOR = "void main() {";

    private static final String FS_LIT_ANCHOR = "#ifdef unlitFlag";
    private static final String FS_BASE_COLOR_ANCHOR = "float alphaRoughness = perceptualRoughness * perceptualRoughness;\n\n    vec4 baseColor = getBaseColor();";
    private static final String FS_BASE_COLOR_ANCHOR_CRLF = "float alphaRoughness = perceptualRoughness * perceptualRoughness;\r\n\r\n    vec4 baseColor = getBaseColor();";

    private static final String VS_WF_DECLS = "\n"
        + "attribute vec3 a_wfUv;\n"
        + "varying vec2 v_wfUv;\n"
        + "varying float v_wfAlpha;\n";

    private static final String VS_WF_ASSIGN = "\n"
        + "\tv_wfUv = a_wfUv.xy;\n"
        + "\tv_wfAlpha = a_wfUv.z;\n";

    private static final String FS_WF_FUNCTIONS = "\n"
        + "// --- urGameForge V05 bounded waterfall curtain, splash & mist shader (TD-113) ---\n"
        + "varying vec2 v_wfUv;\n"
        + "varying float v_wfAlpha;\n"
        + "uniform sampler2D u_wfNoise;\n"
        + "uniform vec4 u_wfColor;  // rgb=linear tint, a=opacity\n"
        + "uniform vec4 u_wfParams; // x=flowSpeed, y=foamIntensity, z=splashIntensity, w=time\n"
        + "uniform vec4 u_wfMode;   // x=mode(0=curtain,1=baseSplash,2=mist), y=qualityTier, z=mistIntensity, w=0\n"
        + "\n"
        + "void evaluateWaterfall(out vec4 outBaseColor, out float outRoughness) {\n"
        + "    float speed = u_wfParams.x * 0.0045;\n"
        + "    float foamInt = u_wfParams.y;\n"
        + "    float splashInt = u_wfParams.z;\n"
        + "    float t = u_wfParams.w;\n"
        + "    float mode = u_wfMode.x;\n"
        + "    float qTier = u_wfMode.y;\n"
        + "    vec3 foamCol = vec3(0.90, 0.94, 0.98);\n"
        + "\n"
        + "    if (mode > 1.5) {\n"
        + "        // Mode 2: Soft radial mist/splash puff billboard\n"
        + "        vec2 centered = v_wfUv * 2.0 - 1.0;\n"
        + "        float r2 = dot(centered, centered);\n"
        + "        float softDisc = clamp(1.0 - r2, 0.0, 1.0);\n"
        + "        softDisc = softDisc * softDisc;\n"
        + "        float wisp = texture2D(u_wfNoise, v_wfUv * 1.4 + vec2(t * 0.08, -t * 0.14)).b;\n"
        + "        float a = softDisc * (0.55 + 0.45 * wisp) * v_wfAlpha;\n"
        + "        outBaseColor = vec4(mix(u_wfColor.rgb, foamCol, 0.72), clamp(a, 0.0, 0.88));\n"
        + "        outRoughness = 0.88;\n"
        + "        return;\n"
        + "    }\n"
        + "\n"
        + "    if (mode > 0.5) {\n"
        + "        // Mode 1: Churning radial base plunge-pool splash ring (v_wfUv.y = radial 0 center..1 edge)\n"
        + "        float radial = v_wfUv.y;\n"
        + "        vec2 ringUv = vec2(v_wfUv.x * 3.0, radial * 1.8 - t * max(0.35, speed * 0.9));\n"
        + "        float n1 = texture2D(u_wfNoise, ringUv).b;\n"
        + "        float n2 = qTier > 0.5 ? texture2D(u_wfNoise, ringUv * 1.7 + vec2(0.41, -t * 0.55)).a : n1;\n"
        + "        float froth = clamp((n1 * 0.6 + n2 * 0.4) * (1.0 - smoothstep(0.45, 1.0, radial)), 0.0, 1.0);\n"
        + "        float ringAlpha = (1.0 - smoothstep(0.30, 1.0, radial)) * (0.45 + 0.55 * froth) * clamp(splashInt, 0.0, 1.5);\n"
        + "        outBaseColor = vec4(mix(u_wfColor.rgb, foamCol, clamp(0.65 + froth * 0.35, 0.0, 1.0)), clamp(ringAlpha, 0.0, 0.92));\n"
        + "        outRoughness = 0.78;\n"
        + "        return;\n"
        + "    }\n"
        + "\n"
        + "    // Mode 0: Falling waterfall curtain (v_wfUv.x across width, v_wfUv.y = 0 top lip -> 1 plunge base)\n"
        + "    vec2 uvA = vec2(v_wfUv.x * 2.2, v_wfUv.y * 1.8 - t * speed);\n"
        + "    vec4 sA = texture2D(u_wfNoise, uvA);\n"
        + "    float streak = sA.a;\n"
        + "    float foam = sA.b;\n"
        + "    if (qTier > 0.5) {\n"
        + "        vec2 uvB = vec2(v_wfUv.x * 3.8 + 0.31, v_wfUv.y * 2.9 - t * speed * 1.48);\n"
        + "        vec4 sB = texture2D(u_wfNoise, uvB);\n"
        + "        streak = streak * 0.55 + sB.a * 0.45;\n"
        + "        foam = foam * 0.50 + sB.b * 0.50;\n"
        + "    }\n"
        + "    float sideFade = smoothstep(0.0, 0.14, v_wfUv.x) * (1.0 - smoothstep(0.86, 1.0, v_wfUv.x));\n"
        + "    float topFade = smoothstep(0.0, 0.05, v_wfUv.y);\n"
        + "    float bottomFade = 1.0 - smoothstep(0.92, 1.0, v_wfUv.y);\n"
        + "    float lipFoam = (1.0 - smoothstep(0.02, 0.22, v_wfUv.y)) * 0.78;\n"
        + "    float baseFoam = smoothstep(0.66, 0.98, v_wfUv.y) * 0.95;\n"
        + "    float streakFoam = smoothstep(0.42, 0.84, streak * 0.65 + foam * 0.35) * 0.72;\n"
        + "    float totalFoam = clamp((lipFoam + baseFoam + streakFoam) * foamInt, 0.0, 1.0);\n"
        + "    vec3 rgb = mix(u_wfColor.rgb, foamCol, totalFoam * 0.90);\n"
        + "    float alpha = clamp(sideFade * topFade * bottomFade * mix(u_wfColor.a * 0.75, 0.96, totalFoam), 0.0, 0.96);\n"
        + "    outBaseColor = vec4(rgb, alpha);\n"
        + "    outRoughness = mix(0.18, 0.75, totalFoam);\n"
        + "}\n";

    private static final String FS_EVALUATE_CALL =
        "    vec4 wfBaseColor;\n"
        + "    float wfRoughness;\n"
        + "    evaluateWaterfall(wfBaseColor, wfRoughness);\n"
        + "    perceptualRoughness = clamp(wfRoughness, c_MinRoughness, 1.0);\n"
        + "    float alphaRoughness = perceptualRoughness * perceptualRoughness;\n"
        + "    vec4 baseColor = wfBaseColor;";

    private final int uWfNoise;
    private final int uWfColor;
    private final int uWfParams;
    private final int uWfMode;

    WaterfallPbrShader(Renderable renderable, PBRShaderConfig config, String prefix) {
        super(renderable, config, prefix);
        this.uWfNoise = register(new Uniform("u_wfNoise", WaterfallAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterfallAttribute attr = (WaterfallAttribute) combinedAttributes.get(WaterfallAttribute.Type);
                if (attr != null && attr.noiseTexture != null) {
                    shader.set(inputID, shader.context.textureBinder.bind(attr.noiseTexture));
                }
            }
        });
        this.uWfColor = register(new Uniform("u_wfColor", WaterfallAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterfallAttribute attr = (WaterfallAttribute) combinedAttributes.get(WaterfallAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.colorLinear.r, attr.colorLinear.g, attr.colorLinear.b, attr.opacity);
                }
            }
        });
        this.uWfParams = register(new Uniform("u_wfParams", WaterfallAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterfallAttribute attr = (WaterfallAttribute) combinedAttributes.get(WaterfallAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.flowSpeed, attr.foamIntensity, attr.splashIntensity, attr.timeSeconds);
                }
            }
        });
        this.uWfMode = register(new Uniform("u_wfMode", WaterfallAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterfallAttribute attr = (WaterfallAttribute) combinedAttributes.get(WaterfallAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.surfaceMode, (float) attr.qualityTier, attr.mistIntensity, 0f);
                }
            }
        });
    }

    @Override
    protected boolean acceptsWaterfall() {
        return true;
    }

    @Override
    public boolean canRender(Renderable renderable) {
        return renderable != null
            && renderable.material != null
            && renderable.material.has(WaterfallAttribute.Type)
            && super.canRender(renderable);
    }

    /** Patches a V04-patched {@code pbr.vs.glsl} with waterfall UV/alpha varyings. */
    public static String patchVertexShader(String vertexSource) {
        Objects.requireNonNull(vertexSource, "vertexSource cannot be null");
        String out = replaceOnce(vertexSource, VS_POS_ANCHOR, VS_POS_ANCHOR + VS_WF_DECLS, "waterfall vertex v_position");
        return replaceOnce(out, VS_MAIN_ANCHOR, VS_MAIN_ANCHOR + VS_WF_ASSIGN, "waterfall vertex main");
    }

    /** Patches a V04-patched {@code pbr.fs.glsl} with falling-water streaks, base splash foam, and mist shading. */
    public static String patchFragmentShader(String fragmentSource) {
        Objects.requireNonNull(fragmentSource, "fragmentSource cannot be null");
        String out = replaceOnce(fragmentSource, FS_LIT_ANCHOR, FS_WF_FUNCTIONS + "\n" + FS_LIT_ANCHOR, "waterfall fragment unlitFlag");
        if (out.contains(FS_BASE_COLOR_ANCHOR)) {
            return replaceOnce(out, FS_BASE_COLOR_ANCHOR, FS_EVALUATE_CALL, "waterfall fragment baseColor");
        }
        return replaceOnce(out, FS_BASE_COLOR_ANCHOR_CRLF, FS_EVALUATE_CALL, "waterfall fragment baseColor (CRLF)");
    }

    private static String replaceOnce(String source, String target, String replacement, String label) {
        int first = source.indexOf(target);
        if (first < 0) {
            throw new IllegalStateException("Expected " + label + " anchor not found in gdx-gltf PBR shader: " + target);
        }
        if (source.indexOf(target, first + target.length()) >= 0) {
            throw new IllegalStateException("Ambiguous " + label + " anchor in gdx-gltf PBR shader: " + target);
        }
        return source.substring(0, first) + replacement + source.substring(first + target.length());
    }
}
