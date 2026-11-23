package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Changes to a text buffer, recorded on the server during a tick: of a screen, or of a terminal server (slot). */
public record TextBufferPacket(BlockPos pos, int slot, byte[] operations) implements NetworkService.NetPacket {

    /** For the screen at the position. */
    public TextBufferPacket(BlockPos pos, byte[] operations) {
        this(pos, -1, operations);
    }

    public static TextBufferPacket decode(FriendlyByteBuf buffer) {
        return new TextBufferPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readByteArray());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(slot);
        buffer.writeByteArray(operations);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onTextBuffer(this));
    }
}
