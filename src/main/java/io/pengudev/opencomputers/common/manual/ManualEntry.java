package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualEntryBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An entry of a manual: a named, ordered list of pages in a category. Its id within the book is
 * {@code "<category>/<entry>"}, which is what links use.
 *
 * @param mappings items that lead to the entry besides those its pages show, to the page they lead to
 */
public record ManualEntry(String category, String name, String path, ItemLike icon, List<ManualPage> pages,
                          int sortnum, boolean priority, boolean readByDefault, @Nullable ResourceLocation advancement,
                          Map<ItemLike, Integer> mappings) {

    /** The entry's id within the book, {@code "<category>/<entry>"}. */
    public String id() {
        return category + "/" + path;
    }

    public static final class Builder implements ManualEntryBuilder {

        private final String category;
        private final String path;
        private final String name;
        private final List<ManualPage> pages = new ArrayList<>();
        private final Map<ItemLike, Integer> mappings = new LinkedHashMap<>();
        private @Nullable ItemLike icon;
        private int sortnum;
        private boolean priority;
        private boolean readByDefault = true;
        private @Nullable ResourceLocation advancement;

        Builder(String category, String path, String name, int sortnum) {
            this.category = category;
            this.path = path;
            this.name = name;
            this.sortnum = sortnum;
        }

        @Override
        public Builder icon(ItemLike icon) {
            this.icon = icon;
            return this;
        }

        @Override
        public Builder sortnum(int sortnum) {
            this.sortnum = sortnum;
            return this;
        }

        @Override
        public Builder priority() {
            this.priority = true;
            return this;
        }

        @Override
        public Builder unread() {
            this.readByDefault = false;
            return this;
        }

        @Override
        public Builder advancement(ResourceLocation advancement) {
            this.advancement = advancement;
            return this;
        }

        @Override
        public Builder mapping(ItemLike item, int page) {
            mappings.put(item, page);
            return this;
        }

        @Override
        public Builder page(ManualPage page) {
            pages.add(page);
            return this;
        }

        ManualEntry build(List<String> problems) {
            String id = category + "/" + path;
            if (pages.isEmpty()) {
                problems.add("Entry " + id + " has no pages");
            }
            ItemLike icon = this.icon;
            if (icon == null) {
                icon = pages.stream().flatMap(ManualPages::items).findFirst().orElse(null);
            }
            if (icon == null) {
                problems.add("Entry " + id + " has no icon, and no spotlight page to take one from");
            }
            mappings.forEach((item, page) -> {
                if (page < 0 || page >= pages.size()) {
                    problems.add("Entry " + id + " maps an item to page " + page + ", which it doesn't have");
                }
            });
            return new ManualEntry(category, name, path, icon, List.copyOf(pages), sortnum, priority,
                    readByDefault, advancement, Map.copyOf(mappings));
        }
    }
}
