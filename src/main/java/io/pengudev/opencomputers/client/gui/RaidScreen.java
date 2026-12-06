package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.RaidMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public class RaidScreen extends ComponentScreen<RaidMenu> {

    public static final String WARNING_ADD = "gui." + Constants.MOD_ID + ".raid.warning_add";
    public static final String WARNING_REMOVE = "gui." + Constants.MOD_ID + ".raid.warning_remove";

    public static final List<String[]> ENGLISH = List.of(
            new String[] { WARNING_ADD, "Adding a disk wipes it." },
            new String[] { WARNING_REMOVE, "Removing a disk wipes the raid." });

    public RaidScreen(RaidMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable(WARNING_ADD).withStyle(ChatFormatting.DARK_RED), 8, 46,
                0x404040, false);
        graphics.drawString(font, Component.translatable(WARNING_REMOVE).withStyle(ChatFormatting.DARK_RED), 8,
                46 + font.lineHeight, 0x404040, false);
    }
}
