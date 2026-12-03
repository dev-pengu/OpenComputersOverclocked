package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.facade.FacadeSet;
import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.item.CreativeTabVariants;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CableBlock extends BaseEntityBlock implements NetworkBlock, CreativeTabVariants {

    public static final Map<Direction, BooleanProperty> CONNECTIONS = PipeBlock.PROPERTY_BY_DIRECTION;
    /**
     * The cable's color. Cables only connect to cables of the same color, or light gray ones (the default, which
     * connect to all cables).
     */
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    private static final int[] TINTS = {
            0xF0F0F0, // White
            0xEB8844, // Orange
            0xC354CD, // Magenta
            0xAAAAFF, // Light blue
            0xFFFF66, // Yellow
            0x66FF66, // Lime
            0xD88198, // Pink
            0x666666, // Gray
            0xABABAB, // Light gray
            0x66FFFF, // Cyan
            0x7B2FBE, // Purple
            0x6666FF, // Blue
            0x51301A, // Brown
            0x339911, // Green
            0xB3312C, // Red
            0x444444 // Black
    };

    private static final VoxelShape CORE = Block.box(6, 6, 6, 10, 10, 10);
    private static final Map<Direction, VoxelShape> ARMS = Map.of(
            Direction.DOWN, Block.box(6, 0, 6, 10, 6, 10),
            Direction.UP, Block.box(6, 10, 6, 10, 16, 10),
            Direction.NORTH, Block.box(6, 6, 0, 10, 10, 6),
            Direction.SOUTH, Block.box(6, 6, 10, 10, 10, 16),
            Direction.WEST, Block.box(0, 6, 6, 6, 10, 10),
            Direction.EAST, Block.box(10, 6, 6, 16, 10, 10));

    private final Map<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();
    /** Cable and facade shapes by state, then by facade mask. */
    private final Map<BlockState, VoxelShape[]> facadeShapes = new ConcurrentHashMap<>();

    public CableBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(COLOR, DyeColor.LIGHT_GRAY);
        for (BooleanProperty property : CONNECTIONS.values()) {
            state = state.setValue(property, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CONNECTIONS.values().toArray(new BooleanProperty[0]));
        builder.add(COLOR);
    }

    /** The tint of cables of the color. */
    public static int tint(DyeColor color) {
        return TINTS[color.getId()];
    }

    /** Whether cables of the colors connect. */
    public static boolean colorsConnect(DyeColor a, DyeColor b) {
        return a == b || a == DyeColor.LIGHT_GRAY || b == DyeColor.LIGHT_GRAY;
    }

    /** The color of a cable item: stored like vanilla's block state of block items, light gray by default. */
    public static DyeColor color(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
        DyeColor color = tag == null ? null : DyeColor.byName(tag.getString(COLOR.getName()), null);
        return color == null ? DyeColor.LIGHT_GRAY : color;
    }

    /** The default light gray cable first, then the other colors. */
    @Override
    public List<ItemStack> creativeTabStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(stack(DyeColor.LIGHT_GRAY));
        for (DyeColor color : DyeColor.values()) {
            if (color != DyeColor.LIGHT_GRAY) {
                stacks.add(stack(color));
            }
        }
        return stacks;
    }

    /** A cable item of the color. */
    public ItemStack stack(DyeColor color) {
        ItemStack stack = new ItemStack(this);
        if (color != DyeColor.LIGHT_GRAY) {
            CompoundTag tag = new CompoundTag();
            tag.putString(COLOR.getName(), color.getSerializedName());
            stack.addTagElement(BlockItem.BLOCK_STATE_TAG, tag);
        }
        return stack;
    }

    /** Whether a cable of the color at the position connects to its neighbor on the side. */
    public static boolean connectsTo(BlockGetter level, BlockPos pos, Direction side, DyeColor color) {
        BlockPos neighborPos = pos.relative(side);
        BlockState neighbor = level.getBlockState(neighborPos);
        if (neighbor.getBlock() instanceof CableBlock) {
            return colorsConnect(color, neighbor.getValue(COLOR));
        }
        if (neighbor.getBlock() instanceof NetworkBlock block) {
            return block.connectsOnSide(neighbor, side.getOpposite());
        }
        // Other mods' blocks with nodes.
        BlockEntity blockEntity = level.getBlockEntity(neighborPos);
        return blockEntity instanceof Environment || blockEntity instanceof SidedEnvironment;
    }

    private BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> entry : CONNECTIONS.entrySet()) {
            state = state.setValue(entry.getValue(), connectsTo(level, pos, entry.getKey(), state.getValue(COLOR)));
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withConnections(defaultBlockState().setValue(COLOR, color(context.getItemInHand())),
                context.getLevel(), context.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        return state.setValue(CONNECTIONS.get(side), connectsTo(level, pos, side, state.getValue(COLOR)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        FacadeSet facades = facades(level, pos);
        if (facades.isEmpty()) {
            return cableShape(state);
        }
        VoxelShape[] byMask = facadeShapes.computeIfAbsent(state, s -> new VoxelShape[1 << Facades.SIDES]);
        VoxelShape shape = byMask[facades.mask()];
        if (shape == null) {
            shape = cableShape(state);
            for (Direction side : Direction.values()) {
                if (facades.get(side) != null) {
                    shape = Shapes.or(shape, Facades.shape(side));
                }
            }
            shape = shape.optimize();
            byMask[facades.mask()] = shape;
        }
        return shape;
    }

    public static FacadeSet facades(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CableBlockEntity cable ? cable.facades() : FacadeSet.EMPTY;
    }

    @Override
    public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState,
                                     Direction dir) {
        BlockState facade = facades(level, pos).get(dir);
        return facade != null && (facade.canOcclude() || neighborState.skipRendering(facade, dir.getOpposite()));
    }

    @Override
    public BlockState getAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side,
                                    @Nullable BlockState queryState, @Nullable BlockPos queryPos) {
        BlockState facade = facades(level, pos).get(side);
        return facade != null ? facade : state;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
                                       Player player) {
        if (target instanceof BlockHitResult hit) {
            FacadeSet facades = facades(level, pos);
            Direction side = Facades.hitSide(facades, hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)),
                    hit.getDirection());
            if (side != null) {
                return Facades.stack(facades, side);
            }
        }
        return getCloneItemStack(level, pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            FacadeSet facades = facades(level, pos);
            for (Direction side : Direction.values()) {
                if (facades.get(side) != null) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), Facades.stack(facades, side));
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Facades.Held held = Facades.held(event.getItemStack());
        if (held != null && held.ae2() && event.getFace() != null) {
            InteractionResult result = Facades.place(level, pos, event.getFace(), player, event.getItemStack(), held);
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
            return;
        }
        if (!player.isShiftKeyDown() || !Wrenches.isWrench(event.getItemStack()) ||
                !(level.getBlockEntity(pos) instanceof CableBlockEntity cable)) {
            return;
        }
        BlockHitResult hit = event.getHitVec();
        Direction side = Facades.hitSide(cable.facades(), hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)),
                hit.getDirection());
        if (side == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        if (level.isClientSide() || !level.mayInteract(player, pos)) {
            return;
        }
        BlockState facade = cable.facades().get(side);
        ItemStack stack = Facades.stack(cable.facades(), side);
        cable.setFacade(side, null);
        if (!player.getInventory().add(stack)) {
            Block.popResourceFromFace(level, pos, side, stack);
        }
        SoundType sound = facade.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2,
                sound.getPitch() * 0.8f);
        Wrenches.used(player, event.getItemStack(), pos);
    }

    private VoxelShape cableShape(BlockState state) {
        return shapes.computeIfAbsent(state, s -> {
            VoxelShape shape = CORE;
            for (Map.Entry<Direction, BooleanProperty> entry : CONNECTIONS.entrySet()) {
                if (s.getValue(entry.getValue())) {
                    shape = Shapes.or(shape, ARMS.get(entry.getKey()));
                }
            }
            return shape;
        });
    }

    /** Using a dye on a cable dyes it, using up the dye (except in creative mode). */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof DyeItem dye) || dye.getDyeColor() == state.getValue(COLOR)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, withConnections(state.setValue(COLOR, dye.getDyeColor()), level, pos),
                    Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            if (level.getBlockEntity(pos) instanceof CableBlockEntity cable) {
                NetworkAPIImpl.INSTANCE.joinOrCreateNetwork(cable);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return stack(state.getValue(COLOR));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.CABLE.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }
}
