package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import static io.pengudev.opencomputers.api.manual.ManualText.paragraphs;

public final class GettingStartedPages {

    private GettingStartedPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("getting_started", "Getting Started", category -> category
                .description("Where to begin, and how to find your way around.")
                .icon(OCItems.DATA_PAD)
                .sortnum(0)
                .entry("data_pad", "The Data Pad", entry -> entry
                        .priority()
                        .spotlight(OCItems.DATA_PAD, paragraphs(
                                "The thing you're reading right now! It holds a wealth of information about " +
                                        "OpenComputers. If you need to know about an item or block of the mod, " +
                                        "look no further.",
                                "Sneak and use the Data Pad on a block to jump straight to its page."))
                        .crafting(OCItems.DATA_PAD)
                        .text("Finding Your Way", paragraphs(
                                "Pages are grouped into categories, listed on the left: click one to see its pages, " +
                                        "and the arrow at its top to go back. Type in the search box to find pages by " +
                                        "name, by the items they're about, or by their text.",
                                "Links and items on a page lead to their own pages; the arrow at the top left, " +
                                        "Backspace or your mouse's back button return to where you were.",
                                "While the Data Pad is in your inventory, items it explains say so in their " +
                                        "tooltip: hold the key shown there to open their page.",
                                "The Data Pad remembers where you left off.")))
                .entry("quickstart", "Getting Started", entry -> entry
                        .icon(OCBlocks.CASE_1)
                        .text("Also know as \"how to build your first computer\". To get your first " +
                                "$(l:getting_started/computers)computer$(/l) to run, you will need to first set it up " +
                                "correctly. There are many different types of computers in OpenComputers, but let's start " +
                                "with the basic one: the standard computer.")
                        .text("$(l)Disclaimer$(): this will be step-by-step, and also provide some information on how to " +
                                "look for issues yourself later on, so this is quite long. If you have never built a " +
                                "computer in real life, and/or are completely new to the mod, it is highly recommended you " +
                                "read through it all.$(br2)First off, you will need a $(l:computers/case)computer case$(/l).")
                        .text("This is the block which will contain all of the components, defining the behavior of the " +
                                "computer you are building.$(br2)For example, you will need to choose what tier of " +
                                "$(l:cards/graphics_card)graphics card$(/l) you wish to use, if you need a " +
                                "$(l:cards/network_card)network card$(/l), a $(l:cards/redstone_card)redstone card$(/l) or, " +
                                "if you're just playing around in creative mode, maybe even a $(l:cards/debug_card)debug " +
                                "card$(/l).")
                        .text("When you open the $(l:computers/case)computer case$(/l)'s GUI, you will see a few slots to " +
                                "the right. The number of slots, and what tier of component can be placed into them " +
                                "(indicated by the small roman numeral in the slot) depends on the tier of the case itself.")
                        .image(Constants.resource("textures/gui/manual/configuration_case1.png"),
                                "GUI of a tier two computer case.")
                        .text("In their empty state, $(l:computers/case)computer cases$(/l) are pretty useless. You can " +
                                "try to power up your $(l:getting_started/computers)computer$(/l) now, but it'll immediately " +
                                "print an error message to your chat log, and make its dissatisfaction heard by beeping at " +
                                "you. Good thing the error message is telling you what you can do to fix this situation: it " +
                                "requires energy.")
                        .text("Computers run on RF (Forge Energy), which most tech mods' generators make: connect your " +
                                "$(l:getting_started/computers)computer$(/l) to a source of it, either directly or via a " +
                                "$(l:power/power_acceptor)power acceptor$(/l).$(br2)When you try to start it now, it will " +
                                "tell you that you need a $(l:parts/cpu)CPU$(/l). These come in different tiers - a trend " +
                                "you will notice is present throughout OpenComputers.")
                        .text("For $(l:parts/cpu)CPUs$(/l), higher tiers mean more components at a time, as well as faster " +
                                "execution. So pick a tier, and put it in your $(l:computers/case)computer " +
                                "case$(/l).$(br2)Next up you will be asked to insert some $(l:parts/memory)memory " +
                                "(RAM)$(/l). Notice that the beep code is different now: long-short.")
                        .text("Higher tiers of $(l:parts/memory)memory (RAM)$(/l) mean more memory available to the " +
                                "programs running on your $(l:getting_started/computers)computer$(/l). To run " +
                                "$(l:getting_started/openos)OpenOS$(/l), which is the goal of this introduction, you will " +
                                "want to use at least two tier 1 $(l:parts/memory)memory (RAM)$(/l) sticks.$(br2)We're " +
                                "making good progress here. By now your $(l:computers/case)computer case$(/l) will look " +
                                "somewhat like this:")
                        .image(Constants.resource("textures/gui/manual/configuration_case2.png"),
                                "Partially configured computer.")
                        .text("And behold, turning it on now does not print any more error messages! But alas, it still " +
                                "doesn't do much. At least it beeps twice now. That means the actual execution of the " +
                                "$(l:getting_started/computers)computer$(/l) failed. In other words: it technically runs! " +
                                "This is where a very useful tool comes into play: the $(l:tools/analyzer)analyzer$(/l).")
                        .text("This tool allows inspecting many of OpenComputers' blocks, as well as some blocks from " +
                                "other mods. To use it on the $(l:getting_started/computers)computer$(/l), use the " +
                                "$(l:tools/analyzer)analyzer$(/l) on the case.$(br2)You should now see the error that caused " +
                                "the $(l:getting_started/computers)computer$(/l) to crash:$(br2)$(code)no bios found; " +
                                "install configured EEPROM$()")
                        .text("The emphasis here is on $(o)configured$(). Crafting an $(l:parts/eeprom)EEPROM$(/l) is " +
                                "pretty simple. To configure it, you will usually use a " +
                                "$(l:getting_started/computers)computer$(/l) - but that's a little difficult right now, so " +
                                "we're going to use a recipe to craft a configured \"Lua BIOS\" " +
                                "$(l:parts/eeprom)EEPROM$(/l). The standard recipe is an $(l:parts/eeprom)EEPROM$(/l) plus a " +
                                "$(l:getting_started/data_pad)Data Pad$(/l). Put the configured $(l:parts/eeprom)EEPROM$(/l) " +
                                "into your $(l:getting_started/computers)computer$(/l), aaaand.")
                        .text("Nope. Still nothing. But we know what to do: player uses $(l:tools/analyzer)analyzer$(/l), " +
                                "it's super effective! Now we have a different error message:$(br2)$(code)no bootable " +
                                "medium found; file not found$()$(br2)Well then. That means the BIOS is working. It's just " +
                                "not finding a file system to boot from, such as a $(l:parts/floppy_disk)floppy$(/l) or " +
                                "$(l:parts/hard_disk_drive)hard drive$(/l).")
                        .text("The Lua BIOS in particular expects such a file system to furthermore contain a file named " +
                                "$(code)init.lua$() at root level. As with the $(l:parts/eeprom)EEPROM$(/l), you usually " +
                                "write to file systems using a $(l:getting_started/computers)computer$(/l). You probably " +
                                "guessed it: we now need to craft our operating system disk. Take a blank " +
                                "$(l:parts/floppy_disk)floppy disk$(/l) and a $(l:getting_started/data_pad)Data Pad$(/l), craft " +
                                "them together, and you'll get an $(l:getting_started/openos)OpenOS$(/l) disk.")
                        .text("Now, if you used a tier 2 $(l:computers/case)computer case$(/l) as in the screenshots " +
                                "above, you'll have nowhere to place that floppy. If you have a tier 3 or creative " +
                                "$(l:computers/case)computer case$(/l), you can place the floppy right into the " +
                                "$(l:computers/case)case$(/l). Otherwise you'll need to place a $(l:io/disk_drive)disk " +
                                "drive$(/l) next to your case (or connect it via $(l:networking/cable)cables$(/l)). Once " +
                                "your disk is in place, you know what to do.")
                        .text("Press the power button.$(br2)It lives! Or should, anyway. If it doesn't something went " +
                                "wrong, and you'll want to investigate using the $(l:tools/analyzer)analyzer$(/l). But " +
                                "assuming it's running now, you're pretty much done. The hardest part is over. All that's " +
                                "left is to make it take input and show some output.")
                        .text("To allow the $(l:getting_started/computers)computer$(/l) to show some output, you'll want " +
                                "to grab a $(l:io/screen)screen$(/l) and a $(l:cards/graphics_card)graphics " +
                                "card$(/l).$(br2)Place the $(l:io/screen)screen$(/l) adjacent to your " +
                                "$(l:computers/case)computer case$(/l), or, again, connect it using some " +
                                "$(l:networking/cable)cable$(/l). Then place a $(l:cards/graphics_card)graphics card$(/l) of " +
                                "your choice into the $(l:computers/case)computer case$(/l). You should now see a blinking " +
                                "cursor on the $(l:io/screen)screen$(/l).")
                        .text("Finally, place a $(l:io/keyboard)keyboard$(/l) either on the $(l:io/screen)screen$(/l) " +
                                "itself, or in a way so that it faces the $(l:io/screen)screen$(/l), to enable " +
                                "$(l:io/keyboard)keyboard$(/l) input.$(br2)And with that, you're done. The " +
                                "$(l:getting_started/computers)computer$(/l) is up and running and ready for action. Try " +
                                "using it now!")
                        .text("Type $(code)lua$() in the shell and press enter, and you'll be greeted with a bit of " +
                                "information on how to use the Lua interpreter. Here you can test basic Lua commands. For " +
                                "more information on this topic see $(l:getting_started/lua)the Lua page$(/l).")
                        .text("Have fun building more complex $(l:getting_started/computers)computers$(/l), messing with " +
                                "$(l:computers/server)servers$(/l) and assembling $(l:computers/robot)robots$(/l), " +
                                "$(l:computers/drone)drones$(/l), $(l:computers/microcontroller)microcontrollers$(/l) and " +
                                "$(l:computers/tablet)tablets$(/l) in the $(l:assembly/assembler)assembler$(/l).$(br2)Happy " +
                                "coding!"))
                .entry("computers", "Computers", entry -> entry
                        .icon(OCBlocks.CASE_0)
                        .text("Computers are built using a variety of different blocks and components. The bare minimum " +
                                "needed to build a computer is a $(l:computers/case)case$(/l), $(l:io/screen)screen$(/l), " +
                                "and $(l:io/keyboard)keyboard$(/l).")
                        .text("The $(l:computers/case)case$(/l) and $(l:io/screen)screen$(/l) are available in different " +
                                "tiers providing different functionality and allowing for more complex computer systems. In " +
                                "order for the $(l:io/screen)screen$(/l) to be accessible, the $(l:io/keyboard)keyboard$(/l) " +
                                "must be placed adjacent to the $(l:io/screen)screen$(/l) (either on the sides or directly " +
                                "in front of the $(l:io/screen)screen$(/l)).")
                        .text("Once the basic structure is built, components can be placed inside the " +
                                "$(l:computers/case)case$(/l). These components include $(l:parts/cpu)CPUs$(/l), " +
                                "$(l:parts/memory)memory (RAM)$(/l), $(l:parts/hard_disk_drive)hard drives (HDD)$(/l), " +
                                "$(l:cards/graphics_card)graphics cards$(/l) (to be able to use the " +
                                "$(l:io/screen)screen$(/l)), $(l:cards/network_card)network cards$(/l) (for communication " +
                                "between computer networks), etc.")
                        .text("There are many components available allowing for highly flexible systems designed for " +
                                "specific purposes.$(br2)Lower tier computers also require a $(l:io/disk_drive)disk " +
                                "drive$(/l), which takes a $(l:parts/floppy_disk)floppy$(/l) disk. An " +
                                "$(l:getting_started/openos)OpenOS$(/l) $(l:parts/floppy_disk)floppy$(/l) disk is needed for " +
                                "booting up the computer for the first time, and is used to install the operating system to " +
                                "the $(l:parts/hard_disk_drive)HDD$(/l).")
                        .text("Once installed to the $(l:parts/hard_disk_drive)HDD$(/l), the " +
                                "$(l:parts/floppy_disk)floppy$(/l) disk is no longer necessary. Additional software is also " +
                                "available as $(l:parts/floppy_disk)floppy$(/l) disks (such as Open Programs Package " +
                                "Manager, or OPPM) and are found in dungeon chests and other loot.$(br2)The final step " +
                                "necessary is to provide the computer with a power source.")
                        .text("Computers run on RF (Forge Energy), which most tech mods' generators and cables provide, " +
                                "and many blocks accept it directly. You can see which blocks can be connected to external " +
                                "power by checking if their tooltip contains an entry about the block's power conversion " +
                                "speed.")
                        .text("For a larger network with multiple computers, a $(l:power/power_acceptor)power " +
                                "acceptor$(/l) (converts RF into OC's internal energy), $(l:power/power_distributor)power " +
                                "distributor$(/l) (distributes power to different computers on the network), and " +
                                "$(l:power/capacitor)capacitor$(/l) (power storage for the network) can be used to connect " +
                                "different computers on the network using $(l:networking/cable)cables$(/l)."))
                .entry("openos", "OpenOS", entry -> entry
                        .icon(OCItems.FLOPPY_DISK)
                        .text("OpenOS is a basic operating system available in OpenComputers. It is required to boot up a " +
                                "$(l:getting_started/computers)computer$(/l) for the first time, and can be crafted by " +
                                "placing an empty $(l:parts/floppy_disk)floppy disk$(/l) and a " +
                                "$(l:getting_started/data_pad)Data Pad$(/l) inside a crafting table.")
                        .text("Once crafted, the $(l:parts/floppy_disk)floppy disk$(/l) can be placed inside a " +
                                "$(l:io/disk_drive)disk drive$(/l) connected to a $(l:getting_started/quickstart)correctly " +
                                "configured$(/l) $(l:getting_started/computers)computer$(/l) system, which will allow the " +
                                "$(l:getting_started/computers)computer$(/l) to boot up OpenOS.")
                        .text("Once booted, it is advisable to install OpenOS to an empty $(l:parts/hard_disk_drive)hard " +
                                "drive$(/l), foregoing the need for a $(l:parts/floppy_disk)floppy disk$(/l) and to gain " +
                                "access to a read-write file system (the OpenOS $(l:parts/floppy_disk)floppy disk$(/l) and " +
                                "other \"loot\" disks are read-only). A tier 3 $(l:computers/case)computer case$(/l) does " +
                                "not require a $(l:io/disk_drive)disk drive$(/l), as it has a slot built in for the " +
                                "$(l:parts/floppy_disk)floppy disk$(/l).")
                        .text("OpenOS can be installed by simply running $(code)install$(), and following the on-screen " +
                                "prompts to complete the installation. The $(l:parts/floppy_disk)floppy disk$(/l) may be " +
                                "removed once the system has been rebooted.")
                        .text("OpenOS can be installed on all devices except $(l:computers/drone)drones$(/l) and " +
                                "$(l:computers/microcontroller)microcontrollers$(/l) (both of which require manually " +
                                "programming an $(l:parts/eeprom)EEPROM$(/l) to provide functionality, because they have no " +
                                "built in file system).$(br2)OpenOS has many built in functions, the most useful of them is " +
                                "the $(code)lua$() command, which opens up a Lua interpreter.")
                        .text("This is a good testing space for trying out various commands, and experimenting with " +
                                "component API, before writing the commands into a .lua script. Take note of the information " +
                                "displayed when starting the interpreter, it will tell you how to show results of the " +
                                "commands you enter, and how to exit it.")
                        .text("For more information on programming, refer to the $(l:getting_started/lua)Lua " +
                                "Programming$(/l) page. To run Lua scripts, simply type in the name of the file and hit " +
                                "enter (for example, $(code)script.lua$() can be run by typing the $(code)script$() " +
                                "command in the terminal)."))
                .entry("lua", "Lua", entry -> entry
                        .icon(OCItems.CPU1)
                        .text("Computers run Lua 5.3 by default; a $(l:parts/cpu)CPU$(/l) used while sneaking switches to " +
                                "Lua 5.2 and back.")
                        .text("The Lua $(l:https://www.lua.org/manual/5.3/manual.html)reference manual$(/l) and the " +
                                "$(l:https://www.lua.org/pil/)Programming in Lua$(/l) books (first edition is available for " +
                                "free online) are a good place to get started with the basics of Lua and becoming familiar " +
                                "with the basic syntax and standard libraries.")
                        .text("$(l:getting_started/openos)OpenOS$(/l) strives to emulate the standard libraries very " +
                                "closely, with a few deviations, such as the mostly missing debug library (for sandboxing " +
                                "reasons). These differences are " +
                                "$(l:https://ocdoc.cil.li/api:non-standard-lua-libs)documented on the " +
                                "wiki$(/l).$(br2)Non-standard libraries will need to be $(code)require$()d in order to " +
                                "use them in a script. For example:")
                        .text("$(code)local component = require(\"component\")$()$(br)$(code)local rs = " +
                                "component.redstone$()$(br2)This will allow you to call all of the functions provided by the " +
                                "$(l:cards/redstone_card)redstone$(/l) component. For " +
                                "example:$(br2)$(code)rs.setOutput(require(\"sides\").front, 15)$()")
                        .text("$(l)Important$(): when working in the Lua interpreter, $(o)do not$() use " +
                                "$(code)local$(), as that will make the variables local to a single line of input. " +
                                "Meaning if you were to enter the lines above one after another in the interpreter, the " +
                                "third one would error, telling you that $(code)rs$() is a $(code)nil$() value. Why " +
                                "only on the third line, you ask?")
                        .text("Because, for ease of testing, the interpreter tries to load unknown variables as libraries. " +
                                "So even though the assignment to $(code)component$() from the first line would do " +
                                "nothing, the use of $(code)component$() on the second line would cause that library to " +
                                "be loaded and used.")
                        .text("Libraries are not automatically used when using Lua scripts to keep memory usage low, " +
                                "because that's a limited resource.")
                        .text("OpenOS provides many custom libraries which can be used for many applications, from " +
                                "controlling and manipulating components attached to the " +
                                "$(l:getting_started/computers)computer$(/l), to reference APIs for colors and " +
                                "$(l:io/keyboard)keyboard$(/l) keycodes. Custom libraries can be used within a Lua script by " +
                                "using the $(code)require()$() function, as above.")
                        .text("Some custom libraries require specific components to work, such as the " +
                                "$(code)internet$() library requiring an $(l:cards/internet_card)internet card$(/l). In " +
                                "that particular case it is even being provided by it, i.e. the library will show up once " +
                                "you install an internet card - technically speaking, it is contained on a small, read-only " +
                                "file system on the internet card.")));
    }
}
