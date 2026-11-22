package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.config.module.GraphicsCardConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.component.gpu.GraphicsCard;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class GraphicsCardTest {

    private FileSystemComponentTest.Computer computer;
    private TestScreen screen;
    private GraphicsCard gpu;
    private Component component;

    @BeforeEach
    void setUp() throws Exception {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        screen = new TestScreen(160, 50, ColorDepth.EightBit);
        computer.node.connect(screen.node());
        gpu = createAndConnect(1);
        component = (Component) gpu.node();
    }

    private GraphicsCard createAndConnect(int tier) throws Exception {
        GraphicsCard result = new GraphicsCard(tier);
        computer.node.connect(result.node());
        return result;
    }

    private Object[] call(String method, Object... args) throws Exception {
        return component.invoke(method, computer, args);
    }

    private void bind() throws Exception {
        assertEquals(true, call("bind", screen.node().address())[0]);
    }

    private String row(int y) {
        return screen.data.lineToString(y);
    }

    @Test
    void exposesTheGpuComponent() {
        assertEquals("gpu", component.name());
    }

    @Test
    void needsAScreen() throws Exception {
        assertArrayEquals(new Object[] { null, "no screen" }, call("set", 1, 1, "x"));
        assertArrayEquals(new Object[] { null, "not a screen" }, call("bind", computer.node.address()));
        assertArrayEquals(new Object[] { null, "invalid address" }, call("bind", "nope"));
    }

    @Test
    void bindingResetsTheScreenToTheGpusLimits() throws Exception {
        bind();

        assertArrayEquals(new Object[] { 80, 25 }, call("getResolution"));
        assertArrayEquals(new Object[] { 80, 25 }, call("maxResolution"));
        assertEquals(4, call("getDepth")[0]);
        assertEquals(4, call("maxDepth")[0]);
        assertEquals(screen.node().address(), call("getScreen")[0]);
    }

    @Test
    void drawsOneBasedText() throws Exception {
        bind();

        call("set", 2, 1, "hello");
        call("set", 1, 2, "ab", true);

        assertEquals(" hello", row(0).substring(0, 6));
        assertEquals("b", row(2).substring(0, 1));
        Object[] cell = call("get", 2, 1);
        assertEquals("h", cell[0]);
        assertEquals(0xFFFFFF, cell[1]);
        assertEquals(0x000000, cell[2]);
    }

    @Test
    void fillAndCopy() throws Exception {
        bind();

        call("fill", 1, 1, 3, 2, "#");
        call("copy", 1, 1, 3, 2, 4, 0);

        assertEquals("### ###", row(0).substring(0, 7));
        assertEquals("### ###", row(1).substring(0, 7));
        assertThrows(Exception.class, () -> call("fill", 1, 1, 1, 1, "ab"));
    }

    @Test
    void colorsReturnTheirPreviousValue() throws Exception {
        bind();

        assertArrayEquals(new Object[] { 0x000000, null }, call("setBackground", 0x336699));
        assertArrayEquals(new Object[] { 0x336699, false }, call("getBackground"));
        call("setForeground", 3, true);
        Object[] previous = call("setForeground", 0xFFFFFF);
        assertEquals(3, previous[1], "palette colors return their index");
        assertEquals(call("getPaletteColor", 3)[0], previous[0]);
    }

    @Test
    void paletteColorsCanBeChanged() throws Exception {
        bind();

        int old = (int) call("getPaletteColor", 0)[0];
        assertEquals(old, call("setPaletteColor", 0, 0x123456)[0]);
        assertEquals(0x123456, call("getPaletteColor", 0)[0]);
        assertThrows(IllegalArgumentException.class, () -> call("getPaletteColor", 16));
    }

    @Test
    void depthIsLimitedByTheGpu() throws Exception {
        bind();

        assertEquals(4, call("setDepth", 1)[0]);
        assertEquals(1, call("getDepth")[0]);
        assertThrows(IllegalArgumentException.class, () -> call("setDepth", 8));
        assertThrows(IllegalArgumentException.class, () -> call("setDepth", 3));
    }

    @Test
    void resolutionIsLimitedByTheGpu() throws Exception {
        bind();

        assertEquals(true, call("setResolution", 40, 10)[0]);
        assertArrayEquals(new Object[] { 40, 10 }, call("getResolution"));
        assertThrows(IllegalArgumentException.class, () -> call("setResolution", 81, 10));
        assertThrows(IllegalArgumentException.class, () -> call("setResolution", 80, 26));
        assertThrows(IllegalArgumentException.class, () -> call("setViewport", 41, 10),
                "viewports can't exceed the resolution");
        call("setViewport", 20, 5);
        assertArrayEquals(new Object[] { 20, 5 }, call("getViewport"));
    }

    @Test
    void videoMemoryIsLimited() throws Exception {
        double total = (double) call("totalMemory")[0];
        assertEquals(80 * 25 * ServerSideExtension.config(GraphicsCardConfig.class).vramSize(1), total);

        assertEquals(1, call("allocateBuffer")[0]);
        assertEquals(2, call("allocateBuffer", 10, 10)[0]);
        assertArrayEquals(new Object[] { null, "not enough video memory" }, call("allocateBuffer"));
        assertArrayEquals(new Object[] { null, "invalid page dimensions: must be greater than zero" },
                call("allocateBuffer", 0, 1));
        assertEquals(total - 80 * 25 - 100, (double) call("freeMemory")[0]);
        assertArrayEquals(new int[] { 1, 2 }, (int[]) call("buffers")[0]);
    }

    @Test
    void buffersAreDrawnToAndCopiedToTheScreen() throws Exception {
        bind();
        int buffer = (int) call("allocateBuffer", 10, 2)[0];

        assertEquals(0, call("setActiveBuffer", buffer)[0]);
        call("set", 1, 1, "buffered");
        assertEquals("        ", row(0).substring(0, 8), "drawing to a buffer doesn't touch the screen");

        assertEquals(true, call("bitblt", 0, 3, 2, 10, 2, buffer, 1, 1)[0]);
        assertEquals("  buffered", row(1).substring(0, 10));
    }

    @Test
    void largeDirtyBitbltsFailOnceThenPause() throws Exception {
        ServerSideExtension.config(GraphicsCardConfig.class).bitbltCost = 100;
        bind();
        int buffer = (int) call("allocateBuffer")[0];

        assertThrows(LimitReachedException.class, () -> call("bitblt", 0, 1, 1, 80, 25, buffer));
        assertEquals(true, call("bitblt", 0, 1, 1, 80, 25, buffer)[0]);
        assertTrue(computer.paused > 0);
    }

    @Test
    void freeingTheActiveBufferFallsBackToTheScreen() throws Exception {
        int buffer = (int) call("allocateBuffer", 2, 2)[0];
        call("setActiveBuffer", buffer);

        assertEquals(true, call("freeBuffer")[0]);

        assertEquals(0, call("getActiveBuffer")[0]);
        assertArrayEquals(new Object[] { null, "invalid buffer index" }, call("setActiveBuffer", buffer));
        assertArrayEquals(new Object[] { null, "no buffer at index" }, call("freeBuffer", buffer));
    }

    private Message message(String name, Node source) {
        return new Message() {

            @Override
            public Node source() {
                return source;
            }

            @Override
            public String name() {
                return name;
            }

            @Override
            public Object[] data() {
                return new Object[0];
            }

            @Override
            public void abort() {}
        };
    }

    @Test
    void stoppingTheComputerClearsTheScreenAndBuffers() throws Exception {
        bind();
        call("set", 1, 1, "text");
        call("allocateBuffer", 2, 2);

        gpu.onMessage(message("computer.stopped", computer.node));

        assertEquals(" ".repeat(80), row(0));
        assertArrayEquals(new int[0], (int[]) call("buffers")[0]);
    }

    @Test
    void savesItsScreenAndBuffers() throws Exception {
        bind();
        int buffer = (int) call("allocateBuffer", 4, 1)[0];
        call("setActiveBuffer", buffer);
        call("set", 1, 1, "vram");
        CompoundTag nbt = new CompoundTag();
        gpu.save(nbt);

        GraphicsCard loaded = new GraphicsCard(1);
        loaded.load(nbt);
        computer.node.connect(loaded.node());
        component = (Component) loaded.node();

        assertEquals(buffer, call("getActiveBuffer")[0]);
        assertEquals("v", call("get", 1, 1)[0]);
        call("setActiveBuffer", 0);
        assertEquals(screen.node().address(), call("getScreen")[0], "rebinds the screen when it connects");
    }

    @Test
    void apusAreGpus() {
        APU apu = new APU(2, 0);

        assertEquals("gpu", ((Component) apu.node()).name());
        assertEquals(0, apu.gpuTier());
        assertEquals(2, apu.cpuTier());
        assertTrue(apu.getDeviceInfo().get("product").contains("Builtin Graphics"));
    }
}
