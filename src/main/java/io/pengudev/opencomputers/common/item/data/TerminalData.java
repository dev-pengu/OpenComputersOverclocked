package io.pengudev.opencomputers.common.item.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** What a remote terminal is bound to: a terminal server's address, and the key it gave the terminal. */
public final class TerminalData {

    private static final String TAG_KEY = "oc:key";
    private static final String TAG_SERVER = "oc:server";

    private TerminalData() {}

    public static @Nullable String key(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_KEY) ? tag.getString(TAG_KEY) : null;
    }

    public static @Nullable String server(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_SERVER) ? tag.getString(TAG_SERVER) : null;
    }

    public static boolean isBound(ItemStack stack) {
        return key(stack) != null && server(stack) != null;
    }

    public static void bind(ItemStack stack, String key, String server) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_KEY, key);
        tag.putString(TAG_SERVER, server);
    }
}
