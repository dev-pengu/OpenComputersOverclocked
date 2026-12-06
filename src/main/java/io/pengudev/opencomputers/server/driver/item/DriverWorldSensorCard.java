package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.WorldSensorCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for world sensor cards. */
public class DriverWorldSensorCard extends ItemDriver {

    public static final DriverWorldSensorCard INSTANCE = new DriverWorldSensorCard();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? WorldSensorCard.class :
            null;

    private DriverWorldSensorCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.WORLD_SENSOR_CARD.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new WorldSensorCard(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }
}
