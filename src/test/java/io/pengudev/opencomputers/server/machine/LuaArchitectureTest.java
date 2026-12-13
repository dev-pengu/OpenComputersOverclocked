package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.machine.luac.LuaStateFactory;
import io.pengudev.opencomputers.server.machine.luac.NativeLuaArchitecture;
import io.pengudev.opencomputers.server.machine.luaj.LuaJLuaArchitecture;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Boots the real kernel (machine.lua) on each Lua architecture, with a BIOS from a fake EEPROM. */
@ExtendWith(ServerSideExtension.class)
class LuaArchitectureTest {

    private static final NetworkAPIImpl NETWORK = NetworkAPIImpl.INSTANCE;
    private static final int MEMORY = 512 * 1024;

    // Memory normally comes from memory items, which can't be created in unit tests.

    public static final class TestLua52 extends NativeLuaArchitecture.Lua52 {

        public TestLua52(Machine machine) {
            super(machine);
        }

        @Override
        protected int memoryInBytes(Iterable<ItemStack> components) {
            return MEMORY;
        }
    }

    public static final class TestLua53 extends NativeLuaArchitecture.Lua53 {

        public TestLua53(Machine machine) {
            super(machine);
        }

        @Override
        protected int memoryInBytes(Iterable<ItemStack> components) {
            return MEMORY;
        }
    }

    public static final class TestLua54 extends NativeLuaArchitecture.Lua54 {

        public TestLua54(Machine machine) {
            super(machine);
        }

        @Override
        protected int memoryInBytes(Iterable<ItemStack> components) {
            return MEMORY;
        }
    }

    public static final class TestLuaJ extends LuaJLuaArchitecture {

        public TestLuaJ(Machine machine) {
            super(machine);
        }

        @Override
        protected int memoryInBytes(Iterable<ItemStack> components) {
            return MEMORY;
        }
    }

    /** Provides the BIOS. */
    public static final class Eeprom implements Environment {

        final Component node = (Component) NETWORK.newNode(this, Visibility.Network)
                .withComponent("eeprom", Visibility.Neighbors).create();
        final String code;

        Eeprom(String code) {
            this.code = code;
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

        @Callback(direct = true)
        public Object[] get(Context context, Arguments args) {
            return new Object[] { code.getBytes(StandardCharsets.UTF_8) };
        }

        @Callback(direct = true)
        public Object[] getData(Context context, Arguments args) {
            return new Object[] { "" };
        }
    }

    /** Records what the BIOS reports. */
    public static final class Probe implements Environment {

        final Component node = (Component) NETWORK.newNode(this, Visibility.Network)
                .withComponent("probe", Visibility.Neighbors).create();
        final List<Object[]> reports = Collections.synchronizedList(new ArrayList<>());
        final List<String> synchronizedThreads = Collections.synchronizedList(new ArrayList<>());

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

        @Callback(direct = true)
        public Object[] report(Context context, Arguments args) {
            reports.add(args.toArray());
            return new Object[] { true };
        }

        /** Not direct, so the kernel makes a synchronized call. */
        @Callback
        public Object[] slowReport(Context context, Arguments args) {
            synchronizedThreads.add(Thread.currentThread().getName());
            reports.add(args.toArray());
            return new Object[] { "ok", List.of(1, 2) };
        }

        @Callback(direct = true)
        public Object[] fail(Context context, Arguments args) throws Exception {
            throw new java.io.FileNotFoundException("missing.txt");
        }
    }

    // ----------------------------------------------------------------------- //

    private record Rig(TestMachine machine, Eeprom eeprom, Probe probe) {}

    private static Rig boot(Class<? extends Architecture> architecture, String bios) {
        TestMachine machine = new TestMachine();
        machine.architectureClass = architecture;
        NETWORK.joinNewNetwork(machine.node());
        machine.connector().changeBuffer(500);
        Eeprom eeprom = new Eeprom(bios);
        Probe probe = new Probe();
        machine.node().connect(eeprom.node);
        machine.node().connect(probe.node);
        assertTrue(machine.start(), "machine started: " + machine.lastError());
        return new Rig(machine, eeprom, probe);
    }

    /** Ticks until the condition holds, failing if the machine stops or it takes too long. */
    private static void tickUntil(TestMachine machine, BooleanSupplier condition) {
        for (int i = 0; i < 2000 && !condition.getAsBoolean(); i++) {
            machine.tick(1);
            if (!machine.isRunning() && !condition.getAsBoolean()) {
                fail("machine stopped: " + machine.lastError());
            }
        }
        assertTrue(condition.getAsBoolean(), "timed out; last error: " + machine.lastError());
    }

    private static String string(Object value) {
        return value instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) : String.valueOf(value);
    }

