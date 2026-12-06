package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.PocketGeneratorMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public class PocketGeneratorScreen extends AbstractContainerScreen<PocketGeneratorMenu> {

    private static final String PREFIX = "gui." + Constants.MOD_ID + ".pocket_generator.";
    public static final String CHARGING_ON = PREFIX + "charging_on";
    public static final String CHARGING_OFF = PREFIX + "charging_off";
    public static final String CHARGING_TOOLTIP = PREFIX + "charging_tooltip";
    public static final String ENERGY = PREFIX + "energy";

    public static final List<String[]> ENGLISH = List.of(
            new String[] { CHARGING_ON, "Charging: On" },
            new String[] { CHARGING_OFF, "Charging: Off" },
            new String[] { CHARGING_TOOLTIP,
                    "Whether to charge the RF items in your inventory. Nanomachines are always charged." },
            new String[] { ENERGY, "%s / %s RF" });

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/background.png");
    private static final ResourceLocation SLOT = Constants.resource("textures/gui/slot.png");
    private static final ResourceLocation DISASSEMBLER = Constants.resource("textures/gui/disassembler.png");
    private static final ResourceLocation BAR = Constants.resource("textures/gui/bar.png");
    private static final ResourceLocation FURNACE = Constants.resource("minecraft",
            "textures/gui/container/furnace.png");

    private static final int FLAME_X = 81;
    private static final int FLAME_Y = 17;
    private static final int BAR_X = 18;
    private static final int BAR_Y = 57;
    private static final int BAR_W = 140;
    private static final int BAR_H = 12;

    private Button charging;

    public PocketGeneratorScreen(PocketGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        charging = addRenderableWidget(Button.builder(chargingLabel(), button -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        PocketGeneratorMenu.BUTTON_TOGGLE_CHARGING);
            }
        }).bounds(leftPos + 104, topPos + 33, 66, 20).tooltip(Tooltip.create(Component.translatable(
                CHARGING_TOOLTIP))).build());
    }

    private Component chargingLabel() {
        return Component.translatable(menu.isCharging() ? CHARGING_ON : CHARGING_OFF);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        charging.setMessage(chargingLabel());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        graphics.blit(SLOT, leftPos + 79, topPos + 34, 0, 0, 18, 18, 18, 18);

        int x = leftPos + FLAME_X;
        int y = topPos + FLAME_Y;
        graphics.blit(FURNACE, x, y, 56, 36, 14, 14);
        if (menu.isLit()) {
            int height = (int) Math.ceil(menu.burnProgress() * 13);
            graphics.blit(FURNACE, x, y + 12 - height, 176, 12 - height, 14, height + 1);
        }

        graphics.blit(DISASSEMBLER, leftPos + BAR_X - 1, topPos + BAR_Y - 1, BAR_X - 1, 64, BAR_W + 2, BAR_H + 2);
        int capacity = menu.capacity();
        int width = capacity <= 0 ? 0 : (int) ((long) BAR_W * Math.min(menu.energy(), capacity) / capacity);
        if (width > 0) {
            graphics.blit(BAR, leftPos + BAR_X, topPos + BAR_Y, 0, 0, width, BAR_H, BAR_W, BAR_H);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (isHovering(BAR_X, BAR_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(ENERGY, String.format("%,d", menu.energy()),
                    String.format("%,d", menu.capacity())), mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }
}
