package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class LootDiskRecipe extends ShapelessRecipe {

    private final ItemStack floppy;

    public LootDiskRecipe(ShapelessRecipe recipe) {
        super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY),
                recipe.getIngredients());
        this.floppy = recipe.getResultItem(RegistryAccess.EMPTY);
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        return getResultItem(access).copy();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        ResourceLocation disk = floppy.getTag() == null ? null :
                ResourceLocation.tryParse(floppy.getTag().getString(LootDisks.TAG_LOOT_FACTORY));
        if (disk == null) {
            return floppy;
        }
        ItemStack stack = LootDisks.createItemStack(access, disk, floppy.getItem());
        return stack.isEmpty() ? floppy : stack;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.LOOT_DISK.get();
    }
}
