package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.item.Container;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.ContainerItem;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for card and upgrade containers: no component, just the slot they provide. */
public class DriverContainer extends ItemDriver implements Container {

    public static final DriverContainer INSTANCE = new DriverContainer();

    private DriverContainer() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof ContainerItem;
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
    public int tier(ItemStack stack) {
        return stack.getItem() instanceof ContainerItem item ? item.tier() : 0;
    }

    @Override
    public Slot providedSlot(ItemStack stack) {
        return stack.getItem() instanceof ContainerItem item ? item.provides() : Slot.OCSlot.Upgrade;
    }

    @Override
    public int providedTier(ItemStack stack) {
        return tier(stack);
    }
}
