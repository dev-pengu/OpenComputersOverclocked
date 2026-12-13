package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** How a hologram is shown: its palette, scale, translation, rotation and whether it has power. */
public record HologramStatePacket(BlockPos pos, CompoundTag state) implements NetworkService.NetPacket {

    public static HologramStatePacket decode(FriendlyByteBuf buffer) {
        return new HologramStatePacket(buffer.readBlockPos(), buffer.readNbt());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeNbt(state);
    }
}
