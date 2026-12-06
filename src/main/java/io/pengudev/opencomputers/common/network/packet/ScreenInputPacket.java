package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.menu.RobotMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.robot.RobotScreens;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;
import io.pengudev.opencomputers.server.component.TerminalServer;
import io.pengudev.opencomputers.server.tablet.TabletWrapper;
import io.pengudev.opencomputers.server.tablet.Tablets;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Input of a player looking at a screen: keys, the clipboard and the mouse. */
public record ScreenInputPacket(BlockPos pos, int slot, Type type, int character, int code, double x, double y,
                                int button, String text)
        implements NetworkService.NetPacket {

    /**
     * The maximum distance from which players may use a screen, squared. Generous, to allow for lag.
     */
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

    /** Input for the screen at the position, or for the terminal server in the rack's slot if it's not -1. */
    public static ScreenInputPacket key(BlockPos pos, int slot, boolean down, char character, int code) {
        return new ScreenInputPacket(pos, slot, down ? Type.KEY_DOWN : Type.KEY_UP, character, code, 0, 0, 0, "");
    }

    public static ScreenInputPacket clipboard(BlockPos pos, int slot, String text) {
        return new ScreenInputPacket(pos, slot, Type.CLIPBOARD, 0, 0, 0, 0, 0, text);
    }

    public static ScreenInputPacket mouse(BlockPos pos, int slot, Type type, double x, double y, int button) {
        return new ScreenInputPacket(pos, slot, type, 0, 0, x, y, button, "");
    }

    public static ScreenInputPacket mouse(BlockPos pos, Type type, double x, double y, int button) {
        return mouse(pos, -1, type, x, y, button);
    }

    public static ScreenInputPacket decode(FriendlyByteBuf buffer) {
        return new ScreenInputPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readEnum(Type.class),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(),
                buffer.readVarInt(), buffer.readUtf(MAX_CLIPBOARD_LENGTH));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(slot);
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
        if (player != null && slot == RobotScreens.SCREEN_SLOT) {
            if (player.containerMenu instanceof RobotMenu menu &&
                    menu.stillValid(player) && menu.robot() != null && menu.robot().screen() != null) {
                apply(menu.robot().screen(), player);
            }
            return;
        }
        if (player != null && slot == TabletItem.SCREEN_SLOT) {
            TabletWrapper tablet = Tablets.viewed(player);
            if (tablet != null && tablet.buffer() != null) {
                apply(tablet.buffer(), player);
            }
            return;
        }
        if (player != null && slot >= 0) {
            if (player.level().isLoaded(pos) &&
                    player.level().getBlockEntity(
                            pos) instanceof RackBlockEntity rack &&
                    rack.getMountable(slot) instanceof TerminalServer term && term.isViewer(player)) {
                apply(term.buffer(), player);
            }
            return;
        }
        if (player == null || !player.level().isLoaded(pos) ||
                player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > MAX_DISTANCE_SQUARED ||
                !(player.level().getBlockEntity(pos) instanceof ScreenBlockEntity screen)) {
            return;
        }
        apply(screen.buffer(), player);
    }

    private void apply(ScreenTextBuffer buffer, ServerPlayer player) {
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
