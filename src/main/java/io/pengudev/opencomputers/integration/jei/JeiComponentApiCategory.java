package io.pengudev.opencomputers.integration.jei;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ComponentDoc;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerText;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class JeiComponentApiCategory implements IRecipeCategory<ComponentDoc> {

    public static final RecipeType<ComponentDoc> TYPE = RecipeType.create(Constants.MOD_ID, "component_api",
            ComponentDoc.class);

    private static final int TEXT_Y = 22;

    private final IDrawable icon;
    private final IDrawable slot;

    public JeiComponentApiCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemLike(OCItems.CPU0.get());
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public RecipeType<ComponentDoc> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.COMPONENT_API.text();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return RecipeViewerClient.DOC_WIDTH;
    }

    @Override
    public int getHeight() {
        return TEXT_Y + RecipeViewerClient.DOC_LINES * RecipeViewerClient.LINE_HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ComponentDoc doc, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 1)
                .addItemStacks(doc.items())
                .setBackground(slot, -1, -1);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ComponentDoc doc, IFocusGroup focuses) {
        builder.addScrollBoxWidget(getWidth(), getHeight() - TEXT_Y, 0, TEXT_Y)
                .setContents(RecipeViewerClient.docText(doc));
    }
}
