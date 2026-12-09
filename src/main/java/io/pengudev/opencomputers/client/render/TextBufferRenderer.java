package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;
import io.pengudev.opencomputers.util.FontUtils;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

import java.util.BitSet;

/**
 * Draws a text buffer: a cell of 8x16 units per character, from the top left, with y pointing down. Used for both
 * the screen interface and screens in the world, which set up the transformation.
 * <p>
 * Screens in the world don't draw through here every frame: they keep a {@link TextBufferMesh}, built with the same
 * {@link #writeBackgrounds} and {@link #writeGlyphs}, and only rebuilt when the buffer changes.
 */
public final class TextBufferRenderer {

    public static final int CHAR_WIDTH = GlyphAtlas.NARROW_WIDTH;
    public static final int CHAR_HEIGHT = GlyphAtlas.GLYPH_HEIGHT;

    /** How far glyphs are drawn in front of backgrounds, in units. */
    private static final float GLYPH_OFFSET = 0.5f;

    /** The glyph pages of the last {@link #collectPages} call, reused to avoid allocating. Render thread only. */
    private static final BitSet PAGES = new BitSet();

    /** The monochrome format for the configured color, recreated when the config changes. */
    private static PackedColor.SingleBitFormat monochrome = PackedColor.SingleBitFormat.INSTANCE;

    private TextBufferRenderer() {}

    /** The configured color of monochrome screens, which changes what they look like without changing them. */
    static int monochromeColor() {
        return ConfigModules.get(ClientConfig.class).monochromeColor & 0xFFFFFF;
    }

    /**
     * The format to draw the buffer with: monochrome buffers are white on the server and drawn in the client's
     * configured {@link ClientConfig#monochromeColor}.
     */
    static PackedColor.ColorFormat displayFormat(PackedColor.ColorFormat format) {
        if (!(format instanceof PackedColor.SingleBitFormat)) {
            return format;
        }
        int color = monochromeColor();
        if (monochrome.color() != color) {
            monochrome = new PackedColor.SingleBitFormat(color);
        }
        return monochrome;
    }

    /** Draws the visible part of the buffer. Callers synchronize on the buffer. */
    public static void render(PoseStack pose, MultiBufferSource buffers, TextBufferData data, int viewportWidth,
                              int viewportHeight, int light) {
        Matrix4f matrix = pose.last().pose();
        PackedColor.ColorFormat format = displayFormat(data.format());
        int width = Math.min(viewportWidth, data.width());
        int height = Math.min(viewportHeight, data.height());

        writeBackgrounds(buffers.getBuffer(RenderType.textBackground()), matrix, data, format, width, height, light);
        BitSet pages = collectPages(data, width, height);
        for (int page = pages.nextSetBit(0); page >= 0; page = pages.nextSetBit(page + 1)) {
            writeGlyphs(buffers.getBuffer(RenderType.text(GlyphAtlas.pageTexture(page))), matrix, data, format,
                    width, height, page, light);
        }
    }

    /**
     * Writes the backgrounds of the top left width x height cells, merged into runs of the same color per row, for
     * {@link RenderType#textBackground()}.
     */
    static void writeBackgrounds(VertexConsumer consumer, Matrix4f matrix, TextBufferData data,
                                 PackedColor.ColorFormat format, int width, int height, int light) {
        if (width <= 0) {
            return;
        }
        for (int y = 0; y < height; y++) {
            short[] colors = data.color()[y];
            int start = 0;
            int startColor = PackedColor.unpackBackground(colors[0], format);
            for (int x = 1; x <= width; x++) {
                int color = x < width ? PackedColor.unpackBackground(colors[x], format) : -1;
                if (color != startColor) {
                    quad(consumer, matrix, start * CHAR_WIDTH, y * CHAR_HEIGHT, x * CHAR_WIDTH,
                            (y + 1) * CHAR_HEIGHT, 0, startColor, light);
                    start = x;
                    startColor = color;
                }
            }
        }
    }

