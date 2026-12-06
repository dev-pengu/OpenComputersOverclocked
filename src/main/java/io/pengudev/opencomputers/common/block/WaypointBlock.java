package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.WaypointBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.tool.Wrenches;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The waypoint, see {@link WaypointBlockEntity}. It can face any direction; navigation upgrades see it at the block
 * in front of it. Using it opens a screen to set its label.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class WaypointBlock extends BaseEntityBlock implements NetworkBlock, ToolRotatable {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public WaypointBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public @Nullable BlockState rotatedAround(BlockState state, Direction face) {
        Direction facing = state.getValue(FACING);
        if (face.getAxis() == facing.getAxis()) {
            return null;
        }
        return state.setValue(FACING, ToolRotatable.rotate(facing, face));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaypointBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.WAYPOINT.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos,
                                      @Nullable Direction direction) {
        return true;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (Wrenches.rotateWithHeldWrench(level, pos, player, player.getItemInHand(hand), hit.getDirection())) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide() && level.getBlockEntity(pos) instanceof WaypointBlockEntity waypoint) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> io.pengudev.opencomputers.client.gui.WaypointScreen.open(waypoint));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction facing = state.getValue(FACING);
        for (int i = 0; i < 4; i++) {
            double x = pos.getX() + 0.5 + facing.getStepX() * 0.5 + (random.nextFloat() - 0.5) * 0.8;
            double y = pos.getY() + 0.5 + facing.getStepY() * 0.5 + (random.nextFloat() - 0.5) * 0.8;
            double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.5 + (random.nextFloat() - 0.5) * 0.8;
            double vx = (random.nextFloat() - 0.5) * 0.2 + facing.getStepX() * 0.3;
            double vy = (random.nextFloat() - 0.5) * 0.2 + facing.getStepY() * 0.3 - 0.5;
            double vz = (random.nextFloat() - 0.5) * 0.2 + facing.getStepZ() * 0.3;
            level.addParticle(ParticleTypes.PORTAL, x, y, z, vx, vy, vz);
        }
    }
}
