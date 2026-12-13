package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.api.driver.Item;

import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Helpers for the lists machines keep their parts in. Checks that run every tick for every running computer, like
 * {@link #anyWorksWith}, are indexed loops that allocate nothing.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ItemStacks {

    /** Whether any of the stacks works with the driver, e.g. whether a redstone card is installed. */
    public static boolean anyWorksWith(List<ItemStack> stacks, Item driver) {
        for (int index = 0, size = stacks.size(); index < size; index++) {
            ItemStack stack = stacks.get(index);
            if (!stack.isEmpty() && driver.worksWith(stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The stacks that aren't empty, as a new list that doesn't change when the inventory does, so callers may keep
     * it. The stacks themselves are the inventory's, not copies, so that changes to them stick: e.g. switching a
     * CPU's architecture writes to its stack.
     */
    public static List<ItemStack> copyNonEmpty(List<ItemStack> stacks) {
        List<ItemStack> result = new ArrayList<>(stacks.size());
        for (int index = 0, size = stacks.size(); index < size; index++) {
            ItemStack stack = stacks.get(index);
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        return result;
    }
}
