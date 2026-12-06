package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.item.Processor;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.ComponentBusItem;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Component buses add the components they support to a server's, like processors without an architecture. */
public class DriverComponentBus extends ItemDriver implements Processor {

    public static final DriverComponentBus INSTANCE = new DriverComponentBus();

    private DriverComponentBus() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof ComponentBusItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return null;
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.ComponentBus;
    }

    private static int busTier(ItemStack stack) {
        return stack.getItem() instanceof ComponentBusItem bus ? bus.tier() : 0;
    }

    @Override
    public int tier(ItemStack stack) {
        return Math.min(2, busTier(stack));
    }

    @Override
    public int supportedComponents(ItemStack stack) {
        return ConfigModules.get(ComputerConfig.class).cpuComponentCount(busTier(stack));
    }

    @Override
    public @Nullable Class<? extends Architecture> architecture(ItemStack stack) {
        return null;
    }
}
