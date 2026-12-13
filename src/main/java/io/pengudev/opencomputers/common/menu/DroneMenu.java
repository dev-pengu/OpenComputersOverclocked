package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.entity.DroneEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A drone's GUI: its status text, power button and energy, its inventory (up to 8 slots) and the player's
 * inventory. What it shows of the drone comes from the drone's synced entity data.
 */
public class DroneMenu extends AbstractContainerMenu {

    private final @Nullable DroneEntity drone;
    private final Container container;

    public DroneMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, inventory.player.level().getEntity(buffer.readVarInt()) instanceof DroneEntity drone ?
                drone : null);
    }

    public DroneMenu(int id, Inventory inventory, DroneEntity drone) {
        this(OCMenus.DRONE.get(), id, inventory, drone);
    }

    private DroneMenu(@Nullable MenuType<?> type, int id, Inventory inventory, @Nullable DroneEntity drone) {
        super(type, id);
        this.drone = drone;
        boolean server = !inventory.player.level().isClientSide();
        this.container = server && drone != null ? drone.mainInventory() :
                new SimpleContainer(DroneEntity.MAX_INVENTORY);
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 4; col++) {
                addSlot(new DroneSlot(col + row * 4, 98 + col * 18, 8 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 66 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 124));
        }
    }

    public @Nullable DroneEntity drone() {
        return drone;
    }

    public int inventorySize() {
        return drone == null ? 0 : drone.inventory().inventorySize();
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < DroneEntity.MAX_INVENTORY) {
            if (!moveItemStackTo(stack, DroneEntity.MAX_INVENTORY, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, inventorySize(), false)) {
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
    public boolean stillValid(@NotNull Player player) {
        return drone != null && container.stillValid(player);
    }

    public class DroneSlot extends Slot {

        DroneSlot(int index, int x, int y) {
            super(DroneMenu.this.container, index, x, y);
        }

        @Override
        public boolean isActive() {
            return getContainerSlot() < inventorySize();
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return isActive();
        }
    }
}
