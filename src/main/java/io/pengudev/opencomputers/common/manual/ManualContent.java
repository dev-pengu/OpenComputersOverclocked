package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.common.manual.content.*;

import static io.pengudev.opencomputers.api.manual.ManualText.link;
import static io.pengudev.opencomputers.api.manual.ManualText.paragraphs;
import static io.pengudev.opencomputers.api.manual.ManualText.thing;

/**
 * The in-game manual's contents, registered as {@code OCManuals.MANUAL} and shown by the Data Pad. Each category is
 * written by its own class in {@code content}; add entries there. Entry ids are {@code "<category>/<entry>"}, which is
 * what {@link io.pengudev.opencomputers.api.manual.ManualText#link} takes. Addons add to it through
 * {@code ManualAPI#addContent}, after this. The manual is checked when it's first built; problems stop the game
 * loading, listing them all.
 */
public final class ManualContent {

    private ManualContent() {}

    public static void define(ManualBook.Builder book) {
        book.name("OpenComputers Manual")
                .landingText(paragraphs(
                        "OpenComputers adds persistent, modular and highly configurable " +
                                thing("computers") + ", " + thing("servers") + ", " + thing("robots") +
                                " and " + thing("drones") + ", all programmable in Lua.",
                        "New here? Start with " + link("getting_started/data_pad", "how to use the Data Pad") +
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
