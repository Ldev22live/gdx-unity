package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.Attributes;
import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.shaders.BaseShader;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;

import java.util.Objects;

/**
 * Dedicated V05 water shader extending {@link EnvironmentPbrShader} (TD-113).
 *
 * <p>Inherits the entire V04 PBR environment pipeline — directional sunlight, point/spot lights (including
 * zero-local-light variants), {@code SkyLightComponent} IBL specular reflections, distance &amp; height valley fog,
 * exposure, and ACES/Reinhard tone mapping — while adding:
 * <ul>
 *   <li>GPU-driven crossing directional wave displacement damped gently near shorelines (zero per-frame CPU mesh uploads);</li>
 *   <li>world-space flowing procedural normal ripples (zero seams across adjacent water surfaces);</li>
 *   <li>terrain-aware exponential shallow-to-deep colour &amp; smooth shoreline opacity transitions;</li>
 *   <li>animated shoreline surf &amp; crest foam;</li>
 *   <li>Schlick Fresnel sky/IBL reflection + approximate shallow refraction caustic shimmer on HIGH;</li>
 *   <li>hardware-aware LOW / MEDIUM / HIGH shader paths.</li>
 * </ul>
 */
public final class WaterPbrShader extends EnvironmentPbrShader {
    private static final String VS_POS_ANCHOR = "varying vec3 v_position;";
    private static final String VS_POS_CALC_ANCHOR = "vec4 pos = u_worldTrans * vec4(morph_pos, 1.0);";
    private static final String VS_NORMAL_ANCHOR = "v_normal = normalize(vec3(u_normalMatrix * normal.xyz));";

    private static final String FS_LIT_ANCHOR = "#ifdef unlitFlag";
    private static final String FS_BASE_COLOR_ANCHOR = "float alphaRoughness = perceptualRoughness * perceptualRoughness;\n\n    vec4 baseColor = getBaseColor();";
    private static final String FS_BASE_COLOR_ANCHOR_CRLF = "float alphaRoughness = perceptualRoughness * perceptualRoughness;\r\n\r\n    vec4 baseColor = getBaseColor();";
    private static final String FS_NORMAL_ANCHOR = "vec3 n = getNormal();";
    private static final String FS_SPEC_INJECT_ANCHOR = "// Apply ambient occlusion only to ambient light";

    private static final String VS_WATER_DECLS = "\n"
        + "attribute vec2 a_waterData;\n"
        + "varying vec2 v_waterData;\n"
        + "varying float v_waterWaveCrest;\n"
        + "uniform vec4 u_waterWave; // x=amplitude, y=waveLength, z=waveSpeed, w=time\n"
        + "uniform vec4 u_waterFlow; // xy=flowDir, z=flowSpeed, w=qualityTier\n";

    private static final String VS_WATER_DISPLACE =
        "vec4 pos = u_worldTrans * vec4(morph_pos, 1.0);\n"
        + "\tv_waterData = a_waterData;\n"
        + "\tv_waterWaveCrest = 0.0;\n"
        + "\tvec3 waterWaveNormal = vec3(0.0, 1.0, 0.0);\n"
        + "\tif (u_waterWave.x > 0.001 && u_waterWave.y > 0.001) {\n"
        + "\t\tfloat shoreDamp = smoothstep(0.0, 55.0, max(a_waterData.x, 0.0));\n"
        + "\t\tfloat amp = u_waterWave.x * shoreDamp;\n"
        + "\t\tvec2 fdir = normalize(u_waterFlow.xy + vec2(0.0001, 0.0));\n"
        + "\t\tvec2 ddir = normalize(vec2(fdir.x * 0.7071 - fdir.y * 0.7071, fdir.x * 0.7071 + fdir.y * 0.7071));\n"
        + "\t\tfloat k1 = 6.2831853 / u_waterWave.y;\n"
        + "\t\tfloat k2 = k1 / 1.37;\n"
        + "\t\tfloat travel = u_waterWave.z * u_waterWave.w;\n"
        + "\t\tfloat ph1 = k1 * (dot(pos.xz, fdir) - travel);\n"
        + "\t\tfloat ph2 = k2 * (dot(pos.xz, ddir) - travel * 1.25);\n"
        + "\t\tfloat h1 = sin(ph1) * 0.62;\n"
        + "\t\tfloat h2 = sin(ph2) * 0.38;\n"
        + "\t\tpos.y += amp * (h1 + h2);\n"
        + "\t\tv_waterWaveCrest = clamp((h1 + h2) * 0.5 + 0.5, 0.0, 1.0) * shoreDamp;\n"
        + "\t\tfloat d1 = cos(ph1) * k1 * 0.62 * amp;\n"
        + "\t\tfloat d2 = cos(ph2) * k2 * 0.38 * amp;\n"
        + "\t\tvec2 slope = fdir * d1 + ddir * d2;\n"
        + "\t\twaterWaveNormal = normalize(vec3(-slope.x, 1.0, -slope.y));\n"
        + "\t}\n";

