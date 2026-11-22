package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class NetworkCardTest {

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

    /** Records the messages it gets, like a computer would turn them into signals. */
    static final class Listener implements Environment {

        final Node node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).create();
        final List<Message> messages = new ArrayList<>();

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
            messages.add(message);
        }

        /** The modem_message signals from the card. */
        List<Object[]> modemMessages(NetworkCard card) {
            return messages.stream()
                    .filter(m -> m.name().equals("computer.signal") && m.source() == card.node() &&
                            "modem_message".equals(m.data()[0]))
                    .map(Message::data)
                    .toList();
        }

        boolean wasStarted() {
            return messages.stream().anyMatch(m -> m.name().equals("computer.start"));
        }
    }

    private FileSystemComponentTest.Computer computer;
    private Listener listener;
    private NetworkCard a;
    private NetworkCard b;

    @BeforeEach
    void setUp() {
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        listener = new Listener();
        computer.node.connect(listener.node);
        a = new NetworkCard(HOST);
        b = new NetworkCard(HOST);
        computer.node.connect(a.node());
        computer.node.connect(b.node());
    }

    private Object[] call(NetworkCard card, String method, Object... args) throws Exception {
        return ((Component) card.node()).invoke(method, computer, args);
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void isAWiredModem() throws Exception {
        assertEquals("modem", ((Component) a.node()).name());
        assertEquals(true, call(a, "isWired")[0]);
        assertEquals(false, call(a, "isWireless")[0]);
        assertEquals(8192, call(a, "maxPacketSize")[0]);
    }

    @Test
    void portsOpenAndClose() throws Exception {
        assertEquals(true, call(a, "open", 1)[0]);
        assertEquals(false, call(a, "open", 1)[0], "already open");
        assertEquals(true, call(a, "isOpen", 1)[0]);
        assertEquals(true, call(a, "close", 1)[0]);
        assertEquals(false, call(a, "isOpen", 1)[0]);
        call(a, "open", 2);
        call(a, "open", 3);
        assertEquals(true, call(a, "close")[0], "closes all");
        assertEquals(false, call(a, "close")[0]);
        assertThrows(IllegalArgumentException.class, () -> call(a, "open", 0));
        assertThrows(IllegalArgumentException.class, () -> call(a, "open", 65536));
    }

    @Test
    void openPortsAreLimited() throws Exception {
        ServerSideExtension.config(NetworkConfig.class).maxOpenPorts = new int[] { 2, 1, 16 };

        call(a, "open", 1);
        call(a, "open", 2);

        assertThrows(IOException.class, () -> call(a, "open", 3));
    }

    @Test
    void sentPacketsArriveOnOpenPorts() throws Exception {
        call(b, "open", 123);

        call(a, "send", b.node().address(), 123, bytes("hello"), 42.0);

        List<Object[]> received = listener.modemMessages(b);
        assertEquals(1, received.size());
        Object[] signal = received.get(0);
        assertEquals(a.node().address(), signal[1], "from the sender");
        assertEquals(123, signal[2]);
        assertEquals(0.0, signal[3], "wired: no distance");
        assertArrayEquals(bytes("hello"), (byte[]) signal[4]);
        assertEquals(42.0, signal[5]);
    }

    @Test
    void packetsOnClosedPortsOrForOthersAreIgnored() throws Exception {
        call(a, "send", b.node().address(), 1, bytes("closed"));
        call(b, "open", 1);
        call(a, "send", "someone else", 1, bytes("not for b"));

        assertTrue(listener.modemMessages(b).isEmpty());
    }

    @Test
    void broadcastsReachEveryOtherCard() throws Exception {
        call(a, "open", 5);
        call(b, "open", 5);

        call(a, "broadcast", 5, bytes("all"));

        assertEquals(1, listener.modemMessages(b).size());
        assertTrue(listener.modemMessages(a).isEmpty(), "not the sender");
    }

    @Test
    void packetsAreLimited() {
        ServerSideExtension.config(NetworkConfig.class).maxNetworkPacketSize = 16;

        assertThrows(IllegalArgumentException.class, () -> call(a, "broadcast", 1, new byte[64]));
        Object[] tooManyParts = { 1, 1, 1, 1, 1, 1, 1, 1, 1, 1 };
        ServerSideExtension.config(NetworkConfig.class).maxNetworkPacketSize = 8192;
        Object[] args = new Object[tooManyParts.length + 1];
        args[0] = 1;
        System.arraycopy(tooManyParts, 0, args, 1, tooManyParts.length);
        assertThrows(IllegalArgumentException.class, () -> call(a, "broadcast", args));
    }

    @Test
    void wakeMessagesStartTheComputerOnAnyPort() throws Exception {
        // The card tells its neighbors, i.e. its computer, to start.
        b.node().connect(listener.node);
        assertArrayEquals(new Object[] { null, false }, call(b, "setWakeMessage", "wake up"));

        call(a, "broadcast", 99, bytes("not it"));
        assertFalse(listener.wasStarted());
        call(a, "broadcast", 99, bytes("wake up"), 1.0);
        assertFalse(listener.wasStarted(), "extra data needs fuzzy matching");
        call(a, "broadcast", 99, bytes("wake up"));
        assertTrue(listener.wasStarted(), "even though the port is closed");
        assertArrayEquals(new Object[] { "wake up", false }, call(b, "getWakeMessage"));
    }

    @Test
    void fuzzyWakeMessagesIgnoreExtraData() throws Exception {
        b.node().connect(listener.node);
        call(b, "setWakeMessage", "wake up", true);

        call(a, "broadcast", 1, bytes("wake up"), 1.0, 2.0);

        assertTrue(listener.wasStarted());
    }

    @Test
    void portsAndWakeMessagesAreSaved() throws Exception {
        call(a, "open", 7);
        call(a, "setWakeMessage", "wake", true);
        CompoundTag nbt = new CompoundTag();
        a.save(nbt);

        NetworkCard loaded = new NetworkCard(HOST);
        loaded.load(nbt);
        computer.node.connect(loaded.node());

        assertEquals(true, call(loaded, "isOpen", 7)[0]);
        assertArrayEquals(new Object[] { "wake", true }, call(loaded, "getWakeMessage"));
    }
}
