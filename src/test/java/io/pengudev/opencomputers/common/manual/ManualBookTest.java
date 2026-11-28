package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.api.manual.ManualText;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
                        .entry("second", "Second", e -> e.icon(ICON).text("Text").relations("general/first")))
                .build());
        assertEquals(ResourceLocation.fromNamespaceAndPath("test", "general/first"), book.entryId("general/first"));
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
        assertEquals(Set.of("a/b"), ManualBook.linkedEntries(text));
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
    void smeltingAndEntityPagesBecomeJson() {
        ManualOutput output = new ManualOutput() {

            @Override
            public String translate(String key, String english) {
                return key;
            }

            @Override
            public String entryId(String entry) {
                return entry;
            }
        };
        ResourceLocation recipe = ResourceLocation.fromNamespaceAndPath("test", "thing");
        JsonObject smelting = ManualPages.toJson(new ManualPage.Smelting(recipe, null, null, "Hot", null, null),
                "key", output);
        assertEquals("patchouli:smelting", smelting.get("type").getAsString());
        assertEquals("test:thing", smelting.get("recipe").getAsString());
        assertEquals("key.text", smelting.get("text").getAsString());
        JsonObject entity = ManualPages.toJson(new ManualPage.Entity(recipe, 2f, null, null, null, "Name", null,
                null, null), "key", output);
        assertEquals("patchouli:entity", entity.get("type").getAsString());
        assertEquals(2f, entity.get("scale").getAsFloat());
        assertEquals("key.name", entity.get("name").getAsString());
    }
}
