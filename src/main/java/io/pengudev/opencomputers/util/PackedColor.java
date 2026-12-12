package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;

import net.minecraft.nbt.CompoundTag;

/**
 * Colors of text buffers, packed into a short per character: the foreground in the high byte, the background in the
 * low byte. What a byte means depends on the {@link ColorFormat} of the color depth.
 */
public final class PackedColor {

    public static final int FOREGROUND_SHIFT = 8;
    public static final int BACKGROUND_MASK = 0x000000FF;

    private PackedColor() {}

    /** A color: an RGB value, or an index into the palette. */
    public record Color(int value, boolean isPalette) {

        public Color(int value) {
            this(value, false);
        }
    }

    public static int bits(ColorDepth depth) {
        return switch (depth) {
            case OneBit -> 1;
            case FourBit -> 4;
            case EightBit -> 8;
        };
    }

    /** A new format for the depth. Palette formats are mutable, so each buffer gets its own. */
    public static ColorFormat format(ColorDepth depth) {
        return switch (depth) {
            case OneBit -> SingleBitFormat.INSTANCE;
            case FourBit -> new MutablePaletteFormat();
            case EightBit -> new HybridFormat();
        };
    }

    private static int red(int value) {
        return (value >>> 16) & 0xFF;
    }

    private static int green(int value) {
        return (value >>> 8) & 0xFF;
    }

    private static int blue(int value) {
        return value & 0xFF;
    }

    /** The perceived difference between two colors. */
    static double delta(int colorA, int colorB) {
        int dr = red(colorA) - red(colorB);
        int dg = green(colorA) - green(colorB);
        int db = blue(colorA) - blue(colorB);
        return 0.2126 * dr * dr + 0.7152 * dg * dg + 0.0722 * db * db;
    }

    public static short pack(Color foreground, Color background, ColorFormat format) {
        return (short) (((format.deflate(foreground) & 0xFF) << FOREGROUND_SHIFT) |
                (format.deflate(background) & 0xFF));
    }

    public static int extractForeground(short color) {
        return (color & 0xFFFF) >>> FOREGROUND_SHIFT;
    }

    public static int extractBackground(short color) {
        return color & BACKGROUND_MASK;
    }

    public static int unpackForeground(short color, ColorFormat format) {
        return format.inflate(extractForeground(color));
    }

    public static int unpackBackground(short color, ColorFormat format) {
        return format.inflate(extractBackground(color));
    }

    // ----------------------------------------------------------------------- //

    /** Converts between colors and their packed byte for a color depth. */
    public interface ColorFormat {

        ColorDepth depth();

        /** The RGB value of a packed byte. */
        int inflate(int value);

        /** The packed byte of a color. */
        byte deflate(Color value);

        /** Throws if the color can't be used with this format. */
        default void validate(Color value) {
            if (value.isPalette()) {
                throw new IllegalArgumentException("color palette not supported");
            }
        }

        default boolean isFromPalette(int value) {
            return false;
        }

        default void load(CompoundTag nbt) {}

        default void save(CompoundTag nbt) {}
    }

    /**
     * Monochrome: black or the foreground color. Buffers use white; clients draw them in their configured
     * monochrome color instead (see {@code TextBufferRenderer}).
     */
    public static final class SingleBitFormat implements ColorFormat {

        public static final SingleBitFormat INSTANCE = new SingleBitFormat(0xFFFFFF);

        private final int color;

        public SingleBitFormat(int color) {
            this.color = color;
        }

        public int color() {
            return color;
        }

        @Override
        public ColorDepth depth() {
            return ColorDepth.OneBit;
        }

        @Override
        public int inflate(int value) {
            return value == 0 ? 0x000000 : color;
        }

        @Override
        public byte deflate(Color value) {
            return (byte) (value.value() == 0 ? 0 : 1);
        }
    }

    /** The 16 color palette of tier 2, which programs can change. */
    public static class MutablePaletteFormat implements ColorFormat {

        protected final int[] palette = {
                0xFFFFFF, 0xFFCC33, 0xCC66CC, 0x6699FF,
                0xFFFF33, 0x33CC33, 0xFF6699, 0x333333,
                0xCCCCCC, 0x336699, 0x9933CC, 0x333399,
                0x663300, 0x336600, 0xFF3333, 0x000000 };

