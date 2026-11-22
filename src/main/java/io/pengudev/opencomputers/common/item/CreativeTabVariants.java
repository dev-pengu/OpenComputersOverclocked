package io.pengudev.opencomputers.common.item;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Implemented by items and blocks that show several variants in the creative tab instead of just their default
 * stack.
 */
public interface CreativeTabVariants {

    List<ItemStack> creativeTabStacks();
}
