package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** An address the analyzer showed: copied to the clipboard if the player holds control. */
public record AnalyzePacket(String address) implements NetworkService.NetPacket {

    public static AnalyzePacket decode(FriendlyByteBuf buffer) {
        return new AnalyzePacket(buffer.readUtf());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(address);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onAnalyze(this));
    }
}
