package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.item.Inventory;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Inventory upgrades: 16 inventory slots each, for robots and drones. No component. */
public class DriverInventoryUpgrade extends ItemDriver implements Inventory {

    public static final DriverInventoryUpgrade INSTANCE = new DriverInventoryUpgrade();

    private DriverInventoryUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.INVENTORY_UPGRADE.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return null;
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int inventoryCapacity(ItemStack stack) {
        return 16;
    }
}
