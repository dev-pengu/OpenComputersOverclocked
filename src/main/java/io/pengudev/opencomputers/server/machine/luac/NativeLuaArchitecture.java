package io.pengudev.opencomputers.server.machine.luac;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.ExecutionResult;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.Signal;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;
import io.pengudev.opencomputers.server.machine.MachineImpl;
import io.pengudev.opencomputers.server.machine.lua.LuaCallbackError;
import io.pengudev.opencomputers.server.machine.lua.LuaSupport;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import li.cil.repack.com.naef.jnlua.LuaGcMetamethodException;
import li.cil.repack.com.naef.jnlua.LuaMemoryAllocationException;
import li.cil.repack.com.naef.jnlua.LuaRuntimeException;
import li.cil.repack.com.naef.jnlua.LuaState;
import li.cil.repack.com.naef.jnlua.LuaType;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Runs the Lua kernel ({@code machine.lua}) in a native Lua state. The state is persisted with Eris when the
 * machine saves, so running programs continue after the world is loaded again.
 * <p>
 * The kernel runs as a coroutine, always at stack index 1. It yields to the machine to sleep, shut down, or make
 * a synchronized call (a function, called on the server thread, whose result table is passed back on resume).
 */
public abstract class NativeLuaArchitecture implements Architecture {

    @Architecture.Name("Lua 5.2")
    public static class Lua52 extends NativeLuaArchitecture {

        public Lua52(Machine machine) {
            super(machine);
        }

        @Override
        protected LuaStateFactory factory() {
            return LuaStateFactory.LUA52;
        }
    }

    @Architecture.Name("Lua 5.3")
    public static class Lua53 extends NativeLuaArchitecture {

        public Lua53(Machine machine) {
            super(machine);
        }

        @Override
        protected LuaStateFactory factory() {
            return LuaStateFactory.LUA53;
        }
    }

    @Architecture.Name("Lua 5.4")
    public static class Lua54 extends NativeLuaArchitecture {

        public Lua54(Machine machine) {
            super(machine);
        }

        @Override
        protected LuaStateFactory factory() {
            return LuaStateFactory.LUA54;
        }
    }

    final Machine machine;
    @Nullable
    LuaState lua;
    /** The kernel's own memory use, which is granted on top of the installed memory. Zero until it booted. */
    int kernelMemory;
    double ramScale = 1.0;
    private final NativePersistence persistence = new NativePersistence(this);

    protected NativeLuaArchitecture(Machine machine) {
        this.machine = machine;
    }

    protected abstract LuaStateFactory factory();

    private static boolean limitMemory() {
        return !ConfigModules.get(LuaConfig.class).disableMemoryLimit;
    }

    // ----------------------------------------------------------------------- //
    // Callback helpers

    /** Calls the function and pushes its results the way the kernel expects. Returns the number pushed. */
    int invoke(LuaState state, Callable<Object @Nullable []> function) {
        try {
            Object[] results = function.call();
            state.pushBoolean(true);
            if (results == null) {
                return 1;
            }
            for (Object result : results) {
                NativeLuaValues.push(state, result);
            }
            return 1 + results.length;
        } catch (Throwable e) {
            LuaCallbackError error = LuaCallbackError.of(e);
            switch (error.kind()) {
                case RETRY -> {
                    return 0;
                }
                case ERROR -> {
                    state.pushBoolean(false);
                    state.pushString(error.message());
                    return 2;
                }
                default -> {
                    state.pushBoolean(true);
                    state.pushNil();
                    state.pushString(error.message());
                    if (error.trace() != null) {
                        state.pushString(error.trace());
                        return 4;
                    }
                    return 3;
                }
            }
        }
    }

