package io.pengudev.opencomputers.server.machine.luac;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;

import net.minecraftforge.fml.loading.FMLPaths;

import li.cil.repack.com.naef.jnlua.LuaState;
import li.cil.repack.com.naef.jnlua.LuaStateFiveFour;
import li.cil.repack.com.naef.jnlua.LuaStateFiveThree;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Random;

/**
 * Creates native Lua states for one Lua version: finds the native library for the platform, extracts it from the
 * mod's assets (libraries can't be loaded from inside a jar) and loads it, then sets up and sandboxes new states.
 */
public abstract class LuaStateFactory {

    public static final LuaStateFactory LUA52 = new LuaStateFactory("52") {

        @Override
        protected LuaState create(@Nullable Integer maxMemory) {
            return maxMemory == null ? new LuaState() : new LuaState(maxMemory);
        }

        @Override
        protected void openLibs(LuaState state) {
            state.openLib(LuaState.Library.BASE);
            state.openLib(LuaState.Library.BIT32);
            state.openLib(LuaState.Library.COROUTINE);
            state.openLib(LuaState.Library.DEBUG);
            state.openLib(LuaState.Library.ERIS);
            state.openLib(LuaState.Library.MATH);
            state.openLib(LuaState.Library.STRING);
            state.openLib(LuaState.Library.TABLE);
            state.pop(8);
        }
    };

    public static final LuaStateFactory LUA53 = new LuaStateFactory("53") {

        @Override
        protected LuaState create(@Nullable Integer maxMemory) {
            return maxMemory == null ? new LuaStateFiveThree() : new LuaStateFiveThree(maxMemory);
        }

        @Override
        protected void openLibs(LuaState state) {
            openLibs53Plus(state);
        }
    };

    public static final LuaStateFactory LUA54 = new LuaStateFactory("54") {

        @Override
        protected LuaState create(@Nullable Integer maxMemory) {
            return maxMemory == null ? new LuaStateFiveFour() : new LuaStateFiveFour(maxMemory);
        }

        @Override
        protected void openLibs(LuaState state) {
            openLibs53Plus(state);
        }
    };

    private static void openLibs53Plus(LuaState state) {
        state.openLib(LuaState.Library.BASE);
        state.openLib(LuaState.Library.COROUTINE);
        state.openLib(LuaState.Library.DEBUG);
        state.openLib(LuaState.Library.ERIS);
        state.openLib(LuaState.Library.MATH);
        state.openLib(LuaState.Library.STRING);
        state.openLib(LuaState.Library.TABLE);
        state.openLib(LuaState.Library.UTF8);
        state.pop(8);
    }

    private static final String LIBRARY_FOLDER = "/assets/oc_overclocked/lib/";

    private final String version;
    private @Nullable Boolean available;
    private @Nullable Path library;

    private LuaStateFactory(String version) {
        this.version = version;
    }

    /** The Lua version, e.g. "53". */
    public String version() {
        return version;
    }

    protected abstract LuaState create(@Nullable Integer maxMemory);

    protected abstract void openLibs(LuaState state);

    /** Whether the native library for this version could be loaded. Tries loading it on first use. */
    public boolean isAvailable() {
        synchronized (LuaStateFactory.class) {
            if (available == null) {
                available = init();
            }
            return available;
        }
    }

    // ----------------------------------------------------------------------- //
    // Native library