    private static final String VS_WATER_NORMAL =
        "v_normal = normalize(mix(normalize(vec3(u_normalMatrix * normal.xyz)), waterWaveNormal, 0.92));";

    private static final String FS_WATER_FUNCTIONS = "\n"
        + "// --- urGameForge V05 unified PBR water & shoreline shader (TD-113) ---\n"
        + "varying vec2 v_waterData;\n"
        + "varying float v_waterWaveCrest;\n"
        + "uniform sampler2D u_waterNormalFoam;\n"
        + "uniform vec4 u_waterShallow;   // rgb=linear shallow, a=depthTransition\n"
        + "uniform vec4 u_waterDeep;      // rgb=linear deep, a=baseOpacity\n"
        + "uniform vec4 u_waterReflect;   // rgb=linear sky reflection tint, a=reflectionStrength\n"
        + "uniform vec4 u_waterFlow;      // xy=flowDir, z=flowSpeed, w=qualityTier(0=LOW,1=MED,2=HIGH)\n"
        + "uniform vec4 u_waterParams;    // x=normalStrength, y=foamIntensity, z=roughness, w=time\n"
        + "\n"
        + "void evaluateWaterSurface(out vec4 outBaseColor, out vec3 outWorldNormal, out float outRoughness,\n"
        + "                          out vec3 outFresnelTint, out float outFoamAmount) {\n"
        + "    float depth = v_waterData.x;\n"
        + "    float depthTransition = max(u_waterShallow.a, 1.0);\n"
        + "    float baseOpacity = clamp(u_waterDeep.a, 0.0, 1.0);\n"
        + "    float normalStrength = u_waterParams.x;\n"
        + "    float foamIntensity = u_waterParams.y;\n"
        + "    float baseRoughness = u_waterParams.z;\n"
        + "    float t = u_waterParams.w;\n"
        + "    float qTier = u_waterFlow.w;\n"
        + "    vec2 fdir = normalize(u_waterFlow.xy + vec2(0.0001, 0.0));\n"
        + "    vec2 perp = vec2(-fdir.y, fdir.x);\n"
        + "    float flowShift = u_waterFlow.z * t * 0.0022;\n"
        + "    float drift = t * 0.028;\n"
        + "\n"
        + "    // World-space UVs keep adjacent water surfaces seamless with zero edge discontinuities\n"
        + "    vec2 worldUv = v_position.xz * 0.0022;\n"
        + "    vec2 uv1 = worldUv - fdir * flowShift + perp * (drift * 0.35);\n"
        + "    vec4 samp1 = texture2D(u_waterNormalFoam, uv1);\n"
        + "    vec2 nxy = (samp1.rg * 2.0 - 1.0);\n"
        + "    float foamNoise = samp1.b;\n"
        + "    float causticNoise = samp1.a;\n"
        + "\n"
        + "    if (qTier > 0.5) {\n"
        + "        // MEDIUM & HIGH: counter-scrolling second octave aligned with directional flow\n"
        + "        vec2 uv2 = worldUv * 1.85 - fdir * (flowShift * 1.45) - perp * (drift * 0.65) + vec2(0.37, 0.61);\n"
        + "        vec4 samp2 = texture2D(u_waterNormalFoam, uv2);\n"
        + "        nxy = nxy * 0.58 + (samp2.rg * 2.0 - 1.0) * 0.42;\n"
        + "        foamNoise = foamNoise * 0.55 + samp2.b * 0.45;\n"
        + "        causticNoise = causticNoise * 0.5 + samp2.a * 0.5;\n"
        + "    }\n"
        + "    if (qTier > 1.5) {\n"
        + "        // HIGH: fine micro-ripple detail octave for crisp close-up glints\n"
        + "        vec2 uv3 = worldUv * 4.1 - fdir * (flowShift * 2.1) + vec2(0.19, 0.83);\n"
        + "        vec4 samp3 = texture2D(u_waterNormalFoam, uv3);\n"
        + "        nxy = nxy * 0.78 + (samp3.rg * 2.0 - 1.0) * 0.22;\n"
        + "        causticNoise = clamp(causticNoise * 0.65 + samp3.a * 0.55, 0.0, 1.0);\n"
        + "    }\n"
        + "\n"
        + "    vec3 geomN = normalize(v_normal);\n"
        + "    outWorldNormal = normalize(vec3(geomN.x + nxy.x * normalStrength * 0.55,\n"
        + "                                    max(geomN.y, 0.25),\n"
        + "                                    geomN.z + nxy.y * normalStrength * 0.55));\n"
        + "\n"
        + "    // Terrain-aware shallow-to-deep colour and opacity transition\n"
        + "    float dFactor = depth <= 0.0 ? 0.0 : clamp(1.0 - exp(-depth / depthTransition), 0.0, 1.0);\n"
        + "    vec3 waterCol = mix(u_waterShallow.rgb, u_waterDeep.rgb, dFactor);\n"
        + "\n"
        + "    // HIGH quality approximate shallow refraction caustic shimmer\n"
        + "    if (qTier > 1.5) {\n"
        + "        float shallowMask = (1.0 - dFactor) * smoothstep(0.0, 20.0, depth);\n"
        + "        float caustic = smoothstep(0.55, 0.92, causticNoise) * shallowMask * 0.22;\n"
        + "        waterCol += u_waterShallow.rgb * caustic;\n"
        + "    }\n"
        + "\n"
        + "    // Animated shoreline surf foam + subtle wind/crest foam (simplified minimal foam on LOW)\n"
        + "    float bandW = clamp(depthTransition * 0.28, 22.0, 95.0);\n"
        + "    float shoreRise = smoothstep(-5.0, 5.0, depth);\n"
        + "    float shoreEdge = shoreRise * (1.0 - smoothstep(2.0, min(26.0, bandW * 0.42), depth));\n"
        + "    if (qTier < 0.5) {\n"
        + "        outFoamAmount = clamp(shoreEdge * (0.45 + 0.30 * foamNoise) * foamIntensity * 0.45, 0.0, 0.65);\n"
        + "    } else {\n"
        + "        float waveLap = sin(depth * 0.16 - t * 2.6 + foamNoise * 3.5) * 0.5 + 0.5;\n"
        + "        float shoreFall = 1.0 - smoothstep(4.0, bandW, depth);\n"
        + "        float shoreBand = shoreRise * shoreFall;\n"
        + "        float foamMask = shoreEdge * (0.65 + 0.35 * foamNoise) + shoreBand * smoothstep(0.32, 0.76, foamNoise * 0.65 + waveLap * 0.45);\n"
        + "        float crestFoam = smoothstep(0.76, 0.96, v_waterWaveCrest) * foamNoise * 0.35;\n"
        + "        outFoamAmount = clamp((foamMask + crestFoam) * foamIntensity, 0.0, 1.0);\n"
        + "    }\n"
        + "\n"
        + "    // Schlick Fresnel environment reflection tint (approximate sky/IBL reflection)\n"
        + "    vec3 viewDir = normalize(u_cameraPosition.xyz - v_position);\n"
        + "    float ndotv = clamp(dot(outWorldNormal, viewDir), 0.0, 1.0);\n"
        + "    float om = 1.0 - ndotv;\n"
        + "    float om2 = om * om;\n"
        + "    float fresnel = clamp((0.02 + 0.98 * (om2 * om2 * om)) * u_waterReflect.a, 0.0, 0.82);\n"
        + "    outFresnelTint = u_waterReflect.rgb * (fresnel * 0.72) * (1.0 - outFoamAmount * 0.85);\n"
        + "\n"
        + "    // Rich deep-water colour absorption + crisp animated foam under scene lighting\n"
        + "    vec3 foamLinear = vec3(0.84, 0.89, 0.94);\n"
        + "    vec3 finalRgb = mix(waterCol, foamLinear, outFoamAmount * 0.86);\n"
        + "    float edgeFeather = smoothstep(-4.0, min(22.0, max(10.0, depthTransition * 0.12)), depth);\n"
        + "    float depthAlpha = mix(min(baseOpacity * 0.48, 0.42), min(baseOpacity * 1.12, 0.97), dFactor);\n"
        + "    float finalAlpha = clamp(edgeFeather * max(depthAlpha, outFoamAmount * 0.92 + fresnel * 0.35), 0.0, 0.98);\n"
        + "    outBaseColor = vec4(finalRgb, finalAlpha);\n"
        + "    outRoughness = mix(clamp(baseRoughness, 0.04, 0.95), 0.74, outFoamAmount);\n"
        + "}\n";

