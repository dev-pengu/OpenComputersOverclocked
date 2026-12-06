package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.item.HardDiskDriveItem;
import io.pengudev.opencomputers.common.loot.LootDisks;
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

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class FormatRecipe extends CustomRecipe implements ExampleRecipes {

    public FormatRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static @Nullable ItemStack result(CraftingContainer container) {
        ItemStack input = null;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (input != null) {
                return null;
            }
            input = stack;
        }
        if (input == null || !input.hasTag()) {
            return null;
        }
        ItemStack result;
        if (input.is(OCItems.FLOPPY_DISK.get())) {
            result = FloppyDiskItem.setColor(new ItemStack(input.getItem()), FloppyDiskItem.getColor(input));
        } else if (input.getItem() instanceof HardDiskDriveItem || input.is(OCItems.EEPROM.get())) {
            result = new ItemStack(input.getItem());
        } else {
            return null;
        }
        // Nothing to format, e.g. a colored blank floppy.
        return ItemStack.isSameItemSameTags(input, result) ? null : result;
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
        return width * height >= 1;
    }

    @Override
    public List<CraftingRecipe> examples(RegistryAccess access) {
        ExampleRecipes.Builder examples = ExampleRecipes.examplesOf(this);
        examples.add("eeprom", new ItemStack(OCItems.EEPROM.get()), OCItems.EEPROM.get().luaBios());
        List<ItemStack> disks = LootDisks.all(access, OCItems.FLOPPY_DISK.get());
        if (!disks.isEmpty()) {
            ItemStack disk = disks.get(0);
            examples.add("floppy",
                    FloppyDiskItem.setColor(new ItemStack(disk.getItem()), FloppyDiskItem.getColor(disk)), disk);
        }
        return examples.build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.FORMAT.get();
    }
}
