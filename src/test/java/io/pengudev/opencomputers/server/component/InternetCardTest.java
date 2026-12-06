package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.module.InternetConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class InternetCardTest {

    private FileSystemComponentTest.Computer computer;
    private InternetCard card;

    @BeforeEach
    void setUp() {
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        card = new InternetCard();
        computer.node.connect(card.node());
    }

    private Object[] call(String method, Object... args) throws Exception {
        return ((Component) card.node()).invoke(method, computer, args);
    }

    @Test
    void reportsWhatsEnabled() throws Exception {
        assertEquals("internet", ((Component) card.node()).name());
        assertEquals(true, call("isHttpEnabled")[0]);
        assertEquals(true, call("isTcpEnabled")[0]);
        ServerSideExtension.config(InternetConfig.class).enableHttp = false;
        assertEquals(false, call("isHttpEnabled")[0]);
        assertArrayEquals(new Object[] { null, "http requests are unavailable" },
                call("request", "https://example.com"));
    }

    @Test
    void invalidRulesMakeTheInternetUnavailable() throws Exception {
        ServerSideExtension.config(InternetConfig.class).filteringRules = new String[] { "nonsense" };

        assertArrayEquals(new Object[] { null, "internet access is unavailable" },
                call("request", "https://example.com"));
        assertArrayEquals(new Object[] { null, "internet access is unavailable" },
                call("connect", "example.com", 80));
    }

    @Test
    void onlyTheOwningComputerMayUseIt() {
        FileSystemComponentTest.Computer other = new FileSystemComponentTest.Computer();
        computer.node.connect(other.node);

        assertThrows(IllegalArgumentException.class,
                () -> ((Component) card.node()).invoke("request", other, "https://example.com"));
    }

    @Test
    void requestsNeedHttpAddresses() {
        assertThrows(FileNotFoundException.class, () -> call("request", "ftp://example.com"));
        assertThrows(FileNotFoundException.class, () -> call("request", "not a url"));
        ServerSideExtension.config(InternetConfig.class).enableHttpHeaders = false;
        assertDoesNotThrow(() -> call("request", "https://example.com").length);
    }

    @Test
    void connectionsAreLimited() throws Exception {
        ServerSideExtension.config(InternetConfig.class).maxTcpConnections = 1;

        call("request", "http://127.0.0.1/");

        assertThrows(IOException.class, () -> call("request", "http://127.0.0.1/"));
    }

    @Test
    void blockedAddressesFailInTheBackground() throws Exception {
        InternetCard.HttpRequest request = (InternetCard.HttpRequest) call("request", "http://127.0.0.1/")[0];

        IOException error = assertThrows(IOException.class, () -> {
            for (int i = 0; i < 200; i++) {
                if ((boolean) request.finishConnect(computer, null)[0]) {
                    return;
                }
                Thread.sleep(10);
            }
        });
        assertEquals("address is not allowed", error.getMessage());
    }

    @Test
    void refusedSocketsAreClosed() throws Exception {
        InternetCard.TcpSocket socket = (InternetCard.TcpSocket) call("connect", "127.0.0.1", 80)[0];

        // The lookup is refused by the rules, which closes the socket.
        IOException error = assertThrows(IOException.class, () -> {
            for (int i = 0; i < 200; i++) {
                socket.finishConnect(computer, null);
                Thread.sleep(10);
            }
        });
        assertEquals("connection lost", error.getMessage());
    }

    @Test
    void connectionsCloseWhenTheComputerStops() throws Exception {
        ServerSideExtension.config(InternetConfig.class).maxTcpConnections = 1;
        call("request", "http://127.0.0.1/");

        card.onMessage(new io.pengudev.opencomputers.api.network.Message() {

            @Override
            public io.pengudev.opencomputers.api.network.Node source() {
                return computer.node;
            }

            @Override
            public String name() {
                return "computer.stopped";
            }

            @Override
            public Object[] data() {
                return new Object[0];
            }

            @Override
            public void abort() {}
        });

        assertDoesNotThrow(() -> call("request", "http://127.0.0.1/"), "the slot is free again");
    }

    @Test
    void tcpAddressesNeedAPort() {
        assertEquals(URI.create("oc://example.com:80"), InternetCard.checkUri("example.com", 80));
        assertEquals("example.com", InternetCard.checkUri("example.com:25", -1).getHost());
        assertEquals(25, InternetCard.checkUri("example.com:25", -1).getPort());
        assertThrows(IllegalArgumentException.class, () -> InternetCard.checkUri("example.com", -1));
    }
}
