package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;

/** How much energy a player's nanomachines have. */
public record NanomachinesPowerPacket(int entityId, double energy) implements NetworkService.NetPacket {

    public static NanomachinesPowerPacket decode(FriendlyByteBuf buffer) {
        return new NanomachinesPowerPacket(buffer.readVarInt(), buffer.readDouble());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeDouble(energy);
    }
}
