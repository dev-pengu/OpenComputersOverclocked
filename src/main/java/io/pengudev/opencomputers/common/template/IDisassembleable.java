package io.pengudev.opencomputers.common.template;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

public interface IDisassembleable {

    List<ItemStack> getParts();

    static List<ItemStack> withCase(ItemLike caseItem, List<ItemStack> components) {
        List<ItemStack> parts = new ArrayList<>();
        parts.add(new ItemStack(caseItem));
        parts.addAll(components);
        return parts;
    }

    static ItemLike byTier(int tier, ItemLike... items) {
        return items[Math.max(0, Math.min(items.length - 1, tier))];
    }
}
