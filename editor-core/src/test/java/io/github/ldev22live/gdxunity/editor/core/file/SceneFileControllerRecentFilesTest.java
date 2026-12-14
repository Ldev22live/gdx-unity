package io.github.ldev22live.gdxunity.editor.core.file;

import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.EditorTestHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** EDT-002: opening and saving put a file on the recent list, and a recent entry opens it again. */
class SceneFileControllerRecentFilesTest {
    @TempDir
    Path temp;
    private EditorState editorState;
    private SceneFileController files;

    @BeforeAll
    static void init() {
        EditorTestHelper.initNatives();
    }

    @BeforeEach
    void setUp() {
        editorState = new EditorState();
        files = new SceneFileController(editorState, new NonInteractiveDialogService(), temp.toFile());
    }

    @Test
    void shouldListAnOpenedSceneAndASavedOne() throws IOException {
        File first = scene("first.json");
        File second = scene("second.json");

        assertTrue(files.openFile(first));
        assertTrue(files.openFile(second));
        assertTrue(files.openFile(first));
        editorState.createEntity("Change");
        assertTrue(files.save(), editorState.getStatusMessage());

        assertEquals(List.of(first.getAbsoluteFile(), second.getAbsoluteFile()), files.getRecentFiles().entries());
    }

    @Test
    void shouldOpenARecentEntry() throws IOException {
        File first = scene("first.json");
        File second = scene("second.json");
        files.openFile(first);
        files.openFile(second);

        assertTrue(files.openRecent(1), editorState.getStatusMessage());
        assertEquals(first, files.getCurrentFile());
        assertEquals(first.getAbsoluteFile(), files.getRecentFiles().get(0), "the opened entry moves to the top");
    }

    @Test
    void shouldTakeAMissingFileOffTheListAndSaySo() throws IOException {
        File gone = scene("gone.json");
        files.openFile(gone);
        Files.delete(gone.toPath());
        files.newScene();

        assertFalse(files.openRecent(0));
        assertTrue(files.getRecentFiles().entries().isEmpty());
        assertTrue(editorState.isStatusError());
        assertTrue(editorState.getStatusMessage().contains("gone.json"), editorState.getStatusMessage());
    }

    @Test
    void shouldOpenNothingForAnEmptySlot() {
        assertFalse(files.openRecent(0));
        assertFalse(files.openRecent(-1));
    }

    private File scene(String name) throws IOException {
        File file = temp.resolve(name).toFile();
        editorState.saveSceneToFile(file);
        return file;
    }
}
