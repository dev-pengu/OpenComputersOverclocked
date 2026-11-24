package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.BatteryUpgradeItem;
import io.pengudev.opencomputers.server.component.UpgradeBattery;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for battery upgrades. */
public class DriverBatteryUpgrade extends ItemDriver {

    public static final DriverBatteryUpgrade INSTANCE = new DriverBatteryUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? UpgradeBattery.class :
            null;

    private DriverBatteryUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof BatteryUpgradeItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new UpgradeBattery(tier(stack));
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.getItem() instanceof BatteryUpgradeItem item ? item.tier() : 0;
    }
}
