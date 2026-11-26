package io.pengudev.opencomputers.api.manual;

/**
 * Helpers for Patchouli's text markup, so manual text reads as plain Java strings. Links to entries take the entry's
 * id within the book, {@code "<category>/<entry>"}, optionally followed by {@code "#<anchor>"}; the manual checks
 * they exist when it's built.
 */
public final class ManualText {

    /** A line break. */
    public static final String BR = "$(br)";
    /** A blank line, between paragraphs. */
    public static final String PARAGRAPH = "$(br2)";

    private ManualText() {}

    /** Paragraphs, separated by blank lines. */
    public static String paragraphs(String... paragraphs) {
        return String.join(PARAGRAPH, paragraphs);
    }

    /** A bulleted list, starting on a new line. */
    public static String list(String... items) {
        StringBuilder text = new StringBuilder();
        for (String item : items) {
            text.append("$(li)").append(item);
        }
        return text.toString();
    }

    /** The name of an item or block, highlighted the way Patchouli highlights items. */
    public static String item(String text) {
        return "$(item)" + text + "$()";
    }

    /** A concept worth noticing, highlighted. */
    public static String thing(String text) {
        return "$(thing)" + text + "$()";
    }

    public static String bold(String text) {
        return "$(l)" + text + "$()";
    }

    public static String italic(String text) {
        return "$(o)" + text + "$()";
    }

    /** A key binding's current key, e.g. {@code key.sneak}. */
    public static String keybind(String key) {
        return "$(k:" + key.replaceFirst("^key\\.", "") + ")";
    }

    /** A link to an entry, by its id within the book: {@code "<category>/<entry>"} or {@code "...#<anchor>"}. */
    public static String link(String entry, String text) {
        return "$(l:" + entry + ")" + text + "$(/l)";
    }

    /** A link to a web page. */
    public static String url(String url, String text) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            throw new IllegalArgumentException("Not a web address: " + url);
        }
        return "$(l:" + url + ")" + text + "$(/l)";
    }
}
