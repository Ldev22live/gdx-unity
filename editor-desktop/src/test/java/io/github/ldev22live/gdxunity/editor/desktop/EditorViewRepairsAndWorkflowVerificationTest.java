package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.command.ChangeEntityActiveCommand;
import io.github.ldev22live.gdxunity.editor.core.command.ChangeTransformCommand;
import io.github.ldev22live.gdxunity.editor.core.command.CreateEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.DeleteEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.RenameEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.gizmo.TransformSnapshot;
import io.github.ldev22live.gdxunity.editor.core.picking.ViewportPicker;
import io.github.ldev22live.gdxunity.editor.core.prefab.PrefabService;
import io.github.ldev22live.gdxunity.editor.core.project.ObjectPalette;
import io.github.ldev22live.gdxunity.editor.core.project.StarterPalette;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportCoordinates3D;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportInteraction;
import io.github.ldev22live.gdxunity.editor.core.workspace.EditorDrawers;
import io.github.ldev22live.gdxunity.editor.core.workspace.PanelLayout;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorldShell;
import io.github.ldev22live.gdxunity.editor.terrain.LevelSession;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainAssets;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainSession;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainViewportInteraction;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphAssets;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphCommands;
import io.github.ldev22live.gdxunity.editor.visualscript.GraphDocument;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.desktop.GameComponentSerializers;
import io.github.ldev22live.gdxunity.engine.render.camera.PerspectiveCamera3D;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.CharacterController3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.TerrainCollider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayerComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.SpawnPointComponent;
import io.github.ldev22live.gdxunity.engine.scene.prefab.PrefabInstanceComponent;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainIO;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import io.github.ldev22live.gdxunity.engine.visualscript.BuiltInNodes;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphLink;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphNode;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphVariable;
import io.github.ldev22live.gdxunity.engine.visualscript.NodeRegistry;
import io.github.ldev22live.gdxunity.engine.visualscript.PinDef;
import io.github.ldev22live.gdxunity.engine.visualscript.ValueType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end verification of Fixes A, B, and C plus actual editing workflows across Terrain, Objects,
 * Buildings, Characters, Layers, and Scripts in an isolated disposable project without touching
 * {@code animation-samples-3d.json}.
 */
class EditorViewRepairsAndWorkflowVerificationTest {
    private static final File ASSETS = new File("../assets");
    private static final File ANIMATION_SAMPLES_3D = new File("../assets/samples/animation-samples-3d.json");
    private static final File LEVEL_PALETTE_SRC = new File(
        "src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/LevelPalette.java");
    private static final File GRAPH_EDITOR_SRC = new File(
        "src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/graph/GraphEditorPanel.java");
    private static final File HIERARCHY_PANEL_SRC = new File(
        "src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/HierarchyPanel.java");
    private static final File EDITOR_APP_SRC = new File(
        "src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java");

    @BeforeAll
    static void initNatives() {
        GdxNativesLoader.load();
    }

    private static EditorState createConfiguredEditor(File projectRoot) {
        EditorState state = new EditorState();
        GameComponentSerializers.registerAll(state.getSerializer().getRegistry());
        state.setPrefabService(new PrefabService(state, projectRoot));
        return state;
    }

