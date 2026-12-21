package io.github.ldev22live.gdxunity.editor.desktop;

import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import io.github.ldev22live.gdxunity.editor.core.project.GameExporter;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The product is urGameForge (formerly Forgeroom). E2E finding O5 found the old name in file dialogs, the console and messages;
 * the packaged launchers and the logo were renamed afterwards. No string the editor shows may use the old name in any spelling.
 * Only the format identifiers stored in users' files keep it (embedded graph markers, the save journal and lock, a glTF extras
 * key, a heightmap text chunk), so that existing projects still open.
 */
class ProductNameTest {
    private static final List<Path> EDITOR_SOURCES = List.of(Path.of("src/main/java"), Path.of("../editor-core/src/main/java"));
    /** A Java string literal on one line. */
    private static final Pattern LITERAL = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    /** Format identifiers that must keep the old name; see the class comment. */
    private static final List<String> FORMAT_IDENTIFIERS = List.of(
        ".forgeroom-save-journal.json", ".forgeroom-save.lock", "forgeroom-graph", "forgeroomMeshSource", "forgeroom.heightRange");

    @Test
    void shouldNameTheProductInTheOpenAndSaveDialogs() {
        assertTrue(SceneFileController.SCENE_FILTER_DESCRIPTION.startsWith("urGameForge"));
        assertTrue(SceneFileController.OPEN_FILTER_DESCRIPTION.startsWith("urGameForge"));
    }

    @Test
    void shouldNameThePackagedLaunchersUrGameForge() {
        assertEquals("urGameForgeEditor", GameExporter.EDITOR_LAUNCHER_NAME);
        assertEquals("urGameForgeGame", GameExporter.LAUNCHER_NAME);
    }

    @Test
    void shouldBundleTheUrGameForgeLogoAndNotTheOldOne() {
        for (int size : new int[] {32, 64, 128, 256}) {
            assertNotNull(getClass().getClassLoader().getResource("urgameforge-icon-" + size + ".png"), "urgameforge-icon-" + size);
            assertNull(getClass().getClassLoader().getResource("forgeroom-icon-" + size + ".png"), "old forgeroom-icon-" + size);
        }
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
                            String text = literal.group(1);
                            for (String identifier : FORMAT_IDENTIFIERS) {
                                text = text.replace(identifier, "");
                            }
                            if (text.toLowerCase(Locale.ROOT).contains("forgeroom")) {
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
