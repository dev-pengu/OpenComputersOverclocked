package io.pengudev.opencomputers.common.facade;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.item.FacadeItem;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.integration.ModIntegration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

/**
 * Facades: one pixel thick covers on a cable's sides that look like another block, AE2 style. Cables connect through
 * them like through bare sides. Only full, plain blocks (no block entity) can be facades; see {@link #isValid}.
 * <p>
 * With the AE2 integration on, AE2's facade items go on cables too (see {@link #setAE2}), and by default replace
 * ours: our recipe and creative tab are off and cables drop AE2 facades (see {@link #ae2Replaces}).
 */
public final class Facades {

    public static final int SIDES = 6;
    public static final double THICKNESS = 1 / 16.0;
    /** The manual's flag for {@link #ae2Replaces}. */
    public static final String AE2_MANUAL_FLAG = Constants.MOD_ID + "_ae2_facades";

    private static final VoxelShape[] SHAPES = new VoxelShape[SIDES];

    static {
        for (Direction side : Direction.values()) {
            SHAPES[side.get3DDataValue()] = Shapes.create(box(side, THICKNESS));
        }
    }

    @Nullable
    private static Bridge ae2;

    private Facades() {}

    /** Another mod's facade items, read and made for cables' facades. */
    public interface Bridge {

        /** The facade item's block, or null if the stack isn't one of the mod's facades. */
        @Nullable
        Block block(ItemStack stack);

        /** One of the mod's facades of the block. */
        ItemStack stack(Block block);
    }

    /** A facade item's block, and whether it's an AE2 facade. */
    public record Held(BlockState facade, boolean ae2) {}

    /** Sets AE2's facade items, with the AE2 integration on. */
    public static void setAE2(Bridge bridge) {
        ae2 = bridge;
    }

    /** Whether AE2's facades replace ours: the AE2 integration is on and the config wants it. */
    public static boolean ae2Replaces() {
        return ModIntegration.AE2.isEnabled() && ConfigModules.get(IntegrationConfig.class).useAE2Facades;
    }

    /** The facade an item puts on a cable, ours or AE2's, or null if it isn't a facade (of a valid block). */
    public static @Nullable Held held(ItemStack stack) {
        BlockState ours = FacadeItem.facade(stack);
        if (ours != null) {
            return new Held(ours, false);
        }
        Block block = ae2 == null ? null : ae2.block(stack);
        return isValid(block) ? new Held(block.defaultBlockState(), true) : null;
    }

    /**
     * The item of a cable's facade on the side, for dropping or picking it: AE2's if they replace ours or it was put
     * on as one (and the AE2 integration is still on), else ours.
     */
    public static ItemStack stack(FacadeSet facades, Direction side) {
        Block block = facades.get(side).getBlock();
        return ae2 != null && (facades.isAE2(side) || ae2Replaces()) ? ae2.stack(block) : FacadeItem.stack(block);
    }

    /**
     * Puts the held facade on the cable's side, if it's a cable whose side is free: uses up the item unless in
     * creative mode. PASS if it can't go there.
     */
    public static InteractionResult place(Level level, BlockPos pos, Direction side, @Nullable Player player,
                                          ItemStack stack, Held held) {
        if (!(level.getBlockEntity(pos) instanceof CableBlockEntity cable) || cable.facades().get(side) != null ||
                player != null && !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            cable.setFacade(side, held.facade(), held.ae2());
            SoundType sound = held.facade().getSoundType(level, pos, player);
            level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2,
                    sound.getPitch() * 0.8f);
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static boolean isValid(@Nullable Block block) {
        if (block == null) {
            return false;
        }
        BlockState state = block.defaultBlockState();
        return !state.isAir() && state.getRenderShape() == RenderShape.MODEL && !state.hasBlockEntity() &&
                Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) &&
                block.asItem() instanceof BlockItem item && item.getBlock() == block;
    }

    public static boolean isValid(Item item) {
        return item instanceof BlockItem blockItem && isValid(blockItem.getBlock());
    }

    public static AABB box(Direction side, double thickness) {
        return switch (side) {
            case DOWN -> new AABB(0, 0, 0, 1, thickness, 1);
            case UP -> new AABB(0, 1 - thickness, 0, 1, 1, 1);
            case NORTH -> new AABB(0, 0, 0, 1, 1, thickness);
            case SOUTH -> new AABB(0, 0, 1 - thickness, 1, 1, 1);
            case WEST -> new AABB(0, 0, 0, thickness, 1, 1);
            case EAST -> new AABB(1 - thickness, 0, 0, 1, 1, 1);
        };
    }

    public static VoxelShape shape(Direction side) {
        return SHAPES[side.get3DDataValue()];
    }

    public static @Nullable Direction hitSide(FacadeSet facades, Vec3 local, Direction face) {
        if (facades.get(face) != null && contains(box(face, THICKNESS), local)) {
            return face;
        }
        for (Direction side : Direction.values()) {
            if (facades.get(side) != null && contains(box(side, THICKNESS), local)) {
                return side;
            }
        }
        return null;
    }

    private static boolean contains(AABB box, Vec3 point) {
        double epsilon = 1e-4;
        return point.x >= box.minX - epsilon && point.x <= box.maxX + epsilon && point.y >= box.minY - epsilon &&
                point.y <= box.maxY + epsilon && point.z >= box.minZ - epsilon && point.z <= box.maxZ + epsilon;
    }
}
