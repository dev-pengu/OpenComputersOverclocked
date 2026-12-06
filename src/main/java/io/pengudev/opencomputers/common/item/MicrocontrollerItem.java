package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.item.data.MicrocontrollerData;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** An assembled microcontroller: its rarity by its tier, and its components in its tooltip. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MicrocontrollerItem extends BlockItem {

    public MicrocontrollerItem(Block block, Properties properties) {
        super(block, properties.stacksTo(1));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return switch (new MicrocontrollerData(stack).tier) {
            case 0 -> Rarity.COMMON;
            case 1 -> Rarity.UNCOMMON;
            case 2 -> Rarity.RARE;
            default -> Rarity.EPIC;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        for (ItemStack component : new MicrocontrollerData(stack).components) {
            if (!component.isEmpty()) {
                tooltip.add(Component.literal("- ").append(component.getHoverName()).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
