package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.client.input.KeyCodes;
import io.pengudev.opencomputers.client.render.TextBufferRenderer;
import io.pengudev.opencomputers.common.menu.RobotMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ComputerPowerPacket;
import io.pengudev.opencomputers.common.network.packet.ScreenInputPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.common.robot.RobotScreens;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * A robot's GUI: its screen (if it has one, typed into if it has a keyboard), power button,
 * energy bar, tool and container slots, and its inventory with the selected slot highlighted, scrolled in rows.
 */
public class RobotScreen extends AbstractContainerScreen<RobotMenu> {

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/robot.png");
    private static final ResourceLocation BACKGROUND_NO_SCREEN = Constants.resource("textures/gui/robot_noscreen.png");
    private static final ResourceLocation SELECTION = Constants.resource("textures/gui/robot_selection.png");
    private static final ResourceLocation POWER_BUTTON = Constants.resource("textures/gui/button_power.png");
    private static final ResourceLocation SCROLL_BUTTON = Constants.resource("textures/gui/button_scroll.png");
    private static final ResourceLocation BAR = Constants.resource("textures/gui/bar.png");

    private static final int BUFFER_X = 8;
    private static final int BUFFER_Y = 8;
    private static final int BUFFER_WIDTH = 240;
    private static final int BUFFER_HEIGHT = 140;
    private static final int INVENTORY_X = 169;
    private static final int SLOT_SIZE = 18;
    private static final int SCROLL_WIDTH = 8;
    private static final int SCROLL_HEIGHT = 94;

    private final @Nullable ScreenTextBuffer buffer;
    private final Map<Integer, Character> pressedKeys = new HashMap<>();
    private int pendingCode = -1;
    private boolean dragging;

    private record Host(Level level, BlockPos pos) implements EnvironmentHost {

        @Override
        public double xPosition() {
            return pos.getX() + 0.5;
        }

        @Override
        public double yPosition() {
            return pos.getY() + 0.5;
        }

        @Override
        public double zPosition() {
            return pos.getZ() + 0.5;
        }

        @Override
        public void markDirty() {}
    }

    public RobotScreen(RobotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 256;
        imageHeight = 256 - menu.deltaY();
        if (menu.screenState() != null && Minecraft.getInstance().level != null) {
            buffer = new ScreenTextBuffer(new Host(Minecraft.getInstance().level,
                    menu.robot() == null ? BlockPos.ZERO : menu.robot().pos()), 2);
            buffer.loadClientState(menu.screenState());
        } else {
            buffer = null;
        }
    }

    public static void onTextBuffer(TextBufferPacket packet) {
        if (packet.slot() == RobotScreens.SCREEN_SLOT && Minecraft.getInstance().screen instanceof RobotScreen screen &&
                screen.buffer != null) {
            screen.buffer.applyOperations(packet.operations());
        }
    }

    private int inventoryY() {
        return 155 - menu.deltaY();
    }

