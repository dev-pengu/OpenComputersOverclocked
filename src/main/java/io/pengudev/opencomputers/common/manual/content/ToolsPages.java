package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.common.registry.OCItems;

/** The manual's tools. */
public final class ToolsPages {

    private ToolsPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("tools", "Tools", category -> category
                .description("Things to help you build and debug.")
                .icon(OCItems.ANALYZER)
                .entry("analyzer", "Analyzer", entry -> entry
                        .spotlight(OCItems.ANALYZER,
                                "The analyzer is a handy tool for reading information about OpenComputers-related blocks in " +
                                        "the world. Simply use it on a block to get some information printed to the chat box.")
                        .crafting(OCItems.ANALYZER)
                        .text("This ranges from basic things like the address of components, to power levels in the " +
                                "subnetwork the block is in, and information on the error lead to a " +
                                "$(l:getting_started/computers)computer$(/l) to crash, for example.$(br2)Another useful " +
                                "functionality is that clicking an address in the chat box copies it to the clipboard.")
                        .text("This information can then be pasted into a $(l:getting_started/computers)computer$(/l) " +
                                "terminal if needed.$(br2)The analyzer can also copy text between " +
                                "$(l:io/screen)screens$(/l): sneak and use it on a screen to copy the line you're pointing " +
                                "at, then use it on a screen to type that line there. Sneak and use it in the air to forget " +
                                "the copied line."))
                .entry("terminal", "Remote Terminal", entry -> entry
                        .spotlight(OCItems.TERMINAL,
                                "The remote terminal can be used to remotely control computers via " +
                                        "$(l:rack_mountables/terminal_server)terminal servers$(/l).")
                        .crafting(OCItems.TERMINAL)
                        .text("To use it, activate a $(l:rack_mountables/terminal_server)terminal server$(/l) that is " +
                                "installed in a $(l:computers/rack)rack$(/l) (click on the $(l:computers/rack)rack$(/l) " +
                                "block in the world, targeting the $(l:rack_mountables/terminal_server)terminal server$(/l) " +
                                "to bind the terminal to).$(br2)A $(l:rack_mountables/terminal_server)terminal server$(/l) " +
                                "provides a virtual $(l:io/screen)screen$(/l) and $(l:io/keyboard)keyboard$(/l) which can be " +
                                "controlled via the terminal.")
                        .text("This can lead to unexpected behavior if another real screen and/or keyboard is connected to " +
                                "the same subnetwork as the $(l:rack_mountables/terminal_server)terminal server$(/l), so " +
                                "this should usually be avoided. When using the terminal in hand after binding it, a GUI " +
                                "will open in the same manner as a $(l:io/keyboard)keyboard$(/l) attached to a " +
                                "$(l:io/screen)screen$(/l).")
                        .text("Multiple terminals can be bound to one $(l:rack_mountables/terminal_server)terminal " +
                                "server$(/l), but they will all display the same information, as they will share the virtual " +
                                "$(l:io/screen)screen$(/l) and $(l:io/keyboard)keyboard$(/l). The number of terminals that " +
                                "can be bound to a $(l:rack_mountables/terminal_server)terminal server$(/l) is limited. When " +
                                "the number of bound terminals is at the limit, binding another one will unbind the first " +
                                "bound one."))
                .entry("wrench", "Scrench", entry -> entry
                        .spotlight(OCItems.WRENCH,
                                "Like pretty much any other technology-focused mod, OpenComputers has it's own version of a " +
                                        "wrench tool. In this case, it is a hybrid of a screwdriver and a wrench, that looks like " +
                                        "it's incredibly awkward to use.")
                        .crafting(OCItems.WRENCH)
                        .text("It can be used to rotate most blocks, and is also compatible with most other mods' blocks " +
                                "that can be interacted with by using wrench-like tools.$(br2)Sneak and use it on one of " +
                                "OpenComputers' blocks to remove it at once, dropping it as breaking it would.")
                        .text("$(l:extensions/adapter)Adapters$(/l) and $(l:networking/net_splitter)net splitters$(/l) are " +
                                "the exception: sneaking toggles their sides instead.")
                        .text("It has a few more uses: it inverts how a $(l:power/charger)charger$(/l) reacts to redstone, " +
                                "rotates $(l:io/hologram)hologram projectors$(/l), shows which way up " +
                                "$(l:io/screen)screens$(/l) facing up or down are while held, and crafted together with a " +
                                "disk found in a dungeon, turns it into another one, see $(l:parts/floppy_disk)floppy " +
                                "disks$(/l).")));
    }
}
