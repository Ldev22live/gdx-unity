package io.github.ldev22live.gdxunity.editor.core.workspace;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.ldev22live.gdxunity.engine.core.io.AtomicFiles;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Handles versioned serialization, validation, and safe default recovery for workspace layout configurations.
 */
public class WorkspaceLayoutSerializer {
    /**
     * Version 2 (TD-085) adds which panels are open. A version 1 file keeps its sizes and gets the World layout's panels (Outliner and
     * the bottom panel closed, Details with the selection), so the World-first layout is what an existing install sees next.
     */
    public static final int CURRENT_VERSION = 2;
    private static final int VERSION_WITHOUT_PANELS = 1;
    private static final float SPLIT_MAIN_MIN = 0.1f;
    private static final float SPLIT_MAIN_MAX = 0.9f;
    private static final float SPLIT_SIDE_MIN = 0.1f;
    private static final float SPLIT_SIDE_MAX = 0.5f;
    private static final float SPLIT_BOTTOM_MIN = 0.2f;
    private static final float SPLIT_BOTTOM_MAX = 0.8f;
    private final Json json;

    public WorkspaceLayoutSerializer() {
        this.json = new Json();
        this.json.setOutputType(JsonWriter.OutputType.json);
        this.json.setIgnoreUnknownFields(true);
    }

    /**
     * Serializes a layout configuration to JSON string.
     */
    public String serialize(WorkspaceLayoutConfig config) {
        if (config == null) {
            config = createDefaultConfig();
        }
        config.setVersion(CURRENT_VERSION);
        validateAndClamp(config);
        return json.prettyPrint(config);
    }

    /**
     * Deserializes a layout configuration from JSON string with graceful fallback.
     */
    public WorkspaceLayoutConfig deserialize(String jsonString) {
        return deserialize(jsonString, this::createDefaultConfig);
    }

    /**
     * Deserializes a layout configuration from JSON string, using {@code fallbackSupplier} when missing, corrupted, or unsupported.
     */
    public WorkspaceLayoutConfig deserialize(String jsonString, Supplier<WorkspaceLayoutConfig> fallbackSupplier) {
        Objects.requireNonNull(fallbackSupplier, "fallbackSupplier cannot be null");
        if (jsonString == null || jsonString.trim().isEmpty()) {
            return freshFallback(fallbackSupplier);
        }
        try {
            WorkspaceLayoutConfig config = json.fromJson(WorkspaceLayoutConfig.class, jsonString);
            if (config == null) {
                return freshFallback(fallbackSupplier);
            }
            if (config.getVersion() == VERSION_WITHOUT_PANELS) {
                WorkspaceLayoutConfig defaults = freshFallback(fallbackSupplier);
                config.setBottomPanelCollapsed(defaults.isBottomPanelCollapsed());
                config.setOutlinerShown(defaults.isOutlinerShown());
                config.setConsoleShown(defaults.isConsoleShown());
                config.setDetailsMode(defaults.getDetailsMode());
                config.setVersion(CURRENT_VERSION);
            } else if (config.getVersion() != CURRENT_VERSION) {
                // If unsupported schema version, return safe default
                return freshFallback(fallbackSupplier);
            }
            validateAndClamp(config);
            return config;
        } catch (Exception e) {
            // Corrupted JSON or parsing failure -> safe fallback to factory default
            return freshFallback(fallbackSupplier);
        }
    }

    /**
     * Loads a layout configuration from a file, recovering to default on error.
     */
    public WorkspaceLayoutConfig loadFromFile(File file) {
        return loadFromFile(file, this::createDefaultConfig);
    }

    /**
     * Loads a layout configuration from {@code file}, falling back to {@code fallbackSupplier} when missing or unreadable.
     */
    public WorkspaceLayoutConfig loadFromFile(File file, Supplier<WorkspaceLayoutConfig> fallbackSupplier) {
        Objects.requireNonNull(fallbackSupplier, "fallbackSupplier cannot be null");
        if (file == null || !file.exists() || !file.isFile()) {
            return freshFallback(fallbackSupplier);
        }
        try {
            String content = Files.readString(file.toPath());
            return deserialize(content, fallbackSupplier);
        } catch (Exception e) {
            return freshFallback(fallbackSupplier);
        }
    }

    /**
     * Saves a layout configuration to file atomically so an interrupted write never truncates user preferences.
     */
    public boolean saveToFile(WorkspaceLayoutConfig config, File file) {
        if (file == null || file.isDirectory()) {
            return false;
        }
        try {
            String content = serialize(config);
            AtomicFiles.writeString(file.toPath(), content);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public WorkspaceLayoutConfig createDefaultConfig() {
        WorkspaceLayoutConfig config = new WorkspaceLayoutConfig();
        config.setVersion(CURRENT_VERSION);
        config.setActiveWorkspaceId(WorkspaceLayoutConfig.DEFAULT_WORKSPACE_ID);
        config.setSplitRatioMain(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_MAIN);
        config.setSplitRatioLeft(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_LEFT);
        config.setSplitRatioRight(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_RIGHT);
        config.setSplitRatioBottom(WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_BOTTOM);
        config.setBottomPanelCollapsed(true);
        config.setConsoleShown(false);
        config.setOutlinerShown(false);
        config.setDetailsMode(PanelLayout.DetailsMode.WITH_SELECTION.name());
        return config;
    }

    /**
     * Validates and clamps all fields of {@code config} in place to safe bounds.
     */
    public void validateAndClamp(WorkspaceLayoutConfig config) {
        Objects.requireNonNull(config, "config cannot be null");
        if (config.getActiveWorkspaceId() == null || config.getActiveWorkspaceId().trim().isEmpty()) {
            config.setActiveWorkspaceId(WorkspaceLayoutConfig.DEFAULT_WORKSPACE_ID);
        }
        config.setSplitRatioMain(clamp(config.getSplitRatioMain(), SPLIT_MAIN_MIN, SPLIT_MAIN_MAX,
            WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_MAIN));
        config.setSplitRatioLeft(clamp(config.getSplitRatioLeft(), SPLIT_SIDE_MIN, SPLIT_SIDE_MAX,
            WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_LEFT));
        config.setSplitRatioRight(clamp(config.getSplitRatioRight(), SPLIT_SIDE_MIN, SPLIT_SIDE_MAX,
            WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_RIGHT));
        config.setSplitRatioBottom(clamp(config.getSplitRatioBottom(), SPLIT_BOTTOM_MIN, SPLIT_BOTTOM_MAX,
            WorkspaceLayoutConfig.DEFAULT_SPLIT_RATIO_BOTTOM));
        if (PanelLayout.DetailsMode.parse(config.getDetailsMode()).isEmpty()) {
            config.setDetailsMode(PanelLayout.DetailsMode.WITH_SELECTION.name());
        }
    }

    private WorkspaceLayoutConfig freshFallback(Supplier<WorkspaceLayoutConfig> fallbackSupplier) {
        WorkspaceLayoutConfig fallback = fallbackSupplier.get();
        if (fallback == null) {
            return createDefaultConfig();
        }
        fallback.setVersion(CURRENT_VERSION);
        validateAndClamp(fallback);
        return fallback;
    }

    private float clamp(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }
}
