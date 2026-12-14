package io.github.ldev22live.gdxunity.editor.core.project.contract;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;

/**
 * Makes the {@link ProjectStore} for a project folder the editor opens (TD-116 gap G3, roadmap PROD-003). The editor's Open and Save
 * ({@code SceneFileController}) take their store from a factory instead of constructing one, so a later store (a cloud working copy,
 * roadmap A16) is a different factory, not a change to the editor. Local folders use {@link #desktop}, which stays the default.
 */
@FunctionalInterface
public interface ProjectStoreFactory {
    /**
     * The store for the project folder {@code projectRoot}.
     *
     * @param clientVersion the editor's version, recorded in each saved revision
     * @throws IOException when the store cannot be made for that folder
     */
    ProjectStore create(Path projectRoot, String clientVersion) throws IOException;

    /**
     * The desktop's folder store with the TD-116 manifest rules ({@link LocalProjectStore#forEditor}): every declared project file is
     * listed (G5), and third-party files carry their licence record ids (G6).
     *
     * @param licenceLibrary the editor's own library folder, whose {@code licenses/manifest.json} supplies records for unchanged copies
     *                       of its files that a project has no record for; null for none
     */
    static ProjectStoreFactory desktop(Path licenceLibrary) {
        return (projectRoot, clientVersion) -> LocalProjectStore.forEditor(projectRoot, CapabilityPolicy.desktop(), clientVersion,
            Clock.systemUTC(), licenceLibrary);
    }
}
