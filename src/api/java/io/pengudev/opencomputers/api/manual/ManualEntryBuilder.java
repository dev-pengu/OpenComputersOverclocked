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

    /**
     * Where it's listed in its category, lowest first; defaults to the order entries are added in.
     */
    ManualEntryBuilder sortnum(int sortnum);

    /** Listed first, in italics. */
    ManualEntryBuilder priority();

    /**
     * Marked as unread until it's opened. Entries count as read by default, as they're reference
     * material.
     */
    ManualEntryBuilder unread();

    /** Hidden until the player has the advancement. */
    ManualEntryBuilder advancement(ResourceLocation advancement);

    /** Leads from the item to the given page, besides the items spotlight pages show. */
    ManualEntryBuilder mapping(ItemLike item, int page);

    ManualEntryBuilder page(ManualPage page);

    /** Allows a patchouli config flag expression to determine whether an entry should exist */
    ManualEntryBuilder flag(String flagExpression);

    /** Marks the entry as a secret and will not display until it has been discovered */
    ManualEntryBuilder secret();

    default ManualEntryBuilder text(String text) {
        return page(new ManualPage.Text(text, null, null, null));
    }

    default ManualEntryBuilder text(String title, String text) {
        return page(new ManualPage.Text(text, title, null, null));
    }

    /**
     * The item, large, with text below; its name is the title. Leads from the item to this page, in
     * Patchouli's own lookups too (holding its key over the item, sneak-using the book on a block).
     */
    default ManualEntryBuilder spotlight(ItemLike item, String text) {
        return page(new ManualPage.Spotlight(item, text, null, true, null, null));
    }

    default ManualEntryBuilder crafting(ResourceLocation recipe, @Nullable String text) {
        return page(new ManualPage.Crafting(recipe, null, text, null, null, null));
    }

    /** Two crafting recipes on one page, with text below. */
    default ManualEntryBuilder crafting(
                                        ResourceLocation recipe, @Nullable ResourceLocation recipe2,
                                        @Nullable String text) {
        return page(new ManualPage.Crafting(recipe, recipe2, text, null, null, null));
    }

    /**
     * Crafting pages with the items' recipes, two to a page: the recipes named after the items (see
     * {@link ManualPage#recipe}). Put them in the entry documenting the items: Patchouli leads from a
     * recipe's result to the page showing it.
     */
    default ManualEntryBuilder crafting(ItemLike... items) {
        for (int i = 0; i < items.length; i += 2) {
            ResourceLocation second = i + 1 < items.length ? ManualPage.recipe(items[i + 1]) : null;
            crafting(ManualPage.recipe(items[i]), second, null);
        }
        return this;
    }

    default ManualEntryBuilder smelting(ResourceLocation recipe, @Nullable String text) {
        return page(new ManualPage.Smelting(recipe, null, null, text, null, null));
    }

    default ManualEntryBuilder entity(ResourceLocation entity, @Nullable String text) {
        return page(new ManualPage.Entity(entity, null, null, null, null, null, text, null, null));
    }

    /**
     * An image, with a border and text below: a 256x256 texture of which the top left 200x200 shows.
     */
    default ManualEntryBuilder image(ResourceLocation image, @Nullable String text) {
        return page(new ManualPage.Image(List.of(image), null, true, text, null, null));
    }

    default ManualEntryBuilder image(
                                     String title, @Nullable String text, ResourceLocation... images) {
        return page(new ManualPage.Image(List.of(images), title, true, text, null, null));
    }

    default ManualEntryBuilder link(String url, String linkText, String text) {
        return page(new ManualPage.Link(url, linkText, text, null, null, null));
    }

    /** Related entries, by their ids within the book. */
    default ManualEntryBuilder relations(String... entries) {
        return page(new ManualPage.Relations(List.of(entries), null, null, null, null));
    }

    default ManualEntryBuilder empty() {
        return page(new ManualPage.Empty(true, null));
    }
}
