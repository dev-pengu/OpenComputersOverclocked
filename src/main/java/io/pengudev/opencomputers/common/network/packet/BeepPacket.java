package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/**
 * A computer's speaker beeping at a position: a pattern of short ({@code .}) and long (any other character) tones of
 * the frequency, each short tone lasting the duration. A plain {@code computer.beep(frequency, duration)} is the
 * pattern {@code "."}.
 */
public record BeepPacket(Vec3 position, String pattern, short frequency, short duration)
        implements NetworkService.NetPacket {

    /** The longest pattern sent; longer ones are cut, so one call can't make a minutes-long tone. */
    public static final int MAX_PATTERN_LENGTH = 32;

    public BeepPacket {
        if (pattern.length() > MAX_PATTERN_LENGTH) {
            pattern = pattern.substring(0, MAX_PATTERN_LENGTH);
        }
    }

    public static BeepPacket decode(FriendlyByteBuf buffer) {
        return new BeepPacket(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                buffer.readUtf(MAX_PATTERN_LENGTH), buffer.readShort(), buffer.readShort());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeDouble(position.x);
        buffer.writeDouble(position.y);
        buffer.writeDouble(position.z);
        buffer.writeUtf(pattern, MAX_PATTERN_LENGTH);
        buffer.writeShort(frequency);
        buffer.writeShort(duration);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onBeep(this));
    }
}
