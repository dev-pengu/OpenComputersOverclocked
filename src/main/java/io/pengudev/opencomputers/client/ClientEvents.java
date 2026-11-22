package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Client side game event handlers, on the Forge event bus. */
public final class ClientEvents {

    private ClientEvents() {}

    /** Plays the sound of disk activity. Canceling the event (at a higher priority) mutes it. */
    @SubscribeEvent
    public static void onFileSystemAccess(FileSystemAccessEvent.Client e) {
        float volume = (float) ConfigModules.get(ClientConfig.class).soundVolume;
        if (e.getLevel() == null || volume <= 0) {
            return;
        }
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(e.getSound())
                .orElseGet(() -> SoundEvent.createVariableRangeEvent(e.getSound()));
        e.getLevel().playLocalSound(e.getX(), e.getY(), e.getZ(), sound, SoundSource.BLOCKS, volume, 1, false);
        // Flash the activity lights. TODO RAIDs, servers in racks.
        if (e.getBlockEntity() instanceof CaseBlockEntity computer) {
            computer.lastFileSystemAccess = System.currentTimeMillis();
        } else if (e.getBlockEntity() instanceof DiskDriveBlockEntity drive) {
            drive.lastAccess = System.currentTimeMillis();
        }
    }
}
