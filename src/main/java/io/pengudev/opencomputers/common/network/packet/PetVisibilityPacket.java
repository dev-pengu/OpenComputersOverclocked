package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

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

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onPetVisibility(this));
    }
}
