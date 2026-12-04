package io.pengudev.opencomputers.common.apidoc;

import io.pengudev.opencomputers.api.manual.ComponentGroups;
import io.pengudev.opencomputers.api.prefab.ItemStackArrayValue;
import io.pengudev.opencomputers.common.blockentity.AssemblerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.HologramBlockEntity;
import io.pengudev.opencomputers.common.blockentity.MicrocontrollerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.NetSplitterBlockEntity;
import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RobotBlockEntity;
import io.pengudev.opencomputers.common.blockentity.WaypointBlockEntity;
import io.pengudev.opencomputers.server.component.AdvancedRedstoneCard;
import io.pengudev.opencomputers.server.component.AgentInventoryController;
import io.pengudev.opencomputers.server.component.AgentTankController;
import io.pengudev.opencomputers.server.component.DataCard;
import io.pengudev.opencomputers.server.component.DatabaseUpgrade;
import io.pengudev.opencomputers.server.component.DebugCard;
import io.pengudev.opencomputers.server.component.DebugValues;
import io.pengudev.opencomputers.server.component.DiskDriveMountable;
import io.pengudev.opencomputers.server.component.Drive;
import io.pengudev.opencomputers.server.component.DroneComponent;
import io.pengudev.opencomputers.server.component.EEPROM;
import io.pengudev.opencomputers.server.component.FileSystemComponent;
import io.pengudev.opencomputers.server.component.Geolyzer;
import io.pengudev.opencomputers.server.component.InternetCard;
import io.pengudev.opencomputers.server.component.Keyboard;
import io.pengudev.opencomputers.server.component.LinkedCard;
import io.pengudev.opencomputers.server.component.MotionSensor;
import io.pengudev.opencomputers.server.component.NetworkCard;
import io.pengudev.opencomputers.server.component.RedstoneCard;
import io.pengudev.opencomputers.server.component.RobotComponent;
import io.pengudev.opencomputers.server.component.RobotInventoryController;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;
import io.pengudev.opencomputers.server.component.TabletComponent;
import io.pengudev.opencomputers.server.component.Trade;
import io.pengudev.opencomputers.server.component.Transposer;
import io.pengudev.opencomputers.server.component.UpgradeChunkloader;
import io.pengudev.opencomputers.server.component.UpgradeCrafting;
import io.pengudev.opencomputers.server.component.UpgradeExperience;
import io.pengudev.opencomputers.server.component.UpgradeGenerator;
import io.pengudev.opencomputers.server.component.UpgradeInventoryController;
import io.pengudev.opencomputers.server.component.UpgradeLeash;
import io.pengudev.opencomputers.server.component.UpgradeNavigation;
import io.pengudev.opencomputers.server.component.UpgradePiston;
import io.pengudev.opencomputers.server.component.UpgradeSignInAdapter;
import io.pengudev.opencomputers.server.component.UpgradeSignInRotatable;
import io.pengudev.opencomputers.server.component.UpgradeTankController;
import io.pengudev.opencomputers.server.component.UpgradeTractorBeam;
import io.pengudev.opencomputers.server.component.UpgradeTrading;
import io.pengudev.opencomputers.server.component.WirelessNetworkCard;
import io.pengudev.opencomputers.server.component.WorldSensorCard;
import io.pengudev.opencomputers.server.component.gpu.GraphicsCard;
import io.pengudev.opencomputers.server.machine.MachineImpl;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;

/** Docs of Open Computers' own components. */
public final class CoreComponentDocs {

    public static final String COMPUTERS = ComponentGroups.COMPUTERS;
    public static final String IO = ComponentGroups.IO;
    public static final String CARDS = ComponentGroups.CARDS;
    public static final String UPGRADES = ComponentGroups.UPGRADES;
    public static final String BLOCKS = ComponentGroups.BLOCKS;

    private CoreComponentDocs() {}

    public static void register() {
        computers();
        io();
        cards();
        upgrades();
        blocks();
    }

