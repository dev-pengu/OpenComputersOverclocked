package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.client.render.TextBufferRenderer;
import io.pengudev.opencomputers.common.entity.DroneEntity;
import io.pengudev.opencomputers.common.menu.DroneMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ComputerPowerPacket;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * A drone's GUI: its status text, a power button, its energy, its inventory with the selected slot highlighted,
 * and the player's inventory.
 */
public class DroneScreen extends AbstractContainerScreen<DroneMenu> {

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/drone.png");
    private static final ResourceLocation SELECTION = Constants.resource("textures/gui/robot_selection.png");
    private static final ResourceLocation POWER_BUTTON = Constants.resource("textures/gui/button_power.png");
    private static final ResourceLocation BAR = Constants.resource("textures/gui/bar.png");
    private static final ResourceLocation NOT_AVAILABLE = Constants.resource("textures/gui/icons/na.png");

    private static final int TEXT_X = 9;
    private static final int TEXT_Y = 9;
    private static final int TEXT_COLOR = 0x33FF33;
    private static final int BUTTON_X = 7;
    private static final int BUTTON_Y = 45;
    private static final int BAR_X = 28;
    private static final int BAR_Y = 48;
    private static final int BAR_WIDTH = 140;
    private static final int BAR_HEIGHT = 12;
    private static final int INVENTORY_X = 97;
    private static final int INVENTORY_Y = 7;
    private static final int SLOT_SIZE = 18;

    public DroneScreen(DroneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 148;
    }

    private boolean isRunning() {
        return menu.drone() != null && menu.drone().isRunning();
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + w && mouseY >= topPos + y && mouseY < topPos + y + h;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int u = isRunning() ? 18 : 0;
        int v = over(mouseX, mouseY, BUTTON_X, BUTTON_Y, 18, 18) ? 18 : 0;
        graphics.blit(POWER_BUTTON, leftPos + BUTTON_X, topPos + BUTTON_Y, u, v, 18, 18, 36, 36);
        DroneEntity drone = menu.drone();
        if (drone != null && drone.globalBufferSize() > 0) {
            int width = (int) (BAR_WIDTH * Math.min(1, drone.globalBuffer() / (double) drone.globalBufferSize()));
            graphics.blit(BAR, leftPos + BAR_X, topPos + BAR_Y, 0, 0, width, BAR_HEIGHT, BAR_WIDTH, BAR_HEIGHT);
        }
        for (Slot slot : menu.slots) {
            if (slot instanceof DroneMenu.DroneSlot && !slot.isActive()) {
                graphics.blit(NOT_AVAILABLE, leftPos + slot.x, topPos + slot.y, 0, 0, 16, 16, 16, 16);
            }
        }
        renderSelection(graphics);
        renderStatusText(graphics);
    }

    private void renderSelection(GuiGraphics graphics) {
        DroneEntity drone = menu.drone();
        if (drone == null || drone.inventory().inventorySize() <= 0) {
            return;
        }
        int slot = drone.selectedSlot();
        double now = System.currentTimeMillis() / 1000.0;
        int frame = (int) ((now - Math.floor(now)) * 17);
        int x = leftPos + INVENTORY_X - 1 + (slot % 4) * SLOT_SIZE;
        int y = topPos + INVENTORY_Y - 1 + (slot / 4) * SLOT_SIZE;
        graphics.blit(SELECTION, x, y, 0, frame * 20, 20, 20, 20, 340);
    }

    private void renderStatusText(GuiGraphics graphics) {
        DroneEntity drone = menu.drone();
        if (drone == null || drone.statusText().isEmpty()) {
            return;
        }
        String[] lines = drone.statusText().split("\n");
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + TEXT_X, topPos + TEXT_Y, 10);
        for (String line : lines) {
            TextBufferRenderer.renderText(graphics.pose(), graphics.bufferSource(), line, TEXT_COLOR,
                    LightTexture.FULL_BRIGHT);
            graphics.pose().translate(0, TextBufferRenderer.CHAR_HEIGHT, 0);
        }
        graphics.flush();
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        DroneEntity drone = menu.drone();
        if (drone != null && over(mouseX, mouseY, BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT)) {
            int max = Math.max(drone.globalBufferSize(), 1);
            graphics.renderTooltip(font, Component.literal(String.format("Power: %d%% (%d/%d)",
                    drone.globalBuffer() * 100 / max, drone.globalBuffer(), drone.globalBufferSize())),
                    mouseX, mouseY);
        } else if (over(mouseX, mouseY, BUTTON_X, BUTTON_Y, 18, 18)) {
            graphics.renderTooltip(font, Component.translatable(isRunning() ? CaseScreen.TURN_OFF :
                    CaseScreen.TURN_ON), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && over(mouseX, mouseY, BUTTON_X, BUTTON_Y, 18, 18)) {
            NetworkService.sendToServer(new ComputerPowerPacket(!isRunning()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
