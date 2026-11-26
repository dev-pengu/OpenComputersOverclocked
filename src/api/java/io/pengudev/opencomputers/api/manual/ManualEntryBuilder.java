package io.pengudev.opencomputers.api.manual;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Builds a manual entry: a named, ordered list of pages in a category. Its id within the book is
 * {@code "<category>/<entry>"}, which is what {@link ManualText#link} takes.
 */
@ApiStatus.NonExtendable
public interface ManualEntryBuilder {

    /** The icon in the category's list; defaults to the item of the first spotlight page. */
    ManualEntryBuilder icon(ItemLike icon);

    /** Where it's listed in its category, lowest first; defaults to the order entries are added in. */
    ManualEntryBuilder sortnum(int sortnum);

    /** Listed first, in italics. */
    ManualEntryBuilder priority();

    /** Marked as unread until it's opened. Entries count as read by default, as they're reference material. */
    ManualEntryBuilder unread();

    /** Hidden until the player has the advancement. */
    ManualEntryBuilder advancement(ResourceLocation advancement);

    /** Leads from the item to the given page, besides the items spotlight pages show. */
    ManualEntryBuilder mapping(ItemLike item, int page);

    ManualEntryBuilder page(ManualPage page);

    default ManualEntryBuilder text(String text) {
        return page(new ManualPage.Text(text, null, null));
    }

    default ManualEntryBuilder text(String title, String text) {
        return page(new ManualPage.Text(text, title, null));
    }

    /** The item, large, with text below; its name is the title. */
    default ManualEntryBuilder spotlight(ItemLike item, String text) {
        return page(new ManualPage.Spotlight(item, text, null, false, null));
    }

    default ManualEntryBuilder crafting(ResourceLocation recipe, @Nullable String text) {
        return page(new ManualPage.Crafting(recipe, null, text, null, null));
    }

    default ManualEntryBuilder image(String title, @Nullable String text, ResourceLocation... images) {
        return page(new ManualPage.Image(List.of(images), title, true, text, null));
    }

    default ManualEntryBuilder link(String url, String linkText, String text) {
        return page(new ManualPage.Link(url, linkText, text, null, null));
    }

    /** Related entries, by their ids within the book. */
    default ManualEntryBuilder relations(String... entries) {
        return page(new ManualPage.Relations(List.of(entries), null, null, null));
    }

    default ManualEntryBuilder empty() {
        return page(new ManualPage.Empty(true));
    }
}
