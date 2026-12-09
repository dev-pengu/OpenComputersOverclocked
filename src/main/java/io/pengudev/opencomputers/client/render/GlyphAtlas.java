package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * The glyphs of {@code font.hex} (GNU Unifont format: 8x16 or 16x16 pixels per glyph), in textures of 256 code
 * points each, created when first needed. Each glyph has a 16x16 cell; narrow glyphs use its left half.
 */
public final class GlyphAtlas {

    public static final int GLYPH_HEIGHT = 16;
    public static final int NARROW_WIDTH = 8;

    private static final String FONT = "/assets/" + Constants.MOD_ID + "/font.hex";
    private static final int CELLS = 16;
    private static final int SIZE = CELLS * GLYPH_HEIGHT;

    private static Map<Integer, String> glyphs;
    private static final Map<Integer, ResourceLocation> PAGES = new HashMap<>();

    private GlyphAtlas() {}

    private static synchronized Map<Integer, String> glyphs() {
        if (glyphs == null) {
            glyphs = new HashMap<>();
            InputStream font = GlyphAtlas.class.getResourceAsStream(FONT);
            if (font == null) {
                OpenComputers.log().error("Font {} not found: screens will show no text.", FONT);
                return glyphs;
            }
            try (BufferedReader input = new BufferedReader(new InputStreamReader(font, StandardCharsets.UTF_8))) {
                String line;
                while ((line = input.readLine()) != null) {
                    int separator = line.indexOf(':');
                    if (separator > 0) {
                        glyphs.put(Integer.parseInt(line.substring(0, separator), 16),
                                line.substring(separator + 1));
                    }
                }
            } catch (IOException | RuntimeException e) {
                OpenComputers.log().error("Failed loading font {}.", FONT, e);
            }
        }
        return glyphs;
    }

    /** Loads the font in the background, so the first screen drawn doesn't stall the game. */
    public static void preload() {
        Thread thread = new Thread(GlyphAtlas::glyphs, "OpenComputers font loader");
        thread.setDaemon(true);
        thread.start();
    }

    /** Whether there's a glyph for the code point. */
    public static boolean hasGlyph(int codePoint) {
        return glyphs().containsKey(codePoint);
    }

    /** The number of the texture with the glyph of the code point. */
    public static int pageOf(int codePoint) {
        return codePoint >> 8;
    }

    /** The texture with the glyph of the code point. */
    public static ResourceLocation page(int codePoint) {
        return pageTexture(pageOf(codePoint));
    }

    /** The texture with the page's glyphs, by its number. */
    public static ResourceLocation pageTexture(int page) {
        return PAGES.computeIfAbsent(page, GlyphAtlas::createPage);
    }

    /** The left texture coordinate of the code point's cell. */
    public static float u0(int codePoint) {
        return ((codePoint & 0xFF) % CELLS) * GLYPH_HEIGHT / (float) SIZE;
    }

    /** The top texture coordinate of the code point's cell. */
    public static float v0(int codePoint) {
        return ((codePoint & 0xFF) / CELLS) * GLYPH_HEIGHT / (float) SIZE;
    }

    /** The right texture coordinate of a glyph of the width in pixels. */
    public static float u1(int codePoint, int width) {
        return u0(codePoint) + width / (float) SIZE;
    }

    /** The bottom texture coordinate of the code point's cell. */
    public static float v1(int codePoint) {
        return v0(codePoint) + GLYPH_HEIGHT / (float) SIZE;
    }

    private static ResourceLocation createPage(int page) {
        NativeImage image = new NativeImage(SIZE, SIZE, true);
        for (int index = 0; index < 256; index++) {
            String hex = glyphs().get((page << 8) | index);
            if (hex == null) {
                continue;
            }
            int width = hex.length() / 4; // 32 digits for 8x16, 64 for 16x16.
            int digitsPerRow = width / 4;
            int x0 = (index % CELLS) * GLYPH_HEIGHT;
            int y0 = (index / CELLS) * GLYPH_HEIGHT;
            for (int row = 0; row < GLYPH_HEIGHT; row++) {
                int bits = Integer.parseInt(hex.substring(row * digitsPerRow, (row + 1) * digitsPerRow), 16);
                for (int col = 0; col < width; col++) {
                    boolean set = (bits & (1 << (width - 1 - col))) != 0;
                    image.setPixelRGBA(x0 + col, y0 + row, set ? 0xFFFFFFFF : 0);
                }
            }
        }
        ResourceLocation location = Constants.resource("font/page_" + page);
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
        return location;
    }
}
