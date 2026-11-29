package io.pengudev.opencomputers.integration.emi;

import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ManualUsage;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerText;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

public class EmiManualRecipe implements EmiRecipe {

    private static final int BUTTON_X = 22;

    private final ResourceLocation id;
    private final EmiIngredient items;
    private final ManualLocation location;

    public EmiManualRecipe(ResourceLocation id, ManualUsage usage) {
        this.id = id;
        this.items = EmiIngredient.of(usage.items().stream().map(EmiStack::of).toList());
        this.location = usage.location();
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return OCEMIPlugin.MANUAL;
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
        return BUTTON_X + RecipeViewerClient.BUTTON_WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return RecipeViewerClient.BUTTON_HEIGHT;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(items, 0, 1);
        widgets.add(new Button(new Bounds(BUTTON_X, 0, RecipeViewerClient.BUTTON_WIDTH,
                RecipeViewerClient.BUTTON_HEIGHT), location));
    }

    private static final class Button extends Widget {

        private final Bounds bounds;
        private final ManualLocation location;

        Button(Bounds bounds, ManualLocation location) {
            this.bounds = bounds;
            this.location = location;
        }

        @Override
        public Bounds getBounds() {
            return bounds;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            RecipeViewerClient.drawButton(graphics, bounds.x(), bounds.y(), bounds.width(), bounds.height(),
                    RecipeViewerText.OPEN_MANUAL.text(), bounds.contains(mouseX, mouseY));
        }

        @Override
        public boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (button != 0) {
                return false;
            }
            RecipeViewerClient.openManual(location, true);
            return true;
        }
    }
}