    /** E.g. {@code libjnlua53-linux-x86_64.so}. */
    String libraryName() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String extension = os.contains("mac") ? ".dylib" : os.contains("win") ? ".dll" : ".so";
        return "libjnlua" + version + "-" + platform() + extension;
    }

    private static String platform() {
        String forced = ConfigModules.get(LuaConfig.class).forcedNativeLibPlatform();
        if (forced != null) {
            return forced;
        }
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String system;
        if (os.contains("freebsd")) system = "freebsd";
        else if (os.contains("netbsd")) system = "netbsd";
        else if (os.contains("openbsd")) system = "openbsd";
        else if (os.contains("sunos") || os.contains("solaris")) system = "solaris";
        else if (os.contains("linux")) system = "linux";
        else if (os.contains("mac")) system = "darwin";
        else if (os.contains("win")) system = "windows";
        else system = "unknown";

        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String architecture;
        if (arch.startsWith("aarch64")) architecture = "aarch64";
        else if (arch.startsWith("arm")) architecture = "arm";
        else if (arch.startsWith("x86_64") || arch.startsWith("amd64")) architecture = "x86_64";
        else if (arch.startsWith("x86") || arch.startsWith("i386") || arch.startsWith("i686")) architecture = "x86";
        else architecture = "unknown";
        return system + "-" + architecture;
    }

    private boolean init() {
        LuaConfig config = ConfigModules.get(LuaConfig.class);
        String name = libraryName();
        try {
            library = findOverride(config, name);
            if (library == null) {
                library = extract(name, config);
            }
            if (library == null) {
                OpenComputers.log().warn("Native library '{}' not found.", name);
                return false;
            }
            loadLibrary(library.toAbsolutePath().toString());
            create(null).close();
            OpenComputers.log().info("Found a compatible native library: '{}'.", library.getFileName());
            return true;
        } catch (Throwable t) {
            if (config.logFullNativeLibLoadErrors) {
                OpenComputers.log().warn("Could not load native library '{}'.", name, t);
            } else {
                OpenComputers.log().info("Could not load native library '{}'.", name);
            }
            return false;
        }
    }

    private static @Nullable Method jnluaLoader;

    /**
     * Loads the library for JNLua's class loader. A JNI library is bound to the class loader of the class that calls
     * {@link System#load}, and JNLua's native methods only link against libraries bound to its own loader. In the
     * built mod JNLua is shaded into the mod jar, so that's ours; in dev runs it's on the plain classpath, so the call
     * has to come from a class defined in JNLua's loader.
     */
    private static void loadLibrary(String path) throws ReflectiveOperationException {
        if (LuaState.class.getClassLoader() == LuaStateFactory.class.getClassLoader()) {
            System.load(path);
            return;
        }
        if (jnluaLoader == null) {
            Class<?> loader = MethodHandles.privateLookupIn(LuaState.class, MethodHandles.lookup())
                    .defineClass(loaderClassBytes(LuaState.class.getPackageName()));
            jnluaLoader = loader.getMethod("load", String.class);
        }
        try {
            jnluaLoader.invoke(null, path);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) throw error;
            throw e;
        }
    }

    private static byte[] loaderClassBytes(String packageName) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER,
                packageName.replace('.', '/') + "/OcoNativeLoader", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "load",
                "(Ljava/lang/String;)V", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "load", "(Ljava/lang/String;)V", false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static @Nullable Path findOverride(LuaConfig config, String name) {
        String folder = config.forcedNativeLibPath();
        if (folder == null) {
            return null;
        }
        Path candidate = Path.of(folder).resolve(name);
        if (Files.isReadable(candidate)) {
            OpenComputers.log().info("Found forced-path native library {}.", candidate);
            return candidate;
        }
        OpenComputers.log().warn("forceNativeLibPathFirst is set, but {} was not found there. Falling back to the " +
                "built-in libraries.", name);
        return null;
    }

    /**
     * Copies the library to a folder on disk. The file name includes a hash of its contents, so an identical
     * library extracted earlier (e.g. by another game instance, which may have it locked) is reused, and copies
     * of other versions are cleaned up.
     */
    private static @Nullable Path extract(String name, LuaConfig config) throws IOException {
        byte[] bytes;
        try (InputStream in = LuaStateFactory.class.getResourceAsStream(LIBRARY_FOLDER + name)) {
            if (in == null) {
                return null;
            }
            bytes = in.readAllBytes();
        }
        Path folder = nativesFolder(config);
        Files.createDirectories(folder);
        String stem = name.substring(0, name.lastIndexOf('.'));
        String extension = name.substring(name.lastIndexOf('.'));
        Path target = folder.resolve(stem + "-" + hash(bytes) + extension);

        // Remove copies of other versions of this library.
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, stem + "-*" + extension)) {
            for (Path file : files) {
                if (!file.equals(target)) {
                    try {
                        Files.deleteIfExists(file);
                    } catch (IOException ignored) {} // Probably in use by another instance.
                }
            }
        }

        if (!Files.exists(target)) {
            Path temporary = Files.createTempFile(folder, stem, ".tmp");
            try {
                Files.write(temporary, bytes);
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
            // Allow other users to load it too, for multi-user server setups.
            target.toFile().setReadable(true, false);
            target.toFile().setExecutable(true, false);
        }
        return target;
    }

    private static Path nativesFolder(LuaConfig config) {
        if (!config.nativeInTmpDir) {
            try {
                return FMLPaths.GAMEDIR.get().resolve("oc_overclocked").resolve("natives");
            } catch (RuntimeException | LinkageError ignored) {
                // Not running in FML, e.g. in tests.
            }
        }
        return Path.of(System.getProperty("java.io.tmpdir")).resolve("oc_overclocked-natives");
    }

    private static String hash(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ----------------------------------------------------------------------- //
    // States

    /** A new, sandboxed state, or null if the native library isn't available or the state couldn't be created. */
    public @Nullable LuaState createState() {
        if (!isAvailable()) {
            return null;
        }
        LuaConfig config = ConfigModules.get(LuaConfig.class);
        LuaState state;
        try {
            synchronized (LuaStateFactory.class) {
                state = create(config.disableMemoryLimit ? null : Integer.MAX_VALUE);
            }
        } catch (UnsatisfiedLinkError e) {
            OpenComputers.log().error("Failed loading the native libraries.", e);
            return null;
        } catch (Throwable t) {
            OpenComputers.log().warn("Failed creating Lua state.", t);
            return null;
        }
        try {
            openLibs(state);

            if (!config.disableLocaleChanging) {
                state.openLib(LuaState.Library.OS);
                state.getField(-1, "setlocale");
                state.pushString("C");
                state.call(1, 0);
                state.pop(1);
            }

            // A table for our own os functions; the real os library stays inaccessible.
            state.newTable();
            state.setGlobal("os");

            // Remove compatibility entries.
            state.pushNil();
            state.setGlobal("unpack");
            state.pushNil();
            state.setGlobal("loadstring");
            state.getGlobal("math");
            state.pushNil();
            state.setField(-2, "log10");
            state.pop(1);
            state.getGlobal("table");
            state.pushNil();
            state.setField(-2, "maxn");
            state.pop(1);

            // Remove functions we don't need and that are dangerous.
            state.pushNil();
            state.setGlobal("dofile");
            state.pushNil();
            state.setGlobal("loadfile");

            // Each state gets its own random generator: C's rand() can be terrible and isn't thread-safe.
            state.getGlobal("math");
            Random random = new Random();
            state.pushJavaFunction(lua -> {
                double r = random.nextDouble();
                switch (lua.getTop()) {
                    case 0 -> lua.pushNumber(r);
                    case 1 -> {
                        double upper = lua.checkNumber(1);
                        lua.checkArg(1, 1 <= upper, ErrorMessage.INTERVAL_IS_EMPTY);
                        lua.pushNumber(Math.floor(r * upper) + 1);
                    }
                    case 2 -> {
                        double lower = lua.checkNumber(1);
                        double upper = lua.checkNumber(2);
                        lua.checkArg(2, lower <= upper, ErrorMessage.INTERVAL_IS_EMPTY);
                        lua.pushNumber(Math.floor(r * (upper - lower + 1)) + lower);
                    }
                    default -> throw new IllegalArgumentException("wrong number of arguments");
                }
                return 1;
            });
            state.setField(-2, "random");
            state.pushJavaFunction(lua -> {
                random.setSeed(lua.checkInteger(1));
                return 0;
            });
            state.setField(-2, "randomseed");
            state.pop(1);

            return state;
        } catch (Throwable t) {
            OpenComputers.log().warn("Failed creating Lua state.", t);
            state.close();
            return null;
        }
    }
}
