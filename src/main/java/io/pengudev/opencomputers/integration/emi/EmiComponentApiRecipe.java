package io.pengudev.opencomputers.integration.emi;

import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient.DocLine;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ComponentDoc;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerText;

import net.minecraft.resources.ResourceLocation;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

public class EmiComponentApiRecipe implements EmiRecipe {

    private static final int TEXT_Y = 22;

    private final ResourceLocation id;
    private final EmiIngredient items;
    private final List<DocLine> lines;
    private final int page;
    private final int pages;

    public EmiComponentApiRecipe(ResourceLocation id, ComponentDoc doc, List<DocLine> lines, int page, int pages) {
        this.id = id;
        this.items = EmiIngredient.of(doc.items().stream().map(EmiStack::of).toList());
        this.lines = lines;
        this.page = page;
        this.pages = pages;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return OCEMIPlugin.COMPONENT_API;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return List.of(items);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of();
    }

    @Override
    public int getDisplayWidth() {
        return RecipeViewerClient.DOC_WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return TEXT_Y + RecipeViewerClient.DOC_LINES * RecipeViewerClient.LINE_HEIGHT;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(items, 0, 0);
        if (pages > 1) {
            widgets.addText(RecipeViewerText.PAGE.text(page + 1, pages), getDisplayWidth(), 5,
                    RecipeViewerClient.DESCRIPTION_COLOR, false).horizontalAlign(TextWidget.Alignment.END);
        }
        for (int i = 0; i < lines.size(); i++) {
            DocLine line = lines.get(i);
            widgets.addText(line.text(), 0, TEXT_Y + i * RecipeViewerClient.LINE_HEIGHT,
                    line.signature() ? RecipeViewerClient.SIGNATURE_COLOR : RecipeViewerClient.DESCRIPTION_COLOR,
                    false);
        }
    }
}
