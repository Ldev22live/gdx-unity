package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import io.github.ldev22live.gdxunity.editor.core.asset.AssetProvenanceDetails;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetMetadata;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetService;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetType;
import io.github.ldev22live.gdxunity.engine.render.ModelPreview;

import java.io.IOException;
import java.nio.IntBuffer;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Interactive preview and provenance details pane for the V06 Asset Browser (TD-112, V06-001).
 *
 * <p>Reuses {@link ModelPreview} to render a single selected 3D model on demand into an offscreen frame buffer
 * (drag to orbit, zoom buttons, Fit to bounds, dimensions, triangle/material/texture inspection), shows texture
 * previews or missing-preview placeholders gracefully, displays full licence/source/author/runtime metadata, and
 * exposes explicit Place in Scene and Use for Scatter actions.
 */
public final class AssetPreviewWidget extends Table implements Disposable {
    /** Fixed compact right-pane width fitting cleanly alongside the tree and grid at 1280x720 and 1920x1080. */
    public static final float PANE_WIDTH = 410f;
    private static final int PREVIEW_W = 128;
    private static final int PREVIEW_H = 92;
    private static final float INFO_W = 252f;
    private static final float BUTTON_H = 20f;
    private static final Color PREVIEW_BG = new Color(0.14f, 0.16f, 0.20f, 1f);
    private static final int VIEWPORT_VALUES = 16;

    private final Skin skin;
    private final AssetSource assetSource;
    private final AssetService assetService;
    private final Image previewImage = new Image();
    private final Label previewStatus;
    private final Table controlsRow;
    private final Table infoTable;
    private final Table actionsRow;

    private final IntBuffer viewportBefore = BufferUtils.newIntBuffer(VIEWPORT_VALUES);
    private final Vector3 boundsSize = new Vector3();
    private ModelPreview modelPreview;
    private FrameBuffer frameBuffer;
    private TextureRegion fboRegion;

    private AssetMetadata currentAsset;
    private AssetProvenanceDetails.Details currentDetails;
    private boolean previewDirty;
    private boolean modelLoaded;
    private String loadError;
    private boolean disposed;

    private Consumer<AssetMetadata> onPlace;
    private Consumer<AssetMetadata> onScatter;

