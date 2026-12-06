package io.pengudev.opencomputers.common.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

/**
 * Item stacks as block entities send them to clients for rendering: without the server-only component state in
 * their {@link ItemTooltips#TAG_DATA data}, like file systems' open handles and owners or a rack server's whole
 * machine state (its Lua memory), which can be large and which clients never use (the original's
 * {@code SaveHandler.savingForClients}). Stacks in menus are sent whole, since clients may send those back.
 */
public final class ClientItemData {

    /** Component data keys only the server uses: file systems' {@code fs} and {@code owners}, servers' machine. */
    private static final Set<String> SERVER_ONLY = Set.of("fs", "owners", "machine");

    private ClientItemData() {}

    /** Saves the stack like {@link ItemStack#save}, without server-only data. */
    public static CompoundTag save(ItemStack stack) {
        CompoundTag tag = stack.save(new CompoundTag());
        strip(tag);
        return tag;
    }

    /** Removes server-only data from the items saved anywhere in the tag. */
    public static void strip(CompoundTag tag) {
        for (String key : tag.getAllKeys()) {
            Tag child = tag.get(key);
            if (child instanceof CompoundTag compound) {
                if (key.equals(ItemTooltips.TAG_DATA)) {
                    SERVER_ONLY.forEach(compound::remove);
                }
                strip(compound);
            } else if (child instanceof ListTag list) {
                strip(list);
            }
        }
    }

    private static void strip(ListTag list) {
        for (Tag child : list) {
            if (child instanceof CompoundTag compound) {
                strip(compound);
            } else if (child instanceof ListTag nested) {
                strip(nested);
            }
        }
    }
}
