package io.pengudev.opencomputers.common.print;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * One box of a 3D print, in pixels (0 to 16 on each axis, min below max), in the print's own space: facing south,
 * so that rotating it towards the block's facing gives world space. An empty texture means the box isn't drawn,
 * but still collides. The tint, when set, is an RGB color the texture is multiplied with.
 */
public record PrintShape(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, String texture,
                         @Nullable Integer tint) {

    private static final String TAG_BOUNDS = "b";
    private static final String TAG_TEXTURE = "t";
    private static final String TAG_TINT = "c";

    static final Comparator<PrintShape> ORDER = Comparator.comparingInt(PrintShape::minX)
            .thenComparingInt(PrintShape::minY).thenComparingInt(PrintShape::minZ)
            .thenComparingInt(PrintShape::maxX).thenComparingInt(PrintShape::maxY)
            .thenComparingInt(PrintShape::maxZ)
            .thenComparing(PrintShape::texture)
            .thenComparingInt(shape -> shape.tint == null ? -1 : shape.tint);

    public PrintShape {
        texture = texture == null ? "" : texture;
        tint = tint == null ? null : tint & 0xFFFFFF;
    }

    public boolean isVisible() {
        return !texture.isEmpty();
    }

    public int volume() {
        return (maxX - minX) * (maxY - minY) * (maxZ - minZ);
    }

    public int surface() {
        int x = maxX - minX;
        int y = maxY - minY;
        int z = maxZ - minZ;
        return 2 * (x * y + x * z + y * z);
    }

    public int min(Direction.Axis axis) {
        return switch (axis) {
            case X -> minX;
            case Y -> minY;
            case Z -> minZ;
        };
    }

    public int max(Direction.Axis axis) {
        return switch (axis) {
            case X -> maxX;
            case Y -> maxY;
            case Z -> maxZ;
        };
    }

    public PrintShape rotated(Direction facing) {
        int turns = switch (facing) {
            case EAST -> 1;
            case NORTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        PrintShape shape = this;
        for (int i = 0; i < turns; i++) {
            shape = new PrintShape(shape.minZ, shape.minY, 16 - shape.maxX, shape.maxZ, shape.maxY,
                    16 - shape.minX, shape.texture, shape.tint);
        }
        return shape;
    }

    // ----------------------------------------------------------------------- //

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putByteArray(TAG_BOUNDS, new byte[] { (byte) minX, (byte) minY, (byte) minZ, (byte) maxX,
                (byte) maxY, (byte) maxZ });
        if (!texture.isEmpty()) {
            tag.putString(TAG_TEXTURE, texture);
        }
        if (tint != null) {
            tag.putInt(TAG_TINT, tint);
        }
        return tag;
    }

    public static @Nullable PrintShape load(CompoundTag tag) {
        byte[] bounds = tag.getByteArray(TAG_BOUNDS);
        if (bounds.length != 6) {
            return null;
        }
        int[] b = new int[6];
        for (int i = 0; i < 6; i++) {
            b[i] = Math.max(0, Math.min(16, bounds[i]));
        }
        if (b[0] >= b[3] || b[1] >= b[4] || b[2] >= b[5]) {
            return null;
        }
        return new PrintShape(b[0], b[1], b[2], b[3], b[4], b[5], tag.getString(TAG_TEXTURE),
                tag.contains(TAG_TINT, Tag.TAG_ANY_NUMERIC) ? tag.getInt(TAG_TINT) : null);
    }
}
