package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;
import io.pengudev.opencomputers.common.menu.PrinterMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class PrinterScreen extends AbstractContainerScreen<PrinterMenu> {

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/printer.png");
    private static final ResourceLocation MATERIAL = Constants.resource("textures/gui/printer_material.png");
    private static final ResourceLocation INK = Constants.resource("textures/gui/printer_ink.png");
    private static final ResourceLocation PROGRESS = Constants.resource("textures/gui/printer_progress.png");

    private static final int BAR_X = 40;
    private static final int MATERIAL_Y = 21;
    private static final int INK_Y = 53;
    private static final int BAR_W = 62;
    private static final int BAR_H = 12;
    private static final int PROGRESS_X = 105;
    private static final int PROGRESS_Y = 20;
    private static final int PROGRESS_SIZE = 46;

    public PrinterScreen(PrinterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        bar(graphics, MATERIAL, BAR_X, MATERIAL_Y, BAR_W, BAR_H,
                menu.material() / (double) PrinterBlockEntity.MAX_MATERIAL);
        bar(graphics, INK, BAR_X, INK_Y, BAR_W, BAR_H, menu.ink() / (double) PrinterBlockEntity.MAX_INK);
        bar(graphics, PROGRESS, PROGRESS_X, PROGRESS_Y, PROGRESS_SIZE, PROGRESS_SIZE, menu.progress());
    }

    private void bar(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
                     double level) {
        int filled = (int) Math.round(width * Math.max(0, Math.min(1, level)));
        if (filled > 0) {
            graphics.blit(texture, leftPos + x, topPos + y, 0, 0, filled, height, width, height);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(BAR_X, MATERIAL_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(menu.material() + "/" + PrinterBlockEntity.MAX_MATERIAL),
                    mouseX, mouseY);
        } else if (isHovering(BAR_X, INK_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(menu.ink() + "/" + PrinterBlockEntity.MAX_INK), mouseX,
                    mouseY);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
