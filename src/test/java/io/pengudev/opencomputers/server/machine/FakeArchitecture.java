package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.ExecutionResult;
import io.pengudev.opencomputers.api.machine.Machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

/**
 * An architecture that runs a script: each {@link #runThreaded} returns the next scripted result (computed from
 * the machine), sleeping for a long time once the script is exhausted.
 */
public class FakeArchitecture implements Architecture {

    final Machine machine;
    final Deque<Function<Machine, ExecutionResult>> script = new ArrayDeque<>();
    final List<Boolean> runs = new ArrayList<>(); // isSynchronizedReturn of each run
    final List<String> signalsSeen = new ArrayList<>();
    int synchronizedCalls;
    int closes;
    boolean initialized;
    Runnable onSynchronized = () -> {};
    String state = "";

    public FakeArchitecture(Machine machine) {
        this.machine = machine;
    }

    FakeArchitecture then(ExecutionResult result) {
        script.add(m -> result);
        return this;
    }

    FakeArchitecture then(Function<Machine, ExecutionResult> step) {
        script.add(step);
        return this;
    }

    @Override
    public boolean isInitialized() {
        return initialized;
    }

    @Override
    public boolean recomputeMemory(Iterable<ItemStack> components) {
        return true;
    }

    @Override
    public boolean initialize() {
        initialized = true;
        return true;
    }

    @Override
    public void close() {
        initialized = false;
        closes++;
    }

    @Override
    public void runSynchronized() {
        synchronizedCalls++;
        onSynchronized.run();
    }

    @Override
    public ExecutionResult runThreaded(boolean isSynchronizedReturn) {
        runs.add(isSynchronizedReturn);
        // Signals are consumed by the architecture, like a kernel's pullSignal would.
        var signal = machine.popSignal();
        while (signal != null) {
            signalsSeen.add(signal.name());
            signal = machine.popSignal();
        }
        Function<Machine, ExecutionResult> step = script.poll();
        return step == null ? new ExecutionResult.Sleep(1_000_000) : step.apply(machine);
    }

    @Override
    public void onSignal() {}

    @Override
    public void onConnect() {}

    @Override
    public void load(CompoundTag nbt) {
        state = nbt.getString("fake");
        initialized = true;
    }

    @Override
    public void save(CompoundTag nbt) {
        nbt.putString("fake", state);
    }

    /** An architecture whose memory requirements are never met. */
    public static final class WithoutMemory extends FakeArchitecture {

        public WithoutMemory(Machine machine) {
            super(machine);
        }

        @Override
        public boolean recomputeMemory(Iterable<ItemStack> components) {
            return false;
        }
    }
}
