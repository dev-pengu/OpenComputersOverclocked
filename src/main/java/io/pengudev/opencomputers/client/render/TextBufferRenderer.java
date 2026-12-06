package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;
import io.pengudev.opencomputers.util.FontUtils;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a text buffer: a cell of 8x16 units per character, from the top left, with y pointing down. Used for both
 * the screen interface and screens in the world, which set up the transformation.
 */
public final class TextBufferRenderer {

    public static final int CHAR_WIDTH = GlyphAtlas.NARROW_WIDTH;
    public static final int CHAR_HEIGHT = GlyphAtlas.GLYPH_HEIGHT;

    /** How far glyphs are drawn in front of backgrounds, in units. */
    private static final float GLYPH_OFFSET = 0.5f;

    /** The monochrome format for the configured color, recreated when the config changes. */
    private static PackedColor.SingleBitFormat monochrome = PackedColor.SingleBitFormat.INSTANCE;

    private TextBufferRenderer() {}

    /**
     * The format to draw the buffer with: monochrome buffers are white on the server and drawn in the client's
     * configured {@link ClientConfig#monochromeColor}.
     */
    private static PackedColor.ColorFormat displayFormat(PackedColor.ColorFormat format) {
        if (!(format instanceof PackedColor.SingleBitFormat)) {
            return format;
        }
        int color = ConfigModules.get(ClientConfig.class).monochromeColor & 0xFFFFFF;
        if (monochrome.color() != color) {
            monochrome = new PackedColor.SingleBitFormat(color);
        }
        return monochrome;
    }

    private record Glyph(int x, int y, int codePoint, int width, int color) {}

    /** Draws the visible part of the buffer. Callers synchronize on the buffer. */
    public static void render(PoseStack pose, MultiBufferSource buffers, TextBufferData data, int viewportWidth,
                              int viewportHeight, int light) {
        Matrix4f matrix = pose.last().pose();
        PackedColor.ColorFormat format = displayFormat(data.format());
        int width = Math.min(viewportWidth, data.width());
        int height = Math.min(viewportHeight, data.height());

        // Backgrounds, merged into runs of the same color per row.
        VertexConsumer backgrounds = buffers.getBuffer(RenderType.textBackground());
        for (int y = 0; y < height; y++) {
            short[] colors = data.color()[y];
            int start = 0;
            int startColor = PackedColor.unpackBackground(colors[0], format);
            for (int x = 1; x <= width; x++) {
                int color = x < width ? PackedColor.unpackBackground(colors[x], format) : -1;
                if (color != startColor) {
                    quad(backgrounds, matrix, start * CHAR_WIDTH, y * CHAR_HEIGHT, x * CHAR_WIDTH,
                            (y + 1) * CHAR_HEIGHT, 0, startColor, light);
                    start = x;
                    startColor = color;
                }
            }
        }

        // Glyphs, grouped by texture so each is drawn in one batch.
        Map<ResourceLocation, List<Glyph>> glyphs = new HashMap<>();
        for (int y = 0; y < height; y++) {
            int[] line = data.buffer()[y];
            short[] colors = data.color()[y];
            for (int x = 0; x < width; x++) {
                int codePoint = line[x];
                if (codePoint == ' ' || codePoint == 0 || !GlyphAtlas.hasGlyph(codePoint)) {
                    continue;
                }
                int glyphWidth = FontUtils.wcwidth(codePoint) * CHAR_WIDTH;
                int color = PackedColor.unpackForeground(colors[x], format);
                glyphs.computeIfAbsent(GlyphAtlas.page(codePoint), page -> new ArrayList<>())
                        .add(new Glyph(x, y, codePoint, glyphWidth, color));
            }
        }
        for (Map.Entry<ResourceLocation, List<Glyph>> page : glyphs.entrySet()) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.text(page.getKey()));
            for (Glyph glyph : page.getValue()) {
                float[] uv = GlyphAtlas.uv(glyph.codePoint(), glyph.width());
                float x0 = glyph.x() * CHAR_WIDTH;
                float y0 = glyph.y() * CHAR_HEIGHT;
                float x1 = x0 + glyph.width();
                float y1 = y0 + CHAR_HEIGHT;
                int r = (glyph.color() >> 16) & 0xFF;
                int g = (glyph.color() >> 8) & 0xFF;
                int b = glyph.color() & 0xFF;
                consumer.vertex(matrix, x0, y0, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[0], uv[1]).uv2(light)
                        .endVertex();
                consumer.vertex(matrix, x0, y1, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[0], uv[3]).uv2(light)
                        .endVertex();
                consumer.vertex(matrix, x1, y1, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[2], uv[3]).uv2(light)
                        .endVertex();
                consumer.vertex(matrix, x1, y0, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[2], uv[1]).uv2(light)
                        .endVertex();
            }
        }
    }

    /** Draws a line of text in one color, starting at the origin, like a single buffer row without backgrounds. */
    public static void renderText(PoseStack pose, MultiBufferSource buffers, String text, int color, int light) {
        Matrix4f matrix = pose.last().pose();
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        float x0 = 0;
        for (int i = 0; i < text.length();) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            int width = Math.max(0, FontUtils.wcwidth(codePoint)) * CHAR_WIDTH;
            if (codePoint != ' ' && width > 0 && GlyphAtlas.hasGlyph(codePoint)) {
                VertexConsumer consumer = buffers.getBuffer(RenderType.text(GlyphAtlas.page(codePoint)));
                float[] uv = GlyphAtlas.uv(codePoint, width);
                float x1 = x0 + width;
                consumer.vertex(matrix, x0, 0, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[0], uv[1]).uv2(light)
                        .endVertex();
                consumer.vertex(matrix, x0, CHAR_HEIGHT, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[0], uv[3])
                        .uv2(light).endVertex();
                consumer.vertex(matrix, x1, CHAR_HEIGHT, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[2], uv[3])
                        .uv2(light).endVertex();
                consumer.vertex(matrix, x1, 0, GLYPH_OFFSET).color(r, g, b, 255).uv(uv[2], uv[1]).uv2(light)
                        .endVertex();
            }
            x0 += width;
        }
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
