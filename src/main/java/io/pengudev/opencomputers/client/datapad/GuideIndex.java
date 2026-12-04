package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.ManualCategory;
import io.pengudev.opencomputers.common.manual.ManualEntry;
import io.pengudev.opencomputers.common.manual.ManualFlags;
import io.pengudev.opencomputers.common.manual.ManualMarkup;
import io.pengudev.opencomputers.common.manual.ManualPages;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What the guide shows (whose flags are set), and searching it. */
final class GuideIndex {

    private GuideIndex() {}

    static boolean visible(ManualCategory category) {
        return ManualFlags.test(category.flag()) &&
                (category.parent() == null || DataPadScreen.manual().category(category.parent())
                        .map(GuideIndex::visible).orElse(true));
    }

    static boolean visible(ManualEntry entry) {
        return ManualFlags.test(entry.flag()) &&
                DataPadScreen.manual().category(entry.category()).map(GuideIndex::visible).orElse(true);
    }

    static List<ManualEntry> entries(ManualCategory category) {
        return category.entries().stream().filter(GuideIndex::visible).toList();
    }

    /** The visible entries in the category and its subcategories. */
    static int count(ManualBook book, ManualCategory category) {
        int count = entries(category).size();
        for (ManualCategory child : book.children(category.id())) {
            if (visible(child)) {
                count += count(book, child);
            }
        }
        return count;
    }

    // ----------------------------------------------------------------------- //

    /** An entry's searchable text, lower case. */
    private record Searchable(ManualEntry entry, String name, String items, String text) {}

    private static List<Searchable> searchables;
    private static String language = "";

    /**
     * The visible entries matching every word of the query, best first: names starting with it, then names
     * containing it, then entries about items whose names match, then those whose text does.
     */
    static List<ManualEntry> search(ManualBook book, String query) {
        List<String> words = Stream.of(query.toLowerCase(Locale.ROOT).trim().split("\\s+"))
                .filter(word -> !word.isEmpty()).toList();
        if (words.isEmpty()) {
            return List.of();
        }
        String phrase = String.join(" ", words);
        record Scored(ManualEntry entry, int score) {}
        List<Scored> found = new ArrayList<>();
        for (Searchable searchable : searchables(book)) {
            if (!visible(searchable.entry())) {
                continue;
            }
            int score = 0;
            if (searchable.name().startsWith(phrase)) {
                score = 400;
            } else if (searchable.name().contains(phrase)) {
                score = 300;
            } else if (searchable.items().contains(phrase)) {
                score = 200;
            } else if (words.stream().allMatch(word -> searchable.name().contains(word) ||
                    searchable.items().contains(word) || searchable.text().contains(word))) {
                        score = 100 + (int) words.stream().filter(searchable.name()::contains).count() * 10;
                    }
            if (score > 0) {
                found.add(new Scored(searchable.entry(), score));
            }
        }
        found.sort(Comparator.comparingInt(Scored::score).reversed()
                .thenComparing(scored -> book.name(scored.entry())));
        return found.stream().map(Scored::entry).limit(60).toList();
    }

    /** Made on first use, and again when the language changes. */
    private static List<Searchable> searchables(ManualBook book) {
        String current = net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected();
        if (searchables == null || !current.equals(language)) {
            List<Searchable> made = new ArrayList<>();
            for (ManualEntry entry : book.entries()) {
                String items = Stream.concat(entry.pages().stream().flatMap(GuideIndex::items),
                        entry.mappings().keySet().stream())
                        .map(item -> new ItemStack(item).getHoverName().getString())
                        .collect(Collectors.joining("\n"));
                StringBuilder text = new StringBuilder();
                for (int i = 0; i < entry.pages().size(); i++) {
                    int page = i;
                    if (entry.pages().get(i) instanceof ManualPage.Text textPage) {
                        text.append(ManualMarkup.plain(book.pageText(entry, page, "text", textPage.text())));
                    } else {
                        ManualPages.texts(entry.pages().get(i)).forEach(markup -> text.append(ManualMarkup.plain(
                                markup)).append('\n'));
                    }
                    text.append('\n');
                }
                made.add(new Searchable(entry, book.name(entry).toLowerCase(Locale.ROOT),
                        items.toLowerCase(Locale.ROOT), text.toString().toLowerCase(Locale.ROOT)));
            }
            searchables = made;
            language = current;
        }
        return searchables;
    }

    private static Stream<ItemLike> items(ManualPage page) {
        if (page instanceof ManualPage.Items items) {
            return items.items().stream();
        }
        return ManualPages.items(page);
    }
}