    private int buttonY() {
        return 153 - menu.deltaY();
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + w && mouseY >= topPos + y && mouseY < topPos + y + h;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(buffer != null ? BACKGROUND : BACKGROUND_NO_SCREEN, leftPos, topPos, 0, 0, imageWidth,
                imageHeight);
        int u = menu.isRunning() ? 18 : 0;
        int v = over(mouseX, mouseY, 5, buttonY(), 18, 18) ? 18 : 0;
        graphics.blit(POWER_BUTTON, leftPos + 5, topPos + buttonY(), u, v, 18, 18, 36, 36);
        if (menu.maxEnergy() > 0) {
            int width = (int) (140 * Math.min(1, menu.energy() / menu.maxEnergy()));
            graphics.blit(BAR, leftPos + 26, topPos + 156 - menu.deltaY(), 0, 0, width, 12, 140, 12);
        }
        for (Slot slot : menu.slots) {
            if (slot instanceof RobotMenu.RobotSlot robotSlot && !slot.hasItem()) {
                String icon = slot.getContainerSlot() == 0 ? "tool" :
                        robotSlot.type() == null ? "na" : robotSlot.type().id();
                graphics.blit(Constants.resource("textures/gui/icons/" + icon + ".png"), leftPos + slot.x,
                        topPos + slot.y, 0, 0, 16, 16, 16, 16);
                if (robotSlot.type() != null && robotSlot.tier() >= 0 && robotSlot.tier() <= 2) {
                    graphics.blit(Constants.resource("textures/gui/icons/tier" + robotSlot.tier() + ".png"),
                            leftPos + slot.x, topPos + slot.y, 0, 0, 16, 16, 16, 16);
                }
            } else if (slot instanceof RobotMenu.InventorySlot inventorySlot && !inventorySlot.isActive()) {
                graphics.blit(Constants.resource("textures/gui/icons/na.png"), leftPos + slot.x, topPos + slot.y, 0,
                        0, 16, 16, 16, 16);
            }
        }
        renderSelection(graphics);
        int scrollX = INVENTORY_X + SLOT_SIZE * 4 + 2;
        int knobY = menu.maxOffset() > 0 ? (SCROLL_HEIGHT - 15) * menu.offset() / menu.maxOffset() : 0;
        graphics.blit(SCROLL_BUTTON, leftPos + scrollX + 1, topPos + inventoryY() + 1 + knobY, 0,
                menu.maxOffset() > 0 ? 0 : 13, 6, 13, 6, 26);
        renderBuffer(graphics);
    }

    private void renderSelection(GuiGraphics graphics) {
        int slot = menu.selectedSlot() - menu.offset() * 4;
        if (menu.inventorySize() <= 0 || slot < 0 || slot >= 16) {
            return;
        }
        double now = System.currentTimeMillis() / 1000.0;
        int frame = (int) ((now - Math.floor(now)) * 17);
        int x = leftPos + INVENTORY_X - 1 + (slot % 4) * (SLOT_SIZE);
        int y = topPos + inventoryY() - 1 + (slot / 4) * (SLOT_SIZE);
        graphics.blit(SELECTION, x, y, 0, frame * 20, 20, 20, 20, 340);
    }

