package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Adapter;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.UpgradeInventoryController;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for inventory controller upgrades, a tier 2 upgrade: for now in adapters, later robots and drones. */
public class DriverInventoryControllerUpgrade extends ItemDriver implements HostAware {

    public static final DriverInventoryControllerUpgrade INSTANCE = new DriverInventoryControllerUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ?
            UpgradeInventoryController.class : null;

    private DriverInventoryControllerUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.INVENTORY_CONTROLLER_UPGRADE.get());
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) && Adapter.class.isAssignableFrom(host);
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) || !(host instanceof Adapter) ? null : new UpgradeInventoryController(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int tier(ItemStack stack) {
        return 1;
    }
}
