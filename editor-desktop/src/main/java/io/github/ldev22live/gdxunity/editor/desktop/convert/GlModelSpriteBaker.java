package io.github.ldev22live.gdxunity.editor.desktop.convert;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.ldev22live.gdxunity.editor.core.convert.ModelSpriteBaker;
import io.github.ldev22live.gdxunity.editor.core.convert.PixelArt;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.ModelPreview;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteDocument;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteTag;
import java.io.IOException;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The editor's {@link ModelSpriteBaker} (TD-119): draws the model with {@link ModelPreview#renderSide} into a frame buffer
 * {@value #SUPERSAMPLE} times larger than the sprite, reads the pixels back and makes them sprite pixels with {@link PixelArt}
 * (shrunk, a few shades per channel, outlined). The canvas is sized from the model's rest-pose bounds with room for the animation
 * to swing (then cropped to what the frames draw), and is the same for every frame, so the sprite does not jitter. Needs a GL
 * context.
 */
public final class GlModelSpriteBaker implements ModelSpriteBaker, Disposable {
    /** Rendered this many times larger than the sprite in each direction, then averaged down: smooth edges, crisp pixels. */
    public static final int SUPERSAMPLE = 4;
    /** Largest sprite side this baker makes, pixels. */
    public static final int MAX_SPRITE_SIDE = 512;
    /** Side of the first drawing, as a multiple of the model's largest rest-pose dimension, so any pose fits in it. */
    private static final float GENEROUS_VIEW = 2.5f;
    /** Clear pixel rows under the feet, for the outline. */
    private static final int FOOT_ROWS = 1;
    private static final int VIEWPORT_VALUES = 16;

    private final AssetSource source;
    private final IntBuffer viewportBefore = BufferUtils.newIntBuffer(VIEWPORT_VALUES);
    private ModelPreview preview;
    private String loaded;

    public GlModelSpriteBaker(AssetSource source) {
        this.source = Objects.requireNonNull(source, "source cannot be null");
    }

    @Override
    public List<String> animationNames(String modelPath) throws IOException {
        load(modelPath);
        return preview.animationNames();
    }

    private void load(String modelPath) throws IOException {
        Objects.requireNonNull(modelPath, "modelPath cannot be null");
        if (preview == null) {
            preview = new ModelPreview();
        }
        if (!modelPath.equals(loaded)) {
            loaded = null;
            preview.loadFile(source.resolve(new AssetReference(modelPath)));
            loaded = modelPath;
        }
    }

    @Override
    public Result bake(Request request) throws IOException {
        Objects.requireNonNull(request, "request cannot be null");
        load(request.modelPath());
        List<String> names = preview.animationNames();
        for (Clip clip : request.clips()) {
            if (clip.animation() != null && !names.contains(clip.animation())) {
                throw new IOException(request.modelPath() + " has no animation " + clip.animation() + " (it has " + names + ")");
            }
        }
        BoundingBox bounds = preview.getBounds(new BoundingBox());
        float modelPerPixel = request.worldUnitsPerPixel() / request.worldUnitsPerModel();
        // Rest-pose bounds of a skinned model need not be where its posed mesh is drawn, so every frame is drawn into a generous
        // square around them first, and the sprite is the part all frames cover, plus a clear border for the outline
        float largest = Math.max(bounds.getWidth(), Math.max(bounds.getHeight(), bounds.getDepth()));
        int side = Math.min(MAX_SPRITE_SIDE, (int) Math.ceil(largest * GENEROUS_VIEW / modelPerPixel));
        float view = side * modelPerPixel;
        Vector3 centre = bounds.getCenter(new Vector3());

        List<int[]> frames = new ArrayList<>();
        List<Integer> durations = new ArrayList<>();
        List<SpriteTag> tags = new ArrayList<>();
        FrameBuffer buffer = new FrameBuffer(Pixmap.Format.RGBA8888, side * SUPERSAMPLE, side * SUPERSAMPLE, true);
        try {
            for (Clip clip : request.clips()) {
                int first = frames.size();
                float duration = clip.animation() != null ? preview.animationDuration(clip.animation()) : 0f;
                for (int i = 0; i < clip.frames(); i++) {
                    float at = (clip.startAt() + i / (float) clip.frames()) % 1f;
                    preview.poseAt(clip.animation(), at * duration);
                    frames.add(draw(buffer, side, side, request.yawDegrees(), centre, view, view));
                    durations.add(clip.frameMs());
                }
                tags.add(new SpriteTag(clip.tag(), first, frames.size() - 1, SpriteTag.Direction.FORWARD));
            }
        } finally {
            buffer.dispose();
        }
        int left = side;
        int top = side;
        int right = -1;
        int bottom = -1;
        for (int[] px : frames) {
            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) {
                    if ((px[y * side + x] & 0xFF) != 0) {
                        left = Math.min(left, x);
                        right = Math.max(right, x);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y);
                    }
                }
            }
        }
        if (right < 0) {
            throw new IOException(request.modelPath() + " draws nothing from the side at this size");
        }
        // The outline already sits one pixel outside the shape; keep one more clear pixel round it, none under the feet
        left = Math.max(0, left - 1);
        top = Math.max(0, top - 1);
        right = Math.min(side - 1, right + 1);
        int width = right - left + 1;
        int height = bottom - top + 1;
        // The lowest drawn row is the outline under the feet: the feet stand that many rows above the canvas bottom
        int footRow = FOOT_ROWS;
        SpriteDocument doc = new SpriteDocument(width, height);
        for (int f = 0; f < frames.size(); f++) {
            if (f > 0) {
                doc.insertFrame(f, -1);
            }
            int[] px = frames.get(f);
            int[] cel = new int[width * height];
            for (int y = 0; y < height && top + y < side; y++) {
                System.arraycopy(px, (top + y) * side + left, cel, y * width, width);
            }
            doc.setCel(0, f, cel);
            doc.setFrameDuration(f, durations.get(f));
        }
        doc.setTags(tags);
        return new Result(doc, footRow, request.worldUnitsPerPixel());
    }

    private int[] draw(FrameBuffer buffer, int width, int height, float yaw, Vector3 centre, float viewWidth, float viewHeight) {
        int bigWidth = width * SUPERSAMPLE;
        int bigHeight = height * SUPERSAMPLE;
        boolean scissor = Gdx.gl.glIsEnabled(GL20.GL_SCISSOR_TEST);
        viewportBefore.clear();
        Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, viewportBefore);
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        byte[] bytes;
        buffer.begin();
        try {
            preview.renderSide(bigWidth, bigHeight, yaw, centre, viewWidth, viewHeight);
            bytes = ScreenUtils.getFrameBufferPixels(0, 0, bigWidth, bigHeight, false);
        } finally {
            buffer.end();
            Gdx.gl.glViewport(viewportBefore.get(0), viewportBefore.get(1), viewportBefore.get(2), viewportBefore.get(3));
            if (scissor) {
                Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
            }
        }
        // GL rows run bottom-up; sprite rows top-down
        int[] big = new int[bigWidth * bigHeight];
        for (int y = 0; y < bigHeight; y++) {
            int from = (bigHeight - 1 - y) * bigWidth * 4;
            for (int x = 0; x < bigWidth; x++) {
                int i = from + x * 4;
                big[y * bigWidth + x] = PixelArt.rgba(bytes[i] & 0xFF, bytes[i + 1] & 0xFF, bytes[i + 2] & 0xFF, bytes[i + 3] & 0xFF);
            }
        }
        int[] small = PixelArt.shrink(big, bigWidth, bigHeight, SUPERSAMPLE);
        PixelArt.posterize(small, PixelArt.DEFAULT_SHADES);
        return PixelArt.outline(small, width, height, PixelArt.OUTLINE);
    }

    @Override
    public void dispose() {
        if (preview != null) {
            preview.dispose();
            preview = null;
        }
        loaded = null;
    }
}
