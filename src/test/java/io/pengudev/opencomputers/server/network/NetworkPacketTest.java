package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class NetworkPacketTest {

    private final NetworkAPIImpl api = NetworkAPIImpl.INSTANCE;

    private Packet roundTrip(Packet packet) {
        CompoundTag tag = new CompoundTag();
        packet.save(tag);
        return api.newPacket(tag);
    }

    @Test
    void unicastPacketSurvivesSaving() {
        Packet packet = api.newPacket("src", "dst", 42,
                new Object[] { true, 7, 1.5, "text", new byte[] { 1, 2 }, null, 9L, 2.5f });

        Packet loaded = roundTrip(packet);

        assertEquals("src", loaded.source());
        assertEquals("dst", loaded.destination());
        assertEquals(42, loaded.port());
        assertEquals(5, loaded.ttl());
        Object[] data = loaded.data();
        assertEquals(Boolean.TRUE, data[0]);
        assertEquals(7, data[1]);
        assertEquals(1.5, data[2]);
        assertEquals("text", data[3]);
        assertArrayEquals(new byte[] { 1, 2 }, (byte[]) data[4]);
        assertNull(data[5]);
        assertEquals(9L, data[6]);
        assertEquals(2.5f, data[7]);
        assertEquals(packet.size(), loaded.size());
    }

    @Test
    void broadcastPacketSurvivesSaving() {
        Packet loaded = roundTrip(api.newPacket("src", null, 1, new Object[0]));

        assertNull(loaded.destination());
    }

    @Test
    void hopDecrementsTtl() {
        Packet packet = api.newPacket("src", null, 1, new Object[] { "x" });

        Packet hopped = packet.hop();

        assertEquals(4, hopped.ttl());
        assertEquals(5, packet.ttl(), "the original packet is unchanged");
        assertArrayEquals(packet.data(), hopped.data());
    }

    @Test
    void sizeCountsPartsAndValues() {
        // 2 per part, plus: boolean 1, int 4, double 8, string length, null 1
        Packet packet = api.newPacket("src", null, 1, new Object[] { true, 1, 1.0, "abc", null });

        assertEquals(5 * 2 + 1 + 4 + 8 + 3 + 1, packet.size());
    }

    @Test
    void tooManyPartsAreRejected() {
        int max = ServerSideExtension.config(NetworkConfig.class).maxNetworkPacketParts;

        assertDoesNotThrow(() -> api.newPacket("src", null, 1, new Object[max]));
        assertThrows(IllegalArgumentException.class, () -> api.newPacket("src", null, 1, new Object[max + 1]));
    }

    @Test
    void oversizedPacketsAreRejected() {
        ServerSideExtension.config(NetworkConfig.class).maxNetworkPacketSize = 100;

        assertThrows(IllegalArgumentException.class,
                () -> api.newPacket("src", null, 1, new Object[] { "x".repeat(200) }));
    }

    @Test
    void unsupportedValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> api.newPacket("src", null, 1, new Object[] { new Object() }));
    }
}
