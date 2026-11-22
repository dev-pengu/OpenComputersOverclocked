package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.api.internal.Tiered;

import net.minecraft.world.item.Item;

public class MemoryItem extends Item implements Tiered {

    private final int level;

    public MemoryItem(Properties properties, int level) {
        super(properties);
        this.level = level;
    }

    public int level() {
        return level;
    }

    @Override
    public int tier() {
        return level / 2;
    }
}
