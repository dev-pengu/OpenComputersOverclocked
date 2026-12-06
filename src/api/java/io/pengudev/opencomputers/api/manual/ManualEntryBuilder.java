package io.pengudev.opencomputers.api.manual;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Builds a manual entry: a named, ordered list of pages in a category, shown as one scrolling page. Its id within
 * the manual is {@code "<category>/<entry>"}, which is what {@link ManualText#link} takes.
 */
@ApiStatus.NonExtendable
public interface ManualEntryBuilder {

    /** The icon in the category's list and next to the title; defaults to the item of the first spotlight page. */
    ManualEntryBuilder icon(ItemLike icon);

    /** Where it's listed in its category, lowest first; defaults to the order entries are added in. */
    ManualEntryBuilder sortnum(int sortnum);

    /** Listed first, marked as worth reading. */
    ManualEntryBuilder priority();

    /** Leads from the item to the given page, besides the items spotlight pages show. */
    ManualEntryBuilder mapping(ItemLike item, int page);

    ManualEntryBuilder page(ManualPage page);

    /**
     * A flag expression: the entry only shows while it's true. A flag is a name, such as a recipe set's or an
     * integration's, or {@code mod:<modid>}, set while that mod is loaded; {@code !} negates one;
     * {@code &a,b} is true when all of a list are, {@code |a,b} when any is.
     *
     * @see io.pengudev.opencomputers.api.module.ManualAPI#addFlag
     */
    ManualEntryBuilder flag(String flagExpression);

    default ManualEntryBuilder text(String text) {
        return page(new ManualPage.Text(text, null, null, null));
    }

    default ManualEntryBuilder text(String title, String text) {
        return page(new ManualPage.Text(text, title, null, null));
    }

    /** The item, large, with text below; its name is the title. Leads from the item to this page. */
    default ManualEntryBuilder spotlight(ItemLike item, String text) {
        return page(new ManualPage.Spotlight(item, text, null, null, null));
    }

    /** A row of items, e.g. an item's tiers, with a caption above. */
    default ManualEntryBuilder items(String title, ItemLike... items) {
        return page(new ManualPage.Items(List.of(items), title, null, null, null));
    }

    /** An item's tiers as tabs, each with its item, text and recipe; see {@link ManualPage.Tiers}. */
    default ManualEntryBuilder tiers(ManualPage.Tier... tiers) {
        return page(new ManualPage.Tiers(List.of(tiers), null, null, null));
    }

    /** A tab of {@link #tiers}. */
    static ManualPage.Tier tier(String label, ItemLike item, @Nullable String text) {
        return new ManualPage.Tier(label, item, text);
    }

    default ManualEntryBuilder crafting(ResourceLocation recipe, @Nullable String text) {
        return page(new ManualPage.Crafting(recipe, null, text, null, null, null));
    }

    /** Two crafting recipes side by side, with text below. */
    default ManualEntryBuilder crafting(ResourceLocation recipe, @Nullable ResourceLocation recipe2,
                                        @Nullable String text) {
        return page(new ManualPage.Crafting(recipe, recipe2, text, null, null, null));
    }

    /**
     * Crafting pages with the items' recipes, two to a page: the recipes named after the items (see
     * {@link ManualPage#recipe}).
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

    /** An image, with a border and text below: a 256x256 texture of which the top left 200x200 shows. */
    default ManualEntryBuilder image(ResourceLocation image, @Nullable String text) {
        return page(new ManualPage.Image(List.of(image), null, true, text, null, null));
    }

    default ManualEntryBuilder image(String title, @Nullable String text, ResourceLocation... images) {
        return page(new ManualPage.Image(List.of(images), title, true, text, null, null));
    }

    default ManualEntryBuilder link(String url, String linkText, String text) {
        return page(new ManualPage.Link(url, linkText, text, null, null, null));
    }

    /** Related entries, by their ids within the manual. */
    default ManualEntryBuilder relations(String... entries) {
        return page(new ManualPage.Relations(List.of(entries), null, null, null, null));
    }
}
