package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.menu.ServerMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.server.component.RackServer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** The power button of a server in a rack: turns the server of the player's open menu on or off. */
public record ServerPowerPacket(boolean on) implements NetworkService.NetPacket {

    public static ServerPowerPacket decode(FriendlyByteBuf buffer) {
        return new ServerPowerPacket(buffer.readBoolean());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(on);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || !(player.containerMenu instanceof ServerMenu menu) || !menu.stillValid(player)) {
            return;
        }
        RackServer server = menu.server();
        if (server == null) {
            return;
        }
        if (on) {
            server.machine().start();
        } else {
            server.machine().stop();
        }
    }
}
