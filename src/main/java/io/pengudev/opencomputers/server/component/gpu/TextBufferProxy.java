package io.pengudev.opencomputers.server.component.gpu;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.internal.TextBuffer;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.TextBufferData;

/**
 * Implements the drawing part of {@link TextBuffer} on top of {@link TextBufferData}, for video memory and
 * screens. The {@code onBuffer...} hooks are called after changes, e.g. for screens to sync them to clients.
 */
public interface TextBufferProxy extends TextBuffer {

    TextBufferData data();

    default void onBufferPaletteChange(int index) {}

    default void onBufferColorChange() {}

    default void onBufferCopy(int col, int row, int w, int h, int tx, int ty) {}

    default void onBufferFill(int col, int row, int w, int h, int c) {}

    default void onBufferSet(int col, int row, String s, boolean vertical) {}

    @Override
    default int getWidth() {
        return data().width();
    }

    @Override
    default int getHeight() {
        return data().height();
    }

    @Override
    default boolean setColorDepth(ColorDepth depth) {
        if (depth.ordinal() > getMaximumColorDepth().ordinal()) {
            throw new IllegalArgumentException(ErrorMessage.UNSUPPORTED_DEPTH);
        }
        return data().setFormat(PackedColor.format(depth));
    }

    @Override
    default ColorDepth getColorDepth() {
        return data().format().depth();
    }

    @Override
    default void setPaletteColor(int index, int color) {
        if (!(data().format() instanceof PackedColor.MutablePaletteFormat palette)) {
            throw new IllegalStateException("palette not available");
        }
        palette.set(index, color);
        onBufferPaletteChange(index);
    }

    @Override
    default int getPaletteColor(int index) {
        if (!(data().format() instanceof PackedColor.MutablePaletteFormat palette)) {
            throw new IllegalStateException("palette not available");
        }
        return palette.get(index);
    }

    @Override
    default void setForegroundColor(int color) {
        setForegroundColor(color, false);
    }

    @Override
    default void setForegroundColor(int color, boolean isFromPalette) {
        PackedColor.Color value = new PackedColor.Color(color, isFromPalette);
        if (!data().foreground().equals(value)) {
            data().setForeground(value);
            onBufferColorChange();
        }
    }

    @Override
    default int getForegroundColor() {
        return data().foreground().value();
    }

    @Override
    default boolean isForegroundFromPalette() {
        return data().foreground().isPalette();
    }

    @Override
    default void setBackgroundColor(int color) {
        setBackgroundColor(color, false);
    }

    @Override
    default void setBackgroundColor(int color, boolean isFromPalette) {
        PackedColor.Color value = new PackedColor.Color(color, isFromPalette);
        if (!data().background().equals(value)) {
            data().setBackground(value);
            onBufferColorChange();
        }
    }

    @Override
    default int getBackgroundColor() {
        return data().background().value();
    }

    @Override
    default boolean isBackgroundFromPalette() {
        return data().background().isPalette();
    }

    @Override
    default void copy(int col, int row, int w, int h, int tx, int ty) {
        if (data().copy(col, row, w, h, tx, ty)) {
            onBufferCopy(col, row, w, h, tx, ty);
        }
    }

    @Override
    default void fill(int col, int row, int w, int h, int c) {
        if (data().fill(col, row, w, h, c)) {
            onBufferFill(col, row, w, h, c);
        }
    }

    @Override
    default void set(int col, int row, String s, boolean vertical) {
        int length = s.codePointCount(0, s.length());
        TextBufferData data = data();
        if (col >= data.width() || (col < 0 && -col >= length)) {
            return;
        }
        // Don't keep more of the string than fits, in particular so screens don't send too much to clients.
        int x = col;
        int y = row;
        String truncated;
        if (vertical) {
            if (row < 0) {
                y = 0;
                truncated = truncate(s, length, -row, data.height());
            } else {
                truncated = truncate(s, length, 0, data.height() - row);
            }
        } else {
            if (col < 0) {
                x = 0;
                truncated = truncate(s, length, -col, data.width());
            } else {
                truncated = truncate(s, length, 0, data.width() - col);
            }
        }
        if (data.set(x, y, truncated, vertical)) {
            onBufferSet(x, y, truncated, vertical);
        }
    }

    private static String truncate(String s, int length, int leftOffset, int maxWidth) {
        if (leftOffset >= length) {
            return "";
        }
        int from = s.offsetByCodePoints(0, leftOffset);
        int width = Math.min(length - leftOffset, maxWidth);
        if (width <= 0) {
            return "";
        }
        return s.substring(from, s.offsetByCodePoints(from, width));
    }

    @Override
    default int getCodePoint(int col, int row) {
        return data().get(col, row);
    }

    private short colorAt(int col, int row) {
        if (col < 0 || col >= getWidth() || row < 0 || row >= getHeight()) {
            throw new IndexOutOfBoundsException();
        }
        return data().color()[row][col];
    }

    @Override
    default int getForegroundColor(int col, int row) {
        short color = colorAt(col, row);
        return isForegroundFromPalette(col, row) ? PackedColor.extractForeground(color) :
                PackedColor.unpackForeground(color, data().format());
    }

    @Override
    default boolean isForegroundFromPalette(int col, int row) {
        return data().format().isFromPalette(PackedColor.extractForeground(colorAt(col, row)));
    }

    @Override
    default int getBackgroundColor(int col, int row) {
        short color = colorAt(col, row);
        return isBackgroundFromPalette(col, row) ? PackedColor.extractBackground(color) :
                PackedColor.unpackBackground(color, data().format());
    }

    @Override
    default boolean isBackgroundFromPalette(int col, int row) {
        return data().format().isFromPalette(PackedColor.extractBackground(colorAt(col, row)));
    }

    @Override
    default void rawSetText(int col, int row, int[][] text) {
        TextBufferData data = data();
        for (int y = Math.max(0, row); y < Math.min(row + text.length, data.height()); y++) {
            int[] line = text[y - row];
            int length = Math.min(line.length, data.width() - col);
            if (col >= 0 && length > 0) {
                System.arraycopy(line, 0, data.buffer()[y], col, length);
            }
        }
        data.markChanged();
    }

    @Override
    default void rawSetForeground(int col, int row, int[][] colors) {
        TextBufferData data = data();
        for (int y = Math.max(0, row); y < Math.min(row + colors.length, data.height()); y++) {
            int[] line = colors[y - row];
            for (int x = Math.max(0, col); x < Math.min(col + line.length, data.width()); x++) {
                int background = data.color()[y][x] & 0x00FF;
                int foreground = (data.format().deflate(new PackedColor.Color(line[x - col])) <<
                        PackedColor.FOREGROUND_SHIFT) & 0xFF00;
                data.color()[y][x] = (short) (foreground | background);
            }
        }
        data.markChanged();
    }

    @Override
    default void rawSetBackground(int col, int row, int[][] colors) {
        TextBufferData data = data();
        for (int y = Math.max(0, row); y < Math.min(row + colors.length, data.height()); y++) {
            int[] line = colors[y - row];
            for (int x = Math.max(0, col); x < Math.min(col + line.length, data.width()); x++) {
                int background = data.format().deflate(new PackedColor.Color(line[x - col])) & 0x00FF;
                int foreground = data.color()[y][x] & 0xFF00;
                data.color()[y][x] = (short) (foreground | background);
            }
        }
        data.markChanged();
    }
}
