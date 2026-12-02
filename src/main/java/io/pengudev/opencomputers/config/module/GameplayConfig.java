package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.recipe.RecipeSet;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_gameplay",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/gameplay")
public class GameplayConfig {

    @Configurable
    @Configurable.Comment({
            "Which crafting recipes to use. DEFAULT are the normal ones. HARD makes most things more expensive and",
            "adds steps, such as etching circuit boards with grog. PEACEFUL replaces mob drops (ender pearls, eyes",
            "of ender, ...) in the recipes that need them, for worlds without mobs. GREGTECH is hard mode with",
            "GregTech CEu Modern's parts, tools and machines (assembler); it's HARD without GregTech. Applies when data",
            "packs load: restart, or run /reload."
    })
    public RecipeSet recipeSet = RecipeSet.DEFAULT;

    @Configurable
    @Configurable.Comment({
            "Whether chamelium is edible. When eaten, it gives a (short) invisibility buff, and (slightly longer)",
            "blindness debuff."
    })
    public boolean chameliumEdible = true;
}
