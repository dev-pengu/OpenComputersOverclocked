package io.pengudev.opencomputers.server.machine.luaj;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.ExecutionResult;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.Signal;
import io.pengudev.opencomputers.server.machine.lua.LuaCallbackError;
import io.pengudev.opencomputers.server.machine.lua.LuaSupport;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import li.cil.repack.org.luaj.vm2.Globals;
import li.cil.repack.org.luaj.vm2.LuaClosure;
import li.cil.repack.org.luaj.vm2.LuaError;
import li.cil.repack.org.luaj.vm2.LuaFunction;
import li.cil.repack.org.luaj.vm2.LuaThread;
import li.cil.repack.org.luaj.vm2.LuaValue;
import li.cil.repack.org.luaj.vm2.UpValue;
import li.cil.repack.org.luaj.vm2.Varargs;
import li.cil.repack.org.luaj.vm2.lib.jse.JsePlatform;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.Callable;
import java.util.function.Supplier;

/**
 * Runs the Lua kernel in LuaJ, a Lua implementation in pure Java. The fallback when the native libraries can't be
 * loaded: it can't persist its state, so computers using it restart when the world is loaded.
 */
@Architecture.Name("LuaJ")
public class LuaJLuaArchitecture implements Architecture {

    final Machine machine;
    @Nullable
    Globals lua;
    private @Nullable LuaThread thread;
    private @Nullable LuaFunction synchronizedCall;
    private @Nullable Varargs synchronizedResult;
    private boolean doneWithInitRun;
    /** The installed memory in bytes; LuaJ can't limit it, it's only reported. */
    int memory;

    public LuaJLuaArchitecture(Machine machine) {
        this.machine = machine;
    }

    // ----------------------------------------------------------------------- //
    // Callback helpers

    /** Calls the function and returns its results the way the kernel expects. */
    Varargs invoke(Callable<Object @Nullable []> function) {
        try {
            Object[] results = function.call();
            if (results == null) {
                return LuaValue.TRUE;
            }
            LuaValue[] values = new LuaValue[results.length + 1];
            values[0] = LuaValue.TRUE;
            for (int i = 0; i < results.length; i++) {
                values[i + 1] = LuaJValues.toLuaValue(results[i]);
            }
            return LuaValue.varargsOf(values);
        } catch (Throwable e) {
            LuaCallbackError error = LuaCallbackError.of(e);
            return switch (error.kind()) {
                case RETRY -> LuaValue.NONE;
                case ERROR -> LuaValue.varargsOf(LuaValue.FALSE, LuaValue.valueOf(error.message()));
                case FAILURE -> error.trace() != null ?
                        LuaValue.varargsOf(new LuaValue[] { LuaValue.TRUE, LuaValue.NIL,
                                LuaValue.valueOf(error.message()), LuaValue.valueOf(error.trace()) }) :
                        LuaValue.varargsOf(LuaValue.TRUE, LuaValue.NIL, LuaValue.valueOf(error.message()));
            };
        }
    }

