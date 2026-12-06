package io.pengudev.opencomputers.common.item.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The mode of a hard drive or floppy: managed (a file system) or unmanaged (raw sectors), and who locked it, making
 * it read-only.
 */
public final class DriveData {

    public static final String TAG_UNMANAGED = "oc:unmanaged";
    public static final String TAG_LOCK = "oc:lock";

    private DriveData() {}

    public static boolean isUnmanaged(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_UNMANAGED);
    }

    /** The name of the player who locked the drive, or an empty string. */
    public static String lockInfo(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_LOCK, Tag.TAG_STRING) ? tag.getString(TAG_LOCK) : "";
    }

    public static boolean isLocked(ItemStack stack) {
        return !lockInfo(stack).isEmpty();
    }

    /** Locks the drive for the player, if it isn't locked yet. This can't be undone, except by changing the mode. */
    public static void lock(ItemStack stack, Player player) {
        if (!isLocked(stack)) {
            String name = player.getGameProfile().getName();
            stack.getOrCreateTag().putString(TAG_LOCK, name == null || name.isEmpty() ? "notch" : name);
        }
    }

    /**
     * Changes the mode. Changing it wipes the drive: its address (and with it the contents) and the lock are
     * removed.
     */
    public static void setUnmanaged(ItemStack stack, boolean unmanaged) {
        CompoundTag tag = stack.getOrCreateTag();
        if (isUnmanaged(stack) != unmanaged) {
            if (tag.contains("oc:data", Tag.TAG_COMPOUND)) {
                tag.getCompound("oc:data").remove("node");
            }
            tag.remove(TAG_LOCK);
        }
        tag.putBoolean(TAG_UNMANAGED, unmanaged);
    }
}
