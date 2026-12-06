package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class FloppyDyeRecipe extends CustomRecipe implements ExampleRecipes {

    public FloppyDyeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static @Nullable ItemStack result(CraftingContainer container) {
        ItemStack floppy = null;
        DyeColor color = null;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            DyeColor dye = DyeColor.getColor(stack);
            if (floppy == null && stack.is(OCItems.FLOPPY_DISK.get())) {
                floppy = stack;
            } else if (color == null && dye != null) {
                color = dye;
            } else {
                return null;
            }
        }
        if (floppy == null || color == null || FloppyDiskItem.getColor(floppy) == color) {
            return null;
        }
        return FloppyDiskItem.setColor(floppy.copyWithCount(1), color);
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
    public List<CraftingRecipe> examples(RegistryAccess access) {
        ItemStack floppy = new ItemStack(OCItems.FLOPPY_DISK.get());
        ExampleRecipes.Builder examples = ExampleRecipes.examplesOf(this);
        for (DyeColor color : DyeColor.values()) {
            if (color != FloppyDiskItem.DEFAULT_COLOR) {
                examples.add(color.getSerializedName(), FloppyDiskItem.setColor(floppy.copy(), color), floppy,
                        color.getTag());
            }
        }
        return examples.build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.FLOPPY_DYE.get();
    }
}
