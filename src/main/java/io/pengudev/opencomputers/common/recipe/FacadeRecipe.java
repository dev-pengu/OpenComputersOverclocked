package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.item.FacadeItem;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Four facades of a block, from the block surrounded by four iron nuggets (above, below, left and right; corners
 * empty). Any block {@link Facades#isValid} works, so it can't be a plain shaped recipe. Off if AE2's facades replace
 * ours ({@link Facades#ae2Replaces}).
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class FacadeRecipe extends CustomRecipe implements ExampleRecipes {

    public static final int COUNT = 4;
    public static final TagKey<Item> IRON_NUGGETS = ItemTags.create(new ResourceLocation("forge", "nuggets/iron"));

    public FacadeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static ItemStack result(CraftingContainer grid) {
        if (grid.getWidth() != 3 || grid.getHeight() != 3 || Facades.ae2Replaces()) {
            return ItemStack.EMPTY;
        }
        for (int slot : new int[] { 0, 2, 6, 8 }) {
            if (!grid.getItem(slot).isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        for (int slot : new int[] { 1, 3, 5, 7 }) {
            if (!grid.getItem(slot).is(IRON_NUGGETS)) {
                return ItemStack.EMPTY;
            }
        }
        ItemStack block = grid.getItem(4);
        if (block.hasTag() || !Facades.isValid(block.getItem())) {
            return ItemStack.EMPTY;
        }
        return FacadeItem.stack(((BlockItem) block.getItem()).getBlock()).copyWithCount(COUNT);
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return !result(grid).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
        return result(grid);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public List<CraftingRecipe> examples(RegistryAccess access) {
        if (Facades.ae2Replaces()) {
            return List.of();
        }
        return List.of(example("stone", Items.STONE), example("glass", Items.GLASS),
                example("oak_planks", Items.OAK_PLANKS));
    }

    private ShapedRecipe example(String name, Item block) {
        Ingredient nugget = Ingredient.of(IRON_NUGGETS);
        NonNullList<Ingredient> ingredients = NonNullList.of(Ingredient.EMPTY,
                Ingredient.EMPTY, nugget, Ingredient.EMPTY,
                nugget, Ingredient.of(block), nugget,
                Ingredient.EMPTY, nugget, Ingredient.EMPTY);
        ResourceLocation id = new ResourceLocation(getId().getNamespace(), getId().getPath() + "/" + name);
        return new ShapedRecipe(id, "", CraftingBookCategory.MISC, 3, 3, ingredients,
                FacadeItem.stack(Block.byItem(block)).copyWithCount(COUNT));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.FACADE.get();
    }
}
