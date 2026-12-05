package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualCategoryBuilder;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.api.manual.ManualPage;

import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * A manual, written in Java: categories of entries of pages, with English text, which the Data Pad shows. Text can be
 * translated under keys made from its place in the manual (see {@link #text}). Building it checks it: ids are unique
 * and well formed, entries have pages and icons, markup and flags are valid, and links lead to entries (and anchors)
 * that exist.
 */
public final class ManualBook {

    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");

    private final ResourceLocation id;
    private final String name;
    private final String landingText;
    private final List<ManualCategory> categories;
    private final Map<String, ManualCategory> categoriesById;
    private final Map<String, ManualEntry> entries;
    private volatile @Nullable Map<Item, ManualLocation> locations;

    private ManualBook(Builder builder, List<ManualCategory> categories) {
        this.id = builder.id;
        this.name = builder.name;
        this.landingText = builder.landingText;
        this.categories = categories;
        Map<String, ManualCategory> categoriesById = new LinkedHashMap<>();
        Map<String, ManualEntry> entries = new LinkedHashMap<>();
        for (ManualCategory category : categories) {
            categoriesById.put(category.id(), category);
            category.entries().forEach(entry -> entries.put(entry.id(), entry));
        }
        this.categoriesById = categoriesById;
        this.entries = entries;
    }

    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    public ResourceLocation id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String landingText() {
        return landingText;
    }

    /** All categories, by their sortnum. */
    public List<ManualCategory> categories() {
        return categories;
    }

    /** The categories in the category, or the top level ones for null, by their sortnum. */
    public List<ManualCategory> children(@Nullable String parent) {
        return categories.stream().filter(category -> java.util.Objects.equals(category.parent(), parent)).toList();
    }

    public Optional<ManualCategory> category(String id) {
        return Optional.ofNullable(categoriesById.get(id));
    }

    public Iterable<ManualEntry> entries() {
        return entries.values();
    }

    /** An entry by its id within the manual, {@code "<category>/<entry>"}. */
    public Optional<ManualEntry> entry(String id) {
        return Optional.ofNullable(entries.get(id));
    }

    public Optional<ManualLocation> locate(ItemLike item) {
        return Optional.ofNullable(locations().get(item.asItem()));
    }

    /**
     * Where items lead: the first page showing them (a spotlight), unless an entry maps them elsewhere. Made on first
     * use, as items are only resolved once registration is over.
     */
    private Map<Item, ManualLocation> locations() {
        Map<Item, ManualLocation> locations = this.locations;
        if (locations == null) {
            Map<Item, ManualLocation> found = new HashMap<>();
            for (ManualEntry entry : entries.values()) {
                for (int page = 0; page < entry.pages().size(); page++) {
                    ManualLocation location = new ManualLocation(entry.id(), page);
                    ManualPages.items(entry.pages().get(page))
                            .forEach(shown -> found.putIfAbsent(shown.asItem(), location));
                }
            }
            for (ManualEntry entry : entries.values()) {
                entry.mappings().forEach((mapped, page) -> found.put(mapped.asItem(),
                        new ManualLocation(entry.id(), page)));
            }
            this.locations = locations = Map.copyOf(found);
        }
        return locations;
    }

    // ----------------------------------------------------------------------- //
    // Text, translated where there's a translation.

    /** The text in the current language: its translation under the key if there is one, else the English. */
    public String text(String key, String english) {
        return Language.getInstance().getOrDefault(key, english);
    }

    public String key(String suffix) {
        return "manual." + id.getNamespace() + "." + id.getPath() + "." + suffix;
    }

    public String name(ManualCategory category) {
        return text(key("category." + category.id() + ".name"), category.name());
    }

    public String description(ManualCategory category) {
        return text(key("category." + category.id() + ".description"), category.description());
    }

    public String name(ManualEntry entry) {
        return text(entryKey(entry, "name"), entry.name());
    }

    /** One of the texts of one of the entry's pages, e.g. {@code "text"} or {@code "title"}. */
    public String pageText(ManualEntry entry, int page, String field, String english) {
        return text(entryKey(entry, page + "." + field), english);
    }

    public String bookName() {
        return text(key("name"), name);
    }

    public String bookLandingText() {
        return text(key("landing_text"), landingText);
    }

    private String entryKey(ManualEntry entry, String suffix) {
        return key("entry." + entry.category() + "." + entry.path() + "." + suffix);
    }

    // ----------------------------------------------------------------------- //

    public static final class Builder implements ManualContentBuilder {

        private final ResourceLocation id;
        private final List<ManualCategory.Builder> categories = new ArrayList<>();
        private final List<Extension> extensions = new ArrayList<>();
        private String name = "";
        private String landingText = "";

        private Builder(ResourceLocation id) {
            this.id = id;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder landingText(String landingText) {
            this.landingText = landingText;
            return this;
        }

        @Override
        public Builder category(String id, String name, Consumer<ManualCategoryBuilder> category) {
            ManualCategory.Builder builder = new ManualCategory.Builder(id, name, categories.size());
            category.accept(builder);
            categories.add(builder);
            return this;
        }

        /** Applied when the book is built, so categories may be extended before they're added. */
        @Override
        public Builder extendCategory(String id, Consumer<ManualCategoryBuilder> category) {
            extensions.add(new Extension(id, category));
            return this;
        }

        private record Extension(String category, Consumer<ManualCategoryBuilder> content) {}

        public ManualBook build() {
            List<String> problems = new ArrayList<>();
            if (name.isBlank()) {
                problems.add("The manual has no name");
            }
            if (landingText.isBlank()) {
                problems.add("The manual has no landing text");
            }
            for (Extension extension : extensions) {
                categories.stream()
                        .filter(category -> category.id().equals(extension.category()))
                        .findFirst()
                        .ifPresentOrElse(extension.content(), () -> problems.add(
                                "Extending category " + extension.category() + ", which doesn't exist"));
            }
            extensions.clear();
            List<ManualCategory> built = categories.stream().map(category -> category.build(problems))
                    .sorted(Comparator.comparingInt(ManualCategory::sortnum))
                    .toList();

            Set<String> categoryIds = new HashSet<>();
            Map<String, ManualEntry> entries = new HashMap<>();
            for (ManualCategory category : built) {
                checkId("Category", category.id(), problems);
                if (!categoryIds.add(category.id())) {
                    problems.add("Category " + category.id() + " exists twice");
                }
                checkFlag("Category " + category.id(), category.flag(), problems);
                for (ManualEntry entry : category.entries()) {
                    checkId("Entry", entry.path(), problems);
                    if (entries.putIfAbsent(entry.id(), entry) != null) {
                        problems.add("Entry " + entry.id() + " exists twice");
                    }
                    checkFlag("Entry " + entry.id(), entry.flag(), problems);
                    entry.pages().forEach(page -> ManualPages.flags(page)
                            .forEach(flag -> checkFlag("Entry " + entry.id(), flag, problems)));
                }
            }
            for (ManualCategory category : built) {
                if (category.parent() != null && !categoryIds.contains(category.parent())) {
                    problems.add("Category " + category.id() + " has parent " + category.parent() +
                            ", which doesn't exist");
                }
                if (category.entries().isEmpty() &&
                        built.stream().noneMatch(other -> category.id().equals(other.parent()))) {
                    problems.add("Category " + category.id() + " is empty");
                }
            }
            checkText("The landing text", landingText, entries, problems);
            for (ManualCategory category : built) {
                checkText("Category " + category.id(), category.description(), entries, problems);
                for (ManualEntry entry : category.entries()) {
                    for (ManualPage page : entry.pages()) {
                        ManualPages.texts(page).forEach(text -> checkText("Entry " + entry.id(), text, entries,
                                problems));
                    }
                }
            }
            if (!problems.isEmpty()) {
                throw new IllegalStateException("The " + id + " manual has problems:\n  " +
                        String.join("\n  ", problems));
            }
            return new ManualBook(this, built);
        }

        private static void checkId(String kind, String id, List<String> problems) {
            if (!ID.matcher(id).matches()) {
                problems.add(kind + " id " + id + " should be lowercase letters, digits and underscores");
            }
        }

        private static void checkFlag(String where, @Nullable String flag, List<String> problems) {
            if (flag != null) {
                ManualFlags.problems(flag).forEach(problem -> problems.add(where + ": " + problem));
            }
        }

        private static void checkText(String where, String text, Map<String, ManualEntry> entries,
                                      List<String> problems) {
            ManualMarkup.parse(text, ManualMarkup.Palette.PLAIN).problems()
                    .forEach(problem -> problems.add(where + ": " + problem));
            for (String link : ManualMarkup.linkedEntries(text)) {
                if (link.startsWith("api:")) {
                    continue;
                }
                int hash = link.indexOf('#');
                String target = hash < 0 ? link : link.substring(0, hash);
                ManualEntry entry = entries.get(target);
                if (entry == null) {
                    problems.add(where + " links to " + target + ", which doesn't exist");
                } else if (hash >= 0 && entry.anchorPage(link.substring(hash + 1)) < 0) {
                    problems.add(where + " links to " + link + ", an anchor that doesn't exist");
                }
            }
        }
    }
}
