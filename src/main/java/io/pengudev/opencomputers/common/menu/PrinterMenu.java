package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

public class PrinterMenu extends AbstractContainerMenu {

    private static final int DATA_PROGRESS = 0;
    private static final int DATA_MATERIAL = 1;
    private static final int DATA_INK = 3;
    private static final int DATA_COUNT = 5;

    private final Container container;
    private final ContainerData data;

    public PrinterMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory,
                inventory.player.level().getBlockEntity(buffer.readBlockPos()) instanceof PrinterBlockEntity printer ?
                        printer : new SimpleContainer(3),
                new SimpleContainerData(DATA_COUNT));
    }

    public PrinterMenu(int id, Inventory inventory, PrinterBlockEntity printer) {
        this(OCMenus.PRINTER.get(), id, inventory, printer, new ContainerData() {

            @Override
            public int get(int index) {
                return switch (index) {
                    case DATA_PROGRESS -> printer.isPrinting() ? (int) Math.round(printer.progress() * 100) : 0;
                    case DATA_MATERIAL -> printer.material() & 0xFFFF;
                    case DATA_MATERIAL + 1 -> printer.material() >>> 16;
                    case DATA_INK -> printer.ink() & 0xFFFF;
                    case DATA_INK + 1 -> printer.ink() >>> 16;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        });
    }

    private PrinterMenu(@Nullable MenuType<?> type, int id, Inventory inventory, Container container,
                        ContainerData data) {
        super(type, id);
        this.container = container;
        this.data = data;
        addSlot(new FilteredSlot(container, PrinterBlockEntity.SLOT_MATERIAL, 18, 19));
        addSlot(new FilteredSlot(container, PrinterBlockEntity.SLOT_INK, 18, 51));
        addSlot(new Slot(container, PrinterBlockEntity.SLOT_OUTPUT, 152, 35) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    private static final class FilteredSlot extends Slot {

        FilteredSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !(container instanceof PrinterBlockEntity) || container.canPlaceItem(getContainerSlot(), stack);
        }
    }

    public double progress() {
        return data.get(DATA_PROGRESS) / 10000.0;
    }

    public int material() {
        return (data.get(DATA_MATERIAL) & 0xFFFF) | (data.get(DATA_MATERIAL + 1) & 0xFFFF) << 16;
    }

    public int ink() {
        return (data.get(DATA_INK) & 0xFFFF) | (data.get(DATA_INK + 1) & 0xFFFF) << 16;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, 2, false)) {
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
