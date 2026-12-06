package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.MicrocontrollerBlockEntity;
import io.pengudev.opencomputers.common.item.CreativeTabVariants;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.tool.Wrenches;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The microcontroller, see {@link MicrocontrollerBlockEntity}. Using it turns it on or off; sneak-using it with an
 * EEPROM swaps its EEPROM. It drops as an item with its components, and is only made by the assembler.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MicrocontrollerBlock extends BaseEntityBlock implements NetworkBlock, ToolRotatable, CreativeTabVariants {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public MicrocontrollerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        return List.of();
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
        return new MicrocontrollerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.MICROCONTROLLER.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MicrocontrollerBlockEntity mcu) {
            mcu.loadFromStack(stack);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (Wrenches.rotateWithHeldWrench(level, pos, player, held, hit.getDirection()) ||
                Wrenches.isWrench(held)) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!(level.getBlockEntity(pos) instanceof MicrocontrollerBlockEntity mcu)) {
            return InteractionResult.PASS;
        }
        if (!player.isShiftKeyDown()) {
            if (!level.isClientSide() && mcu.machine() != null) {
                if (mcu.machine().isRunning()) {
                    mcu.machine().stop();
                } else {
                    mcu.machine().start();
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (held.is(OCItems.EEPROM.get())) {
            if (!level.isClientSide()) {
                ItemStack old = mcu.changeEEPROM(held.split(1));
                if (!old.isEmpty() && !player.getInventory().add(old)) {
                    player.drop(old, false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MicrocontrollerBlockEntity mcu ?
                List.of(mcu.createItemStack()) : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
                                       Player player) {
        return level.getBlockEntity(pos) instanceof MicrocontrollerBlockEntity mcu ? mcu.data().createItemStack() :
                ItemStack.EMPTY;
    }

    // ----------------------------------------------------------------------- //
    // Redstone, through redstone cards.

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof MicrocontrollerBlockEntity mcu ?
                mcu.redstone().emittedSignal(direction.getOpposite()) : 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos,
                                      @Nullable Direction direction) {
        return level.getBlockEntity(pos) instanceof MicrocontrollerBlockEntity mcu &&
                mcu.redstone().isOutputEnabled();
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
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MicrocontrollerBlockEntity mcu) {
            mcu.redstone().checkInputChanged();
        }
    }
}
