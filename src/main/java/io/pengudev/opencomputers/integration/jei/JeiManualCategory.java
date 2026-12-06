package io.pengudev.opencomputers.integration.jei;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ManualUsage;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerText;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class JeiManualCategory implements IRecipeCategory<ManualUsage> {

    public static final RecipeType<ManualUsage> TYPE = RecipeType.create(Constants.MOD_ID, "manual",
            ManualUsage.class);

    private static final int BUTTON_X = 24;
    private static final int BUTTON_Y = 1;

    private final IDrawable icon;
    private final IDrawable slot;

    public JeiManualCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemLike(OCItems.DATA_PAD.get());
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public RecipeType<ManualUsage> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.MANUAL.text();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return BUTTON_X + RecipeViewerClient.BUTTON_WIDTH;
    }

    @Override
    public int getHeight() {
        return RecipeViewerClient.BUTTON_HEIGHT + 2;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ManualUsage usage, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 3, 3)
                .addItemStacks(usage.items())
                .setBackground(slot, -1, -1);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ManualUsage usage, IFocusGroup focuses) {
        Button button = new Button(usage.location());
        builder.addWidget(button);
        builder.addGuiEventListener(button);
    }

    private record Button(ManualLocation location) implements IRecipeWidget, IJeiGuiEventListener {

        @Override
        public ScreenPosition getPosition() {
            return new ScreenPosition(BUTTON_X, BUTTON_Y);
        }

        @Override
        public ScreenRectangle getArea() {
            return new ScreenRectangle(BUTTON_X, BUTTON_Y, RecipeViewerClient.BUTTON_WIDTH,
                    RecipeViewerClient.BUTTON_HEIGHT);
        }

        @Override
        public void drawWidget(GuiGraphics graphics, double mouseX, double mouseY) {
            boolean hovered = mouseX >= 0 && mouseY >= 0 && mouseX < RecipeViewerClient.BUTTON_WIDTH &&
                    mouseY < RecipeViewerClient.BUTTON_HEIGHT;
            RecipeViewerClient.drawButton(graphics, 0, 0, RecipeViewerClient.BUTTON_WIDTH,
                    RecipeViewerClient.BUTTON_HEIGHT, RecipeViewerText.OPEN_MANUAL.text(), hovered);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button != 0) {
                return false;
            }
            RecipeViewerClient.openManual(location, true);
            return true;
        }
    }
}
