package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import net.mgsx.gltf.scene3d.attributes.PBRVertexAttributes;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CART-003 verification: ensures models whose morph-target vertex attributes exceed gdx-gltf's PBR shader limit
 * (such as the 208 Gobkit human GLBs with 7 position+normal morph targets = 14 morph attributes / 21 total attributes)
 * are rejected cleanly with diagnostics instead of crashing {@code ModelBatch.flush()}, while valid morph targets
 * and models without morph targets continue to load and render normally.
 */
class MorphTargetCompatibilityTest {

    private static final int EXPECTED_AFFECTED_GOBKIT_MODELS = 208;

    @TempDir
    Path tempRoot;

    private static Graphics previousGraphics;

    @BeforeAll
    static void setUpNatives() {
        GdxTestHelper.initNatives();
        GltfTestFiles.installStubs();
        previousGraphics = Gdx.graphics;
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> {
                Class<?> rt = method.getReturnType();
                if (rt == boolean.class) return false;
                if (rt == int.class) return 1;
                if (rt == float.class) return 0f;
                if (rt == long.class) return 0L;
                return null;
            });
    }

    @AfterAll
    static void removeStubs() {
        Gdx.graphics = previousGraphics;
        GltfTestFiles.removeStubs();
    }

    @Test
    void shouldPreserveValidMorphTargetModelFromBundledAssets() {
        ModelAssets bundled = new ModelAssets(new java.io.File("../assets"));
        try {
            String bowPath = "thirdparty/kaykit/adventurers/KayKit_Adventurers_2.0_FREE/Assets/gltf/bow_withString.gltf";
            ModelAssets.LoadedModel loaded = bundled.get(bowPath);

            assertNotNull(loaded, bundled.info(bowPath).error());
            assertNull(loaded.info().error());
            assertTrue(countMorphAttributes(loaded) >= 1, "valid morph-target attributes must be preserved");
        } finally {
            bundled.dispose();
        }
    }

    @Test
    void shouldPreserveValidSyntheticMorphTargetsAndRejectUnsupportedCount() throws IOException {
        Files.createDirectories(tempRoot.resolve("models"));
        Files.writeString(tempRoot.resolve("models/valid-morphs.gltf"), morphedTriangleGltf(2));
        Files.writeString(tempRoot.resolve("models/too-many-morphs.gltf"), morphedTriangleGltf(7));
        Files.writeString(tempRoot.resolve("models/malformed-morphs.gltf"), malformedMorphGltf());
        Files.writeString(tempRoot.resolve("models/no-morphs.gltf"), GltfTestFiles.skinnedStrip());

        ModelAssets assets = new ModelAssets(tempRoot.toFile());
        try {
            ModelAssets.LoadedModel validMorph = assets.get("models/valid-morphs.gltf");
            assertNotNull(validMorph, assets.info("models/valid-morphs.gltf").error());
            assertEquals(4, countMorphAttributes(validMorph), "2 position+normal morph targets = 4 morph attributes");

            ModelAssets.LoadedModel noMorph = assets.get("models/no-morphs.gltf");
            assertNotNull(noMorph, assets.info("models/no-morphs.gltf").error());
            assertEquals(0, countMorphAttributes(noMorph));

            assertNull(assets.get("models/too-many-morphs.gltf"));
            String tooManyError = assets.info("models/too-many-morphs.gltf").error();
            assertNotNull(tooManyError);
            assertTrue(tooManyError.contains("morph-target"), tooManyError);
            assertTrue(tooManyError.contains("CART-003"), tooManyError);

            assertNull(assets.get("models/malformed-morphs.gltf"));
            assertNotNull(assets.info("models/malformed-morphs.gltf").error());
        } finally {
            assets.dispose();
        }
    }

    @Test
    void shouldHandleRepeatedReloadMultipleInstancesAndSceneStabilityAfterFailure() throws IOException {
        Files.createDirectories(tempRoot.resolve("models"));
        Files.writeString(tempRoot.resolve("models/bad.gltf"), morphedTriangleGltf(7));
        Files.writeString(tempRoot.resolve("models/good.gltf"), GltfTestFiles.skinnedStrip());

        ModelAssets assets = new ModelAssets(tempRoot.toFile());
        try {
            for (int i = 0; i < 3; i++) {
                assertNull(assets.get("models/bad.gltf"));
                assertNotNull(assets.info("models/bad.gltf").error());
                assets.reload("models/bad.gltf");

                ModelAssets.LoadedModel good = assets.get("models/good.gltf");
                assertNotNull(good, assets.info("models/good.gltf").error());
                assets.reload("models/good.gltf");
            }

            // Multiple independent instances of a valid model still work after failed loads
            ModelAssets.LoadedModel good = assets.get("models/good.gltf");
            assertNotNull(good);
            ModelInstance first = new ModelInstance(good.model());
            ModelInstance second = new ModelInstance(good.model());
            assertNotSame(first, second);
            assertTrue(new ModelPoser(first).pose("Bend", 0.5f));
            assertTrue(new ModelPoser(second).pose("Bend", 0.0f));

            // Scene containing both a rejected model and a valid model remains intact
            Scene scene = new Scene("StabilityTest");
            Entity badEntity = scene.createEntity("UnsupportedHuman");
            ModelComponent badComp = new ModelComponent("models/bad.gltf");
            badEntity.addComponent(badComp);
            Entity goodEntity = scene.createEntity("ValidCharacter");
            ModelComponent goodComp = new ModelComponent("models/good.gltf");
            goodEntity.addComponent(goodComp);

            assertNull(assets.get(badComp.getModelPath()));
            assertNotNull(assets.info(badComp.getModelPath()).error());
            assertNotNull(assets.get(goodComp.getModelPath()));
            assertEquals(2, scene.getAllEntities().size());
        } finally {
            assets.dispose();
        }
    }

    @Test
    void shouldGracefullyRejectAll208AffectedGobkitHumanModelsWithDiagnostics() throws IOException {
        Path cartoonDir = Path.of("../assets/cartoon-style");
        assertTrue(Files.isDirectory(cartoonDir), "Expected assets/cartoon-style directory");

        List<Path> humanArchives = new ArrayList<>();
        try (var stream = Files.list(cartoonDir)) {
            stream.filter(p -> {
                String name = p.getFileName().toString();
                return name.startsWith("gobkit-human") && name.endsWith(".zip")
                    && !name.equals("gobkit-human006-pack.zip")
                    && !name.equals("gobkit-human010-pack.zip");
            }).sorted().forEach(humanArchives::add);
        }
        assertEquals(26, humanArchives.size(), "Expected 26 Gobkit human archives with 7 morph targets");

        int checked = 0;
        Path scratchDir = tempRoot.resolve("gobkit-check");
        Files.createDirectories(scratchDir);

        for (Path archive : humanArchives) {
            try (ZipFile zip = new ZipFile(archive.toFile())) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (entry.isDirectory() || !entry.getName().toLowerCase().endsWith(".glb")) {
                        continue;
                    }
                    String safeName = Path.of(entry.getName()).getFileName().toString();
                    Path extracted = scratchDir.resolve(safeName);
                    try (InputStream in = zip.getInputStream(entry)) {
                        Files.write(extracted, in.readAllBytes());
                    }
                    ModelAssets one = new ModelAssets(scratchDir.toFile());
                    try {
                        assertNull(one.get(safeName), "Expected " + archive.getFileName() + "/" + safeName + " to be rejected");
                        String error = one.info(safeName).error();
                        assertNotNull(error, "Expected diagnostic error for " + safeName);
                        assertTrue(error.contains("morph-target") && error.contains("CART-003"),
                            "Unexpected error for " + safeName + ": " + error);
                    } finally {
                        one.dispose();
                        Files.deleteIfExists(extracted);
                    }
                    checked++;
                }
            }
        }
        assertEquals(EXPECTED_AFFECTED_GOBKIT_MODELS, checked, "All 208 affected Gobkit human models must be verified");
    }

    private static int countMorphAttributes(ModelAssets.LoadedModel loaded) {
        int count = 0;
        for (Mesh mesh : loaded.model().meshes) {
            VertexAttributes attrs = mesh.getVertexAttributes();
            for (int i = 0; i < attrs.size(); i++) {
                VertexAttribute a = attrs.get(i);
                if (a.usage == PBRVertexAttributes.Usage.PositionTarget
                    || a.usage == PBRVertexAttributes.Usage.NormalTarget
                    || a.usage == PBRVertexAttributes.Usage.TangentTarget) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Builds a minimal glTF 2.0 triangle with {@code targetCount} position+normal morph targets. */
    private static String morphedTriangleGltf(int targetCount) {
        float[] positions = {0, 0, 0, 1, 0, 0, 0, 1, 0};
        float[] normals = {0, 0, 1, 0, 0, 1, 0, 0, 1};
        float[] deltaPos = {0, 0.1f, 0, 0, 0.1f, 0, 0, 0.1f, 0};
        float[] deltaNorm = {0, 0, 0, 0, 0, 0, 0, 0, 0};
        short[] indices = {0, 1, 2};

        ByteBuffer buf = ByteBuffer.allocate(512).order(ByteOrder.LITTLE_ENDIAN);
        int posOff = buf.position();
        for (float f : positions) buf.putFloat(f);
        int normOff = buf.position();
        for (float f : normals) buf.putFloat(f);
        int dPosOff = buf.position();
        for (float f : deltaPos) buf.putFloat(f);
        int dNormOff = buf.position();
        for (float f : deltaNorm) buf.putFloat(f);
        int idxOff = buf.position();
        for (short s : indices) buf.putShort(s);
        int len = buf.position();
        byte[] bytes = new byte[len];
        buf.flip();
        buf.get(bytes);
        String uri = "data:application/octet-stream;base64," + Base64.getEncoder().encodeToString(bytes);

        StringBuilder targets = new StringBuilder("[");
        StringBuilder weights = new StringBuilder("[");
        for (int i = 0; i < targetCount; i++) {
            if (i > 0) {
                targets.append(',');
                weights.append(',');
            }
            targets.append("{\"POSITION\":2,\"NORMAL\":3}");
            weights.append("0.0");
        }
        targets.append(']');
        weights.append(']');

        return "{\"asset\":{\"version\":\"2.0\"},\"scene\":0,\"scenes\":[{\"nodes\":[0]}],"
            + "\"nodes\":[{\"mesh\":0,\"name\":\"Morphed\"}],"
            + "\"meshes\":[{\"weights\":" + weights + ",\"primitives\":[{\"attributes\":{\"POSITION\":0,\"NORMAL\":1},"
            + "\"indices\":4,\"targets\":" + targets + "}]}],"
            + "\"buffers\":[{\"uri\":\"" + uri + "\",\"byteLength\":" + len + "}],"
            + "\"bufferViews\":["
            + "{\"buffer\":0,\"byteOffset\":" + posOff + ",\"byteLength\":36},"
            + "{\"buffer\":0,\"byteOffset\":" + normOff + ",\"byteLength\":36},"
            + "{\"buffer\":0,\"byteOffset\":" + dPosOff + ",\"byteLength\":36},"
            + "{\"buffer\":0,\"byteOffset\":" + dNormOff + ",\"byteLength\":36},"
            + "{\"buffer\":0,\"byteOffset\":" + idxOff + ",\"byteLength\":6}],"
            + "\"accessors\":["
            + "{\"bufferView\":0,\"componentType\":5126,\"count\":3,\"type\":\"VEC3\",\"min\":[0,0,0],\"max\":[1,1,0]},"
            + "{\"bufferView\":1,\"componentType\":5126,\"count\":3,\"type\":\"VEC3\"},"
            + "{\"bufferView\":2,\"componentType\":5126,\"count\":3,\"type\":\"VEC3\",\"min\":[0,0.1,0],\"max\":[0,0.1,0]},"
            + "{\"bufferView\":3,\"componentType\":5126,\"count\":3,\"type\":\"VEC3\"},"
            + "{\"bufferView\":4,\"componentType\":5123,\"count\":3,\"type\":\"SCALAR\"}]}";
    }

    /** Builds a glTF whose morph target references a non-existent accessor index. */
    private static String malformedMorphGltf() {
        return "{\"asset\":{\"version\":\"2.0\"},\"scene\":0,\"scenes\":[{\"nodes\":[0]}],"
            + "\"nodes\":[{\"mesh\":0,\"name\":\"BrokenMorph\"}],"
            + "\"meshes\":[{\"primitives\":[{\"attributes\":{\"POSITION\":0},\"targets\":[{\"POSITION\":99}]}]}],"
            + "\"buffers\":[{\"uri\":\"data:application/octet-stream;base64,AAAAAAAAAAAAAAAA\",\"byteLength\":12}],"
            + "\"bufferViews\":[{\"buffer\":0,\"byteOffset\":0,\"byteLength\":12}],"
            + "\"accessors\":[{\"bufferView\":0,\"componentType\":5126,\"count\":1,\"type\":\"VEC3\"}]}";
    }
}
