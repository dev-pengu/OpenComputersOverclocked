package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.GameplayConfig;

import java.util.Locale;

public enum RecipeSet {

    PEACEFUL,
    DEFAULT,
    HARD;

    /** The set's name in recipe conditions. */
    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The Patchouli config flag that is set while this set is active, for manual pages that depend on it. */
    public String manualFlag() {
        return Constants.MOD_ID + "_recipes_" + serializedName();
    }

    /** The configured set, which the server's recipes use. Clients learn the server's from a packet. */
    public static RecipeSet active() {
        return ConfigModules.get(GameplayConfig.class).recipeSet;
    }

    public static RecipeSet byName(String name) {
        for (RecipeSet set : values()) {
            if (set.serializedName().equals(name)) {
                return set;
            }
        }
        throw new IllegalArgumentException("Unknown recipe set: " + name);
    }
}
