package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.PrintBlockEntity;
import io.pengudev.opencomputers.common.item.CreativeTabVariants;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A placed 3D print. Two blocks share this class: the plain one and one in the beacon base tag, for prints crafted
 * into beacon bases (beacons only check tags). Facing, on/off, light and waterlogging are block state; the shapes
 * and the rest are in the {@link PrintBlockEntity}. Shapes come from the interned {@link
 * io.pengudev.opencomputers.common.print.PrintShapes}, so they're built once for all copies of a print.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PrintBlock extends BaseEntityBlock implements SimpleWaterloggedBlock, CreativeTabVariants {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final IntegerProperty LIGHT = BlockStateProperties.LEVEL;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final int BUTTON_DELAY = 20;

    public static FaceHider faceHider = (level, pos, print, side) -> false;

    @FunctionalInterface
    public interface FaceHider {

        boolean hides(BlockGetter level, BlockPos pos, PrintBlockEntity print, Direction side);
    }

    public PrintBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(ACTIVE, false)
                .setValue(LIGHT, 0).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE, LIGHT, WATERLOGGED);
    }

    @Override
    public java.util.List<ItemStack> creativeTabStacks() {
        return java.util.List.of();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PrintBlockEntity(pos, state);
    }

    private static @Nullable PrintBlockEntity print(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof PrintBlockEntity print ? print : null;
    }

    private static PrintData data(BlockGetter level, BlockPos pos) {
        PrintBlockEntity print = print(level, pos);
        return print == null ? PrintData.EMPTY : print.data();
    }

    // ----------------------------------------------------------------------- //

    public static BlockState stateFor(Block block, PrintData data, Direction facing, boolean waterlogged) {
        return block.defaultBlockState().setValue(FACING, facing).setValue(LIGHT, data.lightLevel())
                .setValue(WATERLOGGED, waterlogged);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        PrintData data = PrintData.of(context.getItemInHand());
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return stateFor(this, data, context.getHorizontalDirection().getOpposite(), water);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
                                       Player player) {
        ItemStack stack = new ItemStack(OCItems.PRINT.get());
        PrintData data = data(level, pos);
        if (data != PrintData.EMPTY) {
            data.writeTo(stack);
        }
        return stack;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return data(level, pos).shapes(state.getValue(ACTIVE)).voxelShape(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        PrintData data = data(level, pos);
        boolean active = state.getValue(ACTIVE);
        return data.collides(active) ? data.shapes(active).voxelShape(state.getValue(FACING)) : Shapes.empty();
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return !state.getValue(WATERLOGGED);
    }

    @Override
    public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState,
                                     Direction dir) {
        PrintBlockEntity print = print(level, pos);
        return print != null && faceHider.hides(level, pos, print, dir);
    }

    @Override
    public boolean supportsExternalFaceHiding(BlockState state) {
        return true;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        PrintData data = data(level, pos);
        boolean active = state.getValue(ACTIVE);
        if (!data.hasActiveState() || active && data.buttonMode()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            setActive(state, level, pos, data, !active);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void setActive(BlockState state, Level level, BlockPos pos, PrintData data, boolean active) {
        if (state.getValue(ACTIVE) == active) {
            return;
        }
        BlockState next = state.setValue(ACTIVE, active);
        level.setBlock(pos, next, Block.UPDATE_ALL);
        level.playSound(null, pos, active ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF,
                SoundSource.BLOCKS, 0.3f, active ? 0.6f : 0.5f);
        if (data.emitsRedstone()) {
            updateNeighbors(level, pos, next.getBlock());
        }
        if (active && data.buttonMode()) {
            level.scheduleTick(pos, next.getBlock(), BUTTON_DELAY);
        }
    }

    private static void updateNeighbors(Level level, BlockPos pos, Block block) {
        level.updateNeighborsAt(pos, block);
        for (Direction side : Direction.values()) {
            level.updateNeighborsAt(pos.relative(side), block);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE)) {
            setActive(state, level, pos, data(level, pos), false);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
                                boolean moving) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, moving);
        if (level.isClientSide()) {
            return;
        }
        PrintData data = data(level, pos);
        if (data.emitsRedstone() || !data.hasActiveState()) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(ACTIVE)) {
            setActive(state, level, pos, data, powered);
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return data(level, pos).redstoneOutput(state.getValue(ACTIVE));
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos,
                                      @Nullable Direction direction) {
        return data(level, pos).emitsRedstone();
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        boolean emitted = !state.is(newState.getBlock()) && data(level, pos).redstoneOutput(state.getValue(ACTIVE)) > 0;
        super.onRemove(state, level, pos, newState, moving);
        if (emitted) {
            updateNeighbors(level, pos, state.getBlock());
        }
    }

    public static void onPlaced(Level level, BlockPos pos, BlockState state, PrintData data) {
        if (!level.isClientSide() && data.redstoneOutput(state.getValue(ACTIVE)) > 0) {
            updateNeighbors(level, pos, state.getBlock());
        }
    }
}
