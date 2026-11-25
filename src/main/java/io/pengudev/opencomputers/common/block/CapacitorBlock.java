package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.CapacitorBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/** The capacitor, see {@link CapacitorBlockEntity}. Comparators read how full it is. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CapacitorBlock extends BaseEntityBlock implements NetworkBlock {

    public CapacitorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CapacitorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.CAPACITOR.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CapacitorBlockEntity capacitor ? capacitor.comparatorOutput() : 0;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
                                boolean isMoving) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, isMoving);
        if (level.getBlockEntity(pos) instanceof CapacitorBlockEntity capacitor) {
            capacitor.recomputeCapacity(false);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        super.onRemove(state, level, pos, newState, isMoving);
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            for (Direction side : Direction.values()) {
                if (level.getBlockEntity(pos.relative(side, 2)) instanceof CapacitorBlockEntity capacitor) {
                    capacitor.recomputeCapacity(false);
                }
            }
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!state.is(oldState.getBlock()) && !level.isClientSide()) {
            for (Direction side : Direction.values()) {
                if (level.getBlockEntity(pos.relative(side, 2)) instanceof CapacitorBlockEntity capacitor) {
                    capacitor.recomputeCapacity(false);
                }
            }
        }
    }
}
