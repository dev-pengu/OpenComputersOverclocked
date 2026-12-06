package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.menu.RackMenu;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Turns relay mode of the rack the player has open on or off. */
public record RackRelayPacket(boolean enabled) implements NetworkService.NetPacket {

    public static RackRelayPacket decode(FriendlyByteBuf buffer) {
        return new RackRelayPacket(buffer.readBoolean());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(enabled);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && player.containerMenu instanceof RackMenu menu && menu.stillValid(player)) {
            menu.rack().setRelayEnabled(enabled);
        }
    }
}
