package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class LinkedCardTest {

    private final List<LinkedCard> cards = new ArrayList<>();
    private FileSystemComponentTest.Computer computer;
    private NetworkCardTest.Listener listener;

    @BeforeEach
    void setUp() {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        listener = new NetworkCardTest.Listener();
        computer.node.connect(listener.node);
    }

    @AfterEach
    void tearDown() {
        // Leave the tunnels, which are global.
        cards.forEach(card -> card.node().remove());
    }

    /** A card on the tunnel, as if it was crafted with that channel. */
    private LinkedCard card(String tunnel) {
        LinkedCard card = new LinkedCard();
        CompoundTag nbt = new CompoundTag();
        nbt.putString(LinkedCard.TAG_TUNNEL, tunnel);
        card.load(nbt);
        computer.node.connect(card.node());
        cards.add(card);
        return card;
    }

    private Object[] call(LinkedCard card, String method, Object... args) throws Exception {
        return ((Component) card.node()).invoke(method, computer, args);
    }

    private List<Object[]> received(LinkedCard card) {
        return listener.messages.stream()
                .filter(m -> m.name().equals("computer.signal") && m.source() == card.node() &&
                        "modem_message".equals(m.data()[0]))
                .map(m -> m.data())
                .toList();
    }

    @Test
    void sendsToItsPartner() throws Exception {
        LinkedCard a = card("pair");
        LinkedCard b = card("pair");

        assertEquals("tunnel", ((Component) a.node()).name());
        assertEquals(true, call(a, "send", "hello".getBytes(StandardCharsets.UTF_8), 1.0)[0]);

        assertTrue(received(a).isEmpty(), "not to itself");
        Object[] signal = received(b).get(0);
        assertEquals(a.node().address(), signal[1]);
        assertEquals(0, signal[2], "no ports");
        assertEquals(0.0, signal[3], "no distance");
        assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), (byte[]) signal[4]);
        assertEquals(1.0, signal[5]);
    }

    @Test
    void otherTunnelsDontReceive() throws Exception {
        LinkedCard a = card("one");
        LinkedCard other = card("two");

        call(a, "send", "hello");

        assertTrue(received(other).isEmpty());
        assertEquals("one", call(a, "getChannel")[0]);
    }

    @Test
    void cardsLeaveTheirTunnelWhenRemoved() throws Exception {
        LinkedCard a = card("pair");
        LinkedCard b = card("pair");
        b.node().remove();

        call(a, "send", "hello");

        assertTrue(received(b).isEmpty());
    }

    @Test
    void uncraftedCardsShareTheDefaultTunnel() throws Exception {
        LinkedCard a = new LinkedCard();
        computer.node.connect(a.node());
        cards.add(a);

        assertEquals(LinkedCard.DEFAULT_TUNNEL, call(a, "getChannel")[0]);
    }

    @Test
    void sendingIsExpensive() throws Exception {
        LinkedCard a = card("pair");
        card("pair");
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;

        assertArrayEquals(new Object[] { null, "not enough energy" }, call(a, "send", "hello"));
    }

    @Test
    void wakeMessagesStartThePartnersComputer() throws Exception {
        LinkedCard a = card("pair");
        LinkedCard b = card("pair");
        b.node().connect(listener.node);
        call(b, "setWakeMessage", "wake");

        call(a, "send", "wake");

        assertTrue(listener.wasStarted());
    }
}
