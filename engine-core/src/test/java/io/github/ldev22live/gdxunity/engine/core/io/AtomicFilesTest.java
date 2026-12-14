package io.github.ldev22live.gdxunity.engine.core.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtomicFilesTest {

    @Test
    void shouldReplaceTheFileAndLeaveNoTemporaryFile(@TempDir Path folder) throws IOException {
        Path target = folder.resolve("scene.json");
        Files.writeString(target, "old", StandardCharsets.UTF_8);

        AtomicFiles.writeString(target, "new ü");

        assertEquals("new ü", Files.readString(target, StandardCharsets.UTF_8));
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(1, files.count(), "only the target remains");
        }
    }

    @Test
    void shouldCreateMissingFolders(@TempDir Path folder) throws IOException {
        Path target = folder.resolve("terrains/new/ground.terrain");

        AtomicFiles.writeString(target, "{}");

        assertEquals("{}", Files.readString(target, StandardCharsets.UTF_8));
    }

    @Test
    void shouldLeaveThePreviousFileUnchangedWhenTheMoveFails(@TempDir Path folder) throws IOException {
        // A folder where the file should be: the write to the temporary file succeeds, the replacing move cannot
        Path target = folder.resolve("blocked");
        Files.createDirectories(target.resolve("child"));

        assertThrows(IOException.class, () -> AtomicFiles.writeString(target, "text"));

        assertTrue(Files.isDirectory(target.resolve("child")), "the existing entry is untouched");
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(1, files.count(), "the temporary file is removed after a failure");
        }
    }
}
