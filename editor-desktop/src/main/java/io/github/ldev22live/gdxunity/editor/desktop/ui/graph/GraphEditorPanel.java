package io.github.ldev22live.gdxunity.editor.desktop.ui.graph;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Disposable;
import io.github.ldev22live.gdxunity.editor.desktop.ui.MomentaryButtons;
import io.github.ldev22live.gdxunity.editor.desktop.ui.ScrollingBar;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.file.EditorDialogService;
import io.github.ldev22live.gdxunity.editor.desktop.ui.menu.ContextMenu;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphAssets;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphCommands;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphDocument;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphExamples;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphExecutionTrace;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphCodeGenerator;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphFunction;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphSourceEmbed;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphValidator;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphVariable;
import io.github.ldev22live.gdxunity.engine.visualscript.NodeRegistry;
import io.github.ldev22live.gdxunity.engine.visualscript.ValueType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The Graph tab (TD-029): a toolbar (New, Save, Undo, Redo, Add Variable, problem count) above the
 * {@link GraphCanvas}. Opening another graph saves the current one first, so edits are never lost.
 */
public class GraphEditorPanel extends Table implements Disposable {
    /** Width of the node palette beside the canvas (TD-069). */
    /** Space between the toolbar buttons; they have no edges, so a small gap reads as one line of text. */
    private static final float BUTTON_GAP = 14f;
    /** Height of a toolbar button and of a toolbar row. */
    private static final float BAR_BUTTON_HEIGHT = 24f;
    private static final float BAR_HEIGHT = 30f;
    /** Height of the row with the open graph's name, in the heading font. */
    private static final float TITLE_BAR_HEIGHT = 32f;
    /** Height of the buttons on the empty canvas. */
    private static final float EMPTY_BUTTON_HEIGHT = 28f;
    private static final float PALETTE_WIDTH = 280f;
    /** In a narrow centre column the palette takes this share of the width, but never less than {@link #PALETTE_MIN_WIDTH} (TD-077). */
    private static final float PALETTE_SHARE = 0.4f;
    private static final float PALETTE_MIN_WIDTH = 160f;
    private final Skin skin;
    private final EditorState editorState;
    private final GraphAssets assets;
    private final NodeRegistry registry;
    private final EditorDialogService dialogs;
    private final File importDirectory;
    private final Runnable onAssetsChanged;
    private final Supplier<String> refreshNodes;
    private final GraphCanvas canvas;
    private final NodePalette palette;
    private final Label titleLabel;
    private final Label problemsLabel;
    /** Leaves a function body for the graph itself (TD-070); only shown while a function is open. */
    private final TextButton mainGraphButton;
    /** The buttons that work on the open graph: disabled while none is open (E2E finding X1b). */
    private final List<TextButton> graphButtons = new ArrayList<>();
    /** Shown over the empty canvas: what to do when no graph is open (X1b). */
    private final Table emptyState;
    private final ContextMenu variableMenu;
    private final GraphDocument.Listener documentListener = d -> refresh();

