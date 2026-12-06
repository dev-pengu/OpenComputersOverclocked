package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.component.gpu.GraphicsCard;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class ScreenTextBufferTest {

    private static final EnvironmentHost HOST = new EnvironmentHost() {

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
        public void markDirty() {}
    };

    /** The server's buffer: records operations although there's no level. */
    private static ScreenTextBuffer serverBuffer(int tier) {
        return new ScreenTextBuffer(HOST, tier) {

            @Override
            protected boolean isRecording() {
                return true;
            }
        };
    }

    private FileSystemComponentTest.Computer computer;
    private ScreenTextBuffer server;
    private ScreenTextBuffer client;
    private Component gpu;

    @BeforeEach
    void setUp() throws Exception {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        server = serverBuffer(2);
        client = new ScreenTextBuffer(HOST, 2);
        client.loadClientState(server.saveClientState());
        computer.node.connect(server.node());
        GraphicsCard card = new GraphicsCard(2);
        computer.node.connect(card.node());
        gpu = (Component) card.node();
        call("bind", server.node().address());
    }

    private Object[] call(String method, Object... args) throws Exception {
        return gpu.invoke(method, computer, args);
    }

    /** Sends what the server recorded to the client. */
    private void sync() {
        byte[] operations = server.takePendingOperations();
        if (operations != null) {
            client.applyOperations(operations);
        }
    }

    private void assertInSync() {
        sync();
        TextBufferData expected = server.data();
        TextBufferData actual = client.data();
        assertEquals(expected.toString(), actual.toString());
        assertEquals(expected.format().depth(), actual.format().depth());
        for (int y = 0; y < expected.height(); y++) {
            assertArrayEquals(expected.color()[y], actual.color()[y], "colors of row " + y);
        }
        assertEquals(server.getViewportWidth(), client.getViewportWidth());
        assertEquals(server.getViewportHeight(), client.getViewportHeight());
        assertEquals(server.getPowerState(), client.getPowerState());
    }

    @Test
    void clientsStartFromTheFullState() {
        server.set(0, 0, "hello", false);
        server.takePendingOperations();

        ScreenTextBuffer fresh = new ScreenTextBuffer(HOST, 2);
        fresh.loadClientState(server.saveClientState());

        assertEquals(server.data().toString(), fresh.data().toString());
    }

    @Test
    void nothingIsRecordedWithoutChanges() {
        server.takePendingOperations();

        assertNull(server.takePendingOperations());
    }

    @Test
    void drawingIsReplayedOnClients() throws Exception {
        call("setBackground", 0x336699);
        call("setForeground", 0xFFCC00);
        call("fill", 1, 1, 20, 5, "#");
        call("set", 3, 2, "Hello, world 漢字");
        call("set", 10, 1, "vertical", true);
        call("copy", 1, 1, 20, 5, 30, 10);
        call("setForeground", 3, true);
        call("set", 1, 20, "palette");

        assertInSync();
    }

    @Test
    void paletteDepthAndResolutionChangesAreReplayed() throws Exception {
        call("setPaletteColor", 3, 0x123456);
        call("setDepth", 4);
        call("set", 1, 1, "four bits");
        call("setResolution", 40, 10);
        call("setViewport", 30, 8);
        call("set", 1, 2, "smaller");

        assertInSync();
        assertEquals(40, client.data().width());
    }

    @Test
    void bitbltsSendTheChangedArea() throws Exception {
        int buffer = (int) call("allocateBuffer", 10, 3)[0];
        call("setActiveBuffer", buffer);
        call("setBackground", 0xFF0000);
        call("fill", 1, 1, 10, 3, "x");
        call("setActiveBuffer", 0);
        server.takePendingOperations();
        client.loadClientState(server.saveClientState());

        call("bitblt", 0, 5, 5, 10, 3, buffer);

        assertInSync();
        assertEquals('x', client.data().get(4, 4));
    }

    @Test
    void rawSetsAndPowerAreReplayed() {
        server.rawSetText(2, 1, new int[][] { { 'a', 'b', 'c' }, { 'd' } });
        server.rawSetForeground(2, 1, new int[][] { { 0xFF0000, 0x00FF00 } });
        server.rawSetBackground(0, 0, new int[][] { { 0x0000FF } });
        server.setPowerState(false);

        assertInSync();
    }

    @Test
    void blankScreensCostNothing() {
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;

        server.update();

        assertTrue(server.isVisible(), "nothing lit, so no energy needed");
    }

    @Test
    void screensWithoutEnergyStopShowingTheirText() throws Exception {
        call("set", 1, 1, "hello");
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;

        server.update();
        sync();

        assertFalse(server.isVisible());
        assertFalse(client.isVisible(), "clients stop drawing it");
        assertTrue(client.getPowerState(), "the screen is still on");
        assertEquals("hello", client.data().lineToString(0).substring(0, 5), "and keeps its text");
    }

    @Test
    void screensWithEnergyShowTheirText() throws Exception {
        call("set", 1, 1, "hello");

        server.update();
        sync();

        assertTrue(client.isVisible());
    }

    @Test
    void touchModeIsSentToClients() throws Exception {
        Component screen = (Component) server.node();

        assertEquals(false, screen.invoke("setTouchModeInverted", computer, true)[0]);
        sync();

        assertTrue(client.isTouchModeInverted());
        assertEquals(true, screen.invoke("isTouchModeInverted", computer)[0]);
        ScreenTextBuffer fresh = new ScreenTextBuffer(HOST, 2);
        fresh.loadClientState(server.saveClientState());
        assertTrue(fresh.isTouchModeInverted());
    }

    @Test
    void screensKnowTheirKeyboards() throws Exception {
        Keyboard keyboard = new Keyboard(HOST);
        server.node().connect(keyboard.node());

        Object[] keyboards = ((Component) server.node()).invoke("getKeyboards", computer);

        assertArrayEquals(new String[] { keyboard.node().address() }, (String[]) keyboards[0]);
    }

    @Test
    void depthIsLimitedByTheScreen() {
        ScreenTextBuffer basic = serverBuffer(0);

        assertEquals(ColorDepth.OneBit, basic.getMaximumColorDepth());
        assertThrows(IllegalArgumentException.class, () -> basic.setColorDepth(ColorDepth.FourBit));
        assertThrows(IllegalArgumentException.class, () -> basic.setResolution(51, 16));
    }
}
