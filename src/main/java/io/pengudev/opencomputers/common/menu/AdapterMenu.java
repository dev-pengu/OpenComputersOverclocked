package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.blockentity.AdapterBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;

public class AdapterMenu extends ComponentMenu {

    public AdapterMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory,
                (AdapterBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public AdapterMenu(int id, Inventory inventory, AdapterBlockEntity adapter) {
        this(OCMenus.ADAPTER.get(), id, inventory, adapter);
    }

    private AdapterMenu(@Nullable MenuType<?> type, int id, Inventory inventory, AdapterBlockEntity adapter) {
        super(type, id, adapter);
        addComponentSlot(80, 35, Slot.OCSlot.Upgrade);
        addPlayerInventory(inventory, 8, 84);
    }
}
