package io.pengudev.opencomputers.common.recipe;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.conditions.ICondition;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The serializer of a recipe that is written like another type (such as {@code minecraft:crafting_shaped}) but does
 * more with its result: reads and writes it as the other type, then wraps it.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public record WrappedRecipeSerializer<B extends Recipe<?>, T extends B>(RecipeSerializer<B> base,
                                                                        Function<B, T> wrap)
        implements RecipeSerializer<T> {

    @Override
    public T fromJson(ResourceLocation id, JsonObject json) {
        return wrap.apply(base.fromJson(id, json));
    }

    @Override
    public T fromJson(ResourceLocation id, JsonObject json, ICondition.IContext context) {
        return wrap.apply(base.fromJson(id, json, context));
    }

    @Override
    public @Nullable T fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        B recipe = base.fromNetwork(id, buffer);
        return recipe == null ? null : wrap.apply(recipe);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, T recipe) {
        base.toNetwork(buffer, recipe);
    }
}
