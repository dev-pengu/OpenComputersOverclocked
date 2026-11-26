package io.pengudev.opencomputers.api.manual;

import net.minecraft.resources.ResourceLocation;

/**
 * A place in a Patchouli book: an entry, and a page of it. The book doesn't have to be Open Computers' manual, so
 * addons can point at their own books.
 *
 * @param book  the book's id, e.g. {@code open_computers_rebooted:manual}
 * @param entry the entry's id, e.g. {@code open_computers_rebooted:blocks/capacitor}
 * @param page  the page of the entry, from 0; the book opens at the spread showing it
 */
public record ManualLocation(ResourceLocation book, ResourceLocation entry, int page) {

    public ManualLocation {
        if (page < 0) {
            throw new IllegalArgumentException("Negative page: " + page);
        }
    }

    /** The first page of an entry. */
    public ManualLocation(ResourceLocation book, ResourceLocation entry) {
        this(book, entry, 0);
    }
}
