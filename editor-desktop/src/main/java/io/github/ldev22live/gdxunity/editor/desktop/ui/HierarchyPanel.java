package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.action.EditorActionRegistry;
import io.github.ldev22live.gdxunity.editor.core.command.ChangeEntityActiveCommand;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.editor.desktop.ui.menu.ContextMenu;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.Transform;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Hierarchy panel displaying scene entities in a structured hierarchy tree.
 * Styled with clear parent-child indentation, selection highlights, and accessible controls.
 */
public class HierarchyPanel extends Table {
    /** How far each level of children is indented in the outline (UI-MD3), in UI units. */
    private static final float INDENT_PER_LEVEL = 16f;
    /** Text color of entities that belong to a prefab instance. */
    static final Color PREFAB_TEXT_COLOR = new Color(0.45f, 0.72f, 1f, 1f);
    private final EditorState editorState;
    private final Skin skin;

    private final Table listTable;
    private final ScrollPane scrollPane;
    /** Widest the outline's filter field grows to. */
    private static final float FILTER_MAX_WIDTH = 220f;
    /** Narrowest the outline's filter field gets. */
    private static final float FILTER_MIN_WIDTH = 80f;

    private final PanelHeader header;
    private String searchFilter = "";

    private final com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop dragAndDrop;

    private final EditorActionRegistry contextActions;
    private final List<String> contextActionIds;
    private final ContextMenu contextMenu;

    public HierarchyPanel(EditorState editorState, Skin skin) {
        this(editorState, skin, null, List.of());
    }

