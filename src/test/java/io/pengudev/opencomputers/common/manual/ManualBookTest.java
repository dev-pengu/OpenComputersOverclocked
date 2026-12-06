package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.api.manual.ManualText;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManualBookTest {

    /** Never resolved: building and checking a book doesn't touch items. */
    private static final ItemLike ICON = () -> {
        throw new AssertionError("Items aren't needed to build a book");
    };

    private static ManualBook.Builder book() {
        return ManualBook.builder(ResourceLocation.fromNamespaceAndPath("test", "book")).name("Book").landingText("Hi");
    }

    @Test
    void validBookBuilds() {
        ManualBook book = assertDoesNotThrow(() -> book()
                .category("general", "General", c -> c.description("All of it").icon(ICON)
                        .entry("first", "First", e -> e.icon(ICON)
                                .text("See " + ManualText.link("general/second#top", "the second") + "."))
                        .entry("second", "Second", e -> e.icon(ICON)
                                .page(new ManualPage.Text("Text", null, "top", null)).relations("general/first")))
                .build());
        assertTrue(book.entry("general/first").isPresent());
        assertEquals(1, book.categories().get(0).entries().get(1).sortnum());
    }

    @Test
    void problemsAreAllReported() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> book()
                .category("general", "General", c -> c.description("All of it").icon(ICON)
                        .entry("Bad-Id", "Bad", e2 -> e2.icon(ICON).text("Text"))
                        .entry("dupe", "Dupe", e2 -> e2.icon(ICON).text(ManualText.link("general/missing", "x")))
                        .entry("dupe", "Dupe again", e2 -> e2.icon(ICON).text("Text"))
                        .entry("empty", "Empty", e2 -> e2.icon(ICON))
                        .entry("no_icon", "No icon", e2 -> e2.text("Text")))
                .category("nothing", "Nothing", c -> c.description("Empty").icon(ICON))
                .category("child", "Child", c -> c.description("Orphan").icon(ICON).parent("missing")
                        .entry("x", "X", e2 -> e2.icon(ICON).relations("general/gone")))
                .build());
        String message = e.getMessage();
        for (String expected : new String[] { "Bad-Id should be lowercase", "general/dupe exists twice",
                "links to general/missing", "general/empty has no pages", "general/no_icon has no icon",
                "nothing is empty", "parent missing", "links to general/gone" }) {
            assertTrue(message.contains(expected), () -> "Missing \"" + expected + "\" in:\n" + message);
        }
    }

    @Test
    void textHelpers() {
        String text = ManualText.paragraphs(ManualText.link("a/b#c", "x"), ManualText.url("https://x.y", "web"),
                ManualText.item("thing"));
        assertEquals("$(l:a/b#c)x$(/l)$(br2)$(l:https://x.y)web$(/l)$(br2)$(item)thing$()", text);
        assertEquals(Set.of("a/b#c"), ManualMarkup.linkedEntries(text));
        assertThrows(IllegalArgumentException.class, () -> ManualText.url("ftp://x", "x"));
    }

    @Test
    void contentExtendsCategoriesAfterTheirOwnEntries() {
        ManualBook book = book()
                .extendCategory("general", c -> c.entry("added", "Added", e -> e.icon(ICON).text("Text")))
                .category("general", "General", c -> c.description("All of it").icon(ICON)
                        .entry("own", "Own", e -> e.icon(ICON).text("See " + ManualText.link("general/added", "x"))))
                .build();
        var entries = book.categories().get(0).entries();
        assertEquals("general/own", entries.get(0).id());
        assertEquals("general/added", entries.get(1).id());
        assertEquals(1, entries.get(1).sortnum());
    }

    @Test
    void extendingMissingCategoryIsAProblem() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> book()
                .category("general", "General", c -> c.description("All").icon(ICON)
                        .entry("own", "Own", e2 -> e2.icon(ICON).text("Text")))
                .extendCategory("missing", c -> c.entry("x", "X", e2 -> e2.icon(ICON).text("Text")))
                .build());
        assertTrue(e.getMessage().contains("Extending category missing"), e.getMessage());
    }

    @Test
    void registeredManualTakesContentUntilBuilt() {
        RegisteredManual manual = new RegisteredManual(ResourceLocation.fromNamespaceAndPath("test", "book"),
                book -> book.name("Book").landingText("Hi")
                        .category("general", "General", c -> c.description("All").icon(ICON)
                                .entry("own", "Own", e -> e.icon(ICON).text("Text"))));
        manual.addContent(content -> content.category("addon_things", "Addon", c -> c.description("Theirs")
                .icon(ICON).entry("thing", "Thing", e -> e.icon(ICON).text(ManualText.link("general/own", "x")))));
        assertEquals(2, manual.get().categories().size());
        assertThrows(IllegalStateException.class, () -> manual.addContent(content -> {}));
    }

    @Test
    void markupBecomesParagraphs() {
        var palette = new ManualMarkup.Palette(1, 2, 3, 4, 5);
        var result = ManualMarkup.parse("Intro $(l:a/b)link$(/l) and $(code)code$().$(br2)Next$(li)one$(li2)two",
                palette);
        assertTrue(result.problems().isEmpty(), result.problems()::toString);
        var paragraphs = result.paragraphs();
        assertEquals(4, paragraphs.size());
        assertEquals("Intro link and code.", paragraphs.get(0).text().getString());
        assertFalse(paragraphs.get(0).spaced());
        assertTrue(paragraphs.get(1).spaced());
        assertEquals(1, paragraphs.get(2).indent());
        assertTrue(paragraphs.get(2).bullet());
        assertEquals(2, paragraphs.get(3).indent());
        var link = paragraphs.get(0).text().getSiblings().get(1).getStyle();
        assertEquals("a/b", link.getClickEvent().getValue());
        assertEquals(5, link.getColor().getValue());
        assertEquals(4, paragraphs.get(0).text().getSiblings().get(3).getStyle().getColor().getValue());
        assertEquals("Intro link and code. Next one two", ManualMarkup.plain(
                "Intro $(l:a/b)link$(/l) and $(code)code$().$(br2)Next$(li)one$(li2)two"));
    }

    @Test
    void badMarkupIsAProblem() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> book()
                .category("general", "General", c -> c.description("All of it").icon(ICON)
                        .entry("first", "First", e2 -> e2.icon(ICON).text("$(bogus) $(l:general/second)open"))
                        .entry("second", "Second", e2 -> e2.icon(ICON).text(ManualText.link("general/first#nope",
                                "x"))))
                .build());
        for (String expected : new String[] { "Unknown markup $(bogus)", "isn't closed",
                "general/first#nope, an anchor that doesn't exist" }) {
            assertTrue(e.getMessage().contains(expected), () -> "Missing \"" + expected + "\" in:\n" +
                    e.getMessage());
        }
    }

    @Test
    void tiersAndTheirNotesAreCheckedAndNeedTwo() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> book()
                .category("general", "General", c -> c.description("All of it").icon(ICON)
                        .entry("first", "First", e2 -> e2.icon(ICON).tiers(
                                new ManualPage.Tier("T1", ICON, "Fine"),
                                new ManualPage.Tier("T2", ICON, ManualText.link("general/missing", "x"))
                                        .withNote("Made elsewhere", "test_never_defined"))))
                .build());
        assertTrue(e.getMessage().contains("links to general/missing"), e::getMessage);
        assertTrue(e.getMessage().contains("test_never_defined"), e::getMessage);
        assertThrows(IllegalArgumentException.class, () -> new ManualPage.Tiers(
                List.of(new ManualPage.Tier("T1", ICON, null)), null, null, null));
    }

    @Test
    void anchorsLeadToTheirPage() {
        ManualBook book = book()
                .category("general", "General", c -> c.description("All of it").icon(ICON)
                        .entry("first", "First", e -> e.icon(ICON).text("One")
                                .page(new ManualPage.Text("Two", null, "two", null))))
                .category("other", "Other", c -> c.description("More").icon(ICON)
                        .entry("x", "X", e -> e.icon(ICON).text(ManualText.link("general/first#two", "x"))))
                .build();
        assertEquals(1, book.entry("general/first").orElseThrow().anchorPage("two"));
        assertEquals(List.of("general", "other"), book.children(null).stream().map(ManualCategory::id).toList());
    }

    @Test
    void flagExpressions() {
        ManualFlags.define("test_on", () -> true);
        ManualFlags.define("test_off", () -> false);
        assertTrue(ManualFlags.test(null));
        assertTrue(ManualFlags.test("test_on"));
        assertFalse(ManualFlags.test("test_off"));
        assertTrue(ManualFlags.test("!test_off"));
        assertTrue(ManualFlags.test("&test_on,!test_off"));
        assertFalse(ManualFlags.test("&test_on,test_off"));
        assertTrue(ManualFlags.test("|test_off,test_on"));
        assertFalse(ManualFlags.test("unknown"));
        assertTrue(ManualFlags.problems("&test_on,!test_off").isEmpty());
        assertEquals(1, ManualFlags.problems("&test_on,unknown").size());
        assertEquals(1, ManualFlags.problems("test_on,test_off").size());
        assertThrows(IllegalArgumentException.class, () -> ManualFlags.define("test_on", () -> true));
    }
}
