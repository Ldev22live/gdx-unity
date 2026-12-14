package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.core.resource.ResourceManager;
import io.github.ldev22live.gdxunity.engine.material.Material;
import io.github.ldev22live.gdxunity.engine.material.MaterialLibrary;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainMaterialConfig;

import java.nio.ByteBuffer;
import java.util.EnumMap;
import java.util.Map;

/**
 * Compact 3-texture GPU atlas holding all six PBR ground surfaces (TD-113, V03):
 * <ul>
 *   <li>{@link #getAlbedoAtlas()}: 1024×512 sRGB albedo (4×2 grid of 256×256 cells, 224px core + 16px wrap gutter)</li>
 *   <li>{@link #getNormalAtlas()}: 1024×512 linear OpenGL tangent-space normal map</li>
 *   <li>{@link #getArmAtlas()}: 1024×512 linear packed AO (R), Roughness (G), Metallic (B)</li>
 * </ul>
 *
 * <p>Uses only 3 hardware texture samplers regardless of layer count (leaving ample headroom on 16-unit GPUs for
 * shadow maps and IBL cubemaps). Reuses the bundled CC0 Poly Haven {@code rocky_terrain_02} texture set for
 * {@link Surface#ROCK} when available through {@link AssetSource}, supports arbitrary {@code .material} overrides via
 * {@link TerrainMaterialConfig} + {@link MaterialLibrary}, and synthesizes deterministic seamless procedural PBR tiles
 * ({@link TerrainProceduralTextures}) for every remaining ground surface.
 */
final class TerrainTextureAtlas implements Disposable {
    /** Bundled CC0-1.0 Poly Haven rock PBR maps (recorded in assets/licenses/manifest.json). */
    static final String BUNDLED_ROCK_DIFFUSE = "textures/thirdparty/polyhaven/rocky_terrain_02/rocky_terrain_02_diff_1k.jpg";
    static final String BUNDLED_ROCK_NORMAL = "textures/thirdparty/polyhaven/rocky_terrain_02/rocky_terrain_02_nor_gl_1k.jpg";
    static final String BUNDLED_ROCK_ARM = "textures/thirdparty/polyhaven/rocky_terrain_02/rocky_terrain_02_arm_1k.jpg";

    /** Requested anisotropic filtering level (clamped by LibGDX to hardware capability). */
    static final float ANISOTROPY = 4f;

    private Texture albedoAtlas;
    private Texture normalAtlas;
    private Texture armAtlas;
    private String buildSignature;
    private long lastBuildNanos;

    /** Returns the albedo atlas texture (available after {@link #ensureBuilt}). */
    Texture getAlbedoAtlas() {
        return albedoAtlas;
    }

    /** Returns the normal-map atlas texture (available after {@link #ensureBuilt}). */
    Texture getNormalAtlas() {
        return normalAtlas;
    }

    /** Returns the packed AO/Roughness/Metallic atlas texture (available after {@link #ensureBuilt}). */
    Texture getArmAtlas() {
        return armAtlas;
    }

    /** Duration of the last atlas build in nanoseconds, for V03 performance reporting. */
    long getLastBuildNanos() {
        return lastBuildNanos;
    }

    /**
     * Ensures the 3 GPU atlas textures are built and up to date for {@code config}. Rebuilds only on first use or when
     * an override {@code .material} path or its revision changes. Needs a GL context.
     */
    void ensureBuilt(TerrainMaterialConfig config, MaterialLibrary materialLibrary, AssetSource assetSource) {
        TerrainMaterialConfig effective = config == null ? TerrainMaterialConfig.DEFAULT : config;
        String signature = signatureOf(effective, materialLibrary);
        if (albedoAtlas != null && signature.equals(buildSignature)) {
            return;
        }
        long start = System.nanoTime();
        dispose();

        int width = TerrainSplatMath.ATLAS_WIDTH;
        int height = TerrainSplatMath.ATLAS_HEIGHT;
        int inner = TerrainSplatMath.ATLAS_INNER_SIZE;
        int pad = TerrainSplatMath.ATLAS_PAD_PIXELS;
        int cellSize = TerrainSplatMath.ATLAS_CELL_SIZE;

        byte[] albedoBuf = new byte[width * height * 4];
        byte[] normalBuf = new byte[width * height * 4];
        byte[] armBuf = new byte[width * height * 4];

        for (int layer = 0; layer < TerrainSplatMath.LAYER_COUNT; layer++) {
            Surface surface = Surface.ofLayer(layer);
            TerrainProceduralTextures.TileSet tile = resolveTile(surface, effective, materialLibrary, assetSource, inner);
            int col = layer % TerrainSplatMath.ATLAS_COLS;
            int row = layer / TerrainSplatMath.ATLAS_COLS;
            int cellX = col * cellSize;
            int cellY = row * cellSize;
            TerrainProceduralTextures.blitWrappedTile(tile.albedoRgba(), tile.size(), albedoBuf, width, height, cellX, cellY, inner, pad);
            TerrainProceduralTextures.blitWrappedTile(tile.normalRgba(), tile.size(), normalBuf, width, height, cellX, cellY, inner, pad);
            TerrainProceduralTextures.blitWrappedTile(tile.armRgba(), tile.size(), armBuf, width, height, cellX, cellY, inner, pad);
        }

        albedoAtlas = uploadAtlas(albedoBuf, width, height);
        normalAtlas = uploadAtlas(normalBuf, width, height);
        armAtlas = uploadAtlas(armBuf, width, height);
        buildSignature = signature;
        lastBuildNanos = System.nanoTime() - start;
    }

