package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.client.gui.ScreenGui;
import io.pengudev.opencomputers.common.item.TerminalItem;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.TerminalClosePacket;
import io.pengudev.opencomputers.common.network.packet.TerminalOpenPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** The screen of the terminal server the player is looking at through their remote terminal, if any. */
public final class ClientTerminals {

    private ClientTerminals() {}

    private record Terminal(BlockPos pos, int slot, ScreenTextBuffer buffer) implements ScreenGui.Target {

        @Override
        public boolean hasMouse() {
            return true;
        }

        @Override
        public boolean hasKeyboard() {
            return true;
        }

        @Override
        public boolean isValid(Player player) {
            return TerminalItem.isBound(player.getMainHandItem()) || TerminalItem.isBound(player.getOffhandItem());
        }

        @Override
        public void onClosed() {
            NetworkService.sendToServer(new TerminalClosePacket(pos, slot));
        }
    }

    private record Host(Level level, BlockPos pos) implements EnvironmentHost {

        @Override
        public double xPosition() {
            return pos.getX() + 0.5;
        }

        @Override
        public double yPosition() {
            return pos.getY() + 0.5;
        }

        @Override
        public double zPosition() {
            return pos.getZ() + 0.5;
        }

        @Override
        public void markDirty() {}
    }

    public static void open(TerminalOpenPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        ScreenTextBuffer buffer = new ScreenTextBuffer(new Host(minecraft.level, packet.pos()), 2);
        buffer.loadClientState(packet.buffer());
        minecraft.setScreen(new ScreenGui(new Terminal(packet.pos(), packet.slot(), buffer)));
    }

    private static Terminal current() {
        return Minecraft.getInstance().screen instanceof ScreenGui gui && gui.target() instanceof Terminal terminal ?
                terminal : null;
    }

    public static void onTextBuffer(TextBufferPacket packet) {
        Terminal terminal = current();
        if (terminal != null && terminal.pos().equals(packet.pos()) && terminal.slot() == packet.slot()) {
            terminal.buffer().applyOperations(packet.operations());
        }
    }

    public static void close(TerminalClosePacket packet) {
        Terminal terminal = current();
        if (terminal != null && terminal.pos().equals(packet.pos()) && terminal.slot() == packet.slot()) {
            Minecraft.getInstance().setScreen(null);
        }
    }
}
