package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g3d.Attribute;

import java.util.Objects;

/**
 * Custom LibGDX material attribute marking a terrain chunk as rendered with the V03 world-space PBR splat shader
 * ({@link TerrainPbrShader}, TD-113).
 *
 * <p>Unrelated scene models and primitives never carry this attribute, so {@link TerrainShaderProvider} leaves their
 * standard {@code gdx-gltf} PBR shaders untouched.
 */
final class TerrainSplatAttribute extends Attribute {
    static final String ALIAS = "terrainSplat";
    static final long Type = register(ALIAS);

    /** Quality tier passed to the terrain shader: 1 = MEDIUM (top-3 layers), 2 = HIGH (full 6 layers). */
    static final int QUALITY_MEDIUM = 1;
    static final int QUALITY_HIGH = 2;

    final Texture albedoAtlas;
    final Texture normalAtlas;
    final Texture armAtlas;
    final float worldTileSize;
    final float triplanarSharpness;
    final float normalStrength;
    final int qualityTier;

    TerrainSplatAttribute(Texture albedoAtlas, Texture normalAtlas, Texture armAtlas,
                          float worldTileSize, float triplanarSharpness, float normalStrength, int qualityTier) {
        super(Type);
        this.albedoAtlas = Objects.requireNonNull(albedoAtlas, "albedoAtlas cannot be null");
        this.normalAtlas = Objects.requireNonNull(normalAtlas, "normalAtlas cannot be null");
        this.armAtlas = Objects.requireNonNull(armAtlas, "armAtlas cannot be null");
        this.worldTileSize = worldTileSize;
        this.triplanarSharpness = triplanarSharpness;
        this.normalStrength = normalStrength;
        this.qualityTier = qualityTier;
    }

    @Override
    public Attribute copy() {
        return new TerrainSplatAttribute(albedoAtlas, normalAtlas, armAtlas,
            worldTileSize, triplanarSharpness, normalStrength, qualityTier);
    }

    @Override
    public int hashCode() {
        int h = super.hashCode();
        h = 31 * h + Objects.hash(albedoAtlas, normalAtlas, armAtlas, worldTileSize, triplanarSharpness, normalStrength, qualityTier);
        return h;
    }

    @Override
    public int compareTo(Attribute o) {
        if (type != o.type) {
            return Long.compare(type, o.type);
        }
        TerrainSplatAttribute other = (TerrainSplatAttribute) o;
        int cmp = Integer.compare(qualityTier, other.qualityTier);
        if (cmp != 0) return cmp;
        cmp = Float.compare(worldTileSize, other.worldTileSize);
        if (cmp != 0) return cmp;
        cmp = Float.compare(triplanarSharpness, other.triplanarSharpness);
        if (cmp != 0) return cmp;
        return Float.compare(normalStrength, other.normalStrength);
    }
}
