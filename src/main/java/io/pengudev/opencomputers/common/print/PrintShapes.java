package io.pengudev.opencomputers.common.print;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.google.common.collect.Interner;
import com.google.common.collect.Interners;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The shapes of one state of a print, sorted. Interned: identical shape sets anywhere in the world (every copy of
 * the same print) are the same instance, so they share what's derived from them, the collision shapes here and
 * the client's meshes ({@link #renderCache}), each computed once on first use.
 */
public final class PrintShapes {

    private static final Interner<PrintShapes> INTERNER = Interners.newWeakInterner();

    public static final PrintShapes EMPTY = of(List.of());

    private final List<PrintShape> shapes;
    private final int hash;

    private final VoxelShape[] voxelShapes = new VoxelShape[4];
    /** Per horizontal facing (2D data value), whatever the client keeps for drawing these shapes. */
    private final Object[] renderCache = new Object[4];

    private PrintShapes(List<PrintShape> shapes) {
        this.shapes = shapes;
        this.hash = shapes.hashCode();
    }

    public static PrintShapes of(Collection<PrintShape> shapes) {
        List<PrintShape> sorted = new ArrayList<>(shapes);
        sorted.sort(PrintShape.ORDER);
        return INTERNER.intern(new PrintShapes(List.copyOf(sorted)));
    }

    public PrintShapes with(PrintShape shape) {
        List<PrintShape> list = new ArrayList<>(shapes);
        list.add(shape);
        return of(list);
    }

    public List<PrintShape> shapes() {
        return shapes;
    }

    public int size() {
        return shapes.size();
    }

    public boolean isEmpty() {
        return shapes.isEmpty();
    }

    // ----------------------------------------------------------------------- //

    public VoxelShape voxelShape(Direction facing) {
        int index = facing.getAxis().isHorizontal() ? facing.get2DDataValue() : 0;
        VoxelShape shape = voxelShapes[index];
        if (shape == null) {
            shape = Shapes.empty();
            for (PrintShape part : shapes) {
                PrintShape rotated = part.rotated(facing);
                shape = Shapes.joinUnoptimized(shape, Shapes.box(rotated.minX() / 16.0, rotated.minY() / 16.0,
                        rotated.minZ() / 16.0, rotated.maxX() / 16.0, rotated.maxY() / 16.0,
                        rotated.maxZ() / 16.0), BooleanOp.OR);
            }
            shape = shape.isEmpty() ? Shapes.block() : shape.optimize();
            voxelShapes[index] = shape;
        }
        return shape;
    }

    public @Nullable Object renderCache(Direction facing) {
        return renderCache[facing.get2DDataValue()];
    }

    public void setRenderCache(Direction facing, Object value) {
        renderCache[facing.get2DDataValue()] = value;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof PrintShapes that && hash == that.hash && shapes.equals(that.shapes);
    }

    @Override
    public int hashCode() {
        return hash;
    }
}