    private static void computers() {
        add(COMPUTERS, "computer", doc -> doc.from(MachineImpl.class)
                .summary("The machine running your program: start and stop it, make it beep, and find out what it " +
                        "is built from. Every computer, server, robot, drone, tablet and microcontroller has one; " +
                        "$(code)computer$() always means the one the program runs on.")
                .signal("component_added", "address, componentType", "A component became available.")
                .signal("component_removed", "address, componentType", "A component went away.")
                .guide("getting_started/computers", "computers/case"));
        add(COMPUTERS, "eeprom", doc -> doc.from(EEPROM.class)
                .summary("The BIOS chip: holds the code a computer runs when it starts, and a little data, such as " +
                        "which file system to boot from.")
                .guide("parts/eeprom"));
        add(COMPUTERS, "filesystem", doc -> doc.from(FileSystemComponent.class)
                .summary("A file system, on a hard disk drive, floppy disk, RAID or in memory ($(code)tmpfs$()). " +
                        "Files are opened as handles, read and written in chunks, and closed. Programs usually " +
                        "use OpenOS's $(code)filesystem$() and $(code)io$() libraries instead.")
                .guide("parts/hard_disk_drive", "parts/floppy_disk", "io/raid"));
        add(COMPUTERS, "drive", doc -> doc.from(Drive.class)
                .summary("A hard disk drive or floppy disk in unmanaged mode: raw bytes and sectors, with no file " +
                        "system, for programs that bring their own.")
                .guide("parts/hard_disk_drive"));
        add(COMPUTERS, "robot", doc -> doc.from(RobotComponent.class)
                .summary("The robot a program runs in: moving, turning, using tools, placing blocks, and handling " +
                        "its inventory and tanks. OpenOS's $(code)robot$() library wraps it.")
                .signal("inventory_changed", "slot", "An inventory slot's contents changed.")
                .guide("computers/robot"));
        add(COMPUTERS, "drone", doc -> doc.from(DroneComponent.class)
                .summary("The drone a program runs in: flying to positions relative to where it is, its status " +
                        "text and light, and handling its inventory.")
                .signal("hit", "x, y, z[, attacker]", "Something hit the drone, from that direction.")
                .guide("computers/drone"));
        add(COMPUTERS, "tablet", doc -> doc.from(TabletComponent.class)
                .summary("The tablet a program runs in: which way its holder is looking.")
                .signal("tablet_use", "data", "The holder used the tablet on a block, which an analyzing " +
                        "upgrade described in data.")
                .guide("computers/tablet"));
        add(COMPUTERS, "microcontroller", doc -> doc.from(MicrocontrollerBlockEntity.class)
                .summary("A microcontroller, seen from a computer next to it: start and stop it, read its last " +
                        "error, and choose which of its sides pass network messages.")
                .guide("computers/microcontroller"));
    }

    private static void io() {
        add(IO, "gpu", doc -> doc.from(GraphicsCard.class)
                .summary("The graphics card: draws text and colours on the screen it's bound to. Its tier decides " +
                        "the largest resolution and colour depth, and how fast it draws; tier 2 and up also have " +
                        "video memory buffers to draw in off screen.")
                .guide("cards/graphics_card", "io/screen"));
        add(IO, "screen", doc -> doc.from(ScreenTextBuffer.class)
                .summary("A screen: turn it on and off, find its keyboards, and choose how touches are reported. " +
                        "What it shows is drawn with a $(l:api:gpu)gpu$(/l).")
                .signal("touch", "screen, x, y, button[, player]", "The screen was clicked.")
                .signal("drag", "screen, x, y, button[, player]", "The mouse moved with a button held.")
                .signal("drop", "screen, x, y, button[, player]", "A mouse button was released.")
                .signal("scroll", "screen, x, y, direction[, player]", "The mouse wheel turned over the screen.")
                .signal("walk", "screen, x, y[, player]", "Something walked on a screen lying flat.")
                .signal("screen_resized", "screen, width, height", "The resolution changed.")
                .guide("io/screen"));
        add(IO, "keyboard", doc -> doc.from(Keyboard.class)
                .summary("A keyboard attached to a screen. It has no methods: typing sends signals to the " +
                        "computers the screen is connected to.")
                .signal("key_down", "keyboard, char, code[, player]", "A key was pressed; char is the character " +
                        "typed, code the key's code (see OpenOS's $(code)keyboard.keys$()).")
                .signal("key_up", "keyboard, char, code[, player]", "A key was released.")
                .signal("clipboard", "keyboard, text[, player]", "Text was pasted, a line at a time.")
                .guide("io/keyboard"));
        add(IO, "hologram", doc -> doc.from(HologramBlockEntity.class)
                .summary("A hologram projector: sets voxels in a 3D grid above it, in a few colours (more with " +
                        "tier 2), and scales, moves and rotates the projection.")
                .guide("io/hologram"));
        add(IO, "disk_drive", doc -> doc.from("Block", DiskDriveBlockEntity.class)
                .from("Rack", DiskDriveMountable.class)
                .summary("A floppy disk drive: whether a disk is in it, and ejecting it. The disk itself shows up " +
                        "as its own $(l:api:filesystem)filesystem$(/l).")
                .guide("io/disk_drive", "rack_mountables/disk_drive_mountable"));
        add(IO, "redstone", doc -> doc.from("Tier 1", RedstoneCard.class)
                .from("Tier 2", AdvancedRedstoneCard.class)
                .summary("Reads and sets redstone signals on the sides of the computer or redstone I/O block. The " +
                        "tier 2 card and the redstone I/O block also do bundled redstone, wireless redstone and " +
                        "redstone links, when the mods for them are installed; methods for what isn't there are " +
                        "hidden.")
                .signal("redstone_changed", "address, side, oldValue, newValue[, color]",
                        "An input changed; color is set for bundled inputs.")
                .guide("cards/redstone_card", "extensions/redstone_io"));
        add(IO, "printer3d", doc -> doc.from(PrinterBlockEntity.class)
                .summary("A 3D printer: describe a print as boxes (shapes) with textures, for its off and on " +
                        "states, then print it from chamelium and ink.")
                .guide("printing/printer", "printing/print"));
    }

