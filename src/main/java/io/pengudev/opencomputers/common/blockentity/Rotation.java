package io.pengudev.opencomputers.common.blockentity;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class Rotation {

    private Rotation() {}

    public static Direction facing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.getValue(BlockStateProperties.FACING);
        }
        return Direction.SOUTH;
    }

    public static Direction toGlobal(Direction facing, Direction local) {
        if (facing.getAxis().isVertical()) {
            return switch (local) {
                case SOUTH -> facing;
                case NORTH -> facing.getOpposite();
                case UP -> Direction.NORTH;
                case DOWN -> Direction.SOUTH;
                default -> local;
            };
        }
        if (local.getAxis().isVertical()) {
            return local;
        }
        return rotate(local, steps(Direction.SOUTH, facing));
    }

    public static Direction toLocal(Direction facing, Direction global) {
        for (Direction local : Direction.values()) {
            if (toGlobal(facing, local) == global) {
                return local;
            }
        }
        return global;
    }

    private static int steps(Direction from, Direction to) {
        return Math.floorMod(to.get2DDataValue() - from.get2DDataValue(), 4);
    }

    private static Direction rotate(Direction direction, int steps) {
        Direction result = direction;
        for (int i = 0; i < steps; i++) {
            result = result.getClockWise();
        }
        return result;
    }
}
