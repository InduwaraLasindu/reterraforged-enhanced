import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Read-only test diagnostic for Distant Horizons SeedGen 0.9.1. Its normal
 * integrated server log skips the first 249 completed sections. Never rewrite
 * classes, initialize an extra generator, or request additional terrain.
 */
public final class SeedGenProbe {
    private static final String GENERATOR = "mobius.seedrenderer.dh.SeedWorldGenerator";

    public static void premain(String options, Instrumentation instrumentation) {
        if (!"rtf-test".equals(System.getProperty("rtf.clienttest"))) return;
        Thread reader = new Thread(() -> observe(instrumentation), "Enhanced SeedGen diagnostic");
        reader.setDaemon(true);
        reader.start();
    }

    private static void observe(Instrumentation instrumentation) {
        try {
            // Wait through startup. Look up the actual mod class across both
            // loaders without trying to load a second copy on the system path.
            Thread.sleep(30_000);
            while (true) {
                for (Class<?> type : instrumentation.getAllLoadedClasses()) {
                    if (!GENERATOR.equals(type.getName())) continue;
                    Field field = type.getDeclaredField("TOTAL_SECTIONS");
                    // A named loader module may keep the diagnostic field private.
                    if (!field.trySetAccessible() && instrumentation.isModifiableModule(type.getModule())) {
                        instrumentation.redefineModule(type.getModule(), Set.of(), Map.of(),
                                Map.of(type.getPackageName(), Set.of(SeedGenProbe.class.getModule())), Set.of(), Map.of());
                    }
                    if (field.getType() != AtomicLong.class || !field.trySetAccessible()) {
                        System.out.println("[RTF SeedGen probe] counter unavailable");
                        return;
                    }
                    sample((AtomicLong) field.get(null));
                    return;
                }
                Thread.sleep(10_000);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            System.out.println("[RTF SeedGen probe] counter unavailable: " + error);
        }
    }

    private static void sample(AtomicLong counter) throws InterruptedException {
        long previous = -1;
        while (true) {
            long completed = counter.get();
            if (completed != previous) {
                System.out.println("[RTF SeedGen probe] completed sections=" + completed);
                previous = completed;
            }
            Thread.sleep(10_000);
        }
    }
}
