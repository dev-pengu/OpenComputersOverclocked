package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;

import net.minecraft.world.item.DyeColor;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ItemDescriptions {

    private static final Map<String, String> ENGLISH = new LinkedHashMap<>();

    static {
        // Crafting materials.
        add("Adds numbers so you don't have to. It might be better this way.", "alu");
        add("Allows combining three hard drives into one larger file system that can be used by all connected " +
                "computers.", "raid");
        add("Raw material for 3D prints. Do not swallow: may lead to blindness and temporary lack of presence.",
                "chamelium");
        add("Nice and clean. Handy for tinted shapes in 3D prints, or just for having a clean, colored block to " +
                "decorate your fancy base with.",
                Arrays.stream(DyeColor.values())
                        .map(color -> color.getSerializedName() + "_chamelium_block").toArray(String[]::new));
        add("Used to cut clay blocks into circuit board shape. Breaks after one use, which probably makes it the most " +
                "inefficient tool ever.", "cutting_wire");
        add("A small piece of a once radiant diamond. It will never be the same again.", "diamond_chip");
        add("As the name indicates, this is the basic building block for all expansion cards.", "card_base");
        add("Now we're getting somewhere. Can be etched to obtain a printed circuit board.", "circuit_board");
        add("This is the unit that... controls... stuff. You need it to build a CPU. So yeah, totally important.",
                "control_unit");
        add("Primitive medium that can be used to build persistent storage devices.", "disk");
        add("Congratulations, you win one (1) interweb. You can connect to it using an Internet Card. Beware: " +
                "don't feed the trolls.", "interweb");
        add("The chip formerly known as Integrated Circuit. I have no idea why this works with redstone, but it " +
                "does.", "microchip_0", "microchip_1", "microchip_2");
        add("The basic building block for expansion cards and memory and such.", "printed_circuit_board");
        add("Can be hardened in any furnace compatible oven.", "raw_circuit_board");
        add("A basic element in most other computer parts. It's a bit twisted, but it does the job.", "transistor");

        // Tools.
        add("Used to display information about blocks, such as their §faddress§7 and §fcomponent name§7.\n" +
                "Also displays the error that caused a computer to crash if it did not shut down normally.",
                "analyzer");
        add("Can be used to output debug information on OC's internal network grid. Only use if so instructed by " +
                "a dev.", "debugger");
        add("A handheld guide to everything about the mod's blocks and items. Sneak and use it on a block to " +
                "read about that block.", "data_pad");
        add("A hybrid of Screwdriver and Wrench, this tool is easy to learn, but hard to master.", "wrench");

        // Processors and memory.
        add("An essential component of all computers. The clock rate is a bit unreliable, but what do you expect " +
                "when it runs on a pocket sundial?", "cpu0", "cpu1", "cpu2");
        add("This is a CPU with an integrated GPU (or IGP), when you just need that extra card slot.",
                "apu0", "apu1", "apu2");
        add("This expansion allows servers to communicate with more components at the same time, similar to how " +
                "CPUs do.", "component_bus_0", "component_bus_1", "component_bus_2", "component_bus_3");
        add("Required to get computers to run. The more you have, the more complex the programs you can run.",
                "memory_0", "memory_1", "memory_2", "memory_3", "memory_4", "memory_5");
        add("Small, programmable storage that contains the BIOS computers use to boot.", "eeprom");

        // Cards.
        add("Provides a couple of advanced algorithms such as hashing and deflate/inflate.", "data_card_0");
        add("Provides a couple of advanced algorithms such as hashing, AES encryption and deflate/inflate.",
                "data_card_1");
        add("Provides a couple of advanced algorithms such as hashing, AES encryption, elliptic curve " +
                "cryptography and deflate/inflate.", "data_card_2");
        add("Creative mode item, allows manipulating the world to make testing easier. Use at your own peril.",
                "debug_card");
        add("Used to change what's displayed on screens.", "graphics_card_0", "graphics_card_1", "graphics_card_2");
        add("This card allows making HTTP requests and using real TCP sockets.", "internet_card");
        add("These are crafted in pairs, and can only communicate with their partner card. However, they can " +
                "communicate across any distance, and even across dimensions. The energy required to send a " +
                "message is fairly high, though.", "linked_card");
        add("Allows distant computers connected by other blocks (such as cable) to communicate by sending " +
                "messages to each other.", "network_card");
        add("Allows reading and emitting redstone signals around the computer or robot.",
                "redstone_card_0", "redstone_card_1");
        add("Allows wireless sending of network messages in addition to normal ones. You can adjust the " +
                "§fsignal strength§7 to control how far messages are sent. Higher signal strength results in " +
                "higher energy consumption.", "wireless_network_card_0", "wireless_network_card_1");
        add("Allows reading out information about the world, such as its gravity and whether it has a " +
                "breathable atmosphere. Use results at own risk. The manufacturer takes no responsibility for " +
                "bodily or material harm caused by decisions made upon the cards' outputs. We have lawyers. And " +
                "money. Don't even try.", "world_sensor_card");

        // Cases, servers and devices.
        add("This casing is used to build Drones in the assembler. It has room for a small amount of components " +
                "and provides endstone-powered levitation.", "drone_case_0", "drone_case_1", "drone_case_3");
        add("Base component for building microcontrollers. Place it into an assembler to add further components " +
                "and assemble a microcontroller.",
                "microcontroller_case_0", "microcontroller_case_1", "microcontroller_case_3");
        add("Basic case for tablets. Place it into the assembler to add in components and create a tablet " +
                "computer.", "tablet_case_0", "tablet_case_1", "tablet_case_3");
        add("This is a server, there are many like it, but this one can be upgraded with components much like a " +
                "computer case can be. It can be run by inserting it into a server rack.",
                "server_0", "server_1", "server_2", "server_3");
        add("Provides the same functionality as a normal disk drive, but must be installed in a rack.",
                "disk_drive_mountable");
        add("A tablet computer, for fresh Lua on the go. Can be forced to shut down by sneak-activating it.",
                "tablet");
        add("Allows controlling a server remotely, as long as you are in range of it. Acts like a portable screen " +
                "and keyboard. Shift-right-click a server in a server rack to bind the terminal to it.", "terminal");
        add("Backend to which Remote Terminals can be connected to provide remote control. Houses a virtual " +
                "screen and keyboard.", "terminal_server");
        add("Control unit and a bunch of nanomachines for ingestion, if you dare.", "nanomachines");
        add("A highly toxic pseudo-liquid, usually only consumed by certain pirates. May prove to be useful in " +
                "other ways, too, however.", "acid");
        add("Burns furnace fuel for RF while in your inventory, feeding your nanomachines and charging your " +
                "other items. Wireless chargers can fill it, too. Batteries not included; coal is.",
                "pocket_generator");
        add("Jump higher, fall deeper, walk better. This and more, with the new and patented Hover Boots (TM).",
                "hover_boots");

        // Printing.
        add("This tool allows showing a string describing a block's surface, for use in 3D printer shape " +
                "definitions. Totally not texture names, nope. No sir.", "texture_picker");
        add("Used to refill ink in 3D printers. For mysterious reasons it does not have to remain in the printer.",
                "ink_cartridge");
        add("This ink cartridge has been sucked dry. Refill it using dyes. Or throw it away. See if I care.",
                "ink_cartridge_empty");

        // Blocks.
        add("Allows printing blocks of user-defined shapes using Chamelium and Ink Cartridges. Must be configured " +
                "using a computer. Keep away from small children. Because reasons.", "printer");
        add("The Computer Case is the basic building block for computers and houses the computer's §fextension " +
                "cards§7, §fRAM§7 and §fhard disks§7.", "case_0", "case_1", "case_2", "case_3");
        add("Display text, controlled by a Graphics Card in a Case.", "screen_0", "screen_1", "screen_2");
        add("A cheap way of connecting blocks.", "cable");
        add("Provides a point of reference to devices with a navigation upgrade.", "waypoint");
        add("Charges tablets placed in it, and those carried by players next to it, with energy from its network. " +
                "The charge speed depends on the incoming redstone signal: none means no charging, maximum " +
                "strength full speed. Use a wrench to invert that.", "charger");
        add("Allows constructing robots and other devices from a number of different computer parts.", "assembler");
        add("Microcontrollers are computers boiled down to the essentials. They are intended to take care of very " +
                "specific tasks, running only a single program that is provided on the EEPROM built into them.\n" +
                "Can not connect to external components.", "microcontroller");
        add("Stores energy for later use. Can be filled and emptied very quickly.", "capacitor");
        add("A volumetric display that can be controlled by computers to display arbitrary voxel structures.\n" +
                "Resolution: 48x32x48\nMaximum scale: 3x\nColor depth: Monochrome", "hologram_0");
        add("A volumetric display that can be controlled by computers to display arbitrary voxel structures.\n" +
                "Resolution: 48x32x48\nMaximum scale: 4x\nColor depth: Tricolor", "hologram_1");
        add("Separates items into their original components.", "disassembler");
        add("Stores energy for later use. Can be filled and emptied very quickly. Charges when Sheep, Ocelots or " +
                "Cats walk on it.", "carpeted_capacitor");
        add("Creative only. Endlessly supplies Forge Energy (RF) to the blocks around it.", "creative_rf_generator");
        add("Distributes energy among different networks. This is useful for sharing power fed into your system " +
                "from one acceptor among different sub-networks that should remain separate.", "power_distributor");
        add("Accepts Forge Energy (RF) from other mods and supplies it to its network, wherever it is placed. " +
                "Conversion rate:", "power_acceptor");
        add("Allows connecting different networks to each other. Only network messages will be passed along, " +
                "components will not be visible through this. Use this to separate networks while still allowing " +
                "communication using Network Cards, for example.", "relay");
        add("Acts as a dynamic connector. Connectivity of each side can be toggled by hitting it with a wrench. " +
                "Connectivity of all sides can be inverted by applying a redstone signal.", "net_splitter");
        add("Allows the installation of up to four servers or other rack mountables.", "rack");
        add("Allows automated transferral of items and fluids between adjacent inventories and fluid containers.",
                "transposer");
        add("Can detect movement of nearby living beings. Requires clear line-of-sight.", "motion_sensor");
        add("Increase the amount of energy a device can store, allowing it work longer without having to be " +
                "recharged.", "battery_upgrade_0", "battery_upgrade_1", "battery_upgrade_2");
        add("Can be used to generate energy from sunlight on the go. Requires a clear line of sight to the sky " +
                "above the device.", "solar_generator_upgrade");
        add("Can be used to determine the position and orientation of a device. The position is relative to the " +
                "center of the map that was used to craft this upgrade.", "navigation_upgrade");
        add("Allows reading text on and writing text to signs.", "sign_upgrade");
        add("Provides inventory space to robots and drones. Without one of these, they will not be able to store " +
                "items internally.", "inventory_upgrade");
        add("Allows robots and drones to store fluids. Without one of these, they will not be able to store fluids " +
                "internally.", "tank_upgrade");
        add("This is one of those robots. Your trusty steed. It'll even work if you give it some power. Assemble it " +
                "in the assembler from a computer case.", "robot");
        add("This container upgrade allows dynamically installing and removing a card from an assembled device.",
                "card_container_0", "card_container_1", "card_container_2");
        add("This container upgrade allows dynamically installing and removing another upgrade from an assembled " +
                "device.", "upgrade_container_0", "upgrade_container_1", "upgrade_container_2");
        add("Allows adapters to access blocks they are not adjacent to. Sneak-use it on a side of a block to bind " +
                "it there.", "mfu");
        add("Allows robots and drones more control in how they interact with external tanks, and allows them to " +
                "transfer fluids into and out of fluid tank items in their inventory. In adapters, it allows " +
                "inspecting the tanks next to them.", "tank_controller_upgrade");
        add("This upgrade allows robots and drones more control in how it interact with external inventories, " +
                "and allows robots to swap their equipped tool with an item in their inventory. In adapters, it " +
                "allows inspecting the inventories next to them.", "inventory_controller_upgrade");
        add("If a robot moves in a forest and no one is around to see it, does it really move? This upgrade makes " +
                "sure it does. It keeps the chunks around a device loaded, but continually consumes energy while " +
                "active.", "chunkloader_upgrade");
        add("Equips a device with extremely advanced technology, nicknamed the \"Item Magnet\". Allows the device " +
                "to pick up items anywhere within 3 blocks of its location.", "tractor_beam_upgrade");
        add("This upgrade is very pushy. It allows moving blocks, similar to when using a piston. It does not move " +
                "entities, however.", "piston_upgrade");
        add("This upgrade allows storing item stack information for later retrieval and use by other components.",
                "database_upgrade_0", "database_upgrade_1", "database_upgrade_2");
        add("Allows scanning the surrounding area's blocks' hardness. This information can be useful for " +
                "generating holograms of the area or for detecting ores.", "geolyzer");
        add("Allows reading and emitting redstone signals around the block. Can be controlled by any computer the " +
                "block is connected to. This is basically like an external redstone card.", "redstone_io");
        add("Used to control non-component blocks, such as vanilla blocks or blocks from other mods.", "adapter");
        add("Allows reading and writing floppies. Can be installed in robots to allow inserting floppies later on.",
                "disk_drive");
        add("Can be attached to screens to allow typing on them.", "keyboard");
        add("Allows robots to place blocks in thin air, even if there is no point of reference.", "angel_upgrade");
        add("Enables robots to use the top left area of their inventory for crafting objects. Items have to be " +
                "aligned as they would be in a crafting table.", "crafting_upgrade");
        add("This upgrade allows robots to accumulate experience by performing various operations. The more " +
                "experience they have, the more energy they can store, the faster they can harvest blocks and the " +
                "more efficiently they can use tools.", "experience_upgrade");
        add("Can be used to generate energy from fuel on the go. Burns items to generate energy over time, based " +
                "on their fuel value.", "generator_upgrade");
        add("This upgrade allows robots to fly higher above the ground without having to climb walls.",
                "hover_upgrade_0", "hover_upgrade_1");
        add("Allows some devices, such as drones, to bind Isaa- excuse me... *chatter* My apologies. I'm just " +
                "being told this is actually used to put animals on a leash. Multiple animals, even. Odd.",
                "leash_upgrade");
        add("Allows robots and drones to trade with villagers.", "trading_upgrade");
    }

    private ItemDescriptions() {}

    private static void add(String english, String... names) {
        for (String name : names) {
            ENGLISH.put(key(name), english);
        }
    }

    public static String key(String name) {
        return "tooltip." + Constants.MOD_ID + ".description." + name;
    }

    public static Map<String, String> english() {
        return Collections.unmodifiableMap(ENGLISH);
    }
}
