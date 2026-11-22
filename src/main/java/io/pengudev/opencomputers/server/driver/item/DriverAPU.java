package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.APUItem;
import io.pengudev.opencomputers.server.component.APU;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for APUs: CPUs that also provide graphics, as a {@code gpu} component. */
public class DriverAPU extends DriverCPU {

    public static final DriverAPU INSTANCE = new DriverAPU();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? APU.class : null;

    protected DriverAPU() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof APUItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(stack.getItem() instanceof APUItem apu)) {
            return null;
        }
        return new APU(apu.cpuTier(), apu.gpuTier());
    }
}
