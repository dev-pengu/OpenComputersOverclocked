package io.pengudev.opencomputers.common.manual;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Recipes of other mods' machines, e.g. GregTech's assembler, as the manual shows them: the machine, the inputs and
 * the result, and a line about it. Integrations add a reader for their recipes.
 */
public final class MachineRecipes {

    /**
     * A machine recipe to show.
     *
     * @param machine the machine making it
     * @param inputs  each input slot: the stacks it accepts, with the amount needed
     * @param result  what it makes
     * @param detail  e.g. the energy and time it takes
     */
    public record View(ItemStack machine, List<List<ItemStack>> inputs, ItemStack result, Component detail) {

        public View {
            inputs = List.copyOf(inputs);
        }
    }

    private static final List<Function<Recipe<?>, Optional<View>>> READERS = new CopyOnWriteArrayList<>();

    private MachineRecipes() {}

    /** Adds a reader, returning a view of the recipes it knows, and empty for the rest. */
    public static void add(Function<Recipe<?>, Optional<View>> reader) {
        READERS.add(reader);
    }

    /** The recipe as a machine recipe, if a reader knows it. */
    public static Optional<View> view(Recipe<?> recipe) {
        for (Function<Recipe<?>, Optional<View>> reader : READERS) {
            Optional<View> view = reader.apply(recipe);
            if (view.isPresent()) {
                return view;
            }
        }
        return Optional.empty();
    }
}
