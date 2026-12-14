import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.project.contract.CapabilityPolicy;
import io.github.ldev22live.gdxunity.editor.core.project.contract.LocalProjectStore;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectStore;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.lang.management.ThreadMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;
import java.util.Set;

/**
 * PROD-003 verification benchmark: reopen and save one scene through LocalProjectStore.forEditor, the store the editor uses, on the
 * calling thread (as the editor does). Per run: wall time, this thread's CPU time, and peak heap. Args: project scene library runs
 */
public class SaveBench {
    public static void main(String[] args) throws Exception {
        GdxNativesLoader.load();
        Path root = Path.of(args[0]);
        String scene = args[1];
        Path library = Path.of(args[2]);
        int runs = Integer.parseInt(args[3]);
        String text = Files.readString(root.resolve(scene));
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        System.out.println("run,open_ms,open_cpu_ms,save_ms,save_cpu_ms,peak_heap_mb,assets,manifest_bytes");
        for (int i = 1; i <= runs; i++) {
            System.gc();
            for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
                if (pool.getType() == MemoryType.HEAP) pool.resetPeakUsage();
            }
            ProjectStore store = LocalProjectStore.forEditor(root, CapabilityPolicy.desktop(), "prod003-bench", Clock.systemUTC(), library);
            long c0 = threads.getCurrentThreadCpuTime(), t0 = System.nanoTime();
            ProjectStore.OpenResult opened = store.open();
            long c1 = threads.getCurrentThreadCpuTime(), t1 = System.nanoTime();
            ProjectStore.SaveResult result = store.save(opened.revision(), Map.of(scene, text), Set.of(), false);
            long c2 = threads.getCurrentThreadCpuTime(), t2 = System.nanoTime();
            if (!(result instanceof ProjectStore.SaveResult.Saved saved)) throw new IllegalStateException("not saved: " + result);
            long peak = 0;
            for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
                if (pool.getType() == MemoryType.HEAP) peak += pool.getPeakUsage().getUsed();
            }
            System.out.printf("%d,%.0f,%.0f,%.0f,%.0f,%d,%d,%d%n", i, (t1 - t0) / 1e6, (c1 - c0) / 1e6, (t2 - t1) / 1e6, (c2 - c1) / 1e6,
                peak / (1024 * 1024), saved.manifest().assets().size(), Files.size(root.resolve("project-manifest.json")));
        }
    }
}
