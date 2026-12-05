package io.pengudev.opencomputers.api.manual;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A page of a manual entry. The Data Pad shows an entry's pages one after the other, on one scrolling page, so a
 * "page" is a section of it: consecutive text pages read as consecutive paragraphs. Text is English, with
 * {@link ManualText} markup; it can be translated under keys made from the page's place in the manual.
 * {@link ManualEntryBuilder} has shorthands for the common cases; use these for the rest, such as anchors and flags.
 */
public sealed interface ManualPage {

    /**
     * The id of the item's recipe, by convention the item's own id. Items are resolved, so only call this once
     * registration is over, e.g. while adding manual content.
     */
    static ResourceLocation recipe(ItemLike item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item.asItem());
        if (id == null) {
            throw new IllegalArgumentException("Unregistered item: " + item);
        }
        return id;
    }

    /** An anchor other entries can link to, {@code "<category>/<entry>#<anchor>"}. */
    @Nullable
    String anchor();

    /** A flag expression deciding whether the page shows, see {@link ManualEntryBuilder#flag}. */
    @Nullable
    String flag();

    /** Text, with an optional title, a heading above it. */
    record Text(String text, @Nullable String title, @Nullable String anchor, @Nullable String flag)
            implements ManualPage {}

    /**
     * An item, large, with its name or a title next to it and text below. Leads from the item to this page, see
     * {@link io.pengudev.opencomputers.api.module.ManualAPI#locate}.
     */
    record Spotlight(ItemLike item, @Nullable String text, @Nullable String title, @Nullable String anchor,
                     @Nullable String flag)
            implements ManualPage {}

    /**
     * A row of items, with an optional caption above and text below, e.g. an item's tiers or variants. Hovering one
     * shows its tooltip, clicking it opens its page. Unlike spotlights, these don't lead to this page.
     */
    record Items(List<ItemLike> items, @Nullable String title, @Nullable String text, @Nullable String anchor,
                 @Nullable String flag)
            implements ManualPage {

        public Items {
            if (items.isEmpty()) {
                throw new IllegalArgumentException("An item row needs an item");
            }
            items = List.copyOf(items);
        }
    }

    /**
     * An item's tiers as tabs: the chosen tier's item, large, its text and its recipe (the one named after the item,
     * see {@link #recipe}, when the game has it). Leads from each tier's item to this page, with its tab chosen.
     */
    record Tiers(List<Tier> tiers, @Nullable String title, @Nullable String anchor, @Nullable String flag)
            implements ManualPage {

        public Tiers {
            if (tiers.size() < 2) {
                throw new IllegalArgumentException("Tiers need at least two tiers");
            }
            tiers = List.copyOf(tiers);
        }
    }

    /**
     * A tab of {@link Tiers}.
     *
     * @param label the tab's label, e.g. {@code "T1"} or {@code "Creative"}
     * @param notes text below the recipe, each shown while its flag holds, e.g. how the item is made with a
     *              recipe set that has no crafting recipe for it
     */
    record Tier(String label, ItemLike item, @Nullable String text, List<Text> notes) {

        public Tier {
            notes = List.copyOf(notes);
        }

        public Tier(String label, ItemLike item, @Nullable String text) {
            this(label, item, text, List.of());
        }

        /** This tier with a note below its recipe, shown while the flag expression holds (always, for null). */
        public Tier withNote(String text, @Nullable String flag) {
            List<Text> added = new java.util.ArrayList<>(notes);
            added.add(new Text(text, null, null, flag));
            return new Tier(label, item, this.text, added);
        }
    }

    /**
     * One or two crafting recipes, with text below. Recipes the game doesn't have, e.g. those of other recipe sets,
     * aren't shown.
     */
    record Crafting(ResourceLocation recipe, @Nullable ResourceLocation recipe2, @Nullable String text,
                    @Nullable String title, @Nullable String anchor, @Nullable String flag)
            implements ManualPage {}

    record Smelting(ResourceLocation recipe, @Nullable ResourceLocation recipe2, @Nullable String title,
                    @Nullable String text, @Nullable String anchor, @Nullable String flag)
            implements ManualPage {}

    /** Images, 256x256 textures of which the top left 200x200 show, cycled through when there are several. */
    record Image(List<ResourceLocation> images, @Nullable String title, boolean border, @Nullable String text,
                 @Nullable String anchor, @Nullable String flag)
            implements ManualPage {

        public Image {
            if (images.isEmpty()) {
                throw new IllegalArgumentException("An image page needs an image");
            }
            images = List.copyOf(images);
        }
    }

    /** Text with a button opening a web page. */
    record Link(String url, String linkText, @Nullable String text, @Nullable String title,
                @Nullable String anchor, @Nullable String flag)
            implements ManualPage {}

    /** A list of related entries, by their ids within the manual, {@code "<category>/<entry>"}. */
    record Relations(List<String> entries, @Nullable String title, @Nullable String text,
                     @Nullable String anchor, @Nullable String flag)
            implements ManualPage {

        public Relations {
            entries = List.copyOf(entries);
        }
    }
}
