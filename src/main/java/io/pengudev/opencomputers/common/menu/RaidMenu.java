package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.blockentity.RaidBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;

public class RaidMenu extends ComponentMenu {

    public RaidMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, (RaidBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public RaidMenu(int id, Inventory inventory, RaidBlockEntity raid) {
        this(OCMenus.RAID.get(), id, inventory, raid);
    }

    private RaidMenu(@Nullable MenuType<?> type, int id, Inventory inventory, RaidBlockEntity raid) {
        super(type, id, raid);
        for (int slot = 0; slot < RaidBlockEntity.SLOTS; slot++) {
            addComponentSlot(60 + slot * 20, 23, Slot.OCSlot.HDD);
        }
        addPlayerInventory(inventory, 8, 84);
    }
}
