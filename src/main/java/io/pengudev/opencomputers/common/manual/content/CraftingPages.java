package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.common.registry.OCItems;

import static io.pengudev.opencomputers.api.manual.ManualEntryBuilder.tier;

/** The manual's crafting materials. */
public final class CraftingPages {

    private CraftingPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("crafting", "Crafting Materials", category -> category
                .description("The parts everything else is made of.")
                .icon(OCItems.MICROCHIP_0)
                .entry("alu", "Arithmetic Logic Unit", entry -> entry
                        .spotlight(OCItems.ALU,
                                "Used for crafting components that perform calculations, such as $(l:parts/cpu)CPUs$(/l) and " +
                                        "$(l:cards/graphics_card)graphics cards$(/l).")
                        .crafting(OCItems.ALU))
                .entry("arrow_keys", "Arrow Keys", entry -> entry
                        .spotlight(OCItems.ARROW_KEYS,
                                "At the risk of repeating myself: it's a button sink. Because the button economy has seen " +
                                        "some serious inflation in recent years. It is used as a component for building " +
                                        "$(l:io/keyboard)keyboards$(/l).")
                        .crafting(OCItems.ARROW_KEYS))
                .entry("button_group", "Button Group", entry -> entry
                        .spotlight(OCItems.BUTTON_GROUP,
                                "Because you $(o)always$() have too many buttons lying around somewhere. Don't lie. We all " +
                                        "shift-click that button recipe time and again. Button groups are used to build " +
                                        "$(l:io/keyboard)keyboards$(/l).")
                        .crafting(OCItems.BUTTON_GROUP))
                .entry("card_base", "Card Base", entry -> entry
                        .spotlight(OCItems.CARD_BASE,
                                "Common crafting material for card components in OpenComputers (such as " +
                                        "$(l:cards/graphics_card)graphics cards$(/l), $(l:cards/network_card)network cards$(/l), " +
                                        "etc).")
                        .crafting(OCItems.CARD_BASE))
                // Only hard mode has circuit boards.
                .entry("circuit_board", "Circuit Board", entry -> entry
                        .flag(RecipeSet.HARD.manualFlag())
                        .spotlight(OCItems.CIRCUIT_BOARD,
                                "Intermediate crafting item made from $(l:crafting/raw_circuit_board)raw circuit boards$(/l) " +
                                        "and used to make $(l:crafting/printed_circuit_board)printed circuit boards$(/l).")
                        .smelting(ManualPage.recipe(OCItems.CIRCUIT_BOARD), null))
                .entry("control_unit", "Control Unit", entry -> entry
                        .spotlight(OCItems.CONTROL_UNIT,
                                "Higher tier crafting item used in more advanced circuitry, such as $(l:parts/cpu)CPUs$(/l).")
                        .crafting(OCItems.CONTROL_UNIT))
                .entry("cutting_wire", "Cutting Wire", entry -> entry
                        .spotlight(OCItems.CUTTING_WIRE,
                                "Not a garrote. Honest. It is used to cut diamonds into " +
                                        "$(l:crafting/diamond_chip)diamond chips$(/l), and breaks after one use, which " +
                                        "probably makes it the most inefficient tool ever.")
                        .crafting(OCItems.CUTTING_WIRE))
                .entry("diamond_chip", "Diamond Chip", entry -> entry
                        .spotlight(OCItems.DIAMOND_CHIP,
                                "A small piece of a once radiant diamond, cut with a $(l:crafting/cutting_wire)cutting " +
                                        "wire$(/l). It will never be the same again. Used in the highest tier components, such " +
                                        "as tier 3 $(l:crafting/microchip)microchips$(/l) and $(l:parts/cpu)CPUs$(/l).")
                        .crafting(OCItems.DIAMOND_CHIP))
                .entry("disk", "Disk Platter", entry -> entry
                        .spotlight(OCItems.DISK, "Basic crafting component used in crafting storage media such as " +
                                "$(l:parts/floppy_disk)floppies$(/l) and $(l:parts/hard_disk_drive)hard drives$(/l).")
                        .crafting(OCItems.DISK))
                .entry("interweb", "Interweb", entry -> entry
                        .spotlight(OCItems.INTERWEB,
                                "The interweb is a basic component for all things related to long distance communication. It " +
                                        "uses the strange mechanics of all things End to allow something along the lines of quantum " +
                                        "communication. Used most notably in $(l:cards/internet_card)internet cards$(/l) and " +
                                        "$(l:cards/linked_card)linked cards$(/l).")
                        .crafting(OCItems.INTERWEB))
                .entry("microchip", "Microchip", entry -> entry
                        .icon(OCItems.MICROCHIP_0)
                        .text("Microchips are the bread and butter of electronic component crafting. They come in " +
                                "different tiers, for crafting different tiers of components.")
                        .tiers(
                                tier("Tier 1", OCItems.MICROCHIP_0, "For crafting tier 1 components."),
                                tier("Tier 2", OCItems.MICROCHIP_1, "For crafting tier 2 components."),
                                tier("Tier 3", OCItems.MICROCHIP_2, "For crafting tier 3 components.")))
                .entry("num_pad", "Numeric Keypad", entry -> entry
                        .spotlight(OCItems.NUM_PAD,
                                "The Numeric keypad is part of every $(l:io/keyboard)keyboard$(/l). It allows you to enter " +
                                        "numbers.")
                        .crafting(OCItems.NUM_PAD))
                .entry("printed_circuit_board", "Printed Circuit Board", entry -> entry
                        .spotlight(OCItems.PRINTED_CIRCUIT_BOARD,
                                "The printed circuit board is, next to the $(l:crafting/transistor)transistor$(/l), one of " +
                                        "the most basic crafting materials in OpenComputers. It is used as a basis for many " +
                                        "components, such as $(l:crafting/card_base)cards$(/l) and a large number of blocks.")
                        // Smelted from raw circuit boards, except in hard mode (and GregTech's, which builds on
                        // it), where circuit boards are etched.
                        .page(new ManualPage.Smelting(ManualPage.recipe(OCItems.PRINTED_CIRCUIT_BOARD), null, null,
                                null, null, "!" + RecipeSet.HARD.manualFlag()))
                        .page(new ManualPage.Crafting(ManualPage.recipe(OCItems.PRINTED_CIRCUIT_BOARD), null,
                                "Raw circuit boards are smelted into $(l:crafting/circuit_board)circuit boards$(/l) " +
                                        "first, which are then etched with $(l:other/grog)grog$(/l).",
                                null, null,
                                "&" + RecipeSet.HARD.manualFlag() + ",!" + RecipeSet.GREGTECH.manualFlag()))
                        .page(new ManualPage.Crafting(ManualPage.recipe(OCItems.PRINTED_CIRCUIT_BOARD), null,
                                "Raw circuit boards are smelted into $(l:crafting/circuit_board)circuit boards$(/l) " +
                                        "first, which are then etched with sulfuric acid.",
                                null, null,
                                RecipeSet.GREGTECH.manualFlag())))
                .entry("raw_circuit_board", "Raw Circuit Board", entry -> entry
                        .spotlight(OCItems.RAW_CIRCUIT_BOARD,
                                "Intermediary crafting material, smelted on the way to " +
                                        "$(l:crafting/printed_circuit_board)printed circuit boards$(/l).")
                        .crafting(OCItems.RAW_CIRCUIT_BOARD))
                .entry("transistor", "Transistor", entry -> entry
                        .spotlight(OCItems.TRANSISTOR,
                                "The transistor is one of the most basic crafting ingredients in OpenComputers. It is mainly " +
                                        "used to craft $(l:crafting/microchip)microchips$(/l) and other electronic goodies.")
                        .crafting(OCItems.TRANSISTOR)));
    }
}
