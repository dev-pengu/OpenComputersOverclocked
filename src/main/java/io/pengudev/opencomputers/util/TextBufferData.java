package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Arrays;
import java.util.PrimitiveIterator;

/**
 * The characters and colors of a text buffer (screens and video memory), as code points and packed colors per
 * cell. Wide characters take up their cell and the following one, which holds a space.
 * <p>
 * Positions are zero-based. Not thread safe: users synchronize.
 */
public final class TextBufferData {

    private int width;
    private int height;
    private PackedColor.ColorFormat format;
    private PackedColor.Color foreground = new PackedColor.Color(0xFFFFFF);
    private PackedColor.Color background = new PackedColor.Color(0x000000);
    private short packed;

    private int[][] buffer;
    private short[][] color;
    private int version;

    public TextBufferData(int width, int height, PackedColor.ColorFormat format) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.format = format;
        this.packed = PackedColor.pack(foreground, background, format);
        this.buffer = newBuffer(this.width, this.height);
        this.color = newColor(this.width, this.height, packed);
    }

    private static int[][] newBuffer(int width, int height) {
        int[][] result = new int[height][width];
        for (int[] line : result) {
            Arrays.fill(line, ' ');
        }
        return result;
    }

    private static short[][] newColor(int width, int height, short packed) {
        short[][] result = new short[height][width];
        for (short[] line : result) {
            Arrays.fill(line, packed);
        }
        return result;
    }

    /** Changes whenever the characters, colors, size or format change. */
    public int version() {
        return version;
    }

    /**
     * Marks the buffer as changed. The changing methods of this class call this themselves; it's for code that
     * writes {@link #buffer()} or {@link #color()} directly, or changes the palette of the format.
     */
    public void markChanged() {
        version++;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** The code points, by row then column. Exposed for raw access by buffers. */
    public int[][] buffer() {
        return buffer;
    }

    /** The packed colors, by row then column. Exposed for raw access by buffers. */
    public short[][] color() {
        return color;
    }

    public PackedColor.Color foreground() {
        return foreground;
    }

    public void setForeground(PackedColor.Color value) {
        format.validate(value);
        foreground = value;
        packed = PackedColor.pack(foreground, background, format);
    }

    public PackedColor.Color background() {
        return background;
    }

    public void setBackground(PackedColor.Color value) {
        format.validate(value);
        background = value;
        packed = PackedColor.pack(foreground, background, format);
    }

    public PackedColor.ColorFormat format() {
        return format;
    }

    /** Changes the format, converting all colors. Returns true if the depth changed. */
    public boolean setFormat(PackedColor.ColorFormat value) {
        if (format.depth() == value.depth()) {
            return false;
        }
        for (short[] rowColor : color) {
            for (int col = 0; col < width; col++) {
                rowColor[col] = convert(rowColor[col], format, value);
            }
        }
        format = value;
        packed = PackedColor.pack(foreground, background, format);
        markChanged();
        return true;
    }

    private static short convert(short packed, PackedColor.ColorFormat from, PackedColor.ColorFormat to) {
        PackedColor.Color fg = new PackedColor.Color(PackedColor.unpackForeground(packed, from));
        PackedColor.Color bg = new PackedColor.Color(PackedColor.unpackBackground(packed, from));
        return PackedColor.pack(fg, bg, to);
    }

    /**
     * Resizes the buffer, keeping what's still inside it. Sizes are at least one. Returns true if the size changed.
     */
    public boolean setSize(int newWidth, int newHeight) {
        int w = Math.max(newWidth, 1);
        int h = Math.max(newHeight, 1);
        if (width == w && height == h) {
            return false;
        }
        int[][] newBuffer = newBuffer(w, h);
        short[][] newColor = newColor(w, h, packed);
        for (int y = 0; y < Math.min(h, height); y++) {
            System.arraycopy(buffer[y], 0, newBuffer[y], 0, Math.min(w, width));
            System.arraycopy(color[y], 0, newColor[y], 0, Math.min(w, width));
        }
        buffer = newBuffer;
        color = newColor;
        width = w;
        height = h;
        markChanged();
        return true;
    }

    /** The code point at the position; throws {@link IndexOutOfBoundsException} outside the buffer. */
    public int get(int col, int row) {
        if (col < 0 || col >= width || row < 0 || row >= height) {
            throw new IndexOutOfBoundsException();
        }
        return buffer[row][col];
    }

    /** Writes the string with the current colors. Returns true if anything changed. */
    public boolean set(int col, int row, String s, boolean vertical) {
        int length = s.codePointCount(0, s.length());
        boolean changed = false;
        if (vertical) {
            if (col < 0 || col >= width) {
                return false;
            }
            int cx = 0;
            for (int y = row; y < Math.min(row + length, height); y++) {
                if (y >= 0) {
                    int c = s.codePointAt(cx);
                    changed |= buffer[y][col] != c || color[y][col] != packed;
                    setChar(buffer[y], color[y], col, c);
                    cx = s.offsetByCodePoints(cx, 1);
                }
            }
        } else {
            if (row < 0 || row >= height) {
                return false;
            }
            int[] line = buffer[row];
            short[] lineColor = color[row];
            int bx = Math.max(col, 0);
            int cx = 0;
            int count = Math.min(col + length, width) - bx;
            for (int i = 0; i < count && bx < line.length; i++) {
                int c = s.codePointAt(cx);
                changed |= line[bx] != c || lineColor[bx] != packed;
                setChar(line, lineColor, bx, c);
                bx += Math.max(1, FontUtils.wcwidth(c));
                cx = s.offsetByCodePoints(cx, 1);
            }
        }
        if (changed) {
            markChanged();
        }
        return changed;
    }

    /** Fills an area with the character, in the current colors. Returns true if anything changed. */
    public boolean fill(int col, int row, int w, int h, int c) {
        if (w <= 0 || h <= 0) {
            return false;
        }
        if (col + w < 0 || row + h < 0 || col >= width || row >= height) {
            return false;
        }
        boolean changed = false;
        int step = Math.max(1, FontUtils.wcwidth(c));
        for (int y = Math.max(row, 0); y < Math.min(row + h, height); y++) {
            int[] line = buffer[y];
            short[] lineColor = color[y];
            for (int x = Math.max(col, 0); x < Math.min(col + w, width); x += step) {
                changed |= line[x] != c || lineColor[x] != packed;
                setChar(line, lineColor, x, c);
            }
        }
        if (changed) {
            markChanged();
        }
        return changed;
    }

    /** Copies an area by the translation. Returns true if anything changed. */
    public boolean copy(int col, int row, int w, int h, int tx, int ty) {
        if (w <= 0 || h <= 0 || (tx == 0 && ty == 0)) {
            return false;
        }
        // Loop over the target rectangle, starting from the side away from the source rectangle, so we don't
        // overwrite anything we still need to copy.
        int dxRight = Math.max(0, Math.min(width - 1, col + tx + w - 1));
        int dxLeft = Math.max(0, Math.min(width, col + tx));
        int dx0 = tx > 0 ? dxRight : dxLeft;
        int dx1 = tx > 0 ? dxLeft : dxRight;
        int leftEdge = Math.min(dx0, dx1) - 1;
        if (leftEdge >= width - 1) {
            return false;
        }
        int dyBottom = Math.max(0, Math.min(height - 1, row + ty + h - 1));
        int dyTop = Math.max(0, Math.min(height, row + ty));
        int dy0 = ty > 0 ? dyBottom : dyTop;
        int dy1 = ty > 0 ? dyTop : dyBottom;
        int sx = tx > 0 ? -1 : 1;
        int sy = ty > 0 ? -1 : 1;

        boolean changed = false;
        for (int ny = dy0; sy > 0 ? ny <= dy1 : ny >= dy1; ny += sy) {
            int oy = ny - ty;
            if (oy < 0 || oy >= height || ny >= height) {
                continue;
            }
            int[] nl = buffer[ny];
            short[] nc = color[ny];
            int[] ol = buffer[oy];
            short[] oc = color[oy];
            for (int nx = dx0; sx > 0 ? nx <= dx1 : nx >= dx1; nx += sx) {
                int ox = nx - tx;
                if (ox < 0 || ox >= width || nx >= width) {
                    continue;
                }
                changed |= nl[nx] != ol[ox] || nc[nx] != oc[ox];
                nl[nx] = ol[ox];
                nc[nx] = oc[ox];
                for (int offset = 1; offset < FontUtils.wcwidth(nl[nx]) && nx + offset < width; offset++) {
                    nl[nx + offset] = ' ';
                    nc[nx + offset] = oc[ox];
                }
            }
            // Wide characters along the left edge of the target rectangle would be cut in half: clear them, but
            // keep their color.
            if (leftEdge >= 0 && FontUtils.wcwidth(nl[leftEdge]) > 1) {
                nl[leftEdge] = ' ';
                changed = true;
            }
        }
        if (changed) {
            markChanged();
        }
        return changed;
    }

    /**
     * Copies an area of another buffer into this one, converting colors if the depths differ. Positions are
     * one-based; the area must be inside both buffers. Returns true if anything changed.
     */
    public boolean rawCopy(int col, int row, int w, int h, TextBufferData src, int fromCol, int fromRow) {
        boolean changed = false;
        for (int yOffset = 0; yOffset < h; yOffset++) {
            int[] dstChars = buffer[row - 1 + yOffset];
            short[] dstColors = color[row - 1 + yOffset];
            for (int xOffset = 0; xOffset < w; xOffset++) {
                int srcChar = src.buffer[fromRow + yOffset - 1][fromCol + xOffset - 1];
                short srcColor = src.color[fromRow + yOffset - 1][fromCol + xOffset - 1];
                if (format.depth() != src.format.depth()) {
                    srcColor = convert(srcColor, src.format, format);
                }
                int x = col - 1 + xOffset;
                if (srcChar != dstChars[x] || srcColor != dstColors[x]) {
                    changed = true;
                    dstChars[x] = srcChar;
                    dstColors[x] = srcColor;
                }
            }
        }
        if (changed) {
            markChanged();
        }
        return changed;
    }

    private void setChar(int[] line, short[] lineColor, int x, int c) {
        int charWidth = FontUtils.wcwidth(c);
        if (charWidth > 1 && x >= line.length - 1) {
            // Wide characters don't fit in the right-most column.
            return;
        }
        line[x] = c;
        lineColor[x] = packed;
        for (int x1 = x + 1; x1 < x + charWidth; x1++) {
            line[x1] = ' ';
            lineColor[x1] = packed;
        }
        if (x > 0 && FontUtils.wcwidth(line[x - 1]) > 1) {
            // Remove a wide character this one overwrote half of, but keep its color.
            line[x - 1] = ' ';
        }
    }

    // ----------------------------------------------------------------------- //

    public void load(CompoundTag nbt) {
        int max = ScreenTiers.maxDimension();
        int w = Math.max(1, Math.min(max, nbt.getInt("width")));
        int h = Math.max(1, Math.min(max, nbt.getInt("height")));
        setSize(w, h);

        ListTag lines = nbt.getList("buffer", Tag.TAG_STRING);
        for (int i = 0; i < Math.min(h, lines.size()); i++) {
            PrimitiveIterator.OfInt codePoints = lines.getString(i).codePoints().iterator();
            for (int j = 0; j < buffer[i].length && codePoints.hasNext(); j++) {
                buffer[i][j] = codePoints.nextInt();
            }
        }

        ColorDepth[] depths = ColorDepth.values();
        format = PackedColor.format(depths[Math.max(0, Math.min(depths.length - 1, nbt.getInt("depth")))]);
        format.load(nbt);
        foreground = new PackedColor.Color(nbt.getInt("foreground"), nbt.getBoolean("foregroundIsPalette"));
        background = new PackedColor.Color(nbt.getInt("background"), nbt.getBoolean("backgroundIsPalette"));
        try {
            format.validate(foreground);
            format.validate(background);
        } catch (IllegalArgumentException e) {
            foreground = new PackedColor.Color(0xFFFFFF);
            background = new PackedColor.Color(0x000000);
        }
        packed = PackedColor.pack(foreground, background, format);

        // Two bytes per cell, row by row.
        byte[] colors = nbt.getByteArray("colors");
        if (colors.length == w * h * 2) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = (y * w + x) * 2;
                    color[y][x] = (short) (((colors[i] & 0xFF) << 8) | (colors[i + 1] & 0xFF));
                }
            }
        }
        markChanged();
    }

    public void save(CompoundTag nbt) {
        nbt.putInt("width", width);
        nbt.putInt("height", height);
        ListTag lines = new ListTag();
        for (int y = 0; y < height; y++) {
            lines.add(StringTag.valueOf(lineToString(y)));
        }
        nbt.put("buffer", lines);
        nbt.putInt("depth", format.depth().ordinal());
        format.save(nbt);
        nbt.putInt("foreground", foreground.value());
        nbt.putBoolean("foregroundIsPalette", foreground.isPalette());
        nbt.putInt("background", background.value());
        nbt.putBoolean("backgroundIsPalette", background.isPalette());
        byte[] colors = new byte[width * height * 2];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = (y * width + x) * 2;
                colors[i] = (byte) (color[y][x] >>> 8);
                colors[i + 1] = (byte) color[y][x];
            }
        }
        nbt.putByteArray("colors", colors);
    }

    public String lineToString(int y) {
        StringBuilder result = new StringBuilder();
        for (int x = 0; x < width; x++) {
            result.appendCodePoint(buffer[y][x]);
        }
        return result.toString();
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        for (int y = 0; y < height; y++) {
            if (y > 0) {
                result.append('\n');
            }
            result.append(lineToString(y));
        }
        return result.toString();
    }
}
