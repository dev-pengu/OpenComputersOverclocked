package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.CaseMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ComputerPowerPacket;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class CaseScreen extends ComponentScreen<CaseMenu> {

    public static final String TURN_ON = "gui." + Constants.MOD_ID + ".computer.turn_on";
    public static final String TURN_OFF = "gui." + Constants.MOD_ID + ".computer.turn_off";

    private static final ResourceLocation COMPUTER = Constants.resource("textures/gui/computer.png");
    private static final ResourceLocation POWER_BUTTON = Constants.resource("textures/gui/button_power.png");
    private static final int BUTTON_X = 70;
    private static final int BUTTON_Y = 33;
    private static final int BUTTON_SIZE = 18;

    public CaseScreen(CaseMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private boolean isOverButton(double mouseX, double mouseY) {
        return mouseX >= leftPos + BUTTON_X && mouseX < leftPos + BUTTON_X + BUTTON_SIZE &&
                mouseY >= topPos + BUTTON_Y && mouseY < topPos + BUTTON_Y + BUTTON_SIZE;
    }

    @Override
    protected void renderSecondaryBackground(GuiGraphics graphics) {
        graphics.blit(COMPUTER, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        // The button's texture has the off and on state side by side, and the hovered states below.
        int u = menu.computer().isRunning() ? BUTTON_SIZE : 0;
        int v = isOverButton(mouseX, mouseY) ? BUTTON_SIZE : 0;
        graphics.blit(POWER_BUTTON, leftPos + BUTTON_X, topPos + BUTTON_Y, u, v, BUTTON_SIZE, BUTTON_SIZE,
                BUTTON_SIZE * 2, BUTTON_SIZE * 2);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isOverButton(mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(menu.computer().isRunning() ? TURN_OFF : TURN_ON),
                    mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverButton(mouseX, mouseY)) {
            NetworkService.sendToServer(new ComputerPowerPacket(!menu.computer().isRunning()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
