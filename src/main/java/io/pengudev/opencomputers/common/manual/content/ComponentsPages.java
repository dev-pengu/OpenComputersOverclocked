package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.ModIntegration;

import static io.pengudev.opencomputers.api.manual.ManualEntryBuilder.tier;

/** The manual's components, and their subcategories: processors and storage, cards, upgrades and rack mountables. */
public final class ComponentsPages {

    private ComponentsPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("components", "Components", category -> category
                .description("What goes inside computers and devices: processors, memory, storage, cards and upgrades.")
                .icon(OCItems.CPU1));

        book.category("parts", "Processors and Storage", category -> category
                .description("Processors, memory, buses and storage media.")
                .icon(OCItems.CPU1)
                .parent("components")
                .entry("apu", "APU", entry -> entry
                        .icon(OCItems.APU0)
                        .text("These parts are the merry marriage of a $(l:parts/cpu)CPU$(/l) and " +
                                "$(l:cards/graphics_card)graphics card$(/l). Using one of these essentially gives you one " +
                                "more card slot to work with.$(br2)Like a normal CPU, it defines the architecture of the " +
                                "$(l:getting_started/computers)computer$(/l), and the number of components that can be " +
                                "connected to the $(l:getting_started/computers)computer$(/l) before it stops working. In " +
                                "addition it also provides basic graphical capabilities.$(br2)Do note that due to the " +
                                "limited space on the chip, their graphics are a tier below their processor.")
                        .tiers(
                                tier("Tier 2", OCItems.APU0,
                                        "Controls as many components, and runs as fast, as a tier 2 " +
                                                "CPU, with the graphics of a tier 1 graphics card."),
                                tier("Tier 3", OCItems.APU1, "Matches a tier 3 CPU, with the graphics of a tier 2 " +
                                        "graphics card."),
                                tier("Creative", OCItems.APU2, "Matches a tier 3 CPU, with tier 3 graphics.")))
                .entry("component_bus", "Component Bus", entry -> entry
                        .icon(OCItems.COMPONENT_BUS_0)
                        .text("A component bus is a $(l:computers/server)server$(/l)-specific upgrade that allows the " +
                                "$(l:computers/server)server$(/l) to communicate with more components at the same time, " +
                                "without shutting down. Like with $(l:parts/cpu)CPUs$(/l), higher tier buses provide higher " +
                                "component limits.$(br2)Higher tier $(l:computers/server)servers$(/l) are also capable of " +
                                "taking more component buses, allowing for communication with many more components.")
                        .tiers(
                                tier("Tier 1", OCItems.COMPONENT_BUS_0, "Allows access to 8 components."),
                                tier("Tier 2", OCItems.COMPONENT_BUS_1, "Allows access to 12 components."),
                                tier("Tier 3", OCItems.COMPONENT_BUS_2, "Allows access to 16 components."),
                                tier("Creative", OCItems.COMPONENT_BUS_3, "Allows access to 1024 components.")))
                .entry("cpu", "CPU", entry -> entry
                        .icon(OCItems.CPU0)
                        .text("The central processing unit is a core part for each " +
                                "$(l:getting_started/computers)computer$(/l) or $(l:computers/server)server$(/l). It defines " +
                                "the architecture of the $(l:getting_started/computers)computer$(/l), and the number of " +
                                "components that can be connected to the $(l:getting_started/computers)computer$(/l) before " +
                                "it stops working.$(br2)Higher tier CPUs also provide a higher per-tick direct call limit to " +
                                "the $(l:getting_started/computers)computer$(/l) - in simpler terms: better CPUs run faster.")
                        .tiers(
                                tier("Tier 1", OCItems.CPU0, "Allows access to 8 components."),
                                tier("Tier 2", OCItems.CPU1, "Allows access to 12 components."),
                                tier("Tier 3", OCItems.CPU2, "Allows access to 16 components."))
                        .text("In $(l:computers/server)servers$(/l), the number of supported components can be further " +
                                "increased by installing $(l:parts/component_bus)component buses$(/l).$(br2)If more than the " +
                                "supported number of components are connected to a " +
                                "$(l:getting_started/computers)computer$(/l), it will no longer be able to start, and if it " +
                                "was running, it will crash."))
                .entry("eeprom", "EEPROM", entry -> entry
                        .spotlight(OCItems.EEPROM,
                                "The EEPROM is what contains the code used to initialize a computer when it is being booted. " +
                                        "This data is stored as a plain byte array, and may mean different things to different " +
                                        "$(l:parts/cpu)CPU$(/l) architectures.")
                        .crafting(ManualPage.recipe(OCItems.EEPROM), Constants.resource("lua_bios"), null)
                        .text("For example, for Lua it is usually a small script that searches for file systems with an " +
                                "init script, for other architectures it may be actual machine code.$(br2)EEPROMs can be " +
                                "programmed for specialized purposes, such as $(l:computers/drone)drones$(/l) and " +
                                "$(l:computers/microcontroller)microcontrollers$(/l)."))
                .entry("floppy_disk", "Floppy Disk", entry -> entry
                        .spotlight(OCItems.FLOPPY_DISK,
                                "The floppy disk is the cheapest and smallest type of storage medium in OpenComputers. It is " +
                                        "a handy early-game way of storing data and transferring it between " +
                                        "$(l:getting_started/computers)computers$(/l) and $(l:computers/robot)robots$(/l).")
                        .crafting(ManualPage.recipe(OCItems.FLOPPY_DISK), Constants.resource("loot_disk_openos"), null)
                        .crafting(Constants.resource("loot_disk_oppm"), null)
                        .text("You may also find floppy disks with useful programs on them in dungeon chests (OpenPrograms " +
                                "Package Manager is a good example, allowing easy install of programs from a central GitHub " +
                                "repository).")
                        .text("Crafting a disk found in a dungeon together with a $(l:tools/wrench)scrench$(/l) turns it " +
                                "into another one of those disks, cycling through all of them, so you can find the one " +
                                "you're looking for. The scrench isn't used up."))
                .entry("hard_disk_drive", "Hard Disk Drive", entry -> entry
                        .icon(OCItems.HARD_DISK_DRIVE_0)
                        .text("The hard disk drives are a higher tier storage medium in OpenComputers. All storage media " +
                                "perform at the same speed; higher tier storage provides more space.")
                        .tiers(
                                tier("Tier 1", OCItems.HARD_DISK_DRIVE_0, null),
                                tier("Tier 2", OCItems.HARD_DISK_DRIVE_1, null),
                                tier("Tier 3", OCItems.HARD_DISK_DRIVE_2, null))
                        .text("There are also some devices that can only use disk drives (although servers could use an " +
                                "external $(l:io/disk_drive)disk drive$(/l), for example)."))
                .entry("memory", "Memory", entry -> entry
                        .icon(OCItems.MEMORY_0)
                        .text("Memory is, like the $(l:parts/cpu)CPU$(/l), an essential part in all " +
                                "$(l:getting_started/computers)computers$(/l). Depending on the $(l:parts/cpu)CPU$(/l)'s " +
                                "architecture, the memory has a very essential effect on what a " +
                                "$(l:getting_started/computers)computer$(/l) can and cannot do.$(br2)For the standard Lua " +
                                "architecture, for example, it controls the actual amount of memory Lua scripts can use. " +
                                "This means that to run larger and more memory-intensive programs, you will need more " +
                                "memory.")
                        .tiers(
                                tier("Tier 1", OCItems.MEMORY_0, "192KB for Lua, by default."),
                                tier("Tier 1.5", OCItems.MEMORY_1, "256KB for Lua, by default."),
                                tier("Tier 2", OCItems.MEMORY_2, "384KB for Lua, by default."),
                                tier("Tier 2.5", OCItems.MEMORY_3, "512KB for Lua, by default."),
                                tier("Tier 3", OCItems.MEMORY_4, "768KB for Lua, by default."),
                                tier("Tier 3.5", OCItems.MEMORY_5, "1024KB for Lua, by default."))
                        .text("Note that these values only apply to the Lua architecture. Other architectures may " +
                                "provide different amounts of memory for the different tiers.$(br2)Also note that tier 1 " +
                                "and 1.5 memory are both considered tier 1 memory, and similarly for tiers 2 and 2.5, and " +
                                "tiers 3 and 3.5.$(br2)The values can be changed in the configuration, if so desired.")));

