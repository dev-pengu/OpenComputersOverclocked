package io.pengudev.opencomputers.integration.recipeviewer;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.OpenComputersAPI;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.api.module.ManualAPI;
import io.pengudev.opencomputers.common.item.CreativeTabVariants;
import io.pengudev.opencomputers.common.item.FacadeItem;
import io.pengudev.opencomputers.common.recipe.ExampleRecipes;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.Callbacks;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the mod shows in recipe viewers (JEI, REI and EMI), independent of the viewer: each viewer's plugin only lays
 * it out. Built when the viewer reloads, i.e. once the client has the server's recipes and tags.
 */
public final class RecipeViewerContent {

    private RecipeViewerContent() {}

    /** Items that open a manual page, grouped by the page. */
    public record ManualUsage(List<ItemStack> items, ManualLocation location) {}

    /** The methods of the components items become, grouped by the environments the items have. */
    public record ComponentDoc(List<ItemStack> items, List<Method> methods) {}

    /**
     * A callback of a component.
     *
     * @param signature   its name and its parameters and results, if documented
     * @param description what it does, if documented
     */
    public record Method(String signature, String description) {}

    // function(a:number):string -- Description. or function(a:number):string; Description.
    private static final Pattern DOC = Pattern.compile("(?s)^function(\\(.*?\\).*?)(?: -- |; )(.*)$");

    /** The one facade recipe viewers show with the client config's {@code condenseFacades}. */
    public static final Block CONDENSED_FACADE = Blocks.STONE;

    public static List<CraftingRecipe> examples(RecipeManager recipes, RegistryAccess access) {
        List<CraftingRecipe> examples = new ArrayList<>();
        for (CraftingRecipe recipe : recipes.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (recipe instanceof ExampleRecipes provider) {
                try {
                    examples.addAll(provider.examples(access));
                } catch (RuntimeException e) {
                    OpenComputers.log().warn("Failed to create examples of recipe {}", recipe.getId(), e);
                }
            }
        }
        return examples;
    }

    /**
     * The stacks recipe viewers leave out: our items' plain stacks when only their variants are real items, and all
     * facades but one with the client config's {@code condenseFacades} (any block can be a facade).
     */
    public static List<ItemStack> hidden() {
        List<ItemStack> hidden = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            CreativeTabVariants variants = variantsOf(item);
            if (id == null || !id.getNamespace().equals(Constants.MOD_ID) || variants == null) {
                continue;
            }
            ItemStack plain = new ItemStack(item);
            if (variants.creativeTabStacks().stream().noneMatch(stack -> ItemStack.isSameItemSameTags(stack, plain))) {
                hidden.add(plain);
            }
        }
        if (ConfigModules.get(ClientConfig.class).condenseFacades) {
            ItemStack shown = FacadeItem.stack(CONDENSED_FACADE);
            OCItems.FACADE.get().creativeTabStacks().stream()
                    .filter(stack -> !ItemStack.isSameItemSameTags(stack, shown)).forEach(hidden::add);
        }
        return hidden;
    }

    public static Map<Item, List<ItemStack>> variants(HolderLookup.Provider holders) {
        Map<Item, List<ItemStack>> variants = new LinkedHashMap<>();
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            CreativeTabVariants tab = variantsOf(item);
            if (id != null && id.getNamespace().equals(Constants.MOD_ID) && tab != null) {
                List<ItemStack> stacks = tab.creativeTabStacks(holders);
                ItemStack plain = new ItemStack(item);
                if (stacks.size() > 1 || stacks.stream().noneMatch(s -> ItemStack.isSameItemSameTags(s, plain))) {
                    variants.put(item, List.copyOf(stacks));
                }
            }
        }
        return variants;
    }

    public static List<ManualUsage> manualUsages(HolderLookup.Provider holders) {
        ManualAPI manual = OpenComputersAPI.get().manual();
        if (!manual.isAvailable()) {
            return List.of();
        }
        Map<ManualLocation, List<ItemStack>> pages = new LinkedHashMap<>();
        for (Item item : ForgeRegistries.ITEMS) {
            for (ItemStack stack : stacksOf(item, holders)) {
                manual.locate(stack).ifPresent(page -> pages.computeIfAbsent(page, p -> new ArrayList<>()).add(stack));
            }
        }
        List<ManualUsage> usages = new ArrayList<>();
        pages.forEach((page, items) -> usages.add(new ManualUsage(List.copyOf(items), page)));
        return usages;
    }

    public static List<ComponentDoc> componentDocs(HolderLookup.Provider holders) {
        Map<Set<Class<?>>, List<ItemStack>> groups = new LinkedHashMap<>();
        for (Item item : ForgeRegistries.ITEMS) {
            ItemStack plain = new ItemStack(item);
            Set<Class<?>> environments = plain.isEmpty() ? Set.of() : DriverRegistry.INSTANCE.environmentsFor(plain);
            if (!environments.isEmpty()) {
                groups.computeIfAbsent(environments, e -> new ArrayList<>()).addAll(stacksOf(item, holders));
            }
        }
        List<ComponentDoc> docs = new ArrayList<>();
        groups.forEach((environments, items) -> {
            List<Method> methods = methodsOf(environments);
            if (!methods.isEmpty()) {
                docs.add(new ComponentDoc(List.copyOf(items), methods));
            }
        });
        return docs;
    }

    private static List<Method> methodsOf(Set<Class<?>> environments) {
        Map<String, Method> methods = new LinkedHashMap<>();
        for (Class<?> environment : environments) {
            Callbacks.fromClass(environment).forEach((name, callback) -> methods.computeIfAbsent(name,
                    n -> method(n, callback.annotation().doc())));
        }
        List<Method> sorted = new ArrayList<>(methods.values());
        sorted.sort(Comparator.comparing(Method::signature));
        return sorted;
    }

    private static Method method(String name, String doc) {
        if (doc == null || doc.isBlank()) {
            return new Method(name, "");
        }
        Matcher matcher = DOC.matcher(doc);
        return matcher.matches() ? new Method(name + matcher.group(1).trim(), matcher.group(2).trim()) :
                new Method(name, doc.trim());
    }

    private static List<ItemStack> stacksOf(Item item, HolderLookup.Provider holders) {
        List<ItemStack> stacks = new ArrayList<>();
        ItemStack plain = new ItemStack(item);
        if (plain.isEmpty()) {
            return stacks;
        }
        stacks.add(plain);
        CreativeTabVariants variants = variantsOf(item);
        if (variants != null) {
            for (ItemStack variant : variants.creativeTabStacks(holders)) {
                if (stacks.stream().noneMatch(stack -> ItemStack.isSameItemSameTags(stack, variant))) {
                    stacks.add(variant);
                }
            }
        }
        return stacks;
    }

    private static @Nullable CreativeTabVariants variantsOf(Item item) {
        if (item instanceof CreativeTabVariants variants) {
            return variants;
        }
        if (item instanceof BlockItem block && block.getBlock() instanceof CreativeTabVariants variants) {
            return variants;
        }
        return null;
    }
}
