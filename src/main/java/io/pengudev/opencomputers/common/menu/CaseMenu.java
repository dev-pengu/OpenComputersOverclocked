package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CaseMenu extends ComponentMenu {

    private static final int SLOT_SIZE = 18;

    private final CaseBlockEntity computer;
    private int nextSlot;

    public CaseMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, (CaseBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public CaseMenu(int id, Inventory inventory, CaseBlockEntity computer) {
        this(OCMenus.CASE.get(), id, inventory, computer);
    }

    private CaseMenu(@Nullable MenuType<?> type, int id, Inventory inventory, CaseBlockEntity computer) {
        super(type, id, computer);
        this.computer = computer;
        int tier = computer.tier();
        List<InventorySlots.SlotInfo> slots = InventorySlots.computer(tier);
        for (int i = 0; i < (tier >= 2 ? 3 : 2); i++) {
            add(slots, 98, 16 + i * SLOT_SIZE);
        }
        for (int i = 0; i < (tier == 0 ? 1 : 2); i++) {
            add(slots, 120, 16 + (i + 1) * SLOT_SIZE);
        }
        for (int i = 0; i < (tier == 0 ? 1 : 2); i++) {
            add(slots, 142, 16 + i * SLOT_SIZE);
        }
        if (tier >= 2) {
            add(slots, 142, 16 + 2 * SLOT_SIZE);
        }
        add(slots, 120, 16);
        if (tier == 0) {
            add(slots, 120, 16 + 2 * SLOT_SIZE);
        }
        add(slots, 48, 34);
        addPlayerInventory(inventory, 8, 84);
    }

    private void add(List<InventorySlots.SlotInfo> slots, int x, int y) {
        addComponentSlot(x, y, slots.get(nextSlot++).slot());
    }

    public CaseBlockEntity computer() {
        return computer;
    }
}