        book.category(
                "cards",
                "Cards",
                category -> category
                        .description("Expansion cards, for computers, servers, robots and other devices.")
                        .icon(OCItems.GRAPHICS_CARD_1)
                        .parent("components")
                        .entry(
                                "data_card",
                                "Data Card",
                                entry -> entry
                                        .icon(OCItems.DATA_CARD_0)
                                        .text("The data card is a utility card that provides a couple of algorithms which would be either " +
                                                "hard to implement on an architecture, or run relatively slowly on them. It provides hashing " +
                                                "functionalities, as well as basic inflate/deflate.")
                                        .tiers(
                                                tier("Tier 1", OCItems.DATA_CARD_0,
                                                        "Base64 encoding, $(code)deflate$()/$(code)inflate$() compression, " +
                                                                "and CRC32, MD5 and SHA-256 hashes."),
                                                tier("Tier 2", OCItems.DATA_CARD_1,
                                                        "Everything tier 1 has, plus AES encryption and decryption and secure random data."),
                                                tier("Tier 3", OCItems.DATA_CARD_2,
                                                        "Everything tier 2 has, plus elliptic curve cryptography: generating key pairs, " +
                                                                "key exchange (ECDH) and signatures (ECDSA)."))
                                        .text(
                                                "Additionally it comes with an embedded file system that provides a number of programs using " +
                                                        "the functionality provided by the card, similar to the internet card.$(br2)Keep in mind " +
                                                        "that there is a limit to the size of data that can be processed at a time, and that each " +
                                                        "operation consumes a bit of energy."))
                        .entry(
                                "debug_card",
                                "Debug Card",
                                entry -> entry
                                        .spotlight(
                                                OCItems.DEBUG_CARD,
                                                "The debug card is a creative-only item that was originally only intended to make debugging " +
                                                        "things easier, by automating some processes. It has since gotten a bunch more " +
                                                        "functionality, making it quite useful for custom map-making.")
                                        .text(
                                                "Note that you can use sneak-activate while holding the card to bind it to you or unbind it, " +
                                                        "meaning $(code)runCommand$() will be performed using your permission levels instead of " +
                                                        "the default OpenComputers ones.$(br2)A debug card can receive messages similar to a " +
                                                        "$(l:cards/linked_card)linked card$(/l), firing a $(code)debug_message$() event.")
                                        .text(
                                                "You can send such a message using either another debug card's " +
                                                        "$(code)sendToDebugCard$() or the Minecraft command " +
                                                        "$(code)/oc_sendDebugMessage$() (or $(code)/oc_sdbg$())."))
                        .entry(
                                "graphics_card",
                                "Graphics Card",
                                entry -> entry
                                        .icon(OCItems.GRAPHICS_CARD_0)
                                        .text("The graphics card is an essential part for most " +
                                                "$(l:getting_started/computers)computers$(/l) and allows the " +
                                                "$(l:getting_started/computers)computer$(/l) to display text on a connected " +
                                                "$(l:io/screen)screen$(/l). Graphics cards come in several tiers, and like " +
                                                "$(l:io/screen)screens$(/l), support different resolutions and color depths.")
                                        .tiers(
                                                tier("Tier 1", OCItems.GRAPHICS_CARD_0, "Up to 50x16, 1-bit color."),
                                                tier("Tier 2", OCItems.GRAPHICS_CARD_1, "Up to 80x25, 4-bit color."),
                                                tier("Tier 3", OCItems.GRAPHICS_CARD_2, "Up to 160x50, 8-bit color."))
                                        .text(
                                                "Another noteworthy difference for the different graphics card tiers is the number of " +
                                                        "operations a graphics card can perform per tick. The values listed in the graphics cards' " +
                                                        "tooltips are representative for a $(l:getting_started/computers)computer$(/l) with a tier " +
                                                        "two $(l:parts/cpu)CPU$(/l). Tier one CPUs perform slightly slower, tier three CPUs slightly " +
                                                        "faster.")
                                        .text(
                                                "The numbers listed are for the different operations provided by a GPU: $(code)copy$(), " +
                                                        "$(code)fill$(), $(code)set$(), $(code)setBackground$() and " +
                                                        "$(code)setForeground$(), respectively."))
                        .entry(
                                "internet_card",
                                "Internet Card",
                                entry -> entry
                                        .spotlight(
                                                OCItems.INTERNET_CARD,
                                                "The internet card grants $(l:getting_started/computers)computers$(/l) access to the " +
                                                        "internet. It provides ways to perform simple HTTP requests, as well as to open plain TCP " +
                                                        "client sockets that can be read and written to.")
                                        .crafting(OCItems.INTERNET_CARD)
                                        .text(
                                                "Installing an internet card in a $(l:getting_started/computers)computers$(/l) will also " +
                                                        "attach a custom file system that contains a few internet related applications, such as one " +
                                                        "for downloading and uploading snippets from/to pastebin as well as a $(code)wget$() " +
                                                        "clone that allows downloading data from arbitrary HTTP URLs."))
                        .entry(
                                "linked_card",
                                "Linked Card",
                                entry -> entry
                                        .spotlight(
                                                OCItems.LINKED_CARD,
                                                "The linked card is a specialized but advanced version of a $(l:cards/network_card)network " +
                                                        "card$(/l). It can only operate in pairs, providing a point-to-point communication between " +
                                                        "the paired cards.")
                                        .crafting(OCItems.LINKED_CARD)
                                        .text(
                                                "Linked cards can communicate over large (unlimited) distances and across dimensions."))
                        .entry(
                                "network_card",
                                "Network Card",
                                entry -> entry
                                        .spotlight(
                                                OCItems.NETWORK_CARD,
                                                "The network card allows $(l:getting_started/computers)computers$(/l) to send and receive " +
                                                        "network messages. Messages (or packets) can be broadcasted to all receiving nodes in a " +
                                                        "subnetwork, or sent to a specific node with a specified address.")
                                        .crafting(OCItems.NETWORK_CARD)
                                        .text(
                                                "$(l:networking/relay)Relays$(/l) can be used to bridge multiple subnetworks by relaying " +
                                                        "messages between the subnetworks they are connected to. It is also possible to send a " +
                                                        "targeted message if the receiver is in another subnetwork, if the networks are connected " +
                                                        "via one or more $(l:networking/relay)relays$(/l)."))
                        .entry(
                                "redstone_card",
                                "Redstone Card",
                                entry -> entry
                                        .icon(OCItems.REDSTONE_CARD_0)
                                        .text("The redstone card allows $(l:getting_started/computers)computers$(/l) to read and emit " +
                                                "analog redstone signal in adjacent blocks. When an incoming signal strength changes, a " +
                                                "signal is injected into the $(l:getting_started/computers)computer$(/l).")
                                        .tiers(
                                                tier("Tier 1", OCItems.REDSTONE_CARD_0,
                                                        "Reads and emits plain redstone signals."),
                                                tier("Tier 2", OCItems.REDSTONE_CARD_1,
                                                        "Also handles bundled and wireless redstone from other mods."))
                                        .text(
                                                "The second tier card is meant for bundled and wireless redstone from other mods. " +
                                                        "Without such a mod, it works like the first tier card.$(br2)The side provided to the several methods are relative to the orientation of the " +
                                                        "$(l:computers/case)computer case$(/l) / $(l:computers/robot)robot$(/l) / " +
                                                        "$(l:computers/rack)rack$(/l).")
                                        .text(
                                                "That means when looking at the front of the computer, $(code)sides.right$() is at your " +
                                                        "left and vice versa.")
                                        .page(
                                                new ManualPage.Text(
                                                        "With More Red, the second tier card reads and emits bundled redstone through More Red's " +
                                                                "bundled and colored cables, using $(code)getBundledInput$(), " +
                                                                "$(code)getBundledOutput$() and $(code)setBundledOutput$(). Colors are numbered " +
                                                                "like $(code)colors$(), from 0 (white) to 15 (black), and signals go from 0 to " +
                                                                "15, like plain redstone.$(br2)Signals weaken along cables, by one every two " +
                                                                "blocks, so a 15 sent may arrive as a little less: check for signals above 0.",
                                                        null,
                                                        null,
                                                        ModIntegration.MORERED.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "With Project Red, the second tier card reads and emits bundled redstone through Project " +
                                                                "Red's bundled cables, using $(code)getBundledInput$(), " +
                                                                "$(code)getBundledOutput$() and $(code)setBundledOutput$(). Colors are numbered " +
                                                                "like $(code)colors$(), from 0 (white) to 15 (black), and signals go from 0 to " +
                                                                "15, like plain redstone. A 15 sent arrives as 15 for 17 blocks of cable, then " +
                                                                "weakens.$(br2)Project Red's screwdriver also works as a wrench on this mod's blocks.",
                                                        null,
                                                        null,
                                                        ModIntegration.PROJECTRED.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "With Wireless Redstone, the second tier card also transmits and " +
                                                                "receives on its frequencies (0 to 99999), in the same " +
                                                                "dimension: $(code)setWirelessFrequency$(), " +
                                                                "$(code)setWirelessOutput$() and " +
                                                                "$(code)getWirelessInput$(). Changes of the input are " +
                                                                "signaled as $(o)redstone_changed$() on side 6.$(br2)The " +
                                                                "input includes the card's own output, and a card only " +
                                                                "transmits while its chunk is loaded.",
                                                        null,
                                                        null,
                                                        ModIntegration.WIRELESSREDSTONE.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "With Create, the second tier card is also a redstone link, with " +
                                                                "a frequency of two items given by id (nil for an " +
                                                                "empty slot): $(code)setLinkFrequency(\"minecraft:" +
                                                                "redstone\", nil)$(), $(code)setLinkOutput$() " +
                                                                "(0 to 15) and $(code)getLinkInput$(), the " +
                                                                "strongest of the other links in range. Changes of the " +
                                                                "input are signaled as $(o)redstone_changed$() on side " +
                                                                "7.",
                                                        null,
                                                        null,
                                                        ModIntegration.CREATE.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "With ComputerCraft, the second tier card also exchanges bundled " +
                                                                "redstone with ComputerCraft computers and redstone relays " +
                                                                "next to it. ComputerCraft's colors are only on or off: " +
                                                                "outputs above 0 are on, and its signals read as 15.",
                                                        null,
                                                        null,
                                                        ModIntegration.COMPUTERCRAFT.getManualFlag())))
                        .entry(
                                "wireless_network_card",
                                "Wireless Network Card",
                                entry -> entry
                                        .icon(OCItems.WIRELESS_NETWORK_CARD_0)
                                        .text("The wireless network card is an upgraded $(l:cards/network_card)network card$(/l) that can " +
                                                "send and receive wireless network messages. Tier two cards can also send and receive wired " +
                                                "messages.")
                                        .tiers(
                                                tier("Tier 1", OCItems.WIRELESS_NETWORK_CARD_0,
                                                        "Wireless messages only, up to 16 blocks away, by " +
                                                                "default."),
                                                tier("Tier 2", OCItems.WIRELESS_NETWORK_CARD_1,
                                                        "Wireless messages up to 400 blocks away, by default, and wired " +
                                                                "messages."))
                                        .text(
                                                "The signal strength directly controls the distance up to which a sent message can be " +
                                                        "received, where the strength is equal to the distance in blocks.$(br2)The higher the signal " +
                                                        "strength, the more energy it will take to send a single message.")
                                        .text(
                                                "The terrain between the sender and receiver also determines whether a message will be " +
                                                        "successfully transmitted or not. To penetrate a block, the blocks hardness is subtracted " +
                                                        "from the signal strength - with the minimum being one for air blocks. If no strength " +
                                                        "remains to reach the receiver, the message will not be received.")
                                        .text(
                                                "This is not an exact science however - sometimes messages may still reach the target. In " +
                                                        "general you will want to make sure the line of sight between the sender and receiver is " +
                                                        "clear."))
                        .entry(
                                "world_sensor_card",
                                "World Sensor Card",
                                entry -> entry
                                        .spotlight(
                                                OCItems.WORLD_SENSOR_CARD,
                                                "The world sensor card allows reading the gravity, atmosphere and wind of the world a device " +
                                                        "is in. This can be useful for $(l:computers/robot)robots$(/l) or " +
                                                        "$(l:computers/drone)drones$(/l) operating in space.")
                                        .page(
                                                new ManualPage.Text(
                                                        "No space mod is installed, so every world reports ordinary " +
                                                                "conditions.",
                                                        null,
                                                        null,
                                                        "!" + ModIntegration.ADASTRA.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "With Ad Astra, it reads the gravity and oxygen where the " +
                                                                "device is, gravity normalizers and oxygen distributors " +
                                                                "included. Ad Astra knows no other gases or wind, so " +
                                                                "other gases are only found on Earth-like worlds, and " +
                                                                "only orbits have no wind.",
                                                        null,
                                                        null,
                                                        ModIntegration.ADASTRA.getManualFlag()))
                                        .page(
                                                new ManualPage.Crafting(
                                                        ManualPage.recipe(OCItems.WORLD_SENSOR_CARD),
                                                        null,
                                                        null,
                                                        null,
                                                        null,
                                                        ModIntegration.ADASTRA.getManualFlag()))));

