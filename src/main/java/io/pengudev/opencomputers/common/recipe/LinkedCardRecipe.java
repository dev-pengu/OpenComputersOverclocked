package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.common.registry.OCRecipes;
import io.pengudev.opencomputers.server.component.LinkedCard;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.UUID;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class LinkedCardRecipe extends ShapedRecipe {

    public LinkedCardRecipe(ShapedRecipe recipe) {
        super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(),
                recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.showNotification());
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        return withNewTunnel(super.assemble(container, access));
    }

    /** The cards, on a new tunnel of their own. */
    static ItemStack withNewTunnel(ItemStack cards) {
        CompoundTag data = cards.getOrCreateTagElement(ItemTooltips.TAG_DATA);
        data.putString(LinkedCard.TAG_TUNNEL, UUID.randomUUID().toString());
        return cards;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.LINKED_CARD.get();
    }
}
