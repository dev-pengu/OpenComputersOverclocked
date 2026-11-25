package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.DisassemblerMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class DisassemblerScreen extends AbstractContainerScreen<DisassemblerMenu> {

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/disassembler.png");
    private static final ResourceLocation BAR = Constants.resource("textures/gui/bar.png");

    private static final int BAR_X = 18;
    private static final int BAR_Y = 65;
    private static final int BAR_W = 140;
    private static final int BAR_H = 12;

    public DisassemblerScreen(DisassemblerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int width = (int) (BAR_W * Math.max(0, Math.min(100, menu.progress())) / 100);
        if (width > 0) {
            graphics.blit(BAR, leftPos + BAR_X, topPos + BAR_Y, 0, 0, width, BAR_H, BAR_W, BAR_H);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
