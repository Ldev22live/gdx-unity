package io.github.ldev22live.gdxunity.engine.core.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/**
 * Writes a whole text file so that the file is never left half-written (V10): the text goes to a temporary file in the same folder,
 * which then replaces the target in one move. A crash, a full disk or a failed write leaves the previous file as it was.
 *
 * <p>Desktop only: it uses {@code java.nio.file}. Game runtime code that the web build reaches must not call it.
 */
public final class AtomicFiles {
    /** Prefix of the temporary file written next to the target; a leftover one after a crash is safe to delete. */
    static final String TEMPORARY_PREFIX = ".atomic-";
    /** Suffix of the temporary file written next to the target. */
    static final String TEMPORARY_SUFFIX = ".tmp";

    private AtomicFiles() {
    }

    /**
     * Replaces {@code target} with {@code text} in UTF-8, creating its folder when needed.
     *
     * @throws IOException if the text cannot be written or moved into place; the previous file is then unchanged
     */
    public static void writeString(Path target, String text) throws IOException {
        Objects.requireNonNull(target, "target cannot be null");
        Objects.requireNonNull(text, "text cannot be null");
        Path destination = target.toAbsolutePath();
        Path folder = destination.getParent();
        if (folder == null) {
            throw new IOException("Cannot write a file without a folder: " + target);
        }
        Files.createDirectories(folder);
        Path temporary = Files.createTempFile(folder, TEMPORARY_PREFIX, TEMPORARY_SUFFIX);
        try {
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException notOnThisFileSystem) {
                // Some file systems cannot rename atomically; a replacing move is still never a half-written target
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
