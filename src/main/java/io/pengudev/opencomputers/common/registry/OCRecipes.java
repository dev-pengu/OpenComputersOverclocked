package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.recipe.NavigationUpgradeMapRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import com.tterrag.registrate.util.entry.RegistryEntry;

public class OCRecipes {

    public static final RegistryEntry<RecipeSerializer<NavigationUpgradeMapRecipe>> NAVIGATION_UPGRADE_MAP = OCRegistration.REGISTRATE
            .simple("navigation_upgrade_map", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(NavigationUpgradeMapRecipe::new));

    public static void init() {}
}
