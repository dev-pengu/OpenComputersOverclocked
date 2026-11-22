package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.InternetCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for internet cards. They need a tier 2 card slot. */
public class DriverInternetCard extends ItemDriver {

    public static final DriverInternetCard INSTANCE = new DriverInternetCard();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? InternetCard.class :
            null;

    private DriverInternetCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.INTERNET_CARD.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new InternetCard();
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }

    @Override
    public int tier(ItemStack stack) {
        return 1;
    }
}
