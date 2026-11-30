package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneLinks;
import io.pengudev.opencomputers.common.redstone.WirelessRedstone;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.AdvancedRedstoneCard;
import io.pengudev.opencomputers.server.component.RedstoneCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * The driver for redstone cards. They only work in hosts that handle redstone, like computer cases.
 */
public class DriverRedstoneCard extends ItemDriver {

    public static final DriverRedstoneCard INSTANCE = new DriverRedstoneCard();

    public static final EnvironmentProvider PROVIDER = stack -> !INSTANCE.worksWith(stack) ? null :
            isAdvanced(stack) ? AdvancedRedstoneCard.class : RedstoneCard.class;

    private DriverRedstoneCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.REDSTONE_CARD_0.get()) || stack.is(OCItems.REDSTONE_CARD_1.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(host instanceof RedstoneAware redstone)) {
            return null;
        }
        return isAdvanced(stack) ? AdvancedRedstoneCard.forCard(redstone) : new RedstoneCard(redstone);
    }

    private static boolean isAdvanced(ItemStack stack) {
        return stack.is(OCItems.REDSTONE_CARD_1.get()) &&
                (BundledRedstone.isAvailable() || WirelessRedstone.isAvailable() || RedstoneLinks.isAvailable());
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.is(OCItems.REDSTONE_CARD_1.get()) ? 1 : 0;
    }
}
