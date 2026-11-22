package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.ComponentMenu;
import io.pengudev.opencomputers.common.menu.ComponentSlot;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** An inventory with component slots: the original's background, slot frames and icons for empty slots. */
public abstract class ComponentScreen<T extends ComponentMenu> extends AbstractContainerScreen<T> {

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/background.png");
    private static final ResourceLocation SLOT = Constants.resource("textures/gui/slot.png");

    protected ComponentScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    /** Drawn over the background, under the slots. */
    protected void renderSecondaryBackground(GuiGraphics graphics) {}

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        renderSecondaryBackground(graphics);
        for (Slot slot : menu.slots) {
            if (slot instanceof ComponentSlot component) {
                int x = leftPos + slot.x;
                int y = topPos + slot.y;
                graphics.blit(SLOT, x - 1, y - 1, 0, 0, 18, 18, 18, 18);
                if (!slot.hasItem()) {
                    graphics.blit(Constants.resource("textures/gui/icons/" + component.type().id() + ".png"),
                            x, y, 0, 0, 16, 16, 16, 16);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
