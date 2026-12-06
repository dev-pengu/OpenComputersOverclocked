package io.pengudev.opencomputers.common.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public interface NetworkBlock {

    default boolean connectsOnSide(BlockState state, Direction side) {
        return true;
    }
}