    private static TerrainProceduralTextures.TileSet resolveTile(Surface surface, TerrainMaterialConfig config,
                                                                 MaterialLibrary materialLibrary, AssetSource assetSource,
                                                                 int size) {
        TerrainProceduralTextures.TileSet fallback = TerrainProceduralTextures.generate(surface, size);
        if (assetSource == null) {
            return fallback;
        }
        String matPath = config.getMaterialPath(surface);
        if (!matPath.isEmpty() && materialLibrary != null) {
            Material mat = materialLibrary.get(matPath);
            if (mat != null) {
                byte[] diff = readResampledRgba(assetSource, mat.getTexture(Material.Slot.BASE_COLOR), size);
                byte[] norm = readResampledRgba(assetSource, mat.getTexture(Material.Slot.NORMAL), size);
                byte[] arm = readResampledRgba(assetSource, mat.getTexture(Material.Slot.METALLIC_ROUGHNESS), size);
                return new TerrainProceduralTextures.TileSet(
                    size,
                    diff != null ? diff : fallback.albedoRgba(),
                    norm != null ? norm : fallback.normalRgba(),
                    arm != null ? arm : fallback.armRgba()
                );
            }
        }
        // Reuse existing CC0-1.0 Poly Haven rock textures for ROCK when shipped in assets/ (zero new downloads)
        if (surface == Surface.ROCK) {
            byte[] diff = readResampledRgba(assetSource, BUNDLED_ROCK_DIFFUSE, size);
            byte[] norm = readResampledRgba(assetSource, BUNDLED_ROCK_NORMAL, size);
            byte[] arm = readResampledRgba(assetSource, BUNDLED_ROCK_ARM, size);
            if (diff != null && norm != null && arm != null) {
                return new TerrainProceduralTextures.TileSet(size, diff, norm, arm);
            }
        }
        return fallback;
    }

    private static byte[] readResampledRgba(AssetSource assetSource, String relativePath, int targetSize) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        FileHandle handle;
        try {
            handle = assetSource.resolve(new AssetReference(relativePath));
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (handle == null || !handle.exists()) {
            return null;
        }
        Pixmap source = null;
        Pixmap scaled = null;
        try {
            source = new Pixmap(handle);
            scaled = new Pixmap(targetSize, targetSize, Pixmap.Format.RGBA8888);
            scaled.setFilter(Pixmap.Filter.BiLinear);
            scaled.drawPixmap(source, 0, 0, source.getWidth(), source.getHeight(), 0, 0, targetSize, targetSize);
            ByteBuffer pixels = scaled.getPixels();
            byte[] out = new byte[targetSize * targetSize * 4];
            pixels.position(0);
            pixels.get(out);
            return out;
        } catch (GdxRuntimeException e) {
            return null;
        } finally {
            if (scaled != null) {
                scaled.dispose();
            }
            if (source != null) {
                source.dispose();
            }
        }
    }

    private static Texture uploadAtlas(byte[] rgba, int width, int height) {
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        try {
            ByteBuffer pixels = pixmap.getPixels();
            pixels.position(0);
            pixels.put(rgba);
            pixels.position(0);
            Texture texture = new Texture(pixmap, Pixmap.Format.RGBA8888, true);
            texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            texture.setAnisotropicFilter(ANISOTROPY);
            return texture;
        } finally {
            pixmap.dispose();
        }
    }

    static String signatureOf(TerrainMaterialConfig config, MaterialLibrary materialLibrary) {
        StringBuilder sb = new StringBuilder();
        Map<Surface, String> paths = new EnumMap<>(Surface.class);
        paths.putAll(config.getMaterialPaths());
        for (int i = 0; i < TerrainSplatMath.LAYER_COUNT; i++) {
            Surface s = Surface.ofLayer(i);
            String path = paths.getOrDefault(s, "");
            sb.append(s.name()).append('=').append(path);
            if (!path.isEmpty() && materialLibrary != null) {
                Material m = materialLibrary.get(path);
                if (m != null) {
                    sb.append('#').append(m.getRevision());
                }
            }
            sb.append(';');
        }
        return sb.toString();
    }

    /** Disposes all 3 GPU textures safely (TD-008); idempotent. */
    @Override
    public void dispose() {
        ResourceManager owned = new ResourceManager();
        if (albedoAtlas != null) {
            owned.register(albedoAtlas);
            albedoAtlas = null;
        }
        if (normalAtlas != null) {
            owned.register(normalAtlas);
            normalAtlas = null;
        }
        if (armAtlas != null) {
            owned.register(armAtlas);
            armAtlas = null;
        }
        buildSignature = null;
        owned.dispose();
    }
}
