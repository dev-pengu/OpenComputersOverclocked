package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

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

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onNanomachinesPower(this));
    }
}