    /**
     * @param dialogs          used to choose the script file to import
     * @param importDirectory  folder the import dialog opens in
     * @param onAssetsChanged called after a graph file is created, so the Content Browser can rescan
     * @param refreshNodes    reads the project's classes again for the method nodes (TD-060); returns a line for the status bar
     */
    public GraphEditorPanel(Skin skin, EditorState editorState, GraphAssets assets, NodeRegistry registry,
                            GraphExecutionTrace trace, EditorDialogService dialogs, File importDirectory, Runnable onAssetsChanged,
                            Supplier<String> refreshNodes) {
        super(skin);
        this.skin = Objects.requireNonNull(skin, "skin cannot be null");
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.assets = Objects.requireNonNull(assets, "assets cannot be null");
        this.registry = Objects.requireNonNull(registry, "registry cannot be null");
        this.dialogs = Objects.requireNonNull(dialogs, "dialogs cannot be null");
        this.importDirectory = Objects.requireNonNull(importDirectory, "importDirectory cannot be null");
        this.onAssetsChanged = Objects.requireNonNull(onAssetsChanged, "onAssetsChanged cannot be null");
        this.refreshNodes = Objects.requireNonNull(refreshNodes, "refreshNodes cannot be null");
        this.canvas = new GraphCanvas(skin, editorState, trace);
        this.variableMenu = new ContextMenu(skin);
        this.palette = new NodePalette(skin, () -> this.registry, canvas);
        setBackground("panel-bg");
        top().left();

        // Two rows, because one row of every button plus the title was wider than the centre of the editor, which made the whole
        // editor wider than the window (found in a frame, TD-076). The first row edits the graph, the second makes and finds code.
        Table bar = new Table(skin);
        bar.setBackground("subheader-bg");
        bar.left();
        Table assetBar = new Table(skin);
        assetBar.setBackground("subheader-bg");
        assetBar.left();
        titleLabel = new Label(GraphEditorHints.EMPTY_TITLE, skin, "title");
        // The title may be longer than the room it has: it is cut with an ellipsis instead of widening the toolbar
        titleLabel.setEllipsis(true);
        bar.add(button("New Graph", this::newGraph)).height(BAR_BUTTON_HEIGHT).padLeft(4).padRight(BUTTON_GAP);
        TextButton openGraph = MomentaryButtons.momentary(new TextButton("Open Graph...", skin, "flat"));
        openGraph.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showOpenGraphMenu(openGraph);
            }
        });
        bar.add(openGraph).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        bar.add(graphButton("Save", this::save)).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        bar.add(graphButton("Undo", () -> withDocument(GraphDocument::undo))).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        bar.add(graphButton("Redo", () -> withDocument(GraphDocument::redo))).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        TextButton addVariable = needsGraph(MomentaryButtons.momentary(new TextButton("Add Variable", skin, "flat")));
        addVariable.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showAddVariable(addVariable);
            }
        });
        bar.add(addVariable).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        bar.add(graphButton("Pure/Action", this::switchSelectedKind)).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        TextButton functions = needsGraph(MomentaryButtons.momentary(new TextButton("Functions", skin, "flat")));
        functions.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showSignatures(functions, true);
            }
        });
        bar.add(functions).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        TextButton events = needsGraph(MomentaryButtons.momentary(new TextButton("Events", skin, "flat")));
        events.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showSignatures(events, false);
            }
        });
        bar.add(events).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        mainGraphButton = button("Main Graph", () -> withDocument(GraphDocument::showMainGraph));
        mainGraphButton.setVisible(false);
        bar.add(mainGraphButton).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        bar.add().growX();
        // The graph's name on a row of its own, in the heading font, so it is neither small nor cut off by the buttons (X1b)
        Table titleBar = new Table(skin);
        titleBar.left();
        titleBar.add(titleLabel).padLeft(8).left().growX().minWidth(0);
        problemsLabel = new Label("", skin, "muted");
        problemsLabel.setEllipsis(true);
        titleBar.add(problemsLabel).padRight(8).right().minWidth(0);

        assetBar.add(graphButton("Generate Java", () -> generate(GraphCodeGenerator.Language.JAVA))).height(BAR_BUTTON_HEIGHT).padLeft(4).padRight(BUTTON_GAP);
        assetBar.add(graphButton("Generate Kotlin", () -> generate(GraphCodeGenerator.Language.KOTLIN))).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        assetBar.add(graphButton("Generate TypeScript", this::generateTypeScript)).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        assetBar.add(button("Import Script", this::importScript)).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        TextButton examples = MomentaryButtons.momentary(new TextButton("Examples", skin, "flat"));
        examples.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showExamples(examples);
            }
        });
        assetBar.add(examples).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        assetBar.add(button("Refresh Nodes", () -> { editorState.setStatusMessage("Method nodes: " + this.refreshNodes.get(), false); palette.refill(); })).height(BAR_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        assetBar.add().growX();
        add(ScrollingBar.around(bar, skin)).growX().minWidth(0).height(BAR_HEIGHT).row();
        add(ScrollingBar.around(assetBar, skin)).growX().minWidth(0).height(BAR_HEIGHT).row();
        add(titleBar).growX().minWidth(0).height(TITLE_BAR_HEIGHT).row();
        emptyState = emptyState(examples);
        Table body = new Table(skin);
        body.add(palette).width(Value.percentWidth(PALETTE_SHARE, body)).minWidth(PALETTE_MIN_WIDTH).maxWidth(PALETTE_WIDTH).growY();
        body.add(new Stack(canvas, emptyState)).grow();
        add(body).grow();
        refresh();
    }

    /**
     * The panel over the empty canvas (X1b): a heading, one line on what to do, and the three ways to get a graph. Only its buttons
     * take clicks.
     */
    private Table emptyState(TextButton examplesButton) {
        Table panel = new Table(skin);
        panel.center();
        panel.add(new Label(GraphEditorHints.EMPTY_TITLE, skin, "title")).padBottom(6).row();
        Label detail = new Label(GraphEditorHints.EMPTY_DETAIL, skin, "muted");
        panel.add(detail).padBottom(12).row();
        Table actions = new Table(skin);
        TextButton create = MomentaryButtons.momentary(new TextButton("New Graph", skin, "primary"));
        create.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                newGraph();
            }
        });
        TextButton open = MomentaryButtons.momentary(new TextButton("Open Graph...", skin, "flat"));
        open.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showOpenGraphMenu(open);
            }
        });
        TextButton examples = MomentaryButtons.momentary(new TextButton("Examples", skin, "flat"));
        examples.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showExamples(examples);
            }
        });
        actions.add(create).height(EMPTY_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        actions.add(open).height(EMPTY_BUTTON_HEIGHT).padRight(BUTTON_GAP);
        actions.add(examples).height(EMPTY_BUTTON_HEIGHT);
        panel.add(actions);
        return panel;
    }

    /** Types {@code text} into the node palette's search (a testing aid, TD-069). */
    public void searchPalette(String text) {
        palette.setSearch(text);
    }

    public GraphDocument getDocument() {
        return canvas.getDocument();
    }

    /** Opens the graph at {@code asset}, saving the graph currently open first. */
    public boolean open(AssetReference asset) {
        Objects.requireNonNull(asset, "asset cannot be null");
        if (!saveIfDirty()) {
            return false;
        }
        try {
            GraphDocument document = new GraphDocument(asset, assets.load(asset), registry);
            GraphDocument previous = canvas.getDocument();
            if (previous != null) {
                previous.removeListener(documentListener);
            }
            document.addListener(documentListener);
            canvas.setDocument(document);
            refresh();
            editorState.setStatusMessage("Opened graph " + asset.getPath(), false);
            return true;
        } catch (IOException | SceneSerializationException e) {
            editorState.setStatusMessage("Cannot open graph " + asset.getPath() + ": " + e.getMessage(), true);
            return false;
        }
    }

    /** Lists all {@code .graph} assets currently stored under this panel's project asset root. */
    public List<AssetReference> listProjectGraphs() {
        try {
            return assets.listGraphs();
        } catch (IOException e) {
            editorState.setStatusMessage("Cannot list project graphs: " + e.getMessage(), true);
            return List.of();
        }
    }

    /** Opens a file chooser or project graph list popup to load an existing {@code .graph} file. */
    private void showOpenGraphMenu(Actor anchor) {
        List<AssetReference> projectGraphs = listProjectGraphs();
        if (getStage() == null || projectGraphs.isEmpty()) {
            chooseGraphFromDialog();
            return;
        }
        Table list = new Table(skin);
        list.top().left();
        TextButton browseBtn = new TextButton("Browse .graph File...", skin, "primary");
        browseBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                variableMenu.close();
                chooseGraphFromDialog();
            }
        });
        list.add(browseBtn).left().growX().height(24).padBottom(6).row();
        for (AssetReference graphRef : projectGraphs) {
            TextButton item = new TextButton(graphRef.getPath(), skin, "flat");
            item.getLabel().setAlignment(com.badlogic.gdx.utils.Align.left);
            item.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    variableMenu.close();
                    open(graphRef);
                }
            });
            list.add(item).left().growX().height(22).padBottom(2).row();
        }
        ScrollPane scroll = new ScrollPane(list, skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        Table popup = new Table(skin);
        popup.add(scroll).width(340).maxHeight(360);
        Vector2 at = anchor.localToStageCoordinates(new Vector2(0f, 0f));
        variableMenu.showContent(getStage(), at.x, at.y, popup);
    }

    private void chooseGraphFromDialog() {
        File graphsDir = new File(importDirectory, GraphAssets.GRAPH_FOLDER);
        File startDir = graphsDir.isDirectory() ? graphsDir : importDirectory;
        dialogs.chooseOpenFile("Open visual script graph", startDir, "Visual Script Graphs (.graph)", "*.graph")
            .ifPresent(this::openGraphFile);
    }

    /** Opens an existing {@code .graph} file located inside the project root. */
    public boolean openGraphFile(File file) {
        Objects.requireNonNull(file, "file cannot be null");
        java.nio.file.Path rootPath = importDirectory.toPath().toAbsolutePath().normalize();
        java.nio.file.Path targetPath = file.toPath().toAbsolutePath().normalize();
        if (!targetPath.startsWith(rootPath)) {
            editorState.setStatusMessage("Graph file must be inside the current project folder: " + file, true);
            return false;
        }
        String relative = rootPath.relativize(targetPath).toString().replace('\\', '/');
        return open(new AssetReference(relative));
    }

    /** Creates a new graph asset named after the selected entity (or "Graph") and opens it. */
    public AssetReference newGraph() {
        String name = editorState.getSelectedEntity() != null ? editorState.getSelectedEntity().getName() : "Graph";
        try {
            AssetReference asset = assets.create(name);
            onAssetsChanged.run();
            open(asset);
            return asset;
        } catch (IOException e) {
            editorState.setStatusMessage("Cannot create graph: " + e.getMessage(), true);
            return null;
        }
    }

    public void save() {
        withDocument(document -> {
            try {
                document.save(assets);
                List<GraphValidator.Problem> problems = document.validate();
                editorState.setStatusMessage("Saved graph " + document.getAsset().getPath()
                    + (problems.isEmpty() ? "" : " (" + problems.size() + " problem(s): " + problems.get(0).message() + ")"),
                    !problems.isEmpty());
            } catch (IOException e) {
                editorState.setStatusMessage("Cannot save graph: " + e.getMessage(), true);
            }
        });
    }

    /**
     * Writes a Java or Kotlin script with the same behaviour as the open graph to {@code scripts/generated}, for
     * programmers who want to carry on in code (TD-044). The graph is saved first.
     */
    public void generate(GraphCodeGenerator.Language language) {
        withDocument(document -> {
            try {
                document.save(assets);
                AssetReference script = assets.exportScript(document.getGraph(), registry, language);
                onAssetsChanged.run();
                editorState.setStatusMessage("Generated " + script.getPath() + ": bind " + GraphCodeGenerator.PACKAGE + "."
                    + GraphCodeGenerator.className(document.getGraph()) + " with an Entity Script Binding", false);
            } catch (IllegalArgumentException e) {
                editorState.setStatusMessage("Cannot generate code: " + e.getMessage(), true);
            } catch (IOException e) {
                editorState.setStatusMessage("Cannot write the script: " + e.getMessage(), true);
            }
        });
    }

    /**
     * Writes a TypeScript script with the same behaviour as the open graph to {@code scripts/web}, to copy into the web
     * project (TD-045). The graph is saved first.
     */
    public void generateTypeScript() {
        withDocument(document -> {
            try {
                document.save(assets);
                AssetReference script = assets.exportTypeScript(document.getGraph(), registry);
                onAssetsChanged.run();
                editorState.setStatusMessage("Generated " + script.getPath() + ": copy it into the web project's src/scripts", false);
            } catch (IllegalArgumentException e) {
                editorState.setStatusMessage("Cannot generate code: " + e.getMessage(), true);
            } catch (IOException e) {
                editorState.setStatusMessage("Cannot write the script: " + e.getMessage(), true);
            }
        });
    }

    /**
     * Asks for a Java, Kotlin or TypeScript script that urGameForge generated (here or in the web editor) and opens the
     * graph embedded in it as a new graph asset (TD-045). Code edits made after generating are not read back.
     */
    public void importScript() {
        Optional<File> chosen = dialogs.chooseOpenFile("Import script", importDirectory,
            GraphEditorHints.IMPORT_FILTER, "*");
        chosen.ifPresent(this::importScript);
    }

    /** Imports the graph embedded in {@code script} and opens it; the status line says why it failed. */
    public boolean importScript(File script) {
        if (!saveIfDirty()) {
            return false;
        }
        try {
            GraphAssets.ImportResult imported = assets.importScriptChecked(script);
            AssetReference asset = imported.asset();
            onAssetsChanged.run();
            if (!open(asset)) {
                return false;
            }
            GraphSourceEmbed.Edit edit = imported.edit();
            editorState.setStatusMessage("Imported " + script.getName() + " as " + asset.getPath() + (edit == null ? ""
                : ". The code was edited after it was generated (first change at line " + edit.line() + ": " + edit.text()
                + "); edits to code are not read back, the graph is the one embedded"), edit != null);
            return true;
        } catch (IllegalArgumentException | SceneSerializationException e) {
            editorState.setStatusMessage("Cannot import " + script.getName() + ": " + e.getMessage(), true);
        } catch (IOException e) {
            editorState.setStatusMessage("Cannot read " + script.getName() + ": " + e.getMessage(), true);
        }
        return false;
    }

    /** Saves the open graph if it has changes; false when that failed. */
    public boolean saveIfDirty() {
        GraphDocument document = canvas.getDocument();
        if (document == null || !document.isDirty()) {
            return true;
        }
        try {
            document.save(assets);
            return true;
        } catch (IOException e) {
            editorState.setStatusMessage("Cannot save graph: " + e.getMessage(), true);
            return false;
        }
    }

    private void refresh() {
        GraphDocument document = canvas.getDocument();
        canvas.rebuild();
        boolean hasGraph = document != null;
        for (TextButton button : graphButtons) {
            button.setDisabled(!hasGraph);
        }
        emptyState.setVisible(!hasGraph);
        if (!hasGraph) {
            mainGraphButton.setVisible(false);
            titleLabel.setText(GraphEditorHints.EMPTY_TITLE);
            problemsLabel.setText("");
            return;
        }
        GraphFunction open = document.getOpenFunction();
        mainGraphButton.setVisible(open != null);
        titleLabel.setText((open != null ? "Function " + open.getName() + " of " : "") + document.getGraph().getName()
            + (document.isDirty() ? " *" : "") + "   " + document.getAsset().getPath());
        List<GraphValidator.Problem> problems = document.validate();
        problemsLabel.setText(problems.isEmpty() ? "No problems" : problems.size() + " problem(s): " + problems.get(0).message());
        problemsLabel.setColor(problems.isEmpty() ? skin.getColor("text-muted") : skin.getColor("error"));
    }

    private void showAddVariable(Actor anchor) {
        GraphDocument document = canvas.getDocument();
        if (document == null || getStage() == null) {
            editorState.setStatusMessage(GraphEditorHints.NEEDS_GRAPH, false);
            return;
        }
        Table popup = new Table(skin);
        TextField name = new TextField("", skin);
        name.setMessageText("Variable name");
        SelectBox<ValueType> type = new SelectBox<>(skin);
        type.setItems(ValueType.FLOAT, ValueType.INTEGER, ValueType.BOOLEAN, ValueType.STRING, ValueType.VECTOR3);
        TextButton add = new TextButton("Add", skin, "primary");
        add.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String text = name.getText().trim();
                if (text.isEmpty()) {
                    editorState.setStatusMessage("A variable needs a name", true);
                    return;
                }
                variableMenu.close();
                if (!document.execute(new GraphCommands.AddVariable(document.getGraph(), new GraphVariable(text, type.getSelected(), null)))) {
                    editorState.setStatusMessage("Variable " + text + " already exists", true);
                }
            }
        });
        popup.add(name).width(160).pad(4);
        popup.add(type).width(100).pad(4);
        popup.add(add).height(24).pad(4);
        Vector2 at = anchor.localToStageCoordinates(new Vector2(0f, 0f));
        variableMenu.showContent(getStage(), at.x, at.y, popup);
        getStage().setKeyboardFocus(name);
    }

    /** Opens the Functions or Events pop-up (TD-070): declare, edit and remove them, and add their parameters. */
    private void showSignatures(Actor anchor, boolean functions) {
        if (getStage() == null) {
            return;
        }
        if (canvas.getDocument() == null) {
            editorState.setStatusMessage(GraphEditorHints.NEEDS_GRAPH, false);
            return;
        }
        Runnable closeAndRefresh = () -> {
            variableMenu.close();
            refresh();
        };
        Consumer<String> error = message -> editorState.setStatusMessage(message, true);
        SignaturePopup popup = functions
            ? SignaturePopup.forFunctions(skin, canvas::getDocument, error, closeAndRefresh)
            : SignaturePopup.forEvents(skin, canvas::getDocument, error, closeAndRefresh);
        Vector2 at = anchor.localToStageCoordinates(new Vector2(0f, 0f));
        variableMenu.showContent(getStage(), at.x, at.y, popup.build());
        getStage().setKeyboardFocus(popup.nameField());
    }

    /** Lists the project's example graphs (TD-060): what each mirrors, covers and leaves out, and opens the one chosen. */
    private void showExamples(Actor anchor) {
        if (getStage() == null) {
            return;
        }
        List<GraphExamples.Example> examples;
        try {
            examples = GraphExamples.load(importDirectory);
        } catch (IOException | IllegalArgumentException e) {
            editorState.setStatusMessage("Cannot read the example list: " + e.getMessage(), true);
            return;
        }
        if (examples.isEmpty()) {
            editorState.setStatusMessage(GraphEditorHints.noExamples(GraphExamples.FILE), false);
            return;
        }
        Table list = new Table(skin);
        list.top().left();
        for (GraphExamples.Example example : examples) {
            TextButton open = new TextButton(example.title(), skin, "flat");
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    variableMenu.close();
                    open(example.asset());
                }
            });
            Label description = new Label("Mirrors " + example.mirrors() + "\nCovers: " + example.covers()
                + "\nLeft out: " + example.notCovered(), skin, "muted");
            description.setWrap(true);
            list.add(open).left().width(190).height(24).padTop(6).row();
            list.add(description).left().growX().width(560).padBottom(2).row();
        }
        ScrollPane scroll = new ScrollPane(list, skin);
        scroll.setFadeScrollBars(false);
        Table popup = new Table(skin);
        popup.add(scroll).width(600).height(420);
        Vector2 at = anchor.localToStageCoordinates(new Vector2(0f, 0f));
        variableMenu.showContent(getStage(), at.x, at.y, popup);
    }

    /** Switches the selected method nodes between Pure (read when a pin needs it) and Action (run once in the chain); one undo step each. */
    private void switchSelectedKind() {
        GraphDocument document = canvas.getDocument();
        if (document == null) {
            editorState.setStatusMessage(GraphEditorHints.NEEDS_GRAPH, false);
            return;
        }
        int switched = 0;
        for (String id : canvas.getSelectedNodeIds()) {
            if (GraphCommands.SwitchMethodKind.canSwitch(document.getViewGraph(), registry, id)
                && document.execute(new GraphCommands.SwitchMethodKind(document.getViewGraph(), registry, id))) {
                switched++;
            }
        }
        editorState.setStatusMessage(switched > 0 ? "Switched " + switched + " node(s) between Pure and Action"
            : "Select a Java method node that can be Pure or Action (a getter, say) first", switched == 0);
    }

    private void withDocument(Consumer<GraphDocument> action) {
        GraphDocument document = canvas.getDocument();
        if (document == null) {
            editorState.setStatusMessage(GraphEditorHints.NEEDS_GRAPH, false);
            return;
        }
        action.accept(document);
    }

    /** A toolbar button that works on the open graph: disabled while none is open. */
    private TextButton graphButton(String text, Runnable action) {
        return needsGraph(button(text, action));
    }

    private TextButton needsGraph(TextButton button) {
        graphButtons.add(button);
        return button;
    }

    private TextButton button(String text, Runnable action) {
        TextButton button = MomentaryButtons.momentary(new TextButton(text, skin, "flat"));
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        return button;
    }

    @Override
    public void dispose() {
        canvas.dispose();
    }
}
