package io.pengudev.opencomputers.common.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

public abstract class ComponentMenu extends AbstractContainerMenu {

    protected final Container container;
    private int componentSlots;

    protected ComponentMenu(@Nullable MenuType<?> type, int id, Container container) {
        super(type, id);
        this.container = container;
    }

    protected void addComponentSlot(int x, int y, io.pengudev.opencomputers.api.driver.item.Slot type) {
        addSlot(new ComponentSlot(container, componentSlots++, x, y, type));
    }

    protected void addPlayerInventory(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, y + 58));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index < componentSlots) {
            ItemStack taken = slot.remove(slot.getItem().getCount());
            if (taken.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack original = taken.copy();
            if (!moveItemStackTo(taken, componentSlots, slots.size(), true)) {
                slot.set(taken);
                return ItemStack.EMPTY;
            }
            if (!taken.isEmpty()) {
                player.drop(taken, false);
            }
            slot.setChanged();
            return original;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = false;
        for (int i = 0; i < componentSlots && !moved; i++) {
            Slot target = slots.get(i);
            if (!target.hasItem() && target.mayPlace(stack)) {
                target.set(stack.split(1));
                moved = true;
            }
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
