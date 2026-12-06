package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.Constants;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

import com.tterrag.registrate.util.entry.RegistryEntry;

public class OCSounds {

    public static final RegistryEntry<SoundEvent> COMPUTER_RUNNING = sound("computer_running");
    public static final RegistryEntry<SoundEvent> FLOPPY_ACCESS = sound("floppy_access");
    public static final RegistryEntry<SoundEvent> FLOPPY_EJECT = sound("floppy_eject");
    public static final RegistryEntry<SoundEvent> FLOPPY_INSERT = sound("floppy_insert");
    public static final RegistryEntry<SoundEvent> HDD_ACCESS = sound("hdd_access");

    private static RegistryEntry<SoundEvent> sound(String name) {
        return OCRegistration.REGISTRATE.simple(name, Registries.SOUND_EVENT,
                () -> SoundEvent.createVariableRangeEvent(Constants.resource(name)));
    }

    public static void init() {}
}
