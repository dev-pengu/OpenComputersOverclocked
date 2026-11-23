package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientTerminals;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.server.component.TerminalServer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/**
 * A terminal's screen was closed: by the player, telling the server to stop sending it, or by the server, when the
 * player went out of range or lost their terminal.
 */
public record TerminalClosePacket(BlockPos pos, int slot) implements NetworkService.NetPacket {

    public static TerminalClosePacket decode(FriendlyByteBuf buffer) {
        return new TerminalClosePacket(buffer.readBlockPos(), buffer.readVarInt());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(slot);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTerminals.close(this));
            return;
        }
        if (slot == io.pengudev.opencomputers.common.item.TabletItem.SCREEN_SLOT) {
            io.pengudev.opencomputers.server.tablet.Tablets.close(player);
            return;
        }
        if (player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof RackBlockEntity rack &&
                rack.getMountable(slot) instanceof TerminalServer term) {
            term.close(player);
        }
    }
}
