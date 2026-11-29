package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.PrintItem;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A print and one more item: a block of iron, gold, emerald, diamond or netherite makes it a beacon base; glowstone
 * dust adds 1 to its light level, a glowstone block 4. Doesn't match when it wouldn't change anything, so nothing
 * is used up for nothing.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PrintUpgradeRecipe extends CustomRecipe {

    public PrintUpgradeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static boolean isBeaconBlock(ItemStack stack) {
        return stack.is(Items.IRON_BLOCK) || stack.is(Items.GOLD_BLOCK) || stack.is(Items.EMERALD_BLOCK) ||
                stack.is(Items.DIAMOND_BLOCK) || stack.is(Items.NETHERITE_BLOCK);
    }

    private static @Nullable ItemStack result(CraftingContainer container) {
        ItemStack print = null;
        ItemStack other = null;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (print == null && stack.getItem() instanceof PrintItem) {
                print = stack;
            } else if (other == null) {
                other = stack;
            } else {
                return null;
            }
        }
        if (print == null || other == null) {
            return null;
        }
        PrintData data = PrintItem.data(print);
        PrintData upgraded;
        if (isBeaconBlock(other)) {
            upgraded = data.beaconBase() ? null : data.withBeaconBase(true);
        } else if (other.is(Items.GLOWSTONE_DUST) || other.is(Items.GLOWSTONE)) {
            int light = Math.min(15, data.lightLevel() + (other.is(Items.GLOWSTONE) ? 4 : 1));
            upgraded = light == data.lightLevel() ? null : data.withLightLevel(light);
        } else {
            upgraded = null;
        }
        if (upgraded == null) {
            return null;
        }
        ItemStack result = print.copyWithCount(1);
        upgraded.writeTo(result);
        return result;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return result(container) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        ItemStack result = result(container);
        return result == null ? ItemStack.EMPTY : result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.PRINT_UPGRADE.get();
    }
}
