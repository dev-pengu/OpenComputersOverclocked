package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.registry.OCMenus;
import io.pengudev.opencomputers.server.component.DiskDriveMountable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;

/** The floppy slot of a disk drive in a rack. */
public class DiskDriveMountableMenu extends ComponentMenu {

    public DiskDriveMountableMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, new SimpleContainer(1));
        BlockPos ignoredPos = buffer.readBlockPos();
        int ignoredSlot = buffer.readVarInt();
    }

    public DiskDriveMountableMenu(int id, Inventory inventory, DiskDriveMountable drive) {
        this(OCMenus.DISK_DRIVE_MOUNTABLE.get(), id, inventory, drive);
    }

    private DiskDriveMountableMenu(@Nullable MenuType<?> type, int id, Inventory inventory, Container drive) {
        super(type, id, drive);
        addComponentSlot(80, 35, Slot.OCSlot.Floppy);
        addPlayerInventory(inventory, 8, 84);
    }
}
