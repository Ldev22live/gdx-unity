package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ldev22live.gdxunity.editor.core.component.ComponentCatalog;
import io.github.ldev22live.gdxunity.editor.core.inspector.ComponentEditorRegistry;
import io.github.ldev22live.gdxunity.editor.desktop.ui.EnvironmentLightingPanel;
import io.github.ldev22live.gdxunity.editor.desktop.ui.InspectorPanel;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.PointLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V04 (TD-112, TD-113): verifies {@link SpotLightComponent} registration in {@link ComponentCatalog} and
 * {@link InspectorPanel}, compact width discipline of {@link EnvironmentLightingPanel} inside STUDIO World Settings,
 * and {@code LightGizmoRenderer} wiring in {@code ScenePaneFactory}.
 */
class StudioV04LightingUiTest {
    private static final File EDITOR_APP = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java");
    private static final File SCENE_PANE_FACTORY = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/ScenePaneFactory.java");

    @Test
    void shouldRegisterSpotLightAndWireCompactStudioWorldSettingsLightingPanelAndGizmos() throws IOException {
        ComponentCatalog catalog = ComponentCatalog.createDefault();
        assertTrue(catalog.getEntries().stream().anyMatch(e -> e.type() == SpotLightComponent.class),
            "SpotLightComponent must be available in Add Component catalog");

        ComponentEditorRegistry<Table> registry = InspectorPanel.createDefaultRegistry();
        assertTrue(registry.getProvider(SpotLightComponent.class).isPresent(),
            "SpotLightComponent must have a Details Inspector editor");
        assertTrue(registry.getProvider(DirectionalLightComponent.class).isPresent());
        assertTrue(registry.getProvider(PointLightComponent.class).isPresent());
        assertTrue(registry.getProvider(SkyLightComponent.class).isPresent());
        assertTrue(registry.getProvider(ToneMappingComponent.class).isPresent());
        assertTrue(registry.getProvider(AtmosphereComponent.class).isPresent());

        assertTrue(EnvironmentLightingPanel.COMPACT_WIDTH <= 228f,
            "EnvironmentLightingPanel must stay within compact 228px STUDIO width");

        String editorApp = Files.readString(EDITOR_APP.toPath());
        assertTrue(editorApp.contains("EnvironmentLightingPanel"), "STUDIO World Settings embeds EnvironmentLightingPanel");
        assertTrue(editorApp.contains("\"General\", \"Lighting\""),
            "STUDIO World Settings exposes General and Lighting sub-tabs");
        assertTrue(editorApp.contains("\"Players\", \"Rules\""),
            "STUDIO World Settings preserves Players and Rules sub-tabs");

        String panes = Files.readString(SCENE_PANE_FACTORY.toPath());
        assertTrue(panes.contains("new LightGizmoRenderer(editorState, camera)"),
            "PerspectivePane renders 3D light gizmos");
        assertTrue(panes.contains("new LightGizmoRenderer(editorState, view.getCamera())"),
            "AxisPane (Isometric/Top) renders 3D light gizmos");
    }
}
