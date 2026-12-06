package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.NavigationUpgradeItem;
import io.pengudev.opencomputers.server.component.UpgradeNavigation;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for navigation upgrades, a tier 2 upgrade for devices that face somewhere. */
public class DriverNavigationUpgrade extends ItemDriver implements HostAware {

    public static final DriverNavigationUpgrade INSTANCE = new DriverNavigationUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ?
            UpgradeNavigation.class : null;

    private DriverNavigationUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof NavigationUpgradeItem;
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) && Rotatable.class.isAssignableFrom(host);
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(host instanceof Rotatable)) {
            return null;
        }
        return create(host);
    }

    @SuppressWarnings("unchecked")
    private static <T extends EnvironmentHost & Rotatable> UpgradeNavigation create(EnvironmentHost host) {
        return new UpgradeNavigation((T) host);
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
