package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.menu.RackMenu;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Wires a mountable's connection to a side of the rack the player has open, or unwires it (side -1). */
public record RackMappingPacket(int slot, int connection, int side) implements NetworkService.NetPacket {

    public static RackMappingPacket decode(FriendlyByteBuf buffer) {
        return new RackMappingPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(slot);
        buffer.writeVarInt(connection);
        buffer.writeVarInt(side);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || !(player.containerMenu instanceof RackMenu menu) || !menu.stillValid(player) ||
                slot < 0 || slot >= RackBlockEntity.SLOTS || connection < 0 ||
                connection >= RackBlockEntity.CONNECTIONS || side < -1 || side > 5) {
            return;
        }
        menu.rack().connect(slot, connection, side < 0 ? null : Direction.from3DDataValue(side));
    }
}
