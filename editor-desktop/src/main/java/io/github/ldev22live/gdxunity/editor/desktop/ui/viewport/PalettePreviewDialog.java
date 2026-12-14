package io.github.ldev22live.gdxunity.editor.desktop.ui.viewport;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxRuntimeException;
import io.github.ldev22live.gdxunity.editor.core.project.ObjectPalette;
import io.github.ldev22live.gdxunity.editor.desktop.ui.timeline.CharacterPreviewWidget;
import io.github.ldev22live.gdxunity.engine.render.ModelPreview;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The larger preview of a Characters or Buildings palette tile before it is chosen (CART-006): the model drawn and turnable (drag) and
 * zoomable (wheel), its clips as buttons that play them, and what the palette knows about it (group, 2D/2.5D/3D, animated or static,
 * size, source and licence). <b>Place</b> arms it for placing, as choosing its tile does; <b>Cancel</b> closes the preview and changes
 * nothing. A model the renderer cannot load is not drawn with a stand-in: the preview says why instead.
 */
public final class PalettePreviewDialog extends Dialog {
    /** Size of the 3D view, in UI units. */
    private static final float VIEW_WIDTH = 340f;
    private static final float VIEW_HEIGHT = 260f;
    /** Width of the details beside the view. */
    private static final float INFO_WIDTH = 260f;
    private static final float CLIP_BUTTON_HEIGHT = 22f;
    private static final int CLIPS_PER_ROW = 4;
    private static final Color BACKGROUND = new Color(0.16f, 0.18f, 0.22f, 1f);
    /** The clips a character plays first, when it has them. */
    private static final List<String> FIRST_CLIPS = List.of("Idle", "idle");

    private final Runnable onPlace;
    private final List<TextButton> clipButtons = new ArrayList<>();
    private CharacterPreviewWidget view;
    private String loadError;

    /**
     * @param item       the tile's item; it must be placeable
     * @param sourceRoot the folder its files are in (the project or the built-in library)
     * @param onPlace    arms it for placing; run when Place is pressed
     */
    public PalettePreviewDialog(Skin skin, ObjectPalette.Item item, File sourceRoot, Runnable onPlace) {
        super("Preview: " + Objects.requireNonNull(item, "item cannot be null").label(), Objects.requireNonNull(skin, "skin cannot be null"));
        Objects.requireNonNull(sourceRoot, "sourceRoot cannot be null");
        this.onPlace = Objects.requireNonNull(onPlace, "onPlace cannot be null");
        if (!item.details().placeable()) {
            throw new IllegalArgumentException(item.label() + " cannot be placed: " + item.details().unsupported());
        }
        ObjectPalette.Details details = item.details();
        Table content = getContentTable();
        content.pad(6f);
        Table left = new Table(skin);
        left.top().left();
        ModelPreview model = load(sourceRoot, details.model());
        if (model != null) {
            view = new CharacterPreviewWidget(model, BACKGROUND, () -> { });
            left.add(view).size(VIEW_WIDTH, VIEW_HEIGHT).row();
            left.add(new Label("Drag to turn, wheel to zoom", skin, "muted")).left().padTop(2f).row();
            addClipButtons(skin, left, model);
        } else {
            Label why = new Label(loadError, skin);
            why.setWrap(true);
            left.add(why).width(VIEW_WIDTH).height(VIEW_HEIGHT).top().left();
        }
        content.add(left).top().padRight(8f);
        content.add(info(skin, item)).width(INFO_WIDTH).top().left();
        button("Cancel", false);
        button("Place", true);
        key(Input.Keys.ESCAPE, false);
    }

    /** The preview's error, or null when the model was loaded (for the testing aid and tests). */
    public String getLoadError() {
        return loadError;
    }

    /** The clip being played, or null for none (static model, or nothing loaded). */
    public String getPlayingClip() {
        return view == null ? null : view.getPreview().getAnimation();
    }

    /** Plays one of the model's clips, as its button does. */
    public void playClip(String clip) {
        if (view == null) {
            throw new IllegalStateException("Nothing is previewed: " + loadError);
        }
        view.getPreview().setAnimation(clip);
        for (TextButton button : clipButtons) {
            // No change event: the button's own listener is what called this
            button.setProgrammaticChangeEvents(false);
            button.setChecked(button.getText().toString().equals(clip));
            button.setProgrammaticChangeEvents(true);
        }
    }

    @Override
    protected void result(Object choice) {
        if (Boolean.TRUE.equals(choice)) {
            onPlace.run();
        }
    }

    @Override
    public boolean remove() {
        boolean removed = super.remove();
        if (view != null) {
            view.dispose(); // the widget owns its ModelPreview and frame buffer
            view = null;
        }
        return removed;
    }

    private ModelPreview load(File sourceRoot, String modelPath) {
        if (modelPath.isEmpty()) {
            loadError = "Nothing to preview: this prefab places no model";
            return null;
        }
        File file = new File(sourceRoot, modelPath);
        if (!file.isFile()) {
            loadError = "Cannot preview: " + modelPath + " is missing";
            return null;
        }
        ModelPreview preview = new ModelPreview();
        try {
            preview.loadFile(Gdx.files.absolute(file.getAbsolutePath()));
            preview.fitToBounds();
            return preview;
        } catch (IOException | GdxRuntimeException e) {
            preview.dispose();
            loadError = "The renderer cannot load " + modelPath + ": " + e.getMessage();
            return null;
        }
    }

    private void addClipButtons(Skin skin, Table into, ModelPreview model) {
        List<String> clips = model.animationNames();
        if (clips.isEmpty()) {
            into.add(new Label("Static: no animations", skin, "muted")).left().padTop(2f).row();
            return;
        }
        String first = clips.stream().filter(FIRST_CLIPS::contains).findFirst().orElse(clips.get(0));
        Table row = new Table(skin);
        row.left();
        ButtonGroup<TextButton> group = new ButtonGroup<>();
        group.setMinCheckCount(1);
        int column = 0;
        for (String clip : clips) {
            TextButton button = new TextButton(clip, skin, "flat");
            group.add(button);
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (button.isChecked()) {
                        playClip(clip);
                    }
                }
            });
            clipButtons.add(button);
            row.add(button).height(CLIP_BUTTON_HEIGHT).padRight(2f).padTop(2f);
            if (++column % CLIPS_PER_ROW == 0) {
                row.row();
            }
        }
        into.add(new Label("Animations (click to play):", skin, "muted")).left().padTop(4f).row();
        into.add(row).left().row();
        playClip(first);
    }

    private static Table info(Skin skin, ObjectPalette.Item item) {
        ObjectPalette.Details details = item.details();
        Table info = new Table(skin);
        info.top().left();
        info.defaults().left().padBottom(3f);
        line(info, skin, "Name", item.label());
        line(info, skin, "Group", details.group());
        line(info, skin, "Type", details.dimension().isEmpty() ? "—" : details.dimension());
        line(info, skin, "Animation", details.animated() ? "Animated: " + String.join(", ", details.animations()) : "Static");
        line(info, skin, "Size", details.sizeText().isEmpty() ? "Not known" : details.sizeText());
        line(info, skin, "Source and licence", item.licence());
        return info;
    }

    private static void line(Table info, Skin skin, String name, String value) {
        info.add(new Label(name, skin, "muted")).row();
        Label text = new Label(value, skin);
        text.setWrap(true);
        info.add(text).width(INFO_WIDTH).row();
    }
}
