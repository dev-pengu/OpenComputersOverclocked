package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.ServerMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ServerPowerPacket;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** A server's components, with a power button for servers in racks. */
public class ServerScreen extends ComponentScreen<ServerMenu> {

    private static final ResourceLocation SERVER = Constants.resource("textures/gui/server.png");
    private static final ResourceLocation POWER_BUTTON = Constants.resource("textures/gui/button_power.png");
    private static final int BUTTON_X = 48;
    private static final int BUTTON_Y = 33;
    private static final int BUTTON_SIZE = 18;

    public ServerScreen(ServerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private boolean isOverButton(double mouseX, double mouseY) {
        return menu.isInRack() && mouseX >= leftPos + BUTTON_X && mouseX < leftPos + BUTTON_X + BUTTON_SIZE &&
                mouseY >= topPos + BUTTON_Y && mouseY < topPos + BUTTON_Y + BUTTON_SIZE;
    }

    @Override
    protected void renderSecondaryBackground(GuiGraphics graphics) {
        graphics.blit(SERVER, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        if (menu.isInRack()) {
            int u = menu.isRunning() ? BUTTON_SIZE : 0;
            int v = isOverButton(mouseX, mouseY) ? BUTTON_SIZE : 0;
            graphics.blit(POWER_BUTTON, leftPos + BUTTON_X, topPos + BUTTON_Y, u, v, BUTTON_SIZE, BUTTON_SIZE,
                    BUTTON_SIZE * 2, BUTTON_SIZE * 2);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isOverButton(mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(menu.isRunning() ? CaseScreen.TURN_OFF :
                    CaseScreen.TURN_ON), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverButton(mouseX, mouseY)) {
            NetworkService.sendToServer(new ServerPowerPacket(!menu.isRunning()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
