package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;

import java.util.BitSet;

/** Which of a player's nanomachine inputs are on. */
public record NanomachinesInputsPacket(int entityId, boolean[] inputs) implements NetworkService.NetPacket {

    public static NanomachinesInputsPacket decode(FriendlyByteBuf buffer) {
        int entityId = buffer.readVarInt();
        int count = buffer.readVarInt();
        BitSet bits = BitSet.valueOf(buffer.readByteArray());
        boolean[] inputs = new boolean[count];
        for (int i = 0; i < count; i++) {
            inputs[i] = bits.get(i);
        }
        return new NanomachinesInputsPacket(entityId, inputs);
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeVarInt(inputs.length);
        BitSet bits = new BitSet(inputs.length);
        for (int i = 0; i < inputs.length; i++) {
            bits.set(i, inputs[i]);
        }
        buffer.writeByteArray(bits.toByteArray());
    }
}
