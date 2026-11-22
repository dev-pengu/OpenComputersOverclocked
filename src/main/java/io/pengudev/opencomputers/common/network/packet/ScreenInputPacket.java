package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Input of a player looking at a screen: keys, the clipboard and the mouse. */
public record ScreenInputPacket(BlockPos pos, Type type, int character, int code, double x, double y, int button,
                                String text)
        implements NetworkService.NetPacket {

    /** The maximum distance from which players may use a screen, squared. Generous, to allow for lag. */
    private static final double MAX_DISTANCE_SQUARED = 16 * 16;

    private static final int MAX_CLIPBOARD_LENGTH = 32 * 1024;

    public enum Type {
        KEY_DOWN,
        KEY_UP,
        CLIPBOARD,
        MOUSE_DOWN,
        MOUSE_DRAG,
        MOUSE_UP,
        MOUSE_SCROLL
    }

    public static ScreenInputPacket key(BlockPos pos, boolean down, char character, int code) {
        return new ScreenInputPacket(pos, down ? Type.KEY_DOWN : Type.KEY_UP, character, code, 0, 0, 0, "");
    }

    public static ScreenInputPacket clipboard(BlockPos pos, String text) {
        return new ScreenInputPacket(pos, Type.CLIPBOARD, 0, 0, 0, 0, 0, text);
    }

    public static ScreenInputPacket mouse(BlockPos pos, Type type, double x, double y, int button) {
        return new ScreenInputPacket(pos, type, 0, 0, x, y, button, "");
    }

    public static ScreenInputPacket decode(FriendlyByteBuf buffer) {
        return new ScreenInputPacket(buffer.readBlockPos(), buffer.readEnum(Type.class), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(), buffer.readVarInt(),
                buffer.readUtf(MAX_CLIPBOARD_LENGTH));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeEnum(type);
        buffer.writeVarInt(character);
        buffer.writeVarInt(code);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeVarInt(button);
        buffer.writeUtf(text.length() > MAX_CLIPBOARD_LENGTH ? text.substring(0, MAX_CLIPBOARD_LENGTH) : text,
                MAX_CLIPBOARD_LENGTH);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || !player.level().isLoaded(pos) ||
                player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > MAX_DISTANCE_SQUARED ||
                !(player.level().getBlockEntity(pos) instanceof ScreenBlockEntity screen)) {
            return;
        }
        ScreenTextBuffer buffer = screen.buffer();
        switch (type) {
            case KEY_DOWN -> buffer.keyDown((char) character, code, player);
            case KEY_UP -> buffer.keyUp((char) character, code, player);
            case CLIPBOARD -> buffer.clipboard(text, player);
            case MOUSE_DOWN -> buffer.mouseDown(x, y, button, player);
            case MOUSE_DRAG -> buffer.mouseDrag(x, y, button, player);
            case MOUSE_UP -> buffer.mouseUp(x, y, button, player);
            case MOUSE_SCROLL -> buffer.mouseScroll(x, y, button, player);
        }
    }
}
