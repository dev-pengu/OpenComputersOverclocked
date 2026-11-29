package io.pengudev.opencomputers.common.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.crafting.StrictNBTIngredient;

import java.util.ArrayList;
import java.util.List;

/**
 * A special crafting recipe, one recipe viewers can't show since it works out its result from the grid, that
 * gives them examples of what it does instead.
 */
public interface ExampleRecipes {

    /**
     * Examples of what the recipe does, as plain shapeless recipes for recipe viewers to show in its place. Never
     * registered as recipes themselves.
     */
    List<CraftingRecipe> examples(RegistryAccess access);

    static Builder examplesOf(CraftingRecipe recipe) {
        return new Builder(recipe);
    }

    /** Collects the examples of a recipe, each with an id of its own below the recipe's. */
    final class Builder {

        private final CraftingRecipe recipe;
        private final List<CraftingRecipe> examples = new ArrayList<>();

        private Builder(CraftingRecipe recipe) {
            this.recipe = recipe;
        }

        /**
         * Adds an example.
         *
         * @param inputs each an {@link Ingredient}, an {@link ItemStack} (matched with its NBT), an {@link ItemLike}
         *               or an item {@link TagKey}
         */
        public Builder add(String name, ItemStack result, Object... inputs) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            for (Object input : inputs) {
                ingredients.add(ingredient(input));
            }
            ResourceLocation id = recipe.getId();
            ResourceLocation example = new ResourceLocation(id.getNamespace(), id.getPath() + "/" + name);
            examples.add(new ShapelessRecipe(example, "", CraftingBookCategory.MISC, result, ingredients));
            return this;
        }

        /**
         * Adds an example with the result the recipe crafts from the inputs (the first stack of each), for results
         * that are more than a change of the inputs, like a device with an EEPROM swapped in.
         */
        public Builder addCrafted(String name, RegistryAccess access, Object... inputs) {
            CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {

                @Override
                public ItemStack quickMoveStack(Player player, int slot) {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean stillValid(Player player) {
                    return true;
                }
            }, 3, 3);
            for (int i = 0; i < inputs.length; i++) {
                ItemStack[] stacks = ingredient(inputs[i]).getItems();
                grid.setItem(i, stacks.length == 0 ? ItemStack.EMPTY : stacks[0].copy());
            }
            ItemStack result = recipe.assemble(grid, access);
            return result.isEmpty() ? this : add(name, result, inputs);
        }

        public List<CraftingRecipe> build() {
            return List.copyOf(examples);
        }

        @SuppressWarnings("unchecked")
        private static Ingredient ingredient(Object input) {
            if (input instanceof Ingredient ingredient) {
                return ingredient;
            }
            if (input instanceof ItemStack stack) {
                return stack.hasTag() ? StrictNBTIngredient.of(stack) : Ingredient.of(stack);
            }
            if (input instanceof ItemLike item) {
                return Ingredient.of(item);
            }
            if (input instanceof TagKey<?> tag) {
                return Ingredient.of((TagKey<Item>) tag);
            }
            throw new IllegalArgumentException("Not an ingredient: " + input);
        }
    }
}
