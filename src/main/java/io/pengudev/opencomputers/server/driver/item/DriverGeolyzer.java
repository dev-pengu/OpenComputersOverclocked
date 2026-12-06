package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.Geolyzer;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The geolyzer as an upgrade, for robots, drones, tablets and adapters. */
public class DriverGeolyzer extends ItemDriver {

    public static final DriverGeolyzer INSTANCE = new DriverGeolyzer();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? Geolyzer.class : null;

    private DriverGeolyzer() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCBlocks.GEOLYZER.get().asItem());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new Geolyzer(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