    private static void copySubtree(Path sourceDir, Path targetDir) throws IOException {
        if (!Files.isDirectory(sourceDir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(sourceDir)) {
            for (Path src : walk.toList()) {
                Path rel = sourceDir.relativize(src);
                Path dst = targetDir.resolve(rel);
                if (Files.isDirectory(src)) {
                    Files.createDirectories(dst);
                } else {
                    Files.createDirectories(dst.getParent());
                    Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static File createDisposableProject(Path tempRoot) throws IOException {
        Path project = tempRoot.resolve("disposable-verification-project");
        Files.createDirectories(project);
        copySubtree(ASSETS.toPath().resolve("prefabs"), project.resolve("prefabs"));
        copySubtree(ASSETS.toPath().resolve("licenses"), project.resolve("licenses"));
        copySubtree(ASSETS.toPath().resolve("graphs"), project.resolve("graphs"));
        // As a new project: the library-only prefabs (PP-4) are offered from the built-in library, never copied in up front
        for (String libraryOnly : StarterPalette.libraryOnly(ASSETS)) {
            Files.deleteIfExists(project.resolve(libraryOnly));
        }
        return project.toFile();
    }

    private static ViewportInteraction noopViewportInteraction() {
        return new ViewportInteraction() {
            @Override
            public boolean touchDown(float localX, float localY, float panelWidth, float panelHeight, int button, int modifiers) {
                return false;
            }

            @Override
            public boolean touchDragged(float localX, float localY, float panelWidth, float panelHeight) {
                return false;
            }

            @Override
            public boolean touchUp(int button) {
                return false;
            }

            @Override
            public boolean scrolled(float amountY) {
                return false;
            }

            @Override
            public Vector3 worldPointAt(float localX, float localY, float panelWidth, float panelHeight) {
                return new Vector3();
            }
        };
    }

    @Test
    void shouldPreserveTD112DisabledAssistantAndWireFixAViewportFixBScriptsAndFixCEmptyGround() throws IOException {
        String levelPaletteSource = Files.readString(LEVEL_PALETTE_SRC.toPath(), StandardCharsets.UTF_8);
        String graphEditorSource = Files.readString(GRAPH_EDITOR_SRC.toPath(), StandardCharsets.UTF_8);
        String hierarchySource = Files.readString(HIERARCHY_PANEL_SRC.toPath(), StandardCharsets.UTF_8);
        String appSource = Files.readString(EDITOR_APP_SRC.toPath(), StandardCharsets.UTF_8);

        // TD-112 preserved: AI Assistant stays honestly disabled
        assertTrue(appSource.contains("disabledTab.setDisabled(true)")
            && appSource.contains("WorldShell.AI_ASSISTANT_DISABLED_REASON"),
            "TD-112 requires AI Assistant tab to remain honestly disabled");

        // Fix A: EditorApplication delegates viewport_layout.json loading to ViewportLayout.loadOrMigrate
        assertTrue(appSource.contains("ViewportLayout.loadOrMigrate(viewportLayoutFile.toPath())"),
            "EditorApplication uses safe one-time viewport configuration migration");

        // Fix B: Scripts tab opens visual scripting while Console stays independently accessible on the status bar
        assertTrue(appSource.contains("public void toggleScriptsWorkspace()")
            && appSource.contains("Workspace.TAB_VISUAL_SCRIPTING"),
            "Scripts tab navigates to Visual Scripting graph editor");
        assertTrue(graphEditorSource.contains("new TextButton(\"Open Graph...\""),
            "GraphEditorPanel exposes Open Graph... toolbar action");
        PanelLayout layout = new PanelLayout(WorldShell.studioFirstRunLayout());
        assertFalse(layout.isConsoleShown());
        layout.toggleConsole();
        assertTrue(layout.isConsoleShown(), "Console remains independently toggleable via PanelLayout");
        assertTrue(EditorDrawers.tabs().stream().anyMatch(d -> "Scripts".equals(d.label())
            && EditorDrawers.TOGGLE_SCRIPTS.equals(d.actionId())));
        assertTrue(EditorDrawers.docked().stream().anyMatch(d -> "Console".equals(d.label())
            && PanelLayout.TOGGLE_CONSOLE.equals(d.actionId())));

        // Fix C: Direct New Level empty-state card in Terrain workspace without opening Map & Ground Options
        assertTrue(levelPaletteSource.contains("No ground in this level yet")
            && levelPaletteSource.contains("emptyNewLevelButton = button(\"New Level\", \"primary\", this::createLevelFromEmptyState)")
            && levelPaletteSource.contains("public boolean isEmptyGroundPromptShown()"),
            "LevelPalette surfaces New Level directly in the Terrain empty state");

        // Layers: direct visibility toggle button per row in HierarchyPanel
        assertTrue(hierarchySource.contains("new ChangeEntityActiveCommand("),
            "HierarchyPanel provides direct undoable visibility toggling per layer/entity row");
    }

    @Test
    void shouldExecuteTerrainWorkflowCreateRaiseLowerSmoothFlattenPaintAndSaveReopen(@TempDir Path temp) throws IOException {
        byte[] untouchedSample = Files.readAllBytes(ANIMATION_SAMPLES_3D.toPath());
        File projectDir = createDisposableProject(temp);
        EditorState editor = createConfiguredEditor(projectDir);
        Scene scene = new Scene("Terrain Verification Scene");
        scene.setGameMode(GameMode.MODE_3D);
        editor.setActiveScene(scene);

        TerrainLibrary library = new TerrainLibrary(AssetSource.directory(projectDir));
        TerrainSession terrainSession = new TerrainSession(library);
        LevelSession levelSession = new LevelSession(editor, terrainSession, projectDir);
        levelSession.setActive(true);
        levelSession.setFocus(LevelSession.Focus.TERRAIN);

        assertNull(levelSession.findGround(), "Scene starts with no ground");

        // 1. Create level & ground (Terrain local space is centered on 0, 0 across [-sizeX/2 .. +sizeX/2])
        Entity ground = levelSession.createLevel(Surface.GRASS, TerrainAssets.MapSize.SMALL);
        assertNotNull(ground, "New Level must create Level Ground entity");
        assertNotNull(ground.getComponent(TerrainComponent.class));
        assertNotNull(ground.getComponent(TerrainCollider3DComponent.class));
        String terrainRelPath = ground.getComponent(TerrainComponent.class).getTerrainPath();
        File terrainFile = new File(projectDir, terrainRelPath);
        assertTrue(terrainFile.isFile(), "Terrain asset written to project: " + terrainRelPath);

        Terrain terrain = levelSession.findTerrain();
        assertNotNull(terrain);
        assertTrue(terrain.getSizeX() > 0f && terrain.getSizeZ() > 0f);
        float centerX = 0f;
        float centerZ = 0f;
        float baseHeight = terrain.heightAt(centerX, centerZ);

        // Configure overhead 3D camera aimed straight at the terrain center for real raycast strokes
        PerspectiveCamera3D camera = new PerspectiveCamera3D(60f, 800f, 600f, 1f, 20000f);
        camera.setPosition(centerX, 1200f, centerZ + 200f);
        camera.setUp(Vector3.Y);
        camera.lookAt(centerX, 0f, centerZ);
        camera.update();
        TerrainViewportInteraction interaction = new TerrainViewportInteraction(
            editor, terrainSession, camera, noopViewportInteraction());

        // 2. Raise terrain at center
        levelSession.setTool(LevelSession.Tool.RAISE);
        terrainSession.getBrush().setRadius(320f);
        terrainSession.getBrush().setStrength(0.85f);
        terrainSession.getBrush().setFalloff(0.5f);
        assertTrue(interaction.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0));
        interaction.touchDragged(410f, 305f, 800f, 600f);
        assertTrue(interaction.touchUp(Input.Buttons.LEFT));
        float raisedHeight = terrain.heightAt(centerX, centerZ);
        assertTrue(raisedHeight > baseHeight + 5f,
            "Raise brush must elevate terrain height (was " + baseHeight + ", now " + raisedHeight + ")");

        // 3. Lower terrain at an offset spot
        PerspectiveCamera3D eastCam = new PerspectiveCamera3D(60f, 800f, 600f, 1f, 20000f);
        float basinX = 500f;
        float basinZ = 0f;
        eastCam.setPosition(basinX, 1200f, basinZ + 200f);
        eastCam.setUp(Vector3.Y);
        eastCam.lookAt(basinX, 0f, basinZ);
        eastCam.update();
        TerrainViewportInteraction eastInteraction = new TerrainViewportInteraction(
            editor, terrainSession, eastCam, noopViewportInteraction());
        float beforeLower = terrain.heightAt(basinX, basinZ);
        levelSession.setTool(LevelSession.Tool.LOWER);
        assertTrue(eastInteraction.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0));
        assertTrue(eastInteraction.touchUp(Input.Buttons.LEFT));
        float loweredHeight = terrain.heightAt(basinX, basinZ);
        assertTrue(loweredHeight < beforeLower - 5f,
            "Lower brush must depress terrain height (was " + beforeLower + ", now " + loweredHeight + ")");

        // 4. Smooth the raised peak
        levelSession.setTool(LevelSession.Tool.SMOOTH);
        terrainSession.getBrush().setRadius(400f);
        terrainSession.getBrush().setStrength(1.0f);
        assertTrue(interaction.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0));
        assertTrue(interaction.touchUp(Input.Buttons.LEFT));
        float smoothedPeak = terrain.heightAt(centerX, centerZ);
        assertTrue(smoothedPeak < raisedHeight && smoothedPeak > baseHeight,
            "Smooth brush softens peak toward neighbours (" + smoothedPeak + " vs peak " + raisedHeight + ")");

        // 5. Flatten a plateau around a target sample point
        float plateauX = -500f;
        float plateauZ = -400f;
        PerspectiveCamera3D westCam = new PerspectiveCamera3D(60f, 800f, 600f, 1f, 20000f);
        westCam.setPosition(plateauX, 1200f, plateauZ + 200f);
        westCam.setUp(Vector3.Y);
        westCam.lookAt(plateauX, 0f, plateauZ);
        westCam.update();
        TerrainViewportInteraction westInteraction = new TerrainViewportInteraction(
            editor, terrainSession, westCam, noopViewportInteraction());
        levelSession.setTool(LevelSession.Tool.RAISE);
        terrainSession.getBrush().setRadius(240f);
        assertTrue(westInteraction.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0));
        assertTrue(westInteraction.touchUp(Input.Buttons.LEFT));
        float plateauTarget = terrain.heightAt(plateauX, plateauZ);
        float neighbourBeforeFlatten = terrain.heightAt(plateauX + 180f, plateauZ);
        levelSession.setTool(LevelSession.Tool.FLATTEN);
        terrainSession.getBrush().setRadius(360f);
        terrainSession.getBrush().setStrength(1.0f);
        terrainSession.getBrush().setFalloff(0.0f);
        assertTrue(westInteraction.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0));
        westInteraction.touchDragged(460f, 300f, 800f, 600f);
        assertTrue(westInteraction.touchUp(Input.Buttons.LEFT));
        float neighbourAfterFlatten = terrain.heightAt(plateauX + 180f, plateauZ);
        assertTrue(Math.abs(plateauTarget - neighbourAfterFlatten) < Math.abs(plateauTarget - neighbourBeforeFlatten),
            "Flatten brings surrounding vertices closer to sampled height");

        // 6. Paint terrain materials (DIRT at center)
        levelSession.setTool(LevelSession.Tool.PAINT);
        levelSession.setPaintSurface(Surface.DIRT);
        terrainSession.getBrush().setRadius(360f);
        terrainSession.getBrush().setStrength(1.0f);
        assertTrue(interaction.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0));
        assertTrue(interaction.touchUp(Input.Buttons.LEFT));
        assertTrue(terrain.hasWeights(), "Soft material painting populates terrain splat weights");
        int centerVx = terrain.getResolutionX() / 2;
        int centerVz = terrain.getResolutionZ() / 2;
        int dirtWeight = terrain.getLayerWeight(centerVx, centerVz, Surface.DIRT);
        assertTrue(dirtWeight > 60, "Painted DIRT layer weight at brush center must increase (" + dirtWeight + "/255)");

