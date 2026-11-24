package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.common.menu.TabletContainerMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class TabletContainerScreen extends ComponentScreen<TabletContainerMenu> {

    public TabletContainerScreen(TabletContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
