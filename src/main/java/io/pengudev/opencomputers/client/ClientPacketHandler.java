package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.network.packet.FileSystemActivityPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client side packet logic, kept out of the packet classes so that they can be loaded on a
 * dedicated server.
 */
public class ClientPacketHandler {

    public static void onAnalyze(
                                 io.pengudev.opencomputers.common.network.packet.AnalyzePacket packet) {
        if (net.minecraft.client.gui.screens.Screen.hasControlDown()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(packet.address());
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player
                        .sendSystemMessage(
                                net.minecraft.network.chat.Component.translatable(
                                        io.pengudev.opencomputers.common.item.AnalyzerItem.ADDRESS_COPIED));
            }
        }
    }

    public static void onBlockActivity(
                                       io.pengudev.opencomputers.common.network.packet.BlockActivityPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level != null && level.getBlockEntity(packet
                .pos()) instanceof io.pengudev.opencomputers.common.blockentity.ActivityLight light) {
            light.onActivity();
        }
    }

    public static void onClipboard(
                                   io.pengudev.opencomputers.common.network.packet.ClipboardPacket packet) {
        Minecraft.getInstance().keyboardHandler.setClipboard(packet.text());
    }

    /** Posts the client side access event, which plays the sound (see {@link ClientEvents}). */
    public static void onFileSystemActivity(FileSystemActivityPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) {
            return;
        }
        BlockEntity blockEntity = packet.blockEntity() == null ? null : level.getBlockEntity(packet.blockEntity());
        MinecraftForge.EVENT_BUS.post(
                blockEntity != null ? new FileSystemAccessEvent.Client(packet.sound(), blockEntity, packet.data()) :
                        new FileSystemAccessEvent.Client(
                                packet.sound(), level, packet.x(), packet.y(), packet.z(), packet.data()));
    }

    /** Posts the client side network activity event. */
    public static void onNetworkActivity(
                                         io.pengudev.opencomputers.common.network.packet.NetworkActivityPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) {
            return;
        }
        BlockEntity blockEntity = packet.blockEntity() == null ? null : level.getBlockEntity(packet.blockEntity());
        MinecraftForge.EVENT_BUS.post(blockEntity != null ?
                new io.pengudev.opencomputers.api.event.NetworkActivityEvent.Client(blockEntity, packet.data()) :
                new io.pengudev.opencomputers.api.event.NetworkActivityEvent.Client(level, packet.x(), packet.y(),
                        packet.z(), packet.data()));
    }

    /** Applies changes to a screen's text buffer. */
    public static void onTextBuffer(TextBufferPacket packet) {
        if (packet.slot() >= 0 || packet.slot() == io.pengudev.opencomputers.common.item.TabletItem.SCREEN_SLOT) {
            ClientTerminals.onTextBuffer(packet);
            return;
        }
        Level level = Minecraft.getInstance().level;
        if (level != null && level.getBlockEntity(packet.pos()) instanceof ScreenBlockEntity screen) {
            screen.buffer().applyOperations(packet.operations());
        }
    }
}
