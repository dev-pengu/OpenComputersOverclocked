package io.pengudev.opencomputers.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class RaidItem extends BlockItem {

    public RaidItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CompoundTag data = BlockItem.getBlockEntityData(stack);
        if (data == null) {
            return;
        }
        NonNullList<ItemStack> drives = NonNullList.withSize(3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(data, drives);
        for (ItemStack drive : drives) {
            if (!drive.isEmpty()) {
                tooltip.add(Component.literal("- ").append(drive.getHoverName()).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
