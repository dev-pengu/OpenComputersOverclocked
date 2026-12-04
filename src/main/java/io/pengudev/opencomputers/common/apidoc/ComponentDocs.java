package io.pengudev.opencomputers.common.apidoc;

import io.pengudev.opencomputers.api.manual.ComponentGroups;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.ManualMarkup;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The component API reference the Data Pad shows: component docs in groups. Open Computers' groups exist from the
 * start, so docs can go in them whenever they're added. Open Computers' own docs are added in common setup
 * ({@code CoreComponentDocs}), integrations' when they register their drivers, so only components that exist are
 * listed; addons add theirs through {@code ManualAPI}. Right after common setup the reference is {@linkplain #freeze
 * checked and frozen}.
 */
public final class ComponentDocs {

    /** A group of components, e.g. cards. Open Computers' come first, then addons', in the order added. */
    public record Group(String id, String name, ItemLike icon, int sortnum) {}

    private static final int ADDON_GROUPS = 100;
    private static final Map<String, Group> GROUPS = new LinkedHashMap<>();
    private static final Map<String, List<ComponentDoc>> DOCS = new TreeMap<>();
    private static boolean frozen;

    static {
        core(ComponentGroups.COMPUTERS, "Computers and Storage", () -> OCBlocks.CASE_1.get().asItem());
        core(ComponentGroups.IO, "Screens and I/O", () -> OCBlocks.SCREEN_1.get().asItem());
        core(ComponentGroups.CARDS, "Cards", () -> OCItems.NETWORK_CARD.get());
        core(ComponentGroups.UPGRADES, "Upgrades", () -> OCItems.INVENTORY_CONTROLLER_UPGRADE.get());
        core(ComponentGroups.BLOCKS, "Blocks", () -> OCBlocks.TRANSPOSER.get().asItem());
        core(ComponentGroups.VANILLA, "Minecraft Blocks", () -> OCBlocks.ADAPTER.get().asItem());
    }

    private ComponentDocs() {}

    private static void core(String id, String name, ItemLike icon) {
        GROUPS.put(id, new Group(id, name, icon, GROUPS.size()));
    }

    /** An item by id, as an icon, resolved when it's drawn; the adapter if there is no such item. */
    public static ItemLike icon(String item) {
        return () -> {
            Item found = ForgeRegistries.ITEMS.getValue(new ResourceLocation(item));
            return found == null || found == Items.AIR ? OCBlocks.ADAPTER.get().asItem() : found;
        };
    }

    /** Adds a group, after those added before it. */
    public static synchronized void group(String id, String name, ItemLike icon) {
        checkNotFrozen();
        if (GROUPS.containsKey(id)) {
            throw new IllegalArgumentException("Component doc group " + id + " exists");
        }
        GROUPS.put(id, new Group(id, name, icon, ADDON_GROUPS + GROUPS.size()));
    }

    /**
     * Adds a component's doc, in a group that may be added later. Several docs for the same name are fine (and
     * listed separately) when they're in different groups, e.g. the robot itself and the robot block.
     */
    public static synchronized void add(String group, String name, Consumer<? super ComponentDoc.Builder> definition) {
        checkNotFrozen();
        ComponentDoc.Builder builder = new ComponentDoc.Builder(group, name);
        definition.accept(builder);
        DOCS.computeIfAbsent(name, n -> new ArrayList<>()).add(builder.build());
    }

    private static void checkNotFrozen() {
        if (frozen) {
            throw new IllegalStateException("The component API reference is complete; add to it during mod " +
                    "construction or common setup");
        }
    }

    /**
     * Checks the reference and stops changes to it, once everyone has added theirs. Problems stop the game loading,
     * listing them all.
     */
    public static synchronized void freeze(ManualBook guide) {
        frozen = true;
        List<String> problems = problems(all(), GROUPS.keySet(), entry -> guide.entry(entry).isPresent(),
                id -> byId(id).isPresent());
        if (!problems.isEmpty()) {
            throw new IllegalStateException("The component API reference has problems:\n  " +
                    String.join("\n  ", problems));
        }
    }