    /**
     * @param contextActions   actions offered in the right-click menu of an entity; may be null for no menu
     * @param contextActionIds ids of those actions, in menu order
     */
    public HierarchyPanel(EditorState editorState, Skin skin, EditorActionRegistry contextActions, List<String> contextActionIds) {
        super(skin);
        this.contextActions = contextActions;
        this.contextActionIds = List.copyOf(Objects.requireNonNull(contextActionIds, "contextActionIds cannot be null"));
        this.contextMenu = new ContextMenu(skin);
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.skin = Objects.requireNonNull(skin, "skin cannot be null");
        this.dragAndDrop = new com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop();
        this.dragAndDrop.setDragActorPosition(0, 0);

        setBackground("panel-bg");
        top().left();

        // 1. Header bar (UI-MD3 phase 2): "Outline", the entity count, the filter field, and Create, Duplicate and Delete as icons
        this.header = new PanelHeader(skin, "Outline");

        // Search/Filter box
        com.badlogic.gdx.scenes.scene2d.ui.TextField searchField = new com.badlogic.gdx.scenes.scene2d.ui.TextField("", skin);
        searchField.setMessageText("Filter entities...");
        searchField.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                searchFilter = searchField.getText().trim().toLowerCase();
                refresh();
            }
        });
        header.getMiddle().add(searchField).growX().maxWidth(FILTER_MAX_WIDTH).minWidth(FILTER_MIN_WIDTH).height(22).padRight(4);

        header.addAction("add", "Create entity", () -> editorState.createEntity("New Entity"));
        header.addAction("duplicate", "Duplicate selection", editorState::duplicateSelectedEntity);
        header.addAction("delete", "Delete selection", editorState::deleteSelectedEntity);

        add(header).growX().height(PanelHeader.HEIGHT).row();

        // 2. Scrollable list table
        this.listTable = new Table(skin);
        this.listTable.top().left();
        this.scrollPane = new ScrollPane(listTable, skin);
        this.scrollPane.setFadeScrollBars(false);
        add(scrollPane).grow().pad(4).row();

        // Root drop target on list background / scrollPane to allow unparenting to scene root
        this.dragAndDrop.addTarget(new com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Target(listTable) {
            @Override
            public boolean drag(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                                com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload,
                                float x, float y, int pointer) {
                if (payload == null || payload.getObject() == null) return false;
                UUID draggedId = (UUID) payload.getObject();
                Scene scene = editorState.getActiveScene();
                if (scene == null) return false;
                Entity dragged = scene.findEntityById(draggedId);
                // Valid if entity is currently parented (can be unparented to root)
                return dragged != null && dragged.getTransform().getParent() != null;
            }

            @Override
            public void reset(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                              com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload) {
            }

            @Override
            public void drop(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                             com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload,
                             float x, float y, int pointer) {
                if (payload != null && payload.getObject() instanceof UUID draggedId) {
                    editorState.reparentEntity(draggedId, null, false);
                }
            }
        });

        // Listen for editor state events
        editorState.addListener(new EditorState.Listener() {
            @Override
            public void onActiveSceneChanged(Scene oldScene, Scene newScene) {
                refresh();
            }

            @Override
            public void onSelectionChanged(UUID previousSelectedId, UUID newSelectedId) {
                refresh();
            }

            @Override
            public void onHierarchyModified() {
                refresh();
            }
        });

        refresh();
    }

    /** The panel's header bar (UI-MD3 phase 2): title, entity count, filter and icon actions. */
    public PanelHeader getHeader() {
        return header;
    }

    public void refresh() {
        dragAndDrop.clear();

        // Re-register listTable as root target after clear
        dragAndDrop.addTarget(new com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Target(listTable) {
            @Override
            public boolean drag(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                                com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload,
                                float x, float y, int pointer) {
                if (payload == null || payload.getObject() == null) return false;
                UUID draggedId = (UUID) payload.getObject();
                Scene scene = editorState.getActiveScene();
                if (scene == null) return false;
                Entity dragged = scene.findEntityById(draggedId);
                return dragged != null && dragged.getTransform().getParent() != null;
            }

            @Override
            public void reset(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                              com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload) {
            }

            @Override
            public void drop(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                             com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload,
                             float x, float y, int pointer) {
                if (payload != null && payload.getObject() instanceof UUID draggedId) {
                    editorState.reparentEntity(draggedId, null, false);
                }
            }
        });

        listTable.clear();

        Scene scene = editorState.getActiveScene();
        if (scene == null || scene.getEntityCount() == 0) {
            header.setCount(0);
            Label empty = new Label("(Scene is empty)", skin, "muted");
            listTable.add(empty).pad(12).left().row();
            return;
        }

        header.setCount(scene.getEntityCount());
        List<Entity> roots = scene.getRootEntities();
        for (Entity root : roots) {
            buildHierarchyRow(root, 0);
        }
    }

    private void buildHierarchyRow(Entity entity, int depth) {
        boolean matchesFilter = searchFilter.isEmpty() || entity.getName().toLowerCase().contains(searchFilter);
        if (!matchesFilter && depth == 0 && !hasMatchingDescendant(entity)) {
            return;
        }

        Table row = new Table(skin);
        row.left();

        // UI-MD3: a child is indented under its parent instead of drawn with ASCII guides
        float indent = depth * INDENT_PER_LEVEL;

        boolean isSelected = editorState.isSelected(entity.getId());
        boolean isPrimary = Objects.equals(editorState.getSelectedEntityId(), entity.getId());
        boolean activeInHierarchy = entity.isActiveInHierarchy();
        String labelText = entity.getName();

        // An eye: open while the entity is active, struck through while it is hidden (UI-MD3)
        ImageButton visibilityBtn = new ImageButton(skin, EditorSkinFactory.TOOL_STYLE_PREFIX
            + (entity.isActiveSelf() ? "visible" : "hidden"));
        visibilityBtn.addListener(new TextTooltip(entity.isActiveSelf() ? "Hide " + entity.getName() : "Show " + entity.getName(),
            skin));
        visibilityBtn.setColor(activeInHierarchy
            ? (skin.has("text-primary", Color.class) ? skin.getColor("text-primary") : Color.WHITE)
            : (skin.has("text-muted", Color.class) ? skin.getColor("text-muted") : new Color(0.55f, 0.55f, 0.58f, 1f)));
        visibilityBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!editorState.isPlayModeActive()) {
                    boolean nextActive = !entity.isActiveSelf();
                    editorState.executeCommand(new ChangeEntityActiveCommand(
                        editorState, entity.getId(), entity.isActiveSelf(), nextActive));
                    refresh();
                }
            }
        });

        TextButton itemBtn = new TextButton(labelText, skin, "flat");
        itemBtn.getLabel().setAlignment(com.badlogic.gdx.utils.Align.left);

        Color normalColor;
        Color accentColor = skin.has("accent", Color.class) ? skin.getColor("accent") : new Color(0.24f, 0.49f, 0.90f, 1f);
        Color accentActiveColor = skin.has("accent-active", Color.class) ? skin.getColor("accent-active") : new Color(0.35f, 0.60f, 0.85f, 1f);
        Color textMutedColor = skin.has("text-muted", Color.class) ? skin.getColor("text-muted") : new Color(0.55f, 0.55f, 0.58f, 1f);
        Color textPrimaryColor = skin.has("text-primary", Color.class) ? skin.getColor("text-primary") : Color.WHITE;

        if (isPrimary || isSelected) {
            // A selected row is drawn tonal (the flat style's checked look); its text stays readable on it
            normalColor = skin.has("on-secondary-container", Color.class) ? skin.getColor("on-secondary-container")
                : (isPrimary ? accentColor : accentActiveColor);
        } else if (!activeInHierarchy) {
            normalColor = textMutedColor;
        } else if (PrefabService.linkOf(entity) != null) {
            normalColor = PREFAB_TEXT_COLOR;
        } else {
            normalColor = textPrimaryColor;
        }
        itemBtn.setColor(normalColor);
        itemBtn.setProgrammaticChangeEvents(false);
        itemBtn.setChecked(isSelected);
        itemBtn.setProgrammaticChangeEvents(true);

        // Right-click: select the entity and open its context menu
        itemBtn.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (button != Input.Buttons.RIGHT || contextActions == null || getStage() == null) {
                    return false;
                }
                Vector2 menuPosition = itemBtn.localToStageCoordinates(new Vector2(x, y));
                if (!editorState.isSelected(entity.getId())) {
                    editorState.setSelectedEntity(entity);
                }
                contextMenu.show(getStage(), menuPosition.x, menuPosition.y, ContextMenu.itemsFor(contextActions, contextActionIds));
                return true;
            }
        });

        // Click selection listener
        itemBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                boolean shiftOrCtrl = com.badlogic.gdx.Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.SHIFT_LEFT)
                    || com.badlogic.gdx.Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.SHIFT_RIGHT)
                    || com.badlogic.gdx.Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.CONTROL_LEFT)
                    || com.badlogic.gdx.Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.CONTROL_RIGHT);

                if (shiftOrCtrl) {
                    if (editorState.isSelected(entity.getId())) {
                        editorState.removeSelectedEntityId(entity.getId());
                    } else {
                        editorState.addSelectedEntityId(entity.getId());
                    }
                } else {
                    editorState.setSelectedEntity(entity);
                }
            }
        });

        // Register drag source on entity button
        dragAndDrop.addSource(new com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source(itemBtn) {
            @Override
            public com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload dragStart(
                com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y, int pointer) {
                com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload =
                    new com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload();
                payload.setObject(entity.getId());

                // Visual drag feedback actor
                Label dragLabel = new Label(" Move: " + entity.getName(), skin, "default");
                dragLabel.setColor(new Color(0.4f, 0.8f, 1.0f, 0.9f));
                payload.setDragActor(dragLabel);

                Label validLabel = new Label(" Drop into: (Target)", skin, "default");
                validLabel.setColor(new Color(0.3f, 0.9f, 0.4f, 0.9f));
                payload.setValidDragActor(validLabel);

                Label invalidLabel = new Label(" Invalid Drop Target", skin, "default");
                invalidLabel.setColor(new Color(0.9f, 0.3f, 0.3f, 0.9f));
                payload.setInvalidDragActor(invalidLabel);

                return payload;
            }
        });

        // Register drop target on entity button
        dragAndDrop.addTarget(new com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Target(itemBtn) {
            @Override
            public boolean drag(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                                com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload,
                                float x, float y, int pointer) {
                if (payload == null || payload.getObject() == null) return false;
                UUID draggedId = (UUID) payload.getObject();
                // Cannot parent to self
                if (entity.getId().equals(draggedId)) {
                    itemBtn.setColor(0.8f, 0.3f, 0.3f, 1f);
                    return false;
                }

                Scene scene = editorState.getActiveScene();
                if (scene == null) return false;
                Entity draggedEntity = scene.findEntityById(draggedId);
                if (draggedEntity == null) return false;

                // Cannot parent to a descendant (cycle prevention)
                if (entity.getTransform().isDescendantOf(draggedEntity.getTransform())) {
                    itemBtn.setColor(0.8f, 0.3f, 0.3f, 1f);
                    return false;
                }

                // Cannot parent to current parent (no-op)
                Transform currentParent = draggedEntity.getTransform().getParent();
                if (currentParent != null && entity.getId().equals(currentParent.getEntity().getId())) {
                    return false;
                }

                // Valid target highlight
                itemBtn.setColor(0.2f, 0.8f, 0.4f, 1f);
                return true;
            }

            @Override
            public void reset(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                              com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload) {
                itemBtn.setColor(normalColor);
            }

            @Override
            public void drop(com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Source source,
                             com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop.Payload payload,
                             float x, float y, int pointer) {
                if (payload != null && payload.getObject() instanceof UUID draggedId) {
                    editorState.reparentEntity(draggedId, entity.getId(), false);
                }
            }
        });

        row.add(visibilityBtn).width(28).height(24).left().pad(1, 2 + indent, 1, 0);
        row.add(itemBtn).growX().height(24).left().pad(1, 2, 1, 2);
        listTable.add(row).growX().padBottom(1).row();

        // Recursive traversal for children
        List<Transform> children = entity.getTransform().getChildren();
        for (Transform childTransform : children) {
            buildHierarchyRow(childTransform.getEntity(), depth + 1);
        }
    }

    private boolean hasMatchingDescendant(Entity entity) {
        if (searchFilter.isEmpty()) return true;
        for (Transform childTransform : entity.getTransform().getChildren()) {
            Entity child = childTransform.getEntity();
            if (child.getName().toLowerCase().contains(searchFilter) || hasMatchingDescendant(child)) {
                return true;
            }
        }
        return false;
    }
}
