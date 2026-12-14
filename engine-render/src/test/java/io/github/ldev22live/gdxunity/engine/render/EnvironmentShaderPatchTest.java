package io.github.ldev22live.gdxunity.engine.render;

import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A09-D1: the patched gdx-gltf PBR fragment shader, as the lit pass builds it (environment patch, then tone mapping), must only
 * use the shadow-map symbols where gdx-gltf declares them. {@code shadows.glsl} is included only for lit materials, so an unlit
 * glTF material (KHR_materials_unlit) in a scene with a shadow-casting light must not see them, while lit materials keep the
 * V04 shadow evaluation. The shader text is run through a small preprocessor for each set of flags instead of a GPU compile.
 */
class EnvironmentShaderPatchTest {
    private static final String SHADERS = "net/mgsx/gltf/shaders/pbr/";
    private static final Pattern INCLUDE = Pattern.compile("^\\s*#include\\s*<([^>]+)>\\s*$", Pattern.MULTILINE);
    /** Names declared only in shadows.glsl. */
    private static final List<String> SHADOW_SYMBOLS = List.of("v_shadowMapUv", "u_shadowPCFOffset", "getShadowness", "getShadow(");

    private static String litPassFragmentShader;

    @BeforeAll
    static void buildShader() throws IOException {
        GdxTestHelper.initNatives();
        String patched = EnvironmentShaderPatch.patchFragmentShader(expandIncludes(read("pbr.fs.glsl"), 0));
        litPassFragmentShader = ToneMappingShader.apply(patched, ToneMappingComponent.Operator.ACES_FILMIC);
    }

