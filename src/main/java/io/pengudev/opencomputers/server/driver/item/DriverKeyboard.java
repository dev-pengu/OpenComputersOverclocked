package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.Keyboard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Keyboards as items, clipped onto devices like tablets. */
public class DriverKeyboard extends ItemDriver {

    public static final DriverKeyboard INSTANCE = new DriverKeyboard();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? Keyboard.class : null;

    private DriverKeyboard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCBlocks.KEYBOARD.get().asItem());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new Keyboard(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
