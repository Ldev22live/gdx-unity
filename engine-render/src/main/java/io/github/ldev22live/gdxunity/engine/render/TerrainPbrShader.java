package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.Attributes;
import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.shaders.BaseShader;
import net.mgsx.gltf.scene3d.shaders.PBRShader;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;

import java.util.Objects;

/**
 * Dedicated V03 PBR terrain splat shader extending {@code gdx-gltf}'s {@link PBRShader} (TD-113).
 *
 * <p>Patches {@code pbr.vs.glsl} and {@code pbr.fs.glsl} cleanly so terrain chunks receive the exact same
 * {@code DirectionalShadowLight}, {@code SkyLightComponent} IBL, point lights, {@link ToneMappingShader}
 * (ACES/Reinhard), distance fog, and gamma pipeline as every other 3D object while replacing flat vertex colour
 * with world-space tiled 6-layer PBR material splatting, triplanar cliff projection, tangent-space normal mapping,
 * and packed AO/roughness. Unrelated meshes never use this shader.
 */
final class TerrainPbrShader extends EnvironmentPbrShader {
    private static final String VS_POS_ANCHOR = "varying vec3 v_position;";
    private static final String VS_MAIN_ANCHOR = "void main() {";
    private static final String FS_LIT_ANCHOR = "#ifdef unlitFlag";
    private static final String FS_BASE_COLOR_ANCHOR = "float alphaRoughness = perceptualRoughness * perceptualRoughness;\n\n    vec4 baseColor = getBaseColor();";
    private static final String FS_BASE_COLOR_ANCHOR_CRLF = "float alphaRoughness = perceptualRoughness * perceptualRoughness;\r\n\r\n    vec4 baseColor = getBaseColor();";
    private static final String FS_NORMAL_ANCHOR = "vec3 n = getNormal();";
    private static final String FS_OCCLUSION_ANCHOR = "// Apply ambient occlusion only to ambient light";

    private static final String VS_DECLS = "\n"
        + "attribute vec4 a_splat0;\n"
        + "attribute vec2 a_splat1;\n"
        + "varying vec4 v_splat0;\n"
        + "varying vec2 v_splat1;\n";

    private static final String VS_ASSIGN = "\n"
        + "\tv_splat0 = a_splat0;\n"
        + "\tv_splat1 = a_splat1;\n";