        // 7. Save scene + terrain and reopen in a brand-new EditorState and TerrainLibrary
        File sceneFile = new File(projectDir, "scenes/terrain-verified.json");
        Files.createDirectories(sceneFile.getParentFile().toPath());
        Files.writeString(terrainFile.toPath(), TerrainIO.toJson(terrain), StandardCharsets.UTF_8);
        editor.saveSceneToFile(sceneFile);

        EditorState reopenedEditor = createConfiguredEditor(projectDir);
        reopenedEditor.loadSceneFromFile(sceneFile);
        TerrainLibrary reopenedLibrary = new TerrainLibrary(AssetSource.directory(projectDir));
        Entity reopenedGround = reopenedEditor.getActiveScene().findEntityByName("Level Ground");
        assertNotNull(reopenedGround);
        Terrain reopenedTerrain = reopenedLibrary.get(reopenedGround.getComponent(TerrainComponent.class).getTerrainPath());
        assertNotNull(reopenedTerrain);
        assertEquals(smoothedPeak, reopenedTerrain.heightAt(centerX, centerZ), 1e-3f, "Sculpted peak height survives save/reopen");
        assertEquals(loweredHeight, reopenedTerrain.heightAt(basinX, basinZ), 1e-3f, "Lowered basin height survives save/reopen");
        assertEquals(dirtWeight, reopenedTerrain.getLayerWeight(centerVx, centerVz, Surface.DIRT),
            "Painted DIRT material weight survives save/reopen");

