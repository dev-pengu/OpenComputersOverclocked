package io.pengudev.opencomputers.integration.emi;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient.DocLine;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ComponentDoc;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ManualUsage;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerText;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import java.util.List;

@EmiEntrypoint
public class OCEMIPlugin implements EmiPlugin {

    public static final EmiRecipeCategory MANUAL = new Category("manual",
            EmiStack.of(OCItems.DATA_PAD.get()), RecipeViewerText.MANUAL.text());
    public static final EmiRecipeCategory COMPONENT_API = new Category("component_api",
            EmiStack.of(OCItems.CPU0.get()), RecipeViewerText.COMPONENT_API.text());

    @Override
    public void register(EmiRegistry registry) {
        RecipeViewers.set(new RecipeViewers.Viewer() {

            @Override
            public boolean showRecipes(ItemStack stack) {
                // Empty while EMI is still loading, which takes a while in big packs; it shows nothing then.
                if (EmiApi.getRecipeManager().getRecipesByOutput(EmiStack.of(stack)).isEmpty()) {
                    return false;
                }
                EmiApi.displayRecipes(EmiStack.of(stack));
                return true;
            }

            @Override
            public boolean showUses(ItemStack stack) {
                if (EmiApi.getRecipeManager().getRecipesByInput(EmiStack.of(stack)).isEmpty()) {
                    return false;
                }
                EmiApi.displayUses(EmiStack.of(stack));
                return true;
            }
        });
        registry.addCategory(MANUAL);
        registry.addCategory(COMPONENT_API);
        registry.addWorkstation(MANUAL, EmiStack.of(OCItems.DATA_PAD.get()));

        List<ItemStack> hidden = RecipeViewerContent.hidden();
        registry.removeEmiStacks(stack -> hidden.stream()
                .anyMatch(plain -> ItemStack.isSameItemSameTags(plain, stack.getItemStack())));

        ClientLevel level = Minecraft.getInstance().level;
        RegistryAccess access = level == null ? RegistryAccess.EMPTY : level.registryAccess();
        for (CraftingRecipe example : RecipeViewerContent.examples(registry.getRecipeManager(), access)) {
            List<EmiIngredient> inputs = example.getIngredients().stream().map(EmiIngredient::of).toList();
            registry.addRecipe(new EmiCraftingRecipe(inputs, EmiStack.of(example.getResultItem(access)),
                    synthetic(example.getId()), true));
        }

        List<ManualUsage> usages = RecipeViewerContent.manualUsages(access);
        for (int i = 0; i < usages.size(); i++) {
            registry.addRecipe(new EmiManualRecipe(Constants.resource("/manual/" + i), usages.get(i)));
        }

        List<ComponentDoc> docs = RecipeViewerContent.componentDocs(access);
        for (int i = 0; i < docs.size(); i++) {
            ComponentDoc doc = docs.get(i);
            List<List<DocLine>> pages = RecipeViewerClient.pages(RecipeViewerClient.docLines(
                    Minecraft.getInstance().font, doc, RecipeViewerClient.DOC_WIDTH), RecipeViewerClient.DOC_LINES);
            for (int page = 0; page < pages.size(); page++) {
                registry.addRecipe(new EmiComponentApiRecipe(
                        Constants.resource("/component_api/" + i + "/" + page), doc, pages.get(page), page,
                        pages.size()));
            }
        }
    }

    private static ResourceLocation synthetic(ResourceLocation id) {
        return new ResourceLocation(id.getNamespace(), "/" + id.getPath());
    }

    private static final class Category extends EmiRecipeCategory {

        private final Component name;

        Category(String id, EmiStack icon, Component name) {
            super(Constants.resource(id), icon);
            this.name = name;
        }

        @Override
        public Component getName() {
            return name;
        }
    }
}
