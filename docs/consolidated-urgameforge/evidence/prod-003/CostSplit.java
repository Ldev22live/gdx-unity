import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.project.contract.AssetInventory;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectPaths;

import java.nio.file.Path;
import java.util.List;

/** Splits a G5 save's cost: listing declared files, hashing them, and resolving each path (ProjectPaths.resolve, real-path calls). */
public class CostSplit {
    public static void main(String[] args) throws Exception {
        GdxNativesLoader.load();
        Path root = Path.of(args[0]);
        for (int run = 1; run <= 2; run++) {
            long t0 = System.nanoTime();
            List<String> files = AssetInventory.declaredFiles(root);
            long t1 = System.nanoTime();
            for (String f : files) AssetInventory.sha256(root.resolve(f));
            long t2 = System.nanoTime();
            for (String f : files) ProjectPaths.resolve(root, f);
            long t3 = System.nanoTime();
            for (String f : files) root.resolve(f).toRealPath();
            long t4 = System.nanoTime();
            System.out.printf("run %d: files=%d list=%.0f ms, sha256 all=%.0f ms, ProjectPaths.resolve all=%.0f ms, toRealPath all=%.0f ms%n",
                run, files.size(), (t1 - t0) / 1e6, (t2 - t1) / 1e6, (t3 - t2) / 1e6, (t4 - t3) / 1e6);
        }
    }
}
