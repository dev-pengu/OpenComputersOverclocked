package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualCategoryBuilder;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualLocation;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A Patchouli book, written in Java: categories of entries of pages, with English text. {@link ManualFiles} turns it
 * into Patchouli's files, its text into lang keys ({@code book.<namespace>.<book>...}); the game uses it to find the
 * entry for an item, see {@link #locate}. Building it checks it: ids are unique and well formed, entries have pages
 * and icons, and links lead to entries that exist.
 */
public final class ManualBook {

    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
    private static final Pattern LINK = Pattern.compile("\\$\\(l:([^)]+)\\)");

    private final ResourceLocation id;
    private final String name;
    private final String landingText;
    private final @Nullable String subtitle;
    private final Map<String, JsonElement> settings;
    private final List<ManualCategory> categories;
    private final Map<String, ManualEntry> entries;
    private volatile @Nullable Map<Item, ManualLocation> locations;

    private ManualBook(Builder builder, List<ManualCategory> categories) {
        this.id = builder.id;
        this.name = builder.name;
        this.landingText = builder.landingText;
        this.subtitle = builder.subtitle;
        this.settings = Map.copyOf(builder.settings);
        this.categories = categories;
        Map<String, ManualEntry> entries = new LinkedHashMap<>();
        categories.forEach(category -> category.entries().forEach(entry -> entries.put(entry.id(), entry)));
        this.entries = entries;
    }

    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    public ResourceLocation id() {
        return id;
    }

    public List<ManualCategory> categories() {
        return categories;
    }

    public Iterable<ManualEntry> entries() {
        return entries.values();
    }

    public ResourceLocation entryId(String entry) {
        return Constants.resource(id.getNamespace(), entry);
    }

    public Optional<ManualLocation> locate(ItemLike item) {
        Map<Item, ManualLocation> locations = this.locations;
        if (locations == null) {
            Map<Item, ManualLocation> found = new HashMap<>();
            for (ManualEntry entry : entries.values()) {
                for (int page = 0; page < entry.pages().size(); page++) {
                    ManualLocation location = new ManualLocation(id, entryId(entry.id()), page);
                    ManualPages.items(entry.pages().get(page))
                            .forEach(shown -> found.putIfAbsent(shown.asItem(), location));
                }
            }
            for (ManualEntry entry : entries.values()) {
                entry.mappings().forEach((mapped, page) -> found.put(mapped.asItem(),
                        new ManualLocation(id, entryId(entry.id()), page)));
            }
            this.locations = locations = Map.copyOf(found);
        }
        return Optional.ofNullable(locations.get(item.asItem()));
    }

    // ----------------------------------------------------------------------- //

    private String key(String suffix) {
        return "book." + id.getNamespace() + "." + id.getPath() + "." + suffix;
    }

    /** {@code data/<namespace>/patchouli_books/<book>/book.json}. */
    public JsonObject bookJson(ManualOutput output) {
        JsonObject json = new JsonObject();
        json.addProperty("name", output.translate(key("name"), name));
        json.addProperty("landing_text", output.translate(key("landing_text"), landingText));
        if (subtitle != null) {
            json.addProperty("subtitle", output.translate(key("subtitle"), subtitle));
        }
        json.addProperty("i18n", true);
        json.addProperty("use_resource_pack", true);
        settings.forEach(json::add);
        return json;
    }

    /** {@code assets/<namespace>/patchouli_books/<book>/en_us/categories/<category>.json}. */
    public JsonObject categoryJson(ManualCategory category, ManualOutput output) {
        String key = key("category." + category.id());
        JsonObject json = new JsonObject();
        json.addProperty("name", output.translate(key + ".name", category.name()));
        json.addProperty("description", output.translate(key + ".description", category.description()));
        json.addProperty("icon", ManualPages.itemId(category.icon()));
        json.addProperty("sortnum", category.sortnum());
        if (category.parent() != null) {
            json.addProperty("parent", Constants.resource(id.getNamespace(), category.parent()).toString());
        }
        return json;
    }

    /** {@code assets/<namespace>/patchouli_books/<book>/en_us/entries/<category>/<entry>.json}. */
    public JsonObject entryJson(ManualEntry entry, ManualOutput output) {
        String key = key("entry." + entry.category() + "." + entry.path());
        JsonObject json = new JsonObject();
        json.addProperty("name", output.translate(key + ".name", entry.name()));
        json.addProperty("icon", ManualPages.itemId(entry.icon()));
        json.addProperty("category", Constants.resource(id.getNamespace(), entry.category()).toString());
        json.addProperty("sortnum", entry.sortnum());
        if (entry.priority()) {
            json.addProperty("priority", true);
        }
        if (entry.readByDefault()) {
            json.addProperty("read_by_default", true);
        }
        if (entry.advancement() != null) {
            json.addProperty("advancement", entry.advancement().toString());
        }
        if (!entry.mappings().isEmpty()) {
            JsonObject mappings = new JsonObject();
            entry.mappings().forEach((item, page) -> mappings.addProperty(ManualPages.itemId(item), page));
            json.add("extra_recipe_mappings", mappings);
        }
        JsonArray pages = new JsonArray();
        for (int i = 0; i < entry.pages().size(); i++) {
            pages.add(ManualPages.toJson(entry.pages().get(i), key + "." + i, output));
        }
        json.add("pages", pages);
        return json;
    }

    // ----------------------------------------------------------------------- //

    public static final class Builder implements ManualContentBuilder {

        private final ResourceLocation id;
        private final List<ManualCategory.Builder> categories = new ArrayList<>();
        private final List<Extension> extensions = new ArrayList<>();
        private final Map<String, JsonElement> settings = new LinkedHashMap<>();
        private String name = "";
        private String landingText = "";
        private @Nullable String subtitle;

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

        public Builder subtitle(String subtitle) {
            this.subtitle = subtitle;
            return this;
        }

        public Builder item(ItemLike item) {
            settings.put("dont_generate_book", new JsonPrimitive(true));
            return setting("custom_book_item", ManualPages.itemId(item));
        }

        public Builder texture(ResourceLocation texture) {
            return setting("book_texture", texture.toString());
        }

        public Builder showProgress(boolean showProgress) {
            settings.put("show_progress", new JsonPrimitive(showProgress));
            return this;
        }

        public Builder setting(String name, String value) {
            settings.put(name, new JsonPrimitive(value));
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
                problems.add("The book has no name");
            }
            if (landingText.isBlank()) {
                problems.add("The book has no landing text");
            }
            for (Extension extension : extensions) {
                categories.stream().filter(category -> category.id().equals(extension.category())).findFirst()
                        .ifPresentOrElse(extension.content(), () -> problems.add("Extending category " +
                                extension.category() + ", which doesn't exist"));
            }
            extensions.clear();
            List<ManualCategory> built = categories.stream().map(category -> category.build(problems)).toList();

            Set<String> categoryIds = new HashSet<>();
            Set<String> entryIds = new HashSet<>();
            for (ManualCategory category : built) {
                checkId("Category", category.id(), problems);
                if (!categoryIds.add(category.id())) {
                    problems.add("Category " + category.id() + " exists twice");
                }
                for (ManualEntry entry : category.entries()) {
                    checkId("Entry", entry.path(), problems);
                    if (!entryIds.add(entry.id())) {
                        problems.add("Entry " + entry.id() + " exists twice");
                    }
                }
            }
            for (ManualCategory category : built) {
                if (category.parent() != null && !categoryIds.contains(category.parent())) {
                    problems.add("Category " + category.id() + " has parent " + category.parent() +
                            ", which doesn't exist");
                }
                if (category.entries().isEmpty() &&
                        built.stream().noneMatch(other -> category.id().equals(other.parent()))) {
                    problems.add("Category " + category.id() + " is empty, so Patchouli wouldn't show it");
                }
            }
            List<String> texts = new ArrayList<>(List.of(landingText));
            built.forEach(category -> texts.add(category.description()));
            for (ManualCategory category : built) {
                for (ManualEntry entry : category.entries()) {
                    entry.pages().forEach(page -> ManualPages.texts(page).forEach(text -> {
                        for (String link : linkedEntries(text)) {
                            if (!entryIds.contains(link)) {
                                problems.add("Entry " + entry.id() + " links to " + link + ", which doesn't exist");
                            }
                        }
                    }));
                }
            }
            for (String text : texts) {
                for (String link : linkedEntries(text)) {
                    if (!entryIds.contains(link)) {
                        problems.add("A link to " + link + ", which doesn't exist");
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
    }

    /** The entries a text links to, without anchors; web links aren't included. */
    static Set<String> linkedEntries(String text) {
        Set<String> entries = new LinkedHashSet<>();
        Matcher matcher = LINK.matcher(text);
        while (matcher.find()) {
            String target = matcher.group(1);
            if (!target.startsWith("http://") && !target.startsWith("https://")) {
                int anchor = target.indexOf('#');
                entries.add(anchor < 0 ? target : target.substring(0, anchor));
            }
        }
        return entries;
    }
}
