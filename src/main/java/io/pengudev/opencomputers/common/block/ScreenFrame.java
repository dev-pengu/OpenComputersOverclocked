package io.pengudev.opencomputers.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The orientation of a screen's face: {@link #front()} points out of it, {@link #up()} is the top of the text and
 * {@link #right()} its right, as seen by someone looking at the screen. Screens on walls are upright; screens facing
 * up or down are turned by their yaw, which is where the top of their text points.
 */
public record ScreenFrame(Direction front, Direction up, Direction right) {

    public static ScreenFrame of(Direction facing, Direction yaw) {
        return switch (facing) {
            case UP -> new ScreenFrame(facing, yaw, yaw.getClockWise());
            case DOWN -> new ScreenFrame(facing, yaw, yaw.getCounterClockWise());
            default -> new ScreenFrame(facing, Direction.UP, facing.getCounterClockWise());
        };
    }

    public static ScreenFrame of(BlockState state) {
        return of(state.getValue(ScreenBlock.FACING), state.getValue(ScreenBlock.YAW));
    }

    /** The position along {@link #right()}, in blocks. */
    public int x(BlockPos pos) {
        return dot(right, pos);
    }

    /** The position along {@link #up()}, in blocks. */
    public int y(BlockPos pos) {
        return dot(up, pos);
    }

    /** The position the number of blocks right and up of the position. */
    public BlockPos offset(BlockPos pos, int dx, int dy) {
        return pos.relative(right, dx).relative(up, dy);
    }

    private static int dot(Direction direction, BlockPos pos) {
        return direction.getStepX() * pos.getX() + direction.getStepY() * pos.getY() +
                direction.getStepZ() * pos.getZ();
    }
}
