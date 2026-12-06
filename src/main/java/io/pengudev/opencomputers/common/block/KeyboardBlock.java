package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.client.gui.ClientScreens;
import io.pengudev.opencomputers.common.blockentity.KeyboardBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class KeyboardBlock extends BaseEntityBlock implements NetworkBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final DirectionProperty YAW = DirectionProperty.create("yaw", Direction.Plane.HORIZONTAL);

    public KeyboardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(YAW, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, YAW);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState()
                .setValue(FACING, context.getClickedFace())
                .setValue(YAW, context.getHorizontalDirection().getOpposite());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos attached = pos.relative(facing.getOpposite());
        return level.getBlockState(attached).isFaceSturdy(level, attached, facing);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public boolean connectsOnSide(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        boolean alongX = state.getValue(YAW).getAxis() == Direction.Axis.X;
        return switch (facing) {
            case UP -> alongX ? box(4, 0, 1, 12, 1, 15) : box(1, 0, 4, 15, 1, 12);
            case DOWN -> alongX ? box(4, 15, 1, 12, 16, 15) : box(1, 15, 4, 15, 16, 12);
            case NORTH -> box(1, 4, 15, 15, 12, 16);
            case SOUTH -> box(1, 4, 0, 15, 12, 1);
            case WEST -> box(15, 4, 1, 16, 12, 15);
            case EAST -> box(0, 4, 1, 1, 12, 15);
        };
    }

    public static @Nullable BlockPos screenFor(BlockGetter level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockPos attached = pos.relative(facing.getOpposite());
        if (level.getBlockState(attached).getBlock() instanceof ScreenBlock) {
            return attached;
        }
        // Keyboards on the floor in front of a screen, or on a wall below one.
        Direction forward = facing.getAxis().isVertical() ? state.getValue(YAW).getOpposite() : Direction.UP;
        for (BlockPos candidate : new BlockPos[] { pos.relative(forward), pos.relative(forward.getOpposite()) }) {
            if (level.getBlockState(candidate).getBlock() instanceof ScreenBlock) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        BlockPos screen = screenFor(level, pos, state);
        if (screen == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScreens.openScreen(screen));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KeyboardBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.KEYBOARD.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }
}
