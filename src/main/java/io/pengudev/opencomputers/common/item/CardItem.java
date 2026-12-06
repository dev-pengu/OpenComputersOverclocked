package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.api.internal.Tiered;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.item.Item;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CardItem extends Item implements Tiered {

    private final int tier;

    public CardItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public int tier() {
        return tier;
    }
}
