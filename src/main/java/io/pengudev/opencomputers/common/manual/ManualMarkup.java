package io.pengudev.opencomputers.common.manual;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The manual's text markup (see {@link io.pengudev.opencomputers.api.manual.ManualText}), turned into paragraphs of
 * styled text. Links to entries carry a {@link ClickEvent.Action#CHANGE_PAGE} click event with the entry's id (and
 * anchor), links to web pages an {@link ClickEvent.Action#OPEN_URL} one.
 */
public final class ManualMarkup {

    private static final Pattern COMMAND = Pattern.compile("\\$\\(([^)]*)\\)");
    private static final Pattern COLOR = Pattern.compile("#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})");
    private static final Pattern LIST_ITEM = Pattern.compile("li([1-9]?)");

    private ManualMarkup() {}

    /** The colours of the kinds of text. */
    public record Palette(int text, int item, int thing, int code, int link) {

        /** For checking markup, where colours don't matter. */
        public static final Palette PLAIN = new Palette(0, 0, 0, 0, 0);
    }

    /**
     * A paragraph: text to wrap, possibly with forced line breaks ({@code \n}).
     *
     * @param indent list nesting, 0 outside lists
     * @param bullet whether it's a list item, starting with a bullet
     * @param spaced whether a blank line separates it from the previous paragraph
     */
    public record Paragraph(int indent, boolean bullet, boolean spaced, Component text) {}

    /** The text's paragraphs, and anything wrong with its markup. */
    public record Result(List<Paragraph> paragraphs, List<String> problems) {}

    public static Result parse(String markup, Palette palette) {
        return new Parser(palette).parse(markup);
    }

    /** The text without markup, e.g. for searching it. */
    public static String plain(String markup) {
        return COMMAND.matcher(markup.replace("$(br2)", " ").replace("$(br)", " ").replace("$(li", " $(li"))
                .replaceAll("").replaceAll("\\s+", " ").trim();
    }

    /** The entries a text links to, without anchors, e.g. {@code "power/capacitor#tiers"}; web links aren't. */
    public static Set<String> linkedEntries(String text) {
        Set<String> entries = new LinkedHashSet<>();
        Matcher matcher = COMMAND.matcher(text);
        while (matcher.find()) {
            String command = matcher.group(1);
            if (command.startsWith("l:") && !isUrl(command.substring(2))) {
                entries.add(command.substring(2));
            }
        }
        return entries;
    }

    public static boolean isUrl(String target) {
        return target.startsWith("http://") || target.startsWith("https://");
    }

    private static final class Parser {

        private final Palette palette;
        private final List<Paragraph> paragraphs = new ArrayList<>();
        private final List<String> problems = new ArrayList<>();
        private MutableComponent current = Component.empty();
        private boolean empty = true;
        private int indent;
        private boolean bullet;
        private boolean spaced;
        private boolean bold, italic, underlined, struck;
        private @Nullable Integer color;
        private @Nullable String link;

        Parser(Palette palette) {
            this.palette = palette;
        }

        Result parse(String markup) {
            Matcher matcher = COMMAND.matcher(markup);
            int start = 0;
            while (matcher.find()) {
                append(markup.substring(start, matcher.start()));
                command(matcher.group(1));
                start = matcher.end();
            }
            append(markup.substring(start));
            if (markup.indexOf("$(", start) >= 0) {
                problems.add("Unclosed command in: " + markup);
            }
            if (link != null) {
                problems.add("Link to " + link + " isn't closed with $(/l)");
            }
            flush();
            return new Result(List.copyOf(paragraphs), List.copyOf(problems));
        }

        private void command(String command) {
            switch (command) {
                case "" -> {
                    bold = italic = underlined = struck = false;
                    color = null;
                }
                case "br" -> append("\n");
                case "br2" -> {
                    flush();
                    indent = 0;
                    bullet = false;
                    spaced = true;
                }
                case "l" -> bold = true;
                case "o" -> italic = true;
                case "n" -> underlined = true;
                case "m" -> struck = true;
                case "item" -> color = palette.item();
                case "thing" -> color = palette.thing();
                case "code" -> color = palette.code();
                case "/l" -> {
                    if (link == null) {
                        problems.add("$(/l) without a link");
                    }
                    link = null;
                }
                default -> other(command);
            }
        }

        private void other(String command) {
            Matcher listItem = LIST_ITEM.matcher(command);
            Matcher hex = COLOR.matcher(command);
            if (listItem.matches()) {
                flush();
                indent = listItem.group(1).isEmpty() ? 1 : Integer.parseInt(listItem.group(1));
                bullet = true;
                spaced = false;
            } else if (hex.matches()) {
                String digits = hex.group(1);
                if (digits.length() == 3) {
                    digits = "" + digits.charAt(0) + digits.charAt(0) + digits.charAt(1) + digits.charAt(1) +
                            digits.charAt(2) + digits.charAt(2);
                }
                color = Integer.parseInt(digits, 16);
            } else if (command.startsWith("l:") && command.length() > 2) {
                if (link != null) {
                    problems.add("Link to " + command.substring(2) + " inside the link to " + link);
                }
                link = command.substring(2);
            } else if (command.startsWith("k:") && command.length() > 2) {
                current.append(Component.keybind("key." + command.substring(2))
                        .withStyle(style().withColor(palette.code())));
                empty = false;
            } else {
                problems.add("Unknown markup $(" + command + ")");
            }
        }

        private void append(String text) {
            if (text.isEmpty()) {
                return;
            }
            current.append(Component.literal(text).withStyle(style()));
            empty = false;
        }

        private Style style() {
            Style style = Style.EMPTY
                    .withColor(TextColor.fromRgb(link != null ? palette.link() : color != null ? color :
                            palette.text()))
                    .withBold(bold)
                    .withItalic(italic)
                    .withUnderlined(underlined || link != null)
                    .withStrikethrough(struck);
            if (link != null) {
                style = style.withClickEvent(new ClickEvent(isUrl(link) ? ClickEvent.Action.OPEN_URL :
                        ClickEvent.Action.CHANGE_PAGE, link));
            }
            return style;
        }

        private void flush() {
            if (!empty) {
                paragraphs.add(new Paragraph(indent, bullet, spaced && !paragraphs.isEmpty(), current));
            }
            current = Component.empty();
            empty = true;
            spaced = false;
        }
    }
}
