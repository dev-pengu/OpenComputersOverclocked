package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.RelayMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/** The relay: its upgrades, with the card in a tab on the side, and how busy it is. */
public class RelayScreen extends ComponentScreen<RelayMenu> {

    private static final String PREFIX = "gui." + Constants.MOD_ID + ".relay.";
    public static final String TRANSFER_RATE = PREFIX + "transfer_rate";
    public static final String PACKETS_PER_CYCLE = PREFIX + "packets_per_cycle";
    public static final String QUEUE_SIZE = PREFIX + "queue_size";

    public static final String[][] ENGLISH = {
            { TRANSFER_RATE, "Cycle rate" }, { PACKETS_PER_CYCLE, "Packets / cycle" }, { QUEUE_SIZE, "Queue size" } };

    private static final ResourceLocation TAB = Constants.resource("textures/gui/upgrade_tab.png");
    private static final int TAB_X = 176;
    private static final int TAB_Y = 10;
    private static final int TAB_W = 23;
    private static final int TAB_H = 26;

    public RelayScreen(RelayMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderSecondaryBackground(GuiGraphics graphics) {
        graphics.blit(TAB, leftPos + TAB_X, topPos + TAB_Y, 0, 0, TAB_W, TAB_H, TAB_W, TAB_H);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable(TRANSFER_RATE), 14, 20, 0x404040, false);
        graphics.drawString(font, Component.translatable(PACKETS_PER_CYCLE), 14, 39, 0x404040, false);
        graphics.drawString(font, Component.translatable(QUEUE_SIZE), 14, 58, 0x404040, false);
        graphics.drawString(font, String.format(Locale.ROOT, "%.2fhz", 20f / menu.relayDelay()), 108, 20, 0x404040,
                false);
        graphics.drawString(font, menu.packetsPerCycle() + " / " + menu.relayAmount(), 108, 39,
                thresholdColor(menu.packetsPerCycle(), (menu.relayAmount() + 1) / 2, menu.relayAmount()), false);
        graphics.drawString(font, menu.queueSize() + " / " + menu.maxQueueSize(), 108, 58,
                thresholdColor(menu.queueSize(), menu.maxQueueSize() / 2, menu.maxQueueSize()), false);
    }

    private static int thresholdColor(int value, int yellow, int red) {
        return value < yellow ? 0x009900 : value < red ? 0x999900 : 0x990000;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        boolean inTab = mouseX >= left + TAB_X && mouseX < left + TAB_X + TAB_W &&
                mouseY >= top + TAB_Y && mouseY < top + TAB_Y + TAB_H;
        return !inTab && super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }
}
