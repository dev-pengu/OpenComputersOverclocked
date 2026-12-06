package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.blockentity.ChargerBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;

public class ChargerMenu extends ComponentMenu {

    public ChargerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory,
                (ChargerBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public ChargerMenu(int id, Inventory inventory, ChargerBlockEntity charger) {
        this(OCMenus.CHARGER.get(), id, inventory, charger);
    }

    private ChargerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, ChargerBlockEntity charger) {
        super(type, id, charger);
        addComponentSlot(80, 35, Slot.OCSlot.Tablet);
        addPlayerInventory(inventory, 8, 84);
    }
}
