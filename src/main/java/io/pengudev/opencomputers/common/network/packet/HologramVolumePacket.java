package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/**
 * Columns of a hologram that changed. With {@code reset}, all other columns are empty, which is how clearing it and
 * changes to most of it are sent: only the columns with something in them.
 */
public record HologramVolumePacket(BlockPos pos, boolean reset, int[] columns, int[] lows, int[] highs)
        implements NetworkService.NetPacket {

    public static HologramVolumePacket decode(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        boolean reset = buffer.readBoolean();
        int count = buffer.readVarInt();
        int[] columns = new int[count];
        int[] lows = new int[count];
        int[] highs = new int[count];
        for (int i = 0; i < count; i++) {
            columns[i] = buffer.readUnsignedShort();
            lows[i] = buffer.readInt();
            highs[i] = buffer.readInt();
        }
        return new HologramVolumePacket(pos, reset, columns, lows, highs);
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeBoolean(reset);
        buffer.writeVarInt(columns.length);
        for (int i = 0; i < columns.length; i++) {
            buffer.writeShort(columns[i]);
            buffer.writeInt(lows[i]);
            buffer.writeInt(highs[i]);
        }
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onHologramVolume(this));
    }
}
