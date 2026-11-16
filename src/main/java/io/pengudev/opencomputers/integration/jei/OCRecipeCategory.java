package io.pengudev.opencomputers.integration.jei;

import net.minecraft.network.chat.Component;

import lombok.Getter;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;

public abstract class OCRecipeCategory<T> implements IRecipeCategory<T> {

    @Getter
    private final IDrawable background;
    private final JeiLocalization localization;

    public OCRecipeCategory(IDrawable background, JeiLocalization localization) {
        this.background = background;
        this.localization = localization;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(localization.getTranslationKey());
    }

    @Override
    public abstract void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses);
}
