package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.NavigationUpgradeItem;
import io.pengudev.opencomputers.common.item.data.NavigationUpgradeData;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;

/** A navigation upgrade and a filled map, anywhere in the grid: the upgrade, bound to the map. */
public class NavigationUpgradeMapRecipe extends CustomRecipe implements ExampleRecipes {

    public NavigationUpgradeMapRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static ItemStack[] parts(CraftingContainer container) {
        ItemStack upgrade = ItemStack.EMPTY;
        ItemStack map = ItemStack.EMPTY;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof NavigationUpgradeItem && upgrade.isEmpty()) {
                upgrade = stack;
            } else if (stack.is(Items.FILLED_MAP) && map.isEmpty()) {
                map = stack;
            } else {
                return null;
            }
        }
        return upgrade.isEmpty() || map.isEmpty() ? null : new ItemStack[] { upgrade, map };
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return parts(container) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        ItemStack[] parts = parts(container);
        if (parts == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = parts[0].copyWithCount(1);
        NavigationUpgradeData.setMap(result, parts[1]);
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public List<CraftingRecipe> examples(RegistryAccess access) {
        return ExampleRecipes.examplesOf(this)
                .addCrafted("map", access, OCItems.NAVIGATION_UPGRADE.get(), Items.FILLED_MAP)
                .build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.NAVIGATION_UPGRADE_MAP.get();
    }
}
