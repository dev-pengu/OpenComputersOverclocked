package io.pengudev.opencomputers.common.hologram;

import java.util.Arrays;
import java.util.BitSet;

/**
 * The voxels of a hologram: {@link #WIDTH} by {@link #WIDTH} columns of {@link #HEIGHT} voxels, each a value from 0
 * (empty) to 3 (a palette index plus one). A column is two ints, one per bit of the value, with a bit per voxel, so
 * whole columns are read and written at once and the renderer can find faces with bit operations.
 * <p>
 * The layout, as saved and sent: the low bits of all columns, then their high bits, columns by {@code x + z * WIDTH}.
 * <p>
 * It keeps count of the lit columns, for the energy cost, and which columns changed since they were last sent.
 * Not thread safe; the projector synchronizes on itself.
 */
public final class HologramVolume {

    public static final int WIDTH = 3 * 16;
    public static final int HEIGHT = 2 * 16;
    public static final int COLUMNS = WIDTH * WIDTH;

    private final int[] data = new int[COLUMNS * 2];
    private final BitSet dirty = new BitSet(COLUMNS);
    private int litColumns;

    public static int column(int x, int z) {
        return x + z * WIDTH;
    }

    public int low(int column) {
        return data[column];
    }

    public int high(int column) {
        return data[column + COLUMNS];
    }

    public int solid(int column) {
        return data[column] | data[column + COLUMNS];
    }

    public int get(int x, int y, int z) {
        int column = column(x, z);
        return ((data[column] >>> y) & 1) | (((data[column + COLUMNS] >>> y) & 1) << 1);
    }

    public void set(int x, int y, int z, int value) {
        int column = column(x, z);
        int bit = 1 << y;
        setColumn(column,
                (value & 1) != 0 ? data[column] | bit : data[column] & ~bit,
                (value & 2) != 0 ? data[column + COLUMNS] | bit : data[column + COLUMNS] & ~bit);
    }

    public void fill(int column, int mask, int value) {
        setColumn(column,
                (value & 1) != 0 ? data[column] | mask : data[column] & ~mask,
                (value & 2) != 0 ? data[column + COLUMNS] | mask : data[column + COLUMNS] & ~mask);
    }

    public void setColumn(int column, int low, int high) {
        int oldLow = data[column];
        int oldHigh = data[column + COLUMNS];
        if (oldLow == low && oldHigh == high) {
            return;
        }
        litColumns += Integer.signum(low | high) - Integer.signum(oldLow | oldHigh);
        data[column] = low;
        data[column + COLUMNS] = high;
        dirty.set(column);
    }

    public void clear() {
        Arrays.fill(data, 0);
        litColumns = 0;
        dirty.set(0, COLUMNS);
    }

    public double litRatio() {
        return litColumns / (double) COLUMNS;
    }

    // ----------------------------------------------------------------------- //

    public int[] toArray() {
        return data.clone();
    }

    public void load(int[] values) {
        Arrays.fill(data, 0);
        System.arraycopy(values, 0, data, 0, Math.min(values.length, data.length));
        litColumns = 0;
        for (int column = 0; column < COLUMNS; column++) {
            if ((data[column] | data[column + COLUMNS]) != 0) {
                litColumns++;
            }
        }
        dirty.set(0, COLUMNS);
    }

    public BitSet dirty() {
        return dirty;
    }

    public void clearDirty() {
        dirty.clear();
    }
}
