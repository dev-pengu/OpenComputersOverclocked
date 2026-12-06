package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService.NetPacket;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import org.jetbrains.annotations.Nullable;

/**
 * Network card activity, sent to players near the card: clients post a
 * {@link io.pengudev.opencomputers.api.event.NetworkActivityEvent.Client}, e.g. for activity lights. The position is
 * a block entity's, or a free one (e.g. for drones and tablets).
 */
public record NetworkActivityPacket(CompoundTag data, ResourceLocation dimension, @Nullable BlockPos blockEntity,
                                    double x, double y, double z)
        implements NetPacket {

    public static NetworkActivityPacket decode(FriendlyByteBuf buffer) {
        CompoundTag data = buffer.readNbt();
        ResourceLocation dimension = buffer.readResourceLocation();
        BlockPos blockEntity = buffer.readBoolean() ? buffer.readBlockPos() : null;
        return new NetworkActivityPacket(data == null ? new CompoundTag() : data, dimension, blockEntity,
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeNbt(data);
        buffer.writeResourceLocation(dimension);
        buffer.writeBoolean(blockEntity != null);
        if (blockEntity != null) {
            buffer.writeBlockPos(blockEntity);
        }
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onNetworkActivity(this));
    }
}
