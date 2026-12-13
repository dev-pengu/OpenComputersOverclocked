package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.blockentity.WaypointBlockEntity;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.util.Reach;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Sets the label of a waypoint a player is next to. */
public record WaypointLabelPacket(BlockPos pos, String label) implements NetworkService.NetPacket {

    public static WaypointLabelPacket decode(FriendlyByteBuf buffer) {
        return new WaypointLabelPacket(buffer.readBlockPos(), buffer.readUtf(WaypointBlockEntity.MAX_LABEL_LENGTH));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeUtf(label, WaypointBlockEntity.MAX_LABEL_LENGTH);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && player.level().isLoaded(pos) &&
                Reach.canReach(player, pos) &&
                player.level().getBlockEntity(pos) instanceof WaypointBlockEntity waypoint) {
            waypoint.setLabel(label);
        }
    }
}
