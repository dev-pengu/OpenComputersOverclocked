package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.client.gui.ClientScreens;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import org.jetbrains.annotations.Nullable;

// TODO Touching screens in the world (tier 2 and up), like the original.
public class ScreenBlock extends BaseEntityBlock implements NetworkBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** For screens facing up or down: where the top of their text points. Always north for other screens. */
    public static final DirectionProperty YAW = DirectionProperty.create("yaw", Direction.Plane.HORIZONTAL);
    /** Where the block is in its multi-block screen, see {@link ScreenMultiBlock}. */
    public static final EnumProperty<ScreenPart> HORIZONTAL = EnumProperty.create("horizontal", ScreenPart.class);
    public static final EnumProperty<ScreenPart> VERTICAL = EnumProperty.create("vertical", ScreenPart.class);

    private final int tier;

    public ScreenBlock(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(YAW, Direction.NORTH)
                .setValue(HORIZONTAL, ScreenPart.SINGLE)
                .setValue(VERTICAL, ScreenPart.SINGLE));
    }

    public int tier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, YAW, HORIZONTAL, VERTICAL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getNearestLookingDirection().getOpposite();
        // Screens facing up or down have the top of their text away from the player placing them.
        Direction yaw = facing.getAxis().isVertical() ? context.getHorizontalDirection() : Direction.NORTH;
        return defaultBlockState().setValue(FACING, facing).setValue(YAW, yaw);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis().isVertical() ?
                state.setValue(YAW, rotation.rotate(state.getValue(YAW))) :
                state.setValue(FACING, rotation.rotate(facing));
    }

    // ----------------------------------------------------------------------- //
    // Multi-block screens: rebuilt on the server when screens are placed or removed.

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        // Layout changes change the state too; only new screens matter.
        if (!level.isClientSide() && !oldState.is(this)) {
            rebuild(level, pos);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        boolean removed = !state.is(newState.getBlock());
        super.onRemove(state, level, pos, newState, isMoving);
        if (removed && !level.isClientSide()) {
            ScreenFrame frame = ScreenFrame.of(state);
            for (BlockPos neighbor : new BlockPos[] { frame.offset(pos, -1, 0), frame.offset(pos, 1, 0),
                    frame.offset(pos, 0, -1), frame.offset(pos, 0, 1) }) {
                if (level.getBlockState(neighbor).getBlock() == this) {
                    rebuild(level, neighbor);
                }
            }
        }
    }

    private static void rebuild(Level level, BlockPos pos) {
        for (ScreenMultiBlock.Layout layout : ScreenMultiBlock.rebuild(level, pos)) {
            for (BlockPos block : layout.blocks()) {
                if (level.getBlockEntity(block) instanceof ScreenBlockEntity screen) {
                    screen.onLayoutChanged(layout);
                }
            }
        }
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
        return new ScreenBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.SCREEN.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScreens.openScreen(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
