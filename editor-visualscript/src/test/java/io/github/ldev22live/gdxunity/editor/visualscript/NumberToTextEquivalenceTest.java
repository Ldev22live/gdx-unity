package io.github.ldev22live.gdxunity.editor.visualscript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.editor.core.scripting.CompilationResult;
import io.github.ldev22live.gdxunity.editor.core.scripting.JavaScriptCompiler;
import io.github.ldev22live.gdxunity.editor.core.scripting.KotlinScriptCompiler;
import io.github.ldev22live.gdxunity.editor.core.scripting.ScriptClassLoader;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.scripting.ScriptComponent;
import io.github.ldev22live.gdxunity.engine.visualscript.Graph;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphCodeGenerator;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphCodeGenerator.Language;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphHost;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphInstance;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphRuntimeException;
import io.github.ldev22live.gdxunity.engine.visualscript.GraphSerializer;
import io.github.ldev22live.gdxunity.engine.visualscript.NodeRegistry;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Number to Text rule (UVSG v3 review §4) run through the desktop's three execution paths: the interpreter, generated Java and
 * generated Kotlin. They print the lines of {@code semantics/number-to-text.expected.json}, which the web test
 * ({@code engine-babylon/test/semanticsNumberToText.test.ts}) checks its interpreter and generated TypeScript against too.
 */
class NumberToTextEquivalenceTest {

    /** The shared fixtures, read in place from the engine module's test resources. */
    private static final Path FIXTURES = Path.of("../engine-visualscript/src/test/resources/semantics");
    private static final NodeRegistry REGISTRY = NodeRegistry.createDefault();

    private Graph graph;
    private List<String> expected;
    private Application previousApp;

    @BeforeAll
    static void init() {
        GdxNativesLoader.load();
    }

    @BeforeEach
    void readFixtures() throws IOException {
        graph = GraphSerializer.fromJson(Files.readString(FIXTURES.resolve("number-to-text.graph")));
        expected = new ArrayList<>();
        JsonValue cases = new JsonReader().parse(Files.readString(FIXTURES.resolve("number-to-text.expected.json"))).get("cases");
        for (JsonValue c = cases.child; c != null; c = c.next) {
            expected.add(c.getString("text"));
        }
        previousApp = Gdx.app;
    }

    @AfterEach
    void restoreApp() {
        Gdx.app = previousApp;
    }

    @Test
    void shouldPrintTheReferenceTextInTheInterpreter() {
        List<String> lines = new ArrayList<>();
        Entity entity = new Scene("Interpreted").createEntity("Self");
        new GraphInstance(graph, REGISTRY, entity, new GraphHost() {
            @Override
            public void log(GraphInstance i, String message) {
                lines.add(message);
            }

            @Override
            public void error(GraphInstance i, GraphRuntimeException error) {
                throw error;
            }
        }).beginPlay();
        assertEquals(expected, lines);
    }

    @Test
    void shouldPrintTheReferenceTextInGeneratedJava(@TempDir Path temp) throws Exception {
        assertEquals(expected, runGenerated(Language.JAVA, temp));
    }

    @Test
    void shouldPrintTheReferenceTextInGeneratedKotlin(@TempDir Path temp) throws Exception {
        assertEquals(expected, runGenerated(Language.KOTLIN, temp));
    }

    /**
     * Records a divergence found by the UVSG v3 review (§6): the interpreter stops a Divide node whose divisor is zero with an error
     * that names the node, while generated Java divides as IEEE 754 does and goes on. The owner has to choose one rule; when the
     * generated code is changed to match, this test fails on purpose and must be replaced by an equivalence test.
     */
    @Test
    void shouldRecordThatGeneratedJavaDividesByZeroWhereTheInterpreterStops(@TempDir Path temp) throws Exception {
        Graph division = GraphSerializer.fromJson("""
            { "schemaVersion": 1, "kind": "graph", "name": "Divide By Zero", "variables": [],
              "nodes": [
                { "id": "start", "type": "event.beginPlay", "x": 0, "y": 0, "literals": [], "properties": [] },
                { "id": "div", "type": "math.divide", "x": 0, "y": 0, "properties": [],
                  "literals": [ { "pin": "a", "type": "FLOAT", "value": 1 }, { "pin": "b", "type": "FLOAT", "value": 0 } ] },
                { "id": "text", "type": "text.fromFloat", "x": 0, "y": 0, "literals": [], "properties": [] },
                { "id": "print", "type": "action.print", "x": 0, "y": 0, "literals": [], "properties": [] } ],
              "links": [
                { "from": "start", "fromPin": "then", "to": "print", "toPin": "exec" },
                { "from": "div", "fromPin": "result", "to": "text", "toPin": "value" },
                { "from": "text", "fromPin": "text", "to": "print", "toPin": "message" } ] }
            """);
        List<String> errors = new ArrayList<>();
        new GraphInstance(division, REGISTRY, new Scene("Interpreted").createEntity("Self"), new GraphHost() {
            @Override
            public void log(GraphInstance i, String message) {
                errors.add("printed " + message);
            }

            @Override
            public void error(GraphInstance i, GraphRuntimeException error) {
                errors.add(error.getMessage());
            }
        }).beginPlay();
        assertEquals(1, errors.size(), "interpreter: " + errors);
        assertFalse(errors.get(0).startsWith("printed"), "the interpreter stops instead of printing: " + errors);

        graph = division;
        assertEquals(List.of("Infinity"), runGenerated(Language.JAVA, temp));
    }

    private List<String> runGenerated(Language language, Path temp) throws Exception {
        String source = new GraphCodeGenerator(REGISTRY).generate(graph, language);
        String className = GraphCodeGenerator.className(graph);
        Path file = Files.createDirectories(temp.resolve("src")).resolve(className + language.getExtension());
        Files.writeString(file, source);
        File out = temp.resolve("out").toFile();
        CompilationResult result = language == Language.JAVA
            ? new JavaScriptCompiler().compile(List.of(file.toFile()), out, null)
            : new KotlinScriptCompiler().compile(List.of(file.toFile()), out,
                List.of(System.getProperty("java.class.path").split(File.pathSeparator)));
        assertFalse(result.hasErrors(), language + " did not compile: " + result.diagnostics() + "\n" + source);

        List<String> lines = new ArrayList<>();
        Gdx.app = (Application) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Application.class},
            (proxy, method, args) -> {
                if (method.getName().equals("log") && args != null && args.length == 2) {
                    lines.add((String) args[1]);
                }
                return null;
            });
        try (ScriptClassLoader loader = new ScriptClassLoader(out, getClass().getClassLoader())) {
            Entity entity = new Scene("Generated").createEntity("Self");
            ScriptComponent script = (ScriptComponent) loader.loadScriptClass(GraphCodeGenerator.PACKAGE + "." + className)
                .getDeclaredConstructor().newInstance();
            entity.addComponent(script);
            script.onStart();
        }
        return lines;
    }
}
