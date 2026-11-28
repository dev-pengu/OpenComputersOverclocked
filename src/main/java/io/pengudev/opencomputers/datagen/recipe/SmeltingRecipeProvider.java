package io.pengudev.opencomputers.datagen.recipe;

import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class SmeltingRecipeProvider extends OpenComputersRecipeProvider {

    public SmeltingRecipeProvider(PackOutput packOutput) {
        super(packOutput);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
        SimpleCookingRecipeBuilder.smelting(
                Ingredient.of(OCItems.RAW_CIRCUIT_BOARD),
                RecipeCategory.MISC,
                OCItems.PRINTED_CIRCUIT_BOARD,
                0.1f,
                200)
                .unlockedBy("has_raw_circuit_board", has(OCItems.RAW_CIRCUIT_BOARD))
                .save(consumer);
    }

    @Override
    public String getName() {
        return "Open Computers smelting recipes";
    }
}
