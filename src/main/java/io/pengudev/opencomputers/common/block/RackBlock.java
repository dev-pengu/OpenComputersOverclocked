package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.api.component.RackMountable;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The rack, see {@link RackBlockEntity}. Clicking a mountable's front activates it, like turning a server on
 * while sneaking or opening its components; anything else opens the rack.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class RackBlock extends BaseEntityBlock implements NetworkBlock, ToolRotatable {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public RackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RackBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ?
                createTickerHelper(type, OCBlockEntities.RACK.get(), (l, pos, s, rack) -> rack.clientTick()) :
                createTickerHelper(type, OCBlockEntities.RACK.get(), (l, pos, s, rack) -> rack.serverTick());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (Wrenches.rotateWithHeldWrench(level, pos, player, player.getItemInHand(hand), hit.getDirection())) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!(level.getBlockEntity(pos) instanceof RackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        int slot = rack.slotAt(hit.getDirection(), hit.getLocation());
        if (slot >= 0 && !rack.getItem(slot).isEmpty()) {
            float[] local = localHit(rack, hit, slot);
            if (local != null) {
                if (level.isClientSide()) {
                    return InteractionResult.SUCCESS;
                }
                RackMountable mountable = rack.getMountable(slot);
                if (mountable != null && mountable.onActivate(player, local[0], local[1])) {
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            BlockUtil.openMenu(serverPlayer, rack);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static void onRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().getBlockEntity(e.getPos()) instanceof RackBlockEntity rack) {
            int slot = rack.slotAt(e.getHitVec().getDirection(), e.getHitVec().getLocation());
            if (slot >= 0 && !rack.getItem(slot).isEmpty()) {
                e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
            }
        }
    }

    private static float @Nullable [] localHit(RackBlockEntity rack, BlockHitResult hit, int slot) {
        Direction facing = rack.facing();
        Vec3 point = hit.getLocation().subtract(Vec3.atLowerCornerOf(rack.getBlockPos()));
        Direction right = facing.getCounterClockWise();
        double along = right.getAxis() == Direction.Axis.X ? point.x : point.z;
        double across = right.getAxisDirection() == Direction.AxisDirection.POSITIVE ? along : 1 - along;
        int x = (int) (across * 16) - 1;
        int y = (15 - (int) (point.y * 16)) - 2 - 3 * slot;
        if (x < 0 || x >= 14 || y < 0 || y >= 3) {
            return null;
        }
        return new float[] { x / 14f, y / 3f };
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockUtil.dropComponents(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    // ----------------------------------------------------------------------- //
    // Redstone, through servers' redstone cards.

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof RackBlockEntity rack ?
                rack.redstone().emittedSignal(direction.getOpposite()) : 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos,
                                      @Nullable Direction direction) {
        return level.getBlockEntity(pos) instanceof RackBlockEntity rack && rack.redstone().isOutputEnabled();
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
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RackBlockEntity rack) {
            rack.redstone().checkInputChanged();
        }
    }
}