    public AssetPreviewWidget(Skin skin, AssetSource assetSource, AssetService assetService) {
        super(Objects.requireNonNull(skin, "skin cannot be null"));
        this.skin = skin;
        this.assetSource = Objects.requireNonNull(assetSource, "assetSource cannot be null");
        this.assetService = assetService;

        top().left();
        setBackground("panel-bg");
        pad(4f);

        // Left column: 3D/2D preview box + orbit/zoom/Fit buttons
        Table leftCol = new Table(skin);
        leftCol.top().left();

        previewImage.setScaling(Scaling.fit);
        Table viewportBox = new Table(skin);
        viewportBox.setBackground("subheader-bg");
        viewportBox.add(previewImage).size(PREVIEW_W, PREVIEW_H);
        viewportBox.addListener(new InputListener() {
            private float lastX;
            private float lastY;

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (!modelLoaded || modelPreview == null) {
                    return false;
                }
                lastX = x;
                lastY = y;
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (!modelLoaded || modelPreview == null) {
                    return;
                }
                modelPreview.orbit((x - lastX) * 0.7f, (lastY - y) * 0.55f);
                lastX = x;
                lastY = y;
                previewDirty = true;
            }

            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                if (!modelLoaded || modelPreview == null) {
                    return false;
                }
                modelPreview.zoomBy(amountY > 0 ? 1.15f : 0.87f);
                previewDirty = true;
                return true;
            }
        });
        leftCol.add(viewportBox).size(PREVIEW_W, PREVIEW_H).left().padBottom(2f).row();

        controlsRow = new Table(skin);
        controlsRow.left();
        TextButton rotL = smallBtn("<", () -> { if (modelPreview != null) { modelPreview.orbit(-30f, 0f); previewDirty = true; } });
        TextButton rotR = smallBtn(">", () -> { if (modelPreview != null) { modelPreview.orbit(30f, 0f); previewDirty = true; } });
        TextButton zoomIn = smallBtn("+", () -> { if (modelPreview != null) { modelPreview.zoomBy(0.82f); previewDirty = true; } });
        TextButton zoomOut = smallBtn("-", () -> { if (modelPreview != null) { modelPreview.zoomBy(1.22f); previewDirty = true; } });
        TextButton fitBtn = smallBtn("Fit", () -> { if (modelPreview != null) { modelPreview.fitToBounds(); previewDirty = true; } });
        controlsRow.add(rotL).width(22f).height(BUTTON_H).padRight(2f);
        controlsRow.add(rotR).width(22f).height(BUTTON_H).padRight(2f);
        controlsRow.add(zoomIn).width(22f).height(BUTTON_H).padRight(2f);
        controlsRow.add(zoomOut).width(22f).height(BUTTON_H).padRight(2f);
        controlsRow.add(fitBtn).width(32f).height(BUTTON_H);
        controlsRow.setVisible(false);
        leftCol.add(controlsRow).width(PREVIEW_W).left().row();

        previewStatus = new Label("Select an asset to inspect.", skin, "muted");
        previewStatus.setWrap(true);
        leftCol.add(previewStatus).width(PREVIEW_W).left().padTop(2f).row();

        // Right column: Place/Scatter actions + compact provenance & geometry details
        Table rightCol = new Table(skin);
        rightCol.top().left();

        actionsRow = new Table(skin);
        actionsRow.left();
        rightCol.add(actionsRow).width(INFO_W).left().padBottom(3f).row();

        infoTable = new Table(skin);
        infoTable.top().left();
        rightCol.add(infoTable).width(INFO_W).left().growY();

        add(leftCol).width(PREVIEW_W + 4f).top().left().padRight(6f);
        add(rightCol).width(INFO_W).top().left().growY();
    }

    public void setOnPlace(Consumer<AssetMetadata> onPlace) {
        this.onPlace = onPlace;
    }

    public void setOnScatter(Consumer<AssetMetadata> onScatter) {
        this.onScatter = onScatter;
    }

    /** Loads preview & provenance details for {@code asset} (or clears when null). */
    public void showAsset(AssetMetadata asset, AssetProvenanceDetails.Details details) {
        this.currentAsset = asset;
        this.currentDetails = details;
        this.modelLoaded = false;
        this.loadError = null;
        this.previewDirty = false;
        previewImage.setDrawable(null);
        controlsRow.setVisible(false);

        if (asset == null || details == null) {
            previewStatus.setText("Select an asset to inspect.");
            rebuildActions();
            rebuildInfo();
            return;
        }

        if (asset.type() == AssetType.MODEL) {
            if (asset.fileSizeBytes() > ModelThumbnails.MAX_FILE_BYTES) {
                loadError = "Preview skipped (>24 MB)";
                previewStatus.setText(loadError);
            } else if (Gdx.gl != null) {
                try {
                    if (modelPreview == null) {
                        modelPreview = new ModelPreview();
                    }
                    modelPreview.loadFile(assetSource.resolve(asset.reference()));
                    modelPreview.fitToBounds();
                    modelLoaded = true;
                    previewDirty = true;
                    controlsRow.setVisible(true);
                    previewStatus.setText("Drag to orbit | Scroll or +/- zoom");
                } catch (IOException | RuntimeException e) {
                    loadError = "Preview unavailable: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                    previewStatus.setText(loadError);
                }
            } else {
                previewStatus.setText("3D preview requires display context");
            }
        } else if (asset.type() == AssetType.TEXTURE && assetService != null && asset.fileSizeBytes() <= 8L * 1024 * 1024) {
            Texture tex = assetService.loadTexture(asset.reference());
            if (tex != null) {
                previewImage.setDrawable(new TextureRegionDrawable(new TextureRegion(tex)));
                previewStatus.setText("Texture: " + tex.getWidth() + " x " + tex.getHeight() + " px");
            } else {
                previewStatus.setText("Texture preview unavailable");
            }
        } else {
            previewStatus.setText("[" + asset.type().name() + "] " + details.category().getLabel());
        }

        rebuildActions();
        rebuildInfo();
    }

    private void rebuildActions() {
        actionsRow.clearChildren();
        if (currentAsset == null) {
            return;
        }
        boolean placeable = currentAsset.type() == AssetType.MODEL || currentAsset.type() == AssetType.PREFAB;
        if (placeable && onPlace != null) {
            TextButton placeBtn = new TextButton("Place in Scene", skin, "primary");
            placeBtn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onPlace.accept(currentAsset);
                }
            });
            actionsRow.add(placeBtn).width(126f).height(BUTTON_H).padRight(4f);
        }
        if (placeable && onScatter != null) {
            TextButton scatterBtn = new TextButton("Scatter", skin, "flat");
            scatterBtn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onScatter.accept(currentAsset);
                }
            });
            actionsRow.add(scatterBtn).width(88f).height(BUTTON_H);
        }
    }

    private void rebuildInfo() {
        infoTable.clearChildren();
        if (currentAsset == null || currentDetails == null) {
            return;
        }
        addField("Name", currentDetails.assetName());
        addField("Path", currentDetails.path());
        addField("Category", currentDetails.category().getParent() != null
            ? currentDetails.category().getParent().getLabel() + " > " + currentDetails.category().getLabel()
            : currentDetails.category().getLabel());
        addField("Size", String.format(Locale.US, "%.1f KB", currentAsset.fileSizeBytes() / 1024.0));
        if (modelLoaded && modelPreview != null) {
            modelPreview.getBoundsSize(boundsSize);
            addField("Bounds", String.format(Locale.US, "%.2f x %.2f x %.2f", boundsSize.x, boundsSize.y, boundsSize.z));
            addField("Geometry", modelPreview.getTriangleCount() + " tris | "
                + modelPreview.getMaterialCount() + " mat | " + modelPreview.getTextureCount() + " tex");
        }
        addField("License", currentDetails.licenseId());
        if (!currentDetails.authors().isEmpty()) {
            addField("Author", String.join(", ", currentDetails.authors()));
        }
        if (!currentDetails.sourceUrl().isEmpty()) {
            addField("Source", currentDetails.sourceUrl());
        }
        addField("Rights", currentDetails.eligibilitySummary());
        addField("Runtime", currentDetails.runtimeSupportSummary());
    }

    private void addField(String key, String value) {
        Label lbl = new Label(key + ": " + value, skin, "muted");
        lbl.setWrap(true);
        infoTable.add(lbl).width(INFO_W).left().padBottom(1f).row();
    }

    private TextButton smallBtn(String text, Runnable action) {
        TextButton btn = new TextButton(text, skin, "flat");
        btn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        return btn;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (!disposed && previewDirty && modelLoaded && modelPreview != null && Gdx.gl != null) {
            renderPreviewOffscreen();
            previewDirty = false;
        }
    }

    private void renderPreviewOffscreen() {
        if (frameBuffer == null) {
            frameBuffer = new FrameBuffer(Pixmap.Format.RGBA8888, PREVIEW_W, PREVIEW_H, true);
            fboRegion = new TextureRegion(frameBuffer.getColorBufferTexture());
            fboRegion.flip(false, true);
        }
        boolean scissor = Gdx.gl.glIsEnabled(GL20.GL_SCISSOR_TEST);
        viewportBefore.clear();
        Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, viewportBefore);
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        frameBuffer.begin();
        try {
            modelPreview.render(PREVIEW_BG, PREVIEW_W, PREVIEW_H);
        } finally {
            frameBuffer.end();
            Gdx.gl.glViewport(viewportBefore.get(0), viewportBefore.get(1), viewportBefore.get(2), viewportBefore.get(3));
            if (scissor) {
                Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
            }
        }
        previewImage.setDrawable(new TextureRegionDrawable(fboRegion));
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (frameBuffer != null) {
            frameBuffer.dispose();
            frameBuffer = null;
        }
        if (modelPreview != null) {
            modelPreview.dispose();
            modelPreview = null;
        }
    }
}
