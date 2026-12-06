package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.common.facade.Facades;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import appeng.api.implementations.items.IFacadeItem;
import appeng.core.definitions.AEItems;
import org.jetbrains.annotations.Nullable;

/** AE2's facade items, for cables' facades; see {@link Facades}. */
final class AEFacades implements Facades.Bridge {

    @Override
    public @Nullable Block block(ItemStack stack) {
        if (!(stack.getItem() instanceof IFacadeItem facade)) {
            return null;
        }
        ItemStack texture = facade.getTextureItem(stack);
        return texture.isEmpty() ? null : Block.byItem(texture.getItem());
    }

    @Override
    public ItemStack stack(Block block) {
        return AEItems.FACADE.asItem().createFacadeForItemUnchecked(new ItemStack(block));
    }
}
