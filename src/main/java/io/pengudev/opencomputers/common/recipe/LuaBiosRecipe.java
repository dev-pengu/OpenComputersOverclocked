package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class LuaBiosRecipe extends ShapelessRecipe {

    private ItemStack bios;

    public LuaBiosRecipe(ShapelessRecipe recipe) {
        super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY),
                recipe.getIngredients());
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        return getResultItem(access).copy();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        if (bios == null) {
            bios = OCItems.EEPROM.get().luaBios();
        }
        return bios;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.LUA_BIOS.get();
    }
}
