package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.api.manual.ManualText;

import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.stream.Stream;

/** What manual pages contain, for checking and searching them. */
public final class ManualPages {

    private ManualPages() {}

    /** All of the page's text with markup, for checking its links; related entries count as links. */
    public static Stream<String> texts(ManualPage page) {
        if (page instanceof ManualPage.Text text) {
            return nonNull(text.text(), text.title());
        } else if (page instanceof ManualPage.Spotlight spotlight) {
            return nonNull(spotlight.text(), spotlight.title());
        } else if (page instanceof ManualPage.Items items) {
            return nonNull(items.text(), items.title());
        } else if (page instanceof ManualPage.Crafting crafting) {
            return nonNull(crafting.text(), crafting.title());
        } else if (page instanceof ManualPage.Image image) {
            return nonNull(image.text(), image.title());
        } else if (page instanceof ManualPage.Link link) {
            return nonNull(link.text(), link.title(), link.linkText());
        } else if (page instanceof ManualPage.Relations relations) {
            return Stream.concat(nonNull(relations.text(), relations.title()),
                    relations.entries().stream().map(entry -> ManualText.link(entry, "")));
        } else if (page instanceof ManualPage.Tiers tiers) {
            return Stream.concat(nonNull(tiers.title()), tiers.tiers().stream().flatMap(tier -> Stream.concat(
                    nonNull(tier.text()), tier.notes().stream().map(ManualPage.Text::text))));
        } else if (page instanceof ManualPage.Smelting smelting) {
            return nonNull(smelting.text(), smelting.title());
        }
        return Stream.empty();
    }

    /** Items the page puts in the spotlight, or its tiers' items, which lead to it from the item. */
    public static Stream<ItemLike> items(ManualPage page) {
        if (page instanceof ManualPage.Tiers tiers) {
            return tiers.tiers().stream().map(ManualPage.Tier::item);
        }
        return page instanceof ManualPage.Spotlight spotlight ? Stream.of(spotlight.item()) : Stream.empty();
    }

    /** The page's flag and those of the notes on it, for checking them. */
    public static Stream<String> flags(ManualPage page) {
        Stream<String> notes = page instanceof ManualPage.Tiers tiers ? tiers.tiers().stream()
                .flatMap(tier -> tier.notes().stream()).map(ManualPage.Text::flag) : Stream.empty();
        return Stream.concat(Stream.of(page.flag()), notes).filter(Objects::nonNull);
    }

    private static Stream<String> nonNull(@Nullable String... texts) {
        return Stream.of(texts).filter(Objects::nonNull);
    }
}
