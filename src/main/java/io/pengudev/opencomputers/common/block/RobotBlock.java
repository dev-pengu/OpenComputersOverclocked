package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.ComputerUsers;
import io.pengudev.opencomputers.common.blockentity.RobotBlockEntity;
import io.pengudev.opencomputers.common.item.CreativeTabVariants;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.robot.Robot;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The robot, see {@link RobotBlockEntity}. Using it opens its GUI; sneak-using it with an empty hand starts it. It
 * drops itself with its parts, and is only made by the assembler. Its model is drawn by its renderer.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class RobotBlock extends BaseEntityBlock implements NetworkBlock, CreativeTabVariants {

    private static final VoxelShape SHAPE = Block.box(1.6, 1.6, 1.6, 14.4, 14.4, 14.4);

    public RobotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        return List.of();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof RobotBlockEntity proxy && proxy.robot().animation().isMoving()) {
            BlockPos from = proxy.robot().animation().moveFrom();
            float remaining = proxy.robot().animation().remaining(0);
            if (from != null) {
                return SHAPE.move((from.getX() - pos.getX()) * remaining, (from.getY() - pos.getY()) * remaining,
                        (from.getZ() - pos.getZ()) * remaining);
            }
        }
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RobotBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ?
                createTickerHelper(type, OCBlockEntities.ROBOT.get(), (l, pos, s, robot) -> robot.clientTick()) :
                createTickerHelper(type, OCBlockEntities.ROBOT.get(), (l, pos, s, robot) -> robot.serverTick());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RobotBlockEntity proxy) {
            Robot robot = proxy.robot();
            if (placer instanceof Player player) {
                robot.setOwner(player);
            }
            if (placer != null) {
                robot.setFacing(placer.getDirection().getOpposite());
            }
            robot.loadFromStack(stack);
            robot.sync();
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RobotBlockEntity proxy)) {
            return InteractionResult.PASS;
        }
        Robot robot = proxy.robot();
        if (!player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer && robot.stillValid(player)) {
                NetworkHooks.openScreen(serverPlayer, proxy, buffer -> {
                    buffer.writeBlockPos(pos);
                    buffer.writeNbt(robot.screen() == null ? null : robot.screen().saveClientState());
                    buffer.writeBoolean(robot.hasKeyboard());
                });
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (player.getItemInHand(hand).isEmpty()) {
            if (!level.isClientSide() && robot.machine() != null && !robot.machine().isRunning() &&
                    robot.stillValid(player)) {
                robot.machine().start();
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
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
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RobotBlockEntity proxy) {
            if (player.isCreative()) {
                popResource(level, pos, proxy.robot().createItemStack());
            }
            removeAfterimage(level, proxy.robot());
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    private static void removeAfterimage(Level level, Robot robot) {
        BlockPos from = robot.animation().moveFrom();
        if (from != null && level.getBlockState(from).is(OCBlocks.ROBOT_AFTERIMAGE.get())) {
            level.removeBlock(from, false);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() &&
                level.getBlockEntity(pos) instanceof RobotBlockEntity proxy && !proxy.isMovedAway() &&
                proxy.robot().proxy() == proxy) {
            for (ItemStack stack : proxy.robot().allItems()) {
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
            proxy.robot().equipment().replaceAll(stack -> ItemStack.EMPTY);
            proxy.robot().main().replaceAll(stack -> ItemStack.EMPTY);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof RobotBlockEntity proxy ?
                List.of(proxy.robot().createItemStack()) : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
                                       Player player) {
        return level.getBlockEntity(pos) instanceof RobotBlockEntity proxy ? proxy.robot().data().createItemStack() :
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
        return level.getBlockEntity(pos) instanceof RobotBlockEntity proxy ?
                proxy.redstone().emittedSignal(direction.getOpposite()) : 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos,
                                      @Nullable Direction direction) {
        return level.getBlockEntity(pos) instanceof RobotBlockEntity proxy && proxy.redstone().isOutputEnabled();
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
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RobotBlockEntity proxy) {
            proxy.redstone().checkInputChanged();
        }
    }
}
