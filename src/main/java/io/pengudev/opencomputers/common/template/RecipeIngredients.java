package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.ForgeRegistries;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** What an item is crafted from, for the disassembler. */
public final class RecipeIngredients {

    private static final Logger LOGGER = LoggerFactory.getLogger(RecipeIngredients.class);

    private RecipeIngredients() {}

    /**
     * The ingredients of the first crafting recipe for the item that uses no blacklisted item, one stack per item,
     * divided by how many the recipe makes. Ingredients the crafting grid gives back, like buckets, are left out,
     * since only the container would come out. Empty if there's no such recipe, or if the item is one of its own
     * ingredients (which would make for an endless source of it).
     */
    public static List<ItemStack> of(ItemStack stack, RecipeManager recipes, RegistryAccess access) {
        try {
            List<String> blacklist = Arrays.asList(ConfigModules.get(ComputerConfig.class).disassemblerInputBlacklist);
            for (CraftingRecipe recipe : recipes.getAllRecipesFor(RecipeType.CRAFTING)) {
                ItemStack output = recipe.getResultItem(access);
                if (output.isEmpty() || !ItemStack.isSameItem(output, stack)) {
                    continue;
                }
                List<ItemStack> inputs = new ArrayList<>();
                boolean blacklisted = false;
                for (Ingredient ingredient : recipe.getIngredients()) {
                    ItemStack[] options = ingredient.getItems();
                    if (options.length == 0) {
                        continue;
                    }
                    ItemStack input = options[0].copyWithCount(1);
                    if (blacklist.contains(String.valueOf(ForgeRegistries.ITEMS.getKey(input.getItem())))) {
                        blacklisted = true;
                        break;
                    }
                    if (!input.hasCraftingRemainingItem()) {
                        inputs.add(input);
                    }
                }
                if (!blacklisted) {
                    return split(stack, inputs, output.getCount());
                }
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Whoops, something went wrong when trying to figure out an item's parts.", e);
        }
        return List.of();
    }

    private static List<ItemStack> split(ItemStack stack, List<ItemStack> inputs, int outputCount) {
        if (inputs.stream().anyMatch(input -> ItemStack.isSameItem(input, stack))) {
            return List.of();
        }
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack input : inputs) {
            merged.stream().filter(entry -> ItemStack.isSameItemSameTags(entry, input)).findFirst()
                    .ifPresentOrElse(entry -> entry.grow(input.getCount()), () -> merged.add(input.copy()));
        }
        List<ItemStack> parts = new ArrayList<>();
        for (ItemStack entry : merged) {
            for (int i = 0; i < entry.getCount() / outputCount; i++) {
                parts.add(entry.copyWithCount(1));
            }
        }
        return parts;
    }
}
