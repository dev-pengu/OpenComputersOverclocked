package io.pengudev.opencomputers.datagen.recipe;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.PackOutput.Target;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import com.google.common.collect.Sets;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class OpenComputersRecipeProvider implements DataProvider {

    private final PackOutput.PathProvider recipePathProvider;
    private final PackOutput.PathProvider advancementPathProvider;

    protected OpenComputersRecipeProvider(PackOutput packOutput) {
        this.recipePathProvider = packOutput.createPathProvider(Target.DATA_PACK, "recipes");
        this.advancementPathProvider = packOutput.createPathProvider(Target.DATA_PACK, "advancements");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Set<ResourceLocation> checkDuplicates = Sets.newHashSet();
        List<CompletableFuture<?>> output = new ArrayList<>();
        buildRecipes((recipe) -> {
            if (!checkDuplicates.add(recipe.getId())) {
                throw new IllegalArgumentException("Duplicate recipe " + recipe.getId());
            }
            output.add(
                    DataProvider.saveStable(cache, recipe.serializeRecipe(), recipePathProvider.json(recipe.getId())));
            JsonObject advancement = recipe.serializeAdvancement();
            if (advancement != null) {
                output.add(DataProvider.saveStable(cache, advancement,
                        advancementPathProvider.json(recipe.getAdvancementId())));
            }
        });
        return CompletableFuture.allOf(output.toArray(CompletableFuture[]::new));
    }

    protected abstract void buildRecipes(Consumer<FinishedRecipe> consumer);

    /** A shaped recipe, unlocked in the recipe book once the player has {@code unlock}. */
    protected static ShapedRecipeBuilder shaped(ItemLike result, ItemLike unlock) {
        return shaped(result, 1, unlock);
    }

    /** A shaped recipe, unlocked in the recipe book once the player has {@code unlock}. */
    protected static ShapedRecipeBuilder shaped(ItemLike result, int count, ItemLike unlock) {
        return ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result, count).unlockedBy(hasName(unlock), has(unlock));
    }

    /** A shaped recipe, unlocked in the recipe book once the player has an item of {@code unlock}. */
    protected static ShapedRecipeBuilder shaped(ItemLike result, int count, TagKey<Item> unlock) {
        return ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result, count).unlockedBy(hasName(unlock), has(unlock));
    }

    /** A shapeless recipe, unlocked in the recipe book once the player has {@code unlock}. */
    protected static ShapelessRecipeBuilder shapeless(ItemLike result, ItemLike unlock) {
        return shapeless(result, 1, unlock);
    }

    /** A shapeless recipe, unlocked in the recipe book once the player has {@code unlock}. */
    protected static ShapelessRecipeBuilder shapeless(ItemLike result, int count, ItemLike unlock) {
        return ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, result, count)
                .unlockedBy(hasName(unlock), has(unlock));
    }

    /** A shapeless recipe, unlocked in the recipe book once the player has an item of {@code unlock}. */
    protected static ShapelessRecipeBuilder shapeless(ItemLike result, int count, TagKey<Item> unlock) {
        return ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, result, count)
                .unlockedBy(hasName(unlock), has(unlock));
    }

    protected static InventoryChangeTrigger.TriggerInstance has(ItemLike item) {
        return InventoryChangeTrigger.TriggerInstance.hasItems(item);
    }

    protected static InventoryChangeTrigger.TriggerInstance has(TagKey<Item> tag) {
        return InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(tag).build());
    }

    private static String hasName(ItemLike item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item.asItem());
        return "has_" + (id == null ? "item" : id.getPath());
    }

    private static String hasName(TagKey<Item> tag) {
        return "has_" + tag.location().getPath().replace('/', '_');
    }

    /**
     * Saves recipes as another type, one written like them that does more with its result (see
     * {@code WrappedRecipeSerializer}).
     */
    protected static Consumer<FinishedRecipe> as(Consumer<FinishedRecipe> consumer, RecipeSerializer<?> type) {
        return as(consumer, type, null);
    }

    /** Saves recipes as another type, with the given NBT on their result. */
    protected static Consumer<FinishedRecipe> as(Consumer<FinishedRecipe> consumer, RecipeSerializer<?> type,
                                                 @Nullable CompoundTag resultTag) {
        return recipe -> consumer.accept(new Retyped(recipe, type, resultTag));
    }

    private record Retyped(FinishedRecipe recipe, RecipeSerializer<?> type, @Nullable CompoundTag resultTag)
            implements FinishedRecipe {

        @Override
        public void serializeRecipeData(JsonObject json) {
            recipe.serializeRecipeData(json);
            if (resultTag != null) {
                json.getAsJsonObject("result").addProperty("nbt", resultTag.toString());
            }
        }

        @Override
        public ResourceLocation getId() {
            return recipe.getId();
        }

        @Override
        public RecipeSerializer<?> getType() {
            return type;
        }

        @Override
        public @Nullable JsonObject serializeAdvancement() {
            return recipe.serializeAdvancement();
        }

        @Override
        public @Nullable ResourceLocation getAdvancementId() {
            return recipe.getAdvancementId();
        }
    }
}
