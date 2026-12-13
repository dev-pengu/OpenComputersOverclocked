package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class PowerDistributionTest {

    private final NetworkAPIImpl api = NetworkAPIImpl.INSTANCE;

    private Connector c1, c2;

    private Connector connector(String label, double bufferSize) {
        TestHost host = new TestHost(label);
        host.node = api.newNode(host, Visibility.Network).withConnector(bufferSize).create();
        return (Connector) host.node;
    }

    @BeforeEach
    void setUp() {
        c1 = connector("c1", 100);
        c2 = connector("c2", 100);
    }

    private void connectBoth() {
        api.joinNewNetwork(c1);
        c1.connect(c2);
    }

    @Test
    void networkSumsBufferSizes() {
        connectBoth();

        assertEquals(200, c1.globalBufferSize());
        assertEquals(200, c2.globalBufferSize());
    }

    @Test
    void storedEnergyIsSpreadAcrossBuffers() {
        connectBoth();

        assertEquals(0, c1.changeBuffer(150));

        assertEquals(150, c1.globalBuffer());
        assertEquals(150, c1.localBuffer() + c2.localBuffer());
    }

    @Test
    void overflowReturnsRemainder() {
        connectBoth();
        c1.changeBuffer(150);

        assertEquals(50, c2.changeBuffer(100));
        assertEquals(200, c1.globalBuffer());
    }

    @Test
    void tryChangeBufferIsAllOrNothing() {
        connectBoth();
        c1.changeBuffer(200);

        assertFalse(c1.tryChangeBuffer(-201));
        assertEquals(200, c1.globalBuffer(), "nothing was taken");
        assertTrue(c1.tryChangeBuffer(-120));
        assertEquals(80, c1.globalBuffer());
        assertFalse(c1.tryChangeBuffer(121));
        assertTrue(c1.tryChangeBuffer(120));
        assertEquals(200, c1.globalBuffer());
    }

    @Test
    void removingConnectorUpdatesTotals() {
        connectBoth();
        c1.changeBuffer(150);
        double c2Buffer = c2.localBuffer();

        c2.remove();

        assertEquals(100, c1.globalBufferSize());
        assertEquals(c1.localBuffer(), c1.globalBuffer());
        assertEquals(c2Buffer, c2.globalBuffer(), "the removed connector keeps its own energy");
        assertEquals(100, c2.globalBufferSize());
    }

    @Test
    void splittingKeepsEachSidesEnergy() {
        Connector c3 = connector("c3", 100);
        TestHost bridge = TestHost.withNode("bridge", Visibility.None);
        api.joinNewNetwork(c1);
        c1.connect(c2);
        c2.connect(bridge.node);
        bridge.node.connect(c3);
        c1.changeBuffer(240);
        double left = c1.localBuffer() + c2.localBuffer();
        double right = c3.localBuffer();

        bridge.node.remove();

        assertEquals(200, c1.globalBufferSize());
        assertEquals(left, c1.globalBuffer(), 1e-9);
        assertEquals(100, c3.globalBufferSize());
        assertEquals(right, c3.globalBuffer(), 1e-9);
    }

    @Test
    void mergingNetworksCombinesBuffers() {
        api.joinNewNetwork(c1);
        api.joinNewNetwork(c2);
        c1.changeBuffer(30);
        c2.changeBuffer(40);

        c1.connect(c2);

        assertEquals(70, c1.globalBuffer());
        assertEquals(200, c1.globalBufferSize());
    }

    @Test
    void shrinkingBufferMovesSurplusToOthers() {
        connectBoth();
        c1.changeBuffer(150);

        c1.setLocalBufferSize(10);

        assertTrue(c1.localBuffer() <= 10);
        assertEquals(110, c1.globalBufferSize());
        assertEquals(110, c1.globalBuffer(), "surplus beyond the remaining capacity is lost");
    }

    @Test
    void zeroSizedBufferCanGrow() {
        Connector empty = connector("empty", 0);
        api.joinNewNetwork(c1);
        c1.connect(empty);
        assertEquals(100, c1.globalBufferSize());

        empty.setLocalBufferSize(50);

        assertEquals(150, c1.globalBufferSize());
        assertEquals(0, empty.changeBuffer(150));
        assertEquals(150, c1.globalBuffer());
    }

    @Test
    void connectorOutsideNetworkUsesLocalBuffer() {
        assertEquals(0, c1.changeBuffer(60));
        assertEquals(60, c1.globalBuffer());
        assertEquals(10, c1.changeBuffer(50));
        assertFalse(c1.tryChangeBuffer(-101));
        assertTrue(c1.tryChangeBuffer(-100));
        assertEquals(0, c1.localBuffer());
    }

    @Test
    void ignorePowerMakesConsumingAlwaysSucceed() {
        connectBoth();
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;

        assertTrue(c1.tryChangeBuffer(-1000));
        assertEquals(0, c1.changeBuffer(-1000));
        assertFalse(c1.tryChangeBuffer(10), "producing is refused");
        assertEquals(10, c1.changeBuffer(10));
        assertEquals(0, c1.globalBuffer());
    }

    @Test
    void bufferIsPersisted() {
        c1.changeBuffer(42);
        CompoundTag tag = new CompoundTag();
        c1.save(tag);

        Connector restored = connector("restored", 100);
        restored.load(tag);

        assertEquals(42, restored.localBuffer());
    }

    /** A tablet: its full battery, a battery upgrade, and a solar upgrade's zero-size connector. */
    @Test
    void energyFromABufferlessConnectorFillsOtherBuffers() {
        Connector tablet = connector("tablet", 100);
        Connector battery = connector("battery", 100);
        Connector solar = connector("solar", 0);
        api.joinNewNetwork(tablet);
        tablet.connect(battery);
        tablet.connect(solar);
        tablet.changeBuffer(100);

        assertEquals(0, solar.changeBuffer(30), 1e-9);
        assertEquals(100, tablet.localBuffer(), 1e-9);
        assertEquals(30, battery.localBuffer(), 1e-9);
        assertEquals(130, tablet.globalBuffer(), 1e-9);
    }

    @Test
    void energyIntoAFullBufferFillsOtherBuffers() {
        Connector tablet = connector("tablet", 100);
        Connector battery = connector("battery", 100);
        api.joinNewNetwork(tablet);
        tablet.connect(battery);
        tablet.changeBuffer(100);

        assertEquals(0, tablet.changeBuffer(30), 1e-9);
        assertEquals(30, battery.localBuffer(), 1e-9);
    }
}
