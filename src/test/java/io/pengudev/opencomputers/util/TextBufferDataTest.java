package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextBufferDataTest {

    private static TextBufferData buffer(int width, int height) {
        return new TextBufferData(width, height, PackedColor.format(ColorDepth.EightBit));
    }

    private static String row(TextBufferData data, int y) {
        return data.lineToString(y);
    }

    @Test
    void startsBlank() {
        TextBufferData data = buffer(4, 2);

        assertEquals("    \n    ", data.toString());
    }

    @Test
    void setWritesHorizontallyAndVertically() {
        TextBufferData data = buffer(5, 3);

        assertTrue(data.set(1, 0, "abc", false));
        assertTrue(data.set(0, 0, "xyz", true));

        assertEquals("xabc ", row(data, 0));
        assertEquals("y    ", row(data, 1));
        assertEquals("z    ", row(data, 2));
        assertFalse(data.set(1, 0, "abc", false), "unchanged");
    }

    @Test
    void setClipsAtTheEdges() {
        TextBufferData data = buffer(3, 1);

        data.set(1, 0, "abcdef", false);

        assertEquals(" ab", row(data, 0));
        assertFalse(data.set(0, 5, "a", false), "rows outside do nothing");
    }

    @Test
    void wideCharactersTakeTwoCells() {
        TextBufferData data = buffer(4, 1);

        data.set(0, 0, "漢a", false);

        assertEquals('漢', data.get(0, 0));
        assertEquals(' ', data.get(1, 0));
        assertEquals('a', data.get(2, 0));
        data.set(3, 0, "字", false);
        assertEquals(' ', data.get(3, 0), "wide characters don't fit in the last column");
        data.set(1, 0, "b", false);
        assertEquals(' ', data.get(0, 0), "overwriting half of a wide character removes it");
    }

    @Test
    void fillClipsToTheBuffer() {
        TextBufferData data = buffer(4, 3);

        assertTrue(data.fill(-1, 1, 3, 5, '#'));

        assertEquals("    ", row(data, 0));
        assertEquals("##  ", row(data, 1));
        assertEquals("##  ", row(data, 2));
        assertFalse(data.fill(0, 0, 0, 3, '#'), "empty areas do nothing");
    }

    @Test
    void copyScrollsWithoutOverwritingTheSource() {
        TextBufferData data = buffer(3, 3);
        data.set(0, 0, "aaa", false);
        data.set(0, 1, "bbb", false);
        data.set(0, 2, "ccc", false);

        // Scroll up by one, like a terminal.
        assertTrue(data.copy(0, 1, 3, 2, 0, -1));

        assertEquals("bbb", row(data, 0));
        assertEquals("ccc", row(data, 1));
        assertEquals("ccc", row(data, 2));

        // And sideways to the right, overlapping.
        data.set(0, 0, "abc", false);
        data.copy(0, 0, 2, 1, 1, 0);
        assertEquals("aab", row(data, 0));
    }

    @Test
    void resizingKeepsWhatFits() {
        TextBufferData data = buffer(3, 2);
        data.set(0, 0, "abc", false);
        data.set(0, 1, "def", false);

        assertTrue(data.setSize(2, 3));

        assertEquals("ab\nde\n  ", data.toString());
        assertFalse(data.setSize(2, 3));
    }

    @Test
    void colorsAreConvertedWhenTheDepthChanges() {
        TextBufferData data = buffer(1, 1);
        data.setForeground(new PackedColor.Color(0xFF0000));
        data.set(0, 0, "x", false);

        data.setFormat(PackedColor.format(ColorDepth.OneBit));

        assertEquals(0xFFFFFF, PackedColor.unpackForeground(data.color()[0][0], data.format()));
        assertEquals(0x000000, PackedColor.unpackBackground(data.color()[0][0], data.format()));
    }

    @Test
    void rawCopyCopiesBetweenBuffers() {
        TextBufferData src = buffer(3, 1);
        src.set(0, 0, "xyz", false);
        TextBufferData dst = buffer(4, 2);

        assertTrue(dst.rawCopy(2, 2, 2, 1, src, 2, 1));

        assertEquals("    ", row(dst, 0));
        assertEquals(" yz ", row(dst, 1));
    }

    @Test
    void savesAndLoads() {
        TextBufferData data = buffer(5, 2);
        data.setForeground(new PackedColor.Color(3, true));
        data.setBackground(new PackedColor.Color(0x00FF00));
        data.set(0, 1, "hi 漢", false);
        CompoundTag nbt = new CompoundTag();
        data.save(nbt);

        TextBufferData loaded = new TextBufferData(1, 1, PackedColor.SingleBitFormat.INSTANCE);
        loaded.load(nbt);

        assertEquals(data.toString(), loaded.toString());
        assertEquals(ColorDepth.EightBit, loaded.format().depth());
        assertEquals(data.foreground(), loaded.foreground());
        assertEquals(data.background(), loaded.background());
        assertEquals(data.color()[1][0], loaded.color()[1][0]);
    }

    // Renderers cache a buffer's vertices until its version changes: a change that doesn't bump it leaves screens
    // showing old contents, and a bump without a change rebuilds them for nothing.

    @Test
    void changesBumpTheVersion() {
        TextBufferData data = buffer(4, 2);

        assertBumps(data, () -> data.set(0, 0, "ab", false));
        assertBumps(data, () -> data.fill(0, 0, 2, 1, 'x'));
        assertBumps(data, () -> data.copy(0, 0, 2, 1, 0, 1));
        assertBumps(data, () -> data.setSize(5, 3));
        assertBumps(data, () -> data.setFormat(PackedColor.format(ColorDepth.FourBit)));
        assertBumps(data, () -> data.rawCopy(1, 1, 2, 1, buffer(2, 1), 1, 1));
        assertBumps(data, data::markChanged);

        CompoundTag nbt = new CompoundTag();
        buffer(2, 2).save(nbt);
        assertBumps(data, () -> data.load(nbt));
    }

    @Test
    void noChangeKeepsTheVersion() {
        TextBufferData data = buffer(4, 2);
        data.set(0, 0, "ab", false);
        data.fill(0, 1, 4, 1, 'x');

        assertKeeps(data, () -> data.set(0, 0, "ab", false));
        assertKeeps(data, () -> data.fill(0, 1, 4, 1, 'x'));
        assertKeeps(data, () -> data.setSize(4, 2));
        assertKeeps(data, () -> data.setFormat(PackedColor.format(ColorDepth.EightBit)));
        // Only affect later writes, not what's shown.
        assertKeeps(data, () -> data.setForeground(new PackedColor.Color(0xFF0000)));
        assertKeeps(data, () -> data.setBackground(new PackedColor.Color(0x00FF00)));
        assertKeeps(data, () -> data.toString());
    }

    private static void assertBumps(TextBufferData data, Runnable change) {
        int before = data.version();
        change.run();
        assertNotEquals(before, data.version());
    }

    private static void assertKeeps(TextBufferData data, Runnable noChange) {
        int before = data.version();
        noChange.run();
        assertEquals(before, data.version());
    }
}