    /**
     * The glyph pages the top left width x height cells use, each drawn with its own render type. The result is
     * reused by the next call, so it must be iterated before calling again.
     */
    static BitSet collectPages(TextBufferData data, int width, int height) {
        PAGES.clear();
        for (int y = 0; y < height; y++) {
            int[] line = data.buffer()[y];
            for (int x = 0; x < width; x++) {
                if (isDrawn(line[x])) {
                    PAGES.set(GlyphAtlas.pageOf(line[x]));
                }
            }
        }
        return PAGES;
    }

    /** Writes the glyphs on the page of the top left width x height cells, for {@link RenderType#text}. */
    static void writeGlyphs(VertexConsumer consumer, Matrix4f matrix, TextBufferData data,
                            PackedColor.ColorFormat format, int width, int height, int page, int light) {
        for (int y = 0; y < height; y++) {
            int[] line = data.buffer()[y];
            short[] colors = data.color()[y];
            for (int x = 0; x < width; x++) {
                int codePoint = line[x];
                if (isDrawn(codePoint) && GlyphAtlas.pageOf(codePoint) == page) {
                    glyph(consumer, matrix, x * CHAR_WIDTH, y * CHAR_HEIGHT, codePoint,
                            FontUtils.wcwidth(codePoint) * CHAR_WIDTH,
                            PackedColor.unpackForeground(colors[x], format), light);
                }
            }
        }
    }

    private static boolean isDrawn(int codePoint) {
        return codePoint != ' ' && codePoint != 0 && GlyphAtlas.hasGlyph(codePoint);
    }

    /** Draws a line of text in one color, starting at the origin, like a single buffer row without backgrounds. */
    public static void renderText(PoseStack pose, MultiBufferSource buffers, String text, int color, int light) {
        Matrix4f matrix = pose.last().pose();
        float x0 = 0;
        for (int i = 0; i < text.length();) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            int width = Math.max(0, FontUtils.wcwidth(codePoint)) * CHAR_WIDTH;
            if (codePoint != ' ' && width > 0 && GlyphAtlas.hasGlyph(codePoint)) {
                glyph(buffers.getBuffer(RenderType.text(GlyphAtlas.page(codePoint))), matrix, x0, 0, codePoint,
                        width, color, light);
            }
            x0 += width;
        }
    }

    private static void glyph(VertexConsumer consumer, Matrix4f matrix, float x0, float y0, int codePoint,
                              int width, int color, int light) {
        float x1 = x0 + width;
        float y1 = y0 + CHAR_HEIGHT;
        float u0 = GlyphAtlas.u0(codePoint);
        float v0 = GlyphAtlas.v0(codePoint);
        float u1 = GlyphAtlas.u1(codePoint, width);
        float v1 = GlyphAtlas.v1(codePoint);
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        consumer.vertex(matrix, x0, y0, GLYPH_OFFSET).color(r, g, b, 255).uv(u0, v0).uv2(light).endVertex();
        consumer.vertex(matrix, x0, y1, GLYPH_OFFSET).color(r, g, b, 255).uv(u0, v1).uv2(light).endVertex();
        consumer.vertex(matrix, x1, y1, GLYPH_OFFSET).color(r, g, b, 255).uv(u1, v1).uv2(light).endVertex();
        consumer.vertex(matrix, x1, y0, GLYPH_OFFSET).color(r, g, b, 255).uv(u1, v0).uv2(light).endVertex();
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, float x0, float y0, float x1, float y1,
                             float z, int color, int light) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        consumer.vertex(matrix, x0, y0, z).color(r, g, b, 255).uv2(light).endVertex();
        consumer.vertex(matrix, x0, y1, z).color(r, g, b, 255).uv2(light).endVertex();
        consumer.vertex(matrix, x1, y1, z).color(r, g, b, 255).uv2(light).endVertex();
        consumer.vertex(matrix, x1, y0, z).color(r, g, b, 255).uv2(light).endVertex();
    }
}
