package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.MachineHost;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.server.SaveHandler;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * A machine with configurable hardware whose worker tasks are queued instead of run on the thread pool, so tests
 * decide when the architecture executes (on the test thread).
 */
class TestMachine extends MachineImpl {

    Class<? extends Architecture> architectureClass = FakeArchitecture.class;
    int maxComponents = 8;
    double callBudget = 1;
    final Deque<Runnable> scheduled = new ArrayDeque<>();

    TestMachine(Host host) {
        super(host);
        host.machine = this;
    }

    TestMachine() {
        this(new Host());
    }

    @Override
    protected Hardware detectHardware() {
        return new Hardware(architectureClass, maxComponents, callBudget, List.of());
    }

    @Override
    protected void schedule(Runnable task, long delayMillis) {
        scheduled.add(task);
    }

    /** Shared by all test machines, so a machine loading the NBT of another finds its state files. */
    static final SaveHandler SAVE_HANDLER;

    static {
        try {
            Path root = Files.createTempDirectory("oc-machine-state");
            root.toFile().deleteOnExit();
            SAVE_HANDLER = new SaveHandler(() -> root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static final SaveHandler.Location LOCATION = new SaveHandler.Location(
            new ResourceLocation("minecraft", "overworld"), new ChunkPos(0, 0));

    @Override
    protected SaveHandler saveHandler() {
        return SAVE_HANDLER;
    }

    SaveHandler.Location location = LOCATION;

    @Override
    protected SaveHandler.Location stateLocation() {
        return location;
    }

    /**
     * Runs the worker tasks queued so far. Tasks they queue in turn wait for the next call, like the real executor's
     * delay: e.g. a kernel waiting for game time to pass yields right away until a tick advances it.
     */
    int runScheduled() {
        int count = scheduled.size();
        for (int i = 0; i < count; i++) {
            scheduled.poll().run();
        }
        return count;
    }

    /** Calls update() the specified number of times, running worker tasks after each. */
    void tick(int times) {
        for (int i = 0; i < times; i++) {
            update();
            runScheduled();
        }
    }

    FakeArchitecture fake() {
        return (FakeArchitecture) architecture();
    }

    Connector connector() {
        return (Connector) node();
    }

    /** A host without a world. */
    static final class Host implements MachineHost {

        Machine machine;
        final List<ItemStack> components = new ArrayList<>();
        // A set: hosts may be told about the same node connecting more than once.
        final java.util.Set<Node> connected = new java.util.LinkedHashSet<>();
        int dirty;

        @Override
        public Machine machine() {
            return machine;
        }

        @Override
        public Iterable<ItemStack> internalComponents() {
            return components;
        }

        @Override
        public int componentSlot(String address) {
            return -1;
        }

        @Override
        public void onMachineConnect(Node node) {
            connected.add(node);
        }

        @Override
        public void onMachineDisconnect(Node node) {
            connected.remove(node);
        }

        @Override
        public Level level() {
            return null;
        }

        @Override
        public double xPosition() {
            return 0;
        }

        @Override
        public double yPosition() {
            return 0;
        }

        @Override
        public double zPosition() {
            return 0;
        }

        @Override
        public void markDirty() {
            dirty++;
        }
    }
}
