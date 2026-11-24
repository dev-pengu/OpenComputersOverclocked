package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Adapter;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.MfuItem;
import io.pengudev.opencomputers.server.component.UpgradeMF;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for MFUs, a tier 3 upgrade for adapters. Unbound ones do nothing. */
public class DriverMfuUpgrade extends ItemDriver implements HostAware {

    public static final DriverMfuUpgrade INSTANCE = new DriverMfuUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? UpgradeMF.class : null;

    private DriverMfuUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof MfuItem;
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) && Adapter.class.isAssignableFrom(host);
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        MfuItem.Binding binding = MfuItem.binding(stack);
        return isClient(host) || binding == null ? null : new UpgradeMF(host, binding);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int tier(ItemStack stack) {
        return 2;
    }
}
