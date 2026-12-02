package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualEntryBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.recipe.GregTechRecipeSet;
import io.pengudev.opencomputers.common.recipe.RecipeSet;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import java.util.Arrays;
import java.util.List;

/** Manual pages that differ between recipe sets. */
final class RecipeSetPages {

    private RecipeSetPages() {}

    /**
     * Crafting pages for the items, two to a page, like {@link ManualEntryBuilder#crafting(ItemLike...)}. Items the
     * GregTech recipe set makes in an assembler have no crafting recipe there, so with it, their pages are left out
     * and a page says how they're made instead.
     *
     * @param assembled what's made in the assembler, for that page, e.g. "Transistors are"
     */
    static ManualEntryBuilder crafting(ManualEntryBuilder entry, String assembled, ItemLike... items) {
        List<ItemLike> crafted = Arrays.stream(items).filter(item -> !GregTechRecipeSet.isAssembled(item)).toList();
        if (crafted.size() == items.length) {
            return entry.crafting(items);
        }
        String gregtech = RecipeSet.GREGTECH.manualFlag();
        craftingPages(entry, List.of(items), "!" + gregtech);
        craftingPages(entry, crafted, gregtech);
        return entry.page(new ManualPage.Text(assembled + " made in a GregTech assembler with the GregTech " +
                "recipes. A recipe viewer, such as JEI or EMI, shows how.", null, null, gregtech));
    }

    private static void craftingPages(ManualEntryBuilder entry, List<ItemLike> items, String flag) {
        for (int i = 0; i < items.size(); i += 2) {
            ResourceLocation second = i + 1 < items.size() ? ManualPage.recipe(items.get(i + 1)) : null;
            entry.page(new ManualPage.Crafting(ManualPage.recipe(items.get(i)), second, null, null, null, flag));
        }
    }
}
