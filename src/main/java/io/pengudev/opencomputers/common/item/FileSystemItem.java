package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.item.data.DriveData;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public interface FileSystemItem {

    String TAG_LABEL = "oc:fs.label";

    /** The capacity, in kilobytes. */
    int kiloBytes();

    /** The platter count, for unmanaged mode. */
    int platterCount();

    /** The speed of the file system, in [1, 6], see {@link io.pengudev.opencomputers.api.module.FileSystemAPI}. */
    int speed();

    /** The sound played on access. */
    String accessSound();

    default void appendFileSystemTooltip(ItemStack stack, List<Component> tooltip, TooltipFlag flag) {
        if (stack.getTag() == null) {
            return;
        }
        CompoundTag data = ItemTooltips.dataTag(stack);
        if (data != null) {
            if (data.contains(TAG_LABEL, Tag.TAG_STRING)) {
                tooltip.add(Component.literal(data.getString(TAG_LABEL)).withStyle(ChatFormatting.GRAY));
            }
            if (flag.isAdvanced() && data.getCompound("fs").contains("capacity.used", Tag.TAG_LONG)) {
                long used = data.getCompound("fs").getLong("capacity.used");
                tooltip.add(ItemTooltips.line(ItemTooltips.DISK_USAGE, used, kiloBytes() * 1024L));
            }
        }
        tooltip.add(ItemTooltips.line(DriveData.isUnmanaged(stack) ?
                ItemTooltips.DISK_MODE_UNMANAGED : ItemTooltips.DISK_MODE_MANAGED));
        if (DriveData.isLocked(stack)) {
            tooltip.add(ItemTooltips.line(ItemTooltips.DISK_LOCKED, DriveData.lockInfo(stack)));
        }
        ItemTooltips.address(stack, tooltip);
    }
}
