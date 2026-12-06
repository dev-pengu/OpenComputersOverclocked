package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.integration.ModIntegration;

import net.minecraftforge.fml.ModList;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

/**
 * The flags manual content's flag expressions test (see
 * {@link io.pengudev.opencomputers.api.manual.ManualEntryBuilder#flag}): whether integrations are on, which recipe
 * set the server uses, {@code mod:<modid>}, and those addons add.
 */
public final class ManualFlags {

    private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_]{1,63}");
    private static final Map<String, BooleanSupplier> FLAGS = new ConcurrentHashMap<>();
    private static volatile RecipeSet recipeSet = RecipeSet.DEFAULT;

    static {
        for (ModIntegration integration : ModIntegration.values()) {
            if (integration.getManualFlag() != null) {
                define(integration.getManualFlag(), integration::isEnabled);
            }
        }
        for (RecipeSet set : RecipeSet.values()) {
            define(set.manualFlag(), () -> recipeSet.includes(set));
        }
        define(Facades.AE2_MANUAL_FLAG, Facades::ae2Replaces);
    }

    private ManualFlags() {}

    public static void define(String name, BooleanSupplier value) {
        if (name.isEmpty() || name.startsWith("mod:") || name.matches(".*[!&|,\\s].*")) {
            throw new IllegalArgumentException("Bad flag name: " + name);
        }
        if (FLAGS.putIfAbsent(name, value) != null) {
            throw new IllegalArgumentException("Flag " + name + " already exists");
        }
    }

    /** The recipe set pages depending on it show for: the server's, on clients. */
    public static void setRecipeSet(RecipeSet set) {
        recipeSet = set;
    }

    /** Whether the expression is true; no expression is. Unknown flags are false. */
    public static boolean test(@Nullable String expression) {
        if (expression == null || expression.isBlank()) {
            return true;
        }
        String trimmed = expression.trim();
        if (trimmed.startsWith("&") || trimmed.startsWith("|")) {
            boolean all = trimmed.startsWith("&");
            for (String part : trimmed.substring(1).split(",")) {
                if (single(part) != all) {
                    return !all;
                }
            }
            return all;
        }
        return single(trimmed);
    }

    private static boolean single(String flag) {
        String name = flag.trim();
        boolean negated = name.startsWith("!");
        if (negated) {
            name = name.substring(1).trim();
        }
        boolean value;
        if (name.startsWith("mod:")) {
            value = ModList.get() != null && ModList.get().isLoaded(name.substring(4));
        } else {
            BooleanSupplier supplier = FLAGS.get(name);
            value = supplier != null && supplier.getAsBoolean();
        }
        return value != negated;
    }

    /** What's wrong with the expression: unknown flags, or empty parts. */
    public static List<String> problems(String expression) {
        List<String> problems = new ArrayList<>();
        String trimmed = expression.trim();
        boolean list = trimmed.startsWith("&") || trimmed.startsWith("|");
        for (String part : (list ? trimmed.substring(1) : trimmed).split(",", -1)) {
            String name = part.trim();
            if (name.startsWith("!")) {
                name = name.substring(1).trim();
            }
            if (name.isEmpty()) {
                problems.add("Empty flag in \"" + expression + "\"");
            } else if (name.startsWith("mod:")) {
                if (!MOD_ID.matcher(name.substring(4)).matches()) {
                    problems.add("Bad mod id in \"" + expression + "\"");
                }
            } else if (!FLAGS.containsKey(name)) {
                problems.add("Unknown flag " + name + " in \"" + expression + "\"");
            }
            if (!list && trimmed.contains(",")) {
                problems.add("A list of flags needs & or | in front: \"" + expression + "\"");
                break;
            }
        }
        return problems;
    }
}
