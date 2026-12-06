package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.EEPROMItem;
import io.pengudev.opencomputers.server.component.EEPROM;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for EEPROMs. */
public class DriverEEPROM extends ItemDriver {

    public static final DriverEEPROM INSTANCE = new DriverEEPROM();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? EEPROM.class : null;

    private DriverEEPROM() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof EEPROMItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new EEPROM();
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.EEPROM;
    }
}
