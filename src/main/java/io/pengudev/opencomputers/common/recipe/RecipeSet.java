package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.GameplayConfig;
import io.pengudev.opencomputers.integration.ModIntegration;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum RecipeSet {

    PEACEFUL(null),
    DEFAULT(null),
    HARD(null),
    GREGTECH(HARD);

    private static boolean warnedGregTechMissing;

    /** The set this one changes: recipes it doesn't have come from there, else from {@link #DEFAULT}. */
    private final @Nullable RecipeSet parent;

    RecipeSet(@Nullable RecipeSet parent) {
        this.parent = parent;
    }

    public @Nullable RecipeSet parent() {
        return parent;
    }

    /** Whether this set is the given one or builds on it. */
    public boolean includes(RecipeSet set) {
        for (RecipeSet current = this; current != null; current = current.parent) {
            if (current == set) {
                return true;
            }
        }
        return false;
    }

    /** The set's name in recipe conditions. */
    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * The Patchouli config flag that is set while this set, or one building on it, is active, for manual pages
     * that depend on it.
     */
    public String manualFlag() {
        return Constants.MOD_ID + "_recipes_" + serializedName();
    }

    /**
     * The configured set, which the server's recipes use. Clients learn the server's from a packet. GregTech's
     * recipes need GregTech (and the integration on); without it, that set's hard mode is used.
     */
    public static RecipeSet active() {
        RecipeSet set = ConfigModules.get(GameplayConfig.class).recipeSet;
        if (set == GREGTECH && !ModIntegration.GTCEU.isEnabled()) {
            if (!warnedGregTechMissing) {
                warnedGregTechMissing = true;
                OpenComputers.log().warn("The GREGTECH recipe set needs GregTech CEu Modern and its integration " +
                        "enabled; using the HARD recipe set instead.");
            }
            return GREGTECH.parent;
        }
        return set;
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
