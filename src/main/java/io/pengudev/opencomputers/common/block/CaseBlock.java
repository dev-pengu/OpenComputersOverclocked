package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ComputerUsers;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.tool.Wrenches;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CaseBlock extends BaseEntityBlock implements NetworkBlock, ToolRotatable {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");
    /** Whether the computer crashed, for its error light. */
    public static final BooleanProperty ERROR = BooleanProperty.create("error");

    private static final int[] TIER_COLORS = { 0xABABAB, 0xFFFF66, 0x66FFFF, 0xC354CD };

    private final int tier;

    public CaseBlock(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RUNNING, false)
                .setValue(ERROR, false));
    }

    public int tier() {
        return tier;
    }

    /** The color cases and screens of the tier are tinted with */
    public static int tierColor(int tier) {
        return TIER_COLORS[Math.max(0, Math.min(TIER_COLORS.length - 1, tier))];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, RUNNING, ERROR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState rotatedAround(BlockState state, Direction face) {
        return state.setValue(FACING, ToolRotatable.rotateHorizontal(state.getValue(FACING), face));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public boolean connectsOnSide(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    // ----------------------------------------------------------------------- //
    // Redstone, emitted by redstone cards, see CaseBlockEntity.

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof CaseBlockEntity computer ?
                computer.emittedSignal(direction.getOpposite()) : 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos,
                                      @Nullable Direction direction) {
        return level.getBlockEntity(pos) instanceof CaseBlockEntity computer && computer.isRedstoneOutputEnabled();
    }

    @Override
    public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        super.onNeighborChange(state, level, pos, neighbor);
        RedstoneSides.neighborBlockEntityChanged(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
                                boolean isMoving) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, isMoving);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CaseBlockEntity computer) {
            computer.checkRedstoneInputChanged();
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CaseBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ?
                createTickerHelper(type, OCBlockEntities.CASE.get(), (l, pos, s, computer) -> computer.clientTick()) :
                createTickerHelper(type, OCBlockEntities.CASE.get(), (l, pos, s, computer) -> computer.serverTick());
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (!ComputerUsers.canBreak(player.level(), level.getBlockEntity(pos), player)) {
            return 0;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
                                       FluidState fluid) {
        return ComputerUsers.canBreak(level, level.getBlockEntity(pos), player) &&
                super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (Wrenches.rotateWithHeldWrench(level, pos, player, player.getItemInHand(hand), hit.getDirection())) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof CaseBlockEntity computer) || !computer.stillValid(player)) {
            return InteractionResult.CONSUME;
        }
        if (player.isShiftKeyDown()) {
            if (computer.machine() != null && !computer.machine().isRunning()) {
                computer.machine().start();
            }
        } else if (player instanceof ServerPlayer serverPlayer) {
            BlockUtil.openMenu(serverPlayer, computer);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockUtil.dropComponents(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
