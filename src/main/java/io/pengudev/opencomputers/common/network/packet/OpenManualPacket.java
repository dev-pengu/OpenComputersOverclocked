package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;

/** Opens the Data Pad's manual on the client, at a location, or where it was left. */
public record OpenManualPacket(Optional<ManualLocation> location) implements NetworkService.NetPacket {

    public static OpenManualPacket decode(FriendlyByteBuf buffer) {
        return new OpenManualPacket(buffer.readOptional(b -> new ManualLocation(b.readUtf(), b.readVarInt())));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeOptional(location, (b, l) -> {
            b.writeUtf(l.entry());
            b.writeVarInt(l.page());
        });
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onOpenManual(this));
    }
}
