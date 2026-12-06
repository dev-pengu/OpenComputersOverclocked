package io.pengudev.opencomputers.common.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/** Blocks that wrenches rotate, around the axis of the face that was clicked. */
public interface ToolRotatable {

    /** The state rotated around the axis of the clicked face, or null if it doesn't rotate that way. */
    @Nullable
    BlockState rotatedAround(BlockState state, Direction face);

    /** The direction rotated a quarter turn around the axis of the face, clockwise looking at the face. */
    static Direction rotate(Direction direction, Direction face) {
        if (direction.getAxis() == face.getAxis()) {
            return direction;
        }
        return face.getAxisDirection() == Direction.AxisDirection.POSITIVE ?
                direction.getClockWise(face.getAxis()) : direction.getCounterClockWise(face.getAxis());
    }

    /**
     * For blocks that only face horizontally: the top and bottom turn them like the original, the sides turn them
     * clockwise too, like most wrenches do now.
     */
    static Direction rotateHorizontal(Direction facing, Direction face) {
        return rotate(facing, face.getAxis().isVertical() ? face : Direction.UP);
    }
}
