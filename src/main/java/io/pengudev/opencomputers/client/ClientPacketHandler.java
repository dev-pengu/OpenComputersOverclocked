package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.common.network.packet.FileSystemActivityPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client side packet logic, kept out of the packet classes so that they can be loaded on a dedicated server.
 */
public class ClientPacketHandler {

    /** Posts the client side access event, which plays the sound (see {@link ClientEvents}). */
    public static void onFileSystemActivity(FileSystemActivityPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) {
            return;
        }
        BlockEntity blockEntity = packet.blockEntity() == null ? null : level.getBlockEntity(packet.blockEntity());
        MinecraftForge.EVENT_BUS.post(blockEntity != null ?
                new FileSystemAccessEvent.Client(packet.sound(), blockEntity, packet.data()) :
                new FileSystemAccessEvent.Client(packet.sound(), level, packet.x(), packet.y(), packet.z(),
                        packet.data()));
    }
}
