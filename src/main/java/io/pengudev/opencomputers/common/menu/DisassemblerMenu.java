package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.blockentity.DisassemblerBlockEntity;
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

public class DisassemblerMenu extends AbstractContainerMenu {

    private final Container container;
    private final @Nullable DisassemblerBlockEntity disassembler;
    private final ContainerData data;

    public DisassemblerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory,
                inventory.player.level()
                        .getBlockEntity(buffer.readBlockPos()) instanceof DisassemblerBlockEntity disassembler ?
                                disassembler : null,
                new SimpleContainerData(1));
    }

    public DisassemblerMenu(int id, Inventory inventory, DisassemblerBlockEntity disassembler) {
        this(OCMenus.DISASSEMBLER.get(), id, inventory, disassembler, new ContainerData() {

            @Override
            public int get(int index) {
                return (int) Math.round(disassembler.progress() * 100);
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 1;
            }
        });
    }

    private DisassemblerMenu(@Nullable MenuType<?> type, int id, Inventory inventory,
                             @Nullable DisassemblerBlockEntity disassembler, ContainerData data) {
        super(type, id);
        this.disassembler = disassembler;
        this.container = disassembler != null ? disassembler : new SimpleContainer(1);
        this.data = data;
        Player player = inventory.player;
        addSlot(new Slot(container, 0, 80, 35) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return disassembler == null || disassembler.canDisassemble(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void set(ItemStack stack) {
                super.set(stack);
                if (disassembler != null) {
                    disassembler.onPlayerInput(player);
                }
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

    public double progress() {
        return data.get(0) / 100.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            Slot target = slots.get(0);
            if (target.hasItem() || !target.mayPlace(stack)) {
                return ItemStack.EMPTY;
            }
            target.set(stack.split(1));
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
