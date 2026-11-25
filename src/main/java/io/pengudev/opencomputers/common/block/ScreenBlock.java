package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.client.gui.ClientScreens;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ScreenInputPacket;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ScreenBlock extends BaseEntityBlock implements NetworkBlock, ToolRotatable {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /**
     * For screens facing up or down: where the top of their text points. Always north for other
     * screens.
     */
    public static final DirectionProperty YAW = DirectionProperty.create("yaw", Direction.Plane.HORIZONTAL);

    /** Where the block is in its multi-block screen, see {@link ScreenMultiBlock}. */
    public static final EnumProperty<ScreenPart> HORIZONTAL = EnumProperty.create("horizontal", ScreenPart.class);

    public static final EnumProperty<ScreenPart> VERTICAL = EnumProperty.create("vertical", ScreenPart.class);

    private final int tier;

    public ScreenBlock(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(
                stateDefinition
                        .any()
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
        return facing.getAxis().isVertical() ? state.setValue(YAW, rotation.rotate(state.getValue(YAW))) :
                state.setValue(FACING, rotation.rotate(facing));
    }

    /**
     * Like the original: screens facing up or down turn every way, others not around the axis they face. Rotated
     * screens leave their multi-block screen, which is rebuilt in {@link #onPlace}.
     */
    @Override
    public @Nullable BlockState rotatedAround(BlockState state, Direction face) {
        Direction facing = state.getValue(FACING);
        if (!facing.getAxis().isVertical() && face.getAxis() == facing.getAxis()) {
            return null;
        }
        Direction newFacing = ToolRotatable.rotate(facing, face);
        Direction yaw = state.getValue(YAW);
        if (newFacing == facing) {
            yaw = ToolRotatable.rotate(yaw, face);
        }
        return state.setValue(FACING, newFacing).setValue(YAW, yaw)
                .setValue(HORIZONTAL, defaultBlockState().getValue(HORIZONTAL))
                .setValue(VERTICAL, defaultBlockState().getValue(VERTICAL));
    }

    // ----------------------------------------------------------------------- //
    // Multi-block screens: rebuilt on the server when screens are placed, rotated or removed.

    @Override
    public void onPlace(
                        BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        // Layout changes change the state too; only new screens matter.
        if (level.isClientSide()) {
            return;
        }
        if (!oldState.is(this)) {
            rebuild(level, pos);
        } else if (oldState.getValue(FACING) != state.getValue(FACING) ||
                oldState.getValue(YAW) != state.getValue(YAW)) {
                    // Rotated, by a wrench: it leaves its old screen, and maybe joins another.
                    rebuildNeighbors(level, pos, oldState);
                    rebuild(level, pos);
                }
    }

    @Override
    public void onRemove(
                         BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        boolean removed = !state.is(newState.getBlock());
        super.onRemove(state, level, pos, newState, isMoving);
        if (removed && !level.isClientSide()) {
            rebuildNeighbors(level, pos, state);
        }
    }

    /** Rebuilds the screens next to the position, in the frame of the state it had. */
    private void rebuildNeighbors(Level level, BlockPos pos, BlockState state) {
        ScreenFrame frame = ScreenFrame.of(state);
        for (BlockPos neighbor : new BlockPos[] {
                frame.offset(pos, -1, 0),
                frame.offset(pos, 1, 0),
                frame.offset(pos, 0, -1),
                frame.offset(pos, 0, 1)
        }) {
            if (level.getBlockState(neighbor).getBlock() == this) {
                rebuild(level, neighbor);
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
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
                                                                            Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(
                type,
                OCBlockEntities.SCREEN.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }

    @Override
    public InteractionResult use(
                                 BlockState state,
                                 Level level,
                                 BlockPos pos,
                                 Player player,
                                 InteractionHand hand,
                                 BlockHitResult hit) {
        if (Wrenches.rotateWithHeldWrench(level, pos, player, player.getItemInHand(hand), hit.getDirection())) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!(level.getBlockEntity(pos) instanceof ScreenBlockEntity screen)) {
            return InteractionResult.PASS;
        }
        ScreenBlockEntity origin = screen.origin();
        boolean sneaking = player.isShiftKeyDown();
        boolean opens = screen.hasKeyboard() ? sneaking == origin.buffer().isTouchModeInverted() :
                tier == 0 && !sneaking;
        if (opens) {
            if (level.isClientSide()) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScreens.openScreen(pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (tier > 0 && hit.getDirection() == state.getValue(FACING)) {
            if (level.isClientSide()) {
                touch(screen, hit);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    /**
     * Sends a touch at the point of the screen's face that was hit, if that's on its text. On the
     * client.
     */
    private static void touch(ScreenBlockEntity screen, BlockHitResult hit) {
        double[] position = bufferPosition(screen, hit.getLocation());
        if (position != null) {
            NetworkService.sendToServer(
                    ScreenInputPacket.mouse(
                            screen.layout().origin(),
                            ScreenInputPacket.Type.MOUSE_DOWN,
                            position[0],
                            position[1],
                            0));
        }
    }

    /**
     * The position in the buffer, in characters, of a point on the screen's face, or null if not on
     * its text.
     */
    public static double @Nullable [] bufferPosition(ScreenBlockEntity screen, Vec3 point) {
        ScreenMultiBlock.Layout layout = screen.layout();
        ScreenTextBuffer buffer = screen.origin().buffer();
        ScreenFrame frame = layout.frame();
        // The point relative to the origin's center, in the screen's frame: x from the left, y from the
        // bottom.
        BlockPos originPos = layout.origin();
        double dx = point.x - (originPos.getX() + 0.5);
        double dy = point.y - (originPos.getY() + 0.5);
        double dz = point.z - (originPos.getZ() + 0.5);
        double fromLeft = dot(frame.right(), dx, dy, dz) + 0.5;
        double fromTop = layout.height() - (dot(frame.up(), dx, dy, dz) + 0.5);
        synchronized (buffer) {
            return ScreenGeometry.of(
                    layout.width(),
                    layout.height(),
                    buffer.getViewportWidth(),
                    buffer.getViewportHeight())
                    .toBuffer(fromLeft, fromTop);
        }
    }

    @Override
    public void onProjectileHit(
                                Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        super.onProjectileHit(level, state, hit, projectile);
        if (level.isClientSide() || tier == 0 || !(projectile instanceof AbstractArrow) ||
                !(projectile.getOwner() instanceof Player player) || hit.getDirection() != state.getValue(FACING) ||
                !(level.getBlockEntity(hit.getBlockPos()) instanceof ScreenBlockEntity screen)) {
            return;
        }
        double[] position = bufferPosition(screen, hit.getLocation());
        if (position != null) {
            screen.origin().buffer().mouseDown(position[0], position[1], 0, player);
        }
    }

    private static double dot(Direction direction, double x, double y, double z) {
        return direction.getStepX() * x + direction.getStepY() * y + direction.getStepZ() * z;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (level.isClientSide() || tier == 0 || state.getValue(FACING) != Direction.UP ||
                !(level.getBlockEntity(pos) instanceof ScreenBlockEntity screen)) {
            return;
        }
        ScreenMultiBlock.Layout layout = screen.layout();
        ScreenFrame frame = layout.frame();
        int x = frame.x(pos) - frame.x(layout.origin());
        int y = frame.y(pos) - frame.y(layout.origin());
        Node node = screen.origin().node();
        if (node == null) {
            return;
        }
        // Columns from the left, rows from the top, starting at one.
        if (entity instanceof Player player && ConfigModules.get(ComputerConfig.class).inputUsername) {
            node.sendToReachable(
                    "computer.signal", "walk", x + 1, layout.height() - y, player.getName().getString());
        } else {
            node.sendToReachable("computer.signal", "walk", x + 1, layout.height() - y);
        }
    }
}
