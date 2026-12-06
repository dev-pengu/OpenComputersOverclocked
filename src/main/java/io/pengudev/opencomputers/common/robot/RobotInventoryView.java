package io.pengudev.opencomputers.common.robot;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.NotNull;

/** A part of a robot's inventory: its equipment, or its main inventory, which is as large as its upgrades allow. */
@MethodsReturnNonnullByDefault
final class RobotInventoryView implements Container {

    private final Robot robot;
    private final int offset;
    private final int size;

    RobotInventoryView(Robot robot, int offset, int size) {
        this.robot = robot;
        this.offset = offset;
        this.size = size;
    }

    @Override
    public int getContainerSize() {
        return size >= 0 ? size : robot.inventorySize();
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < getContainerSize(); i++) {
            if (!getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < getContainerSize() ? robot.getItem(offset + slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return slot >= 0 && slot < getContainerSize() ? robot.removeItem(offset + slot, amount) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return slot >= 0 && slot < getContainerSize() ? robot.removeItemNoUpdate(offset + slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot >= 0 && slot < getContainerSize()) {
            robot.setItem(offset + slot, stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return slot >= 0 && slot < getContainerSize() && robot.canPlace(offset + slot, stack);
    }

    @Override
    public void setChanged() {
        robot.markDirty();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return robot.stillValid(player);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < getContainerSize(); i++) {
            setItem(i, ItemStack.EMPTY);
        }
    }
}