    private static final String REPORT_ENVIRONMENT = """
            local probe = component.list("probe")()
            component.invoke(probe, "report", _VERSION, computer.totalMemory(), computer.freeMemory() > 0,
                computer.address() == component.list("computer")(), unicode.len("héllo"), os.date("%Y", 0))
            while true do computer.pullSignal() end
            """;

    private static final String COUNTER = """
            local probe = component.list("probe")()
            local n = 0
            while true do
              n = n + 1
              component.invoke(probe, "report", n)
              computer.pullSignal(0.1)
            end
            """;

    private static final String SYNCHRONIZED = """
            local probe = component.list("probe")()
            local result, list = component.invoke(probe, "slowReport", "sync")
            component.invoke(probe, "report", result, list[2])
            local _, reason = component.invoke(probe, "fail")
            component.invoke(probe, "report", reason)
            while true do computer.pullSignal() end
            """;

    private static final String SIGNALS = """
            local probe = component.list("probe")()
            while true do
              local name, a, b = computer.pullSignal()
              if name == "ping" then component.invoke(probe, "report", name, a, b) end
            end
            """;

    private static final String MATH_AND_COROUTINES = """
            local probe = component.list("probe")()
            local wrong = {}
            local function check(label, ok)
              if not ok then wrong[#wrong + 1] = label end
            end
            local function frexp(x, m, e)
              local gotM, gotE = math.frexp(x)
              check("frexp(" .. tostring(x) .. ")=" .. tostring(gotM) .. "," .. tostring(gotE), gotM == m and gotE == e)
            end
            frexp(8, 0.5, 4) frexp(-3, -0.75, 2) frexp(0, 0, 0)
            frexp(1.7976931348623157e308, 0.99999999999999989, 1024)
            if _VERSION ~= "Luaj" then -- LuaJ's own frexp is wrong for subnormals
              frexp(5e-324, 0.5, -1073)
            end
            check("cosh", math.abs(math.cosh(1) - 1.5430806348152437) < 1e-15 and math.cosh(0) == 1)
            check("sinh", math.abs(math.sinh(1) - 1.1752011936438014) < 1e-15 and math.sinh(0) == 0)
            check("tanh", math.abs(math.tanh(0.5) - 0.46211715726000974) < 1e-15 and math.tanh(100) == 1 and
                math.tanh(-100) == -1)
            local closed = "n/a"
            if coroutine.close then
              local co = coroutine.create(function() coroutine.yield() end)
              coroutine.resume(co)
              closed = tostring(coroutine.close(co)) .. " " .. coroutine.status(co)
            end
            component.invoke(probe, "report", table.concat(wrong, "; "), closed)
            while true do computer.pullSignal() end
            """;

    /** Tests every architecture runs. */
    abstract static class Common {

        abstract Class<? extends Architecture> architecture();

        void assumeAvailable() {}

        @Test
        void oldMathFunctionsAndCoroutineCloseWork() {
            assumeAvailable();
            Rig rig = boot(architecture(), MATH_AND_COROUTINES);

            tickUntil(rig.machine(), () -> !rig.probe().reports.isEmpty());

            Object[] report = rig.probe().reports.get(0);
            assertEquals("", string(report[0]));
            String closed = string(report[1]);
            assertEquals(architecture().getSimpleName().contains("54") ? "true dead" :
                    "n/a", closed);
        }

        @Test
        void bootsBiosWithSandboxedApis() {
            assumeAvailable();
            Rig rig = boot(architecture(), REPORT_ENVIRONMENT);

            tickUntil(rig.machine(), () -> !rig.probe().reports.isEmpty());

            Object[] report = rig.probe().reports.get(0);
            assertTrue(string(report[0]).toLowerCase().startsWith("lua"), "version: " + string(report[0]));
            assertTrue(((Number) report[1]).intValue() > 0, "total memory");
            assertEquals(true, report[2], "free memory");
            assertEquals(true, report[3], "computer.address matches its component");
            assertEquals(5, ((Number) report[4]).intValue(), "unicode.len counts code points");
            assertEquals("1970", string(report[5]));
        }

        @Test
        void synchronizedCallsAndCallbackErrorsReachTheBios() {
            assumeAvailable();
            Rig rig = boot(architecture(), SYNCHRONIZED);

            tickUntil(rig.machine(), () -> rig.probe().reports.size() >= 3);

            assertEquals("sync", string(rig.probe().reports.get(0)[0]));
            Object[] result = rig.probe().reports.get(1);
            assertEquals("ok", string(result[0]), "the kernel strips the success flag");
            assertEquals(2, ((Number) result[1]).intValue());
            assertEquals("missing.txt", string(rig.probe().reports.get(2)[0]), "IOExceptions are returned");
        }