    /** The documentation returned by the supplier, or nil and an error. */
    static Varargs documentation(Supplier<@Nullable String> doc) {
        try {
            String value = doc.get();
            return value == null || value.isEmpty() ? LuaValue.NIL : LuaValue.valueOf(value);
        } catch (Throwable t) {
            return LuaValue.varargsOf(LuaValue.NIL,
                    LuaValue.valueOf(t.getMessage() != null ? t.getMessage() : t.toString()));
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isInitialized() {
        return doneWithInitRun;
    }

    @Override
    public boolean recomputeMemory(Iterable<ItemStack> components) {
        memory = memoryInBytes(components);
        return memory > 0;
    }

    /** The memory installed in the machine, in bytes. */
    protected int memoryInBytes(Iterable<ItemStack> components) {
        return LuaSupport.memoryInBytes(components);
    }

    @Override
    public boolean initialize() {
        lua = JsePlatform.debugGlobals();
        lua.set("package", LuaValue.NIL);
        lua.set("require", LuaValue.NIL);
        lua.set("io", LuaValue.NIL);
        lua.set("os", LuaValue.NIL);
        lua.set("luajava", LuaValue.NIL);
        // Remove other functions we don't need and that are dangerous.
        lua.set("dofile", LuaValue.NIL);
        lua.set("loadfile", LuaValue.NIL);

        // LuaJ only runs debug hooks for functions whose environment is the Globals, but the kernel loads user code
        // with its sandbox as environment, so its timeout hook never fired and an endless loop blocked a worker
        // thread for good (in the original too). Create closures with the Globals, then point their _ENV at the
        // requested environment instead. Functions they define inherit the Globals.
        Globals globals = lua;
        lua.loader = (prototype, chunkName, environment) -> {
            LuaClosure closure = new LuaClosure(prototype, globals);
            if (environment != globals && closure.upValues.length > 0) {
                closure.upValues[0] = new UpValue(new LuaValue[] { environment }, 0);
            }
            return closure;
        };

        LuaJLibraries.install(this);

        recomputeMemory(machine.host().internalComponents());

        LuaValue kernel = lua.load(LuaSupport.kernel(), "=machine", "t", lua);
        thread = new LuaThread(lua, kernel);
        return true;
    }

    @Override
    public void onConnect() {}

    @Override
    public void close() {
        lua = null;
        thread = null;
        synchronizedCall = null;
        synchronizedResult = null;
        doneWithInitRun = false;
    }

    @Override
    public void onSignal() {}

    // ----------------------------------------------------------------------- //

    @Override
    public void runSynchronized() {
        synchronizedResult = synchronizedCall.call();
        synchronizedCall = null;
    }

    @Override
    public ExecutionResult runThreaded(boolean isSynchronizedReturn) {
        try {
            Varargs results;
            if (isSynchronizedReturn) {
                // Continue where the synchronized call left off.
                results = thread.resume(synchronizedResult);
                synchronizedResult = null;
            } else if (!doneWithInitRun) {
                // The initialization run.
                Varargs result = thread.resume(LuaValue.NONE);
                // Only marked done after running, so the init phase uses direct calls rather than synchronized ones.
                doneWithInitRun = true;
                // We expect nothing here; anything else is an error, handled below. Fake a zero sleep otherwise,
                // to avoid stopping if there are no signals.
                results = result.narg() != 1 ? result : LuaValue.varargsOf(LuaValue.TRUE, LuaValue.valueOf(0));
            } else {
                Signal signal = machine.popSignal();
                if (signal != null) {
                    LuaValue[] args = new LuaValue[signal.args().length + 1];
                    args[0] = LuaValue.valueOf(signal.name());
                    for (int i = 0; i < signal.args().length; i++) {
                        args[i + 1] = LuaJValues.toLuaValue(signal.args()[i]);
                    }
                    results = thread.resume(LuaValue.varargsOf(args));
                } else {
                    results = thread.resume(LuaValue.NONE);
                }
            }

            // resume returns true/false followed by what the coroutine yielded or returned.
            if (thread.state.status == LuaThread.STATUS_SUSPENDED) {
                if (results.narg() == 2 && results.isfunction(2)) {
                    // A synchronized call: the function is called on the server thread.
                    synchronizedCall = results.checkfunction(2);
                    return new ExecutionResult.SynchronizedCall();
                }
                if (results.narg() == 2 && results.type(2) == LuaValue.TBOOLEAN) {
                    // Shutting down; true to reboot.
                    return new ExecutionResult.Shutdown(results.toboolean(2));
                }
                // A number is how long we may sleep (interrupted by signals); anything else waits for a signal.
                int ticks = results.narg() == 2 && results.isnumber(2) ? (int) (results.todouble(2) * 20) :
                        Integer.MAX_VALUE;
                return new ExecutionResult.Sleep(ticks);
            }

            // The kernel returned. It runs a pcall, so this is either (boolean, string | error) if the kernel itself
            // failed, or (boolean, boolean, string | error) if something inside that pcall went wrong.
            boolean isInnerError = results.type(2) == LuaValue.TBOOLEAN &&
                    (results.isstring(3) || results.isnoneornil(3));
            boolean isOuterError = results.isstring(2) || results.isnoneornil(2);
            if (results.type(1) != LuaValue.TBOOLEAN || !(isInnerError || isOuterError)) {
                OpenComputers.log().warn("Kernel returned unexpected results.");
            }
            if ((isOuterError && results.toboolean(1)) || (isInnerError && results.toboolean(2))) {
                OpenComputers.log().warn("Kernel stopped unexpectedly.");
                return new ExecutionResult.Shutdown(false);
            }
            int index = isInnerError ? 3 : 2;
            String error = results.isuserdata(index) ? String.valueOf(results.touserdata(index)) :
                    results.tojstring(index);
            return new ExecutionResult.Error(error != null ? error : "unknown error");
        } catch (LuaError e) {
            OpenComputers.log().warn("Kernel crashed. This is a bug!", e);
            return new ExecutionResult.Error("kernel panic: this is a bug, check your log file and report it");
        } catch (RuntimeException e) {
            OpenComputers.log().warn("Unexpected error in kernel. This is a bug!", e);
            return new ExecutionResult.Error("kernel panic: this is a bug, check your log file and report it");
        }
    }

    // ----------------------------------------------------------------------- //

    /** LuaJ states can't be persisted, so running machines reboot when loaded. */
    @Override
    public void load(CompoundTag nbt) {
        if (machine.isRunning()) {
            machine.stop();
            machine.start();
        }
    }

    @Override
    public void save(CompoundTag nbt) {}
}
