package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.PrintBlock;
import io.pengudev.opencomputers.common.blockentity.PrintBlockEntity;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.common.registry.OCBlocks;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A 3D print as an item. Named after its label, and places the beacon base variant of the block for prints crafted
 * into beacon bases. The data is read from the tag once per tag instance ({@link #data}), since names, tooltips and
 * models ask for it every frame.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PrintItem extends BlockItem {

    private static final String PREFIX = "tooltip." + Constants.MOD_ID + ".print.";
    public static final String BEACON_BASE = PREFIX + "beacon_base";
    public static final String LIGHT = PREFIX + "light";
    public static final String REDSTONE = PREFIX + "redstone";
    public static final String ACTIVE_HINT = PREFIX + "active_hint";

    public static final List<String[]> ENGLISH = List.of(
            new String[] { BEACON_BASE, "Works as a beacon base." },
            new String[] { LIGHT, "Light emitted: %s" },
            new String[] { REDSTONE, "Redstone output: %s" },
            new String[] { ACTIVE_HINT, "Hold Shift to see its active state." });

    /** Parsed data by tag instance (weak, by identity): stacks keep their tag, so this parses each tag once. */
    private static final Cache<CompoundTag, PrintData> PARSED = CacheBuilder.newBuilder().weakKeys().build();

    public PrintItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static PrintData data(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(PrintData.TAG, Tag.TAG_COMPOUND)) {
            return PrintData.EMPTY;
        }
        CompoundTag print = tag.getCompound(PrintData.TAG);
        try {
            return PARSED.get(print, () -> PrintData.load(print));
        } catch (ExecutionException e) {
            return PrintData.load(print);
        }
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        PrintData data = data(context.getItemInHand());
        Block block = data.beaconBase() ? OCBlocks.BEACON_PRINT.get() : getBlock();
        BlockState state = block.getStateForPlacement(context);
        return state != null && canPlace(context, state) ? state : null;
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player,
                                                 ItemStack stack, BlockState state) {
        if (level.getBlockEntity(pos) instanceof PrintBlockEntity print) {
            PrintData data = data(stack);
            print.setData(data);
            PrintBlock.onPlaced(level, pos, state, data);
        }
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }

    @Override
    public Component getName(ItemStack stack) {
        String label = data(stack).label();
        return label != null ? Component.literal(label) : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        PrintData data = data(stack);
        if (data.tooltip() != null) {
            for (String line : data.tooltip().split("\n")) {
                tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
            }
        }
        if (data.beaconBase()) {
            tooltip.add(Component.translatable(BEACON_BASE).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (data.emitsRedstone()) {
            tooltip.add(Component.translatable(REDSTONE, data.redstoneLevel()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (data.lightLevel() > 0) {
            tooltip.add(Component.translatable(LIGHT, data.lightLevel()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (data.hasActiveState()) {
            tooltip.add(Component.translatable(ACTIVE_HINT).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public void registerBlocks(java.util.Map<Block, net.minecraft.world.item.Item> map,
                               net.minecraft.world.item.Item item) {
        super.registerBlocks(map, item);
        map.put(OCBlocks.BEACON_PRINT.get(), item);
    }

    @Override
    public void removeFromBlockToItemMap(java.util.Map<Block, net.minecraft.world.item.Item> map,
                                         net.minecraft.world.item.Item item) {
        super.removeFromBlockToItemMap(map, item);
        map.remove(OCBlocks.BEACON_PRINT.get());
    }
}
