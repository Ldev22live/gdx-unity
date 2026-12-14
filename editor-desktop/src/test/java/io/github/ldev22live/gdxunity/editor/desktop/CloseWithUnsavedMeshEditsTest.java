package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.file.EditorDialogService;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshDraftKeeper;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshPartEditor;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshSaveSession;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshWorkspace;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.sculpt.StaticMeshImport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A09-D2 (first noted in A06): closing the editor must not silently lose Customize mesh edits that are kept but not saved. With
 * such edits the close asks first; Cancel (or no way to ask) keeps the editor open and says where to save. With none, or after
 * Save, the close goes on without a question.
 */
class CloseWithUnsavedMeshEditsTest {
    private static final String SOURCE = "thirdparty/wall.gltf";

    @TempDir
    Path root;

    private final MeshDraftKeeper drafts = new MeshDraftKeeper();
    private EditorState state;
    private Entity wall;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    @BeforeEach
    void openWall() throws IOException {
        String original = StaticMeshImport.read(Path.of("..", "assets"),
            Path.of("thirdparty/kenney/building-kit/Models/GLB format/wall.glb")).modelJson();
        Files.createDirectory(root.resolve("thirdparty"));
        Files.writeString(root.resolve(SOURCE), original);
        state = new EditorState();
        Scene scene = new Scene("World");
        wall = scene.createEntity("Wall");
        wall.addComponent(new ModelComponent(SOURCE));
        state.setActiveScene(scene);
    }

    private MeshSaveSession editWall() throws IOException {
        MeshSaveSession session = drafts.session(wall, () -> new MeshSaveSession(root, new MeshWorkspace(root, wall).open(wall)));
        assertTrue(session.drafts().getFirst().apply(MeshPartEditor.Tool.Extrude, MeshPartEditor.Kind.Face, 0, .2f, 0, 0));
        return session;
    }

    /** Answers every confirmation with {@code answer} and records the questions. */
    private static final class Answering implements EditorDialogService {
        final boolean answer;
        final List<String> asked = new ArrayList<>();

        Answering(boolean answer) {
            this.answer = answer;
        }

        @Override
        public boolean confirm(String title, String message) {
            asked.add(title + ": " + message);
            return answer;
        }

        @Override
        public Optional<File> chooseOpenFile(String title, File initialDirectory, String filterDescription, String extension) {
            return Optional.empty();
        }

        @Override
        public Optional<File> chooseSaveFile(String title, File suggestedFile, String filterDescription, String extension) {
            return Optional.empty();
        }

        @Override
        public UnsavedChangesChoice askUnsavedChanges(String documentName) {
            return UnsavedChangesChoice.CANCEL;
        }

        @Override
        public void showError(String title, String message) {
        }
    }

    @Test
    void shouldKeepTheEditorOpenWhenClosingWithUnsavedMeshEditsIsCancelled() throws IOException {
        editWall();
        Answering cancel = new Answering(false);

        assertFalse(EditorApplication.confirmDiscardMeshEdits(drafts, cancel, state), "Cancel keeps the editor open");

        assertEquals(1, cancel.asked.size(), "the user was asked");
        assertTrue(cancel.asked.getFirst().contains("Wall"), "the question names the part: " + cancel.asked.getFirst());
        assertTrue(state.getStatusMessage().contains("Customize > Edit 3D Model"), state.getStatusMessage());
        assertEquals(List.of("Wall"), drafts.unsavedParts(), "the edits are still kept");
    }

    @Test
    void shouldCloseWhenTheUserAgreesToLoseUnsavedMeshEdits() throws IOException {
        editWall();
        Answering agree = new Answering(true);

        assertTrue(EditorApplication.confirmDiscardMeshEdits(drafts, agree, state));
        assertEquals(1, agree.asked.size());
    }

    @Test
    void shouldNotCloseWithUnsavedMeshEditsWhenNoDialogCanAsk() throws IOException {
        editWall();

        assertFalse(EditorApplication.confirmDiscardMeshEdits(drafts, null, state), "never lose edits without asking");
    }

    @Test
    void shouldCloseWithoutAskingWhenNoMeshEditIsUnsaved() throws IOException {
        Answering never = new Answering(false);
        assertTrue(EditorApplication.confirmDiscardMeshEdits(drafts, never, state), "nothing edited");

        MeshSaveSession session = editWall();
        drafts.markSaved(session);
        assertTrue(EditorApplication.confirmDiscardMeshEdits(drafts, never, state), "edits saved");
        assertTrue(never.asked.isEmpty(), "no question when nothing would be lost");
    }
}
