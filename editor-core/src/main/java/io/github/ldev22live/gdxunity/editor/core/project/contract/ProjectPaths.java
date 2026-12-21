package io.github.ldev22live.gdxunity.editor.core.project.contract;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Project-relative paths of the shared project contract (TD-106 point 7, roadmap A12.5). A path must be relative, use forward
 * slashes, contain no {@code ..} segment, no drive letter, no percent-encoded separator or dot, and must resolve, after following
 * any symbolic link, to a location inside the project folder. The schema's pattern is not trusted alone: every path is also checked
 * on the real file system.
 */
public final class ProjectPaths {
    /** The longest path accepted (as in the manifest schema). */
    public static final int MAX_LENGTH = 512;
    private static final Pattern DRIVE = Pattern.compile("^[A-Za-z]:");
    private static final Pattern ENCODED = Pattern.compile("%[0-9A-Fa-f]{2}");

    private ProjectPaths() {
    }

    /**
     * Checks the text of {@code path} without touching the disk.
     *
     * @throws UnsafePathException naming the reason
     */
    public static void checkText(String path) {
        Objects.requireNonNull(path, "path cannot be null");
        if (path.isEmpty() || path.length() > MAX_LENGTH) {
            throw new UnsafePathException(path, "it must be 1 to " + MAX_LENGTH + " characters long");
        }
        if (path.indexOf('\0') >= 0) {
            throw new UnsafePathException(path, "it contains a NUL character");
        }
        if (path.contains("\\")) {
            throw new UnsafePathException(path, "backslashes are not allowed; use '/'");
        }
        if (path.startsWith("/") || DRIVE.matcher(path).find()) {
            throw new UnsafePathException(path, "it is absolute; project paths are relative to the project folder");
        }
        for (String segment : path.split("/", -1)) {
            if (segment.equals("..")) {
                throw new UnsafePathException(path, "it leaves the project folder ('..')");
            }
            if (segment.isEmpty() || segment.equals(".")) {
                throw new UnsafePathException(path, "it has an empty or '.' segment");
            }
            if (ENCODED.matcher(segment).find()) {
                String decoded;
                try {
                    decoded = URLDecoder.decode(segment, StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {
                    throw new UnsafePathException(path, "it has a malformed percent-encoding");
                }
                if (decoded.contains("/") || decoded.contains("\\") || decoded.equals("..") || decoded.equals(".")) {
                    throw new UnsafePathException(path, "it percent-encodes a separator or a dot segment");
                }
            }
        }
    }

    /**
     * {@code path} resolved inside {@code projectRoot}. For a file that exists, its real path (symbolic links followed) must still be
     * inside the project's real folder.
     *
     * @throws UnsafePathException when the text is unsafe or the resolved location leaves the project
     * @throws IOException when the project folder cannot be read
     */
    public static Path resolve(Path projectRoot, String path) throws IOException {
        return resolver(projectRoot).resolve(path);
    }

    /**
     * A per-operation resolver that resolves {@code projectRoot.toRealPath()} once and caches verified real directories inside it,
     * keeping the same symbolic-link and junction containment checks as {@link #resolve(Path, String)} without repeating
     * {@code toRealPath()} for every file in a large project.
     */
    static Resolver resolver(Path projectRoot) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot cannot be null");
        return new Resolver(projectRoot.toRealPath(), Set.of());
    }

    /** A {@link Resolver} pre-seeded with real directories already verified inside {@code realRoot}. */
    static Resolver resolver(Path realRoot, Set<Path> verifiedRealDirs) {
        return new Resolver(Objects.requireNonNull(realRoot, "realRoot cannot be null"),
            Objects.requireNonNull(verifiedRealDirs, "verifiedRealDirs cannot be null"));
    }

    /** Per-operation path resolver bound to a single canonical {@code realRoot}. */
    static final class Resolver {
        private final Path realRoot;
        private final Set<Path> verifiedRealDirs;

        private Resolver(Path realRoot, Set<Path> preverifiedDirs) {
            this.realRoot = realRoot;
            this.verifiedRealDirs = new HashSet<>(preverifiedDirs);
            this.verifiedRealDirs.add(realRoot);
        }

        Path realRoot() {
            return realRoot;
        }

        Path resolve(String path) throws IOException {
            Path resolved = resolveLexical(path);
            Path existing = resolved;
            BasicFileAttributes attrs = null;
            while (existing != null) {
                if (verifiedRealDirs.contains(existing)) {
                    return resolved;
                }
                attrs = readAttributesIfExists(existing);
                if (attrs != null) {
                    break;
                }
                existing = existing.getParent();
            }
            if (existing != null) {
                verifyInsideRoot(path, existing, attrs);
            }
            return resolved;
        }

        /**
         * Resolves {@code path} only when it names an existing regular file inside {@code realRoot}; returns {@code null} when the
         * path does not exist or is not a regular file, without walking missing ancestors.
         */
        Path resolveExistingRegularFile(String path) throws IOException {
            Path resolved = resolveLexical(path);
            BasicFileAttributes attrs = readAttributesIfExists(resolved);
            if (attrs == null) {
                return null;
            }
            verifyInsideRoot(path, resolved, attrs);
            if (attrs.isSymbolicLink() || attrs.isOther()) {
                return Files.isRegularFile(resolved) ? resolved : null;
            }
            return attrs.isRegularFile() ? resolved : null;
        }

        private Path resolveLexical(String path) {
            checkText(path);
            Path resolved;
            try {
                resolved = realRoot.resolve(path).normalize();
            } catch (InvalidPathException e) {
                // Text this file system cannot name, e.g. "Quest: find the key" on Windows (V10): unsafe here, never a crash
                throw new UnsafePathException(path, "it is not a valid file name on this system (" + e.getReason() + ")");
            }
            if (!resolved.startsWith(realRoot)) {
                throw new UnsafePathException(path, "it resolves outside the project folder");
            }
            return resolved;
        }

        private void verifyInsideRoot(String path, Path existing, BasicFileAttributes existingAttrs) throws IOException {
            if (verifiedRealDirs.contains(existing)) {
                return;
            }
            if (existingAttrs.isSymbolicLink() || existingAttrs.isOther()) {
                if (!existing.toRealPath().startsWith(realRoot)) {
                    throw new UnsafePathException(path, "a symbolic link takes it outside the project folder");
                }
                return;
            }
            // Walk ancestors up to the first already-verified real directory. If every ancestor is a real directory (not a symlink or
            // junction), then existing cannot escape realRoot without needing toRealPath().
            List<Path> dirsToCache = new ArrayList<>();
            if (existingAttrs.isDirectory()) {
                dirsToCache.add(existing);
            }
            Path parent = existing.getParent();
            while (parent != null && !verifiedRealDirs.contains(parent)) {
                BasicFileAttributes parentAttrs = readAttributesIfExists(parent);
                if (parentAttrs == null || parentAttrs.isSymbolicLink() || parentAttrs.isOther() || !parentAttrs.isDirectory()) {
                    if (!existing.toRealPath().startsWith(realRoot)) {
                        throw new UnsafePathException(path, "a symbolic link takes it outside the project folder");
                    }
                    return;
                }
                dirsToCache.add(parent);
                parent = parent.getParent();
            }
            if (parent == null) {
                if (!existing.toRealPath().startsWith(realRoot)) {
                    throw new UnsafePathException(path, "a symbolic link takes it outside the project folder");
                }
                return;
            }
            verifiedRealDirs.addAll(dirsToCache);
        }

        private static BasicFileAttributes readAttributesIfExists(Path path) throws IOException {
            try {
                return Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            } catch (NoSuchFileException e) {
                return null;
            } catch (IOException e) {
                return Files.exists(path, LinkOption.NOFOLLOW_LINKS)
                    ? Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)
                    : null;
            }
        }
    }

    /** A project path refused for a stated reason. */
    public static final class UnsafePathException extends IllegalArgumentException {
        private final String path;

        public UnsafePathException(String path, String reason) {
            super("Unsafe project path '" + path + "': " + reason);
            this.path = path;
        }

        /** The refused path. */
        public String getPath() {
            return path;
        }
    }
}
