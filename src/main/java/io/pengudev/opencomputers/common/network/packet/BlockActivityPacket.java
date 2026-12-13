package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record BlockActivityPacket(BlockPos pos) implements NetworkService.NetPacket {

    public static BlockActivityPacket decode(FriendlyByteBuf buffer) {
        return new BlockActivityPacket(buffer.readBlockPos());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
    }
}
