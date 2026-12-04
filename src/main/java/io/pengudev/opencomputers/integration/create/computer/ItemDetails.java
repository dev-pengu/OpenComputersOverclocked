package io.pengudev.opencomputers.integration.create.computer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import com.simibubi.create.content.logistics.BigItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Item tables in ComputerCraft's format, which Create's methods return and its stock filters match against, so
 * programs written for CC work: {@code name} and {@code count}, and in detail also {@code displayName},
 * {@code maxCount}, {@code tags} (a set, tag id to true) and, for damageable items, {@code damage} and
 * {@code maxDamage}.
 */
final class ItemDetails {

    private ItemDetails() {}

    static Map<String, Object> basic(ItemStack stack) {
        Map<String, Object> details = new HashMap<>();
        details.put("name", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        details.put("count", stack.getCount());
        return details;
    }

    static Map<String, Object> detailed(ItemStack stack) {
        Map<String, Object> details = basic(stack);
        details.put("displayName", stack.getHoverName().getString());
        details.put("maxCount", stack.getMaxStackSize());
        if (stack.isDamageableItem()) {
            details.put("damage", stack.getDamageValue());
            details.put("maxDamage", stack.getMaxDamage());
        }
        Map<String, Object> tags = new TreeMap<>();
        stack.getTags().forEach(tag -> tags.put(tag.location().toString(), true));
        details.put("tags", tags);
        return details;
    }

    static Map<String, Object> basic(BigItemStack stack) {
        Map<String, Object> details = basic(stack.stack);
        details.put("count", stack.count);
        return details;
    }

    static Map<String, Object> detailed(BigItemStack stack) {
        Map<String, Object> details = detailed(stack.stack);
        details.put("count", stack.count);
        return details;
    }

    /** The non-empty slots of an inventory, by slot number (from 1), in basic detail. */
    static Map<Integer, Map<String, Object>> list(IItemHandler inventory) {
        Map<Integer, Map<String, Object>> result = new LinkedHashMap<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                result.put(slot + 1, basic(stack));
            }
        }
        return result;
    }

    static Map<String, Object> slot(IItemHandler inventory, int slot) {
        checkSlot(slot, inventory.getSlots());
        ItemStack stack = inventory.getStackInSlot(slot - 1);
        return stack.isEmpty() ? null : detailed(stack);
    }

    static Map<String, Object> slot(List<BigItemStack> stacks, int slot) {
        checkSlot(slot, stacks.size());
        BigItemStack stack = stacks.get(slot - 1);
        return stack.stack.isEmpty() ? null : detailed(stack);
    }

    private static void checkSlot(int slot, int slots) {
        if (slot < 1 || slot > slots) {
            throw new IllegalArgumentException("slot " + slot + " out of range, available slots between 1 and " +
                    slots);
        }
    }
}
