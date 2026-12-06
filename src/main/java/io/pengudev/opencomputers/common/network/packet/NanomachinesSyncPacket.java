package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import org.jetbrains.annotations.Nullable;

/** A player's nanomachines, all of them, or null if they have none. */
public record NanomachinesSyncPacket(int entityId, @Nullable CompoundTag state) implements NetworkService.NetPacket {

    public static NanomachinesSyncPacket decode(FriendlyByteBuf buffer) {
        return new NanomachinesSyncPacket(buffer.readVarInt(), buffer.readNbt());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeNbt(state);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onNanomachinesSync(this));
    }
}
