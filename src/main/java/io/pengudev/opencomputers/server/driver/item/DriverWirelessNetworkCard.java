package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.WirelessNetworkCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for wireless network cards. */
public class DriverWirelessNetworkCard extends ItemDriver {

    public static final DriverWirelessNetworkCard INSTANCE = new DriverWirelessNetworkCard();

    public static final EnvironmentProvider PROVIDER = stack -> !INSTANCE.worksWith(stack) ? null :
            INSTANCE.tier(stack) == 0 ? WirelessNetworkCard.Tier1.class : WirelessNetworkCard.Tier2.class;

    private DriverWirelessNetworkCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.WIRELESS_NETWORK_CARD_0.get()) || stack.is(OCItems.WIRELESS_NETWORK_CARD_1.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host)) {
            return null;
        }
        return tier(stack) == 0 ? new WirelessNetworkCard.Tier1(host) : new WirelessNetworkCard.Tier2(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.is(OCItems.WIRELESS_NETWORK_CARD_1.get()) ? 1 : 0;
    }
}