        book.category("upgrades", "Upgrades", category -> category
                .description("Upgrades, mostly for robots, drones, tablets and microcontrollers.")
                .icon(OCItems.INVENTORY_UPGRADE)
                .parent("components")
                .entry("angel_upgrade", "Angel Upgrade", entry -> entry
                        .spotlight(OCItems.ANGEL_UPGRADE,
                                "This upgrade allows $(l:computers/robot)robots$(/l) to place blocks in thin air, without a " +
                                        "reference block.")
                        .crafting(OCItems.ANGEL_UPGRADE))
                .entry("battery_upgrade", "Battery Upgrade", entry -> entry
                        .icon(OCItems.BATTERY_UPGRADE_0)
                        .text("This upgrade increases the internal energy buffer of devices, such as " +
                                "$(l:computers/robot)robots$(/l) and $(l:computers/tablet)tablets$(/l), allowing them to " +
                                "operate longer without having to return to a $(l:power/charger)charger$(/l). Higher tier " +
                                "battery upgrades can store more energy.")
                        .tiers(
                                tier("Tier 1", OCItems.BATTERY_UPGRADE_0, "Stores 10,000 energy, by default."),
                                tier("Tier 2", OCItems.BATTERY_UPGRADE_1, "Stores 15,000 energy, by default."),
                                tier("Tier 3", OCItems.BATTERY_UPGRADE_2, "Stores 20,000 energy, by default.")))
                .entry("card_container", "Card Container", entry -> entry
                        .icon(OCItems.CARD_CONTAINER_0)
                        .text("The card container is a container upgrade for $(l:computers/robot)robots$(/l) allowing " +
                                "cards to be inserted/removed to/from $(l:computers/robot)robots$(/l) on-the-fly. The " +
                                "maximum tier of card that the slot can hold is equal to the tier of the container.")
                        .tiers(
                                tier("Tier 1", OCItems.CARD_CONTAINER_0, "Holds a tier 1 card."),
                                tier("Tier 2", OCItems.CARD_CONTAINER_1, "Holds a card of up to tier 2."),
                                tier("Tier 3", OCItems.CARD_CONTAINER_2, "Holds a card of up to tier 3."))
                        .text("Unlike normal upgrades, the complexity of containers is twice their tier. See " +
                                "$(l:computers/robot)here$(/l) for details on robot complexity."))
                .entry("chunkloader_upgrade", "Chunkloader Upgrade", entry -> entry
                        .spotlight(OCItems.CHUNKLOADER_UPGRADE,
                                "The chunk loader upgrade can be installed in devices (such as " +
                                        "$(l:computers/robot)robots$(/l) and $(l:computers/microcontroller)microcontrollers$(/l)) to " +
                                        "allow them to keep the chunk they are in - as well as the surrounding chunks - loaded. This " +
                                        "consumes energy, however.")
                        .crafting(OCItems.CHUNKLOADER_UPGRADE)
                        .text("The chunk loader can be turned on and off using the component API exposed to the " +
                                "device.$(br2)The upgrade is automatically enabled when the device powers up, and " +
                                "automatically disabled when the device powers down."))
                .entry("crafting_upgrade", "Crafting Upgrade", entry -> entry
                        .spotlight(OCItems.CRAFTING_UPGRADE,
                                "The crafting upgrade allows $(l:computers/robot)robots$(/l) to craft shaped and shapeless " +
                                        "recipes using items in their $(l:upgrades/inventory_upgrade)inventory$(/l). When crafting, " +
                                        "the top-left 3x3 grid in the $(l:computers/robot)robot$(/l)'s " +
                                        "$(l:upgrades/inventory_upgrade)inventory$(/l) is used as the crafting grid. Items have to " +
                                        "be arranged according to the recipe.")
                        .crafting(OCItems.CRAFTING_UPGRADE)
                        .text("Results will be placed back into the $(l:computers/robot)robot$(/l)'s " +
                                "$(l:upgrades/inventory_upgrade)inventory$(/l). As with picking up items, the result will be " +
                                "placed into the selected slot; failing to do so will place the item in the next available " +
                                "empty slot. If no inventory space remains, the result will be dropped into the world."))
                .entry("database_upgrade", "Database Upgrade", entry -> entry
                        .icon(OCItems.DATABASE_UPGRADE_0)
                        .text("The database upgrade can be configured to store a list of item stack representations, which " +
                                "can then be used by other components.")
                        .tiers(
                                tier("Tier 1", OCItems.DATABASE_UPGRADE_0, "Stores 9 entries."),
                                tier("Tier 2", OCItems.DATABASE_UPGRADE_1, "Stores 25 entries."),
                                tier("Tier 3", OCItems.DATABASE_UPGRADE_2, "Stores 81 entries."))
                        .text("This is particularly useful for items that are differentiated purely based on their NBT " +
                                "data, which is not part of the item stack descriptor returned by callbacks.$(br2)To " +
                                "configure a database, open it by right-clicking with the database in hand. Place the stacks " +
                                "you wish to configure it with into the top inventory.")
                        .text("This will store a \"ghost stack\", i.e. no \"real\" items are stored in the " +
                                "database.$(br2)Alternatively the database can be configured automatically using the " +
                                "component API provided by $(l:upgrades/inventory_controller_upgrade)inventory " +
                                "controllers$(/l) and $(l:extensions/geolyzer)geolyzers$(/l)."))
                .entry("experience_upgrade", "Experience Upgrade", entry -> entry
                        .spotlight(OCItems.EXPERIENCE_UPGRADE,
                                "The experience upgrade is a very special upgrade, as it allows " +
                                        "$(l:computers/robot)robots$(/l) and $(l:computers/drone)drones$(/l) to collect experience " +
                                        "by performing various actions, such as digging up ores and killing entities.")
                        .crafting(OCItems.EXPERIENCE_UPGRADE)
                        .text("A single upgrade can store up to 30 levels, providing passive bonuses with each level, " +
                                "including faster harvest speeds and increased energy buffer " +
                                "capacity.$(br2)$(l:computers/robot)Robots$(/l) at level ten and above will get a golden " +
                                "tint, $(l:computers/robot)robots$(/l) at level twenty and above will get a diamond tint.")
                        .text("The actual experience is stored inside the upgrade, meaning if the upgrade is transferred " +
                                "to another device, so is the experience."))
                .entry("generator_upgrade", "Generator Upgrade", entry -> entry
                        .spotlight(OCItems.GENERATOR_UPGRADE,
                                "The generator upgrade allows devices to re-fuel on the go. Currently it only supports solid " +
                                        "fuels, such as coal. It has an internal inventory that can store one item stack of fuel.")
                        .crafting(OCItems.GENERATOR_UPGRADE)
                        .text("Surplus fuel can be removed from the generator using the appropriate component API method. " +
                                "When removing a generator upgrade from a $(l:computers/robot)robot$(/l), its contents will " +
                                "be dropped into the world.")
                        .text("The efficiency of generators is lower than that of usual generators from other mods, " +
                                "meaning it is usually more fuel efficient to power devices using a " +
                                "$(l:power/charger)charger$(/l)."))
                .entry("hover_upgrade", "Hover Upgrade", entry -> entry
                        .icon(OCItems.HOVER_UPGRADE_0)
                        .text("The hover upgrade allows $(l:computers/robot)robots$(/l) to fly much higher above the " +
                                "ground than they normally could. Unlike $(l:computers/drone)drones$(/l), they are by " +
                                "default limited to a flight height of 8. This is usually not a big problem, because they " +
                                "can still move up or along walls.")
                        .tiers(
                                tier("Tier 1", OCItems.HOVER_UPGRADE_0,
                                        "Lets robots fly up to 64 blocks above the ground, by default."),
                                tier("Tier 2", OCItems.HOVER_UPGRADE_1,
                                        "Lets robots fly up to 256 blocks above the ground, by default."))
                        .text("Their general movement rules can be summarized like this:$(br2)$(li)Robots may only move if " +
                                "the start or target position is valid (e.g. to allow building bridges).$(li)The position " +
                                "below a robot is always valid (can always move down).")
                        .text("$(li)Positions up to $(code)flightHeight$() above a solid block are valid (limited " +
                                "flight capabilities).$(li)Any position that has an adjacent block with a solid face towards " +
                                "the position is valid (robots can \"climb\").$(br2)These rules, excluding rule 2 for " +
                                "clarity (can always move down), can be visualized like this:")
                        .image(Constants.resource("textures/gui/manual/robot_movement.png"),
                                "Robot movement rules visualized.")
                        .text("If you don't want to worry about flight height limitations, these upgrades are what you're " +
                                "looking for."))
                .entry("inventory_controller_upgrade", "Inventory Controller Upgrade", entry -> entry
                        .spotlight(OCItems.INVENTORY_CONTROLLER_UPGRADE,
                                "The inventory controller upgrade provides extended inventory interaction to " +
                                        "$(l:computers/robot)robots$(/l) and $(l:computers/drone)drones$(/l). It allows the device " +
                                        "to explicitly target slots in external inventories when dropping or sucking items.")
                        .crafting(OCItems.INVENTORY_CONTROLLER_UPGRADE)
                        .text("It also allows devices to read detailed information about item stacks. Lastly it provides " +
                                "$(l:computers/robot)robots$(/l) with a means to change their equipped tool without external " +
                                "help.$(br2)This upgrade can also be placed in $(l:extensions/adapter)adapters$(/l), where " +
                                "it provides similar inspection methods for inventories adjacent to the " +
                                "$(l:extensions/adapter)adapter$(/l) as it does to the $(l:computers/robot)robot$(/l).")
                        .text("It does not allow the $(l:extensions/adapter)adapter$(/l) to move items into or out of " +
                                "inventories, however. This feature is only available to $(l:computers/robot)robots$(/l) and " +
                                "$(l:computers/drone)drones$(/l).$(br2)See also: $(l:extensions/transposer)Transposers$(/l)"))
                .entry("inventory_upgrade", "Inventory Upgrade", entry -> entry
                        .spotlight(OCItems.INVENTORY_UPGRADE,
                                "The inventory upgrade provides inventory slots to $(l:computers/robot)robots$(/l) and " +
                                        "$(l:computers/drone)drones$(/l). For each inventory upgrade a " +
                                        "$(l:computers/robot)robot$(/l) will gain an addition 16 inventory slots, up to a maximum of " +
                                        "64 slots in total; a $(l:computers/drone)drone$(/l) will gain 4 slots per upgrade, up to a " +
                                        "total of 8 slots.")
                        .crafting(OCItems.INVENTORY_UPGRADE)
                        .text("If no inventory upgrade is installed in a device it will not be able to store or pick up " +
                                "items."))
                .entry("leash_upgrade", "Leash Upgrade", entry -> entry
                        .spotlight(OCItems.LEASH_UPGRADE,
                                "The Leash upgrade allows putting animals on a leash, bound to the entity that hosts the " +
                                        "device the component is used by, for example $(l:computers/drone)drones$(/l).")
                        .crafting(OCItems.LEASH_UPGRADE)
                        .text("Using this upgrade, multiple animals can be leashed at the same time, which makes this " +
                                "quite useful for moving herds."))
                .entry("mfu", "MFU", entry -> entry
                        .spotlight(OCItems.MFU,
                                "This upgrade acts as a remote $(l:extensions/adapter)adapter$(/l). Click while sneaking " +
                                        "onto any side of any block to bind it to a specific position.")
                        .crafting(OCItems.MFU)
                        .text("Then, place it into an adapter nearby (the range is very limited) and it will act as if the " +
                                "adapter was placed right next to the specific side you bound it to!$(br2)Keep in mind that " +
                                "keeping the remote adapter connection active uses energy."))
                .entry("navigation_upgrade", "Navigation Upgrade", entry -> entry
                        .spotlight(OCItems.NAVIGATION_UPGRADE,
                                "The navigation upgrade provides location and orientation information to devices it is " +
                                        "installed in.")
                        .crafting(OCItems.NAVIGATION_UPGRADE)
                        .text("The coordinates the upgrade provides are relative to the center of the map that was used to " +
                                "craft the upgrade, and the functional range is based on the size of that map.$(br2)The map " +
                                "inside a Navigation upgrade can be changed by re-crafting the upgrade with a new map.")
                        .text("The old map will be returned to the player.$(br2)Note that this upgrade is a lot more " +
                                "useful when used in combination with one or more $(l:extensions/waypoint)waypoints$(/l)."))
                .entry("piston_upgrade", "Piston Upgrade", entry -> entry
                        .spotlight(OCItems.PISTON_UPGRADE,
                                "The piston upgrade allows some devices to act very much like a vanilla piston. When " +
                                        "installed, a component with a single method, $(code)push()$(), becomes available. When " +
                                        "called the device will then try to push the block in its forward facing direction.")
                        .crafting(OCItems.PISTON_UPGRADE)
                        .text("For $(l:computers/robot)robots$(/l) and " +
                                "$(l:computers/microcontroller)microcontrollers$(/l), this is the front face; for " +
                                "$(l:computers/tablet)tablets$(/l), it will use the player's facing direction.$(br2)The " +
                                "logic for pushing follows the same rules as vanilla pistons."))
                .entry("sign_upgrade", "Sign I/O Upgrade", entry -> entry
                        .spotlight(OCItems.SIGN_UPGRADE,
                                "This upgrade allows devices to interact with signs in the world. It allows reading the " +
                                        "current message on the sign as well as changing the message on the sign (if permitted).")
                        .crafting(OCItems.SIGN_UPGRADE))
                .entry("solar_generator_upgrade", "Solar Generator Upgrade", entry -> entry
                        .spotlight(OCItems.SOLAR_GENERATOR_UPGRADE,
                                "The solar generator upgrade can be installed in devices such as " +
                                        "$(l:computers/robot)robots$(/l), $(l:computers/drone)drones$(/l) and " +
                                        "$(l:computers/tablet)tablets$(/l) to passively generate energy.")
                        .crafting(OCItems.SOLAR_GENERATOR_UPGRADE)
                        .text("It will only work while the device is exposed to direct sunlight; a device in an enclosed " +
                                "area or an area affected by weather will not generate energy.$(br2)The amount of energy " +
                                "generated is relatively small, but it should be enough to prolong the time needed between " +
                                "$(l:power/charger)recharges$(/l), if not avoid them altogether."))
                .entry("tank_controller_upgrade", "Tank Controller Upgrade", entry -> entry
                        .spotlight(OCItems.TANK_CONTROLLER_UPGRADE,
                                "The tank controller upgrade is to fluid tanks what the " +
                                        "$(l:upgrades/inventory_controller_upgrade)inventory controller upgrade$(/l) is to normal " +
                                        "inventories. It allows devices to query more detailed information about tanks inside and " +
                                        "next to them.")
                        .crafting(OCItems.TANK_CONTROLLER_UPGRADE)
                        .text("This upgrade can also be installed in $(l:extensions/adapter)adapters$(/l), allowing " +
                                "$(l:getting_started/computers)computers$(/l) connected to the " +
                                "$(l:extensions/adapter)adapter$(/l) to query information about the tanks adjacent to the " +
                                "$(l:extensions/adapter)adapter$(/l).$(br2)See also: " +
                                "$(l:extensions/transposer)Transposers$(/l)"))
                .entry("tank_upgrade", "Tank Upgrade", entry -> entry
                        .spotlight(OCItems.TANK_UPGRADE,
                                "The tank upgrade allows devices to store fluids. Each tank can only hold a single type of " +
                                        "fluid, and provides a volume of 16 buckets (16000mB).")
                        .crafting(OCItems.TANK_UPGRADE)
                        .text("$(l:computers/robot)Robots$(/l) and $(l:computers/drone)drones$(/l) can drain liquids from " +
                                "the world and from other fluid tanks, and can fill the fluids back into fluid tanks, and " +
                                "when supported by the fluid, place them back into the world. There is no limit to the " +
                                "number of tanks that can be installed in a device."))
                .entry("tractor_beam_upgrade", "Tractor Beam Upgrade", entry -> entry
                        .spotlight(OCItems.TRACTOR_BEAM_UPGRADE,
                                "The tractor beam upgrade allows devices to pick up items in a three block radius around " +
                                        "them.")
                        .crafting(OCItems.TRACTOR_BEAM_UPGRADE)
                        .text("This can be highly useful when using $(l:computers/robot)robots$(/l) in tree or other " +
                                "farms, or when having them use tools that break multiple blocks around them (such as " +
                                "Tinker's Construct tools). Each operation will try to suck a single item stack in range and " +
                                "consume some energy."))
                .entry("trading_upgrade", "Trading Upgrade", entry -> entry
                        .spotlight(OCItems.TRADING_UPGRADE,
                                "The trading upgrade enables automatic trading with merchants, such as villagers.")
                        .crafting(OCItems.TRADING_UPGRADE)
                        .text("It can be used in agents such as $(l:computers/robot)robots$(/l) and " +
                                "$(l:computers/drone)drones$(/l) and provides capabilities to identify available trades from " +
                                "nearby merchants, retrieve information on individual trade offers, and finally for " +
                                "performing trades."))
                .entry("upgrade_container", "Upgrade Container", entry -> entry
                        .icon(OCItems.UPGRADE_CONTAINER_0)
                        .text("The upgrade container is a container type upgrade for $(l:computers/robot)robots$(/l), that " +
                                "provides a slot in the finished $(l:computers/robot)robots$(/l) into which normal upgrades " +
                                "can be placed. The maximum tier of upgrade that slot can hold is equal to the tier of the " +
                                "container.")
                        .tiers(
                                tier("Tier 1", OCItems.UPGRADE_CONTAINER_0, "Holds a tier 1 upgrade."),
                                tier("Tier 2", OCItems.UPGRADE_CONTAINER_1, "Holds an upgrade of up to tier 2."),
                                tier("Tier 3", OCItems.UPGRADE_CONTAINER_2, "Holds an upgrade of up to tier 3."))
                        .text("Unlike normal upgrades, the complexity of containers is twice their tier. Refer to " +
                                "$(l:computers/robot)robot$(/l) and $(l:assembly/assembler)assembler$(/l) documentation on " +
                                "complexity.")));

        book.category("rack_mountables", "Rack Mountables", category -> category
                .description("Things that go in a rack besides servers.")
                .icon(OCItems.DISK_DRIVE_MOUNTABLE)
                .parent("components")
                .entry("disk_drive_mountable", "Mountable Disk Drive", entry -> entry
                        .spotlight(OCItems.DISK_DRIVE_MOUNTABLE,
                                "This device is functionally equivalent to a regular $(l:io/disk_drive)disk drive$(/l), " +
                                        "except that it is installed in a $(l:computers/rack)rack$(/l).")
                        .crafting(OCItems.DISK_DRIVE_MOUNTABLE))
                .entry("terminal_server", "Terminal Server", entry -> entry
                        .spotlight(OCItems.TERMINAL_SERVER,
                                "Terminal servers provides a virtual $(l:io/screen)screen$(/l) and " +
                                        "$(l:io/keyboard)keyboard$(/l) which can be controlled via $(l:tools/terminal)remote " +
                                        "terminals$(/l). See the $(l:tools/terminal)remote terminal$(/l) manual entry for more " +
                                        "information. Terminal servers must be installed in a $(l:computers/rack)rack$(/l) to " +
                                        "function.")
                        .crafting(OCItems.TERMINAL_SERVER)));
    }
}
