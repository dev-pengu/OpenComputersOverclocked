package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

/** The manual's 3D printing: the printer, prints, ink cartridges and the texture picker. */
public final class PrintingPages {

    private PrintingPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("printing", "3D Printing", category -> category
                .description("Printing blocks of any shape, with any texture.")
                .icon(OCBlocks.PRINTER)
                .entry("printer", "3D Printer", entry -> entry
                        .spotlight(OCBlocks.PRINTER,
                                "3D printers allow you to print any block of any shape, with any type of texture. Place " +
                                        "one next to a $(l:getting_started/computers)computer$(/l) to get the " +
                                        "$(#0a6e6e)printer3d$() component, and set up and print " +
                                        "$(l:printing/print)models$(/l) with it.")
                        .crafting(OCBlocks.PRINTER)
                        .text("The easiest way to set them up is the $(#0a6e6e)print3d$() program from OPPM: with an " +
                                "$(l:cards/internet_card)internet card$(/l) in your computer, run $(#0a6e6e)oppm install " +
                                "print3d-examples$() and then $(#0a6e6e)print3d /usr/share/models/example.3dm$(). The " +
                                "example files in $(#0a6e6e)/usr/share/models/$() show what models can do.")
                        .text("Printing takes $(l:other/chamelium)chamelium$(/l), more the larger the model, and ink, " +
                                "more the more surface it has: put chamelium in the top slot and " +
                                "$(l:printing/ink_cartridge)ink cartridges$(/l) (or, wastefully, dyes) in the bottom one. " +
                                "Old prints go in the top slot too, giving back some of their chamelium.")
                        .text("Once a computer committed a model, the printer keeps printing it as many times as asked " +
                                "without the computer. Prints come out in the slot on the right; hoppers can feed the " +
                                "printer and take prints and empty cartridges out.$(br2)A preview of the model it's set " +
                                "up with turns in its middle.")
                        .text("Shapes are boxes in a 16 by 16 by 16 grid, each with a block texture: look up texture " +
                                "names with the $(l:printing/texture_picker)texture picker$(/l). A name like " +
                                "$(#0a6e6e)stone$() means $(#0a6e6e)minecraft:block/stone$(); other mods' textures need " +
                                "their namespace, like $(#0a6e6e)open_computers_rebooted:chamelium_block$(). Shapes can be " +
                                "tinted, and an empty texture makes a shape invisible but solid."))
                .entry("print", "3D Print", entry -> entry
                        .spotlight(OCItems.PRINT,
                                "3D prints are made by $(l:printing/printer)3D printers$(/l). They are mostly for " +
                                        "decoration, but can react to and emit redstone signals too, for a bit of " +
                                        "functionality.")
                        .text("A print can have a second, active state: using it switches between the two, or, unless it " +
                                "emits redstone itself, a redstone signal does. In button mode it switches back by " +
                                "itself after a second. Prints can emit light, and be made so things pass through them in " +
                                "either state.$(br2)Hold Shift over a print item to see its active state.")
                        .text("Crafting a print with a block of iron, gold, emerald, diamond or netherite makes it work " +
                                "as a beacon base. Crafting it with glowstone dust makes it glow a bit brighter, with a " +
                                "glowstone block a lot brighter, up to the brightest light there is.")
                        .text("Put old prints into a printer's material slot to get some of their " +
                                "$(l:other/chamelium)chamelium$(/l) back. The ink isn't recycled."))
                .entry("ink_cartridge", "Ink Cartridge", entry -> entry
                        .spotlight(OCItems.INK_CARTRIDGE,
                                "Ink cartridges refill the color buffer of $(l:printing/printer)3D printers$(/l). While " +
                                        "dyes work too, they're messy and very inefficient. Invest in a real OC Ink " +
                                        "Cartridge (TM), today! (Disclaimer: they may or may not cost more than the " +
                                        "printer itself.)")
                        .mapping(OCItems.INK_CARTRIDGE_EMPTY, 0)
                        .crafting(OCItems.INK_CARTRIDGE, OCItems.INK_CARTRIDGE_EMPTY)
                        .text("The printer gives back empty cartridges, which can be refilled with dyes."))
                .entry("texture_picker", "Texture Picker", entry -> entry
                        .spotlight(OCItems.TEXTURE_PICKER,
                                "The texture picker is very useful when making models for your " +
                                        "$(l:printing/printer)3D printer$(/l). Use it on a block's side to get the name of " +
                                        "the texture there, ready to use in a model; click the name in chat to copy it.")
                        .crafting(OCItems.TEXTURE_PICKER)
                        .text("Blocks drawn by special renderers, such as chests, may not have one. You aren't limited to " +
                                "the textures you can pick, either: any block texture works, if you know its name.")));
    }
}
