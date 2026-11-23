package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;

/** The rack's mountables. The wiring and relay mode are synced with the rack's update tag. */
public class RackMenu extends ComponentMenu {

    private final RackBlockEntity rack;

    public RackMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, (RackBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public RackMenu(int id, Inventory inventory, RackBlockEntity rack) {
        this(OCMenus.RACK.get(), id, inventory, rack);
    }

    private RackMenu(@Nullable MenuType<?> type, int id, Inventory inventory, RackBlockEntity rack) {
        super(type, id, rack);
        this.rack = rack;
        for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
            addComponentSlot(20, 23 + slot * 20, Slot.OCSlot.RackMountable);
        }
        addPlayerInventory(inventory, 8, 128);
    }

    public RackBlockEntity rack() {
        return rack;
    }
}
