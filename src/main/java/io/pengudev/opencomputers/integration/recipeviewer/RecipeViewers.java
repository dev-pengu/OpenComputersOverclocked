package io.pengudev.opencomputers.integration.recipeviewer;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * The recipe viewer that's installed, JEI, REI or EMI, for showing an item's recipes and uses from our own screens,
 * e.g. the Data Pad's. Its plugin sets it once the viewer is ready.
 */
public final class RecipeViewers {

    /** What a recipe viewer can show. Each returns whether it did. */
    public interface Viewer {

        boolean showRecipes(ItemStack stack);

        boolean showUses(ItemStack stack);
    }

    private static volatile @Nullable Viewer viewer;

    private RecipeViewers() {}

    public static void set(@Nullable Viewer installed) {
        viewer = installed;
    }

    public static boolean available() {
        return viewer != null;
    }

    /** Shows how the item is made; returns whether a viewer did. */
    public static boolean showRecipes(ItemStack stack) {
        Viewer current = viewer;
        return current != null && !stack.isEmpty() && current.showRecipes(stack);
    }

    /** Shows what the item is used in; returns whether a viewer did. */
    public static boolean showUses(ItemStack stack) {
        Viewer current = viewer;
        return current != null && !stack.isEmpty() && current.showUses(stack);
    }
}
