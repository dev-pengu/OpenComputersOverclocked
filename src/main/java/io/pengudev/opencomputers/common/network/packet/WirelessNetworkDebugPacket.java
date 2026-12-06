package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;

/**
 * The wireless endpoints near a player who turned on {@code /oc_renderWirelessNetwork}: those that are block entities
 * (wireless cards in cases, access points, ...) and the others (drones, tablets, ...). Empty to stop rendering.
 */
public record WirelessNetworkDebugPacket(List<BlockPos> blocks, List<BlockPos> others)
        implements NetworkService.NetPacket {

    public static final WirelessNetworkDebugPacket CLEAR = new WirelessNetworkDebugPacket(List.of(), List.of());

    public static WirelessNetworkDebugPacket decode(FriendlyByteBuf buffer) {
        return new WirelessNetworkDebugPacket(buffer.readList(FriendlyByteBuf::readBlockPos),
                buffer.readList(FriendlyByteBuf::readBlockPos));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeCollection(blocks, FriendlyByteBuf::writeBlockPos);
        buffer.writeCollection(others, FriendlyByteBuf::writeBlockPos);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onWirelessNetworkDebug(this));
    }
}
