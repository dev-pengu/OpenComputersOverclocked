package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.ModIntegration;

import static io.pengudev.opencomputers.api.manual.ManualEntryBuilder.tier;

/** The manual's computers and devices: cases, microcontrollers, racks, robots, drones, servers and tablets. */
public final class ComputersPages {

    private ComputersPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("computers", "Computers and Devices", category -> category
                .description("The things that run your programs: computers, servers, robots, drones and more.")
                .icon(OCBlocks.CASE_1)
                .sortnum(1)
                .entry("case", "Computer Case", entry -> entry
                        .icon(OCBlocks.CASE_0)
                        .text("Computer cases come in three different tiers, which limits the components that can be " +
                                "inserted into them. An additional tier also exists for use in creative mode only. Computer " +
                                "cases can also be placed inside an $(l:assembly/assembler)assembler$(/l) to build " +
                                "$(l:computers/robot)robots$(/l).$(br2)The maximum tier of the component that can be " +
                                "inserted into any slot of a computer case can be seen as a small roman numeral in the " +
                                "corner of a tier-limited slot. A tier 2 slot can take a tier 1 component, for instance.")
                        .tiers(
                                tier("Tier 1", OCBlocks.CASE_0, "The tier 1 case can house up to and including the " +
                                        "following components:$(li)2x tier 1 expansion cards (such as " +
                                        "$(l:cards/graphics_card)graphics cards$(/l), $(l:cards/network_card)network " +
                                        "cards$(/l), etc)$(li)1x tier 1 $(l:parts/cpu)CPU$(/l)$(li)2x tier 1 " +
                                        "$(l:parts/memory)RAM$(/l)$(li)1x tier 1 $(l:parts/hard_disk_drive)HDD$(/l)"),
                                tier("Tier 2", OCBlocks.CASE_1, "The tier 2 case can house up to and including the " +
                                        "following components:$(li)1x tier 1 Expansion card (such as " +
                                        "$(l:cards/graphics_card)graphics cards$(/l), $(l:cards/network_card)network " +
                                        "cards$(/l), etc)$(li)1x tier 2 Expansion card$(li)1x tier 2 " +
                                        "$(l:parts/cpu)CPU$(/l)$(li)2x tier 2 $(l:parts/memory)RAM$(/l)$(li)1x tier 1 " +
                                        "$(l:parts/hard_disk_drive)HDD$(/l)$(li)1x tier 2 " +
                                        "$(l:parts/hard_disk_drive)HDD$(/l)"),
                                tier("Tier 3", OCBlocks.CASE_2, "The tier 3 case can house up to and including the " +
                                        "following components:$(li)1x tier 3 Expansion card (such as " +
                                        "$(l:cards/graphics_card)graphics cards$(/l), $(l:cards/network_card)network " +
                                        "cards$(/l), etc)$(li)2x tier 2 Expansion card$(li)1x tier 3 " +
                                        "$(l:parts/cpu)CPU$(/l)$(li)2x tier 3 $(l:parts/memory)RAM$(/l)$(li)1x tier 2 " +
                                        "$(l:parts/hard_disk_drive)HDD$(/l)$(li)1x tier 3 " +
                                        "$(l:parts/hard_disk_drive)HDD$(/l)$(li)1x $(l:parts/floppy_disk)floppy disk$(/l)"),
                                tier("Creative", OCBlocks.CASE_3,
                                        "The tier 4 (Creative) case can house the following " +
                                                "components:$(li)3x tier 3 Expansion cards (such as " +
                                                "$(l:cards/graphics_card)graphics cards$(/l), $(l:cards/network_card)network " +
                                                "cards$(/l), etc)$(li)1x tier 3 $(l:parts/cpu)CPU$(/l)$(li)2x tier 3 " +
                                                "$(l:parts/memory)RAM$(/l)$(li)2x tier 3 $(l:parts/hard_disk_drive)HDD$(/l)$(li)1x " +
                                                "$(l:parts/floppy_disk)floppy disk$(/l)")))
                .entry("microcontroller", "Microcontroller", entry -> entry
                        .spotlight(OCBlocks.MICROCONTROLLER,
                                "Microcontrollers are built using a $(l:assembly/microcontroller_case)microcontroller " +
                                        "case$(/l) in the $(l:assembly/assembler)assembler$(/l). They have less functionality " +
                                        "compared to $(l:getting_started/computers)computers$(/l), but are cheaper to build. In " +
                                        "particular, they $(o)can not$() interact with external components.")
                        .text("Microcontrollers can take various components, such as $(l:parts/cpu)CPUs$(/l), " +
                                "$(l:parts/memory)memory (RAM)$(/l), and Expansion cards. Microcontrollers are unable to " +
                                "contain a $(l:parts/hard_disk_drive)hard disk drive$(/l), but do contain a slot for an " +
                                "$(l:parts/eeprom)EEPROM$(/l), which can be programmed for very specific tasks.")
                        .text("They have an advantage over $(l:computers/case)computer cases$(/l), in that they can also " +
                                "make use of some upgrades, such as the $(l:upgrades/piston_upgrade)piston upgrade$(/l)."))
                .entry("rack", "Rack", entry -> entry
                        .spotlight(OCBlocks.RACK,
                                "A rack houses up to four rack mountables such as $(l:computers/server)servers$(/l), " +
                                        "$(l:rack_mountables/terminal_server)terminal servers$(/l) and " +
                                        "$(l:rack_mountables/disk_drive_mountable)mountable disk drives$(/l). Connectivity of " +
                                        "mountables in a rack can be configured in detail via the GUI.")
                        .crafting(OCBlocks.RACK)
                        .text("In particular, if $(l:computers/server)servers$(/l) contain components that support it, " +
                                "such as $(l:cards/network_card)network cards$(/l), network-only connections can be defined " +
                                "for those components. These connections will serve purely for passing along network " +
                                "messages, components will not be visible through them.")
                        .text("Such network-only connections are differentiated by the lines being slimmer than the " +
                                "\"main\" connections, which also allow component access. Each internal connection must be " +
                                "between a mountable / component in a mountable and a bus connected to a side of the rack. " +
                                "To connect multiple mountables to each other, connect them to the same bus.")
                        .text("Racks also act as $(l:networking/relay)relay$(/l) and $(l:power/power_distributor)power " +
                                "distributor$(/l) in one. Whether it acts as a relay or not can be configured in the rack's " +
                                "GUI, it being enabled being indicated by a connector line between the side buses."))
                .entry("robot", "Robot", entry -> entry
                        .spotlight(OCBlocks.ROBOT,
                                "Unlike $(l:getting_started/computers)computers$(/l), robots can move around and interact " +
                                        "with the world much like a player can. They can $(o)not$() interact with external " +
                                        "components, however!")
                        .text("If you need to communicate with a $(l:getting_started/computers)computer$(/l) or other " +
                                "robots, use a $(l:cards/wireless_network_card)wireless network card$(/l), or create some " +
                                "low-level protocol using redstone signals via a $(l:cards/redstone_card)redstone card$(/l), " +
                                "for example.$(br2)Robots are built by placing a $(l:computers/case)computer case$(/l) of " +
                                "any tier in an $(l:assembly/assembler)assembler$(/l).")
                        .text("Higher tier $(l:computers/case)computer cases$(/l) can build more complex robots, due to " +
                                "being able to hold a higher tier $(l:parts/cpu)CPU$(/l). Complexity of the robot (as shown " +
                                "in the $(l:assembly/assembler)assembler$(/l)) is determined by the tier of the components " +
                                "and upgrades placed in the robot slots; higher tier components will increase the complexity " +
                                "more than a lower tier component.")
                        .text("If the complexity of the robot is too high, the $(l:assembly/assembler)assembler$(/l) will " +
                                "not build the robot.$(br2)Various upgrades can be placed into robots to increase the " +
                                "functionality. These include $(l:upgrades/inventory_upgrade)inventory$(/l) and " +
                                "$(l:upgrades/inventory_controller_upgrade)inventory controller$(/l) upgrades, " +
                                "$(l:upgrades/tank_upgrade)tank upgrades$(/l), $(l:upgrades/navigation_upgrade)navigation " +
                                "upgrade$(/l), among others.")
                        .text("$(l:upgrades/upgrade_container)Upgrade$(/l) and $(l:upgrades/card_container)card$(/l) " +
                                "containers can be placed in the robot for on-the-fly insertion and removal of upgrades and " +
                                "components.")
                        .text("A $(l:io/disk_drive)disk drive$(/l) can also be placed inside a robot to allow " +
                                "$(l:parts/floppy_disk)floppy disks$(/l) to be inserted, which will let you install " +
                                "$(l:getting_started/openos)openOS$(/l) to the robot (an alternative is to install " +
                                "$(l:getting_started/openos)openOS$(/l) to a blank $(l:parts/hard_disk_drive)hard drive$(/l) " +
                                "using a $(l:getting_started/computers)computer$(/l), and using the pre-installed " +
                                "$(l:parts/hard_disk_drive)hard drive$(/l) as a component in the robot assembly).")
                        .page(new ManualPage.Text(
                                "Tinkers' Construct tools wear slower in robots like any tool, and the config can slow " +
                                        "them down further. A broken one stays in " +
                                        "the robot: $(o)robot.durability()$() then returns 0. Item tables of Tinkers " +
                                        "tools and parts have a $(o)tconstruct$() table with their materials, modifiers " +
                                        "and stats.",
                                null,
                                null,
                                ModIntegration.TCONSTRUCT.getManualFlag())))
                .entry("drone", "Drone", entry -> entry
                        .spotlight(OCItems.DRONE,
                                "Drones are built using a $(l:assembly/drone_case)drone case$(/l) in the " +
                                        "$(l:assembly/assembler)assembler$(/l). They are entity-based " +
                                        "$(l:computers/robot)robots$(/l), a little cheaper with limited functionality.")
                        .text("They are also capable of moving differently and much quicker than " +
                                "$(l:computers/robot)robots$(/l), and are usually controlled using a client program on a " +
                                "$(l:getting_started/computers)computer$(/l). The drone will need a configured " +
                                "$(l:parts/eeprom)EEPROM$(/l) to listen for commands to be executed or act on its own."))
                .entry("server", "Server", entry -> entry
                        .icon(OCItems.SERVER_0)
                        .text("Servers are a form of higher tier $(l:getting_started/computers)computer$(/l). They can be " +
                                "configured by holding them in the hand and using them - like opening a backpack or Ender " +
                                "pouch, for example.$(br2)Servers can also be configured after having been installed into a " +
                                "$(l:computers/rack)rack$(/l) by activating them (aiming at the corresponding position on " +
                                "the front face on the $(l:computers/rack)rack$(/l)). To operate, the server has to be " +
                                "placed inside a $(l:computers/rack)rack$(/l). For more information see the " +
                                "$(l:computers/rack)rack$(/l) entry.")
                        .tiers(
                                tier("Tier 1", OCItems.SERVER_0,
                                        "The tier 1 server is capable of taking the following " +
                                                "components:$(li)1x tier 2 $(l:parts/cpu)CPU$(/l)$(li)2x tier 2 " +
                                                "$(l:parts/memory)RAM$(/l)$(li)2x tier 2 $(l:parts/hard_disk_drive)HDD$(/l)$(li)1x " +
                                                "tier 2 $(l:parts/component_bus)component bus$(/l)$(li)2x Expansion cards (tier " +
                                                "2)$(li)1x $(l:parts/eeprom)EEPROM$(/l)"),
                                tier("Tier 2", OCItems.SERVER_1,
                                        "The tier 2 server is capable of taking the following " +
                                                "components:$(li)1x tier 3 $(l:parts/cpu)CPU$(/l)$(li)3x tier 3 " +
                                                "$(l:parts/memory)RAM$(/l)$(li)3x tier 3 $(l:parts/hard_disk_drive)HDD$(/l)$(li)2x " +
                                                "tier 3 $(l:parts/component_bus)component bus$(/l)$(li)2x Expansion cards (tier " +
                                                "2)$(li)1x Expansion card (tier 3)$(li)1x $(l:parts/eeprom)EEPROM$(/l)"),
                                tier("Tier 3", OCItems.SERVER_2,
                                        "The tier 3 server is capable of taking the following " +
                                                "components:$(li)1x tier 3 $(l:parts/cpu)CPU$(/l)$(li)4x tier 3 " +
                                                "$(l:parts/memory)RAM$(/l)$(li)4x tier 3 $(l:parts/hard_disk_drive)HDD$(/l)$(li)3x " +
                                                "tier 3 $(l:parts/component_bus)component bus$(/l)$(li)2x Expansion cards (tier " +
                                                "2)$(li)2x Expansion cards (tier 3)$(li)1x $(l:parts/eeprom)EEPROM$(/l)"),
                                tier("Creative", OCItems.SERVER_3,
                                        "The tier 4 (Creative) server is capable of taking the " +
                                                "following components:$(li)1x tier 3 $(l:parts/cpu)CPU$(/l)$(li)4x tier 3 " +
                                                "$(l:parts/memory)RAM$(/l)$(li)4x tier 3 $(l:parts/hard_disk_drive)HDD$(/l)$(li)3x " +
                                                "tier 3 $(l:parts/component_bus)component bus$(/l)$(li)4x Expansion cards (tier " +
                                                "3)$(li)1x $(l:parts/eeprom)EEPROM$(/l)")))
                .entry("tablet", "Tablet", entry -> entry
                        .spotlight(OCItems.TABLET,
                                "Tablets are built by placing a $(l:assembly/tablet_case)tablet case$(/l) into an " +
                                        "$(l:assembly/assembler)assembler$(/l), configuring as desired and assembling it. Tablets " +
                                        "act as portable computers that cannot directly interact with the world - for example, basic " +
                                        "$(l:cards/redstone_card)redstone cards$(/l) do not work in them.")
                        .text("A number of upgrades do, such as the $(l:upgrades/sign_upgrade)sign i/o$(/l) upgrade or the " +
                                "$(l:upgrades/piston_upgrade)piston$(/l) upgrade.$(br2)The tier 2 tablet also allows " +
                                "installing a single container upgrade. The slot provided by the container can be accessed " +
                                "by opening the tablet's alternative GUI, by shift-right clicking with the tablet in hand.")
                        .text("This will also forcibly shut down the tablet.$(br2)Unlike computers, tablets do not persist " +
                                "across the player holding it leaving and re-entering the game. They also do not persist " +
                                "across dimensions (such as a player going to the Nether and back).")
                        .text("Tablets can be put into a $(l:power/charger)charger$(/l) to refill their energy, and to " +
                                "access the first $(l:parts/hard_disk_drive)hard drive$(/l) in the tablet from a " +
                                "$(l:getting_started/computers)computer$(/l) connected to the charger - in this setup, the " +
                                "charger will behave similar to a $(l:io/disk_drive)disk drive$(/l), with the tablet being " +
                                "the $(l:parts/floppy_disk)floppy disk$(/l).")
                        .text("This can be very useful in case you forgot to install an OS on the hard drive built into " +
                                "the tablet, or after bricking a tablet's OS.")
                        .text("Another advanced feature of the tablet is its ability to generate signals with information " +
                                "about certain blocks in the world, by using it on a block in the world for about one second " +
                                "(e.g. keep the right mouse button pressed). A short beep tone will notify you that the " +
                                "signal was generated.")
                        .text("This only works if upgrades are installed in the tablet that populate the signal with " +
                                "information. For example, the $(l:extensions/geolyzer)geolyzer$(/l) will add information " +
                                "about the block itself, such as its hardness, the " +
                                "$(l:upgrades/navigation_upgrade)navigation upgrade$(/l) will add the coordinates of the " +
                                "block relative to the player holding the tablet.")
                        .text("The block to be analyzed will be highlighted with a green overlay while holding the tablet.")));
    }
}
