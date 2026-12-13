package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import org.jetbrains.annotations.Nullable;

/** A player's nanomachines, all of them, or null if they have none. */
public record NanomachinesSyncPacket(int entityId, @Nullable CompoundTag state) implements NetworkService.NetPacket {

    public static NanomachinesSyncPacket decode(FriendlyByteBuf buffer) {
        return new NanomachinesSyncPacket(buffer.readVarInt(), buffer.readNbt());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeNbt(state);
    }
}
