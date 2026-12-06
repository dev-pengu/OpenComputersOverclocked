package io.pengudev.opencomputers.integration.jei;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.ModIntegration;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewers;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
@JeiPlugin
public class OCJEIPlugin implements IModPlugin {

    /**
     * Whether to skip: REI or EMI is installed, which run JEI plugins like this one too and have
     * their own.
     */
    private static boolean inactive() {
        return ModIntegration.REI.isLoaded() || ModIntegration.EMI.isLoaded();
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Constants.resource("jei_plugin");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        if (inactive()) {
            return;
        }
        RecipeViewerContent.variants(RegistryAccess.EMPTY)
                .keySet()
                .forEach(
                        item -> registration.registerSubtypeInterpreter(
                                item,
                                (stack, context) -> {
                                    List<ItemStack> variants = variants().getOrDefault(stack.getItem(), List.of());
                                    for (int i = 0; i < variants.size(); i++) {
                                        if (ItemStack.isSameItemSameTags(variants.get(i), stack)) {
                                            return "variant" + i;
                                        }
                                    }
                                    return IIngredientSubtypeInterpreter.NONE;
                                }));
    }

    private static @Nullable RegistryAccess variantsAccess;
    private static Map<Item, List<ItemStack>> variants = Map.of();

    private static synchronized Map<Item, List<ItemStack>> variants() {
        RegistryAccess access = RecipeViewerClient.registryAccess();
        if (access != variantsAccess) {
            variantsAccess = access;
            variants = RecipeViewerContent.variants(access);
        }
        return variants;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (inactive()) {
            return;
        }
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new JeiManualCategory(helper), new JeiComponentApiCategory(helper));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (inactive()) {
            return;
        }
        registration.addRecipeCatalyst(new ItemStack(OCItems.DATA_PAD.get()), JeiManualCategory.TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (inactive() || level == null) {
            return;
        }
        RegistryAccess access = level.registryAccess();
        registration.addRecipes(
                RecipeTypes.CRAFTING, RecipeViewerContent.examples(level.getRecipeManager(), access));
        registration.addRecipes(JeiManualCategory.TYPE, RecipeViewerContent.manualUsages(access));
        registration.addRecipes(
                JeiComponentApiCategory.TYPE, RecipeViewerContent.componentDocs(access));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        if (inactive()) {
            return;
        }
        runtime
                .getIngredientManager()
                .removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, RecipeViewerContent.hidden());
        RecipeViewers.set(new RecipeViewers.Viewer() {

            @Override
            public boolean showRecipes(ItemStack stack) {
                return show(runtime, RecipeIngredientRole.OUTPUT, stack);
            }

            @Override
            public boolean showUses(ItemStack stack) {
                return show(runtime, RecipeIngredientRole.INPUT, stack);
            }
        });
    }

    @Override
    public void onRuntimeUnavailable() {
        if (!inactive()) {
            RecipeViewers.set(null);
        }
    }

    private static boolean show(IJeiRuntime runtime, RecipeIngredientRole role, ItemStack stack) {
        runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory()
                .createFocus(role, VanillaTypes.ITEM_STACK, stack));
        return true;
    }
}
