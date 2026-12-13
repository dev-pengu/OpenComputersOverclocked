package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.WaypointBlockEntity;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.WaypointLabelPacket;
import io.pengudev.opencomputers.util.Reach;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import org.lwjgl.glfw.GLFW;

public class WaypointScreen extends Screen {

    private static final ResourceLocation BACKGROUND = Constants.resource("textures/gui/waypoint.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 24;

    private final WaypointBlockEntity waypoint;
    private EditBox textField;

    private WaypointScreen(WaypointBlockEntity waypoint) {
        super(waypoint.getBlockState().getBlock().getName());
        this.waypoint = waypoint;
    }

    public static void open(WaypointBlockEntity waypoint) {
        Minecraft.getInstance().setScreen(new WaypointScreen(waypoint));
    }

    @Override
    protected void init() {
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        textField = new EditBox(font, left + 7, top + 8, 164 - 12, 12, Component.empty());
        textField.setMaxLength(WaypointBlockEntity.MAX_LABEL_LENGTH);
        textField.setBordered(false);
        textField.setTextColor(0xFFFFFF);
        textField.setValue(waypoint.label());
        addRenderableWidget(textField);
        setInitialFocus(textField);
    }

    @Override
    public void tick() {
        textField.tick();
        if (minecraft != null && minecraft.player != null && (waypoint.isRemoved() ||
                !Reach.canReach(minecraft.player, waypoint.getBlockPos()))) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            String label = textField.getValue();
            if (!label.equals(waypoint.label())) {
                NetworkService.sendToServer(new WaypointLabelPacket(waypoint.getBlockPos(), label));
            }
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.blit(BACKGROUND, (width - WIDTH) / 2, (height - HEIGHT) / 2, 0, 0, WIDTH, HEIGHT);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
