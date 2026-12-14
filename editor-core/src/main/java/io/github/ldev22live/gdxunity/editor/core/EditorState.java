package io.github.ldev22live.gdxunity.editor.core;

import io.github.ldev22live.gdxunity.editor.core.gizmo.TransformSnapSettings;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.engine.core.io.AtomicFiles;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Authoritative state model for the editor.
 * Manages active scene, selected entity, tool mode, status messaging, and scene persistence.
 */
public class EditorState {
    public interface Listener {
        default void onActiveSceneChanged(Scene oldScene, Scene newScene) {}
        default void onSelectionChanged(UUID previousSelectedId, UUID newSelectedId) {}
        default void onMultiSelectionChanged(java.util.Set<UUID> previousSelection, java.util.Set<UUID> newSelection, UUID primarySelectedId) {}
        default void onToolModeChanged(ToolMode oldMode, ToolMode newMode) {}
        default void onViewportModeChanged(ViewportMode oldMode, ViewportMode newMode) {}
        /** The scene's game mode (2D, 2.5D, 3D) changed, or another scene with another mode became active. {@code oldMode} is null for the first scene. */
        default void onGameModeChanged(GameMode oldMode, GameMode newMode) {}
        /** The scene's genre id (TD-088) changed; either may be null for "none". */
        default void onGameGenreChanged(String oldGenre, String newGenre) {}
        /** What Play tests the active scene as changed (TD-118); null is "as the scene". */
        default void onPlayAsChanged(PlayAs oldPlayAs,
                                     PlayAs newPlayAs) {}
        default void onStatusMessage(String message, boolean isError) {}
        default void onHierarchyModified() {}
        default void onEntityTransformModified(Entity entity) {}
        default void onSelectedAssetChanged(io.github.ldev22live.gdxunity.engine.core.asset.AssetReference previousAsset, io.github.ldev22live.gdxunity.engine.core.asset.AssetReference newAsset) {}
    }

    private Scene activeScene;
    private final java.util.Set<UUID> selectedEntityIds = new java.util.LinkedHashSet<>();
    private UUID primarySelectedEntityId;
    private io.github.ldev22live.gdxunity.engine.core.asset.AssetReference selectedAsset;
    private ToolMode toolMode = ToolMode.SELECT;
    private ViewportMode viewportMode = ViewportMode.VIEW_2D;
    private boolean gridVisible = true;
    private final TransformSnapSettings snapSettings = new TransformSnapSettings();
    private String statusMessage = "Ready";
    private boolean statusIsError = false;

    private final SceneSerializer serializer;
    private io.github.ldev22live.gdxunity.engine.core.asset.AssetService assetService;
    private io.github.ldev22live.gdxunity.editor.core.scripting.ScriptManager scriptManager;
    private PrefabService prefabService;
    private final io.github.ldev22live.gdxunity.editor.core.command.CommandHistory commandHistory;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public EditorState() {
        this(new SceneSerializer(), null);
    }

    public EditorState(SceneSerializer serializer) {
        this(serializer, null);
    }

    public EditorState(SceneSerializer serializer, io.github.ldev22live.gdxunity.engine.core.asset.AssetService assetService) {
        this.serializer = Objects.requireNonNull(serializer, "serializer cannot be null");
        this.assetService = assetService;
        this.commandHistory = new io.github.ldev22live.gdxunity.editor.core.command.CommandHistory();
        this.activeScene = new Scene("Sample Scene");
    }

    public io.github.ldev22live.gdxunity.editor.core.scripting.ScriptManager getScriptManager() {
        return scriptManager;
    }

    public void setScriptManager(io.github.ldev22live.gdxunity.editor.core.scripting.ScriptManager scriptManager) {
        this.scriptManager = scriptManager;
    }

    /** Prefab support, or null when the editor runs without an asset folder (TD-027). */
    public PrefabService getPrefabService() {
        return prefabService;
    }

    public void setPrefabService(PrefabService prefabService) {
        this.prefabService = prefabService;
    }

    public io.github.ldev22live.gdxunity.editor.core.command.CommandHistory getCommandHistory() {
        return commandHistory;
    }

