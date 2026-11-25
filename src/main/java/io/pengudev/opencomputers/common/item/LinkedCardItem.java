package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.server.component.LinkedCard;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class LinkedCardItem extends CardItem {

    public LinkedCardItem(Properties properties) {
        super(properties, 2);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag data = ItemTooltips.dataTag(stack);
        if (data != null && data.contains(LinkedCard.TAG_TUNNEL, Tag.TAG_STRING)) {
            String channel = data.getString(LinkedCard.TAG_TUNNEL);
            tooltip.add(Component.translatable(ItemTooltips.LINKED_CARD_CHANNEL,
                    channel.length() > 13 ? channel.substring(0, 13) + "..." : channel)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
