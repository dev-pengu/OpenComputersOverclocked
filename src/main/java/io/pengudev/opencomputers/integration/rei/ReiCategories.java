package io.pengudev.opencomputers.integration.rei;

import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient.DocLine;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerText;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;

import java.util.ArrayList;
import java.util.List;

final class ReiCategories {

    private ReiCategories() {}

    private static final int PADDING = 5;

    static final class Manual implements DisplayCategory<ReiDisplays.Manual> {

        @Override
        public CategoryIdentifier<? extends ReiDisplays.Manual> getCategoryIdentifier() {
            return ReiDisplays.MANUAL;
        }

        @Override
        public Component getTitle() {
            return RecipeViewerText.MANUAL.text();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(OCItems.DATA_PAD.get());
        }

        @Override
        public int getDisplayWidth(ReiDisplays.Manual display) {
            return 2 * PADDING + 22 + RecipeViewerClient.BUTTON_WIDTH;
        }

        @Override
        public int getDisplayHeight() {
            return 2 * PADDING + RecipeViewerClient.BUTTON_HEIGHT;
        }

        @Override
        public List<Widget> setupDisplay(ReiDisplays.Manual display, Rectangle bounds) {
            int x = bounds.x + PADDING;
            int y = bounds.y + PADDING;
            return List.of(
                    Widgets.createRecipeBase(bounds),
                    Widgets.createSlot(new Point(x + 1, y + 2)).entries(display.getInputEntries().get(0))
                            .markInput(),
                    Widgets.createButton(new Rectangle(x + 22, y, RecipeViewerClient.BUTTON_WIDTH,
                            RecipeViewerClient.BUTTON_HEIGHT), RecipeViewerText.OPEN_MANUAL.text())
                            .onClick(button -> RecipeViewerClient.openManual(display.location, false)));
        }
    }

    static final class ComponentApi implements DisplayCategory<ReiDisplays.ComponentApi> {

        private static final int TEXT_Y = 22;

        @Override
        public CategoryIdentifier<? extends ReiDisplays.ComponentApi> getCategoryIdentifier() {
            return ReiDisplays.COMPONENT_API;
        }

        @Override
        public Component getTitle() {
            return RecipeViewerText.COMPONENT_API.text();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(OCItems.CPU0.get());
        }

        @Override
        public int getDisplayWidth(ReiDisplays.ComponentApi display) {
            return 2 * PADDING + RecipeViewerClient.DOC_WIDTH;
        }

        @Override
        public int getDisplayHeight() {
            return 2 * PADDING + TEXT_Y + RecipeViewerClient.DOC_LINES * RecipeViewerClient.LINE_HEIGHT;
        }

        @Override
        public List<Widget> setupDisplay(ReiDisplays.ComponentApi display, Rectangle bounds) {
            int x = bounds.x + PADDING;
            int y = bounds.y + PADDING;
            boolean dark = REIRuntime.getInstance().isDarkThemeEnabled();
            int signature = dark ? RecipeViewerClient.SIGNATURE_COLOR_DARK : RecipeViewerClient.SIGNATURE_COLOR;
            int description = dark ? RecipeViewerClient.DESCRIPTION_COLOR_DARK :
                    RecipeViewerClient.DESCRIPTION_COLOR;

            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            widgets.add(Widgets.createSlot(new Point(x + 1, y + 1)).entries(display.getInputEntries().get(0))
                    .markInput());
            if (display.pages > 1) {
                widgets.add(Widgets.createLabel(new Point(x + RecipeViewerClient.DOC_WIDTH, y + 5),
                        RecipeViewerText.PAGE.text(display.page + 1, display.pages))
                        .rightAligned().noShadow().color(description, description));
            }
            List<DocLine> lines = display.lines;
            widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
                Font font = Minecraft.getInstance().font;
                for (int i = 0; i < lines.size(); i++) {
                    DocLine line = lines.get(i);
                    graphics.drawString(font, line.text(), x, y + TEXT_Y + i * RecipeViewerClient.LINE_HEIGHT,
                            line.signature() ? signature : description, false);
                }
            }));
            return widgets;
        }
    }
}