    private static final String FS_TERRAIN_FUNCTIONS = "\n"
        + "// --- urGameForge V03 world-space 6-layer PBR terrain splatting (TD-113) ---\n"
        + "varying vec4 v_splat0;\n"
        + "varying vec2 v_splat1;\n"
        + "uniform sampler2D u_terrainAlbedoAtlas;\n"
        + "uniform sampler2D u_terrainNormalAtlas;\n"
        + "uniform sampler2D u_terrainArmAtlas;\n"
        + "uniform vec4 u_terrainParams; // x=1/tileSize, y=triplanarSharpness, z=normalStrength, w=qualityTier(1=MED,2=HIGH)\n"
        + "\n"
        + "const float TERRAIN_CELL_U = 0.25;\n"
        + "const float TERRAIN_CELL_V = 0.5;\n"
        + "const float TERRAIN_PAD_U = 16.0 / 1024.0;\n"
        + "const float TERRAIN_PAD_V = 16.0 / 512.0;\n"
        + "const float TERRAIN_INNER_U = 224.0 / 1024.0;\n"
        + "const float TERRAIN_INNER_V = 224.0 / 512.0;\n"
        + "const float TERRAIN_TILE_TEXELS = 224.0;\n"
        + "\n"
        + "vec2 terrainAtlasUv(int layer, vec2 worldUv) {\n"
        + "    vec2 f = fract(worldUv);\n"
        + "    float col = mod(float(layer), 4.0);\n"
        + "    float row = floor(float(layer) * 0.25);\n"
        + "    return vec2(col * TERRAIN_CELL_U + TERRAIN_PAD_U + f.x * TERRAIN_INNER_U,\n"
        + "                row * TERRAIN_CELL_V + TERRAIN_PAD_V + f.y * TERRAIN_INNER_V);\n"
        + "}\n"
        + "\n"
        + "float terrainMipLod(vec2 worldUv) {\n"
        + "    vec2 dx = dFdx(worldUv) * TERRAIN_TILE_TEXELS;\n"
        + "    vec2 dy = dFdy(worldUv) * TERRAIN_TILE_TEXELS;\n"
        + "    float deltaMaxSq = max(dot(dx, dx), dot(dy, dy));\n"
        + "    return clamp(0.5 * log2(max(deltaMaxSq, 1.0)), 0.0, 4.0);\n"
        + "}\n"
        + "\n"
        + "vec4 sampleAtlas(sampler2D atlas, vec2 uv, float lod) {\n"
        + "#if defined(GLSL3) || defined(USE_TEX_LOD)\n"
        + "    return texture2DLodEXT(atlas, uv, lod);\n"
        + "#else\n"
        + "    return texture2D(atlas, uv);\n"
        + "#endif\n"
        + "}\n"
        + "\n"
        + "void sampleTerrainLayer(int layer, vec2 uvXZ, float lodXZ, vec2 uvXY, float lodXY, vec2 uvZY, float lodZY,\n"
        + "                        vec3 triW, float useTri, out vec3 albedo, out vec3 normTS, out vec3 arm) {\n"
        + "    vec2 aXZ = terrainAtlasUv(layer, uvXZ);\n"
        + "    vec3 albXZ = SRGBtoLINEAR(sampleAtlas(u_terrainAlbedoAtlas, aXZ, lodXZ)).rgb;\n"
        + "    vec3 nrmXZ = sampleAtlas(u_terrainNormalAtlas, aXZ, lodXZ).rgb * 2.0 - 1.0;\n"
        + "    vec3 armXZ = sampleAtlas(u_terrainArmAtlas, aXZ, lodXZ).rgb;\n"
        + "    if (useTri > 0.01) {\n"
        + "        vec2 aXY = terrainAtlasUv(layer, uvXY);\n"
        + "        vec2 aZY = terrainAtlasUv(layer, uvZY);\n"
        + "        vec3 albTri = SRGBtoLINEAR(sampleAtlas(u_terrainAlbedoAtlas, aZY, lodZY)).rgb * triW.x\n"
        + "                    + albXZ * triW.y\n"
        + "                    + SRGBtoLINEAR(sampleAtlas(u_terrainAlbedoAtlas, aXY, lodXY)).rgb * triW.z;\n"
        + "        vec3 nrmTri = (sampleAtlas(u_terrainNormalAtlas, aZY, lodZY).rgb * 2.0 - 1.0) * triW.x\n"
        + "                    + nrmXZ * triW.y\n"
        + "                    + (sampleAtlas(u_terrainNormalAtlas, aXY, lodXY).rgb * 2.0 - 1.0) * triW.z;\n"
        + "        vec3 armTri = sampleAtlas(u_terrainArmAtlas, aZY, lodZY).rgb * triW.x\n"
        + "                    + armXZ * triW.y\n"
        + "                    + sampleAtlas(u_terrainArmAtlas, aXY, lodXY).rgb * triW.z;\n"
        + "        albedo = mix(albXZ, albTri, useTri);\n"
        + "        normTS = mix(nrmXZ, nrmTri, useTri);\n"
        + "        arm = mix(armXZ, armTri, useTri);\n"
        + "    } else {\n"
        + "        albedo = albXZ;\n"
        + "        normTS = nrmXZ;\n"
        + "        arm = armXZ;\n"
        + "    }\n"
        + "}\n"
        + "\n"
        + "void evaluateTerrainPbr(out vec4 outBaseColor, out vec3 outWorldNormal, out float outRoughness, out float outAo) {\n"
        + "    float tileScale = u_terrainParams.x;\n"
        + "    float sharpness = u_terrainParams.y;\n"
        + "    float normalStrength = u_terrainParams.z;\n"
        + "    bool highQuality = u_terrainParams.w > 1.5;\n"
        + "    vec3 N = normalize(v_normal);\n"
        + "    vec2 uvXZ = v_position.xz * tileScale;\n"
        + "    vec2 uvXY = v_position.xy * tileScale;\n"
        + "    vec2 uvZY = v_position.zy * tileScale;\n"
        + "    float lodXZ = terrainMipLod(uvXZ);\n"
        + "    float lodXY = terrainMipLod(uvXY);\n"
        + "    float lodZY = terrainMipLod(uvZY);\n"
        + "    vec3 triW = pow(max(abs(N), vec3(0.0001)), vec3(sharpness));\n"
        + "    triW /= (triW.x + triW.y + triW.z);\n"
        + "    float useTri = smoothstep(0.78, 0.58, abs(N.y));\n"
        + "\n"
        + "    float weights[6];\n"
        + "    weights[0] = max(v_splat0.x, 0.0);\n"
        + "    weights[1] = max(v_splat0.y, 0.0);\n"
        + "    weights[2] = max(v_splat0.z, 0.0);\n"
        + "    weights[3] = max(v_splat0.w, 0.0);\n"
        + "    weights[4] = max(v_splat1.x, 0.0);\n"
        + "    weights[5] = max(v_splat1.y, 0.0);\n"
        + "\n"
        + "    vec3 totalAlbedo = vec3(0.0);\n"
        + "    vec3 totalNormTS = vec3(0.0);\n"
        + "    vec3 totalArm = vec3(0.0);\n"
        + "    float totalWeight = 0.0;\n"
        + "    if (highQuality) {\n"
        + "        for (int i = 0; i < 6; i++) {\n"
        + "            float w = weights[i];\n"
        + "            if (w <= 0.004) continue;\n"
        + "            vec3 a; vec3 n; vec3 arm;\n"
        + "            sampleTerrainLayer(i, uvXZ, lodXZ, uvXY, lodXY, uvZY, lodZY, triW, useTri, a, n, arm);\n"
        + "            totalAlbedo += a * w;\n"
        + "            totalNormTS += n * w;\n"
        + "            totalArm += arm * w;\n"
        + "            totalWeight += w;\n"
        + "        }\n"
        + "    } else {\n"
        + "        // MEDIUM quality: select top 3 dominant layers to cut texture fetches on integrated GPUs\n"
        + "        int best0 = 0; float bw0 = -1.0;\n"
        + "        int best1 = -1; float bw1 = -1.0;\n"
        + "        int best2 = -1; float bw2 = -1.0;\n"
        + "        for (int i = 0; i < 6; i++) {\n"
        + "            float w = weights[i];\n"
        + "            if (w > bw0) { bw2 = bw1; best2 = best1; bw1 = bw0; best1 = best0; bw0 = w; best0 = i; }\n"
        + "            else if (w > bw1) { bw2 = bw1; best2 = best1; bw1 = w; best1 = i; }\n"
        + "            else if (w > bw2) { bw2 = w; best2 = i; }\n"
        + "        }\n"
        + "        vec3 a; vec3 n; vec3 arm;\n"
        + "        if (bw0 > 0.0) {\n"
        + "            sampleTerrainLayer(best0, uvXZ, lodXZ, uvXY, lodXY, uvZY, lodZY, triW, useTri, a, n, arm);\n"
        + "            totalAlbedo += a * bw0; totalNormTS += n * bw0; totalArm += arm * bw0; totalWeight += bw0;\n"
        + "        }\n"
        + "        if (best1 >= 0 && bw1 > 0.01) {\n"
        + "            sampleTerrainLayer(best1, uvXZ, lodXZ, uvXY, lodXY, uvZY, lodZY, triW, useTri, a, n, arm);\n"
        + "            totalAlbedo += a * bw1; totalNormTS += n * bw1; totalArm += arm * bw1; totalWeight += bw1;\n"
        + "        }\n"
        + "        if (best2 >= 0 && bw2 > 0.01) {\n"
        + "            sampleTerrainLayer(best2, uvXZ, lodXZ, uvXY, lodXY, uvZY, lodZY, triW, useTri, a, n, arm);\n"
        + "            totalAlbedo += a * bw2; totalNormTS += n * bw2; totalArm += arm * bw2; totalWeight += bw2;\n"
        + "        }\n"
        + "    }\n"
        + "    float invW = 1.0 / max(totalWeight, 0.0001);\n"
        + "    totalAlbedo *= invW;\n"
        + "    totalNormTS *= invW;\n"
        + "    totalArm *= invW;\n"
        + "\n"
        + "    // Subtle macro ground modulation across world space to break up tiling at zoomed-out isometric distance\n"
        + "    float macro = 0.94 + 0.12 * (0.5 + 0.5 * sin(v_position.x * 0.0021) * cos(v_position.z * 0.0023));\n"
        + "    outBaseColor = vec4(totalAlbedo * macro, 1.0);\n"
        + "    vec3 refAxis = abs(N.z) < 0.99 ? vec3(0.0, 0.0, 1.0) : vec3(1.0, 0.0, 0.0);\n"
        + "    vec3 T = normalize(cross(refAxis, N));\n"
        + "    vec3 B = cross(N, T);\n"
        + "    outWorldNormal = normalize(N + (T * totalNormTS.x + B * totalNormTS.y) * normalStrength);\n"
        + "    outAo = clamp(totalArm.r, 0.35, 1.0);\n"
        + "    outRoughness = clamp(totalArm.g, 0.25, 0.98);\n"
        + "}\n";

