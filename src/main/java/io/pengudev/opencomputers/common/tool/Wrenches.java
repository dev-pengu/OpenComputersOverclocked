package io.pengudev.opencomputers.common.tool;

import io.pengudev.opencomputers.common.block.ToolRotatable;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class Wrenches {

    public static final TagKey<Item> TOOLS_WRENCH = ItemTags.create(new ResourceLocation("forge", "tools/wrench"));
    public static final TagKey<Item> WRENCHES = ItemTags.create(new ResourceLocation("forge", "wrenches"));
    /** Mekanism's tag for other mods' wrenches, which its blocks then accept as one (rotating, dismantling). */
    public static final TagKey<Item> MEKANISM_CONFIGURATORS = ItemTags.create(new ResourceLocation("mekanism",
            "configurators"));

    private static final List<WrenchType> TYPES = new CopyOnWriteArrayList<>();

    private Wrenches() {}

    /**
     * Adds other mods' tools that work as wrenches but aren't in the wrench tags (where adding them would change how
     * every mod treats them), like Project Red's screwdriver.
     */
    public static void addType(WrenchType type) {
        TYPES.add(type);
    }

    public static boolean isWrench(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(OCItems.WRENCH.get()) || stack.is(TOOLS_WRENCH) || stack.is(WRENCHES)) {
            return true;
        }
        for (WrenchType type : TYPES) {
            if (type.isWrench(stack)) {
                return true;
            }
        }
        return false;
    }

    /** A wrench did something to a block or entity: tools that wear with use take damage. Server side. */
    public static void used(Player player, ItemStack stack) {
        if (player.level().isClientSide()) {
            return;
        }
        for (WrenchType type : TYPES) {
            if (type.isWrench(stack)) {
                type.used(player, stack);
                return;
            }
        }
    }

    /**
     * Rotates our blocks when used with another mod's wrench, from their {@code use}: not while sneaking, which
     * wrenches commonly use for other things, like dismantling.
     */
    public static boolean rotateWithHeldWrench(Level level, BlockPos pos, Player player, ItemStack held,
                                               Direction face) {
        if (isWrench(held) && !player.isShiftKeyDown() && rotate(level, pos, face)) {
            used(player, held);
            return true;
        }
        return false;
    }

    public static boolean rotate(Level level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        BlockState rotated = state.getBlock() instanceof ToolRotatable rotatable ?
                rotatable.rotatedAround(state, face) : vanillaRotated(state, level, pos, face);
        if (rotated == null || rotated == state) {
            return false;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, rotated, Block.UPDATE_ALL);
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) {
                NetworkAPIImpl.INSTANCE.joinOrCreateNetwork(blockEntity);
            }
        }
        return true;
    }

    private static @Nullable BlockState vanillaRotated(BlockState state, Level level, BlockPos pos, Direction face) {
        if (state.hasProperty(BlockStateProperties.BED_PART) ||
                state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) ||
                state.hasProperty(BlockStateProperties.CHEST_TYPE) &&
                        state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE ||
                state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED)) {
            return null;
        }
        return state.rotate(level, pos, face == Direction.DOWN ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90);
    }

    /** Another mod's tool that works as a wrench. */
    public interface WrenchType {

        boolean isWrench(ItemStack stack);

        /** The tool was used as a wrench, e.g. to damage it. */
        default void used(Player player, ItemStack stack) {}
    }
}
