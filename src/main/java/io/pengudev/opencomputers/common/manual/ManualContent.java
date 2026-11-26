package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import static io.pengudev.opencomputers.api.manual.ManualText.item;
import static io.pengudev.opencomputers.api.manual.ManualText.link;
import static io.pengudev.opencomputers.api.manual.ManualText.paragraphs;
import static io.pengudev.opencomputers.api.manual.ManualText.thing;

/**
 * The in-game manual's contents, registered as {@code OCManuals.MANUAL} and loaded into Patchouli when the game
 * loads. Each category is written by its own method; add entries there. Entry ids are {@code "<category>/<entry>"},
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
                .landingText(paragraphs(
                        "OpenComputers adds persistent, modular and highly configurable " +
                                thing("computers") + ", " + thing("servers") + ", " + thing("robots") +
                                " and " + thing("drones") + ", all programmable in Lua.",
                        "New here? Start with " + link("getting_started/manual", "how to use this manual") +
                                "."));
        gettingStarted(book);
        blocks(book);
        items(book);
    }

    private static void gettingStarted(ManualBook.Builder book) {
        book.category("getting_started", "Getting Started", category -> category
                .description("Where to begin, and how to find your way around.")
                .icon(OCItems.MANUAL)
                .entry("manual", "This Manual", entry -> entry
                        .priority()
                        .spotlight(OCItems.MANUAL, paragraphs(
                                "The thing you're reading right now! It holds a wealth of information about " +
                                        "OpenComputers. If you need to know about an item or block of the mod, " +
                                        "look no further.",
                                "Sneak and use the manual on a block to jump straight to its entry."))
                        .text("Finding Your Way", paragraphs(
                                "Entries are grouped into categories, listed on the first page. While the " +
                                        "manual is in your inventory, items it explains show it in their tooltip: " +
                                        "hold the key shown there to open their entry.",
                                "The manual remembers where you left off. The search tab finds entries by name.",
                                "Spot a mistake? Let us know on the issue tracker."))));
    }

    private static void blocks(ManualBook.Builder book) {
        book.category("blocks", "Blocks", category -> category
                .description("Every block of the mod, what it does and how to use it.")
                .icon(OCBlocks.CASE_0)
                .entry("capacitor", "Capacitor", entry -> entry
                        .spotlight(OCBlocks.CAPACITOR, paragraphs(
                                "Stores energy for the network it's part of, as a buffer for when a lot is " +
                                        "needed at once, such as when assembling or charging devices.",
                                "Moving energy within a network is instant, unlike converting it from other " +
                                        "mods' energy."))
                        .text(paragraphs(
                                "Capacitors store more the more of them are close by: two next to each other " +
                                        "hold more than two apart. The bonus reaches two blocks away, and shrinks " +
                                        "with distance.",
                                "Capacitors share their energy with the " + item("computers") +
                                        " and machines of their network."))));
    }

    private static void items(ManualBook.Builder book) {
        book.category("items", "Items", category -> category
                .description("Every item of the mod, from components to tools.")
                .icon(OCItems.CPU0)
                .entry("pocket_generator", "Pocket Generator", entry -> entry
                        .spotlight(OCItems.POCKET_GENERATOR, paragraphs(
                                "Burns furnace fuel for RF while it's in your inventory, as long as it isn't " +
                                        "full.",
                                "It keeps your " + item("nanomachines") + " topped up, and charges your other " +
                                        "RF items, which sneak and use switches off."))
                        .text(paragraphs(
                                "Use it to open its fuel slot, or right-click it with fuel in your inventory.",
                                "Wireless chargers from other mods that charge your items fill it, too, and " +
                                        "through it, your nanomachines."))));
    }
}
