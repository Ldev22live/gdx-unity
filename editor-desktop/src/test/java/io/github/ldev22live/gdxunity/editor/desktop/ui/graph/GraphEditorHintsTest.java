package io.github.ldev22live.gdxunity.editor.desktop.ui.graph;

import io.github.ldev22live.gdxunity.editor.visualscript.GraphExamples;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E2E findings O4, O5, O6 and X1b: the Visual Scripting tab's empty states name the next step and are not errors. */
class GraphEditorHintsTest {
    private static final Path PANEL = Path.of("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/graph/GraphEditorPanel.java");

    @Test
    void shouldNameTheNextStepWhenTheProjectHasNoExamples() {
        String message = GraphEditorHints.noExamples(GraphExamples.FILE);
        assertTrue(message.contains(GraphExamples.FILE), message);
        assertTrue(message.contains("New Graph"), message);
        assertTrue(message.contains("Open Graph..."), message);
    }

    @Test
    void shouldNameTheButtonsWhenAGraphIsNeeded() {
        assertTrue(GraphEditorHints.NEEDS_GRAPH.contains("New Graph"));
        assertTrue(GraphEditorHints.NEEDS_GRAPH.contains("Open Graph..."));
    }

    @Test
    void shouldUseTheCurrentProductNameInTheImportFilter() {
        assertTrue(GraphEditorHints.IMPORT_FILTER.contains("urGameForge"));
        assertFalse(GraphEditorHints.IMPORT_FILTER.contains("Forgeroom"));
    }

    @Test
    void shouldRefuseANullExampleFile() {
        assertThrows(NullPointerException.class, () -> GraphEditorHints.noExamples(null));
    }

    /** O4: having no graph open is a normal state, so the panel never reports it in red. */
    @Test
    void shouldNotReportAMissingGraphAsAnError() throws IOException {
        String source = Files.readString(PANEL, StandardCharsets.UTF_8);
        assertFalse(source.contains("\"Open a graph first\", true"), "O4: old red message is back");
        assertFalse(source.contains("\"No graph open\", true"), "O4: old red message is back");
        assertFalse(source.contains("GraphEditorHints.NEEDS_GRAPH, true"), "the hint must be a plain status message");
        assertEquals(4, count(source, "GraphEditorHints.NEEDS_GRAPH, false"), "each place that needs a graph uses the hint");
    }

    private static int count(String text, String part) {
        int found = 0;
        for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + 1)) {
            found++;
        }
        return found;
    }
}
