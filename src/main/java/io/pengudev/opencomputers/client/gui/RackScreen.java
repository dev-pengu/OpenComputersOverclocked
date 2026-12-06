package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.menu.RackMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.RackMappingPacket;
import io.pengudev.opencomputers.common.network.packet.RackRelayPacket;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The rack: its mountables, and their wiring to the rack's sides, as five buses. Clicking a mountable's
 * connection on a bus wires it to that side, clicking it again unwires it.
 */
public class RackScreen extends ComponentScreen<RackMenu> {

    private static final String PREFIX = "gui." + Constants.MOD_ID + ".rack.";
    public static final String TOP = PREFIX + "top";
    public static final String BOTTOM = PREFIX + "bottom";
    public static final String LEFT = PREFIX + "left";
    public static final String RIGHT = PREFIX + "right";
    public static final String BACK = PREFIX + "back";
    public static final String NONE = PREFIX + "none";
    public static final String ENABLED = PREFIX + "enabled";
    public static final String DISABLED = PREFIX + "disabled";
    public static final String RELAY_MODE = PREFIX + "relay_mode";
    public static final String PRIMARY = PREFIX + "primary";
    public static final String PRIMARY_INFO = PREFIX + "primary_info";
    public static final String CARD = PREFIX + "card";
    public static final String CARD_INFO = PREFIX + "card_info";
    public static final String CONNECTED = PREFIX + "connected";
    public static final String CONNECT = PREFIX + "connect";

    public static final String[][] ENGLISH = {
            { TOP, "Top" }, { BOTTOM, "Bottom" }, { LEFT, "Left" }, { RIGHT, "Right" }, { BACK, "Back" },
            { NONE, "None" }, { ENABLED, "Enabled" }, { DISABLED, "Disabled" }, { RELAY_MODE, "Relay Mode" },
            { PRIMARY, "%s: components" },
            { PRIMARY_INFO, "Makes it and its components accessible to the network on that side." },
            { CARD, "%s: network card %s" },
            { CARD_INFO, "Only passes network messages between the card and that side." },
            { CONNECTED, "Connected to %s. Click to disconnect." },
            { CONNECT, "Click to connect to %s." } };

    private static final ResourceLocation RACK = Constants.resource("textures/gui/rack.png");
    private static final ResourceLocation RELAY_BUTTON = Constants.resource("textures/gui/button_switch.png");

    private static final Direction[] BUS_SIDES = {
            Direction.DOWN, Direction.UP, Direction.NORTH, Direction.WEST, Direction.EAST };
    private static final int[][] BUS_START = { { 45, 22 }, { 56, 22 }, { 67, 22 }, { 78, 22 }, { 89, 22 } };
    private static final int[][] WIRE_RELAY = { { 50, 104 }, { 61, 104 }, { 72, 104 }, { 83, 104 } };
    private static final int MOUNTABLE_HEIGHT = 20;
    private static final int RELAY_X = 101;
    private static final int RELAY_Y = 96;
    private static final int RELAY_W = 65;
    private static final int RELAY_H = 18;

    public RackScreen(RackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 210;
        inventoryLabelY = imageHeight - 94;
    }

    private RackBlockEntity rack() {
        return menu.rack();
    }

    private static String sideName(Direction side) {
        return switch (side) {
            case UP -> TOP;
            case DOWN -> BOTTOM;
            case EAST -> LEFT;
            case WEST -> RIGHT;
            case NORTH -> BACK;
            default -> NONE;
        };
    }

    private static int busOf(Direction side) {
        for (int bus = 0; bus < BUS_SIDES.length; bus++) {
            if (BUS_SIDES[bus] == side) {
                return bus;
            }
        }
        return -1;
    }

    private void rect(GuiGraphics graphics, int x, int y, int w, int h, int u, int v) {
        graphics.blit(RACK, leftPos + x, topPos + y, u, v, w, h, 256, 256);
    }

