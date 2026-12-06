package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientTerminals;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Shows the player the screen of the terminal server in the rack's slot, with its current state. */
public record TerminalOpenPacket(BlockPos pos, int slot, CompoundTag buffer) implements NetworkService.NetPacket {

    public static TerminalOpenPacket decode(FriendlyByteBuf buffer) {
        return new TerminalOpenPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readNbt());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(slot);
        buffer.writeNbt(this.buffer);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTerminals.open(this));
    }
}
