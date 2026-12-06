package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualCategoryBuilder;
import io.pengudev.opencomputers.api.manual.ManualEntryBuilder;

import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * A category of a manual: a named group of entries, at the top level or in a parent category. Entries are in the
 * order they're listed in.
 */
public record ManualCategory(String id, String name, String description, ItemLike icon, @Nullable String flag,
                             int sortnum, @Nullable String parent, List<ManualEntry> entries) {

    public static final class Builder implements ManualCategoryBuilder {

        private final String id;
        private final String name;
        private final List<ManualEntry.Builder> entries = new ArrayList<>();
        private String description = "";
        private @Nullable ItemLike icon;
        private @Nullable String flag;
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
        public Builder flag(String flagExpression) {
            this.flag = flagExpression;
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

        ManualCategory build(List<String> problems) {
            if (description.isBlank()) {
                problems.add("Category " + id + " has no description");
            }
            if (icon == null) {
                problems.add("Category " + id + " has no icon");
            }
            List<ManualEntry> built = entries.stream().map(entry -> entry.build(problems))
                    .sorted(Comparator.comparing(ManualEntry::priority).reversed()
                            .thenComparingInt(ManualEntry::sortnum))
                    .toList();
            return new ManualCategory(id, name, description, icon, flag, sortnum, parent, built);
        }
    }
}
