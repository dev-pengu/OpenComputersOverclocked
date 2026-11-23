package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.DiskDriveMountable;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for disk drive mountables, which are only for racks. */
public class DriverDiskDriveMountable extends ItemDriver {

    public static final DriverDiskDriveMountable INSTANCE = new DriverDiskDriveMountable();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? DiskDriveMountable.class :
            null;

    private DriverDiskDriveMountable() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.DISK_DRIVE_MOUNTABLE.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(host instanceof RackBlockEntity rack)) {
            return null;
        }
        int slot = rack.slotOf(stack);
        return slot < 0 ? null : new DiskDriveMountable(rack, slot, stack);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.RackMountable;
    }
}
