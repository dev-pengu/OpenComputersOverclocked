package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.manual.content.*;
import io.pengudev.opencomputers.common.registry.OCItems;

import static io.pengudev.opencomputers.api.manual.ManualText.link;
import static io.pengudev.opencomputers.api.manual.ManualText.paragraphs;
import static io.pengudev.opencomputers.api.manual.ManualText.thing;

/**
 * The in-game manual's contents, registered as {@code OCManuals.MANUAL} and loaded into Patchouli when the game
 * loads. Each category is written by its own class in {@code content}; add entries there. Entry ids are
 * {@code "<category>/<entry>"},
 * which is what {@link io.pengudev.opencomputers.api.manual.ManualText#link} takes. Addons add to it through
 * {@code ManualAPI#addContent}, after this. The book is checked when it's first built; problems stop the game
 * loading, listing them all.
 */
public final class ManualContent {

    private ManualContent() {}

    public static void define(ManualBook.Builder book) {
        book.name("OpenComputers Manual")
                .item(OCItems.MANUAL)
                .texture(Constants.resource("patchouli", "textures/gui/book_green.png"))
                .showProgress(false)
                .setting("text_overflow_mode", "resize")
                .landingText(paragraphs(
                        "OpenComputers adds persistent, modular and highly configurable " +
                                thing("computers") + ", " + thing("servers") + ", " + thing("robots") +
                                " and " + thing("drones") + ", all programmable in Lua.",
                        "New here? Start with " + link("getting_started/manual", "how to use this manual") +
                                "."));
        GettingStartedPages.define(book);
        ComputersPages.define(book);
        ComponentsPages.define(book);
        InputOutputPages.define(book);
        ExtensionsPages.define(book);
        NetworkingPages.define(book);
        PowerPages.define(book);
        AssemblyPages.define(book);
        ToolsPages.define(book);
        CraftingPages.define(book);
        PrintingPages.define(book);
        OtherPages.define(book);
    }
}
