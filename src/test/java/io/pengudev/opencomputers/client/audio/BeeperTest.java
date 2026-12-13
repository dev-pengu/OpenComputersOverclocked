package io.pengudev.opencomputers.client.audio;

import io.pengudev.opencomputers.common.network.packet.BeepPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.*;

class BeeperTest {

    @Test
    void patternLengthIncludesLongTonesAndPauses() {
        // ".-" at 100 ms: 100 ms + 50 ms pause + 200 ms, at 44.1 kHz.
        ByteBuffer data = Beeper.squareWave(".-", 440, 100, 32);
        assertEquals(4410 + 2205 + 8820, data.remaining());
    }

    @Test
    void squareWaveSwingsAroundTheMidpointByTheAmplitude() {
        ByteBuffer data = Beeper.squareWave(".", 441, 100, 32);
        assertEquals(128 + 32, data.get(0) & 0xFF);
        // A period of 441 Hz is 100 samples: high for the first half, low for the second.
        assertEquals(128 - 32, data.get(75) & 0xFF);
    }

    @Test
    void pausesAreSilent() {
        ByteBuffer data = Beeper.squareWave("..", 440, 100, 32);
        assertEquals(128, data.get(4410) & 0xFF);
        assertEquals(128, data.get(4410 + 2204) & 0xFF);
    }

    @Test
    void packetRoundTripsAndCutsLongPatterns() {
        String pattern = ".".repeat(BeepPacket.MAX_PATTERN_LENGTH + 10);
        BeepPacket packet = new BeepPacket(new Vec3(1.5, 64, -2.5), pattern, (short) 1000, (short) 200);
        assertEquals(BeepPacket.MAX_PATTERN_LENGTH, packet.pattern().length());

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        packet.encode(buffer);
        assertEquals(packet, BeepPacket.decode(buffer));
    }
}
