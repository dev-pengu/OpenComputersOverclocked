package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.manual.ManualMarkup;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import org.jetbrains.annotations.Nullable;

/**
 * The Data Pad's look: green on monochrome black, inside a device's bezel, over a faint isometric lattice that stays
 * out of the way of the text.
 */
public final class DataPadTheme {

    public static final int BEZEL = 0xFF1B1E1B;
    public static final int BEZEL_LIGHT = 0xFF2E332E;
    public static final int BEZEL_DARK = 0xFF0C0E0C;
    public static final int SCREEN = 0xFF030805;

    public static final int TEXT = 0xFFA6EDB6;
    public static final int DIM = 0xFF4C8A5B;
    public static final int FAINT = 0xFF1F4429;
    public static final int ACCENT = 0xFF3DFF6E;
    public static final int BRIGHT = 0xFFD8FFE2;
    public static final int CODE = 0xFFE2FFA8;
    public static final int RULE = 0xFF238A42;
    public static final int HOVER = 0xFF0A2010;
    public static final int SELECTED = 0xFF0F3519;
    public static final int SLOT = 0xFF071409;
    public static final int SELECTED_TEXT = 0xFF1F6B33;
    public static final int WARNING = 0xFFE8D36A;
    public static final int ERROR = 0xFFFF6B5B;

    public static final ManualMarkup.Palette PALETTE = new ManualMarkup.Palette(TEXT & 0xFFFFFF,
            ACCENT & 0xFFFFFF, BRIGHT & 0xFFFFFF, CODE & 0xFFFFFF, ACCENT & 0xFFFFFF);

    private static final int TILE_WIDTH = 64;
    private static final int TILE_HEIGHT = 32;
    private static final ResourceLocation PATTERN = Constants.resource("data_pad_pattern");
    private static @Nullable DynamicTexture pattern;

    private DataPadTheme() {}

    /** The device: a bezel around a black screen. */
    public static void drawDevice(GuiGraphics graphics, int x, int y, int width, int height, int bezel) {
        // Rounded body, lit from the top left.
        graphics.fill(x + 2, y, x + width - 2, y + height, BEZEL);
        graphics.fill(x, y + 2, x + width, y + height - 2, BEZEL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, BEZEL);
        graphics.fill(x + 2, y, x + width - 2, y + 1, BEZEL_LIGHT);
        graphics.fill(x, y + 2, x + 1, y + height - 2, BEZEL_LIGHT);
        graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, BEZEL_DARK);
        graphics.fill(x + width - 1, y + 2, x + width, y + height - 2, BEZEL_DARK);
        // Recessed screen.
        int sx = x + bezel, sy = y + bezel, sw = width - 2 * bezel, sh = height - 2 * bezel;
        graphics.fill(sx - 1, sy - 1, sx + sw + 1, sy + sh + 1, BEZEL_DARK);
        graphics.fill(sx, sy, sx + sw, sy + sh, SCREEN);
        // Power light.
        graphics.fill(x + width - bezel / 2 - 1 - 4, y + height - bezel / 2 - 1, x + width - bezel / 2 + 1 - 4,
                y + height - bezel / 2 + 1, ACCENT);
    }

    /** The screen's background lattice, tiled over the area. */
    public static void drawPattern(GuiGraphics graphics, int x, int y, int width, int height) {
        ResourceLocation texture = pattern();
        graphics.enableScissor(x, y, x + width, y + height);
        RenderSystem.enableBlend();
        for (int ty = y; ty < y + height; ty += TILE_HEIGHT) {
            for (int tx = x; tx < x + width; tx += TILE_WIDTH) {
                graphics.blit(texture, tx, ty, 0, 0, TILE_WIDTH, TILE_HEIGHT, TILE_WIDTH, TILE_HEIGHT);
            }
        }
        RenderSystem.disableBlend();
        graphics.disableScissor();
    }

    /** A one pixel frame. */
    public static void frame(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /** A thin scrollbar along the right of an area, if the content doesn't fit. */
    public static void scrollbar(GuiGraphics graphics, int x, int y, int height, double scroll, int content) {
        if (content <= height) {
            return;
        }
        graphics.fill(x, y, x + 2, y + height, FAINT);
        int thumb = Math.max(12, height * height / content);
        int thumbY = y + (int) Math.round((height - thumb) * scroll / (content - height));
        graphics.fill(x, thumbY, x + 2, thumbY + thumb, RULE);
    }

    /**
     * A diamond lattice with 2:1 slopes, the usual pixel art isometric grid, with brighter points where lines cross.
     */
    private static ResourceLocation pattern() {
        if (pattern == null) {
            NativeImage image = new NativeImage(TILE_WIDTH, TILE_HEIGHT, true);
            int line = abgr(0xFF0B1D10);
            int node = abgr(0xFF15371E);
            int half = TILE_WIDTH / 2;
            for (int i = 0; i < half; i++) {
                int rise = i / 2;
                set(image, i, TILE_HEIGHT / 2 - 1 - rise, line);
                set(image, half + i, rise, line);
                set(image, i, TILE_HEIGHT / 2 + rise, line);
                set(image, half + i, TILE_HEIGHT - 1 - rise, line);
            }
            for (int dx = -1; dx <= 1; dx++) {
                set(image, dx, TILE_HEIGHT / 2 - 1, node);
                set(image, dx, TILE_HEIGHT / 2, node);
                set(image, half + dx, 0, node);
                set(image, half + dx, TILE_HEIGHT - 1, node);
            }
            pattern = new DynamicTexture(image);
            Minecraft.getInstance().getTextureManager().register(PATTERN, pattern);
        }
        return PATTERN;
    }

    private static void set(NativeImage image, int x, int y, int abgr) {
        image.setPixelRGBA(Math.floorMod(x, TILE_WIDTH), Math.floorMod(y, TILE_HEIGHT), abgr);
    }

    /** NativeImage pixels are ABGR. */
    private static int abgr(int argb) {
        return argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF;
    }
}
