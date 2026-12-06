package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.common.apidoc.ComponentDoc;
import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.apidoc.MethodDoc;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Which items provide which documented components, and searching the reference. */
final class ApiIndex {

    private static @Nullable Map<ComponentDoc, List<ItemStack>> providers;
    private static @Nullable Map<Item, List<ComponentDoc>> components;

    private ApiIndex() {}

    /** The items providing the component, through the drivers' environments. */
    static List<ItemStack> providers(ComponentDoc doc) {
        index();
        return providers.getOrDefault(doc, List.of());
    }

    /** The documented components the item provides. */
    static List<ComponentDoc> components(Item item) {
        index();
        return components.getOrDefault(item, List.of());
    }

    static ItemStack icon(ComponentDoc doc) {
        List<ItemStack> items = providers(doc);
        if (!items.isEmpty()) {
            return items.get(0);
        }
        return ComponentDocs.group(doc.group()).map(group -> new ItemStack(group.icon())).orElse(ItemStack.EMPTY);
    }

    private static void index() {
        if (providers != null) {
            return;
        }
        Map<Class<?>, List<ComponentDoc>> byClass = new HashMap<>();
        for (ComponentDoc doc : ComponentDocs.all()) {
            doc.variants().forEach(variant -> byClass.computeIfAbsent(variant.environment(),
                    c -> new ArrayList<>()).add(doc));
        }
        Map<ComponentDoc, List<ItemStack>> found = new IdentityHashMap<>();
        Map<Item, List<ComponentDoc>> provided = new IdentityHashMap<>();
        for (Item item : ForgeRegistries.ITEMS) {
            ItemStack stack = new ItemStack(item);
            if (stack.isEmpty()) {
                continue;
            }
            Set<ComponentDoc> docs = new LinkedHashSet<>();
            for (Class<?> environment : DriverRegistry.INSTANCE.environmentsFor(stack)) {
                docs.addAll(byClass.getOrDefault(environment, List.of()));
            }
            for (ComponentDoc doc : docs) {
                found.computeIfAbsent(doc, d -> new ArrayList<>()).add(stack);
            }
            if (!docs.isEmpty()) {
                provided.put(item, List.copyOf(docs));
            }
        }
        components = provided;
        providers = found;
    }

    /**
     * The components matching every word of the query, best first: names starting with it, names containing it,
     * then those whose methods or summary do.
     */
    static List<ComponentDoc> search(String query) {
        List<String> words = Stream.of(query.toLowerCase(Locale.ROOT).trim().split("\\s+"))
                .filter(word -> !word.isEmpty()).toList();
        if (words.isEmpty()) {
            return List.of();
        }
        String phrase = String.join(" ", words);
        record Scored(ComponentDoc doc, int score) {}
        List<Scored> found = new ArrayList<>();
        for (ComponentDoc doc : ComponentDocs.all()) {
            String name = doc.name().toLowerCase(Locale.ROOT);
            String methods = doc.methods().stream().map(MethodDoc::name).reduce("", (a, b) -> a + " " + b)
                    .toLowerCase(Locale.ROOT);
            String text = (doc.summary() + " " + ComponentDocs.group(doc.group()).map(ComponentDocs.Group::name)
                    .orElse("")).toLowerCase(Locale.ROOT);
            int score = 0;
            if (name.startsWith(phrase)) {
                score = 400;
            } else if (name.contains(phrase)) {
                score = 300;
            } else if (methods.contains(phrase)) {
                score = 200;
            } else if (words.stream().allMatch(word -> name.contains(word) || methods.contains(word) ||
                    text.contains(word))) {
                        score = 100;
                    }
            if (score > 0) {
                found.add(new Scored(doc, score));
            }
        }
        found.sort(Comparator.comparingInt(Scored::score).reversed().thenComparing(scored -> scored.doc().name()));
        return found.stream().map(Scored::doc).limit(60).toList();
    }
}
