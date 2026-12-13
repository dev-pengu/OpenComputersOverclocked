package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The resolutions and color depths of the three tiers of screens and graphics cards. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScreenTiers {

    private static final int[][] RESOLUTIONS = { { 50, 16 }, { 80, 25 }, { 160, 50 } };
    private static final ColorDepth[] DEPTHS = { ColorDepth.OneBit, ColorDepth.FourBit, ColorDepth.EightBit };

    private static int clamp(int tier) {
        return Math.max(0, Math.min(RESOLUTIONS.length - 1, tier));
    }

    public static int maxWidth(int tier) {
        return RESOLUTIONS[clamp(tier)][0];
    }

    public static int maxHeight(int tier) {
        return RESOLUTIONS[clamp(tier)][1];
    }

    public static ColorDepth maxDepth(int tier) {
        return DEPTHS[clamp(tier)];
    }

    /** The largest width or height of any tier, which buffers are limited to when loading. */
    public static int maxDimension() {
        return Math.max(RESOLUTIONS[RESOLUTIONS.length - 1][0], RESOLUTIONS[RESOLUTIONS.length - 1][1]);
    }

    /** The number of characters on a tier 1 screen, which energy costs of drawing are relative to. */
    public static int basicScreenPixels() {
        return RESOLUTIONS[0][0] * RESOLUTIONS[0][1];
    }
}
