package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;

/** The users of the computer block at a position changed (the original's {@code ComputerUserList}). */
public record ComputerUsersPacket(BlockPos pos, List<String> users) implements NetworkService.NetPacket {

    public static ComputerUsersPacket decode(FriendlyByteBuf buffer) {
        return new ComputerUsersPacket(buffer.readBlockPos(),
                buffer.readList(FriendlyByteBuf::readUtf));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeCollection(users, FriendlyByteBuf::writeUtf);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onComputerUsers(this));
    }
}
