package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.GameModeProfile;
import io.github.ldev22live.gdxunity.editor.core.play.PlayAsChoices;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;

import java.util.List;
import java.util.Objects;

/**
 * The Test As drop-down (TD-118), beside Game Genre in World Settings: test the scene as its own genre and mode, or as another pair
 * its world can play ({@link PlayAsChoices}). Unlike Game Genre it works during Play: choosing then restarts Play on a fresh copy.
 * {@link #getSummaryLabel()} says what is tested, in which dimension and with which camera, and whether the scene's own camera already
 * matches; {@link #getBadge()} is the short form for the status bar.
 */
public class PlayAsSelector extends Table {
    /** The closed drop-down's width, as Game Genre's. */
    private static final float BOX_WIDTH = 190f;
    /** Width the summary wraps at, inside World Settings. */
    private static final float SUMMARY_WIDTH = 260f;

    private final EditorState editorState;
    private final PlayModeController play;
    private final GameGenres genres;
    private final Skin skin;
    private final SelectBox<PlayAsChoices.Choice> box;
    private final Label summary;
    private final Label badge;
    private boolean refreshing;

    public PlayAsSelector(EditorState editorState, PlayModeController play, Skin skin) {
        super(skin);
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.play = Objects.requireNonNull(play, "play cannot be null");
        this.skin = Objects.requireNonNull(skin, "skin cannot be null");
        this.genres = play.getProfileStep().getProfiles().getGenres();
        box = new SelectBox<>(skin);
        summary = new Label("", skin, "muted");
        summary.setWrap(true);
        badge = new Label("", skin, "muted");
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (refreshing) {
                    return;
                }
                PlayAsChoices.Choice chosen = box.getSelected();
                if (chosen != null) {
                    choose(chosen.playAs());
                }
            }
        });
        add(box).width(BOX_WIDTH);
        editorState.addListener(new EditorState.Listener() {
            @Override
            public void onActiveSceneChanged(Scene oldScene, Scene newScene) {
                refresh();
            }

            @Override
            public void onGameModeChanged(GameMode oldMode, GameMode newMode) {
                refresh();
            }

            @Override
            public void onGameGenreChanged(String oldGenre, String newGenre) {
                refresh();
            }

            @Override
            public void onPlayAsChanged(PlayAs oldPlayAs, PlayAs newPlayAs) {
                refresh();
            }
        });
        refresh();
    }

    /**
     * Tests the scene as {@code playAs}. Restarting Play replaces the scene the editor shows, so it runs on the next frame, outside the
     * drop-down's own event.
     */
    public void choose(PlayAs playAs) {
        Gdx.app.postRunnable(() -> {
            PlayAsChoices.choose(editorState, play, playAs);
            refresh();
        });
    }

    /** Rebuilds the entries for the scene's world, selects what it is tested as and updates the summary and the badge. */
    public void refresh() {
        refreshing = true;
        try {
            Scene scene = editorState.getActiveScene();
            if (scene == null) {
                box.setItems(new Array<>(PlayAsChoices.Choice.class));
                summary.setText("");
                badge.setText("");
                return;
            }
            GameMode world = GameModeProfile.resolve(scene);
            List<PlayAsChoices.Choice> choices = PlayAsChoices.choices(genres, scene.getGameGenre(), world, scene.getPlayAs());
            Array<PlayAsChoices.Choice> items = new Array<>(PlayAsChoices.Choice.class);
            choices.forEach(items::add);
            box.setItems(items);
            box.setSelected(PlayAsChoices.current(choices, scene.getPlayAs()));
            PlayAsChoices.Summary about = PlayAsChoices.summary(play.getProfileStep().getProfiles(), scene);
            summary.setText(summaryText(about));
            summary.setColor(skin.getColor(about.refusal().isEmpty() ? (about.cameraMatches() ? "text-secondary" : "warning") : "error"));
            badge.setText(badgeText(about));
            badge.setColor(skin.getColor(about.refusal().isEmpty() ? "text-secondary" : "warning"));
            invalidateHierarchy();
        } finally {
            refreshing = false;
        }
    }

    /** The World Settings lines: project, testing, dimension and camera, and a refusal or a camera difference when there is one. */
    public static String summaryText(PlayAsChoices.Summary about) {
        StringBuilder text = new StringBuilder()
            .append("Project: ").append(about.project())
            .append("\nTesting: ").append(about.testing())
            .append("\nDimension: ").append(about.dimension())
            .append("\nCamera: ").append(about.camera());
        if (!about.refusal().isEmpty()) {
            text.append("\nPlay refuses it: ").append(about.refusal());
        } else if (!about.cameraMatches()) {
            text.append("\nThe scene's camera has the other projection; Play changes only its copy.");
        }
        return text.toString();
    }

    /** The status bar's short form, e.g. "Testing: Action RPG · 3D". */
    public static String badgeText(PlayAsChoices.Summary about) {
        return "Testing: " + about.testing() + (about.refusal().isEmpty() ? "" : " (refused)");
    }

    /** The entry shown, for tests and the smoke check. */
    public PlayAsChoices.Choice getSelected() {
        return box.getSelected();
    }

    /** The lines under the drop-down; World Settings places them. */
    public Label getSummaryLabel() {
        return summary;
    }

    /** The status bar's label. */
    public Label getBadge() {
        return badge;
    }

    /** Width the summary label wraps at. */
    public static float summaryWidth() {
        return SUMMARY_WIDTH;
    }
}
