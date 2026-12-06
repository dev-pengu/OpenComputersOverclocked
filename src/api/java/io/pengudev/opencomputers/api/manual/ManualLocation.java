package io.pengudev.opencomputers.api.manual;

/**
 * A place in Open Computers' manual, which the Data Pad shows: an entry, and a page of it, which the entry is
 * scrolled to.
 *
 * @param entry the entry's id within the manual, {@code "<category>/<entry>"}, e.g. {@code "power/capacitor"}
 * @param page  the page of the entry, from 0
 */
public record ManualLocation(String entry, int page) {

    public ManualLocation {
        if (page < 0) {
            throw new IllegalArgumentException("Negative page: " + page);
        }
        if (entry.indexOf('/') <= 0) {
            throw new IllegalArgumentException("Not an entry id, <category>/<entry>: " + entry);
        }
    }

    /** The start of an entry. */
    public ManualLocation(String entry) {
        this(entry, 0);
    }
}
