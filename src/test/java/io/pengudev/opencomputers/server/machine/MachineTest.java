package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Mode;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.ExecutionResult;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.Signal;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.AbstractValue;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.component.FileSystemComponent;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class MachineTest {

    private static final NetworkAPIImpl NETWORK = NetworkAPIImpl.INSTANCE;

    /** Records the messages it receives, e.g. computer.started. */
    static final class Listener implements Environment {

        final Node node = NETWORK.newNode(this, Visibility.Network).create();
        final List<String> messages = new ArrayList<>();

        @Override
        public Node node() {
            return node;
        }

        @Override
        public void onConnect(Node node) {}

        @Override
        public void onDisconnect(Node node) {}

        @Override
        public void onMessage(Message message) {
            messages.add(message.name());
        }
    }

    /** A component with callbacks for computers to call. */
    public static final class Device implements Environment {

        final Component node;

        Device(Visibility visibility) {
            node = (Component) NETWORK.newNode(this, Visibility.Network).withComponent("device", visibility).create();
        }

        @Override
        public Node node() {
            return node;
        }

        @Override
        public void onConnect(Node node) {}

        @Override
        public void onDisconnect(Node node) {}

        @Override
        public void onMessage(Message message) {}

        @Callback(direct = true, limit = 2)
        public Object[] ping(Context context, Arguments args) {
            return new Object[] { List.of("pong") };
        }

        @Callback
        public Object[] slow(Context context, Arguments args) {
            return new Object[] { true };
        }
    }

    public static final class Counter extends AbstractValue {

        int count;

        @Callback
        public Object[] increment(Context context, Arguments args) {
            return new Object[] { ++count };
        }
    }

    /** A machine in a network with a listener and enough energy, not started yet. */
    private TestMachine connectedMachine() {
        TestMachine machine = new TestMachine();
        NETWORK.joinNewNetwork(machine.node());
        machine.connector().changeBuffer(500);
        return machine;
    }

    /** A machine that booted and is sleeping, with its architecture having run once. */
    private TestMachine bootedMachine() {
        TestMachine machine = connectedMachine();
        assertTrue(machine.start());
        machine.tick(1);
        assertEquals(MachineState.Sleeping, machine.currentState());
        return machine;
    }

    @Nested
    class Lifecycle {

        @Test
        void bootsRunsAndSleeps() {
            TestMachine machine = connectedMachine();
            Listener listener = new Listener();
            machine.node().connect(listener.node);

            assertTrue(machine.start());
            assertEquals(MachineState.Starting, machine.currentState());
            assertTrue(machine.isRunning());
            assertTrue(listener.messages.contains("computer.started"));
            machine.fake().then(new ExecutionResult.Sleep(3));

            machine.tick(1);
            assertEquals(MachineState.Sleeping, machine.currentState());
            assertEquals(1, machine.fake().runs.size());

            machine.tick(2);
            assertEquals(MachineState.Sleeping, machine.currentState(), "still sleeping");
            machine.tick(1);
            assertEquals(2, machine.fake().runs.size(), "woke up after three ticks");
        }

        @Test
        void startingTwiceDoesNothing() {
            TestMachine machine = connectedMachine();
            assertTrue(machine.start());

            assertFalse(machine.start());
        }

        @Test
        void shutdownStopsAndClosesMachine() {
            TestMachine machine = connectedMachine();
            Listener listener = new Listener();
            machine.node().connect(listener.node);
            machine.start();
            machine.fake().then(new ExecutionResult.Shutdown(false));

            machine.tick(1);
            assertEquals(MachineState.Stopping, machine.currentState());
            assertFalse(machine.isRunning());

            machine.tick(1);
            assertEquals(MachineState.Stopped, machine.currentState());
            assertTrue(listener.messages.contains("computer.stopped"));
            assertTrue(machine.fake().closes > 0);
            assertNull(machine.lastError());
        }

        @Test
        void rebootRestartsMachine() {
            TestMachine machine = connectedMachine();
            machine.start();
            FakeArchitecture architecture = machine.fake();
            architecture.then(new ExecutionResult.Shutdown(true));

            machine.tick(1);
            assertEquals(MachineState.Restarting, machine.currentState());

            machine.tick(1);
            assertEquals(MachineState.Starting, machine.currentState());
            assertSame(architecture, machine.fake(), "the architecture is reused");
            assertTrue(architecture.initialized);
        }

        @Test
        void stopFromOutside() {
            TestMachine machine = bootedMachine();

            assertTrue(machine.stop());
            assertFalse(machine.stop(), "already stopping");
            machine.tick(1);

            assertEquals(MachineState.Stopped, machine.currentState());
        }

        @Test
        void startWhileStoppingRestarts() {
            TestMachine machine = bootedMachine();
            machine.stop();

            assertTrue(machine.start());

            assertEquals(MachineState.Restarting, machine.currentState());
        }

        @Test
        void errorsCrashTheMachine() {
            TestMachine machine = connectedMachine();
            machine.start();
            machine.fake().then(new ExecutionResult.Error("kernel panic"));

            machine.tick(2);

            assertEquals(MachineState.Stopped, machine.currentState());
            assertEquals("kernel panic", machine.lastError());
        }

        @Test
        void throwingArchitectureCrashesWithInternalError() {
            TestMachine machine = connectedMachine();
            machine.start();
            machine.fake().then(m -> {
                throw new IllegalStateException("expected by test");
            });

            machine.tick(2);

            assertEquals("gui.Error.InternalError", machine.lastError());
            assertEquals(MachineState.Stopped, machine.currentState());
        }

        @Test
        void synchronizedCallsRunInUpdateAndResumeWorker() {
            TestMachine machine = connectedMachine();
            machine.start();
            FakeArchitecture architecture = machine.fake();
            architecture.onSynchronized = () -> assertDoesNotThrow(() -> machine.consumeCallBudget(100),
                    "synchronized calls ignore the call budget");
            architecture.then(new ExecutionResult.SynchronizedCall());

            machine.update(); // Starting -> Yielded
            machine.runScheduled(); // returns SynchronizedCall
            assertEquals(MachineState.SynchronizedCall, machine.currentState());

            machine.update(); // performs the call
            assertEquals(1, architecture.synchronizedCalls);
            assertEquals(MachineState.SynchronizedReturn, machine.currentState());

            machine.runScheduled();
            assertEquals(List.of(false, true), architecture.runs, "the second run is a synchronized return");
        }

        @Test
        void pausesForTheSpecifiedTime() {
            TestMachine machine = bootedMachine();

            assertTrue(machine.pause(1));
            assertTrue(machine.isPaused());
            assertEquals(MachineState.Paused, machine.currentState());
            assertFalse(machine.pause(0.5), "a shorter pause doesn't replace a longer one");

            machine.tick(20);
            assertEquals(MachineState.Paused, machine.currentState());
            machine.tick(1);
            assertEquals(MachineState.Sleeping, machine.currentState(), "resumed the previous state");
        }

        @Test
        void startEndsPause() {
            TestMachine machine = bootedMachine();
            machine.pause(10);

            assertTrue(machine.start());

            assertFalse(machine.isPaused());
        }
    }

    @Nested
    class StartFailures {

        @Test
        void requiresNetwork() {
            TestMachine machine = new TestMachine();

            assertFalse(machine.start());
            assertEquals(MachineState.Stopped, machine.currentState());
        }

        @Test
        void requiresCpu() {
            TestMachine machine = connectedMachine();
            machine.architectureClass = null;

            assertFalse(machine.start());
            machine.tick(1);

            assertEquals("gui.Error.NoCPU", machine.lastError());
            assertEquals(MachineState.Stopped, machine.currentState());
        }

        @Test
        void requiresComponentSupport() {
            TestMachine machine = connectedMachine();
            machine.maxComponents = 0;

            assertFalse(machine.start());
            assertEquals("gui.Error.NoCPU", machine.lastError());
        }

        @Test
        void requiresMemory() {
            TestMachine machine = connectedMachine();
            machine.architectureClass = FakeArchitecture.WithoutMemory.class;

            assertFalse(machine.start());
            assertEquals("gui.Error.NoRAM", machine.lastError());
        }

        @Test
        void requiresEnergy() {
            TestMachine machine = new TestMachine();
            NETWORK.joinNewNetwork(machine.node());

            assertFalse(machine.start());
            assertEquals("gui.Error.NoEnergy", machine.lastError());
        }

        @Test
        void rejectsTooManyComponents() {
            TestMachine machine = connectedMachine();
            machine.maxComponents = 1;
            machine.node().connect(new Device(Visibility.Network).node);
            machine.node().connect(new Device(Visibility.Network).node);

            assertFalse(machine.start());
            assertEquals("gui.Error.ComponentOverflow", machine.lastError());
        }

        @Test
        void retriesAfterFailure() {
            TestMachine machine = connectedMachine();
            machine.architectureClass = null;
            machine.start();
            machine.tick(1);
            machine.architectureClass = FakeArchitecture.class;

            assertTrue(machine.start());
            assertNull(machine.lastError(), "the error is reset");
        }
    }

    @Nested
    class Energy {

        @Test
        void sleepingMachinesUseLessEnergy() {
            TestMachine machine = bootedMachine();
            double before = machine.connector().globalBuffer();

            machine.tick(10);

            // cost 0.5/tick, applied every 10 ticks, times the sleep factor 0.1
            assertEquals(before - 0.5, machine.connector().globalBuffer(), 1e-9);
        }

        @Test
        void runningOutOfEnergyCrashes() {
            TestMachine machine = bootedMachine();
            machine.connector().changeBuffer(-machine.connector().globalBuffer() + 0.1);

            machine.tick(10);
            machine.tick(1);

            assertEquals("gui.Error.NoEnergy", machine.lastError());
            assertEquals(MachineState.Stopped, machine.currentState());
        }

        @Test
        void costPerTickCanBeChanged() {
            TestMachine machine = new TestMachine();

            machine.setCostPerTick(2);

            assertEquals(2, machine.getCostPerTick(), 1e-9);
        }
    }

    @Nested
    class Signals {

        @Test
        void signalsWakeSleepingMachine() {
            TestMachine machine = bootedMachine();

            assertTrue(machine.signal("key_down", 1, "a"));
            machine.tick(1);

            assertTrue(machine.fake().signalsSeen.contains("key_down"));
        }

        @Test
        void argumentsAreConverted() {
            TestMachine machine = bootedMachine();

            machine.signal("s", 1.5f, 'c', new Object(), Map.of("k", "v"), null);
            Signal signal = machine.popSignal();

            assertEquals("s", signal.name());
            assertEquals(1.5, signal.args()[0]);
            assertEquals(99, signal.args()[1]);
            assertNull(signal.args()[2], "unsupported values become nil");
            assertEquals(Map.of("k", "v"), signal.args()[3]);
            assertNull(signal.args()[4]);
            assertNull(machine.popSignal());
        }

        @Test
        void queueIsLimited() {
            TestMachine machine = bootedMachine();
            int max = ServerSideExtension.config(ComputerConfig.class).maxSignalQueueSize;
            for (int i = 0; i < max; i++) {
                assertTrue(machine.signal("s" + i));
            }

            assertFalse(machine.signal("overflow"));
        }

        @Test
        void stoppedMachinesDropSignals() {
            assertFalse(new TestMachine().signal("ignored"));
        }

        @Test
        void networkMessagesBecomeSignals() {
            TestMachine machine = bootedMachine();
            Listener sender = new Listener();
            machine.node().connect(sender.node);

            sender.node.sendToAddress(machine.node().address(), "computer.signal", "custom", 42);
            Signal signal = machine.popSignal();

            assertEquals("custom", signal.name());
            assertArrayEquals(new Object[] { sender.node.address(), 42 }, signal.args());
        }

        @Test
        void networkMessagesStartAndStopTheMachine() {
            TestMachine machine = connectedMachine();
            Listener sender = new Listener();
            machine.node().connect(sender.node);

            sender.node.sendToAddress(machine.node().address(), "computer.start");
            assertTrue(machine.isRunning());

            sender.node.sendToAddress(machine.node().address(), "computer.stop");
            assertFalse(machine.isRunning());
        }
    }

    @Nested
    class Components {

        @Test
        void knowsItselfAndTmp() {
            TestMachine machine = connectedMachine();
            assertEquals(Map.of(machine.node().address(), "computer"), machine.components());

            machine.start();
            Map<String, String> components = machine.components();

            assertEquals("computer", components.get(machine.node().address()));
            assertEquals("filesystem", components.get(machine.tmpAddress()), "/tmp is added once started");
        }

        @Test
        void connectedComponentsAreAddedOnUpdate() {
            TestMachine machine = bootedMachine();
            Device device = new Device(Visibility.Neighbors);

            machine.node().connect(device.node);
            assertFalse(machine.components().containsKey(device.node.address()), "only added on update");
            machine.tick(1);

            assertEquals("device", machine.components().get(device.node.address()));
            machine.tick(1);
            assertTrue(machine.fake().signalsSeen.contains("component_added"));

            device.node.remove();
            assertFalse(machine.components().containsKey(device.node.address()));
            machine.tick(1);
            assertTrue(machine.fake().signalsSeen.contains("component_removed"));
        }

        @Test
        void invisibleComponentsAreNotAdded() {
            TestMachine machine = bootedMachine();
            Device device = new Device(Visibility.None);

            machine.node().connect(device.node);
            machine.tick(1);

            assertFalse(machine.components().containsKey(device.node.address()));
        }

        @Test
        void componentsBecomingVisibleAreAdded() {
            TestMachine machine = bootedMachine();
            Device device = new Device(Visibility.None);
            machine.node().connect(device.node);
            machine.tick(1);

            device.node.setVisibility(Visibility.Network);
            machine.tick(1);

            assertTrue(machine.components().containsKey(device.node.address()));
        }

        @Test
        void hostIsNotifiedOfConnections() {
            TestMachine.Host host = new TestMachine.Host();
            TestMachine machine = new TestMachine(host);
            NETWORK.joinNewNetwork(machine.node());
            Device device = new Device(Visibility.Network);

            machine.node().connect(device.node);

            assertTrue(host.connected.contains(device.node));
            device.node.remove();
            assertFalse(host.connected.contains(device.node));
        }
    }

    @Nested
    class Invocation {

        @Test
        void invokesVisibleComponentsAndConvertsResults() throws Exception {
            TestMachine machine = bootedMachine();
            Device device = new Device(Visibility.Network);
            machine.node().connect(device.node);
            machine.tick(1);

            Object[] result = machine.invoke(device.node.address(), "ping", new Object[0]);

            assertArrayEquals(new Object[] { "pong" }, (Object[]) result[0]);
        }

        @Test
        void directCallsAreLimitedPerTick() throws Exception {
            TestMachine machine = bootedMachine();
            Device device = new Device(Visibility.Network);
            machine.node().connect(device.node);
            machine.tick(1);
            String address = device.node.address();

            // A budget of 1 per tick, each call costing 1 / limit = 0.5.
            machine.invoke(address, "ping", new Object[0]);
            machine.invoke(address, "ping", new Object[0]);
            assertThrows(LimitReachedException.class, () -> machine.invoke(address, "ping", new Object[0]));
            assertDoesNotThrow(() -> machine.invoke(address, "slow", new Object[0]), "indirect calls aren't limited");

            machine.tick(1);
            assertDoesNotThrow(() -> machine.invoke(address, "ping", new Object[0]), "the budget resets each tick");
        }

        @Test
        void invisibleOrUnknownTargetsFail() {
            TestMachine machine = bootedMachine();
            Device hidden = new Device(Visibility.None);
            Device device = new Device(Visibility.Network);
            machine.node().connect(hidden.node);
            machine.node().connect(device.node);

            assertThrows(IllegalArgumentException.class,
                    () -> machine.invoke(hidden.node.address(), "ping", new Object[0]));
            assertThrows(IllegalArgumentException.class, () -> machine.invoke("missing", "ping", new Object[0]));
            assertThrows(NoSuchMethodException.class,
                    () -> machine.invoke(device.node.address(), "missing", new Object[0]));
        }

        @Test
        void machineCanInvokeItself() throws Exception {
            TestMachine machine = bootedMachine();

            Object[] result = machine.invoke(machine.node().address(), "isRunning", new Object[0]);

            assertEquals(true, result[0]);
        }

        @Test
        void invokesValues() throws Exception {
            TestMachine machine = bootedMachine();
            Counter counter = new Counter();

            machine.invoke(counter, "increment", new Object[0]);

            assertEquals(2, machine.invoke(counter, "increment", new Object[0])[0]);
            assertTrue(machine.methods(counter).containsKey("increment"));
        }

        @Test
        void disconnectedMachineStopsExecutionOnInvoke() {
            TestMachine machine = new TestMachine();

            assertThrows(LimitReachedException.class, () -> machine.invoke("any", "ping", new Object[0]));
        }
    }

    @Nested
    class Users {

        @Test
        void anyoneCanInteractWithoutUsers() {
            TestMachine machine = new TestMachine();

            assertTrue(machine.canInteract("anyone"));
            assertEquals(0, machine.users().length);
            assertFalse(machine.removeUser("nobody"));
        }

        @Test
        void addingUsersRequiresThemToBeOnline() {
            TestMachine machine = new TestMachine();

            Exception e = assertThrows(Exception.class, () -> machine.addUser("offline"));
            assertEquals("player must be online", e.getMessage());
        }

        @Test
        void tooLongNamesAreRejected() {
            TestMachine machine = new TestMachine();

            Exception e = assertThrows(Exception.class, () -> machine.addUser("x".repeat(33)));
            assertEquals("username too long", e.getMessage());
        }
    }

    @Nested
    class Persistence {

        private static FileSystem tmpOf(MachineImpl machine) {
            Node node = machine.node().network().node(machine.tmpAddress());
            return ((FileSystemComponent) node.host()).fileSystem();
        }

        @Test
        void runningStateSurvivesSavingAndLoading() throws Exception {
            TestMachine machine = bootedMachine();
            machine.fake().state = "kernel state";
            machine.signal("pending", 7);
            FileSystem tmp = tmpOf(machine);
            var handle = tmp.getHandle(tmp.open("note", Mode.Write));
            handle.write("kept".getBytes(StandardCharsets.UTF_8));
            handle.close();
            CompoundTag nbt = new CompoundTag();
            machine.save(nbt);

            TestMachine loaded = new TestMachine();
            loaded.load(nbt);
            NETWORK.joinNewNetwork(loaded.node());
            loaded.connector().changeBuffer(500);

            assertFalse(nbt.contains("tmp"), "/tmp is not stored in the machine's NBT");
            assertEquals(machine.node().address(), loaded.node().address());
            assertEquals("kernel state", loaded.fake().state);
            assertTrue(loaded.isPaused(), "waits for the world to settle");
            assertTrue(tmpOf(loaded).exists("note"));

            loaded.tick(10);
            assertTrue(loaded.fake().signalsSeen.contains("pending"), "queued signals survive");
            assertTrue(loaded.isRunning());
        }

        @Test
        void tmpOfMachineSavingWhileExecutingSurvivesCleanup() {
            TestMachine machine = bootedMachine();
            machine.location = new io.pengudev.opencomputers.server.SaveHandler.Location(
                    new net.minecraft.resources.ResourceLocation("test", "busy"),
                    new net.minecraft.world.level.ChunkPos(7, 7));
            // A normal save writes the file; a later save while executing (e.g. triggered by a mod during a
            // callback) is skipped but must keep the file.
            machine.save(new CompoundTag());
            TestMachine.SAVE_HANDLER.chunkSaved(machine.location);
            machine.tick(3);
            machine.signal("wake");
            machine.fake().then(m -> {
                m.save(new CompoundTag());
                return new ExecutionResult.Sleep(1000);
            });
            machine.tick(1);
            TestMachine.SAVE_HANDLER.chunkSaved(machine.location);
            TestMachine.SAVE_HANDLER.awaitPendingSaves();

            CompoundTag owner = new CompoundTag();
            owner.putString("dimension", "test:busy");
            owner.putInt("chunkX", 7);
            owner.putInt("chunkZ", 7);
            assertFalse(TestMachine.SAVE_HANDLER.load(owner, machine.node().address() + "_tmp").isEmpty());
        }

        @Test
        void savingPausesMachineBriefly() {
            TestMachine machine = bootedMachine();

            machine.save(new CompoundTag());

            assertEquals(MachineState.Paused, machine.currentState());
            machine.tick(3);
            assertEquals(MachineState.Sleeping, machine.currentState());
        }

        @Test
        void stoppedMachineLoadsStopped() {
            TestMachine machine = connectedMachine();
            CompoundTag nbt = new CompoundTag();
            machine.save(nbt);

            TestMachine loaded = new TestMachine();
            loaded.load(nbt);

            assertEquals(MachineState.Stopped, loaded.currentState());
            assertNull(loaded.architecture(), "no architecture is created for stopped machines");
        }

        @Test
        void crashMessageIsPersisted() {
            TestMachine machine = connectedMachine();
            machine.architectureClass = null;
            machine.start();
            machine.tick(1);
            CompoundTag nbt = new CompoundTag();
            machine.save(nbt);

            TestMachine loaded = new TestMachine();
            loaded.load(nbt);

            assertEquals("gui.Error.NoCPU", loaded.lastError());
        }

        @Test
        void tmpIsWipedWhenStopped() throws Exception {
            TestMachine machine = bootedMachine();
            FileSystem tmp = tmpOf(machine);
            tmp.getHandle(tmp.open("scratch", Mode.Write)).close();

            machine.stop();
            machine.tick(1);

            assertFalse(tmpOf(machine).exists("scratch"));
            assertNotNull(machine.node().network().node(machine.tmpAddress()), "/tmp is reconnected");
        }
    }

    @Nested
    class Threading {

        /** Uses the real worker pool instead of running tasks on the test thread. */
        static final class ThreadedMachine extends MachineImpl {

            ThreadedMachine() {
                super(new TestMachine.Host());
            }

            @Override
            protected Hardware detectHardware() {
                return new Hardware(FakeArchitecture.class, 8, 1, List.of());
            }
        }

        private static void awaitCondition(java.util.function.BooleanSupplier condition, Runnable tick)
                                                                                                        throws InterruptedException {
            long deadline = System.currentTimeMillis() + 5000;
            while (!condition.getAsBoolean()) {
                assertTrue(System.currentTimeMillis() < deadline, "timed out");
                tick.run();
                Thread.sleep(5);
            }
        }

        @Test
        void workersExecuteArchitectureAndHandleSignals() throws InterruptedException {
            ThreadedMachine machine = new ThreadedMachine();
            NETWORK.joinNewNetwork(machine.node());
            ((io.pengudev.opencomputers.api.network.Connector) machine.node()).changeBuffer(500);
            assertTrue(machine.start());
            FakeArchitecture architecture = (FakeArchitecture) machine.architecture();
            architecture.then(new ExecutionResult.Sleep(1)).then(new ExecutionResult.SynchronizedCall());

            awaitCondition(() -> architecture.synchronizedCalls == 1 && architecture.runs.size() >= 3, machine::update);
            assertEquals(Boolean.TRUE, architecture.runs.get(2), "resumed with the synchronized call's result");

            // Signals from the server thread wake the worker.
            machine.signal("from_server");
            awaitCondition(() -> architecture.signalsSeen.contains("from_server"), machine::update);

            // Stopping while possibly executing must not deadlock.
            for (int i = 0; i < 20; i++) {
                machine.signal("spam" + i);
                machine.update();
            }
            machine.stop();
            awaitCondition(() -> machine.currentState() == MachineState.Stopped, machine::update);
            assertTrue(architecture.closes > 0);
        }
    }

    @Nested
    class Api {

        @Architecture.Name("Fake Lua")
        public static final class Named extends FakeArchitecture {

            public Named(Machine machine) {
                super(machine);
            }
        }

        public static final class NoConstructor extends FakeArchitecture {

            public NoConstructor() {
                super(null);
            }
        }

        @Test
        void architecturesNeedMachineConstructor() {
            MachineAPIImpl api = MachineAPIImpl.INSTANCE;

            api.add(FakeArchitecture.class);
            api.add(FakeArchitecture.class);

            assertEquals(1, api.architectures().stream().filter(FakeArchitecture.class::equals).count());
            assertThrows(IllegalArgumentException.class, () -> api.add(NoConstructor.class));
        }

        @Test
        void architectureNamesComeFromAnnotation() {
            assertEquals("Fake Lua", MachineAPIImpl.INSTANCE.getArchitectureName(Named.class));
            assertEquals("FakeArchitecture", MachineAPIImpl.INSTANCE.getArchitectureName(FakeArchitecture.class));
        }

        @Test
        void programLocationsMergeGlobalAndArchitectureMappings() {
            ProgramLocations.addMapping("oppm", "OPPM");
            ProgramLocations.addMapping("lua-only", "LuaDisk", "Fake Lua");

            assertEquals("OPPM", ProgramLocations.getMappings("Fake Lua").get("oppm"));
            assertEquals("LuaDisk", ProgramLocations.getMappings("Fake Lua").get("lua-only"));
            assertNull(ProgramLocations.getMappings("Other").get("lua-only"));
        }

        @Test
        void programLocationsReachLuaAsPairs() {
            ProgramLocations.addMapping("oppm", "OPPM");

            Object[][] pairs = (Object[][]) new TestMachine().getProgramLocations(null, null)[0];

            assertTrue(Arrays.stream(pairs).anyMatch(pair -> pair.length == 2 && "oppm".equals(pair[0]) &&
                    "OPPM".equals(pair[1])));
        }
    }
}
