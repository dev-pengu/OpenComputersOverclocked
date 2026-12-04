package io.pengudev.opencomputers.integration.recipeviewer;

import io.pengudev.opencomputers.integration.IntegrationLocalization;

import lombok.Getter;

import java.util.Locale;

/** The text of the recipe viewer integrations, the same for JEI, REI and EMI. */
public enum RecipeViewerText implements IntegrationLocalization {

    MANUAL("Data Pad"),
    OPEN_MANUAL("Open in Data Pad"),
    COMPONENT_API("OpenComputers API"),
    PAGE("%s/%s");

    @Getter
    private final String englishText;

    RecipeViewerText(String englishText) {
        this.englishText = englishText;
    }

    @Override
    public String getTranslationKey() {
        return "oc.recipe_viewer." + name().toLowerCase(Locale.ROOT);
    }
}
