package io.pengudev.opencomputers.common.hologram;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HologramVolumeTest {

    @Test
    void setAndGetValues() {
        HologramVolume volume = new HologramVolume();
        volume.set(1, 31, 2, 3);
        volume.set(1, 0, 2, 2);
        volume.set(47, 5, 47, 1);
        assertEquals(3, volume.get(1, 31, 2));
        assertEquals(2, volume.get(1, 0, 2));
        assertEquals(1, volume.get(47, 5, 47));
        assertEquals(0, volume.get(1, 1, 2));
        volume.set(1, 31, 2, 0);
        assertEquals(0, volume.get(1, 31, 2));
    }

    @Test
    void countsLitColumns() {
        HologramVolume volume = new HologramVolume();
        volume.set(0, 0, 0, 1);
        volume.set(0, 5, 0, 2);
        volume.set(3, 0, 0, 1);
        assertEquals(2.0 / HologramVolume.COLUMNS, volume.litRatio());
        volume.set(0, 0, 0, 0);
        volume.set(0, 5, 0, 0);
        assertEquals(1.0 / HologramVolume.COLUMNS, volume.litRatio());
        volume.clear();
        assertEquals(0, volume.litRatio());
    }

    @Test
    void fillsMasks() {
        HologramVolume volume = new HologramVolume();
        int column = HologramVolume.column(4, 5);
        volume.fill(column, 0xFFFFFFFF, 3);
        assertEquals(-1, volume.solid(column));
        volume.fill(column, 0x0000FFFF, 0);
        assertEquals(0xFFFF0000, volume.solid(column));
        assertEquals(3, volume.get(4, 31, 5));
    }

    @Test
    void tracksDirtyColumnsOnlyOnChange() {
        HologramVolume volume = new HologramVolume();
        volume.set(2, 2, 2, 1);
        assertEquals(1, volume.dirty().cardinality());
        volume.clearDirty();
        volume.set(2, 2, 2, 1);
        assertTrue(volume.dirty().isEmpty());
        volume.clear();
        assertEquals(HologramVolume.COLUMNS, volume.dirty().cardinality());
    }

    @Test
    void roundTripsThroughArrays() {
        HologramVolume volume = new HologramVolume();
        volume.set(10, 20, 30, 2);
        volume.set(11, 0, 30, 3);
        HologramVolume copy = new HologramVolume();
        copy.load(volume.toArray());
        assertEquals(2, copy.get(10, 20, 30));
        assertEquals(3, copy.get(11, 0, 30));
        assertEquals(volume.litRatio(), copy.litRatio());
    }
}