    private static void cards() {
        add(CARDS, "data", doc -> doc.from("Tier 1", DataCard.Tier1.class)
                .from("Tier 2", DataCard.Tier2.class)
                .from("Tier 3", DataCard.Tier3.class)
                .value("EC key", "A public or private elliptic curve key, from generateKeyPair or deserializeKey.",
                        DataCard.ECUserdata.class)
                .summary("Data processing: base64, compression and hashes; tier 2 adds encryption and random " +
                        "bytes, tier 3 elliptic curve keys, key exchange and signatures.")
                .guide("cards/data_card"));
        add(CARDS, "debug", doc -> doc.from(DebugCard.class)
                .value("Player", "A player, from getPlayer.", DebugValues.PlayerValue.class)
                .value("World", "A world, from getWorld.", DebugValues.WorldValue.class)
                .value("Test value", "A value for testing how values behave.", DebugCard.TestValue.class)
                .summary("Creative only: reads and changes the world and players directly, and runs commands. " +
                        "For map makers and testing.")
                .guide("cards/debug_card"));
        add(CARDS, "internet", doc -> doc.from(InternetCard.class)
                .value("TCP socket", "An open TCP connection, from connect.", InternetCard.TcpSocket.class)
                .value("HTTP request", "A running HTTP request, from request.", InternetCard.HttpRequest.class)
                .summary("HTTP requests and TCP connections to the real internet, as far as the server allows. " +
                        "OpenOS's $(code)internet$() library wraps it.")
                .signal("internet_ready", "address, id", "A connection can be read from.")
                .guide("cards/internet_card"));
        add(CARDS, "modem", doc -> doc.from("Network card", NetworkCard.class)
                .from("Wireless tier 1", WirelessNetworkCard.Tier1.class)
                .from("Wireless tier 2", WirelessNetworkCard.Tier2.class)
                .summary("Sends and receives network messages on numbered ports: over cables with a network " +
                        "card, through the air with a wireless one, which has a range. Messages only arrive on " +
                        "open ports.")
                .signal("modem_message", "receiver, sender, port, distance, ...", "A message arrived on an " +
                        "open port; distance is 0 over cables.")
                .guide("cards/network_card", "cards/wireless_network_card"));
        add(CARDS, "tunnel", doc -> doc.from(LinkedCard.class)
                .summary("A linked card, which talks only to its twin, wherever it is, even in another dimension.")
                .signal("modem_message", "receiver, sender, port, distance, ...", "A message arrived from the " +
                        "twin card; port and distance are 0.")
                .guide("cards/linked_card"));
        add(CARDS, "world_sensor", doc -> doc.from(WorldSensorCard.class)
                .summary("Measures the world around the computer: gravity, the atmosphere and wind, as space mods " +
                        "define them.")
                .guide("cards/world_sensor_card"));
    }

