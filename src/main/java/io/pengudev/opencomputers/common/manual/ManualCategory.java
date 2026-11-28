package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualCategoryBuilder;
import io.pengudev.opencomputers.api.manual.ManualEntryBuilder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A category of a manual: a named group of entries on the landing page, or in a parent category. */
public record ManualCategory(ResourceLocation bookId, String id, String name, String description, ItemLike icon,
                             String flag, boolean secret, int sortnum,
                             @Nullable String parent, List<ManualEntry> entries) {

    public static final class Builder implements ManualCategoryBuilder {

        private final String id;
        private final String name;
        private final List<ManualEntry.Builder> entries = new ArrayList<>();
        private String description = "";
        private @Nullable ItemLike icon;
        private @Nullable String flag;
        private boolean secret;
        private int sortnum;
        private @Nullable String parent;

        Builder(String id, String name, int sortnum) {
            this.id = id;
            this.name = name;
            this.sortnum = sortnum;
        }

        String id() {
            return id;
        }

        @Override
        public Builder description(String description) {
            this.description = description;
            return this;
        }

        @Override
        public Builder icon(ItemLike icon) {
            this.icon = icon;
            return this;
        }

        @Override
        public ManualCategoryBuilder flag(String flagExpression) {
            this.flag = flagExpression;
            return this;
        }

        @Override
        public ManualCategoryBuilder secret() {
            this.secret = true;
            return this;
        }

        @Override
        public Builder sortnum(int sortnum) {
            this.sortnum = sortnum;
            return this;
        }

        @Override
        public Builder parent(String parent) {
            this.parent = parent;
            return this;
        }

        @Override
        public Builder entry(String id, String name, Consumer<ManualEntryBuilder> entry) {
            ManualEntry.Builder builder = new ManualEntry.Builder(this.id, id, name, entries.size());
            entry.accept(builder);
            entries.add(builder);
            return this;
        }

        ManualCategory build(ResourceLocation bookId, List<String> problems) {
            if (description.isBlank()) {
                problems.add("Category " + id + " has no description");
            }
            if (icon == null) {
                problems.add("Category " + id + " has no icon");
            }
            List<ManualEntry> built = entries.stream().map(entry -> entry.build(bookId, problems)).toList();
            return new ManualCategory(bookId, id, name, description, icon, flag, secret, sortnum, parent, built);
        }
    }

    /** {@code assets/<namespace>/patchouli_books/<book>/en_us/categories/<category>.json}. */
    public JsonObject categoryJson(ManualOutput output) {
        String key = key(id());
        JsonObject json = new JsonObject();
        json.addProperty("name", output.translate(key + ".name", name()));
        json.addProperty("description", output.translate(key + ".description", description()));
        json.addProperty("icon", ManualPages.itemId(icon()));
        json.addProperty("sortnum", sortnum());
        if (parent() != null) {
            json.addProperty(
                    "parent", Constants.resource(bookId.getNamespace(), parent()).toString());
        }
        if (flag() != null) {
            json.addProperty("flag", flag());
        }
        if (secret()) {
            json.addProperty("secret", true);
        }
        return json;
    }

    private String key(String suffix) {
        return "book." + bookId.getNamespace() + "." + bookId.getPath() + ".category." + suffix;
    }
}
