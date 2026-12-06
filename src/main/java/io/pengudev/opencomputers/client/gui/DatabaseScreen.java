package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.DatabaseMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The database's entries: the first tier's grid, with the higher tiers' larger grids drawn over it. */
public class DatabaseScreen extends AbstractContainerScreen<DatabaseMenu> {

    private static final ResourceLocation[] TEXTURES = {
            Constants.resource("textures/gui/database.png"),
            Constants.resource("textures/gui/database_1.png"),
            Constants.resource("textures/gui/database_2.png")
    };

    public DatabaseScreen(DatabaseMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 256;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int tier = 0; tier <= menu.tier(); tier++) {
            graphics.blit(TEXTURES[tier], leftPos, topPos, 0, 0, imageWidth, imageHeight);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {}
}
