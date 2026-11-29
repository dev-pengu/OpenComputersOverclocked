package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CompoundIngredient;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class LootDiskCyclingRecipe extends CustomRecipe implements ExampleRecipes {

    public LootDiskCyclingRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static @Nullable ItemStack lootDisk(CraftingContainer container) {
        ItemStack disk = null;
        boolean wrench = false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (disk == null && stack.is(OCItems.FLOPPY_DISK.get()) && LootDisks.isLootDisk(stack)) {
                disk = stack;
            } else if (!wrench && Wrenches.isWrench(stack)) {
                wrench = true;
            } else {
                return null;
            }
        }
        return wrench ? disk : null;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return ConfigModules.get(ComputerConfig.class).lootRecrafting && lootDisk(container) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        ItemStack disk = lootDisk(container);
        List<ItemStack> disks = LootDisks.all(access, OCItems.FLOPPY_DISK.get());
        if (disk == null || disks.isEmpty()) {
            return ItemStack.EMPTY;
        }
        String factory = LootDisks.factory(disk);
        int index = 0;
        while (index < disks.size() && !LootDisks.factory(disks.get(index)).equals(factory)) {
            index++;
        }
        return disks.get(index >= disks.size() ? 0 : (index + 1) % disks.size()).copy();
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(container);
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (Wrenches.isWrench(container.getItem(i))) {
                remaining.set(i, container.getItem(i).copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public List<CraftingRecipe> examples(RegistryAccess access) {
        if (!ConfigModules.get(ComputerConfig.class).lootRecrafting) {
            return List.of();
        }
        List<ItemStack> disks = LootDisks.all(access, OCItems.FLOPPY_DISK.get());
        Ingredient wrench = CompoundIngredient.of(Ingredient.of(OCItems.WRENCH.get()),
                Ingredient.of(Wrenches.TOOLS_WRENCH), Ingredient.of(Wrenches.WRENCHES));
        ExampleRecipes.Builder examples = ExampleRecipes.examplesOf(this);
        for (int i = 0; disks.size() > 1 && i < disks.size(); i++) {
            examples.add(String.valueOf(i), disks.get((i + 1) % disks.size()), disks.get(i), wrench);
        }
        return examples.build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.LOOT_DISK_CYCLING.get();
    }
}
