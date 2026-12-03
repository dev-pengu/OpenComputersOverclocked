package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.recipe.EepromCopyRecipe;
import io.pengudev.opencomputers.common.recipe.EepromSwapRecipe;
import io.pengudev.opencomputers.common.recipe.FacadeRecipe;
import io.pengudev.opencomputers.common.recipe.FloppyDyeRecipe;
import io.pengudev.opencomputers.common.recipe.FormatRecipe;
import io.pengudev.opencomputers.common.recipe.HoverBootsDyeRecipe;
import io.pengudev.opencomputers.common.recipe.LinkedCardPairRecipe;
import io.pengudev.opencomputers.common.recipe.LinkedCardRecipe;
import io.pengudev.opencomputers.common.recipe.LootDiskCyclingRecipe;
import io.pengudev.opencomputers.common.recipe.LootDiskRecipe;
import io.pengudev.opencomputers.common.recipe.LuaBiosRecipe;
import io.pengudev.opencomputers.common.recipe.NavigationUpgradeMapRecipe;
import io.pengudev.opencomputers.common.recipe.NavigationUpgradeRecipe;
import io.pengudev.opencomputers.common.recipe.PrintUpgradeRecipe;
import io.pengudev.opencomputers.common.recipe.WrappedRecipeSerializer;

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

    public static final RegistryEntry<RecipeSerializer<FloppyDyeRecipe>> FLOPPY_DYE = OCRegistration.REGISTRATE
            .simple("floppy_dye", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(FloppyDyeRecipe::new));

    public static final RegistryEntry<RecipeSerializer<HoverBootsDyeRecipe>> HOVER_BOOTS_DYE = OCRegistration.REGISTRATE
            .simple("hover_boots_dye", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(HoverBootsDyeRecipe::new));

    public static final RegistryEntry<RecipeSerializer<PrintUpgradeRecipe>> PRINT_UPGRADE = OCRegistration.REGISTRATE
            .simple("print_upgrade", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(PrintUpgradeRecipe::new));

    public static final RegistryEntry<RecipeSerializer<FormatRecipe>> FORMAT = OCRegistration.REGISTRATE
            .simple("format", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(FormatRecipe::new));

    public static final RegistryEntry<RecipeSerializer<FacadeRecipe>> FACADE = OCRegistration.REGISTRATE
            .simple("facade", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(FacadeRecipe::new));

    public static final RegistryEntry<RecipeSerializer<LinkedCardPairRecipe>> LINKED_CARD_PAIR = OCRegistration.REGISTRATE
            .simple("linked_card_pair", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(LinkedCardPairRecipe::new));

    // Written like vanilla shaped/shapeless recipes, doing more with their results.

    public static final RegistryEntry<RecipeSerializer<LinkedCardRecipe>> LINKED_CARD = OCRegistration.REGISTRATE
            .simple("linked_card", Registries.RECIPE_SERIALIZER,
                    () -> new WrappedRecipeSerializer<>(RecipeSerializer.SHAPED_RECIPE, LinkedCardRecipe::new));

    public static final RegistryEntry<RecipeSerializer<NavigationUpgradeRecipe>> NAVIGATION_UPGRADE = OCRegistration.REGISTRATE
            .simple("navigation_upgrade", Registries.RECIPE_SERIALIZER,
                    () -> new WrappedRecipeSerializer<>(RecipeSerializer.SHAPED_RECIPE, NavigationUpgradeRecipe::new));

    public static final RegistryEntry<RecipeSerializer<LuaBiosRecipe>> LUA_BIOS = OCRegistration.REGISTRATE
            .simple("lua_bios", Registries.RECIPE_SERIALIZER,
                    () -> new WrappedRecipeSerializer<>(RecipeSerializer.SHAPELESS_RECIPE, LuaBiosRecipe::new));

    public static final RegistryEntry<RecipeSerializer<LootDiskRecipe>> LOOT_DISK = OCRegistration.REGISTRATE
            .simple("loot_disk", Registries.RECIPE_SERIALIZER,
                    () -> new WrappedRecipeSerializer<>(RecipeSerializer.SHAPELESS_RECIPE, LootDiskRecipe::new));

    public static void init() {}
}
