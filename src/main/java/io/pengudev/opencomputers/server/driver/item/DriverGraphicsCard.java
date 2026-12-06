package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.GraphicsCardItem;
import io.pengudev.opencomputers.server.component.gpu.GraphicsCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for graphics cards. */
public class DriverGraphicsCard extends ItemDriver {

    public static final DriverGraphicsCard INSTANCE = new DriverGraphicsCard();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? GraphicsCard.class :
            null;

    private DriverGraphicsCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof GraphicsCardItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new GraphicsCard(tier(stack));
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.getItem() instanceof GraphicsCardItem gpu ? gpu.tier() : 0;
    }
}
