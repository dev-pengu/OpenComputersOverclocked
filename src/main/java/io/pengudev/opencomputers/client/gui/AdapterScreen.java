package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.common.menu.AdapterMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class AdapterScreen extends ComponentScreen<AdapterMenu> {

    public AdapterScreen(AdapterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
