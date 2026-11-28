package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.Constants;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A recipe condition that holds while one of the given {@link RecipeSet}s is active:
 * {@code {"type": "open_computers_rebooted:recipe_set", "sets": ["hard"]}}.
 */
public record RecipeSetCondition(Set<RecipeSet> sets) implements ICondition {

    public static final ResourceLocation ID = Constants.resource("recipe_set");

    public static final IConditionSerializer<RecipeSetCondition> SERIALIZER = new IConditionSerializer<>() {

        @Override
        public void write(JsonObject json, RecipeSetCondition value) {
            JsonArray sets = new JsonArray();
            value.sets().forEach(set -> sets.add(set.serializedName()));
            json.add("sets", sets);
        }

        @Override
        public RecipeSetCondition read(JsonObject json) {
            Set<RecipeSet> sets = EnumSet.noneOf(RecipeSet.class);
            for (JsonElement set : GsonHelper.getAsJsonArray(json, "sets")) {
                sets.add(RecipeSet.byName(GsonHelper.convertToString(set, "set")));
            }
            return new RecipeSetCondition(sets);
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    };

    public RecipeSetCondition {
        // In declaration order, so the datagen's output is stable.
        sets = Collections.unmodifiableSet(sets.isEmpty() ? EnumSet.noneOf(RecipeSet.class) : EnumSet.copyOf(sets));
    }

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return sets.contains(RecipeSet.active());
    }

    /** The condition as JSON, as Forge reads it, for the datagen. */
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", ID.toString());
        SERIALIZER.write(json, this);
        return json;
    }
}
