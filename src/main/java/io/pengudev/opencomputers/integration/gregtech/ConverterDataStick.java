package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.driver.Converter;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.utils.ResearchManager;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data sticks, orbs and modules holding research: what was researched, and the recipes it unlocks.
 */
public final class ConverterDataStick implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ItemStack stack) || stack.isEmpty()) {
            return null;
        }
        ResearchManager.ResearchItem research = ResearchManager.readResearchId(stack);
        if (research == null) {
            return null;
        }
        List<String> recipes = new ArrayList<>();
        Collection<GTRecipe> unlocked = research.recipeType().getDataStickEntry(research.researchId());
        if (unlocked != null) {
            unlocked.forEach(recipe -> recipes.add(recipe.id.toString()));
        }
        Map<Object, Object> output = new HashMap<>();
        output.put("id", research.researchId());
        output.put("recipeType", research.recipeType().registryName.toString());
        output.put("recipes", recipes);
        return Map.of("research", output);
    }
}
