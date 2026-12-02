package io.pengudev.opencomputers.datagen.recipe;

import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.common.recipe.RecipeSetCondition;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Collects the recipes of each {@link RecipeSet}, then writes one file per recipe id. A set without its own recipe
 * for an id uses the one of the set it builds on, else the default one. An id whose recipe is the same in every set
 * is written as is; otherwise it's a {@code forge:conditional} recipe picking the variant by
 * {@link RecipeSetCondition}, and the sets without one don't have the recipe.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
final class RecipeSets {

    private final Map<RecipeSet, Map<ResourceLocation, FinishedRecipe>> recipes = new EnumMap<>(RecipeSet.class);

    RecipeSets() {
        for (RecipeSet set : RecipeSet.values()) {
            recipes.put(set, new LinkedHashMap<>());
        }
    }

    Consumer<FinishedRecipe> of(RecipeSet set) {
        return recipe -> {
            if (recipes.get(set).put(recipe.getId(), recipe) != null) {
                throw new IllegalArgumentException("Duplicate " + set.serializedName() + " recipe " + recipe.getId());
            }
        };
    }

    void write(Consumer<FinishedRecipe> consumer) {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        recipes.values().forEach(set -> ids.addAll(set.keySet()));
        for (ResourceLocation id : ids) {
            Map<String, Variant> variants = new LinkedHashMap<>();
            for (RecipeSet set : RecipeSet.values()) {
                FinishedRecipe recipe = recipe(set, id);
                if (recipe != null) {
                    variants.computeIfAbsent(recipe.serializeRecipe().toString(), json -> new Variant(recipe)).sets
                            .add(set);
                }
            }
            List<Variant> distinct = new ArrayList<>(variants.values());
            if (distinct.size() == 1 && distinct.get(0).sets.size() == RecipeSet.values().length) {
                consumer.accept(distinct.get(0).recipe);
            } else {
                consumer.accept(new Conditional(id, distinct));
            }
        }
    }

    /** A set's recipe: its own, else the one of the set it builds on, ..., else the default one. */
    private @Nullable FinishedRecipe recipe(RecipeSet set, ResourceLocation id) {
        for (RecipeSet current = set; current != null; current = current.parent()) {
            FinishedRecipe recipe = recipes.get(current).get(id);
            if (recipe != null) {
                return recipe;
            }
        }
        return recipes.get(RecipeSet.DEFAULT).get(id);
    }

    private static final class Variant {

        final FinishedRecipe recipe;
        final Set<RecipeSet> sets = EnumSet.noneOf(RecipeSet.class);

        Variant(FinishedRecipe recipe) {
            this.recipe = recipe;
        }

        RecipeSetCondition condition() {
            return new RecipeSetCondition(sets);
        }
    }

    private record Conditional(ResourceLocation id, List<Variant> variants) implements FinishedRecipe {

        @Override
        public JsonObject serializeRecipe() {
            JsonArray recipes = new JsonArray();
            for (Variant variant : variants) {
                JsonArray conditions = new JsonArray();
                conditions.add(variant.condition().toJson());
                JsonObject entry = new JsonObject();
                entry.add("conditions", conditions);
                entry.add("recipe", variant.recipe.serializeRecipe());
                recipes.add(entry);
            }
            JsonObject json = new JsonObject();
            json.addProperty("type", "forge:conditional");
            json.add("recipes", recipes);
            return json;
        }

        @Override
        public void serializeRecipeData(JsonObject json) {
            throw new UnsupportedOperationException("Written whole, by serializeRecipe");
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public RecipeSerializer<?> getType() {
            return variants.get(0).recipe.getType();
        }

        @Override
        public @Nullable JsonObject serializeAdvancement() {
            JsonObject advancement = main().recipe.serializeAdvancement();
            if (advancement == null) {
                return null;
            }
            Set<RecipeSet> sets = EnumSet.noneOf(RecipeSet.class);
            variants.forEach(variant -> sets.addAll(variant.sets));
            if (sets.size() < RecipeSet.values().length) {
                JsonArray conditions = new JsonArray();
                conditions.add(new RecipeSetCondition(sets).toJson());
                advancement.add("conditions", conditions);
            }
            return advancement;
        }

        @Override
        public @Nullable ResourceLocation getAdvancementId() {
            return main().recipe.getAdvancementId();
        }

        private Variant main() {
            return variants.stream().filter(variant -> variant.sets.contains(RecipeSet.DEFAULT)).findFirst()
                    .orElse(variants.get(0));
        }
    }
}
