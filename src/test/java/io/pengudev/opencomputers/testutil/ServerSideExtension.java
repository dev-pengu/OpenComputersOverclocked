package io.pengudev.opencomputers.testutil;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.config.module.GraphicsCardConfig;
import io.pengudev.opencomputers.config.module.InternetConfig;
import io.pengudev.opencomputers.config.module.LuaConfig;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraftforge.fml.util.thread.SidedThreadGroups;

import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs unit tests without a running game:
 * <ul>
 * <li>Installs fresh config module instances (with default values) before each test, since the config library
 * isn't initialized outside of FML. Tests may change their fields; see {@link #config(Class)}.</li>
 * <li>Runs each test method on a thread in Forge's server thread group, because nodes are only created on the
 * server side (see {@code EffectiveSide}).</li>
 * </ul>
 */
public final class ServerSideExtension implements BeforeEachCallback, InvocationInterceptor {

    private static final Class<?>[] CONFIG_MODULES = { PowerConfig.class, NetworkConfig.class, FileSystemConfig.class,
            ComputerConfig.class, LuaConfig.class, GraphicsCardConfig.class, InternetConfig.class };

    @Override
    public void beforeEach(ExtensionContext context) throws Exception {
        Map<Class<?>, Object> instances = configInstances();
        for (Class<?> module : CONFIG_MODULES) {
            instances.put(module, module.getConstructor().newInstance());
        }
    }

    /** The config module instance the current test runs with. */
    public static <T> T config(Class<T> module) {
        return ConfigModules.get(module);
    }

    @SuppressWarnings("unchecked")
    private static Map<Class<?>, Object> configInstances() throws ReflectiveOperationException {
        Field field = ConfigModules.class.getDeclaredField("INSTANCES");
        field.setAccessible(true);
        return (Map<Class<?>, Object>) field.get(null);
    }

    // Test methods and their per-test lifecycle methods, since @BeforeEach set-up commonly creates nodes too.

    @Override
    public void interceptTestMethod(Invocation<Void> invocation, ReflectiveInvocationContext<Method> invocationContext,
                                    ExtensionContext extensionContext) throws Throwable {
        runOnServerThread(invocation);
    }

    @Override
    public void interceptBeforeEachMethod(Invocation<Void> invocation,
                                          ReflectiveInvocationContext<Method> invocationContext,
                                          ExtensionContext extensionContext) throws Throwable {
        runOnServerThread(invocation);
    }

    @Override
    public void interceptAfterEachMethod(Invocation<Void> invocation,
                                         ReflectiveInvocationContext<Method> invocationContext,
                                         ExtensionContext extensionContext) throws Throwable {
        runOnServerThread(invocation);
    }

    private static void runOnServerThread(Invocation<Void> invocation) throws Throwable {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread thread = new Thread(SidedThreadGroups.SERVER, () -> {
            try {
                invocation.proceed();
            } catch (Throwable t) {
                failure.set(t);
            }
        }, "Test Server Thread");
        thread.start();
        thread.join();
        if (failure.get() != null) {
            throw failure.get();
        }
    }
}
