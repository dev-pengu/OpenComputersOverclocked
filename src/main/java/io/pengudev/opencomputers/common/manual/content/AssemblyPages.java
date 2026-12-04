package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import static io.pengudev.opencomputers.api.manual.ManualEntryBuilder.tier;

/** The manual's the assembler, the disassembler, and the cases devices are assembled from. */
public final class AssemblyPages {

    private AssemblyPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("assembly", "Assembly", category -> category
                .description("Building robots, drones, tablets and microcontrollers, and taking them apart again.")
                .icon(OCBlocks.ASSEMBLER)
                .entry("assembler", "Electronics Assembler", entry -> entry
                        .spotlight(OCBlocks.ASSEMBLER,
                                "The assembler is an advanced workstation that can be used to build more complex electronic " +
                                        "devices, such as $(l:computers/robot)robots$(/l), $(l:computers/drone)drones$(/l) and " +
                                        "$(l:computers/tablet)tablets$(/l).")
                        .crafting(OCBlocks.ASSEMBLER)
                        .text("They require a large amount of energy to assemble devices, so it is recommended to power " +
                                "them sufficiently with a $(l:power/capacitor)capacitor bank$(/l).$(br2)To build a device " +
                                "using an assembler, insert the base part for that device. For " +
                                "$(l:computers/robot)robots$(/l), that is a $(l:computers/case)computer case$(/l) of any " +
                                "tier; and for $(l:computers/tablet)tablets$(/l), a $(l:assembly/tablet_case)tablet " +
                                "case$(/l).")
                        .text("As with all OpenComputers inventories, the parts that can be inserted into specific slots; " +
                                "hovering over a slot highlights the parts in your inventory that can go into the slot. " +
                                "Continue to insert any parts you would like the device to contain.")
                        .text("Take particular care to provide an operating system, or a way to install one later on (for " +
                                "robots you can install a $(l:io/disk_drive)disk drive$(/l) to insert and remove " +
                                "$(l:parts/floppy_disk)floppies$(/l) later on, for example). For most devices, their " +
                                "$(l:parts/eeprom)EEPROM$(/l) can be changed later on, by crafting the device together with " +
                                "a different $(l:parts/eeprom)EEPROM$(/l) to insert in them.")
                        .text("Existing $(l:parts/eeprom)EEPROM$(/l) on the device will be returned to your " +
                                "inventory.$(br2)Also note that for $(l:computers/robot)robots$(/l) to have a " +
                                "$(l:io/screen)screen$(/l), you will need to install a $(l:io/screen)screen (tier 1)$(/l) in " +
                                "them, and to allow typing on the $(l:io/screen)screen$(/l), you will need to install a " +
                                "$(l:io/keyboard)keyboard$(/l).")
                        .text("For $(l:computers/tablet)tablets$(/l), the $(l:io/screen)screen$(/l) is pre-installed in " +
                                "the $(l:assembly/tablet_case)tablet case$(/l), but you will need to install a " +
                                "$(l:io/keyboard)keyboard$(/l) if you wish to type on the " +
                                "$(l:computers/tablet)tablet$(/l).$(br2)Once everything is in place, press the start button " +
                                "and wait for the device to be assembled and charged.")
                        .text("It is important to remember that you $(o)cannot$() change the device after it has been " +
                                "assembled. If you forgot something or made a mistake, you will have to disassemble the " +
                                "device using the $(l:assembly/disassembler)disassembler$(/l), which has a slight chance of " +
                                "breaking parts in the process.")
                        .text("A final note on complexity: the tier of an item determines how much complexity it requires, " +
                                "with tier 1 items requiring 1 complexity, tier 2 requiring 2 and tier 3 requiring 3. " +
                                "Container upgrades are the exception, where the complexity is twice the tier of the " +
                                "container (eg: a tier 2 $(l:upgrades/upgrade_container)upgrade containers$(/l) requires 4 " +
                                "complexity, and likewise for $(l:upgrades/card_container)card containers$(/l))."))
                .entry("disassembler", "Disassembler", entry -> entry
                        .spotlight(OCBlocks.DISASSEMBLER,
                                "The disassembler can be used to deconstruct most items in OpenComputers into their original " +
                                        "parts.")
                        .crafting(OCBlocks.DISASSEMBLER)
                        .text("This is mostly useful to reclaim materials from old parts that are no longer useful, or to " +
                                "deconstruct devices that are either no longer needed or were incorrectly built (e.g. " +
                                "$(l:computers/robot)robots$(/l) without an $(l:getting_started/openos)operating " +
                                "system$(/l)).$(br2)Disassembling items takes a long time, and some energy.")
                        .text("There is also a slight chance of losing a component (which is applied on a component by " +
                                "component basis)."))
                .entry("drone_case", "Drone Case", entry -> entry
                        .icon(OCItems.DRONE_CASE_0)
                        .text("The drone case is used to build $(l:computers/drone)drones$(/l) in the " +
                                "$(l:assembly/assembler)assembler$(/l). $(l:computers/drone)Drones$(/l) are light-weight, " +
                                "fast and very mobile machines with limited functionality (fewer upgrade and component slots " +
                                "available).$(br2)Unlike $(l:computers/robot)robots$(/l) they cannot use tools, and can " +
                                "interact with the world only in a relatively limited manner.$(br2)They make up for their " +
                                "limitations with speed and lower running energy costs. They are well suited for transport of " +
                                "small amounts of items, and ideal for reconnaissance.")
                        .text("Pairing a $(l:computers/drone)drone$(/l) with a $(l:computers/robot)robot$(/l) can be quite " +
                                "powerful, with the $(l:computers/robot)robot$(/l) doing the \"hard work\", and the " +
                                "$(l:computers/drone)drone$(/l) providing information about the environment and transporting " +
                                "items to and from a central hub, for example.$(br2)Like " +
                                "$(l:computers/microcontroller)microcontrollers$(/l), $(l:computers/drone)drones$(/l) can " +
                                "only be programmed using their $(l:parts/eeprom)EEPROM$(/l). Accordingly, the " +
                                "$(l:parts/eeprom)EEPROM$(/l) can be changed by crafting the $(l:computers/drone)drone$(/l) " +
                                "with another $(l:parts/eeprom)EEPROM$(/l); the existing $(l:parts/eeprom)EEPROM$(/l) is " +
                                "returned to the player's inventory.")
                        .tiers(
                                tier("Tier 1", OCItems.DRONE_CASE_0, "The tier 1 drone case is capable of taking the " +
                                        "following components:$(li)1x tier 1 $(l:parts/cpu)CPU$(/l)$(li)1x tier 1 " +
                                        "$(l:parts/memory)RAM$(/l)$(li)1x $(l:parts/eeprom)EEPROM$(/l)$(li)1x Expansion card " +
                                        "(tier 2)$(li)1x Expansion card (tier 1)$(li)1x Upgrade (tier 1)$(li)1x Upgrade " +
                                        "(tier 2)"),
                                tier("Tier 2", OCItems.DRONE_CASE_1, "The tier 2 drone case is capable of taking the " +
                                        "following components:$(li)1x tier 1 $(l:parts/cpu)CPU$(/l)$(li)2x tier 1 " +
                                        "$(l:parts/memory)RAM$(/l)$(li)1x $(l:parts/eeprom)EEPROM$(/l)$(li)2x Expansion " +
                                        "card (tier 2)$(li)1x Upgrade (tier 1)$(li)1x Upgrade (tier 2)$(li)1x Upgrade (tier " +
                                        "3)"),
                                tier("Creative", OCItems.DRONE_CASE_3,
                                        "The tier 4 (Creative) drone case is capable of " +
                                                "taking the following components:$(li)1x tier 3 $(l:parts/cpu)CPU$(/l)$(li)2x tier 3 " +
                                                "$(l:parts/memory)RAM$(/l)$(li)1x $(l:parts/eeprom)EEPROM$(/l)$(li)3x Expansion " +
                                                "card (tier 3)$(li)9x Upgrade (tier 3)")))
                .entry("microcontroller_case", "Microcontroller Case", entry -> entry
                        .icon(OCItems.MICROCONTROLLER_CASE_0)
                        .text("The Microcontroller case is the base part when building " +
                                "$(l:computers/microcontroller)microcontrollers$(/l) in the " +
                                "$(l:assembly/assembler)assembler$(/l). $(l:computers/microcontroller)Microcontrollers$(/l) " +
                                "are very primitive $(l:getting_started/computers)computers$(/l).$(br2)They may only contain " +
                                "a very limited number of components, and are intended to be used in very specific " +
                                "use-cases, such as transforming or reacting to redstone signals, or processing network " +
                                "messages.$(br2)They do not have an actual file system. All programming must be done using " +
                                "the $(l:parts/eeprom)EEPROM$(/l) chip built into them.")
                        .text("This chip can be swapped for another one by crafting a " +
                                "$(l:computers/microcontroller)microcontrollers$(/l) with the chip to insert. The old " +
                                "$(l:parts/eeprom)EEPROM$(/l) will be returned to your inventory.$(br2)While they also " +
                                "require power to run, they consume very little energy.")
                        .tiers(
                                tier("Tier 1", OCItems.MICROCONTROLLER_CASE_0, "The tier 1 microcontroller case can " +
                                        "accept the following components:$(li)1x tier 1 $(l:parts/cpu)CPU$(/l)$(li)1x tier " +
                                        "1 $(l:parts/memory)RAM$(/l)$(li)1x $(l:parts/eeprom)EEPROM$(/l)$(li)2x Expansion " +
                                        "cards (tier 1)$(li)1x Upgrade (tier 2)"),
                                tier("Tier 2", OCItems.MICROCONTROLLER_CASE_1, "The tier 2 microcontroller case can " +
                                        "accept the following components:$(li)1x tier 1 $(l:parts/cpu)CPU$(/l)$(li)2x tier " +
                                        "1 $(l:parts/memory)RAM$(/l)$(li)1x $(l:parts/eeprom)EEPROM$(/l)$(li)1x Expansion " +
                                        "card (tier 2)$(li)1x Expansion card (tier 1)$(li)1x Upgrade (tier 3)"),
                                tier("Creative", OCItems.MICROCONTROLLER_CASE_3,
                                        "The tier 4 (Creative) microcontroller " +
                                                "case can accept the following components:$(li)1x tier 3 " +
                                                "$(l:parts/cpu)CPU$(/l)$(li)2x tier 3 $(l:parts/memory)RAM$(/l)$(li)1x " +
                                                "$(l:parts/eeprom)EEPROM$(/l)$(li)3x Expansion cards (tier 3)$(li)9x Upgrades (tier " +
                                                "3)")))
                .entry("tablet_case", "Tablet Case", entry -> entry
                        .icon(OCItems.TABLET_CASE_0)
                        .text("The tablet case is the base part when building $(l:computers/tablet)tablets$(/l) in the " +
                                "$(l:assembly/assembler)assembler$(/l). $(l:computers/tablet)Tablets$(/l) are very compact " +
                                "and portable $(l:getting_started/computers)computers$(/l).$(br2)They can host a small " +
                                "number of select upgrades, but cannot interact with the world like " +
                                "$(l:computers/case)computer cases$(/l) can (using simple $(l:cards/network_card)network " +
                                "cards$(/l) or $(l:cards/redstone_card)redstone cards$(/l) for example).$(br2)Upgrades and " +
                                "cards that cannot be used in $(l:computers/tablet)tablets$(/l) cannot be placed in the " +
                                "$(l:assembly/assembler)assembler$(/l).")
                        .text("If an upgrade can be placed in the $(l:assembly/assembler)assembler$(/l), it will be " +
                                "available for use through the component API.$(br2)They must also remain in a player's " +
                                "inventory to continue running. When dropped or placed into another inventory, they will " +
                                "turn off after a short amount of time.")
                        .tiers(
                                tier("Tier 1", OCItems.TABLET_CASE_0, "The tier 1 tablet case can hold the following " +
                                        "components:$(li)1x $(l:parts/cpu)CPU (tier 2)$(/l)$(li)2x $(l:parts/memory)RAM " +
                                        "(tier 2)$(/l)$(li)1x $(l:parts/hard_disk_drive)HDD (tier 2)$(/l)$(li)2x Expansion " +
                                        "cards (tier 2)$(li)1x $(l:parts/eeprom)EEPROM$(/l)$(li)1x Upgrade (tier 1)$(li)1x " +
                                        "Upgrade (tier 2)$(li)1x Upgrade (tier 3)"),
                                tier("Tier 2", OCItems.TABLET_CASE_1, "The tier 2 tablet case can hold the following " +
                                        "components:$(li)1x $(l:parts/cpu)CPU (tier 3)$(/l)$(li)2x $(l:parts/memory)RAM " +
                                        "(tier 2)$(/l)$(li)1x $(l:parts/hard_disk_drive)HDD (tier 2)$(/l)$(li)1x Expansion " +
                                        "card (tier 2)$(li)1x Expansion card (tier 3)$(li)1x " +
                                        "$(l:parts/eeprom)EEPROM$(/l)$(li)2x Upgrade (tier 2)$(li)1x Upgrade (tier 3)$(li)1x " +
                                        "$(l:upgrades/upgrade_container)Upgrade$(/l) or " +
                                        "$(l:upgrades/card_container)Card container$(/l) (tier 2)"),
                                tier("Creative", OCItems.TABLET_CASE_3,
                                        "The tier 4 (Creative) tablet case can hold the " +
                                                "following components:$(li)1x $(l:parts/cpu)CPU (tier 3)$(/l)$(li)2x " +
                                                "$(l:parts/memory)RAM (tier 3)$(/l)$(li)1x $(l:parts/hard_disk_drive)HDD (tier " +
                                                "3)$(/l)$(li)3x Expansion cards (tier 3)$(li)1x $(l:parts/eeprom)EEPROM$(/l)$(li)9x " +
                                                "Upgrade (tier 3)$(li)1x $(l:upgrades/upgrade_container)Upgrade$(/l) or " +
                                                "$(l:upgrades/card_container)Card container$(/l) (tier 3)"))));
    }
}
