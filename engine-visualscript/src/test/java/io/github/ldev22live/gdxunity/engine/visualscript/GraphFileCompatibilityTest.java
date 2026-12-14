package io.github.ldev22live.gdxunity.engine.visualscript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Compatibility of every tracked {@code .graph} file with the desktop reader and writer (UVSG v3 review §2, {@code TD-114} §1). Each
 * file is read and written back in memory; the originals are never written (copies of the saved text go to
 * {@code build/graph-compatibility} for inspection).
 * <p>
 * What holds today is asserted outright: every file is read, and its graph survives a save at float precision. What does not hold
 * yet is pinned as an exact list of known gaps (the review's §2 findings), so these tests fail both when a new problem appears and
 * when a gap is fixed; then the list must shrink. The target (VS-M4) is that every list is empty.
 */
class GraphFileCompatibilityTest {

    /** The repository's graph files, relative to this module (Gradle runs tests in the module directory). */
    private static final Path ASSET_GRAPHS = Path.of("../assets/graphs");
    private static final Path TEST_GRAPH = Path.of("src/test/resources/functions-parity.graph");
    /** Tracked graph files on 2026-12-06: 18 at version 1 and 3 at version 2. */
    private static final int EXPECTED_FILE_COUNT = 21;
    private static final int EXPECTED_VERSION_1_FILES = 18;
    /** Where the saved text of each file is written for inspection; never the fixture directories. */
    private static final Path SAVED_COPIES = Path.of("build/graph-compatibility");
    private static final Pattern SCHEMA_VERSION = Pattern.compile("\"schemaVersion\"\\s*:\\s*(\\d+)");

    /** Gap 1: a file that declares version 2 but uses no version-2 feature is written as version 1. */
    private static final Set<String> KNOWN_VERSION_DOWNGRADES = Set.of("SandboxKick.graph");
    /** Gap 2: float literals are written widened to double ({@code 0.8} becomes {@code 0.800000011920929}). */
    private static final Set<String> KNOWN_WIDENED_FLOAT_TEXT = Set.of("CollectorPlayer.graph", "Hop.graph");

    static List<Path> graphFiles() throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(ASSET_GRAPHS)) {
            walk.filter(p -> p.toString().endsWith(".graph")).sorted().forEach(files::add);
        }
        files.add(TEST_GRAPH);
        return files;
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static String save(String text) {
        return GraphSerializer.toJson(GraphSerializer.fromJson(text));
    }

    private static int versionOf(String text) {
        Matcher m = SCHEMA_VERSION.matcher(text);
        if (!m.find()) {
            throw new IllegalArgumentException("No schemaVersion in " + text.substring(0, Math.min(80, text.length())));
        }
        return Integer.parseInt(m.group(1));
    }

    /** Normalizes line endings only, so a checkout with CRLF endings compares like one with LF. */
    private static String lf(String text) {
        return text.replace("\r\n", "\n").strip();
    }

    @Test
    void shouldFindEveryTrackedGraphFile() throws IOException {
        List<Path> files = graphFiles();
        assertEquals(EXPECTED_FILE_COUNT, files.size(), "graph files: " + files);
        long version1 = 0;
        for (Path file : files) {
            version1 += versionOf(read(file)) == 1 ? 1 : 0;
        }
        assertEquals(EXPECTED_VERSION_1_FILES, version1);
    }

    @Test
    void shouldReadEveryGraphFileWithoutUpgradingItsVersion() throws IOException {
        Set<String> changed = new TreeSet<>();
        for (Path file : graphFiles()) {
            String original = read(file);
            int saved = versionOf(save(original));
            assertTrue(saved <= versionOf(original), file + ": version " + versionOf(original) + " was upgraded to " + saved);
            if (saved != versionOf(original)) {
                changed.add(file.getFileName().toString());
            }
        }
        assertEquals(KNOWN_VERSION_DOWNGRADES, changed, "files whose version changes when saved");
    }

    @Test
    void shouldGiveTheSameTextWhenASavedGraphIsSavedAgain() throws IOException {
        for (Path file : graphFiles()) {
            String once = save(read(file));
            assertEquals(once, save(once), file + " is not stable after one save");
        }
    }

    @Test
    void shouldKeepTheContentOfEveryGraphFileAtFloatPrecision() throws IOException {
        Files.createDirectories(SAVED_COPIES);
        Set<String> changed = new TreeSet<>();
        Set<String> widened = new TreeSet<>();
        for (Path file : graphFiles()) {
            String original = read(file);
            String saved = save(original);
            Files.writeString(SAVED_COPIES.resolve(file.getFileName()), saved, StandardCharsets.UTF_8);
            List<String> differences = new ArrayList<>();
            compare(new JsonReader().parse(original), new JsonReader().parse(saved), "", differences);
            String name = file.getFileName().toString();
            String versionChange = ".schemaVersion: " + (double) versionOf(original) + " -> " + (double) versionOf(saved);
            if (!differences.isEmpty() && !differences.equals(List.of(versionChange))) {
                changed.add(name + " " + differences);
            }
            List<String> exact = new ArrayList<>();
            compareExactNumbers(new JsonReader().parse(original), new JsonReader().parse(saved), exact);
            if (!exact.isEmpty()) {
                widened.add(name);
            }
        }
        assertEquals(Set.of(), changed, "files whose graph changes when saved (other than a known version change)");
        assertEquals(KNOWN_WIDENED_FLOAT_TEXT, widened, "files whose numbers are written with widened float text");
    }

    @Test
    void shouldRecordThatNoFileIsSavedBackToItsOriginalTextYet() throws IOException {
        // Gap 3: the files were written by Python generators (json.dump, indent 2, "120.0") and by hand; the desktop writer
        // uses tabs and puts small objects on one line, so every file changes text when saved even though its graph does not
        int unchanged = 0;
        for (Path file : graphFiles()) {
            unchanged += lf(read(file)).equals(lf(save(read(file)))) ? 1 : 0;
        }
        assertEquals(0, unchanged, "files saved back to their exact original text");
    }

    @Test
    void shouldRecordThatUnknownKeysAreDroppedWhenSaved() {
        // Gap 4: the reader keeps only the keys it knows, so data written by a newer editor is lost on save (TD-114 §1 rule 3 asks
        // for it to be kept, as TD-106 does for scenes)
        String saved = save("""
            { "schemaVersion": 1, "kind": "graph", "name": "Future", "futureTopLevel": { "a": 1 }, "variables": [],
              "nodes": [ { "id": "n1", "type": "event.beginPlay", "x": 0, "y": 0, "literals": [], "properties": [], "futureNodeKey": true } ],
              "links": [] }
            """);
        JsonValue root = new JsonReader().parse(saved);
        assertEquals(null, root.get("futureTopLevel"), "top-level unknown key");
        assertEquals(null, root.get("nodes").get(0).get("futureNodeKey"), "node unknown key");
    }

    /** Collects the differences between two JSON trees; numbers are compared at float precision, so 0.8 and 0.800000011920929 are equal. */
    private static void compare(JsonValue a, JsonValue b, String path, List<String> out) {
        if (a == null || b == null) {
            if (a != b) {
                out.add(path + (a == null ? " added" : " removed"));
            }
            return;
        }
        if (a.isNumber() && b.isNumber()) {
            if ((float) a.asDouble() != (float) b.asDouble()) {
                out.add(path + ": " + a.asDouble() + " -> " + b.asDouble());
            }
            return;
        }
        if (a.type() != b.type()) {
            out.add(path + ": " + a.type() + " -> " + b.type());
            return;
        }
        if (a.isObject()) {
            for (JsonValue child = a.child; child != null; child = child.next) {
                compare(child, b.get(child.name), path + "." + child.name, out);
            }
            for (JsonValue child = b.child; child != null; child = child.next) {
                if (a.get(child.name) == null) {
                    out.add(path + "." + child.name + " added");
                }
            }
        } else if (a.isArray()) {
            if (a.size != b.size) {
                out.add(path + ": " + a.size + " items -> " + b.size);
            }
            for (int i = 0; i < Math.min(a.size, b.size); i++) {
                compare(a.get(i), b.get(i), path + "[" + i + "]", out);
            }
        } else if (!a.toString().equals(b.toString())) {
            out.add(path + ": " + a + " -> " + b);
        }
    }

    /** Numbers whose double values differ (same tree shape assumed, as {@link #compare} has checked). */
    private static void compareExactNumbers(JsonValue a, JsonValue b, List<String> out) {
        if (a == null || b == null) {
            return;
        }
        if (a.isNumber() && b.isNumber()) {
            if (a.asDouble() != b.asDouble()) {
                out.add(a.asDouble() + " -> " + b.asDouble());
            }
            return;
        }
        if (a.isObject()) {
            for (JsonValue child = a.child; child != null; child = child.next) {
                if (!"schemaVersion".equals(child.name)) {
                    // A version change is gap 1, checked on its own
                    compareExactNumbers(child, b.get(child.name), out);
                }
            }
        } else if (a.isArray()) {
            for (int i = 0; i < Math.min(a.size, b.size); i++) {
                compareExactNumbers(a.get(i), b.get(i), out);
            }
        }
    }
}