        assertArrayEquals(untouchedSample, Files.readAllBytes(ANIMATION_SAMPLES_3D.toPath()),
            "Original animation-samples-3d.json must never be modified");
    }

    @Test
    void shouldExecuteObjectsBuildingsCharactersAndLayersWorkflowsAndPersistAcrossReopen(@TempDir Path temp) throws IOException {
        File projectDir = createDisposableProject(temp);
        EditorState editor = createConfiguredEditor(projectDir);
        Scene scene = new Scene("World Authoring Verification Scene");
        scene.setGameMode(GameMode.MODE_3D);
        editor.setActiveScene(scene);

        TerrainLibrary library = new TerrainLibrary(AssetSource.directory(projectDir));
        TerrainSession terrainSession = new TerrainSession(library);
        LevelSession levelSession = new LevelSession(editor, terrainSession, projectDir);
        levelSession.setActive(true);
        Entity ground = levelSession.createLevel(Surface.GRASS, TerrainAssets.MapSize.SMALL);
        assertNotNull(ground);
        Terrain terrain = levelSession.findTerrain();
        float cx = 0f;
        float cz = 0f;

        // --- Objects workflow ---
        levelSession.setFocus(LevelSession.Focus.OBJECTS);
        List<String> objectPaths = levelSession.listObjects();
        assertEquals(9, objectPaths.size(), "Objects view offers 9 starter CC0 prefabs");
        List<ObjectPalette.Item> describedObjects = ObjectPalette.describe(projectDir, objectPaths);
        assertEquals(9, describedObjects.size());
        assertTrue(describedObjects.stream().allMatch(i -> !i.licence().isBlank()), "Every object item carries licence provenance");

        levelSession.setTool(LevelSession.Tool.PLACE);
        levelSession.setObjectPath("prefabs/level/CC0 Oak Tree.prefab");
        Entity oakTree = levelSession.placeObject(cx - 200f, terrain.heightAt(cx - 200f, cz), cz);
        assertNotNull(oakTree, "Placed CC0 Oak Tree on terrain");
        PrefabInstanceComponent oakLink = PrefabService.linkOf(oakTree);
        assertNotNull(oakLink);
        assertEquals("prefabs/level/CC0 Oak Tree.prefab", oakLink.getPrefabPath());

        // Select, Move, Rotate, Scale with single-step undoable ChangeTransformCommand
        editor.setSelectedEntity(oakTree);
        assertEquals(oakTree.getId(), editor.getSelectedEntityId());
        TransformSnapshot beforeTransform = TransformSnapshot.capture(oakTree.getTransform());
        oakTree.getTransform().setLocalPosition(cx - 150f, 12f, cz + 80f);
        oakTree.getTransform().setLocalRotation(new Quaternion().setEulerAngles(45f, 0f, 0f));
        oakTree.getTransform().setLocalScale(1.5f, 1.8f, 1.5f);
        TransformSnapshot afterTransform = TransformSnapshot.capture(oakTree.getTransform());
        assertTrue(editor.executeCommand(
            new ChangeTransformCommand(editor, oakTree.getId(), beforeTransform, afterTransform, "Transform Oak Tree")));
        assertTrue(editor.getCommandHistory().undo());
        assertEquals(beforeTransform.localPosition().x, oakTree.getTransform().getLocalPosition().x, 1e-3f);
        assertTrue(editor.getCommandHistory().redo());
        assertEquals(1.8f, oakTree.getTransform().getLocalScale().y, 1e-3f);

        // Place second object and delete it
        levelSession.setObjectPath("prefabs/level/CC0 Rock.prefab");
        Entity tempRock = levelSession.placeObject(cx + 220f, terrain.heightAt(cx + 220f, cz), cz);
        assertNotNull(tempRock);
        UUID rockId = tempRock.getId();
        assertTrue(editor.executeCommand(new DeleteEntityCommand(editor, rockId)));
        assertNull(scene.findEntityById(rockId), "Deleted object is removed from scene");

        // --- Buildings workflow ---
        levelSession.setFocus(LevelSession.Focus.BUILDINGS);
        List<String> buildingPaths = levelSession.listObjects();
        assertEquals(List.of(
            "prefabs/buildings/CC0 House.prefab",
            "prefabs/buildings/Cottage.prefab",
            "prefabs/buildings/Watchtower.prefab"), buildingPaths);
        assertTrue(LevelSession.Focus.BUILDINGS.offers(LevelSession.Tool.PLACE));
        assertTrue(LevelSession.Focus.BUILDINGS.offers(LevelSession.Tool.ERASE));
        assertFalse(LevelSession.Focus.BUILDINGS.offers(LevelSession.Tool.SCATTER), "Buildings intentionally exclude Scatter");

        levelSession.setObjectPath("prefabs/buildings/Cottage.prefab");
        Entity cottage = levelSession.placeObject(cx - 400f, terrain.heightAt(cx - 400f, cz - 300f), cz - 300f);
        assertNotNull(cottage);
        assertEquals(cottage.getId(), editor.getSelectedEntityId(), "Placed building is automatically selected for transforming");

        levelSession.setObjectPath("prefabs/buildings/Watchtower.prefab");
        Entity tower = levelSession.placeObject(cx + 450f, terrain.heightAt(cx + 450f, cz - 300f), cz - 300f);
        assertNotNull(tower);
        UUID towerId = tower.getId();
        assertTrue(levelSession.eraseObjectNear(cx + 450f, cz - 300f), "Buildings Erase tool removes Watchtower");
        assertNull(scene.findEntityById(towerId));

        // --- Characters workflow ---
        levelSession.setFocus(LevelSession.Focus.CHARACTERS);
        List<String> characterPaths = levelSession.listObjects();
        assertEquals(List.of(
            "prefabs/characters/Player.prefab",
            "prefabs/characters/Spawn Point.prefab"), characterPaths);
        assertTrue(LevelSession.Focus.CHARACTERS.offers(LevelSession.Tool.PLACE));
        assertFalse(LevelSession.Focus.CHARACTERS.offers(LevelSession.Tool.ERASE));

        levelSession.setObjectPath("prefabs/characters/Spawn Point.prefab");
        Entity spawn = levelSession.placeObject(cx, terrain.heightAt(cx, cz + 250f), cz + 250f);
        assertNotNull(spawn);
        assertNotNull(spawn.getComponent(SpawnPointComponent.class));

        levelSession.setObjectPath("prefabs/characters/Player.prefab");
        float groundYAtPlayer = terrain.heightAt(cx + 80f, cz + 250f);
        Entity player = levelSession.placeObject(cx + 80f, groundYAtPlayer, cz + 250f);
        assertNotNull(player);
        assertNotNull(player.getComponent(PlayerComponent.class));
        assertNotNull(player.getComponent(CharacterController3DComponent.class));
        assertTrue(player.getTransform().getWorldPosition().y > groundYAtPlayer,
            "Placed character capsule is elevated above ground so it stands cleanly");
        Entity duplicatePlayer = levelSession.placeObject(cx + 160f, groundYAtPlayer, cz + 250f);
        assertNull(duplicatePlayer, "Second Player placement is cleanly refused with status explanation");

        // --- Layers workflow ---
        CreateEntityCommand createLayerA = new CreateEntityCommand(editor, "New Layer", null, List.of());
        CreateEntityCommand createLayerB = new CreateEntityCommand(editor, "Architecture Layer", null, List.of());
        assertTrue(editor.executeCommand(createLayerA));
        assertTrue(editor.executeCommand(createLayerB));
        Entity foliageLayer = createLayerA.getCreatedEntity();
        Entity archLayer = createLayerB.getCreatedEntity();

        // Rename layer
        assertTrue(editor.executeCommand(new RenameEntityCommand(editor, foliageLayer.getId(), "New Layer", "Foliage Layer")));
        assertEquals("Foliage Layer", foliageLayer.getName());

        // Move objects into and between layers
        editor.reparentEntity(oakTree.getId(), archLayer.getId(), false);
        assertEquals(archLayer.getTransform(), oakTree.getTransform().getParent());
        editor.reparentEntity(oakTree.getId(), foliageLayer.getId(), false);
        assertEquals(foliageLayer.getTransform(), oakTree.getTransform().getParent(), "Moved Oak Tree between layers");
        editor.reparentEntity(cottage.getId(), archLayer.getId(), false);
        assertEquals(archLayer.getTransform(), cottage.getTransform().getParent());

        // Add a pickable 3D primitive marker inside Foliage Layer at a clear spot to verify ViewportPicker respects layer visibility
        Entity marker = scene.createEntity("Layer Marker");
        marker.getTransform().setLocalPosition(900f, 80f, 900f);
        MeshPrimitiveComponent markerMesh = new MeshPrimitiveComponent();
        markerMesh.setSize(100f, 100f, 100f);
        marker.addComponent(markerMesh);
        editor.reparentEntity(marker.getId(), foliageLayer.getId(), false);

        PerspectiveCamera3D pickCam = new PerspectiveCamera3D(60f, 400f, 300f, 1f, 5000f);
        pickCam.setPosition(900f, 80f, 1200f);
        pickCam.setUp(Vector3.Y);
        pickCam.lookAt(900f, 80f, 900f);
        pickCam.update();
        Entity pickedWhileVisible = ViewportPicker.pickEntity3D(scene,
            ViewportCoordinates3D.panelToRay(200f, 150f, 400f, 300f, pickCam.getGdxCamera()));
        assertNotNull(pickedWhileVisible, "Object inside visible layer is pickable");
        assertEquals(marker.getId(), pickedWhileVisible.getId());

        // Hide Foliage Layer -> all child objects become inactive in hierarchy and unpickable
        assertTrue(editor.executeCommand(new ChangeEntityActiveCommand(editor, foliageLayer.getId(), true, false)));
        assertFalse(foliageLayer.isActiveSelf());
        assertFalse(oakTree.isActiveInHierarchy(), "Hiding parent layer hides Oak Tree in hierarchy");
        assertFalse(marker.isActiveInHierarchy(), "Hiding parent layer hides Layer Marker in hierarchy");
        assertNull(ViewportPicker.pickEntity3D(scene,
            ViewportCoordinates3D.panelToRay(200f, 150f, 400f, 300f, pickCam.getGdxCamera())),
            "Hidden layer objects are ignored by 3D viewport picking");

        // Show Foliage Layer again, and hide Architecture Layer before saving to prove persistence of both states
        assertTrue(editor.executeCommand(new ChangeEntityActiveCommand(editor, foliageLayer.getId(), false, true)));
        assertTrue(oakTree.isActiveInHierarchy());
        assertTrue(editor.executeCommand(new ChangeEntityActiveCommand(editor, archLayer.getId(), true, false)));
        assertFalse(cottage.isActiveInHierarchy());

        // Save and reopen scene
        File savedSceneFile = new File(projectDir, "scenes/world-authoring-verified.json");
        Files.createDirectories(savedSceneFile.toPath().getParent());
        editor.saveSceneToFile(savedSceneFile);

        EditorState reopened = createConfiguredEditor(projectDir);
        reopened.loadSceneFromFile(savedSceneFile);
        Scene reloadedScene = reopened.getActiveScene();

        Entity reloadedFoliage = reloadedScene.findEntityById(foliageLayer.getId());
        Entity reloadedArch = reloadedScene.findEntityById(archLayer.getId());
        Entity reloadedOak = reloadedScene.findEntityById(oakTree.getId());
        Entity reloadedCottage = reloadedScene.findEntityById(cottage.getId());
        Entity reloadedPlayer = reloadedScene.findEntityById(player.getId());
        Entity reloadedSpawn = reloadedScene.findEntityById(spawn.getId());

        assertNotNull(reloadedFoliage);
        assertEquals("Foliage Layer", reloadedFoliage.getName(), "Renamed layer persists");
        assertTrue(reloadedFoliage.isActiveSelf());
        assertEquals(reloadedFoliage.getTransform(), reloadedOak.getTransform().getParent(), "Layer membership persists");
        assertTrue(reloadedOak.isActiveInHierarchy());
        assertEquals(1.8f, reloadedOak.getTransform().getLocalScale().y, 1e-3f, "Transformed scale persists");
        assertNull(reloadedScene.findEntityById(rockId), "Deleted object stays deleted");
        assertNull(reloadedScene.findEntityById(towerId), "Erased building stays deleted");

        assertNotNull(reloadedArch);
        assertFalse(reloadedArch.isActiveSelf(), "Hidden layer state persists across save/reopen");
        assertFalse(reloadedCottage.isActiveInHierarchy(), "Child building inside hidden layer remains hidden after reopen");
        assertNotNull(reloadedPlayer);
        assertNotNull(reloadedSpawn);
    }

    @Test
    void shouldOpenExistingGraphCreateEditSaveAndReopenVisualScriptInDisposableProject(@TempDir Path temp) throws IOException {
        File projectDir = createDisposableProject(temp);
        GraphAssets graphAssets = new GraphAssets(projectDir);
        NodeRegistry registry = NodeRegistry.createDefault();

        // 1. Discover existing .graph files in the project
        List<AssetReference> discovered = graphAssets.listGraphs();
        assertTrue(discovered.contains(new AssetReference("graphs/Greeter.graph")),
            "GraphAssets discovers existing graphs/Greeter.graph");
        assertTrue(discovered.contains(new AssetReference("graphs/Spinner.graph")),
            "GraphAssets discovers existing graphs/Spinner.graph");

        // 2. Open an existing .graph and verify nodes/validation
        AssetReference greeterRef = new AssetReference("graphs/Greeter.graph");
        GraphDocument existingDoc = new GraphDocument(greeterRef, graphAssets.load(greeterRef), registry);
        assertFalse(existingDoc.getGraph().getNodes().isEmpty(), "Loaded existing Greeter.graph contains nodes");
        assertEquals(List.of(), existingDoc.validate(), "Existing Greeter.graph validates cleanly");

        // 3. Create a new .graph, edit variables + nodes with undo/redo, save, and reopen
        AssetReference createdRef = graphAssets.create("VerificationPatrol");
        assertEquals("graphs/VerificationPatrol.graph", createdRef.getPath());
        GraphDocument doc = new GraphDocument(createdRef, graphAssets.load(createdRef), registry);
        assertEquals(2, doc.getGraph().getNodes().size(), "Starter graph starts with Event Begin Play and Event Tick");

        assertTrue(doc.execute(new GraphCommands.AddVariable(
            doc.getGraph(), new GraphVariable("patrolSpeed", ValueType.FLOAT, 4.5f))));
        GraphNode printNode = new GraphNode(doc.getGraph().newNodeId(), BuiltInNodes.ACTION_PRINT, 520f, 40f);
        printNode.setLiteral("message", "Patrol active");
        assertTrue(doc.execute(new GraphCommands.AddNode(doc.getGraph(), printNode)));

        GraphNode beginPlay = doc.getGraph().getNodes().stream()
            .filter(n -> BuiltInNodes.EVENT_BEGIN_PLAY.equals(n.getTypeId()))
            .findFirst().orElseThrow();
        assertTrue(doc.execute(new GraphCommands.Connect(
            doc.getGraph(), registry, new GraphLink(beginPlay.getId(), PinDef.EXEC_OUT, printNode.getId(), PinDef.EXEC_IN))));
        assertTrue(doc.isDirty());

        // Verify graph undo/redo before saving
        assertTrue(doc.undo());
        assertEquals(0, doc.getGraph().getLinks().size());
        assertTrue(doc.redo());
        assertEquals(1, doc.getGraph().getLinks().size());
        assertEquals(List.of(), doc.validate(), "Edited graph validates with zero problems");

        // Save and reopen into a brand-new GraphDocument
        doc.save(graphAssets);
        assertFalse(doc.isDirty());

        GraphDocument reopened = new GraphDocument(createdRef, graphAssets.load(createdRef), registry);
        assertEquals(3, reopened.getGraph().getNodes().size(), "Added Print node survives save/reopen");
        assertEquals(1, reopened.getGraph().getVariables().size(), "Added patrolSpeed variable survives save/reopen");
        assertEquals("patrolSpeed", reopened.getGraph().getVariables().get(0).name());
        assertEquals(1, reopened.getGraph().getLinks().size(), "Exec connection survives save/reopen");
        assertEquals(List.of(), reopened.validate());

        // Optional testing hook: export a disposable verification project under build/ for live LWJGL3 --smoke-test GPU captures
        String exportDir = System.getenv("GDXUNITY_EXPORT_DISPOSABLE_PROJECT");
        if (exportDir != null && !exportDir.isBlank()) {
            exportDisposableSmokeProject(Path.of(exportDir));
        }
    }

    private static void exportDisposableSmokeProject(Path target) throws IOException {
        Files.createDirectories(target);
        Files.copy(ASSETS.toPath().resolve("gdxunity.project"), target.resolve("gdxunity.project"), StandardCopyOption.REPLACE_EXISTING);
        copySubtree(ASSETS.toPath().resolve("prefabs"), target.resolve("prefabs"));
        copySubtree(ASSETS.toPath().resolve("thirdparty/kenney"), target.resolve("thirdparty/kenney"));
        copySubtree(ASSETS.toPath().resolve("licenses"), target.resolve("licenses"));
        copySubtree(ASSETS.toPath().resolve("graphs"), target.resolve("graphs"));
        File root = target.toFile();

        EditorState editor = createConfiguredEditor(root);
        Scene scene = new Scene("Disposable Verification Level");
        scene.setGameMode(GameMode.MODE_3D);
        scene.setGameGenre("action-rpg");
        editor.setActiveScene(scene);

        TerrainLibrary library = new TerrainLibrary(AssetSource.directory(root));
        TerrainSession terrainSession = new TerrainSession(library);
        LevelSession levelSession = new LevelSession(editor, terrainSession, root);
        levelSession.setActive(true);
        Entity ground = levelSession.createLevel(Surface.GRASS, TerrainAssets.MapSize.SMALL);
        Terrain terrain = levelSession.findTerrain();
        String terrainRelPath = ground.getComponent(TerrainComponent.class).getTerrainPath();

        // Sculpt raised hill, lowered basin, smoothed slope, flattened plateau, and painted DIRT path
        PerspectiveCamera3D cam = new PerspectiveCamera3D(60f, 800f, 600f, 1f, 20000f);
        cam.setPosition(0f, 1200f, 200f);
        cam.setUp(Vector3.Y);
        cam.lookAt(0f, 0f, 0f);
        cam.update();
        TerrainViewportInteraction stroke = new TerrainViewportInteraction(editor, terrainSession, cam, noopViewportInteraction());
        levelSession.setFocus(LevelSession.Focus.TERRAIN);
        levelSession.setTool(LevelSession.Tool.RAISE);
        terrainSession.getBrush().setRadius(520f);
        terrainSession.getBrush().setStrength(1.0f);
        stroke.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0);
        stroke.touchDragged(360f, 280f, 800f, 600f);
        stroke.touchUp(Input.Buttons.LEFT);

        levelSession.setTool(LevelSession.Tool.PAINT);
        levelSession.setPaintSurface(Surface.DIRT);
        terrainSession.getBrush().setRadius(450f);
        stroke.touchDown(400f, 300f, 800f, 600f, Input.Buttons.LEFT, 0);
        stroke.touchDragged(450f, 330f, 800f, 600f);
        stroke.touchUp(Input.Buttons.LEFT);

        Files.writeString(new File(root, terrainRelPath).toPath(), TerrainIO.toJson(terrain), StandardCharsets.UTF_8);

        // Place & transform objects, building, character & spawn, organized into visible & hidden layers
        CreateEntityCommand foliageCmd = new CreateEntityCommand(editor, "Foliage Layer", null, List.of());
        CreateEntityCommand archCmd = new CreateEntityCommand(editor, "Architecture Layer", null, List.of());
        CreateEntityCommand hiddenCmd = new CreateEntityCommand(editor, "Hidden Props Layer", null, List.of());
        editor.executeCommand(foliageCmd);
        editor.executeCommand(archCmd);
        editor.executeCommand(hiddenCmd);

        levelSession.setFocus(LevelSession.Focus.OBJECTS);
        levelSession.setTool(LevelSession.Tool.PLACE);
        levelSession.setObjectPath("prefabs/level/CC0 Oak Tree.prefab");
        Entity oak = levelSession.placeObject(-220f, terrain.heightAt(-220f, -80f), -80f);
        oak.getTransform().setLocalScale(1.4f, 1.6f, 1.4f);
        oak.getTransform().setLocalRotation(new Quaternion().setEulerAngles(35f, 0f, 0f));
        editor.reparentEntity(oak.getId(), foliageCmd.getCreatedEntity().getId(), false);

        levelSession.setObjectPath("prefabs/level/CC0 Rock.prefab");
        Entity hiddenRock = levelSession.placeObject(180f, terrain.heightAt(180f, 120f), 120f);
        editor.reparentEntity(hiddenRock.getId(), hiddenCmd.getCreatedEntity().getId(), false);
        editor.executeCommand(new ChangeEntityActiveCommand(editor, hiddenCmd.getCreatedEntity().getId(), true, false));

        levelSession.setFocus(LevelSession.Focus.BUILDINGS);
        levelSession.setTool(LevelSession.Tool.PLACE);
        levelSession.setObjectPath("prefabs/buildings/Cottage.prefab");
        Entity cottage = levelSession.placeObject(260f, terrain.heightAt(260f, -220f), -220f);
        editor.reparentEntity(cottage.getId(), archCmd.getCreatedEntity().getId(), false);

        levelSession.setFocus(LevelSession.Focus.CHARACTERS);
        levelSession.setTool(LevelSession.Tool.PLACE);
        levelSession.setObjectPath("prefabs/characters/Spawn Point.prefab");
        levelSession.placeObject(-80f, terrain.heightAt(-80f, 220f), 220f);
        levelSession.setObjectPath("prefabs/characters/Player.prefab");
        levelSession.placeObject(40f, terrain.heightAt(40f, 220f), 220f);

        // Add directional sun + sky light so 3D PBR terrain and models are sunlit in screenshots
        Entity sun = scene.createEntity("Directional Light");
        sun.getTransform().setLocalRotation(new Quaternion().setEulerAngles(-35f, -48f, 0f));
        sun.addComponent(new io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent());
        Entity sky = scene.createEntity("Sky Light");
        sky.addComponent(new io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent());

        Files.createDirectories(target.resolve("scenes"));
        editor.saveSceneToFile(target.resolve("scenes/verified-world.json").toFile());

        // Also save an empty scene to capture Fix C empty-ground prompt cleanly
        Scene empty = new Scene("Empty Level Start");
        empty.setGameMode(GameMode.MODE_3D);
        editor.setActiveScene(empty);
        editor.saveSceneToFile(target.resolve("scenes/empty-start.json").toFile());

        // Save edited visual script graph
        GraphAssets graphAssets = new GraphAssets(root);
        NodeRegistry registry = NodeRegistry.createDefault();
        AssetReference patrolRef = graphAssets.create("VerificationPatrol");
        GraphDocument patrolDoc = new GraphDocument(patrolRef, graphAssets.load(patrolRef), registry);
        patrolDoc.execute(new GraphCommands.AddVariable(patrolDoc.getGraph(), new GraphVariable("patrolSpeed", ValueType.FLOAT, 4.5f)));
        GraphNode printNode = new GraphNode(patrolDoc.getGraph().newNodeId(), BuiltInNodes.ACTION_PRINT, 520f, 40f);
        printNode.setLiteral("message", "Patrol active");
        patrolDoc.execute(new GraphCommands.AddNode(patrolDoc.getGraph(), printNode));
        GraphNode beginPlay = patrolDoc.getGraph().getNodes().stream()
            .filter(n -> BuiltInNodes.EVENT_BEGIN_PLAY.equals(n.getTypeId())).findFirst().orElseThrow();
        patrolDoc.execute(new GraphCommands.Connect(
            patrolDoc.getGraph(), registry, new GraphLink(beginPlay.getId(), PinDef.EXEC_OUT, printNode.getId(), PinDef.EXEC_IN)));
        patrolDoc.save(graphAssets);
    }
}
