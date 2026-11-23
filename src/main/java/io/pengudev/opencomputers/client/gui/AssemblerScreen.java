package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.AssemblerMenu;
import io.pengudev.opencomputers.common.template.AssemblerTemplates;
import io.pengudev.opencomputers.common.template.ComputerTemplate;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The assembler: its parts, a run button, and either what's missing or how far along assembling is. Hovering the
 * run button shows the recommended parts that are missing.
 */
public class AssemblerScreen extends AbstractContainerScreen<AssemblerMenu> {

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/assembler.png");
    private static final ResourceLocation BAR = Constants.resource("textures/gui/bar.png");
    private static final ResourceLocation RUN = Constants.resource("textures/gui/button_run.png");
    private static final ResourceLocation SLOT = Constants.resource("textures/gui/slot.png");

    private static final int BUTTON_X = 7;
    private static final int BUTTON_Y = 89;
    private static final int BUTTON_SIZE = 18;
    private static final int BAR_X = 28;
    private static final int BAR_Y = 92;
    private static final int BAR_W = 140;
    private static final int BAR_H = 12;

    public AssemblerScreen(AssemblerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 192;
        inventoryLabelY = imageHeight - 94;
    }

    private @Nullable AssemblerTemplates.Validation validation() {
        return menu.template().map(template -> template.validate(menu.container())).orElse(null);
    }

    private boolean canBuild() {
        AssemblerTemplates.Validation validation = validation();
        return !menu.isAssembling() && validation != null && validation.valid();
    }

    private boolean isOver(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + w && mouseY >= topPos + y && mouseY < topPos + y + h;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            if (slot instanceof AssemblerMenu.PartSlot part && part.isActive()) {
                int x = leftPos + slot.x;
                int y = topPos + slot.y;
                graphics.blit(SLOT, x - 1, y - 1, 0, 0, 18, 18, 18, 18);
                AssemblerTemplates.SlotSpec spec = part.spec();
                if (!slot.hasItem() && spec.isEnabled()) {
                    graphics.blit(Constants.resource("textures/gui/icons/" + spec.kind().id() + ".png"),
                            x, y, 0, 0, 16, 16, 16, 16);
                    if (spec.tier() >= 0 && spec.tier() <= 2) {
                        graphics.blit(Constants.resource("textures/gui/icons/tier" + spec.tier() + ".png"),
                                x, y, 0, 0, 16, 16, 16, 16);
                    }
                }
            }
        }
        int u = canBuild() ? 0 : BUTTON_SIZE;
        int v = isOver(mouseX, mouseY, BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE) ? BUTTON_SIZE : 0;
        graphics.blit(RUN, leftPos + BUTTON_X, topPos + BUTTON_Y, u, v, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE * 2,
                BUTTON_SIZE * 2);
        if (menu.isAssembling()) {
            int width = (int) (BAR_W * menu.progress() / 100);
            graphics.blit(BAR, leftPos + BAR_X, topPos + BAR_Y, 0, 0, width, BAR_H, BAR_W, BAR_H);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        if (!menu.isAssembling()) {
            Component message;
            AssemblerTemplates.Validation validation = validation();
            if (menu.container().getItem(0).isEmpty()) {
                message = Component.translatable(ComputerTemplate.INSERT_TEMPLATE);
            } else if (validation != null && validation.progress() != null) {
                message = validation.progress();
            } else {
                message = Component.translatable(ComputerTemplate.COLLECT_RESULT);
            }
            graphics.drawString(font, message, 30, 94, 0x404040, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (!menu.isAssembling() && isOver(mouseX, mouseY, BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE)) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.translatable(ComputerTemplate.RUN));
            AssemblerTemplates.Validation validation = validation();
            if (validation != null && validation.valid()) {
                tooltip.addAll(validation.warnings());
            }
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        } else if (menu.isAssembling() && isOver(mouseX, mouseY, BAR_X, BAR_Y, BAR_W, BAR_H)) {
            int seconds = menu.timeRemaining();
            String time = String.format("%d:%02d", seconds / 60, seconds % 60);
            graphics.renderTooltip(font, Component.translatable(ComputerTemplate.PROGRESS,
                    String.format("%.1f", menu.progress()), time), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && canBuild() && isOver(mouseX, mouseY, BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE) &&
                minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AssemblerMenu.BUTTON_START);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
