package io.pengudev.opencomputers.integration.rei;

import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient.DocLine;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ComponentDoc;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ManualUsage;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewers;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;

import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCustomShapelessDisplay;

import java.util.List;
import java.util.function.Predicate;

@REIPluginClient
public class OCREIPlugin implements REIClientPlugin {

    @Override
    public void registerCategories(CategoryRegistry registry) {
        RecipeViewers.set(new RecipeViewers.Viewer() {

            @Override
            public boolean showRecipes(ItemStack stack) {
                return ViewSearchBuilder.builder().addRecipesFor(EntryStacks.of(stack)).open();
            }

            @Override
            public boolean showUses(ItemStack stack) {
                return ViewSearchBuilder.builder().addUsagesFor(EntryStacks.of(stack)).open();
            }
        });
        registry.add(new ReiCategories.Manual(), new ReiCategories.ComponentApi());
        registry.addWorkstations(ReiDisplays.MANUAL, EntryStacks.of(OCItems.DATA_PAD.get()));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        RegistryAccess access = RecipeViewerClient.registryAccess();
        for (CraftingRecipe example : RecipeViewerContent.examples(registry.getRecipeManager(), access)) {
            List<EntryIngredient> inputs = example.getIngredients().stream()
                    .map((Ingredient ingredient) -> EntryIngredients.ofIngredient(ingredient)).toList();
            registry.add(new DefaultCustomShapelessDisplay(example, inputs,
                    List.of(EntryIngredients.of(example.getResultItem(access)))));
        }

        for (ManualUsage usage : RecipeViewerContent.manualUsages(access)) {
            registry.add(new ReiDisplays.Manual(usage.items(), usage.location()));
        }

        for (ComponentDoc doc : RecipeViewerContent.componentDocs(access)) {
            List<List<DocLine>> pages = RecipeViewerClient.pages(RecipeViewerClient.docLines(
                    Minecraft.getInstance().font, doc, RecipeViewerClient.DOC_WIDTH), RecipeViewerClient.DOC_LINES);
            for (int page = 0; page < pages.size(); page++) {
                registry.add(new ReiDisplays.ComponentApi(doc.items(), pages.get(page), page, pages.size()));
            }
        }
    }

    @Override
    public void registerEntries(EntryRegistry registry) {
        List<ItemStack> hidden = RecipeViewerContent.hidden();
        Predicate<EntryStack<?>> isHidden = entry -> entry.getType() == VanillaEntryTypes.ITEM && hidden.stream()
                .anyMatch(plain -> ItemStack.isSameItemSameTags(plain, entry.<ItemStack>castValue()));
        registry.removeEntryIf(isHidden);
    }
}
