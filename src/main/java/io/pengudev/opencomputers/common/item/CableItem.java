package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.block.CableBlock;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CableItem extends BlockItem {

    public CableItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        DyeColor color = CableBlock.color(stack);
        if (color == DyeColor.LIGHT_GRAY) {
            return super.getName(stack);
        }
        return Component.translatable(getDescriptionId(stack)).append(" (")
                .append(Component.translatable("color.minecraft." + color.getSerializedName())).append(")");
    }
}
