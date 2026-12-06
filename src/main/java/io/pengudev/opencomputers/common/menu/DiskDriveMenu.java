package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;

public class DiskDriveMenu extends ComponentMenu {

    public DiskDriveMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory,
                (DiskDriveBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public DiskDriveMenu(int id, Inventory inventory, DiskDriveBlockEntity drive) {
        this(OCMenus.DISK_DRIVE.get(), id, inventory, drive);
    }

    private DiskDriveMenu(@Nullable MenuType<?> type, int id, Inventory inventory, DiskDriveBlockEntity drive) {
        super(type, id, drive);
        addComponentSlot(80, 35, Slot.OCSlot.Floppy);
        addPlayerInventory(inventory, 8, 84);
    }
}
