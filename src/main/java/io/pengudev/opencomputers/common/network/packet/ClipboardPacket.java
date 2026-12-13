package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;

/** Puts text on the player's clipboard, from a debug card. */
public record ClipboardPacket(String text) implements NetworkService.NetPacket {

    public static ClipboardPacket decode(FriendlyByteBuf buffer) {
        return new ClipboardPacket(buffer.readUtf());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(text);
    }
}