    private void renderBuffer(GuiGraphics graphics) {
        if (buffer == null) {
            return;
        }
        synchronized (buffer) {
            int columns = buffer.getViewportWidth();
            int rows = buffer.getViewportHeight();
            float width = columns * TextBufferRenderer.CHAR_WIDTH;
            float height = rows * TextBufferRenderer.CHAR_HEIGHT;
            float scale = Math.min(1, Math.min(BUFFER_WIDTH / width, BUFFER_HEIGHT / height));
            float x = leftPos + BUFFER_X + (BUFFER_WIDTH - width * scale) / 2;
            float y = topPos + BUFFER_Y + (BUFFER_HEIGHT - height * scale) / 2;
            graphics.fill(leftPos + BUFFER_X - 1, topPos + BUFFER_Y - 1, leftPos + BUFFER_X + BUFFER_WIDTH + 1,
                    topPos + BUFFER_Y + BUFFER_HEIGHT + 1, 0xFF000000);
            if (buffer.isVisible()) {
                graphics.pose().pushPose();
                graphics.pose().translate(x, y, 10);
                graphics.pose().scale(scale, scale, 1);
                TextBufferRenderer.render(graphics.pose(), graphics.bufferSource(), buffer.data(), columns, rows,
                        LightTexture.FULL_BRIGHT);
                graphics.flush();
                graphics.pose().popPose();
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (over(mouseX, mouseY, 26, 156 - menu.deltaY(), 140, 12) && menu.maxEnergy() > 0) {
            graphics.renderTooltip(font, Component.literal(String.format("Power: %d%% (%d/%d)",
                    (int) (100 * menu.energy() / menu.maxEnergy()), (int) menu.energy(), (int) menu.maxEnergy())),
                    mouseX, mouseY);
        } else if (over(mouseX, mouseY, 5, buttonY(), 18, 18)) {
            graphics.renderTooltip(font, Component.translatable(menu.isRunning() ? CaseScreen.TURN_OFF :
                    CaseScreen.TURN_ON), mouseX, mouseY);
        }
    }

    // ----------------------------------------------------------------------- //
    // Mouse: the power button and scrolling

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && over(mouseX, mouseY, 5, buttonY(), 18, 18)) {
            NetworkService.sendToServer(new ComputerPowerPacket(!menu.isRunning()));
            return true;
        }
        int scrollX = INVENTORY_X + SLOT_SIZE * 4 + 2;
        if (button == 0 && menu.maxOffset() > 0 && over(mouseX, mouseY, scrollX, inventoryY(), SCROLL_WIDTH,
                SCROLL_HEIGHT)) {
            dragging = true;
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (over(mouseX, mouseY, INVENTORY_X, inventoryY(), SLOT_SIZE * 4 + SCROLL_WIDTH + 2, SLOT_SIZE * 4)) {
            scrollTo(menu.offset() + (delta < 0 ? 1 : -1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void scrollToMouse(double mouseY) {
        scrollTo((int) Math.round((mouseY - topPos - inventoryY() + 1 - 6.5) * menu.maxOffset() /
                (SCROLL_HEIGHT - 13.0)));
    }

    private void scrollTo(int row) {
        int before = menu.offset();
        menu.setOffset(row);
        if (menu.offset() != before && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RobotMenu.SCROLL_BUTTON + menu.offset());
        }
    }

    // ----------------------------------------------------------------------- //
    // Keyboard: typing into the robot's screen, if it has a keyboard. Escape closes.

    private boolean typesIntoScreen() {
        return buffer != null && menu.hasKeyboard();
    }

    private void send(ScreenInputPacket packet) {
        NetworkService.sendToServer(packet);
    }

    private void keyDown(char character, int code) {
        pressedKeys.put(code, character);
        send(ScreenInputPacket.key(BlockPos.ZERO, RobotScreens.SCREEN_SLOT, true, character, code));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || !typesIntoScreen()) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (pendingCode >= 0) {
            keyDown((char) 0, pendingCode);
            pendingCode = -1;
        }
        int code = KeyCodes.toLwjgl(keyCode);
        boolean control = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        if (KeyCodes.typesCharacter(keyCode) && !control) {
            pendingCode = code;
            return true;
        }
        char character = control && keyCode >= GLFW.GLFW_KEY_A && keyCode <= GLFW.GLFW_KEY_Z ?
                (char) (keyCode - GLFW.GLFW_KEY_A + 1) : KeyCodes.controlCharacter(keyCode);
        keyDown(character, code);
        if (keyCode == GLFW.GLFW_KEY_INSERT && minecraft != null) {
            String text = minecraft.keyboardHandler.getClipboard();
            if (!text.isEmpty()) {
                send(ScreenInputPacket.clipboard(BlockPos.ZERO, RobotScreens.SCREEN_SLOT, text));
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (!typesIntoScreen()) {
            return super.charTyped(character, modifiers);
        }
        int code = pendingCode >= 0 ? pendingCode : 0;
        pendingCode = -1;
        keyDown(character, code);
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (!typesIntoScreen()) {
            return super.keyReleased(keyCode, scanCode, modifiers);
        }
        int code = KeyCodes.toLwjgl(keyCode);
        if (code == pendingCode) {
            keyDown((char) 0, pendingCode);
            pendingCode = -1;
        }
        Character character = pressedKeys.remove(code);
        if (character != null) {
            send(ScreenInputPacket.key(BlockPos.ZERO, RobotScreens.SCREEN_SLOT, false, character, code));
        }
        return true;
    }

    @Override
    public void removed() {
        for (Map.Entry<Integer, Character> key : pressedKeys.entrySet()) {
            send(ScreenInputPacket.key(BlockPos.ZERO, RobotScreens.SCREEN_SLOT, false, key.getValue(), key.getKey()));
        }
        pressedKeys.clear();
        super.removed();
    }
}
