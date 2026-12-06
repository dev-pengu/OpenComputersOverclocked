package io.pengudev.opencomputers.common.block;

import net.minecraft.util.StringRepresentable;

/**
 * Where a screen block is in its multi-block screen, along one axis: alone, or the first (left or bottom), a middle
 * or the last (right or top) block.
 */
public enum ScreenPart implements StringRepresentable {

    SINGLE("single"),
    FIRST("first"),
    MIDDLE("middle"),
    LAST("last");

    private final String name;

    ScreenPart(String name) {
        this.name = name;
    }

    /** The part of the block at the index, in a screen of the size. */
    public static ScreenPart of(int index, int size) {
        if (size <= 1) {
            return SINGLE;
        }
        return index == 0 ? FIRST : index == size - 1 ? LAST : MIDDLE;
    }

    /** Whether there's more of the screen before this block. */
    public boolean hasPrevious() {
        return this == MIDDLE || this == LAST;
    }

    /** Whether there's more of the screen after this block. */
    public boolean hasNext() {
        return this == FIRST || this == MIDDLE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
