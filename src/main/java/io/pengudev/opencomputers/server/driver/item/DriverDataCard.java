package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.CardItem;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.DataCard;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for data cards. */
public class DriverDataCard extends ItemDriver {

    public static final DriverDataCard INSTANCE = new DriverDataCard();

    public static final EnvironmentProvider PROVIDER = stack -> !INSTANCE.worksWith(stack) ? null :
            switch (INSTANCE.tier(stack)) {
                case 0 -> DataCard.Tier1.class;
                case 1 -> DataCard.Tier2.class;
                default -> DataCard.Tier3.class;
            };

    private DriverDataCard() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.DATA_CARD_0.get()) || stack.is(OCItems.DATA_CARD_1.get()) ||
                stack.is(OCItems.DATA_CARD_2.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host)) {
            return null;
        }
        return switch (tier(stack)) {
            case 0 -> new DataCard.Tier1();
            case 1 -> new DataCard.Tier2();
            default -> new DataCard.Tier3();
        };
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Card;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.getItem() instanceof CardItem card ? card.tier() : 0;
    }
}
