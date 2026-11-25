package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.item.Container;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.registry.OCBlocks;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * Disk drives as containers, like the original: assembled into a device's container slot, e.g. a robot's, they
 * provide a floppy slot. The floppy in it is a component of the device.
 */
public class DriverFloppyContainer extends ItemDriver implements Container {

    public static final DriverFloppyContainer INSTANCE = new DriverFloppyContainer();

    private DriverFloppyContainer() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCBlocks.DISK_DRIVE.get().asItem());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return null;
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Container;
    }

    @Override
    public Slot providedSlot(ItemStack stack) {
        return Slot.OCSlot.Floppy;
    }

    @Override
    public int providedTier(ItemStack stack) {
        return InventorySlots.ANY_TIER;
    }
}
