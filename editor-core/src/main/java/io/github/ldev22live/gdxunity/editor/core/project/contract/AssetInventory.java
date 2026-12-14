package io.github.ldev22live.gdxunity.editor.core.project.contract;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.editor.core.project.EditorProject;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * The asset list of a project manifest and its checks (TD-106 points 2 and 7, roadmap A12.3 and A12.5).
 *
 * <p><b>Which files are listed.</b> Every file a scene reaches: a string value anywhere in a scene that names an existing project
 * file; then, transitively, string values in reached JSON assets ({@code .material}, {@code .prefab}, {@code .sprite} and other JSON
 * files, paths relative to the project root) and the {@code uri}s of a reached {@code .gltf} (relative to the glTF's folder).
 * Strings that are not existing project files (names, tags, text) are ignored; a path that would leave the project is never
 * followed. The list is sorted by path, so the same project gives the same manifest. The editor's saves also list every other
 * declared project file ({@link #declaredInventory}, TD-116 G5).
 *
 * <p><b>Hashes.</b> SHA-256 of the file's bytes, lowercase hex, as the schema says.
 */
public final class AssetInventory {
    private static final int BUFFER_BYTES = 64 * 1024;
    /** Folders of build output, never declared project files. */
    private static final String BUILD_FOLDER = "build";
    /** Files the operating system adds to folders (lowercase), never declared project files. */
    private static final Set<String> SYSTEM_FILES = Set.of("thumbs.db", "desktop.ini");

    private AssetInventory() {
    }

    /** The SHA-256 of {@code bytes}, lowercase hex. */
    public static String sha256(byte[] bytes) {
        MessageDigest digest = sha256Digest();
        return HexFormat.of().formatHex(digest.digest(Objects.requireNonNull(bytes, "bytes cannot be null")));
    }

    private static MessageDigest sha256Digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required by every Java runtime", e);
        }
    }

    /** The SHA-256 of {@code file}, lowercase hex. */
    public static String sha256(Path file) throws IOException {
        MessageDigest digest = sha256Digest();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[BUFFER_BYTES];
            for (int n; (n = in.read(buffer)) > 0; ) {
                digest.update(buffer, 0, n);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * The manifest entries for every file the given scenes reach (the scenes themselves included), sorted by path.
     *
     * @param licences licence record ids by path (from the TD-094 manifest); files without one are project-owned
     */
    public static List<ProjectManifest.AssetEntry> inventory(Path projectRoot, List<String> scenePaths, Map<String, String> licences)
        throws IOException {
        return inventory(projectRoot, scenePaths, licences, Map.of());
    }

    static List<ProjectManifest.AssetEntry> inventory(Path projectRoot, List<String> scenePaths, Map<String, String> licences,
                                                      Map<String, Path> stagedScenes) throws IOException {
        return inventory(projectRoot, scenePaths, licences, stagedScenes, false);
    }

    /**
     * The manifest entries under the TD-116 rules: every file a scene reaches, as {@link #inventory}, and also every other
     * {@linkplain #declaredFiles declared project file} (G5), so a file used only from code, an unreferenced terrain, song or graph,
     * is synced and verified too. Each path is the file's own spelling on disk, so a scene that names a file in another case does
     * not list it twice (G10).
     *
     * @param stagedScenes scene texts being saved, by project path, already written to these files
     */
    static List<ProjectManifest.AssetEntry> declaredInventory(Path projectRoot, List<String> scenePaths, Map<String, String> licences,
                                                              Map<String, Path> stagedScenes) throws IOException {
        Set<String> staged = new HashSet<>();
        stagedScenes.keySet().forEach(path -> staged.add(path.toLowerCase(Locale.ROOT)));
        List<String> seeds = new ArrayList<>(scenePaths);
        for (String path : declaredFiles(projectRoot)) {
            // A scene being saved is listed under the path it is saved as, whatever its old file's spelling
            if (!staged.contains(path.toLowerCase(Locale.ROOT))) {
                seeds.add(path);
            }
        }
        return inventory(projectRoot, seeds, licences, stagedScenes, true);
    }

    /**
     * Every declared project file (TD-116 G5): each regular file under {@code projectRoot}, as a project path, sorted. Left out are the
     * contract's own files at the root ({@value ProjectManifest#FILE_NAME} and the project marker), and transient local files: anything
     * whose name starts with a dot (the save lock and journal, a sync record such as {@code .urgameforge-remote.json}, version-control
     * folders), unfinished save files ({@value LocalProjectStore#PENDING}), {@code build} folders, and the {@code Thumbs.db} and
     * {@code desktop.ini} files Windows adds. Symbolic links are not followed; a file reached through one is still listed when a
     * scene names it and it stays inside the project.
     */
    public static List<String> declaredFiles(Path projectRoot) throws IOException {
        Path root = Objects.requireNonNull(projectRoot, "projectRoot cannot be null").toRealPath();
        List<String> out = new ArrayList<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                String name = dir.getFileName() == null ? "" : dir.getFileName().toString();
                return dir.equals(root) || !(name.equals(BUILD_FOLDER) || name.startsWith(".")) ? FileVisitResult.CONTINUE
                    : FileVisitResult.SKIP_SUBTREE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String name = file.getFileName().toString();
                boolean contractFile = file.getParent().equals(root)
                    && (name.equals(ProjectManifest.FILE_NAME) || name.equals(EditorProject.MARKER_FILE));
                if (attrs.isRegularFile() && !contractFile && !name.startsWith(".") && !name.contains(LocalProjectStore.PENDING)
                    && !SYSTEM_FILES.contains(name.toLowerCase(Locale.ROOT))) {
                    out.add(root.relativize(file).toString().replace(File.separatorChar, '/'));
                }
                return FileVisitResult.CONTINUE;
            }
        });
        out.sort(null);
        return out;
    }

    private static List<ProjectManifest.AssetEntry> inventory(Path projectRoot, List<String> scenePaths, Map<String, String> licences,
                                                              Map<String, Path> stagedScenes, boolean diskSpelling) throws IOException {
        Objects.requireNonNull(licences, "licences cannot be null");
        Map<String, ProjectManifest.AssetEntry> found = new TreeMap<>();
        Deque<String> queue = new ArrayDeque<>(scenePaths);
        Path realRoot = diskSpelling ? projectRoot.toRealPath() : null;
        while (!queue.isEmpty()) {
            String path = queue.poll();
            if (found.containsKey(path)) {
                continue;
            }
            Path file = stagedScenes.getOrDefault(path, ProjectPaths.resolve(projectRoot, path));
            if (!Files.isRegularFile(file)) {
                continue;
            }
            if (diskSpelling && !stagedScenes.containsKey(path)) {
                path = realRoot.relativize(file.toRealPath()).toString().replace(File.separatorChar, '/');
                if (found.containsKey(path)) {
                    continue;
                }
            }
            found.put(path, new ProjectManifest.AssetEntry(path, stagedScenes.containsKey(path) ? "scene" : kindOf(path), Files.size(file), sha256(file), licences.get(path)));
            String lower = path.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".gltf")) {
                String folder = path.contains("/") ? path.substring(0, path.lastIndexOf('/') + 1) : "";
                for (String uri : strings(file, "uri")) {
                    if (!uri.regionMatches(true, 0, "data:", 0, 5)) {
                        enqueue(projectRoot, folder + uri, queue);
                    }
                }
            } else if (stagedScenes.containsKey(path) || lower.endsWith(".json") || lower.endsWith(".material") || lower.endsWith(".prefab") || lower.endsWith(".sprite")
                || lower.endsWith(".anim") || lower.endsWith(".graph") || lower.endsWith(".song")) {
                for (String value : strings(file, null)) {
                    enqueue(projectRoot, value, queue);
                }
            }
        }
        return new ArrayList<>(found.values());
    }

    private static void enqueue(Path projectRoot, String candidate, Deque<String> queue) throws IOException {
        if (candidate.isEmpty() || candidate.length() > ProjectPaths.MAX_LENGTH || candidate.startsWith("data:")) {
            return;
        }
        Path file;
        try {
            file = ProjectPaths.resolve(projectRoot, candidate);
        } catch (ProjectPaths.UnsafePathException e) {
            // Not a project path (text such as a rule message, an absolute path, a name this file system cannot hold): never followed
            return;
        }
        if (Files.isRegularFile(file)) {
            queue.add(candidate);
        }
    }

    /** String values of a JSON file: every one, or only those of members named {@code member}. Non-JSON files give none. */
    private static List<String> strings(Path file, String member) throws IOException {
        List<String> out = new ArrayList<>();
        JsonValue root;
        try {
            root = new JsonReader().parse(Files.readString(file));
        } catch (RuntimeException e) {
            return out;
        }
        collect(root, member, out);
        return out;
    }

    private static void collect(JsonValue value, String member, List<String> out) {
        for (JsonValue child = value == null ? null : value.child; child != null; child = child.next) {
            if (child.isString() && (member == null || member.equals(child.name))) {
                out.add(child.asString());
            }
            collect(child, member, out);
        }
    }

    /** The manifest kind of a path, by extension. */
    public static String kindOf(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        int dot = lower.lastIndexOf('.');
        String ext = dot < 0 ? "" : lower.substring(dot + 1);
        return switch (ext) {
            case "json" -> lower.startsWith("samples/") || lower.startsWith("scenes/") ? "scene" : "other";
            case "terrain" -> "terrain";
            case "material" -> "material";
            case "png", "jpg", "jpeg", "ktx2", "hdr" -> "texture";
            case "gltf", "glb", "bin", "obj", "fbx" -> "model";
            case "mesh", "sculpt" -> "mesh";
            case "sprite" -> "sprite";
            case "vector" -> "vector";
            case "anim" -> "animation";
            case "graph" -> "graph";
            case "song" -> "song";
            case "wav", "ogg", "mp3", "sf2" -> "sound";
            case "prefab" -> "prefab";
            case "java", "kt" -> "script";
            default -> "other";
        };
    }

    /** What is wrong with a listed asset on disk. */
    public enum Issue { MISSING, MODIFIED, UNSAFE_PATH }

    /** One finding of {@link #verify}. */
    public record Finding(String path, Issue issue, String detail) {
    }

    /**
     * Checks every listed asset: present, inside the project, same size and SHA-256. A finding is reported, never repaired: no
     * other file is substituted and nothing is downloaded.
     */
    public static List<Finding> verify(Path projectRoot, ProjectManifest manifest) throws IOException {
        List<Finding> findings = new ArrayList<>();
        for (ProjectManifest.AssetEntry asset : manifest.assets()) {
            Path file;
            try {
                file = ProjectPaths.resolve(projectRoot, asset.path());
            } catch (ProjectPaths.UnsafePathException e) {
                findings.add(new Finding(asset.path(), Issue.UNSAFE_PATH, e.getMessage()));
                continue;
            }
            if (!Files.isRegularFile(file)) {
                findings.add(new Finding(asset.path(), Issue.MISSING, "not in the project"));
            } else if (Files.size(file) != asset.size() || !sha256(file).equals(asset.sha256())) {
                findings.add(new Finding(asset.path(), Issue.MODIFIED, "its contents differ from the manifest's SHA-256"));
            }
        }
        return findings;
    }
}