    @Override
    protected void renderSecondaryBackground(GuiGraphics graphics) {
        graphics.blit(RACK, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        RackBlockEntity rack = rack();
        if (rack.isRelayEnabled()) {
            for (int[] point : WIRE_RELAY) {
                rect(graphics, point[0], point[1], 4, 2, 195, 30);
            }
        }
        for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
            int cx = 37;
            int cy = 23 + slot * MOUNTABLE_HEIGHT;
            if (rack.hasConnection(slot, 0)) {
                rect(graphics, cx, cy, 1, 3, 194, 26);
                Direction side = rack.mapping(slot, 0);
                int bus = side == null ? -1 : busOf(side);
                for (int i = 0; i <= bus; i++) {
                    rect(graphics, cx + 1 + i * 11, cy, 6, 3, 186, 16 + bus * 4);
                }
                for (int connection = 1; connection < RackBlockEntity.CONNECTIONS; connection++) {
                    Direction slaveSide = rack.mapping(slot, connection);
                    int slaveBus = slaveSide == null ? -1 : busOf(slaveSide);
                    int yOffset = 5 + 4 * (connection - 1);
                    for (int i = 0; i <= slaveBus; i++) {
                        rect(graphics, cx + 1 + i * 11, cy + yOffset, 6, 2, 186, 1 + slaveBus * 3);
                    }
                }
            }
            for (int connection = 1; connection < RackBlockEntity.CONNECTIONS; connection++) {
                if (rack.hasConnection(slot, connection)) {
                    rect(graphics, cx, cy + 5 + 4 * (connection - 1), 1, 2, 194, 11);
                }
            }
            int yOffset = slot * MOUNTABLE_HEIGHT;
            for (int[] start : BUS_START) {
                int bx = start[0];
                int by = start[1] + yOffset;
                if (rack.hasConnection(slot, 0)) {
                    rect(graphics, bx - 1, by, 5, 5, 194, 20);
                } else {
                    rect(graphics, bx, by, 3, 5, 195, 14);
                }
                for (int c = 0; c < 3; c++) {
                    if (rack.hasConnection(slot, c + 1)) {
                        rect(graphics, bx - 1, by + 5 + 4 * c, 5, 4, 194, 6);
                    } else {
                        rect(graphics, bx, by + 5 + 4 * c, 3, 4, 195, 1);
                    }
                }
            }
        }
        for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
            for (int connection = 0; connection < RackBlockEntity.CONNECTIONS; connection++) {
                if (!rack.hasConnection(slot, connection)) {
                    continue;
                }
                for (int bus = 0; bus < BUS_SIDES.length; bus++) {
                    int[] button = wireButton(slot, connection, bus);
                    boolean hovered = isOver(mouseX, mouseY, button);
                    graphics.fill(leftPos + button[0], topPos + button[1], leftPos + button[0] + button[2],
                            topPos + button[1] + button[3], hovered ? 0xCCFFFFFF : 0x66FFFFFF);
                }
            }
        }
        boolean relayHovered = isOver(mouseX, mouseY, new int[] { RELAY_X, RELAY_Y, RELAY_W, RELAY_H });
        graphics.blit(RELAY_BUTTON, leftPos + RELAY_X, topPos + RELAY_Y, 0, relayHovered ? RELAY_H : 0, RELAY_W,
                RELAY_H, RELAY_W, RELAY_H * 2);
        graphics.drawString(font, Component.translatable(rack.isRelayEnabled() ? ENABLED : DISABLED),
                leftPos + RELAY_X + 18, topPos + RELAY_Y + (RELAY_H - 8) / 2, relayHovered ? 0xFFFFA0 : 0xE0E0E0);
    }

    private static int[] wireButton(int slot, int connection, int bus) {
        int x = BUS_START[bus][0];
        int y = BUS_START[bus][1] + slot * MOUNTABLE_HEIGHT + 1;
        return connection == 0 ? new int[] { x, y, 3, 3 } : new int[] { x, y + 5 + 4 * (connection - 1), 3, 2 };
    }

    private boolean isOver(double mouseX, double mouseY, int[] area) {
        return mouseX >= leftPos + area[0] && mouseX < leftPos + area[0] + area[2] &&
                mouseY >= topPos + area[1] && mouseY < topPos + area[1] + area[3];
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        for (int bus = 0; bus < BUS_SIDES.length; bus++) {
            graphics.drawString(font, Component.translatable(sideName(BUS_SIDES[bus])), 122, 20 + bus * 11,
                    0x404040, false);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (isOver(mouseX, mouseY, new int[] { RELAY_X, RELAY_Y, RELAY_W, RELAY_H })) {
            graphics.renderTooltip(font, Component.translatable(RELAY_MODE), mouseX, mouseY);
            return;
        }
        RackBlockEntity rack = rack();
        for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
            for (int connection = 0; connection < RackBlockEntity.CONNECTIONS; connection++) {
                if (!rack.hasConnection(slot, connection)) {
                    continue;
                }
                for (int bus = 0; bus < BUS_SIDES.length; bus++) {
                    if (isOver(mouseX, mouseY, wireButton(slot, connection, bus))) {
                        graphics.renderComponentTooltip(font, wireTooltip(slot, connection, BUS_SIDES[bus]),
                                mouseX, mouseY);
                        return;
                    }
                }
            }
        }
    }

    private java.util.List<Component> wireTooltip(int slot, int connection, Direction side) {
        RackBlockEntity rack = rack();
        Component mountable = rack.getItem(slot).getHoverName();
        Component sideName = Component.translatable(sideName(side));
        java.util.List<Component> lines = new java.util.ArrayList<>();
        if (connection == 0) {
            lines.add(Component.translatable(PRIMARY, mountable));
            lines.add(Component.translatable(PRIMARY_INFO).withStyle(net.minecraft.ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable(CARD, mountable, connection));
            lines.add(Component.translatable(CARD_INFO).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        boolean wired = rack.mapping(slot, connection) == side;
        lines.add(Component.translatable(wired ? CONNECTED : CONNECT, sideName)
                .withStyle(net.minecraft.ChatFormatting.YELLOW));
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            RackBlockEntity rack = rack();
            if (isOver(mouseX, mouseY, new int[] { RELAY_X, RELAY_Y, RELAY_W, RELAY_H })) {
                NetworkService.sendToServer(new RackRelayPacket(!rack.isRelayEnabled()));
                return true;
            }
            for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
                for (int connection = 0; connection < RackBlockEntity.CONNECTIONS; connection++) {
                    if (!rack.hasConnection(slot, connection)) {
                        continue;
                    }
                    for (int bus = 0; bus < BUS_SIDES.length; bus++) {
                        if (isOver(mouseX, mouseY, wireButton(slot, connection, bus))) {
                            Direction side = BUS_SIDES[bus];
                            boolean wired = rack.mapping(slot, connection) == side;
                            NetworkService.sendToServer(new RackMappingPacket(slot, connection,
                                    wired ? -1 : side.get3DDataValue()));
                            return true;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
