package io.pengudev.opencomputers.server.machine.lua;

import io.pengudev.opencomputers.util.FontUtils;

/**
 * The logic of the {@code unicode} library, shared by the Lua architectures. Strings are handled by code point, so
 * characters outside the Basic Multilingual Plane count as one character.
 */
public final class LuaUnicode {

    private LuaUnicode() {}

    public static String character(int... codePoints) {
        StringBuilder builder = new StringBuilder();
        for (int codePoint : codePoints) {
            builder.appendCodePoint(codePoint);
        }
        return builder.toString();
    }

    public static int length(String s) {
        return s.codePointCount(0, s.length());
    }

    public static String reverse(String s) {
        return new StringBuilder(s).reverse().toString(); // StringBuilder keeps surrogate pairs intact.
    }

    /** Like Lua's {@code string.sub}, by code point: 1-based, inclusive, negative indices count from the end. */
    public static String sub(String s, int i, Integer j) {
        int length = length(s);
        int start;
        if (i < 0) {
            start = s.offsetByCodePoints(s.length(), Math.max(i, -length));
        } else if (i == 0) {
            start = 0;
        } else {
            start = s.offsetByCodePoints(0, Math.min(i - 1, length));
        }
        int end;
        if (j == null) {
            end = s.length();
        } else if (j < 0) {
            end = s.offsetByCodePoints(s.length(), Math.max(j + 1, -length));
        } else {
            end = s.offsetByCodePoints(0, Math.min(j, length));
        }
        return end <= start ? "" : s.substring(start, end);
    }

    public static boolean isWide(String s) {
        return !s.isEmpty() && FontUtils.wcwidth(s.codePointAt(0)) > 1;
    }

    public static int charWidth(String s) {
        return s.isEmpty() ? 1 : FontUtils.wcwidth(s.codePointAt(0));
    }

    /** The number of columns the string takes on a screen. */
    public static int wlen(String s) {
        return s.codePoints().map(c -> Math.max(1, FontUtils.wcwidth(c))).sum();
    }

    /** The longest prefix of the string that fits in fewer than {@code count} columns. */
    public static String wtrunc(String s, int count) {
        int width = 0;
        int end = 0;
        while (width < count && end < s.length()) {
            width += Math.max(1, FontUtils.wcwidth(s.codePointAt(end)));
            end = s.offsetByCodePoints(end, 1);
        }
        if (width < count) {
            return s; // The original threw here when running past the end of the string.
        }
        int cut = end - Character.charCount(s.codePointBefore(end));
        return cut > 0 ? s.substring(0, cut) : "";
    }
}
