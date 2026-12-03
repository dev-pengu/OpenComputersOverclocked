package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A facade of a block, put on the side of a placed cable that it's used on. The block is stored by id, like AE2's
 * facades; see {@link Facades}.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class FacadeItem extends Item implements CreativeTabVariants {

    private static final String BLOCK_TAG = "block";

    public FacadeItem(Properties properties) {
        super(properties);
    }

    public static ItemStack stack(Block block) {
        ItemStack stack = new ItemStack(OCItems.FACADE.get());
        CompoundTag tag = new CompoundTag();
        tag.putString(BLOCK_TAG, BuiltInRegistries.BLOCK.getKey(block).toString());
        stack.setTag(tag);
        return stack;
    }

    public static @Nullable BlockState facade(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (!(stack.getItem() instanceof FacadeItem) || tag == null) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(BLOCK_TAG));
        Block block = id == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(id);
        return Facades.isValid(block) ? block.defaultBlockState() : null;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        BlockState facade = facade(stack);
        return facade == null ? InteractionResult.PASS : Facades.place(context.getLevel(), context.getClickedPos(),
                context.getClickedFace(), context.getPlayer(), stack, new Facades.Held(facade, false));
    }

    @Override
    public Component getName(ItemStack stack) {
        BlockState facade = facade(stack);
        Component name = super.getName(stack);
        return facade == null ? name :
                name.copy().append(" (").append(facade.getBlock().getName()).append(")");
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        if (Facades.ae2Replaces()) {
            return stacks;
        }
        for (Block block : BuiltInRegistries.BLOCK) {
            if (Facades.isValid(block)) {
                stacks.add(stack(block));
            }
        }
        return stacks;
    }
}
