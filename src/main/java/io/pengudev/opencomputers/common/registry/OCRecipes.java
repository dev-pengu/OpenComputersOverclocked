package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.recipe.EepromCopyRecipe;
import io.pengudev.opencomputers.common.recipe.EepromSwapRecipe;
import io.pengudev.opencomputers.common.recipe.LootDiskCyclingRecipe;
import io.pengudev.opencomputers.common.recipe.NavigationUpgradeMapRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import com.tterrag.registrate.util.entry.RegistryEntry;

public class OCRecipes {

    public static final RegistryEntry<RecipeSerializer<NavigationUpgradeMapRecipe>> NAVIGATION_UPGRADE_MAP = OCRegistration.REGISTRATE
            .simple("navigation_upgrade_map", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(NavigationUpgradeMapRecipe::new));

    public static final RegistryEntry<RecipeSerializer<EepromSwapRecipe>> EEPROM_SWAP = OCRegistration.REGISTRATE
            .simple("eeprom_swap", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(EepromSwapRecipe::new));

    public static final RegistryEntry<RecipeSerializer<EepromCopyRecipe>> EEPROM_COPY = OCRegistration.REGISTRATE
            .simple("eeprom_copy", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(EepromCopyRecipe::new));

    public static final RegistryEntry<RecipeSerializer<LootDiskCyclingRecipe>> LOOT_DISK_CYCLING = OCRegistration.REGISTRATE
            .simple("loot_disk_cycling", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(LootDiskCyclingRecipe::new));

    public static void init() {}
}
