package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PrinterBlock extends BaseEntityBlock implements NetworkBlock {

    public static final int[][] BOXES = {
            { 0, 0, 0, 16, 8, 16 },
            { 0, 8, 0, 3, 16, 3 }, { 13, 8, 0, 16, 16, 3 }, { 0, 8, 13, 3, 16, 16 }, { 13, 8, 13, 16, 16, 16 },
            { 3, 13, 0, 13, 16, 3 }, { 3, 13, 13, 13, 16, 16 }, { 0, 13, 3, 3, 16, 13 }, { 13, 13, 3, 16, 16, 13 } };

    private static final VoxelShape SHAPE;

    static {
        VoxelShape shape = Shapes.empty();
        for (int[] box : BOXES) {
            shape = Shapes.or(shape, Block.box(box[0], box[1], box[2], box[3], box[4], box[5]));
        }
        SHAPE = shape.optimize();
    }

    public PrinterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean connectsOnSide(BlockState state, Direction side) {
        return side != Direction.UP;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PrinterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.PRINTER.get(),
                (l, pos, s, printer) -> printer.serverTick());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer &&
                level.getBlockEntity(pos) instanceof PrinterBlockEntity printer) {
            BlockUtil.openMenu(serverPlayer, printer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PrinterBlockEntity printer) {
            Containers.dropContents(level, pos, printer);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
