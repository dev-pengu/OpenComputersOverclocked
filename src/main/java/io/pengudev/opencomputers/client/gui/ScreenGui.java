package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.client.input.KeyCodes;
import io.pengudev.opencomputers.client.render.TextBufferRenderer;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ScreenInputPacket;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class ScreenGui extends Screen {

    private static final ResourceLocation KEYBOARD_MISSING = Constants.resource("textures/gui/keyboard_missing.png");
    private static final int MARGIN = 8;
    private static final int FRAME = 4;

    /** What the GUI shows and sends input to: a screen, or a terminal server through a remote terminal. */
    public interface Target {

        ScreenTextBuffer buffer();

        BlockPos pos();

        /** The rack slot of a terminal server, or -1 for screens. */
        default int slot() {
            return -1;
        }

        boolean hasMouse();

        boolean hasKeyboard();

        /** Whether the GUI may stay open. */
        boolean isValid(Player player);

        default void onClosed() {}
    }

    /** A screen block, looked at up close. */
    private record ScreenTarget(ScreenBlockEntity screen) implements Target {

        @Override
        public ScreenTextBuffer buffer() {
            return screen.buffer();
        }

        @Override
        public BlockPos pos() {
            return screen.getBlockPos();
        }

        @Override
        public boolean hasMouse() {
            return screen.tier() > 0;
        }

        @Override
        public boolean hasKeyboard() {
            return screen.hasKeyboard();
        }

        @Override
        public boolean isValid(Player player) {
            return !screen.isRemoved() &&
                    player.distanceToSqr(screen.xPosition(), screen.yPosition(), screen.zPosition()) <= 64;
        }
    }

    private final Target target;
    private final Map<Integer, Character> pressedKeys = new HashMap<>();
    private int pendingCode = -1;
    private long showKeyboardMissing;

    private boolean didClick;
    private int lastCellX = -1;
    private int lastCellY = -1;

    // Layout of the buffer, updated each frame.
    private float bufferX;
    private float bufferY;
    private float scale = 1;

    public ScreenGui(ScreenBlockEntity screen) {
        this(new ScreenTarget(screen));
    }

    public ScreenGui(Target target) {
        super(Component.empty());
        this.target = target;
    }

    public Target target() {
        return target;
    }

    private ScreenTextBuffer buffer() {
        return target.buffer();
    }

    private boolean hasMouse() {
        return target.hasMouse();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.player == null || !target.isValid(minecraft.player)) {
            onClose();
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        ScreenTextBuffer buffer = buffer();
        synchronized (buffer) {
            int columns = buffer.getViewportWidth();
            int rows = buffer.getViewportHeight();
            float renderWidth = columns * TextBufferRenderer.CHAR_WIDTH;
            float renderHeight = rows * TextBufferRenderer.CHAR_HEIGHT;
            scale = Math.min(1, Math.min((width - 2 * MARGIN) / renderWidth, (height - 2 * MARGIN) / renderHeight));
            float drawnWidth = renderWidth * scale;
            float drawnHeight = renderHeight * scale;
            bufferX = (width - drawnWidth) / 2;
            bufferY = (height - drawnHeight) / 2;

            int x0 = (int) bufferX - FRAME;
            int y0 = (int) bufferY - FRAME;
            int x1 = (int) Math.ceil(bufferX + drawnWidth) + FRAME;
            int y1 = (int) Math.ceil(bufferY + drawnHeight) + FRAME;
            graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF555555);
            graphics.fill(x0, y0, x1, y1, 0xFF000000);

            if (buffer.isVisible()) {
                graphics.pose().pushPose();
                graphics.pose().translate(bufferX, bufferY, 10);
                graphics.pose().scale(scale, scale, 1);
                TextBufferRenderer.render(graphics.pose(), graphics.bufferSource(), buffer.data(), columns, rows,
                        LightTexture.FULL_BRIGHT);
                graphics.flush();
                graphics.pose().popPose();
            }
            if (System.currentTimeMillis() - showKeyboardMissing < 1000) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 50);
                graphics.blit(KEYBOARD_MISSING, x1 - 16 - FRAME, y1 - 16 - FRAME, 0, 0, 16, 16, 16, 16);
                graphics.pose().popPose();
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    // ----------------------------------------------------------------------- //
    // Keyboard

    private void send(ScreenInputPacket packet) {
        NetworkService.sendToServer(packet);
    }

    private void keyDown(char character, int code) {
        pressedKeys.put(code, character);
        send(ScreenInputPacket.key(target.pos(), target.slot(), true, character, code));
    }

    /** Sends a held back key whose character never came, e.g. a dead key. */
    private void flushPendingKey() {
        if (pendingCode >= 0) {
            keyDown((char) 0, pendingCode);
            pendingCode = -1;
        }
    }

    private boolean checkKeyboard() {
        if (target.hasKeyboard()) {
            return true;
        }
        showKeyboardMissing = System.currentTimeMillis();
        return false;
    }

    private static boolean isModifier(int code) {
        return code == 0x1D || code == 0x9D || code == 0x38 || code == 0xB8 || code == 0x2A || code == 0x36 ||
                code == 0xDB || code == 0xDC;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        flushPendingKey();
        if (!checkKeyboard()) {
            return true;
        }
        int code = KeyCodes.toLwjgl(keyCode);
        boolean control = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        if (isModifier(code) && pressedKeys.containsKey(code)) {
            return true; // Don't repeat modifiers.
        }
        if (KeyCodes.typesCharacter(keyCode) && !control) {
            pendingCode = code;
            return true;
        }
        char character;
        if (control && keyCode >= GLFW.GLFW_KEY_A && keyCode <= GLFW.GLFW_KEY_Z) {
            character = (char) (keyCode - GLFW.GLFW_KEY_A + 1);
        } else {
            character = KeyCodes.controlCharacter(keyCode);
        }
        keyDown(character, code);
        if (keyCode == GLFW.GLFW_KEY_INSERT && minecraft != null) {
            paste();
        }
        return true;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (!checkKeyboard()) {
            return true;
        }
        int code = pendingCode >= 0 ? pendingCode : 0;
        pendingCode = -1;
        keyDown(character, code);
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        int code = KeyCodes.toLwjgl(keyCode);
        if (code == pendingCode) {
            flushPendingKey();
        }
        Character character = pressedKeys.remove(code);
        if (character != null) {
            send(ScreenInputPacket.key(target.pos(), target.slot(), false, character, code));
        }
        return true;
    }

    private void paste() {
        if (minecraft != null && checkKeyboard()) {
            String text = minecraft.keyboardHandler.getClipboard();
            if (!text.isEmpty()) {
                send(ScreenInputPacket.clipboard(target.pos(), target.slot(), text));
            }
        }
    }

    @Override
    public void removed() {
        target.onClosed();
        flushPendingKey();
        for (Map.Entry<Integer, Character> key : pressedKeys.entrySet()) {
            send(ScreenInputPacket.key(target.pos(), target.slot(), false, key.getValue(), key.getKey()));
        }
        pressedKeys.clear();
        super.removed();
    }

    // ----------------------------------------------------------------------- //
    // Mouse

    /** The position in the buffer, in characters, or null outside it. */
    private double[] toBuffer(double mouseX, double mouseY) {
        ScreenTextBuffer buffer = buffer();
        double x = (mouseX - bufferX) / scale / TextBufferRenderer.CHAR_WIDTH;
        double y = (mouseY - bufferY) / scale / TextBufferRenderer.CHAR_HEIGHT;
        if (x < 0 || y < 0 || x >= buffer.getViewportWidth() || y >= buffer.getViewportHeight()) {
            return null;
        }
        return new double[] { x, y };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            paste();
            return true;
        }
        if (hasMouse() && (button == 0 || button == 1)) {
            double[] position = toBuffer(mouseX, mouseY);
            if (position != null) {
                send(ScreenInputPacket.mouse(target.pos(), target.slot(), ScreenInputPacket.Type.MOUSE_DOWN,
                        position[0], position[1], button));
                didClick = true;
                lastCellX = (int) position[0];
                lastCellY = (int) (position[1] * 2);
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (hasMouse() && didClick && (button == 0 || button == 1)) {
            double[] position = toBuffer(mouseX, mouseY);
            // Only when entering another cell (or half cell, for high precision mode).
            if (position != null && ((int) position[0] != lastCellX || (int) (position[1] * 2) != lastCellY)) {
                send(ScreenInputPacket.mouse(target.pos(), target.slot(), ScreenInputPacket.Type.MOUSE_DRAG,
                        position[0], position[1], button));
                lastCellX = (int) position[0];
                lastCellY = (int) (position[1] * 2);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (hasMouse() && didClick) {
            double[] position = toBuffer(mouseX, mouseY);
            send(ScreenInputPacket.mouse(target.pos(), target.slot(), ScreenInputPacket.Type.MOUSE_UP,
                    position == null ? -1 : position[0], position == null ? -1 : position[1], button));
        }
        didClick = false;
        lastCellX = -1;
        lastCellY = -1;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (hasMouse() && delta != 0) {
            double[] position = toBuffer(mouseX, mouseY);
            if (position != null) {
                send(ScreenInputPacket.mouse(target.pos(), target.slot(), ScreenInputPacket.Type.MOUSE_SCROLL,
                        position[0], position[1], (int) Math.signum(delta)));
            }
        }
        return true;
    }
}
