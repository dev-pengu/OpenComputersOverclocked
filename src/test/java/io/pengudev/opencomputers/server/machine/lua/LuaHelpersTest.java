package io.pengudev.opencomputers.server.machine.lua;

import io.pengudev.opencomputers.util.FontUtils;
import io.pengudev.opencomputers.util.GameTimeFormatter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LuaHelpersTest {

    private static final String EMOJI = new String(Character.toChars(0x1F600)); // Outside the BMP.

    @Test
    void unicodeWorksByCodePoint() {
        String s = "a" + EMOJI + "bc";

        assertEquals(4, LuaUnicode.length(s));
        assertEquals("cb" + EMOJI + "a", LuaUnicode.reverse(s));
        assertEquals(EMOJI + "b", LuaUnicode.sub(s, 2, 3));
        assertEquals("bc", LuaUnicode.sub(s, -2, null));
        assertEquals("", LuaUnicode.sub(s, 3, 2));
        assertEquals(s, LuaUnicode.sub(s, 0, 100));
        assertEquals("a" + EMOJI, LuaUnicode.character('a', 0x1F600));
    }

    @Test
    void widthsFollowWcwidth() {
        assertEquals(1, FontUtils.wcwidth('a'));
        assertEquals(2, FontUtils.wcwidth('漢'));
        assertTrue(LuaUnicode.isWide("漢字"));
        assertFalse(LuaUnicode.isWide("ab"));
        assertEquals(5, LuaUnicode.wlen("a漢字"));
    }

    @Test
    void wtruncKeepsWhatFitsBelowTheWidth() {
        assertEquals("ab", LuaUnicode.wtrunc("abcdef", 3));
        assertEquals("a", LuaUnicode.wtrunc("a漢字", 3), "a wide character that doesn't fit is dropped");
        assertEquals("abc", LuaUnicode.wtrunc("abc", 10), "short strings are kept");
    }

    @Test
    void dateFormatting() {
        GameTimeFormatter.DateTime time = GameTimeFormatter.parse(86400 * 365 + 3600 * 13 + 61);

        assertEquals(1971, time.year());
        assertEquals("1971-01-01 13:01:01", GameTimeFormatter.format("%Y-%m-%d %H:%M:%S", time));
        assertEquals("Fri Jan  1 13:01:01 1971", GameTimeFormatter.format("%c", time));
        assertEquals("01:01:01 PM 100%", GameTimeFormatter.format("%I:%M:%S %p 100%%", time));
        assertEquals("dropped:", GameTimeFormatter.format("dropped:%Q", time), "unknown specifiers are dropped");
    }

    @Test
    void mktimeIsTheInverseOfParse() {
        long timestamp = GameTimeFormatter.mktime(2020, 2, 29, 12, 30, 15);
        GameTimeFormatter.DateTime time = GameTimeFormatter.parse(timestamp);

        assertEquals(2020, time.year());
        assertEquals(2, time.month());
        assertEquals(29, time.day());
        assertEquals(12, time.hour());
        assertEquals(30, time.minute());
        assertEquals(15, time.second());
    }
}