    /** Pushes the documentation returned by the supplier, or nil and an error. */
    static int documentation(LuaState state, Supplier<@Nullable String> doc) {
        try {
            String value = doc.get();
            if (value == null || value.isEmpty()) {
                state.pushNil();
            } else {
                state.pushString(value);
            }
            return 1;
        } catch (Throwable t) {
            state.pushNil();
            state.pushString(t.getMessage() != null ? t.getMessage() : t.toString());
            return 2;
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isInitialized() {
        return kernelMemory > 0;
    }

    @Override
    public boolean recomputeMemory(Iterable<ItemStack> components) {
        int memory = memoryInBytes(components);
        LuaState state = lua;
        if (state != null && limitMemory()) {
            state.setTotalMemory(Integer.MAX_VALUE);
            if (kernelMemory > 0) {
                state.setTotalMemory(kernelMemory + (int) Math.ceil(memory * ramScale));
            }
        }
        return memory > 0;
    }

    /** The memory installed in the machine, in bytes. */
    protected int memoryInBytes(Iterable<ItemStack> components) {
        return LuaSupport.memoryInBytes(components);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean initialize() {
        // The state gets all base libraries plus persistence, which is more power than it should have, so the
        // APIs and the kernel sandbox it.
        lua = factory().createState();
        if (lua == null) {
            machine.crash("native libraries not available");
            return false;
        }
        ramScale = lua.getPointerWidth() >= 8 ? ConfigModules.get(LuaConfig.class).ramScaleFor64Bit : 1.0;

        NativeLuaLibraries.install(this);
        // Last, so all other APIs end up in the permanent value table.
        persistence.initialize();

        try {
            lua.load(LuaSupport.kernel(), "=machine", "t");
        } catch (IOException e) {
            OpenComputers.log().error("Failed loading the Lua kernel.", e);
            close();
            return false;
        }
        lua.newThread(); // Stays at stack index 1.
        return true;
    }

    @Override
    public void onConnect() {}

    @Override
    public void close() {
        if (lua != null) {
            if (limitMemory()) {
                lua.setTotalMemory(Integer.MAX_VALUE);
            }
            lua.close();
        }
        lua = null;
        kernelMemory = 0;
    }

    @Override
    public void onSignal() {}

    // ----------------------------------------------------------------------- //

    @Override
    public void runSynchronized() {
        // Guaranteed by runThreaded: the kernel, and the function to call.
        assert lua.getTop() == 2 && lua.isThread(1) && lua.isFunction(2);
        try {
            // The function returns a table with the results, which is passed to the yield that made the call.
            lua.call(0, 1);
            lua.checkType(2, LuaType.TABLE);
        } catch (LuaMemoryAllocationException e) {
            // Can happen when running out of memory while converting a Java exception to a string (which is
            // necessary, since userdata on the stack can't be persisted).
            throw new OutOfMemoryError(ErrorMessage.NOT_ENOUGH_ENERGY);
        }
    }

    @Override
    public ExecutionResult runThreaded(boolean isSynchronizedReturn) {
        try {
            assert lua.isThread(1);

            int results;
            if (isSynchronizedReturn) {
                // Continue where the synchronized call left off.
                assert lua.getTop() == 2 && lua.isTable(2);
                results = lua.resume(1, 1);
            } else if (kernelMemory == 0) {
                // The initialization run.
                if (lua.resume(1, 0) > 0) {
                    // We expect nothing here; results mean an error, handled below.
                    results = 0;
                } else {
                    // Collect garbage left behind by booting, to get a good estimate of the kernel's base memory.
                    // Programs get that amount on top of the installed memory, regardless of how much the kernel
                    // needs on this platform or in this version.
                    lua.gc(LuaState.GcAction.COLLECT, 0);
                    kernelMemory = Math.max(lua.getTotalMemory() - lua.getFreeMemory(), 1);
                    recomputeMemory(machine.host().internalComponents());
                    // Fake a zero sleep, to avoid stopping if there are no signals.
                    lua.pushInteger(0);
                    results = 1;
                }
            } else {
                Signal signal = machine.popSignal();
                if (signal != null) {
                    lua.pushString(signal.name());
                    for (Object arg : signal.args()) {
                        NativeLuaValues.push(lua, arg);
                    }
                    results = lua.resume(1, 1 + signal.args().length);
                } else {
                    results = lua.resume(1, 0);
                }
            }

            if (lua.status(1) == LuaState.YIELD) {
                if (results == 1 && lua.isFunction(2)) {
                    // A synchronized call: the function is called on the server thread.
                    return new ExecutionResult.SynchronizedCall();
                }
                if (results == 1 && lua.isBoolean(2)) {
                    // Shutting down; true to reboot.
                    return new ExecutionResult.Shutdown(lua.toBoolean(2));
                }
                // A number is how long we may sleep (interrupted by signals); anything else waits for a signal.
                int ticks = results == 1 && lua.isNumber(2) ? (int) (lua.toNumber(2) * 20) : Integer.MAX_VALUE;
                lua.pop(results);
                return new ExecutionResult.Sleep(ticks);
            }

            // The kernel returned; it runs a pcall, so we expect boolean, (result | error).
            if (!lua.isBoolean(2) || !(lua.isString(3) || lua.isNoneOrNil(3))) {
                OpenComputers.log().warn("Kernel returned unexpected results.");
            }
            if (lua.toBoolean(2)) {
                OpenComputers.log().warn("Kernel stopped unexpectedly.");
                return new ExecutionResult.Shutdown(false);
            }
            if (limitMemory()) {
                lua.setTotalMemory(Integer.MAX_VALUE);
            }
            String error = lua.isJavaObjectRaw(3) ? String.valueOf(lua.toJavaObjectRaw(3)) : lua.toString(3);
            return new ExecutionResult.Error(error != null ? error : "unknown error");
        } catch (LuaRuntimeException e) {
            OpenComputers.log().warn("Kernel crashed. This is a bug!\n{}{}", e, luaStackTrace(e));
            return new ExecutionResult.Error("kernel panic: this is a bug, check your log file and report it");
        } catch (LuaGcMetamethodException e) {
            return new ExecutionResult.Error(e.getMessage() != null ? "kernel panic:\n" + e.getMessage() :
                    "kernel panic:\nerror in garbage collection metamethod");
        } catch (LuaMemoryAllocationException e) {
            return new ExecutionResult.Error(ErrorMessage.NOT_ENOUGH_MEMORY);
        } catch (Error e) {
            if (ErrorMessage.NOT_ENOUGH_MEMORY.equals(e.getMessage())) {
                return new ExecutionResult.Error(ErrorMessage.NOT_ENOUGH_MEMORY);
            }
            throw e;
        }
    }

    private static String luaStackTrace(LuaRuntimeException e) {
        if (e.getLuaStackTrace() == null || e.getLuaStackTrace().length == 0) {
            return "";
        }
        return "\tat " +
                Arrays.stream(e.getLuaStackTrace()).map(Object::toString).collect(Collectors.joining("\n\tat "));
    }

    // ----------------------------------------------------------------------- //
    // Persistence

    private void saveState(CompoundTag nbt, String suffix, byte[] data) {
        CompoundTag tag = new CompoundTag();
        tag.putByteArray("data", data);
        if (machine instanceof MachineImpl impl) {
            impl.saveExternalState(nbt, suffix, tag);
        } else {
            nbt.put(suffix, tag);
        }
    }

    private byte[] loadState(CompoundTag nbt, String suffix) {
        CompoundTag tag = machine instanceof MachineImpl impl ? impl.loadExternalState(nbt, suffix) :
                nbt.getCompound(suffix);
        return tag.getByteArray("data");
    }

    @Override
    public void load(CompoundTag nbt) {
        if (!machine.isRunning() || lua == null) {
            return;
        }
        // No memory limit while unpersisting.
        if (limitMemory()) {
            lua.setTotalMemory(Integer.MAX_VALUE);
        }
        try {
            // Everything else depends on the kernel, so restore it first, replacing the fresh one.
            lua.setTop(0);
            persistence.unpersist(loadState(nbt, "kernel"));
            if (!lua.isThread(1)) {
                // Shouldn't happen, but could if the save was corrupted (e.g. modified Lua files).
                throw new LuaRuntimeException("Invalid kernel.");
            }
            if (nbt.getBoolean("hasStack")) {
                persistence.unpersist(loadState(nbt, "stack"));
                if (!(lua.isFunction(2) || lua.isTable(2))) {
                    throw new LuaRuntimeException("Invalid stack.");
                }
            }

            kernelMemory = (int) (nbt.getInt("kernelMemory") * ramScale);
            persistence.load(nbt);

            try {
                lua.gc(LuaState.GcAction.COLLECT, 0);
            } catch (Throwable t) {
                OpenComputers.log().warn("Error cleaning up loaded computer at {}. This either means the server is " +
                        "badly overloaded or a user created an evil __gc method, accidentally or not.",
                        machine.host().machinePosition());
                machine.crash("error in garbage collector, most likely __gc method timed out");
            }
        } catch (LuaRuntimeException e) {
            throw new IllegalStateException(e + luaStackTrace(e), e);
        }
        // Limit memory again.
        recomputeMemory(machine.host().internalComponents());
    }

    @Override
    public void save(CompoundTag nbt) {
        if (lua == null) {
            return;
        }
        // No memory limit while persisting.
        if (limitMemory()) {
            lua.setTotalMemory(Integer.MAX_VALUE);
        }
        try {
            assert lua.isThread(1);
            saveState(nbt, "kernel", persistence.persist(1));
            // During a synchronized call there's a second value on the stack: the function to call, or its result.
            boolean hasStack = lua.getTop() >= 2 && (lua.isFunction(2) || lua.isTable(2));
            if (hasStack) {
                saveState(nbt, "stack", persistence.persist(2));
            }
            nbt.putBoolean("hasStack", hasStack);
            nbt.putInt("kernelMemory", (int) Math.ceil(kernelMemory / ramScale));
            persistence.save(nbt);

            try {
                lua.gc(LuaState.GcAction.COLLECT, 0);
            } catch (Throwable t) {
                OpenComputers.log().warn("Error cleaning up computer at {} after saving. This either means the " +
                        "server is badly overloaded or a user created an evil __gc method, accidentally or not.",
                        machine.host().machinePosition());
                machine.crash("error in garbage collector, most likely __gc method timed out");
            }
        } catch (LuaRuntimeException | LuaGcMetamethodException e) {
            OpenComputers.log().warn("Could not persist computer at {}.\n{}", machine.host().machinePosition(), e);
            // Without its state the machine can't resume, so it loads stopped.
            nbt.remove("state");
        }
        // Limit memory again.
        recomputeMemory(machine.host().internalComponents());
    }
}
