package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.client.gui.ScreenGui;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.common.item.data.TerminalData;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.TerminalClosePacket;
import io.pengudev.opencomputers.common.network.packet.TerminalOpenPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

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
            return TerminalData.isBound(player.getMainHandItem()) || TerminalData.isBound(player.getOffhandItem());
        }

        @Override
        public void onClosed() {
            NetworkService.sendToServer(new TerminalClosePacket(pos, slot));
        }
    }

    /** The screen of the tablet in the player's hand. */
    private record TabletTarget(ScreenTextBuffer buffer, boolean hasKeyboard) implements ScreenGui.Target {

        @Override
        public BlockPos pos() {
            return BlockPos.ZERO;
        }

        @Override
        public int slot() {
            return TabletItem.SCREEN_SLOT;
        }

        @Override
        public boolean hasMouse() {
            return true;
        }

        @Override
        public boolean isValid(Player player) {
            return player.getMainHandItem().getItem() instanceof TabletItem ||
                    player.getOffhandItem().getItem() instanceof TabletItem;
        }

        @Override
        public void onClosed() {
            NetworkService.sendToServer(new TerminalClosePacket(BlockPos.ZERO, TabletItem.SCREEN_SLOT));
        }
    }

    private static boolean heldTabletHasKeyboard(Player player) {
        for (ItemStack stack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
            if (stack.getItem() instanceof TabletItem) {
                return new TabletData(stack).items.stream()
                        .anyMatch(item -> item.is(OCBlocks.KEYBOARD.get().asItem()));
            }
        }
        return false;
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
        if (packet.slot() == TabletItem.SCREEN_SLOT) {
            boolean keyboard = minecraft.player != null && heldTabletHasKeyboard(minecraft.player);
            minecraft.setScreen(new ScreenGui(new TabletTarget(buffer, keyboard)));
            return;
        }
        minecraft.setScreen(new ScreenGui(new Terminal(packet.pos(), packet.slot(), buffer)));
    }

    /** The terminal or tablet screen being looked at. */
    private static ScreenGui.Target current() {
        return Minecraft.getInstance().screen instanceof ScreenGui gui &&
                (gui.target() instanceof Terminal || gui.target() instanceof TabletTarget) ? gui.target() : null;
    }

    public static void onTextBuffer(TextBufferPacket packet) {
        ScreenGui.Target terminal = current();
        if (terminal != null && terminal.pos().equals(packet.pos()) && terminal.slot() == packet.slot()) {
            terminal.buffer().applyOperations(packet.operations());
        }
    }

    public static void close(TerminalClosePacket packet) {
        ScreenGui.Target terminal = current();
        if (terminal != null && terminal.pos().equals(packet.pos()) && terminal.slot() == packet.slot()) {
            Minecraft.getInstance().setScreen(null);
        }
    }
}