        @Test
        void signalsArePassedToTheBios() {
            assumeAvailable();
            Rig rig = boot(architecture(), SIGNALS);
            rig.machine().tick(20);

            rig.machine().signal("ping", 42, "pong");
            tickUntil(rig.machine(), () -> !rig.probe().reports.isEmpty());

            Object[] report = rig.probe().reports.get(0);
            assertEquals("ping", string(report[0]));
            assertEquals(42, ((Number) report[1]).intValue());
            assertEquals("pong", string(report[2]));
        }

        @Test
        void biosErrorsCrashTheMachine() {
            assumeAvailable();
            Rig rig = boot(architecture(), "error('bios exploded')");

            for (int i = 0; i < 200 && rig.machine().isRunning(); i++) {
                rig.machine().tick(1);
            }

            assertFalse(rig.machine().isRunning());
            assertTrue(rig.machine().lastError().contains("bios exploded"), rig.machine().lastError());
        }

        @Test
        void missingBiosIsReported() {
            assumeAvailable();
            Rig rig = boot(architecture(), "");

            for (int i = 0; i < 200 && rig.machine().isRunning(); i++) {
                rig.machine().tick(1);
            }

            assertTrue(rig.machine().lastError().contains("no bios found"), rig.machine().lastError());
        }

        @Test
        void infiniteLoopsAreAborted() {
            assumeAvailable();
            ServerSideExtension.config(io.pengudev.opencomputers.config.module.LuaConfig.class).timeout = 0.2;
            Rig rig = boot(architecture(), "while true do end");

            for (int i = 0; i < 200 && rig.machine().isRunning(); i++) {
                rig.machine().tick(1);
            }

            assertFalse(rig.machine().isRunning(), "the endless loop was aborted");
            // LuaJ turns coroutine errors into strings, losing the kernel's timeout error object, so its message
            // is less helpful.
            if (!(this instanceof LuaJ)) {
                assertTrue(rig.machine().lastError().contains("too long without yielding"), rig.machine().lastError());
            }
        }
    }

    abstract static class Native extends Common {

        abstract LuaStateFactory factory();

        @Override
        void assumeAvailable() {
            assumeTrue(factory().isAvailable(), "native Lua " + factory().version() + " not available here");
        }

        @Test
        void runningProgramsSurviveSavingAndLoading() {
            assumeAvailable();
            Rig rig = boot(architecture(), COUNTER);
            tickUntil(rig.machine(), () -> rig.probe().reports.size() >= 3);
            CompoundTag nbt = new CompoundTag();
            rig.machine().save(nbt);
            int lastCount = ((Number) rig.probe().reports.get(rig.probe().reports.size() - 1)[0]).intValue();
            rig.machine().node().remove();
            rig.probe().reports.clear();

            TestMachine loaded = new TestMachine();
            loaded.architectureClass = architecture();
            loaded.load(nbt);
            NETWORK.joinNewNetwork(loaded.node());
            loaded.connector().changeBuffer(500);
            loaded.node().connect(rig.eeprom().node);
            loaded.node().connect(rig.probe().node);
            tickUntil(loaded, () -> !rig.probe().reports.isEmpty());

            assertEquals(lastCount + 1, ((Number) rig.probe().reports.get(0)[0]).intValue(),
                    "the program continued where it was");
        }
    }

    @Nested
    class Lua52 extends Native {

        @Override
        Class<? extends Architecture> architecture() {
            return TestLua52.class;
        }

        @Override
        LuaStateFactory factory() {
            return LuaStateFactory.LUA52;
        }
    }

    @Nested
    class Lua53 extends Native {

        @Override
        Class<? extends Architecture> architecture() {
            return TestLua53.class;
        }

        @Override
        LuaStateFactory factory() {
            return LuaStateFactory.LUA53;
        }
    }

    @Nested
    class Lua54 extends Native {

        @Override
        Class<? extends Architecture> architecture() {
            return TestLua54.class;
        }

        @Override
        LuaStateFactory factory() {
            return LuaStateFactory.LUA54;
        }
    }

    @Nested
    class LuaJ extends Common {

        @Override
        Class<? extends Architecture> architecture() {
            return TestLuaJ.class;
        }

        @Test
        void loadingRebootsTheMachine() {
            Rig rig = boot(architecture(), COUNTER);
            tickUntil(rig.machine(), () -> rig.probe().reports.size() >= 3);
            CompoundTag nbt = new CompoundTag();
            rig.machine().save(nbt);
            rig.machine().node().remove();
            rig.probe().reports.clear();

            TestMachine loaded = new TestMachine();
            loaded.architectureClass = architecture();
            loaded.load(nbt);
            NETWORK.joinNewNetwork(loaded.node());
            loaded.connector().changeBuffer(500);
            loaded.node().connect(rig.eeprom().node);
            loaded.node().connect(rig.probe().node);
            loaded.start();
            tickUntil(loaded, () -> !rig.probe().reports.isEmpty());

            assertEquals(1, ((Number) rig.probe().reports.get(0)[0]).intValue(), "LuaJ starts over");
        }
    }
}
