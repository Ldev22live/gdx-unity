package io.github.ldev22live.gdxunity.editor.terrain;

import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.render.components.TerrainComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainBrush;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * What terrain painting needs to remember between strokes (TD-082): whether paint mode is on, the brush, and the project's terrains.
 * One per editor, shared by the Details panel and the viewport.
 */
public final class TerrainSession {
    /**
     * Live brush preview under the hovered pointer over textured terrain (V03): world-space hit center, local terrain
     * coordinates, brush radius and falloff, active tool/surface, and target ground entity.
     */
    public record BrushPreview(Vector3 worldCenter, float localX, float localZ, float radius, float falloff,
                               TerrainBrush.Type type, Surface surface, Entity ground) {
        public BrushPreview {
            worldCenter = new Vector3(Objects.requireNonNull(worldCenter, "worldCenter cannot be null"));
            Objects.requireNonNull(type, "type cannot be null");
            Objects.requireNonNull(surface, "surface cannot be null");
            Objects.requireNonNull(ground, "ground cannot be null");
        }

        /** Radius of the full-strength inner plateau inside the brush falloff zone. */
        public float innerRadius() {
            return radius * Math.max(0f, 1f - falloff);
        }
    }

    private final TerrainLibrary library;
    private final TerrainBrush brush = new TerrainBrush();
    private boolean paintMode;
    private Supplier<Entity> levelTarget;
    private BrushPreview brushPreview;

    public TerrainSession(TerrainLibrary library) {
        this.library = Objects.requireNonNull(library, "library cannot be null");
    }

    public TerrainLibrary getLibrary() {
        return library;
    }

    /** The brush strokes are made with; changing it affects the next stroke. */
    public TerrainBrush getBrush() {
        return brush;
    }

    /** True while a left-button drag on the selected terrain paints instead of doing what it normally does. */
    public boolean isPaintMode() {
        return paintMode;
    }

    public void setPaintMode(boolean paintMode) {
        this.paintMode = paintMode;
        if (!paintMode) {
            brushPreview = null;
        }
    }

    /** Current brush hover preview on the terrain, or null when not hovering a terrain in paint/sculpt mode. */
    public BrushPreview getBrushPreview() {
        return brushPreview;
    }

    /** Sets the live brush hover preview (null clears it). */
    public void setBrushPreview(BrushPreview brushPreview) {
        this.brushPreview = brushPreview;
    }

    /** Clears the brush hover preview (for example when the pointer leaves the viewport into UI chrome). */
    public void clearBrushPreview() {
        this.brushPreview = null;
    }

    /**
     * While the level editor is on, strokes go to this entity's terrain whatever is selected, so placing an object (which selects it)
     * does not lose the ground. Null turns that off and strokes go to the selected entity again.
     */
    public void setLevelTarget(Supplier<Entity> levelTarget) {
        this.levelTarget = levelTarget;
    }

    /** The entity a stroke goes to: the level's ground when the level editor is on and has one, otherwise the selected entity. */
    public Entity strokeTarget(Entity selected) {
        Entity level = levelTarget == null ? null : levelTarget.get();
        return level != null ? level : selected;
    }

    /** The terrain the entity draws, or null when it has no Terrain component or the file cannot be read. */
    public Terrain getTerrainOf(Entity entity) {
        TerrainComponent component = componentOf(entity);
        if (component == null || component.getTerrainPath().isEmpty()) {
            return null;
        }
        return library.get(component.getTerrainPath());
    }

    /** The entity's Terrain component, or null. */
    public static TerrainComponent componentOf(Entity entity) {
        return entity == null ? null : entity.getComponent(TerrainComponent.class);
    }
}
