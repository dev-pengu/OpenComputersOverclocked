package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.server.PetVisibility;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** A client telling the server whether it wants its own pet shown to others (the {@code hideOwnPet} option). */
public record OwnPetVisibilityPacket(boolean visible) implements NetworkService.NetPacket {

    public static OwnPetVisibilityPacket decode(FriendlyByteBuf buffer) {
        return new OwnPetVisibilityPacket(buffer.readBoolean());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(visible);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) {
            PetVisibility.set(player, visible);
        }
    }
}
