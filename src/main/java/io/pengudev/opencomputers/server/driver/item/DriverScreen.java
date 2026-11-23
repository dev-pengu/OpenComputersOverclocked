package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Tier 1 screens as items, in devices without a screen block, like tablets: a text buffer of their own. */
public class DriverScreen extends ItemDriver {

    public static final DriverScreen INSTANCE = new DriverScreen();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? ScreenTextBuffer.class :
            null;

    private DriverScreen() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCBlocks.SCREEN_0.get().asItem());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new ScreenTextBuffer(host, 0);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
