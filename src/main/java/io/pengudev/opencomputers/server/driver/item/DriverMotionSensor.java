package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.MotionSensor;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The motion sensor as an upgrade, for robots, drones and adapters. */
public class DriverMotionSensor extends ItemDriver {

    public static final DriverMotionSensor INSTANCE = new DriverMotionSensor();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? MotionSensor.class : null;

    private DriverMotionSensor() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCBlocks.MOTION_SENSOR.get().asItem());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new MotionSensor(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