        @Override
        public ColorDepth depth() {
            return ColorDepth.FourBit;
        }

        public int paletteSize() {
            return palette.length;
        }

        /** The palette color; throws {@link ArrayIndexOutOfBoundsException} for invalid indices. */
        public int get(int index) {
            return palette[index];
        }

        public void set(int index, int value) {
            palette[index] = value;
        }

        @Override
        public int inflate(int value) {
            return palette[Math.max(0, Math.min(palette.length - 1, value))];
        }

        @Override
        public void validate(Color value) {
            if (value.isPalette() && (value.value() < 0 || value.value() >= palette.length)) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_PALETTE_INDEX);
            }
        }

        @Override
        public byte deflate(Color value) {
            if (value.isPalette()) {
                return (byte) (Math.max(0, value.value()) % palette.length);
            }
            int best = 0;
            double bestDelta = Double.MAX_VALUE;
            for (int i = 0; i < palette.length; i++) {
                double delta = delta(value.value(), palette[i]);
                if (delta < bestDelta) {
                    bestDelta = delta;
                    best = i;
                }
            }
            return (byte) best;
        }

        @Override
        public boolean isFromPalette(int value) {
            return true;
        }

        @Override
        public void load(CompoundTag nbt) {
            int[] loaded = nbt.getIntArray("palette");
            System.arraycopy(loaded, 0, palette, 0, Math.min(loaded.length, palette.length));
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putIntArray("palette", palette.clone());
        }
    }

    /**
     * Tier 3: a 16 color palette (gray scale by default) plus a fixed 240 color cube of 6 reds, 8 greens and 5
     * blues.
     */
    public static final class HybridFormat extends MutablePaletteFormat {

        private static final int REDS = 6;
        private static final int GREENS = 8;
        private static final int BLUES = 5;
        private static final int[] STATIC_PALETTE = new int[240];

        static {
            for (int index = 0; index < STATIC_PALETTE.length; index++) {
                int b = (int) ((index % BLUES) * 0xFF / (BLUES - 1.0) + 0.5);
                int g = (int) (((index / BLUES) % GREENS) * 0xFF / (GREENS - 1.0) + 0.5);
                int r = (int) (((index / BLUES / GREENS) % REDS) * 0xFF / (REDS - 1.0) + 0.5);
                STATIC_PALETTE[index] = (r << 16) | (g << 8) | b;
            }
        }

        public HybridFormat() {
            // Gray scale, excluding black and white, since those are in the color cube.
            for (int i = 0; i < palette.length; i++) {
                int shade = 0xFF * (i + 1) / (palette.length + 1);
                palette[i] = (shade << 16) | (shade << 8) | shade;
            }
        }

        @Override
        public ColorDepth depth() {
            return ColorDepth.EightBit;
        }

        @Override
        public int inflate(int value) {
            // Packed values are unsigned bytes; mask in case a signed byte gets passed.
            int unsigned = value & 0xFF;
            if (isFromPalette(unsigned)) {
                return super.inflate(unsigned);
            }
            return STATIC_PALETTE[(unsigned - palette.length) % STATIC_PALETTE.length];
        }

        @Override
        public byte deflate(Color value) {
            byte paletteIndex = super.deflate(value);
            if (value.isPalette()) {
                return paletteIndex;
            }
            int r = (int) (red(value.value()) * (REDS - 1.0) / 0xFF + 0.5);
            int g = (int) (green(value.value()) * (GREENS - 1.0) / 0xFF + 0.5);
            int b = (int) (blue(value.value()) * (BLUES - 1.0) / 0xFF + 0.5);
            byte deflated = (byte) (palette.length + r * GREENS * BLUES + g * BLUES + b);
            return delta(inflate(deflated & 0xFF), value.value()) < delta(inflate(paletteIndex & 0xFF), value.value()) ?
                    deflated : paletteIndex;
        }

        @Override
        public boolean isFromPalette(int value) {
            return value >= 0 && value < palette.length;
        }
    }
}
