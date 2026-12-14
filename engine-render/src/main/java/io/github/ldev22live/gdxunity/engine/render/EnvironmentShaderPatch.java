package io.github.ldev22live.gdxunity.engine.render;

import java.util.Objects;

/**
 * Pure headless GLSL patcher for {@code gdx-gltf}'s {@code pbr.vs.glsl} and {@code pbr.fs.glsl} (V04, TD-113).
 *
 * <p>Shared cleanly by both {@link EnvironmentPbrShader} (ordinary meshes, models, characters, buildings, vegetation)
 * and {@link TerrainPbrShader} (V03 6-layer PBR splatted terrain), ensuring consistent:
 * <ul>
 *   <li>normal-offset shadow bias ({@code u_envShadowParams.x}) preventing grazing-angle shadow acne without peter-panning;</li>
 *   <li>quality-scaled shadow filtering ({@code u_envShadowParams.y}: hard 1-tap, 4-tap PCF, or 9-tap 3x3 PCF);</li>
 *   <li>per-renderable shadow receiving control ({@code u_envShadowParams.z});</li>
 *   <li>smooth shadow-frustum border fadeout eliminating abrupt rectangular shadow cutoff seams;</li>
 *   <li>optional height-based atmospheric valley fog ({@code u_envHeightFog}) layered over distance fog.</li>
 * </ul>
 *
 * <p>All added uniforms default to zero in OpenGL, which resolves to pre-V04 behavior (0 normal bias, 4-tap PCF,
 * shadow receiving enabled, height fog disabled), guaranteeing full backward compatibility.
 */
public final class EnvironmentShaderPatch {
    private static final String VS_SHADOW_DECL_ANCHOR = "varying vec3 v_shadowMapUv;";
    private static final String VS_SHADOW_CALC_ANCHOR = "vec4 spos = u_shadowMapProjViewTrans * pos;";

    private static final String FS_LIT_ANCHOR = "#ifdef unlitFlag";
    private static final String FS_SHADOW_CALL_ANCHOR = "float shadows = getShadow();";
    private static final String FS_FOG_MIX_ANCHOR = "out_FragColor.rgb = mix(out_FragColor.rgb, u_fogColor.rgb, fog * u_fogColor.a);";

    private static final String VS_UNIFORM_DECL =
        "varying vec3 v_shadowMapUv;\n"
        + "uniform vec4 u_envShadowParams;\n";

    private static final String VS_NORMAL_BIAS_CALC =
        "vec4 shadowPos = pos;\n"
        + "\t\t#if defined(normalFlag)\n"
        + "\t\t\tif (u_envShadowParams.x > 0.0001) {\n"
        + "\t\t\t\tvec3 sNorm = normalize(vec3(u_normalMatrix * a_normal));\n"
        + "\t\t\t\tshadowPos.xyz += sNorm * u_envShadowParams.x;\n"
        + "\t\t\t}\n"
        + "\t\t#endif\n"
        + "\t\tvec4 spos = u_shadowMapProjViewTrans * shadowPos;";

    private static final String FS_ENV_HELPERS =
        "// --- urGameForge V04 shadow & height-fog controls (TD-113) ---\n"
        + "uniform vec4 u_envShadowParams; // x=normalBiasWorld, y=softMode(0/2=pcf4,1=hard,3=pcf9), z=suppressReceive(>0.5 off), w=0\n"
        + "uniform vec4 u_envHeightFog;    // x=baseY, y=falloff, z=strength(0=off), w=0\n"
        // shadows.glsl, which declares v_shadowMapUv, getShadowness and getShadow, is only included for lit materials: an
        // unlit glTF material in a scene with a shadow map would otherwise not compile (A09-D1)
        + "#if defined(shadowMapFlag) && !defined(unlitFlag)\n"
        + "float getEnvironmentShadow() {\n"
        + "    if (u_envShadowParams.z > 0.5) return 1.0;\n"
        + "    vec2 border = min(v_shadowMapUv.xy, 1.0 - v_shadowMapUv.xy);\n"
        + "    float edgeFade = smoothstep(0.0, 0.06, min(border.x, border.y));\n"
        + "    if (edgeFade <= 0.001 || v_shadowMapUv.z >= 0.997) return 1.0;\n"
        + "    float s;\n"
        + "#ifdef numCSM\n"
        + "    s = getShadow();\n"
        + "#else\n"
        + "    if (u_envShadowParams.y > 0.5 && u_envShadowParams.y < 1.5) {\n"
        + "        s = getShadowness(vec2(0.0, 0.0));\n"
        + "    } else if (u_envShadowParams.y > 2.5) {\n"
        + "        float o = u_shadowPCFOffset * 1.35;\n"
        + "        s = (getShadowness(vec2(o, o)) + getShadowness(vec2(-o, o))\n"
        + "           + getShadowness(vec2(o, -o)) + getShadowness(vec2(-o, -o))) * 0.25;\n"
        + "    } else {\n"
        + "        s = getShadow();\n"
        + "    }\n"
        + "#endif\n"
        + "    return mix(1.0, s, edgeFade);\n"
        + "}\n"
        + "#endif\n\n"
        + "#ifdef unlitFlag";

    private static final String FS_SHADOW_CALL_REPLACE = "float shadows = getEnvironmentShadow();";

    private static final String FS_HEIGHT_FOG_INJECT =
        "    if (u_envHeightFog.z > 0.001) {\n"
        + "        float hFactor = exp(-max(v_position.y - u_envHeightFog.x, 0.0) * u_envHeightFog.y);\n"
        + "        float valleyMist = hFactor * u_envHeightFog.z * (1.0 - exp(-eyeDistance * 0.00035));\n"
        + "        fog = clamp(fog * mix(1.0, hFactor, 0.55) + valleyMist, 0.0, 1.0);\n"
        + "    }\n"
        + "\tout_FragColor.rgb = mix(out_FragColor.rgb, u_fogColor.rgb, fog * u_fogColor.a);";

    private EnvironmentShaderPatch() {}

    /** Patches {@code pbr.vs.glsl} with normal-offset shadow bias. */
    public static String patchVertexShader(String vertexSource) {
        Objects.requireNonNull(vertexSource, "vertexSource cannot be null");
        String out = replaceOnce(vertexSource, VS_SHADOW_DECL_ANCHOR, VS_UNIFORM_DECL, "vertex shadowMapUv declaration");
        return replaceOnce(out, VS_SHADOW_CALC_ANCHOR, VS_NORMAL_BIAS_CALC, "vertex shadow position transform");
    }

    /** Patches {@code pbr.fs.glsl} with soft/hard shadow filtering, shadow border fade, receiveShadows control, and height fog. */
    public static String patchFragmentShader(String fragmentSource) {
        Objects.requireNonNull(fragmentSource, "fragmentSource cannot be null");
        String out = replaceOnce(fragmentSource, FS_LIT_ANCHOR, FS_ENV_HELPERS, "fragment unlitFlag gate");
        out = replaceOnce(out, FS_SHADOW_CALL_ANCHOR, FS_SHADOW_CALL_REPLACE, "fragment shadow evaluation");
        return replaceOnce(out, FS_FOG_MIX_ANCHOR, FS_HEIGHT_FOG_INJECT, "fragment fog blend");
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