    private static final String FS_EVALUATE_CALL =
        "    vec4 terrainBaseColor;\n"
        + "    vec3 terrainWorldNormal;\n"
        + "    float terrainRoughness;\n"
        + "    float terrainAo;\n"
        + "    evaluateTerrainPbr(terrainBaseColor, terrainWorldNormal, terrainRoughness, terrainAo);\n"
        + "    perceptualRoughness = clamp(terrainRoughness, c_MinRoughness, 1.0);\n"
        + "    float alphaRoughness = perceptualRoughness * perceptualRoughness;\n"
        + "    vec4 baseColor = terrainBaseColor;";

    private static final String FS_NORMAL_REPLACE = "vec3 n = terrainWorldNormal;";

    private static final String FS_AO_INJECT =
        "// Apply ambient occlusion only to ambient light\n"
        + "    f_diffuse *= terrainAo;\n"
        + "    f_specular *= terrainAo;\n"
        + "    ambientColor *= terrainAo;";

    private final int uTerrainAlbedoAtlas;
    private final int uTerrainNormalAtlas;
    private final int uTerrainArmAtlas;
    private final int uTerrainParams;

    TerrainPbrShader(Renderable renderable, PBRShaderConfig config, String prefix) {
        super(renderable, config, prefix);
        this.uTerrainAlbedoAtlas = register(new Uniform("u_terrainAlbedoAtlas", TerrainSplatAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                TerrainSplatAttribute attr = (TerrainSplatAttribute) combinedAttributes.get(TerrainSplatAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, shader.context.textureBinder.bind(attr.albedoAtlas));
                }
            }
        });
        this.uTerrainNormalAtlas = register(new Uniform("u_terrainNormalAtlas", TerrainSplatAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                TerrainSplatAttribute attr = (TerrainSplatAttribute) combinedAttributes.get(TerrainSplatAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, shader.context.textureBinder.bind(attr.normalAtlas));
                }
            }
        });
        this.uTerrainArmAtlas = register(new Uniform("u_terrainArmAtlas", TerrainSplatAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                TerrainSplatAttribute attr = (TerrainSplatAttribute) combinedAttributes.get(TerrainSplatAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, shader.context.textureBinder.bind(attr.armAtlas));
                }
            }
        });
        this.uTerrainParams = register(new Uniform("u_terrainParams", TerrainSplatAttribute.Type), new LocalSetter() {
            @Override
            public void set(BaseShader shader, int inputID, Renderable r, Attributes combinedAttributes) {
                TerrainSplatAttribute attr = (TerrainSplatAttribute) combinedAttributes.get(TerrainSplatAttribute.Type);
                if (attr != null) {
                    shader.set(inputID, 1f / attr.worldTileSize, attr.triplanarSharpness, attr.normalStrength, (float) attr.qualityTier);
                }
            }
        });
    }

    @Override
    protected boolean acceptsTerrainSplat() {
        return true;
    }

    @Override
    public boolean canRender(Renderable renderable) {
        return renderable != null
            && renderable.material != null
            && renderable.material.has(TerrainSplatAttribute.Type)
            && super.canRender(renderable);
    }

    /** Patches {@code gdx-gltf}'s {@code pbr.vs.glsl} to forward the 6 terrain splat weights. Pure string transform, testable headless. */
    static String patchVertexShader(String vertexSource) {
        Objects.requireNonNull(vertexSource, "vertexSource cannot be null");
        String out = replaceOnce(vertexSource, VS_POS_ANCHOR, VS_POS_ANCHOR + VS_DECLS, "vertex v_position declaration");
        return replaceOnce(out, VS_MAIN_ANCHOR, VS_MAIN_ANCHOR + VS_ASSIGN, "vertex main()");
    }

    /** Patches {@code gdx-gltf}'s {@code pbr.fs.glsl} with world-space 6-layer PBR terrain splatting. Pure string transform, testable headless. */
    static String patchFragmentShader(String fragmentSource) {
        Objects.requireNonNull(fragmentSource, "fragmentSource cannot be null");
        String out = replaceOnce(fragmentSource, FS_LIT_ANCHOR, "#ifndef unlitFlag\n" + FS_TERRAIN_FUNCTIONS + "#endif\n\n" + FS_LIT_ANCHOR,
            "fragment unlitFlag gate");
        String baseAnchor = out.contains(FS_BASE_COLOR_ANCHOR_CRLF) ? FS_BASE_COLOR_ANCHOR_CRLF : FS_BASE_COLOR_ANCHOR;
        out = replaceOnce(out, baseAnchor, FS_EVALUATE_CALL, "fragment lit baseColor");
        out = replaceOnce(out, FS_NORMAL_ANCHOR, FS_NORMAL_REPLACE, "fragment normal");
        return replaceOnce(out, FS_OCCLUSION_ANCHOR, FS_AO_INJECT, "fragment occlusion block");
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
