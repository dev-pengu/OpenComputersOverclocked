package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.UpgradePiston;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for piston upgrades, for devices that face somewhere. */
public class DriverPistonUpgrade extends ItemDriver implements HostAware {

    public static final DriverPistonUpgrade INSTANCE = new DriverPistonUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? UpgradePiston.class :
            null;

    private DriverPistonUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.PISTON_UPGRADE.get());
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) && Rotatable.class.isAssignableFrom(host);
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) || !(host instanceof Rotatable) ? null : create(host);
    }

    @SuppressWarnings("unchecked")
    private static <T extends EnvironmentHost & Rotatable> UpgradePiston create(EnvironmentHost host) {
        return new UpgradePiston((T) host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
