package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.ldev22live.gdxunity.editor.core.log.EditorLog;
import io.github.ldev22live.gdxunity.editor.core.log.EditorLog.Severity;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Output Log panel: editor, script and Play-mode messages with a severity filter.
 */
public class OutputLogPanel extends Table {

    /** Only the newest entries are laid out, to keep rebuilding cheap. */
    private static final int MAX_VISIBLE_ENTRIES = 400;
    /** The severity filters, as chips in this order. */
    private static final List<Severity> FILTERS = List.of(Severity.INFO, Severity.WARNING, Severity.ERROR);
    /** Height of a filter chip. */
    private static final float CHIP_HEIGHT = 22f;
    /** Space before each filter chip. */
    private static final float CHIP_GAP = 4f;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final EditorLog log;
    private final Skin skin;
    private final Table listTable;
    private final ScrollPane scrollPane;
    private final PanelHeader header;
    private Severity minimumSeverity = Severity.INFO;
    private boolean refreshPending;

    public OutputLogPanel(EditorLog log, Skin skin) {
        super(skin);
        this.log = Objects.requireNonNull(log, "log cannot be null");
        this.skin = Objects.requireNonNull(skin, "skin cannot be null");
        setBackground("panel-bg");
        top().left();

        // The shared header bar (UI-MD3 phase 2): the count, the severity filter as chips (the chosen one is lit) and Clear as an icon;
        // the Console tab already names the panel
        header = new PanelHeader(skin, "");
        ButtonGroup<TextButton> filters = new ButtonGroup<>();
        filters.setMinCheckCount(1);
        filters.setMaxCheckCount(1);
        header.getMiddle().add(new Table()).expandX();
        for (Severity severity : FILTERS) {
            TextButton chip = filterChip(severity);
            filters.add(chip);
            header.getMiddle().add(chip).height(CHIP_HEIGHT).padLeft(CHIP_GAP);
        }
        filters.getButtons().first().setChecked(true);
        header.addAction("delete", "Clear the console", log::clear);
        add(header).growX().height(PanelHeader.HEIGHT).row();

        listTable = new Table(skin);
        listTable.top().left();
        scrollPane = new ScrollPane(listTable, skin);
        scrollPane.setFadeScrollBars(false);
        add(scrollPane).grow().pad(4);

        // Log changes can come from background threads (e.g. the AI assistant); rebuild on the render thread
        log.addListener(changed -> scheduleRefresh());
        refresh();
    }

    /** A filter chip; checking it shows {@code severity} and worse. */
    private TextButton filterChip(Severity severity) {
        TextButton chip = new TextButton(filterLabel(severity), skin, "chip");
        chip.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                // Not on the first check while building, which only shows the default (INFO) the list is about to be made with
                if (chip.isChecked() && minimumSeverity != severity) {
                    minimumSeverity = severity;
                    refresh();
                }
            }
        });
        return chip;
    }

    /** The chip text for a minimum severity: "All", "Warnings" or "Errors". */
    static String filterLabel(Severity severity) {
        return switch (Objects.requireNonNull(severity, "severity cannot be null")) {
            case INFO -> "All";
            case WARNING -> "Warnings";
            case ERROR -> "Errors";
        };
    }

    /** The panel's header bar (UI-MD3 phase 2). */
    public PanelHeader getHeader() {
        return header;
    }

    /** The lowest severity shown. */
    public Severity getMinimumSeverity() {
        return minimumSeverity;
    }

    private void scheduleRefresh() {
        if (Gdx.app == null) {
            refresh();
            return;
        }
        if (!refreshPending) {
            refreshPending = true;
            Gdx.app.postRunnable(() -> {
                refreshPending = false;
                refresh();
            });
        }
    }

    private void refresh() {
        List<EditorLog.Entry> entries = log.getEntries(minimumSeverity);
        header.setCountText(entries.size() + " message" + (entries.size() == 1 ? "" : "s"));
        listTable.clear();
        int start = Math.max(0, entries.size() - MAX_VISIBLE_ENTRIES);
        for (int i = start; i < entries.size(); i++) {
            EditorLog.Entry entry = entries.get(i);
            String text = TIME_FORMAT.format(entry.time()) + "  [" + entry.source() + "]  " + entry.message();
            Label line = new Label(text, skin, styleFor(entry.severity()));
            line.setWrap(true);
            listTable.add(line).growX().left().padLeft(4).padBottom(1).row();
        }
        scrollPane.layout();
        scrollPane.setScrollPercentY(1f);
    }

    private static String styleFor(Severity severity) {
        return switch (severity) {
            case ERROR -> "error";
            case WARNING -> "warning";
            case INFO -> "default";
        };
    }
}
