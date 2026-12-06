package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.common.menu.DiskDriveMountableMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class DiskDriveMountableScreen extends ComponentScreen<DiskDriveMountableMenu> {

    public DiskDriveMountableScreen(DiskDriveMountableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