    /**
     * What's wrong with docs: missing summaries or variants, unknown groups, bad markup, links to guide entries or
     * components that don't exist.
     */
    static List<String> problems(Collection<ComponentDoc> docs, Set<String> groups, Predicate<String> guideEntry,
                                 Predicate<String> component) {
        List<String> problems = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ComponentDoc doc : docs) {
            String where = "Component " + doc.name() + " (" + doc.group() + ")";
            if (!seen.add(doc.name() + "@" + doc.group())) {
                problems.add(where + " is documented twice in its group");
            }
            if (!groups.contains(doc.group())) {
                problems.add(where + " is in a group that doesn't exist");
            }
            if (!doc.name().matches("[a-z0-9_]+")) {
                problems.add(where + ": names are lowercase letters, digits and underscores");
            }
            if (doc.summary().isBlank()) {
                problems.add(where + " has no summary");
            }
            if (doc.variants().isEmpty()) {
                problems.add(where + " has no environment class");
            }
            List<String> texts = new ArrayList<>(List.of(doc.summary()));
            if (doc.obtain() != null) {
                texts.add(doc.obtain());
            }
            doc.signals().forEach(signal -> texts.add(signal.description()));
            doc.errors().forEach(error -> texts.add(error.when()));
            if (doc.errors().stream().anyMatch(error -> error.method() != null)) {
                Set<String> methods = new HashSet<>();
                doc.methods().forEach(method -> methods.add(method.name()));
                doc.values().forEach(value -> value.methods().forEach(method -> methods.add(method.name())));
                doc.errors().stream().filter(error -> error.method() != null && !methods.contains(error.method()))
                        .forEach(error -> problems.add(where + " documents errors of " + error.method() +
                                ", a method it doesn't have"));
            }
            doc.values().forEach(value -> texts.add(value.summary()));
            for (String text : texts) {
                ManualMarkup.parse(text, ManualMarkup.Palette.PLAIN).problems()
                        .forEach(problem -> problems.add(where + ": " + problem));
                for (String link : ManualMarkup.linkedEntries(text)) {
                    int hash = link.indexOf('#');
                    String target = hash < 0 ? link : link.substring(0, hash);
                    boolean found = target.startsWith("api:") ? component.test(target.substring(4)) :
                            guideEntry.test(target);
                    if (!found) {
                        problems.add(where + " links to " + link + ", which doesn't exist");
                    }
                }
            }
            doc.guide().stream().filter(entry -> !guideEntry.test(entry)).forEach(entry -> problems.add(where +
                    " leads to guide entry " + entry + ", which doesn't exist"));
        }
        return problems;
    }

    /** All groups, Open Computers' first. */
    public static synchronized List<Group> groups() {
        return GROUPS.values().stream().sorted(Comparator.comparingInt(Group::sortnum)).toList();
    }

    public static synchronized Optional<Group> group(String id) {
        return Optional.ofNullable(GROUPS.get(id));
    }

    /** All docs, by name. */
    public static synchronized List<ComponentDoc> all() {
        return DOCS.values().stream().flatMap(Collection::stream).toList();
    }

    public static List<ComponentDoc> in(String group) {
        return all().stream().filter(doc -> doc.group().equals(group)).toList();
    }

    /** The doc of a component; the first added when several have the name. */
    public static synchronized Optional<ComponentDoc> get(String name) {
        List<ComponentDoc> docs = DOCS.get(name);
        return docs == null || docs.isEmpty() ? Optional.empty() : Optional.of(docs.get(0));
    }

    /** A doc's id within the reference: its name, plus its group when several docs share the name. */
    public static synchronized String id(ComponentDoc doc) {
        List<ComponentDoc> docs = DOCS.getOrDefault(doc.name(), List.of());
        return docs.size() > 1 && docs.get(0) != doc ? doc.name() + "@" + doc.group() : doc.name();
    }

    /** A doc by {@link #id}. */
    public static synchronized Optional<ComponentDoc> byId(String id) {
        int at = id.indexOf('@');
        if (at < 0) {
            return get(id);
        }
        String name = id.substring(0, at), group = id.substring(at + 1);
        return DOCS.getOrDefault(name, List.of()).stream().filter(doc -> doc.group().equals(group)).findFirst();
    }
}
