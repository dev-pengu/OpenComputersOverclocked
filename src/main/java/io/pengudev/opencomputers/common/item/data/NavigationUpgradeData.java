package io.pengudev.opencomputers.common.item.data;

import io.pengudev.opencomputers.common.item.ItemTooltips;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** The map a navigation upgrade is bound to, kept in the upgrade's component data. */
public final class NavigationUpgradeData {

    public static final String TAG_MAP = "oc:map";

    private NavigationUpgradeData() {}

    public static ItemStack map(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return ItemStack.EMPTY;
        }
        CompoundTag data = tag.getCompound(ItemTooltips.TAG_DATA);
        return data.contains(TAG_MAP) ? ItemStack.of(data.getCompound(TAG_MAP)) : ItemStack.EMPTY;
    }

    public static void setMap(ItemStack stack, ItemStack map) {
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag data = tag.getCompound(ItemTooltips.TAG_DATA);
        data.put(TAG_MAP, map.copyWithCount(1).save(new CompoundTag()));
        tag.put(ItemTooltips.TAG_DATA, data);
    }
}
