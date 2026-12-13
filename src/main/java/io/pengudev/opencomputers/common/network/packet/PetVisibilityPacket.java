package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;

import java.util.Map;
import java.util.UUID;

/** Tells clients whose pets are hidden ({@code false}) or shown again ({@code true}), by player UUID. */
public record PetVisibilityPacket(Map<UUID, Boolean> visibility) implements NetworkService.NetPacket {

    public static PetVisibilityPacket decode(FriendlyByteBuf buffer) {
        return new PetVisibilityPacket(buffer.readMap(FriendlyByteBuf::readUUID, FriendlyByteBuf::readBoolean));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeMap(visibility, FriendlyByteBuf::writeUUID, FriendlyByteBuf::writeBoolean);
    }
}