    private static final String FS_EVALUATE_CALL =
        "    vec4 waterBaseColor;\n"
        + "    vec3 waterWorldNormal;\n"
        + "    float waterRoughness;\n"
        + "    vec3 waterFresnelTint;\n"
        + "    float waterFoamAmount;\n"
        + "    evaluateWaterSurface(waterBaseColor, waterWorldNormal, waterRoughness, waterFresnelTint, waterFoamAmount);\n"
        + "    perceptualRoughness = clamp(waterRoughness, c_MinRoughness, 1.0);\n"
        + "    float alphaRoughness = perceptualRoughness * perceptualRoughness;\n"
        + "    vec4 baseColor = waterBaseColor;";

    private static final String FS_NORMAL_REPLACE = "vec3 n = waterWorldNormal;";

    private static final String FS_SPEC_INJECT =
        "// Apply ambient occlusion only to ambient light\n"
        + "    f_specular += waterFresnelTint;";

    private final int uWaterNormalFoam;
    private final int uWaterShallow;
    private final int uWaterDeep;
    private final int uWaterReflect;
    private final int uWaterWave;
    private final int uWaterFlow;
    private final int uWaterParams;

    WaterPbrShader(Renderable renderable, PBRShaderConfig config, String prefix) {
        super(renderable, config, prefix);
        this.uWaterNormalFoam = register(new Uniform("u_waterNormalFoam", WaterSurfaceAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterSurfaceAttribute attr = (WaterSurfaceAttribute) combinedAttributes.get(WaterSurfaceAttribute.Type);
                if (attr != null && attr.normalFoamTexture != null) {
                    shader.set(inputID, shader.context.textureBinder.bind(attr.normalFoamTexture));
                }
            }
        });
        this.uWaterShallow = register(new Uniform("u_waterShallow", WaterSurfaceAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterSurfaceAttribute attr = (WaterSurfaceAttribute) combinedAttributes.get(WaterSurfaceAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.shallowColorLinear.r, attr.shallowColorLinear.g,
                        attr.shallowColorLinear.b, attr.depthTransitionDistance);
                }
            }
        });
        this.uWaterDeep = register(new Uniform("u_waterDeep", WaterSurfaceAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterSurfaceAttribute attr = (WaterSurfaceAttribute) combinedAttributes.get(WaterSurfaceAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.deepColorLinear.r, attr.deepColorLinear.g,
                        attr.deepColorLinear.b, attr.opacity);
                }
            }
        });
        this.uWaterReflect = register(new Uniform("u_waterReflect", WaterSurfaceAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterSurfaceAttribute attr = (WaterSurfaceAttribute) combinedAttributes.get(WaterSurfaceAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.reflectColorLinear.r, attr.reflectColorLinear.g,
                        attr.reflectColorLinear.b, attr.reflectionStrength);
                }
            }
        });
        this.uWaterWave = register(new Uniform("u_waterWave", WaterSurfaceAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterSurfaceAttribute attr = (WaterSurfaceAttribute) combinedAttributes.get(WaterSurfaceAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.waveHeight, attr.waveLength, attr.waveSpeed, attr.timeSeconds);
                }
            }
        });
        this.uWaterFlow = register(new Uniform("u_waterFlow", WaterSurfaceAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterSurfaceAttribute attr = (WaterSurfaceAttribute) combinedAttributes.get(WaterSurfaceAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.flowDirX, attr.flowDirZ, attr.flowSpeed, (float) attr.qualityTier);
                }
            }
        });
        this.uWaterParams = register(new Uniform("u_waterParams", WaterSurfaceAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                WaterSurfaceAttribute attr = (WaterSurfaceAttribute) combinedAttributes.get(WaterSurfaceAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, attr.normalStrength, attr.foamIntensity, attr.roughness, attr.timeSeconds);
                }
            }
        });
    }

    @Override
    protected boolean acceptsWaterSurface() {
        return true;
    }

    @Override
    public boolean canRender(Renderable renderable) {
        return renderable != null
            && renderable.material != null
            && renderable.material.has(WaterSurfaceAttribute.Type)
            && super.canRender(renderable);
    }

    /** Patches a V04-patched {@code pbr.vs.glsl} with GPU wave displacement and terrain-depth varying. */
    public static String patchVertexShader(String vertexSource) {
        Objects.requireNonNull(vertexSource, "vertexSource cannot be null");
        String out = replaceOnce(vertexSource, VS_POS_ANCHOR, VS_POS_ANCHOR + VS_WATER_DECLS, "water vertex v_position");
        out = replaceOnce(out, VS_POS_CALC_ANCHOR, VS_WATER_DISPLACE, "water vertex world position");
        return replaceOnce(out, VS_NORMAL_ANCHOR, VS_WATER_NORMAL, "water vertex normal");
    }

    /** Patches a V04-patched {@code pbr.fs.glsl} with flowing ripple normals, shoreline transitions, foam, and Fresnel. */
    public static String patchFragmentShader(String fragmentSource) {
        Objects.requireNonNull(fragmentSource, "fragmentSource cannot be null");
        String out = replaceOnce(fragmentSource, FS_LIT_ANCHOR, FS_WATER_FUNCTIONS + "\n" + FS_LIT_ANCHOR, "water fragment unlitFlag");
        if (out.contains(FS_BASE_COLOR_ANCHOR)) {
            out = replaceOnce(out, FS_BASE_COLOR_ANCHOR, FS_EVALUATE_CALL, "water fragment baseColor");
        } else {
            out = replaceOnce(out, FS_BASE_COLOR_ANCHOR_CRLF, FS_EVALUATE_CALL, "water fragment baseColor (CRLF)");
        }
        out = replaceOnce(out, FS_NORMAL_ANCHOR, FS_NORMAL_REPLACE, "water fragment normal");
        return replaceOnce(out, FS_SPEC_INJECT_ANCHOR, FS_SPEC_INJECT, "water fragment fresnel specular");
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
