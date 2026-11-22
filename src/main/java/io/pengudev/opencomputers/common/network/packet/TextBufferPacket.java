package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Changes to a screen's text buffer, recorded on the server during a tick. */
public record TextBufferPacket(BlockPos pos, byte[] operations) implements NetworkService.NetPacket {

    public static TextBufferPacket decode(FriendlyByteBuf buffer) {
        return new TextBufferPacket(buffer.readBlockPos(), buffer.readByteArray());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeByteArray(operations);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onTextBuffer(this));
    }
}
