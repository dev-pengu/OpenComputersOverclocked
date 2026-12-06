package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.AdapterBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.tool.Wrenches;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class AdapterBlock extends BaseEntityBlock implements NetworkBlock {

    public AdapterBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (Direction side : Direction.values()) {
            state = state.setValue(open(side), true);
        }
        registerDefaultState(state);
    }

    public static BooleanProperty open(Direction side) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(side);
    }

    public static boolean isOpen(BlockState state, Direction side) {
        return state.hasProperty(open(side)) && state.getValue(open(side));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction side : Direction.values()) {
            builder.add(open(side));
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdapterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.ADAPTER.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (Wrenches.isWrench(player.getItemInHand(hand))) {
            if (!level.isClientSide()) {
                Direction side = player.isShiftKeyDown() ? hit.getDirection().getOpposite() : hit.getDirection();
                setOpen(level, pos, state, side, !isOpen(state, side));
                Wrenches.used(player, player.getItemInHand(hand), pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            BlockUtil.openMenu(serverPlayer, level.getBlockEntity(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void setOpen(Level level, BlockPos pos, BlockState state, Direction side, boolean open) {
        level.setBlock(pos, state.setValue(open(side), open), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f,
                level.getRandom().nextFloat() * 0.25f + 0.7f);
        if (level.getBlockEntity(pos) instanceof AdapterBlockEntity adapter) {
            adapter.neighborChanged(side);
        }
    }

    // ----------------------------------------------------------------------- //
    // Blocks next to it changing, or their block entities.

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
                                boolean isMoving) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, isMoving);
        neighborChanged(level, pos, neighborPos);
    }

    @Override
    public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        super.onNeighborChange(state, level, pos, neighbor);
        if (level instanceof Level realLevel) {
            neighborChanged(realLevel, pos, neighbor);
        }
    }

    private static void neighborChanged(Level level, BlockPos pos, BlockPos neighbor) {
        Direction side = Direction.fromDelta(neighbor.getX() - pos.getX(), neighbor.getY() - pos.getY(),
                neighbor.getZ() - pos.getZ());
        if (!level.isClientSide() && side != null && level.getBlockEntity(pos) instanceof AdapterBlockEntity adapter) {
            adapter.neighborChanged(side);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockUtil.dropComponents(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
