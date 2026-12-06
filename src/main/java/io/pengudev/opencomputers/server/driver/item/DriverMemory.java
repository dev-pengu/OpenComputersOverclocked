package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.CallBudget;
import io.pengudev.opencomputers.api.driver.item.Memory;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.MemoryItem;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.LuaConfig;

import net.minecraft.world.item.ItemStack;

/** The driver for memory modules. */
public class DriverMemory extends ItemDriver implements Memory, CallBudget {

    public static final DriverMemory INSTANCE = new DriverMemory();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ?
            io.pengudev.opencomputers.server.component.Memory.class : null;

    private DriverMemory() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof MemoryItem;
    }

    /** The amount of memory, in kilobytes. */
    @Override
    public double amount(ItemStack stack) {
        return stack.getItem() instanceof MemoryItem memory ?
                ConfigModules.get(LuaConfig.class).ramSize(memory.level()) : 0;
    }

    @Override
    public ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return new io.pengudev.opencomputers.server.component.Memory(tier(stack));
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Memory;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.getItem() instanceof MemoryItem memory ? memory.tier() : 0;
    }

    @Override
    public double getCallBudget(ItemStack stack) {
        return ConfigModules.get(ComputerConfig.class).callBudget(Math.max(0, Math.min(2, tier(stack))));
    }
}
