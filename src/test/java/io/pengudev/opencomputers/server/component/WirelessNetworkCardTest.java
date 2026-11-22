package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class WirelessNetworkCardTest {

    /** A host at the origin, without a level: the wireless network itself isn't involved. */
    private static final EnvironmentHost HOST = new EnvironmentHost() {

        @Override
        public Level level() {
            return null;
        }

        @Override
        public double xPosition() {
            return 0.5;
        }

        @Override
        public double yPosition() {
            return 0.5;
        }

        @Override
        public double zPosition() {
            return 0.5;
        }

        @Override
        public void markDirty() {}
    };

    /** Another wireless endpoint, blocks east of the host. */
    private static WirelessEndpoint endpointAt(int x) {
        return new WirelessEndpoint() {

            @Override
            public int x() {
                return x;
            }

            @Override
            public int y() {
                return 0;
            }

            @Override
            public int z() {
                return 0;
            }

            @Override
            public Level level() {
                return null;
            }

            @Override
            public void receivePacket(Packet packet, WirelessEndpoint sender) {}
        };
    }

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

    private <T extends NetworkCard> T install(T card) {
        computer.node.connect(card.node());
        return card;
    }

    private Object[] call(NetworkCard card, String method, Object... args) throws Exception {
        return ((Component) card.node()).invoke(method, computer, args);
    }

    private static Packet packet(String source, int port) {
        return NetworkAPIImpl.INSTANCE.newPacket(source, null, port, new Object[] { "hi" });
    }

    @Test
    void tiersDifferInRangeWiringAndPorts() throws Exception {
        WirelessNetworkCard tier1 = install(new WirelessNetworkCard.Tier1(HOST));
        WirelessNetworkCard tier2 = install(new WirelessNetworkCard.Tier2(HOST));

        assertEquals("modem", ((Component) tier1.node()).name());
        assertEquals(true, call(tier1, "isWireless")[0]);
        assertEquals(false, call(tier1, "isWired")[0]);
        assertEquals(true, call(tier2, "isWired")[0]);
        assertEquals(16.0, call(tier1, "getStrength")[0]);
        assertEquals(400.0, call(tier2, "getStrength")[0]);
        call(tier1, "open", 1);
        assertThrows(IOException.class, () -> call(tier1, "open", 2), "tier 1 cards have one port");
    }

    @Test
    void strengthIsLimitedToTheRange() throws Exception {
        WirelessNetworkCard card = install(new WirelessNetworkCard.Tier1(HOST));

        assertEquals(10.0, call(card, "setStrength", 10)[0]);
        assertEquals(16.0, call(card, "setStrength", 1000)[0]);
        assertEquals(0.0, call(card, "setStrength", -5)[0]);
    }

    @Test
    void wirelessPacketsArriveWithTheirDistanceWithinRange() throws Exception {
        WirelessNetworkCard card = install(new WirelessNetworkCard.Tier1(HOST));
        call(card, "open", 1);

        card.receivePacket(packet("near", 1), endpointAt(10));
        card.receivePacket(packet("far", 1), endpointAt(100));

        var received = listener.modemMessages(card);
        assertEquals(1, received.size(), "only the one in range");
        assertEquals("near", received.get(0)[1]);
        assertEquals(10.0, (double) received.get(0)[3], 1e-9);
    }

    @Test
    void onlyTierTwoReceivesWiredPackets() throws Exception {
        WirelessNetworkCard tier1 = install(new WirelessNetworkCard.Tier1(HOST));
        WirelessNetworkCard tier2 = install(new WirelessNetworkCard.Tier2(HOST));
        NetworkCard wired = install(new NetworkCard(HOST));
        call(tier1, "open", 1);
        call(tier2, "open", 1);

        call(wired, "broadcast", 1, "over the cable");

        assertTrue(listener.modemMessages(tier1).isEmpty());
        assertEquals(1, listener.modemMessages(tier2).size());
        assertEquals(0.0, listener.modemMessages(tier2).get(0)[3]);
    }

    @Test
    void sendingCostsEnergyByStrength() throws Exception {
        WirelessNetworkCard card = install(new WirelessNetworkCard.Tier1(HOST));
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;

        Exception e = assertThrows(Exception.class, () -> call(card, "broadcast", 1, "hi"));
        assertEquals("not enough energy", e.getMessage());

        call(card, "setStrength", 0);
        assertEquals(true, call(card, "broadcast", 1, "hi")[0], "no strength, no cost (and no range)");
    }

    @Test
    void strengthIsSaved() throws Exception {
        WirelessNetworkCard card = install(new WirelessNetworkCard.Tier2(HOST));
        call(card, "setStrength", 123);
        CompoundTag nbt = new CompoundTag();
        card.save(nbt);

        WirelessNetworkCard loaded = install(new WirelessNetworkCard.Tier2(HOST));
        loaded.load(nbt);

        assertEquals(123.0, call(loaded, "getStrength")[0]);
    }
}
