package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.server.component.EEPROM;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public class EEPROMItem extends Item {

    public EEPROMItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag data = ItemTooltips.dataTag(stack);
        if (data != null && data.contains(EEPROM.TAG_LABEL, Tag.TAG_STRING)) {
            return Component.literal(data.getString(EEPROM.TAG_LABEL));
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ItemTooltips.address(stack, tooltip);
    }
}
