package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PackedColorTest {

    @Test
    void packsForegroundAndBackground() {
        PackedColor.ColorFormat format = PackedColor.format(ColorDepth.FourBit);

        short packed = PackedColor.pack(new PackedColor.Color(0xFFFFFF), new PackedColor.Color(0x000000), format);

        assertEquals(0, PackedColor.extractForeground(packed), "white is palette index 0");
        assertEquals(15, PackedColor.extractBackground(packed), "black is palette index 15");
        assertEquals(0xFFFFFF, PackedColor.unpackForeground(packed, format));
    }

    @Test
    void monochromeIsBlackOrWhite() {
        PackedColor.ColorFormat format = PackedColor.format(ColorDepth.OneBit);

        assertEquals(0xFFFFFF, format.inflate(format.deflate(new PackedColor.Color(0x123456))));
        assertEquals(0x000000, format.inflate(format.deflate(new PackedColor.Color(0))));
        assertThrows(IllegalArgumentException.class, () -> format.validate(new PackedColor.Color(1, true)));
    }

    @Test
    void palettesPickTheNearestColor() {
        PackedColor.ColorFormat format = PackedColor.format(ColorDepth.FourBit);

        assertEquals(0xFF3333, format.inflate(format.deflate(new PackedColor.Color(0xEE2222))));
        assertThrows(IllegalArgumentException.class, () -> format.validate(new PackedColor.Color(16, true)));
    }

    @Test
    void eightBitHasAColorCube() {
        PackedColor.ColorFormat format = PackedColor.format(ColorDepth.EightBit);

        // Pure colors are in the cube exactly.
        assertEquals(0xFF0000, format.inflate(format.deflate(new PackedColor.Color(0xFF0000))) & 0xFFFFFF);
        assertEquals(0x0000FF, format.inflate(format.deflate(new PackedColor.Color(0x0000FF))));
        assertFalse(format.isFromPalette(format.deflate(new PackedColor.Color(0xFF0000)) & 0xFF));
        assertTrue(format.isFromPalette(format.deflate(new PackedColor.Color(4, true)) & 0xFF));
    }

    @Test
    void palettesAreMutablePerBuffer() {
        PackedColor.MutablePaletteFormat a = (PackedColor.MutablePaletteFormat) PackedColor.format(ColorDepth.FourBit);
        PackedColor.MutablePaletteFormat b = (PackedColor.MutablePaletteFormat) PackedColor.format(ColorDepth.FourBit);

        a.set(0, 0x123456);

        assertEquals(0x123456, a.get(0));
        assertEquals(0xFFFFFF, b.get(0));
    }
}
