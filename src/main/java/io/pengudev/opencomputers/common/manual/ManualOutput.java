package io.pengudev.opencomputers.common.manual;

/** Where a manual's text goes as it's turned into Patchouli's files: the translations, under generated keys. */
public interface ManualOutput {

    /** Records the English text under the key, returning the key, which Patchouli looks up. */
    String translate(String key, String english);

    /** The full id of an entry, given its id within the book, {@code "<category>/<entry>"}. */
    String entryId(String entry);
}
