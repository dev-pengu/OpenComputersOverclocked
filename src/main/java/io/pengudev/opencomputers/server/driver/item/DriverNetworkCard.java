package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.NetworkCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for (wired) network cards. */
public class DriverNetworkCard extends ItemDriver {

    public static final DriverNetworkCard INSTANCE = new DriverNetworkCard();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? NetworkCard.class :
            null;

    private DriverNetworkCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.NETWORK_CARD.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new NetworkCard(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }
}
