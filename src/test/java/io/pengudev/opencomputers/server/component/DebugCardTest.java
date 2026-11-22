package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class DebugCardTest {

    private record Setup(FileSystemComponentTest.Computer computer, NetworkCardTest.Listener listener,
                         DebugCard card) {

        Object[] call(String method, Object... args) throws Exception {
            return ((Component) card.node()).invoke(method, computer, args);
        }
    }

    private static Setup setUp() {
        FileSystemComponentTest.Computer computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        NetworkCardTest.Listener listener = new NetworkCardTest.Listener();
        computer.node.connect(listener.node);
        DebugCard card = new DebugCard(new RedstoneCardTest.Host());
        computer.node.connect(card.node());
        return new Setup(computer, listener, card);
    }

    @Test
    void sendsMessagesToOtherDebugCards() throws Exception {
        Setup a = setUp();
        Setup b = setUp();

        assertEquals("debug", ((Component) a.card.node()).name());
        a.call("sendToDebugCard", b.card.address(), "hello", 42.0);

        Message signal = b.listener.messages.stream()
                .filter(m -> m.name().equals("computer.signal") && "debug_message".equals(m.data()[0]))
                .findFirst().orElseThrow();
        assertArrayEquals(new Object[] { "debug_message", a.card.address(), 0, 0.0, "hello", 42.0 },
                signal.data());
        assertTrue(a.listener.messages.stream().noneMatch(m -> m.name().equals("computer.signal")),
                "not to itself");
    }

    @Test
    void deniedAccessFailsEveryCall() throws Exception {
        ComputerConfig config = ServerSideExtension.config(ComputerConfig.class);
        ComputerConfig.DebugCardAccess old = config.debugCardAccess;
        try {
            Setup setup = setUp();
            assertEquals(0.0, setup.call("getX")[0]);
            config.debugCardAccess = ComputerConfig.DebugCardAccess.DENY;
            Exception e = assertThrows(Exception.class, () -> setup.call("getX"));
            assertTrue(String.valueOf(e.getMessage()).contains("disabled") ||
                    String.valueOf(e.getCause()).contains("disabled"), String.valueOf(e));
        } finally {
            config.debugCardAccess = old;
        }
    }
}
