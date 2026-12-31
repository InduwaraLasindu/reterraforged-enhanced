import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;

import static java.lang.constant.ConstantDescs.*;

/** Allow idle Architectury development workers to retire after transformation on Java 25. */
public final class PlaytestPools implements ClassFileTransformer {
    private static final String PREFIX = "dev/architectury/transformer/";
    private static final String CLASSPATH = PREFIX + "transformers/classpath/ReadClasspathProviderImpl";
    private static final String REMAPPER = PREFIX + "shadowed/impl/dev/architectury/tinyremapper/TinyRemapper";

    public static void premain(String options, Instrumentation instrumentation) {
        if ("rtf-test".equals(System.getProperty("rtf.clienttest"))) {
            instrumentation.addTransformer(new PlaytestPools());
        }
    }

    @Override
    public byte[] transform(ClassLoader loader, String name, Class<?> type, ProtectionDomain domain, byte[] bytes) {
        if (!CLASSPATH.equals(name) && !REMAPPER.equals(name)) return null;
        ClassFile cf = ClassFile.of();
        ClassDesc pool = ClassDesc.of("java.util.concurrent.ThreadPoolExecutor");
        ClassDesc unit = ClassDesc.of("java.util.concurrent.TimeUnit");
        return cf.transformClass(cf.parse(bytes), ClassTransform.transformingMethodBodies((code, element) -> {
            code.with(element);
            if (element instanceof InvokeInstruction call && call.opcode() == Opcode.INVOKESTATIC
                    && call.owner().asInternalName().equals("java/util/concurrent/Executors")
                    && call.name().equalsString("newFixedThreadPool")
                    && call.type().equalsString("(I)Ljava/util/concurrent/ExecutorService;")) {
                // Leave queued and running work alone. New tasks can restart idle workers.
                // Only refer to JDK types from the development launcher's class loader.
                code.checkcast(pool).dup().ldc(5L).getstatic(unit, "SECONDS", unit)
                        .invokevirtual(pool, "setKeepAliveTime", MethodTypeDesc.of(CD_void, CD_long, unit))
                        .dup().iconst_1().invokevirtual(pool, "allowCoreThreadTimeOut", MethodTypeDesc.of(CD_void, CD_boolean));
                System.out.println("[RTF playtest] Enabled idle worker timeout in " + name);
            }
        }));
    }
}