    public boolean executeCommand(io.github.ldev22live.gdxunity.editor.core.command.EditorCommand command) {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot modify scene during Play/Pause mode", true);
            return false;
        }
        return commandHistory.execute(command);
    }

    public boolean undo() {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot undo during Play/Pause mode", true);
            return false;
        }
        return commandHistory.undo();
    }

    public boolean redo() {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot redo during Play/Pause mode", true);
            return false;
        }
        return commandHistory.redo();
    }

    public io.github.ldev22live.gdxunity.engine.core.asset.AssetService getAssetService() {
        return assetService;
    }

    public void setAssetService(io.github.ldev22live.gdxunity.engine.core.asset.AssetService assetService) {
        this.assetService = assetService;
    }

    public io.github.ldev22live.gdxunity.engine.core.asset.AssetReference getSelectedAsset() {
        return selectedAsset;
    }

    public void setSelectedAsset(io.github.ldev22live.gdxunity.engine.core.asset.AssetReference newAsset) {
        if (!Objects.equals(this.selectedAsset, newAsset)) {
            io.github.ldev22live.gdxunity.engine.core.asset.AssetReference prev = this.selectedAsset;
            this.selectedAsset = newAsset;
            for (Listener l : listeners) {
                l.onSelectedAssetChanged(prev, newAsset);
            }
        }
    }

    public void addListener(Listener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeListener(Listener listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    public Scene getActiveScene() {
        return activeScene;
    }

    public void setActiveScene(Scene newScene) {
        switchActiveScene(newScene, true);
    }

    /**
     * Shows the Play copy of the scene, or the authored scene again on Stop, <b>keeping the undo history</b> (roadmap Appendix E3,
     * found by the M3c.5 journey test: Play used to clear it). Only {@code PlayModeController} calls this. It is safe because undo,
     * redo and new commands are refused while the game plays, and Stop brings back the very scene object the history's commands
     * were made on.
     */
    public void swapSceneForPlay(Scene scene) {
        switchActiveScene(Objects.requireNonNull(scene, "scene cannot be null"), false);
    }

    private void switchActiveScene(Scene newScene, boolean clearHistory) {
        if (this.activeScene == newScene) {
            return;
        }
        Scene oldScene = this.activeScene;
        GameMode oldGameMode = oldScene == null ? null : GameModeProfile.resolve(oldScene);
        this.activeScene = (newScene != null) ? newScene : new Scene("Untitled Scene");

        // Clear command history to prevent stale entity mutations across scene transitions (not for Play and Stop, see above)
        if (clearHistory) {
            this.commandHistory.clear();
        }

        // Clear selection or reconcile
        java.util.Set<UUID> oldSelection = new java.util.LinkedHashSet<>(this.selectedEntityIds);
        UUID oldSelected = this.primarySelectedEntityId;
        this.selectedEntityIds.clear();
        this.primarySelectedEntityId = null;

        for (Listener l : listeners) {
            l.onActiveSceneChanged(oldScene, this.activeScene);
            if (oldSelected != null) {
                l.onSelectionChanged(oldSelected, null);
            }
            if (!oldSelection.isEmpty()) {
                l.onMultiSelectionChanged(oldSelection, java.util.Collections.emptySet(), null);
            }
        }
        setStatusMessage("Switched to scene: " + this.activeScene.getName(), false);
        GameMode newGameMode = GameModeProfile.resolve(this.activeScene);
        if (!isPlayModeActive()) {
            // Play chooses its own view from the game camera (GameViewPlayModeExtension)
            setViewportMode(GameModeProfile.of(newGameMode).getViewport());
        }
        if (newGameMode != oldGameMode) {
            for (Listener l : listeners) {
                l.onGameModeChanged(oldGameMode, newGameMode);
            }
        }
    }

    /** The game mode of the active scene: the one saved with it, else inferred from its content. */
    public GameMode getGameMode() {
        return GameModeProfile.resolve(activeScene);
    }

    /**
     * Sets the active scene's game mode and switches the scene view to the one the mode uses. Not allowed during Play. Not an undo step: the mode
     * is a setting of the scene, like its name, and changing it removes nothing from the scene.
     */
    public void setGameMode(GameMode mode) {
        Objects.requireNonNull(mode, "mode cannot be null");
        if (isPlayModeActive()) {
            setStatusMessage("Cannot change the game mode during Play/Pause mode", true);
            return;
        }
        GameMode old = getGameMode();
        activeScene.setGameMode(mode);
        setViewportMode(GameModeProfile.of(mode).getViewport());
        if (old != mode) {
            setStatusMessage("Game mode: " + mode.getLabel(), false);
            for (Listener l : listeners) {
                l.onGameModeChanged(old, mode);
            }
        }
    }

    /** The id of the active scene's genre (TD-088), or null when none was chosen. */
    public String getGameGenre() {
        return activeScene == null ? null : activeScene.getGameGenre();
    }

    /**
     * Sets the active scene's genre id (TD-088); null means none. Not allowed during Play. Not an undo step, like the game mode: it is
     * a setting of the scene and changes nothing in it. Any id is accepted, also one whose pairs are only planned; Play refuses those
     * with the reason.
     *
     * @return false when nothing changed or the change was refused
     */
    public boolean setGameGenre(String genreId) {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot change the game genre during Play/Pause mode", true);
            return false;
        }
        if (activeScene == null) {
            return false;
        }
        String old = activeScene.getGameGenre();
        try {
            activeScene.setGameGenre(genreId);
        } catch (IllegalArgumentException e) {
            setStatusMessage(e.getMessage(), true);
            return false;
        }
        String now = activeScene.getGameGenre();
        if (Objects.equals(old, now)) {
            return false;
        }
        for (Listener l : listeners) {
            l.onGameGenreChanged(old, now);
        }
        return true;
    }

    /** What Play tests the active scene as (TD-118), or null for its own genre and game mode. */
    public PlayAs getPlayAs() {
        return activeScene == null ? null : activeScene.getPlayAs();
    }

    /**
     * Sets what Play tests the active scene as (TD-118); null plays it as its own genre and game mode. The scene's game mode, the
     * editor's view and the scene's content are not changed. Saved with the scene; not an undo step, like the genre. Refused during
     * Play, whose scene is the copy: {@code PlayAsChoices.choose} stops Play, sets it and starts Play again.
     *
     * @return false when nothing changed or the change was refused
     */
    public boolean setPlayAs(PlayAs playAs) {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot change Test As during Play/Pause mode", true);
            return false;
        }
        if (activeScene == null) {
            return false;
        }
        PlayAs old = activeScene.getPlayAs();
        if (Objects.equals(old, playAs)) {
            return false;
        }
        activeScene.setPlayAs(playAs);
        for (Listener l : listeners) {
            l.onPlayAsChanged(old, playAs);
        }
        return true;
    }

    public UUID getSelectedEntityId() {
        return primarySelectedEntityId;
    }

    public Entity getSelectedEntity() {
        if (primarySelectedEntityId == null || activeScene == null) {
            return null;
        }
        return activeScene.findEntityById(primarySelectedEntityId);
    }

    public void setSelectedEntity(Entity entity) {
        setSelectedEntityId(entity != null ? entity.getId() : null);
    }

    public void setSelectedEntityId(UUID entityId) {
        if (entityId == null) {
            clearSelection();
            return;
        }
        setSelectedEntityIds(java.util.Collections.singleton(entityId), entityId);
    }

    public java.util.Set<UUID> getSelectedEntityIds() {
        return java.util.Collections.unmodifiableSet(new java.util.LinkedHashSet<>(selectedEntityIds));
    }

    public boolean isSelected(UUID entityId) {
        return entityId != null && selectedEntityIds.contains(entityId);
    }

    public boolean addSelectedEntityId(UUID entityId) {
        if (entityId == null || activeScene == null || activeScene.findEntityById(entityId) == null) {
            return false;
        }
        if (selectedEntityIds.contains(entityId)) {
            return false;
        }
        java.util.Set<UUID> prev = new java.util.LinkedHashSet<>(selectedEntityIds);
        UUID prevPrimary = primarySelectedEntityId;

        selectedEntityIds.add(entityId);
        if (primarySelectedEntityId == null) {
            primarySelectedEntityId = entityId;
        }

        notifySelectionChanged(prev, prevPrimary);
        return true;
    }

    public boolean removeSelectedEntityId(UUID entityId) {
        if (entityId == null || !selectedEntityIds.contains(entityId)) {
            return false;
        }
        java.util.Set<UUID> prev = new java.util.LinkedHashSet<>(selectedEntityIds);
        UUID prevPrimary = primarySelectedEntityId;

        selectedEntityIds.remove(entityId);
        if (Objects.equals(primarySelectedEntityId, entityId)) {
            primarySelectedEntityId = selectedEntityIds.isEmpty() ? null : selectedEntityIds.iterator().next();
        }

        notifySelectionChanged(prev, prevPrimary);
        return true;
    }

    public void setSelectedEntityIds(java.util.Collection<UUID> entityIds, UUID primaryId) {
        java.util.Set<UUID> validated = new java.util.LinkedHashSet<>();
        if (entityIds != null && activeScene != null) {
            for (UUID id : entityIds) {
                if (id != null && activeScene.findEntityById(id) != null) {
                    validated.add(id);
                }
            }
        }

        UUID newPrimary = null;
        if (primaryId != null && validated.contains(primaryId)) {
            newPrimary = primaryId;
        } else if (!validated.isEmpty()) {
            newPrimary = validated.iterator().next();
        }

        if (this.selectedEntityIds.equals(validated) && Objects.equals(this.primarySelectedEntityId, newPrimary)) {
            return;
        }

        java.util.Set<UUID> prev = new java.util.LinkedHashSet<>(this.selectedEntityIds);
        UUID prevPrimary = this.primarySelectedEntityId;

        this.selectedEntityIds.clear();
        this.selectedEntityIds.addAll(validated);
        this.primarySelectedEntityId = newPrimary;

        notifySelectionChanged(prev, prevPrimary);
    }

    private void notifySelectionChanged(java.util.Set<UUID> prevSelection, UUID prevPrimary) {
        java.util.Set<UUID> unmodifiableCurrent = java.util.Collections.unmodifiableSet(new java.util.LinkedHashSet<>(selectedEntityIds));
        java.util.Set<UUID> unmodifiablePrev = java.util.Collections.unmodifiableSet(prevSelection);
        for (Listener l : listeners) {
            if (!Objects.equals(prevPrimary, this.primarySelectedEntityId)) {
                l.onSelectionChanged(prevPrimary, this.primarySelectedEntityId);
            }
            l.onMultiSelectionChanged(unmodifiablePrev, unmodifiableCurrent, this.primarySelectedEntityId);
        }
    }

    public void clearSelection() {
        if (selectedEntityIds.isEmpty() && primarySelectedEntityId == null) {
            return;
        }
        java.util.Set<UUID> prev = new java.util.LinkedHashSet<>(selectedEntityIds);
        UUID prevPrimary = primarySelectedEntityId;

        selectedEntityIds.clear();
        primarySelectedEntityId = null;

        notifySelectionChanged(prev, prevPrimary);
    }

    public ToolMode getToolMode() {
        return toolMode;
    }

    public void setToolMode(ToolMode newMode) {
        Objects.requireNonNull(newMode, "toolMode cannot be null");
        if (this.toolMode != newMode) {
            ToolMode old = this.toolMode;
            this.toolMode = newMode;
            for (Listener l : listeners) {
                l.onToolModeChanged(old, this.toolMode);
            }
        }
    }

    public ViewportMode getViewportMode() {
        return viewportMode;
    }

    public void setViewportMode(ViewportMode newMode) {
        Objects.requireNonNull(newMode, "viewportMode cannot be null");
        if (this.viewportMode != newMode) {
            ViewportMode old = this.viewportMode;
            this.viewportMode = newMode;
            for (Listener l : listeners) {
                l.onViewportModeChanged(old, this.viewportMode);
            }
        }
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public boolean isStatusError() {
        return statusIsError;
    }

    public void setStatusMessage(String message, boolean isError) {
        this.statusMessage = (message != null) ? message : "";
        this.statusIsError = isError;
        for (Listener l : listeners) {
            l.onStatusMessage(this.statusMessage, isError);
        }
    }

    private io.github.ldev22live.gdxunity.editor.core.play.PlayModeController playModeController;

    // --- Scene Editing Operations ---

    public void setPlayModeController(io.github.ldev22live.gdxunity.editor.core.play.PlayModeController playModeController) {
        this.playModeController = playModeController;
    }

    public io.github.ldev22live.gdxunity.editor.core.play.PlayModeController getPlayModeController() {
        return playModeController;
    }

    public boolean isPlayModeActive() {
        return playModeController != null && !playModeController.isStopped();
    }

    public Entity createEntity(String name) {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot create entity during Play/Pause mode", true);
            return null;
        }
        if (activeScene == null) {
            return null;
        }
        io.github.ldev22live.gdxunity.editor.core.command.CreateEntityCommand cmd =
            new io.github.ldev22live.gdxunity.editor.core.command.CreateEntityCommand(this, name);
        boolean success = executeCommand(cmd);
        return success ? cmd.getCreatedEntity() : null;
    }

    public boolean deleteSelectedEntity() {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot delete entity during Play/Pause mode", true);
            return false;
        }
        Entity selected = getSelectedEntity();
        if (selected == null || activeScene == null) {
            return false;
        }
        io.github.ldev22live.gdxunity.editor.core.command.DeleteEntityCommand cmd =
            new io.github.ldev22live.gdxunity.editor.core.command.DeleteEntityCommand(this, selected.getId());
        return executeCommand(cmd);
    }

    /** The entity clipboard: Copy fills it, Paste creates new entities from it (roadmap A03). */
    private final io.github.ldev22live.gdxunity.editor.core.command.EntityClipboard clipboard =
        new io.github.ldev22live.gdxunity.editor.core.command.EntityClipboard();

    /** The entity clipboard. */
    public io.github.ldev22live.gdxunity.editor.core.command.EntityClipboard getClipboard() {
        return clipboard;
    }

    /** Copies the selected entities to the clipboard; returns how many were copied (0 with nothing selected or during Play). */
    public int copySelectedEntities() {
        if (isPlayModeActive() || activeScene == null) {
            setStatusMessage("Cannot copy during Play/Pause mode", true);
            return 0;
        }
        java.util.List<Entity> entities = new java.util.ArrayList<>();
        for (UUID id : selectedEntityIds) {
            Entity entity = activeScene.findEntityById(id);
            if (entity != null) {
                entities.add(entity);
            }
        }
        if (entities.isEmpty()) {
            setStatusMessage("No GameObject selected to copy", true);
            return 0;
        }
        int copied = clipboard.copy(entities, getSerializer());
        setStatusMessage(copied == 1 ? "Copied: " + entities.get(0).getName() : "Copied " + copied + " entities", false);
        return copied;
    }

    /** Pastes the clipboard as new entities (one undo step) and selects them; returns them, or an empty list when nothing was pasted. */
    public java.util.List<Entity> pasteEntities() {
        io.github.ldev22live.gdxunity.editor.core.command.PasteEntitiesCommand cmd =
            new io.github.ldev22live.gdxunity.editor.core.command.PasteEntitiesCommand(this, clipboard);
        return executeCommand(cmd) ? cmd.getPasted() : java.util.List.of();
    }

    public Entity duplicateSelectedEntity() {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot duplicate entity during Play/Pause mode", true);
            return null;
        }
        Entity selected = getSelectedEntity();
        if (selected == null || activeScene == null) {
            setStatusMessage("No GameObject selected to duplicate", true);
            return null;
        }
        io.github.ldev22live.gdxunity.editor.core.command.DuplicateEntityCommand cmd =
            new io.github.ldev22live.gdxunity.editor.core.command.DuplicateEntityCommand(this, selected.getId());
        boolean success = executeCommand(cmd);
        return success ? cmd.getDuplicatedEntity() : null;
    }

    public boolean reparentEntity(UUID entityId, UUID newParentId, boolean preserveWorldTransform) {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot reparent entity during Play/Pause mode", true);
            return false;
        }
        if (entityId == null || activeScene == null) {
            return false;
        }
        io.github.ldev22live.gdxunity.editor.core.command.ReparentEntityCommand cmd =
            new io.github.ldev22live.gdxunity.editor.core.command.ReparentEntityCommand(this, entityId, newParentId, preserveWorldTransform);
        return executeCommand(cmd);
    }

    public boolean reparentEntity(UUID entityId, UUID newParentId) {
        return reparentEntity(entityId, newParentId, false);
    }

    public void notifyHierarchyModified() {
        // Reconcile selection if selected entity was removed
        if (activeScene == null) {
            clearSelection();
        } else {
            java.util.List<UUID> toRemove = new java.util.ArrayList<>();
            for (UUID id : selectedEntityIds) {
                if (activeScene.findEntityById(id) == null) {
                    toRemove.add(id);
                }
            }
            if (!toRemove.isEmpty()) {
                java.util.Set<UUID> remaining = new java.util.LinkedHashSet<>(selectedEntityIds);
                remaining.removeAll(toRemove);
                UUID newPrimary = remaining.contains(primarySelectedEntityId) ? primarySelectedEntityId : (remaining.isEmpty() ? null : remaining.iterator().next());
                setSelectedEntityIds(remaining, newPrimary);
            }
        }
        for (Listener l : listeners) {
            l.onHierarchyModified();
        }
    }

    public void notifyEntityTransformModified(Entity entity) {
        if (entity != null) {
            for (Listener l : listeners) {
                l.onEntityTransformModified(entity);
            }
        }
    }

    // --- Scene Persistence ---

    public void newScene(String sceneName) {
        newScene(sceneName, null);
    }

    /** A new empty scene of the given game mode (null: none chosen yet, inferred from content, so 2D while empty). */
    public void newScene(String sceneName, GameMode mode) {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot create new scene during Play/Pause mode", true);
            return;
        }
        Scene fresh = new Scene(sceneName != null ? sceneName : "New Scene");
        fresh.setGameMode(mode);
        setActiveScene(fresh);
        setStatusMessage("Created new scene: " + fresh.getName(), false);
    }

    public void saveSceneToFile(File file) throws IOException {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot save scene during Play/Pause mode", true);
            throw new IllegalStateException("Cannot save scene while in Play/Pause mode");
        }
        Objects.requireNonNull(file, "file cannot be null");
        if (activeScene == null) {
            throw new IllegalStateException("No active scene to save");
        }

        String json = sceneJsonForSave();
        // Replaced in one move (V10): a crash or full disk during Save leaves the previous scene file whole
        AtomicFiles.writeString(file.toPath(), json);
        setStatusMessage("Saved scene to: " + file.getName(), false);
    }

    /**
     * The active scene's file text as Save writes it (prefab overrides stored first), without writing it: a project store
     * (TD-106) writes it as part of a revision.
     *
     * @throws IllegalStateException during Play, or with no active scene
     */
    public String sceneJsonForSave() {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot save scene during Play/Pause mode", true);
            throw new IllegalStateException("Cannot save scene while in Play/Pause mode");
        }
        if (activeScene == null) {
            throw new IllegalStateException("No active scene to save");
        }
        if (prefabService != null) {
            prefabService.storeOverrides(activeScene);
        }
        return serializer.toJson(activeScene);
    }

    public void loadSceneFromFile(File file) throws IOException {
        if (isPlayModeActive()) {
            setStatusMessage("Cannot load scene during Play/Pause mode", true);
            throw new IllegalStateException("Cannot load scene while in Play/Pause mode");
        }
        Objects.requireNonNull(file, "file cannot be null");
        if (!file.exists()) {
            setStatusMessage("File not found: " + file.getPath(), true);
            throw new IOException("File does not exist: " + file.getPath());
        }

        String json = Files.readString(file.toPath());
        Scene loaded = serializer.fromJson(json);
        List<String> prefabProblems = prefabService != null ? prefabService.syncScene(loaded) : List.of();
        setActiveScene(loaded);
        if (prefabProblems.isEmpty()) {
            setStatusMessage("Loaded scene from: " + file.getName(), false);
        } else {
            setStatusMessage("Loaded " + file.getName() + "; " + prefabProblems.size()
                + " prefab instance(s) not updated: " + String.join("; ", prefabProblems), true);
        }
    }

    public SceneSerializer getSerializer() {
        return serializer;
    }

    /** Whether the scene viewport reference grid is visible (independent of {@link #getSnapSettings()}, V02). */
    public boolean isGridVisible() {
        return gridVisible;
    }

    /** Shows or hides the scene viewport reference grid without affecting transform snapping (V02). */
    public void setGridVisible(boolean gridVisible) {
        this.gridVisible = gridVisible;
    }

    /** Toggles viewport grid visibility and returns the new state (independent of snapping, V02). */
    public boolean toggleGridVisible() {
        this.gridVisible = !this.gridVisible;
        return this.gridVisible;
    }

    /** Authoritative transform and placement snapping settings, independent of {@link #isGridVisible()} (V02). */
    public TransformSnapSettings getSnapSettings() {
        return snapSettings;
    }
}
