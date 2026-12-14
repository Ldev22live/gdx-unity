package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.RenderableProvider;
import com.badlogic.gdx.graphics.g3d.Shader;
import com.badlogic.gdx.graphics.g3d.utils.RenderContext;
import com.badlogic.gdx.graphics.g3d.utils.ShaderProvider;
import com.badlogic.gdx.graphics.g3d.utils.TextureBinder;
import com.badlogic.gdx.utils.GdxRuntimeException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A09-D1: a pass whose shader cannot be made (or whose shader fails while drawing) must report that first error and leave
 * the batch able to begin the next frame, instead of a {@link NullPointerException} from {@code end()} and "Call end() first"
 * on every later frame.
 */
class RecoverableModelBatchTest {

    @BeforeAll
    static void loadNatives() {
        GdxTestHelper.initNatives();
    }

    /** A render context that never touches GL; it is owned by the test, so the batch does not begin or end it. */
    private static RenderContext headlessContext() {
        TextureBinder binder = (TextureBinder) Proxy.newProxyInstance(TextureBinder.class.getClassLoader(),
            new Class<?>[] {TextureBinder.class}, (proxy, method, args) -> method.getReturnType() == int.class ? 0 : null);
        return new RenderContext(binder);
    }

    private static final RenderableProvider ONE_RENDERABLE = (renderables, pool) -> renderables.add(new Renderable());

    private static Camera camera() {
        return new PerspectiveCamera(60f, 640f, 480f);
    }

    @Test
    void shouldRethrowTheShaderFailureAndBeginAgainWhenAShaderCannotBeMade() {
        GdxRuntimeException compileError = new GdxRuntimeException("Shader compilation failed");
        ShaderProvider failing = new ShaderProvider() {
            @Override
            public Shader getShader(Renderable renderable) {
                throw compileError;
            }

            @Override
            public void dispose() {
            }
        };
        RecoverableModelBatch batch = new RecoverableModelBatch(headlessContext(), failing);

        batch.begin(camera());
        Throwable failure = null;
        try {
            batch.render(ONE_RENDERABLE, new Environment());
        } catch (RuntimeException e) {
            failure = e;
        }
        Throwable passFailure = failure;
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> RecoverableModelBatch.endPass(batch, passFailure));

        assertSame(compileError, thrown, "the shader error is reported, not a NullPointerException from end()");
        assertDoesNotThrow(() -> batch.begin(camera()), "the next frame can begin");
        assertDoesNotThrow(() -> RecoverableModelBatch.endPass(batch, null), "and end, with nothing left queued");
    }

    @Test
    void shouldAbandonAndRethrowWhenEndFailsWhileDrawing() {
        AtomicInteger begun = new AtomicInteger();
        RuntimeException drawError = new IllegalStateException("draw failed");
        Shader throwingShader = new Shader() {
            @Override
            public void init() {
            }

            @Override
            public int compareTo(Shader other) {
                return 0;
            }

            @Override
            public boolean canRender(Renderable instance) {
                return true;
            }

            @Override
            public void begin(Camera camera, RenderContext context) {
                begun.incrementAndGet();
            }

            @Override
            public void render(Renderable renderable) {
                throw drawError;
            }

            @Override
            public void end() {
            }

            @Override
            public void dispose() {
            }
        };
        ShaderProvider provider = new ShaderProvider() {
            @Override
            public Shader getShader(Renderable renderable) {
                return throwingShader;
            }

            @Override
            public void dispose() {
            }
        };
        RecoverableModelBatch batch = new RecoverableModelBatch(headlessContext(), provider);

        batch.begin(camera());
        batch.render(ONE_RENDERABLE, new Environment());
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> RecoverableModelBatch.endPass(batch, null));

        assertSame(drawError, thrown);
        assertEquals(1, begun.get());
        assertDoesNotThrow(() -> batch.begin(camera()), "the next frame can begin");
        assertDoesNotThrow(() -> RecoverableModelBatch.endPass(batch, null), "the failed renderable was dropped, not drawn again");
        assertEquals(1, begun.get(), "nothing was left queued from the failed frame");
    }

    @Test
    void shouldIgnoreAbandonWhenTheBatchIsNotDrawing() {
        RecoverableModelBatch batch = new RecoverableModelBatch(headlessContext(), new ShaderProvider() {
            @Override
            public Shader getShader(Renderable renderable) {
                throw new AssertionError("not used");
            }

            @Override
            public void dispose() {
            }
        });

        assertDoesNotThrow(batch::abandon);
        assertDoesNotThrow(() -> batch.begin(camera()));
    }
}
