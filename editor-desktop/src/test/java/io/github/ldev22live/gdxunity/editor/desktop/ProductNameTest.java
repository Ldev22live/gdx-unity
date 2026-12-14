package io.github.ldev22live.gdxunity.editor.desktop;

import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E2E finding O5: the editor still called itself Forgeroom in file dialogs, the console and messages. The packaged launchers keep
 * their file names (ForgeroomEditor, ForgeroomGame) until packaging is renamed, so those names are allowed; any other string the
 * editor shows must use urGameForge.
 */
class ProductNameTest {
    private static final List<Path> EDITOR_SOURCES = List.of(Path.of("src/main/java"), Path.of("../editor-core/src/main/java"));
    /** A Java string literal on one line. */
    private static final Pattern LITERAL = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");

    @Test
    void shouldNameTheProductInTheOpenAndSaveDialogs() {
        assertTrue(SceneFileController.SCENE_FILTER_DESCRIPTION.startsWith("urGameForge"));
        assertTrue(SceneFileController.OPEN_FILTER_DESCRIPTION.startsWith("urGameForge"));
    }

    @Test
    void shouldNotShowTheOldProductNameInAnyEditorString() throws IOException {
        List<String> found = new ArrayList<>();
        for (Path root : EDITOR_SOURCES) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                    List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                    for (int i = 0; i < lines.size(); i++) {
                        Matcher literal = LITERAL.matcher(lines.get(i));
                        while (literal.find()) {
                            String text = literal.group(1).replace("ForgeroomEditor", "").replace("ForgeroomGame", "");
                            if (text.contains("Forgeroom")) {
                                found.add(file.getFileName() + ":" + (i + 1) + " " + literal.group());
                            }
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), found, "strings that still say Forgeroom");
    }

    @Test
    void shouldScanBothEditorSourceFolders() {
        for (Path root : EDITOR_SOURCES) {
            assertTrue(Files.isDirectory(root), root + " is missing; the scan would pass without reading anything");
        }
        assertFalse(EDITOR_SOURCES.isEmpty());
    }
}
