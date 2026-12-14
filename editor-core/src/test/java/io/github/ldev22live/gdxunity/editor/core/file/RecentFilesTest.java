package io.github.ldev22live.gdxunity.editor.core.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** EDT-002: the Project menu's recent files. */
class RecentFilesTest {
    @TempDir
    Path temp;

    @Test
    void shouldListTheNewestFirstAndMoveAReopenedFileToTheTop() throws IOException {
        RecentFiles recent = RecentFiles.inMemory();
        File a = temp.resolve("a.json").toFile();
        File b = temp.resolve("b.json").toFile();
        recent.add(a);
        recent.add(b);
        recent.add(a);

        assertEquals(List.of(a.getAbsoluteFile(), b.getAbsoluteFile()), recent.entries());
    }

    @Test
    void shouldKeepOnlyTheNewestEntries() throws IOException {
        RecentFiles recent = RecentFiles.inMemory();
        for (int i = 0; i < RecentFiles.MAX_ENTRIES + 3; i++) {
            recent.add(temp.resolve("scene" + i + ".json").toFile());
        }
        assertEquals(RecentFiles.MAX_ENTRIES, recent.entries().size());
        assertEquals("scene" + (RecentFiles.MAX_ENTRIES + 2) + ".json", recent.get(0).getName());
        assertNull(recent.get(RecentFiles.MAX_ENTRIES), "past the end there is no entry");
        assertNull(recent.get(-1));
    }

    @Test
    void shouldKeepTheListAcrossARestart() throws IOException {
        File store = temp.resolve("settings").resolve(RecentFiles.FILE_NAME).toFile();
        RecentFiles first = RecentFiles.load(store);
        assertTrue(first.entries().isEmpty(), "no file yet is an empty list");
        first.add(temp.resolve("a.json").toFile());
        first.add(temp.resolve("b.json").toFile());

        RecentFiles reopened = RecentFiles.load(store);
        assertEquals(first.entries(), reopened.entries());
    }

    @Test
    void shouldIgnoreBlankLinesAndRepeatsInTheStoredList() throws IOException {
        File store = temp.resolve(RecentFiles.FILE_NAME).toFile();
        String a = temp.resolve("a.json").toString();
        Files.writeString(store.toPath(), a + "\n\n" + a + "\n", StandardCharsets.UTF_8);
        assertEquals(1, RecentFiles.load(store).entries().size());
    }

    @Test
    void shouldRemoveAFileAndWriteTheList() throws IOException {
        File store = temp.resolve(RecentFiles.FILE_NAME).toFile();
        RecentFiles recent = RecentFiles.load(store);
        File a = temp.resolve("a.json").toFile();
        recent.add(a);

        assertTrue(recent.remove(a));
        assertFalse(recent.remove(a), "already gone");
        assertTrue(RecentFiles.load(store).entries().isEmpty());
    }

    @Test
    void shouldWriteAnEmptyListBoundToItsStoreAtTheNextAdd() throws IOException {
        File store = temp.resolve(RecentFiles.FILE_NAME).toFile();
        RecentFiles recent = RecentFiles.emptyAt(store);
        recent.add(temp.resolve("a.json").toFile());
        assertEquals(1, RecentFiles.load(store).entries().size());
    }

    @Test
    void shouldLabelASlotWithItsNumberNameAndFolder() throws IOException {
        RecentFiles recent = RecentFiles.inMemory();
        File level = temp.resolve("levels").resolve("level1.json").toFile();
        recent.add(level);

        String label = recent.label(0);
        assertTrue(label.startsWith("1  level1.json"), label);
        assertTrue(label.contains(level.getAbsoluteFile().getParent()), label);
        assertNull(recent.label(1), "an empty slot has no label");
    }

    @Test
    void shouldRefuseNulls() {
        assertThrows(NullPointerException.class, () -> RecentFiles.inMemory().add(null));
        assertThrows(NullPointerException.class, () -> RecentFiles.load(null));
    }
}
