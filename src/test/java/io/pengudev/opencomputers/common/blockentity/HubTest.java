package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class HubTest {

    private final List<Packet> relayed = new ArrayList<>();
    private final List<Direction> sources = new ArrayList<>();

    private Hub hub(int delay, int amount, int queue) {
        return new Hub(new Hub.Owner() {

            @Override
            public void onPacket(Hub.Plug plug, Packet packet) {}

            @Override
            public void relay(@Nullable Direction source, Packet packet) {
                relayed.add(packet);
                sources.add(source);
            }
        }, side -> side != Direction.SOUTH, 0, delay, amount, queue);
    }

    private static Packet packet(int port) {
        return NetworkAPIImpl.INSTANCE.newPacket("a", null, port, new Object[0]);
    }

    @Test
    void sidesWithoutNodes() {
        Hub hub = hub(5, 1, 20);
        assertNull(hub.sidedNode(Direction.SOUTH));
        assertNotNull(hub.sidedNode(Direction.NORTH));
        assertFalse(hub.isConnected());
    }

    @Test
    void relaysAfterTheDelayAndAmountAtATime() {
        Hub hub = hub(3, 2, 20);
        for (int i = 0; i < 3; i++) {
            assertTrue(hub.tryEnqueue(Direction.UP, packet(i)));
        }
        hub.tick(1);
        hub.tick(2);
        assertTrue(relayed.isEmpty(), "waits for the delay");
        hub.tick(3);
        assertEquals(2, relayed.size(), "the amount per cycle");
        assertEquals(Direction.UP, sources.get(0));
        assertEquals(1, hub.queueSize());
        hub.tick(4);
        hub.tick(5);
        hub.tick(6);
        assertEquals(3, relayed.size());
        assertEquals(0, hub.queueSize());
    }

    @Test
    void relayedPacketsHopAndDeadOnesAreDropped() {
        Hub hub = hub(1, 10, 20);
        Packet packet = packet(1);
        assertTrue(hub.tryEnqueue(null, packet));
        hub.tick(1);
        assertEquals(packet.ttl() - 1, relayed.get(0).ttl());

        Packet dead = packet;
        while (dead.ttl() > 0) {
            dead = dead.hop();
        }
        assertFalse(hub.tryEnqueue(null, dead));
    }

    @Test
    void theQueueIsLimited() {
        Hub hub = hub(5, 1, 2);
        assertTrue(hub.tryEnqueue(null, packet(1)));
        assertTrue(hub.tryEnqueue(null, packet(2)));
        assertFalse(hub.tryEnqueue(null, packet(3)));
        hub.maxQueueSize = 3;
        assertTrue(hub.tryEnqueue(null, packet(3)), "upgrades raise it");
    }

    @Test
    void averagesPacketsPerCycle() {
        Hub hub = hub(1, 1, 100);
        for (int i = 0; i < 20; i++) {
            hub.tryEnqueue(null, packet(i));
            hub.tick(i);
        }
        assertEquals(1, hub.packetsPerCycleAverage());
        for (int i = 0; i < 20; i++) {
            hub.tick(100 + i);
        }
        assertEquals(0, hub.packetsPerCycleAverage(), "idle cycles count too");
    }

    @Test
    void savesTheQueue() {
        Hub hub = hub(5, 1, 20);
        hub.tryEnqueue(Direction.EAST, packet(7));
        CompoundTag tag = new CompoundTag();
        hub.save(tag);

        Hub loaded = hub(1, 1, 20);
        loaded.load(tag);
        assertEquals(1, loaded.queueSize());
        for (int i = 0; i < 10 && relayed.isEmpty(); i++) {
            loaded.tick(i);
        }
        assertEquals(7, relayed.get(0).port());
        assertEquals(Direction.EAST, sources.get(0));
    }
}
