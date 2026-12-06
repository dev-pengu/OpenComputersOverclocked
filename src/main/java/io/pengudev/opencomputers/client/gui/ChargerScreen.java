package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.common.menu.ChargerMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class ChargerScreen extends ComponentScreen<ChargerMenu> {

    public ChargerScreen(ChargerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
