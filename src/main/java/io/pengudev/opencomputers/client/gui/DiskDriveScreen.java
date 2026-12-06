package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.common.menu.DiskDriveMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class DiskDriveScreen extends ComponentScreen<DiskDriveMenu> {

    public DiskDriveScreen(DiskDriveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
