package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public class ComponentSlot extends net.minecraft.world.inventory.Slot {

    private final Slot type;

    public ComponentSlot(Container container, int index, int x, int y, Slot type) {
        super(container, index, x, y);
        this.type = type;
    }

    public Slot type() {
        return type;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return container.canPlaceItem(getContainerSlot(), stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
