package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.DebugCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for debug cards. */
public class DriverDebugCard extends ItemDriver {

    public static final DriverDebugCard INSTANCE = new DriverDebugCard();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? DebugCard.class : null;

    private DriverDebugCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.DEBUG_CARD.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new DebugCard(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }
}
