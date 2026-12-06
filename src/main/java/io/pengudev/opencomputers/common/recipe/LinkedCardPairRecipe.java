package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class LinkedCardPairRecipe extends CustomRecipe implements ExampleRecipes {

    public LinkedCardPairRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        int cards = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(OCItems.LINKED_CARD.get())) {
                return false;
            }
            cards++;
        }
        return cards == 2;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        return LinkedCardRecipe.withNewTunnel(new ItemStack(OCItems.LINKED_CARD.get(), 2));
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public List<CraftingRecipe> examples(RegistryAccess access) {
        ItemStack card = new ItemStack(OCItems.LINKED_CARD.get());
        return ExampleRecipes.examplesOf(this).add("pair", card.copyWithCount(2), card, card).build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.LINKED_CARD_PAIR.get();
    }
}