    private static String read(String name) throws IOException {
        try (InputStream in = EnvironmentShaderPatchTest.class.getClassLoader().getResourceAsStream(SHADERS + name)) {
            assertNotNull(in, "gdx-gltf shader " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Resolves gdx-gltf's {@code #include <name>} lines, as the runtime shader config does. */
    private static String expandIncludes(String source, int depth) throws IOException {
        assertTrue(depth < 8, "include depth");
        Matcher include = INCLUDE.matcher(source);
        StringBuilder out = new StringBuilder();
        while (include.find()) {
            include.appendReplacement(out, Matcher.quoteReplacement(expandIncludes(read(include.group(1)), depth + 1)));
        }
        include.appendTail(out);
        return out.toString();
    }

    @Test
    void shouldNotUseShadowSymbolsInAnUnlitMaterialWhenTheSceneHasAShadowMap() {
        String active = Preprocessor.activeCode(litPassFragmentShader,
            Map.of("unlitFlag", 1, "lightingFlag", 1, "shadowMapFlag", 1, "numDirectionalLights", 2, "normalFlag", 1));

        for (String symbol : SHADOW_SYMBOLS) {
            assertFalse(active.contains(symbol), "unlit + shadow map compiles " + symbol + " without shadows.glsl");
        }
        assertFalse(active.contains("getEnvironmentShadow"), "the V04 shadow helper is not compiled for unlit materials");
    }

    @Test
    void shouldKeepTheEnvironmentShadowForLitMaterialsWhenTheSceneHasAShadowMap() {
        String active = Preprocessor.activeCode(litPassFragmentShader,
            Map.of("lightingFlag", 1, "shadowMapFlag", 1, "numDirectionalLights", 2, "normalFlag", 1));

        int declaration = active.indexOf("varying vec3 v_shadowMapUv;");
        int helper = active.indexOf("float getEnvironmentShadow()");
        assertTrue(declaration >= 0, "shadows.glsl is included for lit materials");
        assertTrue(helper > declaration, "the helper follows the shadow declarations");
        assertTrue(active.contains("float shadows = getEnvironmentShadow();"), "lit materials use the V04 shadow");
    }

    @Test
    void shouldNotUseShadowSymbolsWithoutAShadowMap() {
        String active = Preprocessor.activeCode(litPassFragmentShader, Map.of("lightingFlag", 1, "numDirectionalLights", 2, "normalFlag", 1));

        for (String symbol : SHADOW_SYMBOLS) {
            assertFalse(active.contains(symbol), "no shadow map, yet " + symbol + " is compiled");
        }
    }

    /**
     * Keeps the lines a GLSL preprocessor would compile for the given defines: {@code #ifdef}, {@code #ifndef}, {@code #if},
     * {@code #elif}, {@code #else}, {@code #endif}, with {@code defined(X)}, {@code !}, {@code &&}, {@code ||}, parentheses
     * and integer comparisons (an undefined name is 0). {@code #define} of a name adds it. Enough for gdx-gltf's PBR shaders.
     */
    static final class Preprocessor {
        private record Frame(boolean parentActive, boolean taken, boolean active) {
        }

        static String activeCode(String source, Map<String, Integer> initialDefines) {
            Map<String, Integer> defines = new HashMap<>(initialDefines);
            Deque<Frame> frames = new ArrayDeque<>();
            StringBuilder out = new StringBuilder();
            for (String line : source.split("\n")) {
                String trimmed = line.trim();
                boolean active = frames.isEmpty() || frames.peek().active();
                if (trimmed.startsWith("#ifdef ") || trimmed.startsWith("#ifndef ") || trimmed.startsWith("#if ")
                    || trimmed.startsWith("#if(")) {
                    boolean condition = active && evaluateDirective(trimmed, defines);
                    frames.push(new Frame(active, condition, condition));
                } else if (trimmed.startsWith("#elif")) {
                    Frame frame = frames.pop();
                    boolean condition = frame.parentActive() && !frame.taken()
                        && new Expression(trimmed.substring("#elif".length()), defines).parse();
                    frames.push(new Frame(frame.parentActive(), frame.taken() || condition, condition));
                } else if (trimmed.startsWith("#else")) {
                    Frame frame = frames.pop();
                    frames.push(new Frame(frame.parentActive(), true, frame.parentActive() && !frame.taken()));
                } else if (trimmed.startsWith("#endif")) {
                    frames.pop();
                } else if (active) {
                    if (trimmed.startsWith("#define ")) {
                        String[] parts = trimmed.split("\\s+");
                        defines.put(parts[1], parts.length > 2 && parts[2].matches("\\d+") ? Integer.parseInt(parts[2]) : 1);
                    }
                    out.append(line).append('\n');
                }
            }
            assertTrue(frames.isEmpty(), "balanced #if / #endif");
            return out.toString();
        }

        private static boolean evaluateDirective(String trimmed, Map<String, Integer> defines) {
            if (trimmed.startsWith("#ifdef ")) {
                return defines.containsKey(trimmed.substring(7).trim());
            }
            if (trimmed.startsWith("#ifndef ")) {
                return !defines.containsKey(trimmed.substring(8).trim());
            }
            return new Expression(trimmed.substring(3), defines).parse();
        }
    }

    /** Recursive-descent evaluation of a preprocessor condition; non-zero is true. */
    private static final class Expression {
        private static final Pattern TOKEN = Pattern.compile("\\s*(\\|\\||&&|[<>=!]=|[()!<>]|\\d+|\\w+)");
        private final List<String> tokens;
        private final Map<String, Integer> defines;
        private int next;

        Expression(String text, Map<String, Integer> defines) {
            String withoutComment = text.replaceAll("//.*", "");
            this.tokens = TOKEN.matcher(withoutComment).results().map(match -> match.group(1)).toList();
            this.defines = defines;
        }

        boolean parse() {
            return or() != 0;
        }

        private int or() {
            int value = and();
            while (accept("||")) {
                int right = and();
                value = value != 0 || right != 0 ? 1 : 0;
            }
            return value;
        }

        private int and() {
            int value = comparison();
            while (accept("&&")) {
                int right = comparison();
                value = value != 0 && right != 0 ? 1 : 0;
            }
            return value;
        }

        private int comparison() {
            int left = unary();
            for (String operator : List.of(">=", "<=", "==", "!=", ">", "<")) {
                if (accept(operator)) {
                    int right = unary();
                    boolean result = switch (operator) {
                        case ">=" -> left >= right;
                        case "<=" -> left <= right;
                        case "==" -> left == right;
                        case "!=" -> left != right;
                        case ">" -> left > right;
                        default -> left < right;
                    };
                    return result ? 1 : 0;
                }
            }
            return left;
        }

        private int unary() {
            if (accept("!")) {
                return unary() == 0 ? 1 : 0;
            }
            if (accept("(")) {
                int value = or();
                expect(")");
                return value;
            }
            String token = tokens.get(next++);
            if (token.equals("defined")) {
                boolean parenthesised = accept("(");
                String name = tokens.get(next++);
                if (parenthesised) {
                    expect(")");
                }
                return defines.containsKey(name) ? 1 : 0;
            }
            if (token.matches("\\d+")) {
                return Integer.parseInt(token);
            }
            return defines.getOrDefault(token, 0);
        }

        private boolean accept(String token) {
            if (next < tokens.size() && tokens.get(next).equals(token)) {
                next++;
                return true;
            }
            return false;
        }

        private void expect(String token) {
            assertTrue(accept(token), "expected " + token + " in " + tokens);
        }
    }
}
