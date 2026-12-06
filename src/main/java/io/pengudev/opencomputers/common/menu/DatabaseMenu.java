package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.inventory.DatabaseInventory;
import io.pengudev.opencomputers.common.item.DatabaseUpgradeItem;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

public class DatabaseMenu extends AbstractContainerMenu {

    private static final int SLOT_SIZE = 18;

    private final DatabaseInventory database;
    private final ItemStack stack;
    private final int databaseSlots;
    private final int lockedSlot;

    public DatabaseMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, buffer.readEnum(InteractionHand.class));
    }

    public DatabaseMenu(int id, Inventory inventory, InteractionHand hand) {
        this(OCMenus.DATABASE.get(), id, inventory, hand);
    }

    private DatabaseMenu(@Nullable MenuType<?> type, int id, Inventory inventory, InteractionHand hand) {
        super(type, id);
        stack = inventory.player.getItemInHand(hand);
        database = new DatabaseInventory(stack, () -> {});
        lockedSlot = hand == InteractionHand.MAIN_HAND ? inventory.selected : -1;
        int rows = (int) Math.ceil(Math.sqrt(database.getContainerSize()));
        int offset = 8 + new int[] { 3, 2, 0 }[database.tier()] * SLOT_SIZE;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < rows; col++) {
                addSlot(new Slot(database, col + row * rows, offset + col * SLOT_SIZE, offset + row * SLOT_SIZE) {

                    @Override
                    public boolean mayPickup(Player player) {
                        return false;
                    }
                });
            }
        }
        databaseSlots = slots.size();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * SLOT_SIZE, 174 + row * SLOT_SIZE));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * SLOT_SIZE, 232) {

                @Override
                public boolean mayPickup(Player player) {
                    return getContainerSlot() != lockedSlot;
                }

                @Override
                public boolean mayPlace(ItemStack item) {
                    return getContainerSlot() != lockedSlot;
                }
            });
        }
    }

    public int tier() {
        return database.tier();
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < databaseSlots) {
            if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE) {
                ItemStack carried = getCarried();
                if (carried == stack) {
                    return;
                }
                slots.get(slotId).set(carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
            }
            return;
        }
        if (clickType == ClickType.SWAP && button == lockedSlot) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < databaseSlots) {
            return ItemStack.EMPTY;
        }
        ItemStack item = slots.get(index).getItem();
        if (item.isEmpty() || item == stack) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < databaseSlots; i++) {
            if (!slots.get(i).hasItem()) {
                slots.get(i).set(item.copyWithCount(1));
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return (player.getMainHandItem() == stack || player.getOffhandItem() == stack) &&
                stack.getItem() instanceof DatabaseUpgradeItem;
    }
}
