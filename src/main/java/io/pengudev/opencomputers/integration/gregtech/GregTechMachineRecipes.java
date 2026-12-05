package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.common.manual.MachineRecipes;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** GregTech's assembler recipes, which its recipe set makes some items with, as the manual shows them. */
final class GregTechMachineRecipes {

    private GregTechMachineRecipes() {}

    static Optional<MachineRecipes.View> view(Recipe<?> recipe) {
        if (!(recipe instanceof GTRecipe gt) || gt.recipeType != GTRecipeTypes.ASSEMBLER_RECIPES) {
            return Optional.empty();
        }
        List<List<ItemStack>> inputs = new ArrayList<>();
        for (Ingredient ingredient : RecipeHelper.getInputContents(gt, ItemRecipeCapability.CAP)) {
            int amount = ingredient instanceof SizedIngredient sized ? sized.getAmount() : 1;
            Ingredient inner = SizedIngredient.getInner(ingredient);
            inputs.add(Arrays.stream(inner.getItems()).map(stack -> stack.copyWithCount(amount)).toList());
        }
        List<ItemStack> outputs = RecipeHelper.getOutputItems(gt);
        if (outputs.isEmpty()) {
            return Optional.empty();
        }
        int tier = Math.max(GTValues.ULV, Math.min(RecipeHelper.getRecipeEUtTier(gt), GTMachines.ASSEMBLER.length - 1));
        ItemStack machine = GTMachines.ASSEMBLER[tier] != null ? GTMachines.ASSEMBLER[tier].asStack() :
                GTMachines.ASSEMBLER[GTValues.LV].asStack();
        long eut = RecipeHelper.getRealEUt(gt).getTotalEU();
        Component detail = Component.literal(String.format(Locale.ROOT, "%d EU/t (%s), %s s", eut,
                GTValues.VN[Math.max(0, RecipeHelper.getRecipeEUtTier(gt))], seconds(gt.duration)));
        return Optional.of(new MachineRecipes.View(machine, inputs, outputs.get(0), detail));
    }

    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.format(Locale.ROOT, "%.2f", ticks / 20.0)
                .replaceAll("0+$", "");
    }
}
