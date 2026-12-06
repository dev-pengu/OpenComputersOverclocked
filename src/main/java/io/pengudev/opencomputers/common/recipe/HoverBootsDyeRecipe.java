package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.HoverBootsItem;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Hover boots and dyes: the lights' color mixed like leather armor's (dyed boots' own color counts as one dye).
 * Hover boots and a water bucket: the dye washed off.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class HoverBootsDyeRecipe extends CustomRecipe implements ExampleRecipes {

    public HoverBootsDyeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static @Nullable ItemStack result(CraftingContainer container) {
        ItemStack boots = null;
        boolean water = false;
        List<DyeColor> dyes = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            DyeColor dye = DyeColor.getColor(stack);
            if (boots == null && stack.getItem() instanceof HoverBootsItem) {
                boots = stack;
            } else if (dye != null) {
                dyes.add(dye);
            } else if (!water && stack.is(Items.WATER_BUCKET)) {
                water = true;
            } else {
                return null;
            }
        }
        if (boots == null || water == !dyes.isEmpty()) {
            return null;
        }
        ItemStack result = boots.copyWithCount(1);
        if (water) {
            if (!HoverBootsItem.hasColor(boots)) {
                return null;
            }
            HoverBootsItem.removeColor(result);
        } else {
            HoverBootsItem.setColor(result, mix(boots, dyes));
        }
        return result;
    }

    private static int mix(ItemStack boots, List<DyeColor> dyes) {
        int[] sum = new int[3];
        int brightest = 0;
        int count = 0;
        if (HoverBootsItem.hasColor(boots)) {
            int color = HoverBootsItem.color(boots);
            int[] rgb = { (color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF };
            brightest += Math.max(rgb[0], Math.max(rgb[1], rgb[2]));
            for (int c = 0; c < 3; c++) {
                sum[c] += rgb[c];
            }
            count++;
        }
        for (DyeColor dye : dyes) {
            float[] diffuse = dye.getTextureDiffuseColors();
            int[] rgb = { (int) (diffuse[0] * 255), (int) (diffuse[1] * 255), (int) (diffuse[2] * 255) };
            brightest += Math.max(rgb[0], Math.max(rgb[1], rgb[2]));
            for (int c = 0; c < 3; c++) {
                sum[c] += rgb[c];
            }
            count++;
        }
        int[] average = { sum[0] / count, sum[1] / count, sum[2] / count };
        float scale = (float) brightest / count / Math.max(1, Math.max(average[0], Math.max(average[1], average[2])));
        return ((int) (average[0] * scale) << 16) | ((int) (average[1] * scale) << 8) | (int) (average[2] * scale);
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
        ItemStack boots = new ItemStack(OCItems.HOVER_BOOTS.get());
        ExampleRecipes.Builder examples = ExampleRecipes.examplesOf(this);
        for (DyeColor color : DyeColor.values()) {
            ItemStack dyed = boots.copy();
            HoverBootsItem.setColor(dyed, mix(boots, List.of(color)));
            examples.add(color.getSerializedName(), dyed, boots, color.getTag());
        }
        ItemStack dyed = boots.copy();
        HoverBootsItem.setColor(dyed, mix(boots, List.of(DyeColor.RED)));
        return examples.add("wash", boots, dyed, Items.WATER_BUCKET).build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.HOVER_BOOTS_DYE.get();
    }
}
