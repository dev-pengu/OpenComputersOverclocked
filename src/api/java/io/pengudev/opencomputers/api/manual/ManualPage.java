package io.pengudev.opencomputers.api.manual;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A page of a manual entry, one of Patchouli's page types. Text is English, with {@link ManualText} markup; the
 * manual puts it in the lang file under keys made from the page's place in the book, so it can be translated.
 * {@link ManualEntryBuilder} has shorthands for the common cases; use these for the rest, such as anchors.
 */
public sealed interface ManualPage {

    /** An anchor other entries can link to, {@code "<category>/<entry>#<anchor>"}. */
    @Nullable
    String anchor();

    /** Text, with an optional title, which makes it start lower down. */
    record Text(String text, @Nullable String title, @Nullable String anchor) implements ManualPage {}

    /**
     * An item, large, with its name or a title above it and text below. Leads from the item to this page, see
     * {@link io.pengudev.opencomputers.api.module.ManualAPI#locate}.
     */
    record Spotlight(ItemLike item, @Nullable String text, @Nullable String title, boolean linkRecipe,
                     @Nullable String anchor)
            implements ManualPage {}

    /** One or two crafting recipes, with text below. */
    record Crafting(ResourceLocation recipe, @Nullable ResourceLocation recipe2, @Nullable String text,
                    @Nullable String title, @Nullable String anchor)
            implements ManualPage {}

    /** Images, 256x256 textures of which the top left 200x200 show, cycled through when there are several. */
    record Image(List<ResourceLocation> images, @Nullable String title, boolean border, @Nullable String text,
                 @Nullable String anchor)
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
                @Nullable String anchor)
            implements ManualPage {}

    /** A list of related entries, by their ids within the book, {@code "<category>/<entry>"}. */
    record Relations(List<String> entries, @Nullable String title, @Nullable String text,
                     @Nullable String anchor)
            implements ManualPage {

        public Relations {
            entries = List.copyOf(entries);
        }
    }

    /** A blank page, e.g. to start the next page on the left. */
    record Empty(boolean drawFiller) implements ManualPage {

        @Override
        public @Nullable String anchor() {
            return null;
        }
    }
}
