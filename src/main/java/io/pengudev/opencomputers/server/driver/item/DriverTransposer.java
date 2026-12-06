package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.Transposer;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The transposer as an upgrade, only for the computer it is in. */
public class DriverTransposer extends ItemDriver {

    public static final DriverTransposer INSTANCE = new DriverTransposer();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? Transposer.class : null;

    private DriverTransposer() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCBlocks.TRANSPOSER.get().asItem());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new Transposer(host, true, () -> {});
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
