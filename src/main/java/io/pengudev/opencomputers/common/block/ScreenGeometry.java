package io.pengudev.opencomputers.common.block;

import org.jetbrains.annotations.Nullable;

/**
 * Where a screen's text is on its face: inside the border of the screen's texture, scaled to fit while keeping its
 * aspect ratio, and centered. Positions are in blocks, from the top left of the face. Shared by rendering and
 * touching screens, so touches hit the characters drawn there.
 */
public record ScreenGeometry(float scale, float left, float top, int columns, int rows) {

    /** The width of the screen's border on its front, in blocks. */
    public static final float BORDER = 2.25f / 16;

    /** The size of a character, in pixels of the font. */
    public static final int CHAR_WIDTH = 8;
    public static final int CHAR_HEIGHT = 16;

    /** The geometry of a screen of the size in blocks, showing the number of columns and rows. */
    public static ScreenGeometry of(int width, int height, int columns, int rows) {
        float textWidth = columns * CHAR_WIDTH;
        float textHeight = rows * CHAR_HEIGHT;
        float innerWidth = width - 2 * BORDER;
        float innerHeight = height - 2 * BORDER;
        float scale = Math.min(innerWidth / textWidth, innerHeight / textHeight);
        return new ScreenGeometry(scale,
                BORDER + (innerWidth - textWidth * scale) / 2,
                BORDER + (innerHeight - textHeight * scale) / 2,
                columns, rows);
    }

    /**
     * The position in the buffer, in characters, of a point on the face, or null if it's not on the text.
     */
    public double @Nullable [] toBuffer(double fromLeft, double fromTop) {
        double x = (fromLeft - left) / (CHAR_WIDTH * scale);
        double y = (fromTop - top) / (CHAR_HEIGHT * scale);
        if (x < 0 || y < 0 || x >= columns || y >= rows) {
            return null;
        }
        return new double[] { x, y };
    }
}
