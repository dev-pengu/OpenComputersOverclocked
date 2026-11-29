package io.pengudev.opencomputers.integration.rei;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerClient.DocLine;

import net.minecraft.world.item.ItemStack;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;

import java.util.List;

final class ReiDisplays {

    private ReiDisplays() {}

    static final CategoryIdentifier<Manual> MANUAL = CategoryIdentifier.of(Constants.MOD_ID, "manual");
    static final CategoryIdentifier<ComponentApi> COMPONENT_API = CategoryIdentifier.of(Constants.MOD_ID,
            "component_api");

    private static List<EntryIngredient> items(List<ItemStack> items) {
        return List.of(EntryIngredients.ofItemStacks(items));
    }

    static final class Manual extends BasicDisplay {

        final ManualLocation location;

        Manual(List<ItemStack> items, ManualLocation location) {
            super(items(items), List.of());
            this.location = location;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return MANUAL;
        }
    }

    static final class ComponentApi extends BasicDisplay {

        final List<DocLine> lines;
        final int page;
        final int pages;

        ComponentApi(List<ItemStack> items, List<DocLine> lines, int page, int pages) {
            super(items(items), List.of());
            this.lines = lines;
            this.page = page;
            this.pages = pages;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return COMPONENT_API;
        }
    }
}