    private static void upgrades() {
        add(UPGRADES, "chunkloader", doc -> doc.from(UpgradeChunkloader.class)
                .summary("Keeps the chunk the robot or computer is in loaded, while it's active.")
                .guide("upgrades/chunkloader_upgrade"));
        add(UPGRADES, "crafting", doc -> doc.from(UpgradeCrafting.class)
                .summary("Lets a robot craft with the top left 3x3 of its inventory as the crafting grid.")
                .guide("upgrades/crafting_upgrade"));
        add(UPGRADES, "database", doc -> doc.from(DatabaseUpgrade.class)
                .summary("Stores item descriptions, set up by hand or by inventory controllers and geolyzers, " +
                        "which other components compare items to or configure filters with.")
                .guide("upgrades/database_upgrade"));
        add(UPGRADES, "experience", doc -> doc.from(UpgradeExperience.class)
                .summary("Gathers experience as the robot works, which makes it more efficient; feeding it " +
                        "enchanted items adds more.")
                .guide("upgrades/experience_upgrade"));
        add(UPGRADES, "generator", doc -> doc.from(UpgradeGenerator.class)
                .summary("Burns fuel from the robot's inventory for energy.")
                .guide("upgrades/generator_upgrade"));
        add(UPGRADES, "inventory_controller", doc -> doc.from("Computer, adapter", UpgradeInventoryController.class)
                .from("Drone", AgentInventoryController.class)
                .from("Robot", RobotInventoryController.class)
                .value("Item stacks", "All the stacks of an inventory, from getAllStacks: call it to iterate, or " +
                        "use count and getAll.", ItemStackArrayValue.class)
                .summary("Looks into inventories next to it, slot by slot, and, in robots and drones, moves items " +
                        "between them and its own inventory precisely.")
                .guide("upgrades/inventory_controller_upgrade"));
        add(UPGRADES, "tank_controller", doc -> doc.from("Computer, adapter", UpgradeTankController.class)
                .from("Robot, drone", AgentTankController.class)
                .summary("Looks into fluid tanks next to it, and, in robots and drones, moves fluids between them " +
                        "and its own tanks.")
                .guide("upgrades/tank_controller_upgrade"));
        add(UPGRADES, "leash", doc -> doc.from(UpgradeLeash.class)
                .summary("Lets a drone lead animals around on leashes.")
                .guide("upgrades/leash_upgrade"));
        add(UPGRADES, "navigation", doc -> doc.from(UpgradeNavigation.class)
                .summary("Where the device is and which way it faces, relative to the map it was made with, and " +
                        "the waypoints in range.")
                .guide("upgrades/navigation_upgrade", "extensions/waypoint"));
        add(UPGRADES, "piston", doc -> doc.from(UpgradePiston.class)
                .summary("Pushes the block in front of it, like a piston.")
                .guide("upgrades/piston_upgrade"));
        add(UPGRADES, "sign", doc -> doc.from("Computer, adapter", UpgradeSignInAdapter.class)
                .from("Robot, drone", UpgradeSignInRotatable.class)
                .summary("Reads and writes the text of a sign in front of it.")
                .guide("upgrades/sign_upgrade"));
        add(UPGRADES, "tractor_beam", doc -> doc.from(UpgradeTractorBeam.class)
                .summary("Picks up items lying around the robot or drone.")
                .guide("upgrades/tractor_beam_upgrade"));
        add(UPGRADES, "trading", doc -> doc.from(UpgradeTrading.class)
                .value("Trade", "One trade of a villager or wandering trader, from getTrades.", Trade.class)
                .summary("Trades with villagers and wandering traders nearby.")
                .guide("upgrades/trading_upgrade"));
    }

    private static void blocks() {
        add(BLOCKS, "assembler", doc -> doc.from(AssemblerBlockEntity.class)
                .summary("An assembler: start assembling what's in it, and how far along it is.")
                .guide("assembly/assembler"));
        add(BLOCKS, "geolyzer", doc -> doc.from(Geolyzer.class)
                .summary("Scans the hardness of the blocks around it, and analyzes and stores the blocks next to " +
                        "it. A block, and an upgrade for robots, drones and tablets.")
                .guide("extensions/geolyzer"));
        add(BLOCKS, "motion_sensor", doc -> doc.from(MotionSensor.class)
                .summary("Notices living things moving in its sight.")
                .signal("motion", "address, x, y, z[, name]", "Something moved, at that position relative " +
                        "to the sensor.")
                .guide("extensions/motion_sensor"));
        add(BLOCKS, "net_splitter", doc -> doc.from(NetSplitterBlockEntity.class)
                .summary("A net splitter: opens and closes its sides, connecting and separating the networks on " +
                        "them.")
                .guide("networking/net_splitter"));
        add(BLOCKS, "relay", doc -> doc.from(RelayBlockEntity.class)
                .summary("A relay, passing network messages between the networks around it: the range it " +
                        "relays wireless messages with, and whether it repeats them wirelessly.")
                .guide("networking/relay"));
        add(BLOCKS, "robot", doc -> doc.from(RobotBlockEntity.class)
                .summary("A robot, seen from a computer next to it: start and stop it, and its name. Inside the " +
                        "robot, $(l:api:robot)robot$(/l) is the robot itself.")
                .guide("computers/robot"));
        add(BLOCKS, "transposer", doc -> doc.from(Transposer.class)
                .summary("Moves items and fluids between the inventories and tanks around it, and looks into them.")
                .guide("extensions/transposer"));
        add(BLOCKS, "waypoint", doc -> doc.from(WaypointBlockEntity.class)
                .summary("A waypoint: its label, which navigation upgrades see.")
                .guide("extensions/waypoint"));
    }
}
