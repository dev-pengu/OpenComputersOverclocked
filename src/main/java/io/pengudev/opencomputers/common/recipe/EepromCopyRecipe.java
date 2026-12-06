package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;
import io.pengudev.opencomputers.server.component.EEPROM;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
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

/**
 * Two EEPROMs, anywhere in the grid: two copies of the one with data on it (its code, data, label and whether it's
 * read only). One with code wins over one that only has data (e.g. a blank one that was in a computer); if both
 * have code, the first one wins.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class EepromCopyRecipe extends CustomRecipe implements ExampleRecipes {

    public EepromCopyRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static @Nullable ItemStack source(CraftingContainer container) {
        int eeproms = 0;
        ItemStack source = null;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(OCItems.EEPROM.get())) {
                return null;
            }
            eeproms++;
            if (source == null && stack.hasTag() || hasCode(stack) && !hasCode(source)) {
                source = stack;
            }
        }
        return eeproms == 2 ? source : null;
    }

    private static boolean hasCode(@Nullable ItemStack stack) {
        CompoundTag data = stack == null ? null : stack.getTagElement(ItemTooltips.TAG_DATA);
        return data != null && data.getByteArray(EEPROM.TAG_CODE).length > 0;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return source(container) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        ItemStack source = source(container);
        if (source == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = source.copyWithCount(2);
        CompoundTag data = result.getTagElement(ItemTooltips.TAG_DATA);
        if (data != null) {
            data.getCompound("node").remove("address");
        }
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public List<CraftingRecipe> examples(RegistryAccess access) {
        ItemStack bios = OCItems.EEPROM.get().luaBios();
        return ExampleRecipes.examplesOf(this)
                .add("copy", bios.copyWithCount(2), bios, OCItems.EEPROM.get())
                .build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.EEPROM_COPY.get();
    }
}
