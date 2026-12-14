package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.utils.RenderContext;
import com.badlogic.gdx.graphics.g3d.utils.ShaderProvider;

import java.util.Objects;

/**
 * A {@link ModelBatch} that can be put back to "not drawing" after a pass failed part-way (A09-D1). When a shader cannot be
 * made for a renderable, {@link ModelBatch#render} has already queued renderables without a shader; ending that batch fails
 * again with a {@link NullPointerException} that hides the first error, and a batch that never ended refuses every later
 * {@code begin} ("Call end() first"). {@link #endPass} ends a pass normally, or drops what was queued and rethrows the first
 * failure, so the next frame can draw again.
 */
public class RecoverableModelBatch extends ModelBatch {

    /**
     * @param shaderProvider provides the shaders, owned by this batch as in {@link ModelBatch#ModelBatch(ShaderProvider)}
     */
    public RecoverableModelBatch(ShaderProvider shaderProvider) {
        super(Objects.requireNonNull(shaderProvider, "shaderProvider cannot be null"));
    }

    /**
     * @param context        the render context, owned by the caller as in {@link ModelBatch#ModelBatch(RenderContext, ShaderProvider)}
     * @param shaderProvider provides the shaders, owned by this batch
     */
    public RecoverableModelBatch(RenderContext context, ShaderProvider shaderProvider) {
        super(Objects.requireNonNull(context, "context cannot be null"),
            Objects.requireNonNull(shaderProvider, "shaderProvider cannot be null"));
    }

    /**
     * Drops everything queued since {@code begin} without drawing it, releases the render context the way {@code end} does,
     * and leaves the batch ready for the next {@code begin}. Does nothing when the batch is not drawing.
     */
    public void abandon() {
        if (camera == null) {
            return;
        }
        renderables.clear();
        renderablesPool.flush();
        camera = null;
        if (ownsRenderContext()) {
            context.end();
        }
    }

    /**
     * Ends a pass started with {@code batch.begin}. With no {@code failure} the batch is ended normally; if that end fails,
     * or a {@code failure} is given, a {@link RecoverableModelBatch} is abandoned so it can begin again, and the first failure
     * is thrown (a later one is added to it as suppressed). A plain {@link ModelBatch} cannot be abandoned: after a failure it
     * is not ended, so the original error is the one reported.
     *
     * @param batch   the batch drawing the pass
     * @param failure what the pass threw while queuing, or null when it completed
     */
    public static void endPass(ModelBatch batch, Throwable failure) {
        Objects.requireNonNull(batch, "batch cannot be null");
        if (failure == null) {
            try {
                batch.end();
                return;
            } catch (RuntimeException | Error endFailure) {
                failure = endFailure;
            }
        }
        if (batch instanceof RecoverableModelBatch recoverable) {
            try {
                recoverable.abandon();
            } catch (RuntimeException | Error abandonFailure) {
                failure.addSuppressed(abandonFailure);
            }
        }
        if (failure instanceof RuntimeException runtime) {
            throw runtime;
        }
        throw (Error) failure;
    }
}
