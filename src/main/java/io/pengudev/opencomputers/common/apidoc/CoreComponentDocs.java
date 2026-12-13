package io.pengudev.opencomputers.common.apidoc;

import io.pengudev.opencomputers.Constants.ErrorMessage;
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

import java.util.List;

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
                .raises("beep", ErrorMessage.INVALID_BEEP_FREQUENCY, "the frequency is outside 20 to 2000 Hz.")
                .example(
                        "local computer = require(\"component\").computer\n" +
                                "-- What the computer is built from, by address.\n" +
                                "for address, device in pairs(computer.getDeviceInfo()) do\n" +
                                "  print(device.class, device.product)\n" +
                                "end\n" +
                                "computer.beep(440, 0.2)")
                .guide("getting_started/computers", "computers/case"));
        add(COMPUTERS, "eeprom", doc -> doc.from(EEPROM.class)
                .summary("The BIOS chip: holds the code a computer runs when it starts, and a little data, such as " +
                        "which file system to boot from.")
                .raises("set", ErrorMessage.NOT_ENOUGH_SPACE, "the code is longer than getSize().")
                .fails("set", ErrorMessage.READONLY_STORAGE, "the EEPROM was made read only.")
                .fails("setLabel", ErrorMessage.READONLY_STORAGE, "the EEPROM was made read only.")
                .fails("makeReadonly", ErrorMessage.INCORRECT_CHECKSUM,
                        "the checksum isn't getChecksum()'s, a safeguard against locking the wrong EEPROM.")
                .raises("setData", ErrorMessage.NOT_ENOUGH_SPACE, "the data is longer than getDataSize().")
                .fails(null, ErrorMessage.NOT_ENOUGH_ENERGY, "writing, when the computer is out of energy.")
                .example(
                        "local eeprom = require(\"component\").eeprom\n" +
                                "print(eeprom.getLabel(), #eeprom.get() .. \"/\" .. eeprom.getSize() .. \" bytes\")\n" +
                                "-- A BIOS that only beeps, then turns the computer off.\n" +
                                "eeprom.set(\"computer.beep(1000, 0.5) computer.shutdown()\")\n" +
                                "eeprom.setLabel(\"Beeper\")")
                .guide("parts/eeprom"));
        add(COMPUTERS, "filesystem", doc -> doc.from(FileSystemComponent.class)
                .summary("A file system, on a hard disk drive, floppy disk, RAID or in memory ($(code)tmpfs$()). " +
                        "Files are opened as handles, read and written in chunks, and closed. Programs usually " +
                        "use OpenOS's $(code)filesystem$() and $(code)io$() libraries instead.")
                .fails("open", "<path>", "there is no such file to read; the reason is the path.")
                .fails("open", ErrorMessage.TOO_MANY_OPEN_HANDLES, "too many files are open on this file system.")
                .raises("open", ErrorMessage.UNSUPPORTED_MODE, "the mode isn't r, rb, w, wb, a or ab.")
                .fails("read", ErrorMessage.BAD_FILE_DESCRIPTOR, "the handle isn't open on this file system.")
                .fails("write", ErrorMessage.BAD_FILE_DESCRIPTOR,
                        "the handle isn't open on this file system, or not for writing.")
                .fails("seek", ErrorMessage.BAD_FILE_DESCRIPTOR, "the handle isn't open on this file system.")
                .raises("seek", ErrorMessage.INVALID_MODE, "whence isn't set, cur or end.")
                .fails("setLabel", ErrorMessage.DOES_NOT_SUPPORT_LABELING,
                        "the file system can't be labelled, e.g. tmpfs.")
                .fails(null, ErrorMessage.NOT_ENOUGH_ENERGY, "reading or writing, when the computer is out of energy.")
                .example(
                        "local component = require(\"component\")\n" +
                                "-- The file system the computer booted from.\n" +
                                "local fs = component.proxy(require(\"computer\").getBootAddress())\n" +
                                "local handle = fs.open(\"/hello.txt\", \"w\")\n" +
                                "fs.write(handle, \"Hello, world!\")\n" +
                                "fs.close(handle)\n" +
                                "print(fs.size(\"/hello.txt\") .. \" bytes; \" .. fs.spaceUsed() .. \"/\" .. fs.spaceTotal() .. \" used\")")
                .guide("parts/hard_disk_drive", "parts/floppy_disk", "io/raid"));
        add(COMPUTERS, "drive", doc -> doc.from(Drive.class)
                .summary("A hard disk drive or floppy disk in unmanaged mode: raw bytes and sectors, with no file " +
                        "system, for programs that bring their own.")
                .raises(null, ErrorMessage.INVALID_OFFSET,
                        "a sector or byte is outside the drive; both count from 1.")
                .fails("writeSector", ErrorMessage.READONLY_DRIVE, "the drive is read only.")
                .fails("writeByte", ErrorMessage.READONLY_DRIVE, "the drive is read only.")
                .fails("setLabel", ErrorMessage.READONLY_DRIVE, "the drive is read only.")
                .example(
                        "local drive = require(\"component\").drive\n" +
                                "local size = drive.getSectorSize()\n" +
                                "print(math.floor(drive.getCapacity() / size) .. \" sectors of \" .. size .. \" bytes\")\n" +
                                "drive.writeSector(1, \"boot data\")\n" +
                                "-- Sectors always read back at full size.\n" +
                                "print(drive.readSector(1):sub(1, 9))")
                .guide("parts/hard_disk_drive"));
        add(COMPUTERS, "robot", doc -> doc.from(RobotComponent.class)
                .summary("The robot a program runs in: moving, turning, using tools, placing blocks, and handling " +
                        "its inventory and tanks. OpenOS's $(code)robot$() library wraps it.")
                .signal("inventory_changed", "slot", "An inventory slot's contents changed.")
                .fails("move", ErrorMessage.IMPOSSIBLE_MOVE,
                        "something is in the way, or the robot would leave loaded chunks.")
                .fails("move", ErrorMessage.ALREADY_MOVING, "the robot is still moving.")
                .fails(null, ErrorMessage.NOT_ENOUGH_ENERGY,
                        "moving, turning or acting, when the robot is out of energy.")
                .fails("durability", ErrorMessage.NO_TOOL_EQUIPPED, "no tool is equipped.")
                .fails("place", ErrorMessage.NOTHING_SELECTED, "the selected slot is empty.")
                .raises(null, ErrorMessage.INVALID_SLOT, "a slot number is outside the inventory.")
                .raises("drop", ErrorMessage.INVALID_COUNT, "the count is below 0 or above 64.")
                .raises("suck", ErrorMessage.INVALID_COUNT, "the count is below 0 or above 64.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local robot = require(\"robot\") -- OpenOS's library, over this component\n" +
                                "local sides = require(\"sides\")\n" +
                                "for i = 1, 3 do\n" +
                                "  if not robot.forward() then break end\n" +
                                "end\n" +
                                "local ok, reason = component.robot.move(sides.up)\n" +
                                "if not ok then print(\"Can't go up: \" .. reason) end\n" +
                                "component.robot.setLightColor(0x00FF00)")
                .guide("computers/robot"));
        add(COMPUTERS, "drone", doc -> doc.from(DroneComponent.class)
                .summary("The drone a program runs in: flying to positions relative to where it is, its status " +
                        "text and light, and handling its inventory.")
                .signal("hit", "x, y, z[, attacker]", "Something hit the drone, from that direction.")
                .example(
                        "-- In the drone's EEPROM, where component and computer are globals.\n" +
                                "local drone = component.proxy(component.list(\"drone\")())\n" +
                                "drone.setStatusText(\"Flying\")\n" +
                                "drone.move(0, 5, 0) -- five blocks up\n" +
                                "while drone.getOffset() > 0.5 do\n" +
                                "  computer.pullSignal(0.5)\n" +
                                "end\n" +
                                "drone.setStatusText(\"Arrived\")")
                .guide("computers/drone"));
        add(COMPUTERS, "tablet", doc -> doc.from(TabletComponent.class)
                .summary("The tablet a program runs in: which way its holder is looking.")
                .signal("tablet_use", "data", "The holder used the tablet on a block, which an analyzing " +
                        "upgrade described in data.")
                .example(
                        "local tablet = require(\"component\").tablet\n" +
                                "print(\"Pitch \" .. tablet.getPitch() .. \", yaw \" .. tablet.getYaw())")
                .guide("computers/tablet"));
        add(COMPUTERS, "microcontroller", doc -> doc.from(MicrocontrollerBlockEntity.class)
                .summary("A microcontroller, seen from a computer next to it: start and stop it, read its last " +
                        "error, and choose which of its sides pass network messages.")
                .raises("isSideOpen", ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .raises("setSideOpen", ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .example(
                        "-- On a computer next to the microcontroller.\n" +
                                "local mc = require(\"component\").microcontroller\n" +
                                "if not mc.isRunning() then mc.start() end\n" +
                                "os.sleep(1)\n" +
                                "local reason = mc.lastError()\n" +
                                "if reason then print(\"Crashed: \" .. reason) end")
                .guide("computers/microcontroller"));
    }

    private static void io() {
        add(IO, "gpu", doc -> doc.from(GraphicsCard.class)
                .summary("The graphics card: draws text and colours on the screen it's bound to. Its tier decides " +
                        "the largest resolution and colour depth, and how fast it draws; tier 2 and up also have " +
                        "video memory buffers to draw in off screen.")
                .fails(null, ErrorMessage.NO_SCREEN, "drawing on or reading the screen while none is bound.")
                .fails("bind", ErrorMessage.INVALID_ADDRESS, "there is no component with the address.")
                .fails("bind", ErrorMessage.NOT_A_SCREEN, "the component isn't a screen.")
                .raises("setResolution", ErrorMessage.UNSUPPORTED_RESOLUTION,
                        "the size is below 1, or above the screen's or card's maximum.")
                .raises("setViewport", ErrorMessage.UNSUPPORTED_VIEWPORT_SIZE,
                        "the size is below 1 or above the resolution.")
                .raises("setDepth", ErrorMessage.UNSUPPORTED_DEPTH, "the card or screen doesn't support the depth.")
                .raises("getPaletteColor", ErrorMessage.INVALID_PALETTE_INDEX, "the index isn't 0 to 15.")
                .raises("setPaletteColor", ErrorMessage.INVALID_PALETTE_INDEX, "the index isn't 0 to 15.")
                .fails("setActiveBuffer", ErrorMessage.INVALID_BUFFER_INDEX, "there is no buffer with the index.")
                .fails("allocateBuffer", ErrorMessage.NOT_ENOUGH_VIDEO_MEMORY,
                        "the buffer doesn't fit in freeMemory().")
                .fails("freeBuffer", ErrorMessage.NO_BUFFER_AT_INDEX, "there is no buffer with the index.")
                .fails(null, ErrorMessage.NOT_ENOUGH_ENERGY, "drawing, when the computer is out of energy.")
                .example(
                        "local gpu = require(\"component\").gpu\n" +
                                "local w, h = gpu.getResolution()\n" +
                                "gpu.setBackground(0x000000)\n" +
                                "gpu.fill(1, 1, w, h, \" \") -- clear the screen\n" +
                                "gpu.setForeground(0x33FF66)\n" +
                                "gpu.set(2, 2, \"Hello from the GPU\")\n" +
                                "gpu.set(2, 4, \"Downwards\", true) -- vertical")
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
                .example(
                        "local event = require(\"event\")\n" +
                                "local screen = require(\"component\").screen\n" +
                                "screen.setPrecise(false) -- whole characters\n" +
                                "print(\"Click the screen...\")\n" +
                                "local _, address, x, y, button, player = event.pull(\"touch\")\n" +
                                "print(tostring(player) .. \" clicked at \" .. x .. \", \" .. y)")
                .guide("io/screen"));
        add(IO, "keyboard", doc -> doc.from(Keyboard.class)
                .summary("A keyboard attached to a screen. It has no methods: typing sends signals to the " +
                        "computers the screen is connected to.")
                .signal("key_down", "keyboard, char, code[, player]", "A key was pressed; char is the character " +
                        "typed, code the key's code (see OpenOS's $(code)keyboard.keys$()).")
                .signal("key_up", "keyboard, char, code[, player]", "A key was released.")
                .signal("clipboard", "keyboard, text[, player]", "Text was pasted, a line at a time.")
                .example(
                        "local event = require(\"event\")\n" +
                                "local keyboard = require(\"keyboard\")\n" +
                                "print(\"Press keys; Q quits.\")\n" +
                                "while true do\n" +
                                "  local _, _, char, code = event.pull(\"key_down\")\n" +
                                "  if code == keyboard.keys.q then break end\n" +
                                "  print(keyboard.keys[code], char)\n" +
                                "end")
                .guide("io/keyboard"));
        add(IO, "hologram", doc -> doc.from(HologramBlockEntity.class)
                .summary("A hologram projector: sets voxels in a 3D grid above it, in a few colours (more with " +
                        "tier 2), and scales, moves and rotates the projection.")
                .raises("fill", ErrorMessage.INTERVAL_IS_EMPTY, "minY is above maxY.")
                .fails("setRotation", ErrorMessage.NOT_SUPPORTED, "on a tier 1 projector.")
                .fails("setRotationSpeed", ErrorMessage.NOT_SUPPORTED, "on a tier 1 projector.")
                .example(
                        "local holo = require(\"component\").hologram\n" +
                                "holo.clear()\n" +
                                "-- A ring, in the middle of the 48x32x48 projection.\n" +
                                "for angle = 0, 359, 3 do\n" +
                                "  local x = math.floor(24.5 + 16 * math.cos(math.rad(angle)))\n" +
                                "  local z = math.floor(24.5 + 16 * math.sin(math.rad(angle)))\n" +
                                "  holo.set(x, 16, z, 1)\n" +
                                "end")
                .guide("io/hologram"));
        add(IO, "disk_drive", doc -> doc.from("Block", DiskDriveBlockEntity.class)
                .from("Rack", DiskDriveMountable.class)
                .summary("A floppy disk drive: whether a disk is in it, and ejecting it. The disk itself shows up " +
                        "as its own $(l:api:filesystem)filesystem$(/l).")
                .fails("media", ErrorMessage.DRIVE_IS_EMPTY, "there is no disk in the drive.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local drive = component.disk_drive\n" +
                                "if drive.isEmpty() then\n" +
                                "  print(\"No disk\")\n" +
                                "else\n" +
                                "  local disk = component.proxy(drive.media()) -- the disk's file system\n" +
                                "  print(\"Ejecting \" .. (disk.getLabel() or \"an unlabelled disk\"))\n" +
                                "  drive.eject()\n" +
                                "end")
                .guide("io/disk_drive", "rack_mountables/disk_drive_mountable"));
        add(IO, "redstone", doc -> doc.from("Tier 1", RedstoneCard.class)
                .from("Tier 2", AdvancedRedstoneCard.class)
                .summary("Reads and sets redstone signals on the sides of the computer or redstone I/O block. The " +
                        "tier 2 card and the redstone I/O block also do bundled redstone, wireless redstone and " +
                        "redstone links, when the mods for them are installed; methods for what isn't there are " +
                        "hidden.")
                .signal("redstone_changed", "address, side, oldValue, newValue[, color]",
                        "An input changed; color is set for bundled inputs.")
                .raises(null, ErrorMessage.INVALID_SIDE, "a side isn't 0 to 5 (see OpenOS's $(code)sides$()).")
                .raises("setBundledOutput", ErrorMessage.INVALID_COLOR,
                        "a colour isn't 0 to 15 (see OpenOS's $(code)colors$()).")
                .example(
                        "local event = require(\"event\")\n" +
                                "local sides = require(\"sides\")\n" +
                                "local rs = require(\"component\").redstone\n" +
                                "rs.setOutput(sides.north, 15)\n" +
                                "print(\"Input from the south: \" .. rs.getInput(sides.south))\n" +
                                "local _, _, side, old, new = event.pull(\"redstone_changed\")\n" +
                                "print(sides[side] .. \" went from \" .. old .. \" to \" .. new)")
                .guide("cards/redstone_card", "extensions/redstone_io"));
        add(IO, "printer3d", doc -> doc.from(PrinterBlockEntity.class)
                .summary("A 3D printer: describe a print as boxes (shapes) with textures, for its off and on " +
                        "states, then print it from chamelium and ink.")
                .raises("addShape", ErrorMessage.EMPTY_BLOCK, "the box has no volume.")
                .fails("addShape", ErrorMessage.MODEL_TOO_COMPLEX, "there are already getMaxShapeCount() shapes.")
                .fails("commit", ErrorMessage.MODEL_INVALID, "there is nothing to print in the off state.")
                .example(
                        "local printer = require(\"component\").printer3d\n" +
                                "printer.reset()\n" +
                                "printer.setLabel(\"Slab button\")\n" +
                                "printer.addShape(0, 0, 0, 16, 8, 16, \"stone\")        -- off: a slab\n" +
                                "printer.addShape(0, 0, 0, 16, 16, 16, \"stone\", true) -- on: a full block\n" +
                                "printer.setButtonMode(true)\n" +
                                "local ok, reason = printer.commit(1)\n" +
                                "print(ok and \"Printing\" or reason)")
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
                .raises(null, ErrorMessage.DATA_SIZE_LIMIT_EXCEEDED, "the data is longer than getLimit().")
                .fails(null, ErrorMessage.NOT_ENOUGH_ENERGY, "the computer is out of energy.")
                .raises("random", ErrorMessage.INVALID_RANDOM_LENGTH, "the length is outside 1 to 1024.")
                .raises("encrypt", ErrorMessage.EXPECTED_AES_KEY,
                        "the key isn't 16 bytes; the IV must be 16 bytes too.")
                .raises("decrypt", ErrorMessage.EXPECTED_AES_KEY,
                        "the key isn't 16 bytes; the IV must be 16 bytes too.")
                .raises("generateKeyPair", ErrorMessage.INVALID_KEY_LENGTH, "the key length isn't 256 or 384.")
                .raises("deserializeKey", ErrorMessage.INVALID_KEY_TYPE,
                        "the type isn't ec-public or ec-private.")
                .example(
                        "local data = require(\"component\").data\n" +
                                "local text = \"Hello, world!\"\n" +
                                "-- Hashes are binary; base64 makes them printable.\n" +
                                "print(data.encode64(data.sha256(text)))\n" +
                                "print(data.inflate(data.deflate(text)))\n" +
                                "-- Tier 2: AES, with a 16 byte key and IV.\n" +
                                "local key, iv = data.random(16), data.random(16)\n" +
                                "print(data.decrypt(data.encrypt(text, key, iv), key, iv))")
                .guide("cards/data_card"));
        add(CARDS, "debug", doc -> doc.from(DebugCard.class)
                .value("Player", "A player, from getPlayer.", DebugValues.PlayerValue.class)
                .value("World", "A world, from getWorld.", DebugValues.WorldValue.class)
                .value("Test value", "A value for testing how values behave.", DebugCard.TestValue.class)
                .summary("Creative only: reads and changes the world and players directly, and runs commands. " +
                        "For map makers and testing.")
                .raises("getWorld", ErrorMessage.NO_SUCH_WORLD, "there is no world with the id.")
                .fails("connectToBlock", ErrorMessage.NO_NODE_FOUND, "there is no component at the position.")
                .example(
                        "local debug = require(\"component\").debug\n" +
                                "local world = debug.getWorld()\n" +
                                "print(\"Seed: \" .. world.getSeed())\n" +
                                "world.setTime(1000) -- morning\n" +
                                "print(debug.runCommand(\"say Hello from a computer\"))")
                .guide("cards/debug_card"));
        add(CARDS, "internet", doc -> doc.from(InternetCard.class)
                .value("TCP socket", "An open TCP connection, from connect.", InternetCard.TcpSocket.class)
                .value("HTTP request", "A running HTTP request, from request.", InternetCard.HttpRequest.class)
                .summary("HTTP requests and TCP connections to the real internet, as far as the server allows. " +
                        "OpenOS's $(code)internet$() library wraps it.")
                .signal("internet_ready", "address, id", "A connection can be read from.")
                .fails("request", ErrorMessage.INTERNET_UNAVAILABLE, "the server turned the internet off.")
                .fails("request", ErrorMessage.HTTP_UNAVAILABLE, "the server turned HTTP off.")
                .fails("connect", ErrorMessage.TCP_UNAVAILABLE, "the server turned TCP off.")
                .fails(null, ErrorMessage.TOO_MANY_OPEN_CONNECTIONS,
                        "opening one more connection than the server allows.")
                .fails("read", ErrorMessage.CONNECTION_LOST, "the connection closed or failed.")
                .example(
                        "local internet = require(\"component\").internet\n" +
                                "local request, reason = internet.request(\"https://example.com\")\n" +
                                "if not request then error(reason) end\n" +
                                "while not request.finishConnect() do os.sleep(0.1) end\n" +
                                "print(request.response()) -- code, message, headers\n" +
                                "print(request.read(200))\n" +
                                "request.close()")
                .guide("cards/internet_card"));
        add(CARDS, "modem", doc -> doc.from("Network card", NetworkCard.class)
                .from("Wireless tier 1", WirelessNetworkCard.Tier1.class)
                .from("Wireless tier 2", WirelessNetworkCard.Tier2.class)
                .summary("Sends and receives network messages on numbered ports: over cables with a network " +
                        "card, through the air with a wireless one, which has a range. Messages only arrive on " +
                        "open ports.")
                .signal("modem_message", "receiver, sender, port, distance, ...", "A message arrived on an " +
                        "open port; distance is 0 over cables.")
                .fails("open", ErrorMessage.TOO_MANY_OPEN_PORTS, "opening more ports than allowed at once.")
                .raises(null, ErrorMessage.INVALID_PORT, "a port isn't 1 to 65535.")
                .fails(null, ErrorMessage.NOT_ENOUGH_ENERGY, "sending wirelessly, when the computer is out of energy.")
                .example(
                        "local event = require(\"event\")\n" +
                                "local modem = require(\"component\").modem\n" +
                                "modem.open(123)\n" +
                                "modem.broadcast(123, \"ping\")\n" +
                                "local _, _, from, port, distance, message = event.pull(5, \"modem_message\")\n" +
                                "if from then\n" +
                                "  print(from .. \" says \" .. tostring(message) .. \", \" .. distance .. \" blocks away\")\n" +
                                "end")
                .guide("cards/network_card", "cards/wireless_network_card"));
        add(CARDS, "tunnel", doc -> doc.from(LinkedCard.class)
                .summary("A linked card, which talks only to its twin, wherever it is, even in another dimension.")
                .signal("modem_message", "receiver, sender, port, distance, ...", "A message arrived from the " +
                        "twin card; port and distance are 0.")
                .fails("send", ErrorMessage.NOT_ENOUGH_ENERGY, "the computer is out of energy.")
                .example(
                        "local event = require(\"event\")\n" +
                                "local tunnel = require(\"component\").tunnel\n" +
                                "tunnel.send(\"hello\", 42)\n" +
                                "-- On the computer with the twin card:\n" +
                                "local _, _, _, _, _, text, number = event.pull(\"modem_message\")\n" +
                                "print(text, number)")
                .guide("cards/linked_card"));
        add(CARDS, "world_sensor", doc -> doc.from(WorldSensorCard.class)
                .summary("Measures the world around the computer: gravity, the atmosphere and wind, as space mods " +
                        "define them.")
                .example(
                        "local sensor = require(\"component\").world_sensor\n" +
                                "print(\"Gravity: \" .. sensor.getGravity())\n" +
                                "print(\"Breathable: \" .. tostring(sensor.hasBreathableAtmosphere()))\n" +
                                "print(\"Oxygen: \" .. tostring(sensor.isGasPresent(\"oxygen\")))")
                .guide("cards/world_sensor_card"));
    }

    private static void upgrades() {
        add(UPGRADES, "chunkloader", doc -> doc.from(UpgradeChunkloader.class)
                .summary("Keeps the chunk the robot or computer is in loaded, while it's active.")
                .fails("setActive", ErrorMessage.DIMENSION_BLACKLISTED,
                        "turning it on in a dimension the server doesn't allow chunk loading in.")
                .example(
                        "local chunkloader = require(\"component\").chunkloader\n" +
                                "local changed, reason = chunkloader.setActive(true)\n" +
                                "if changed == nil then\n" +
                                "  print(\"Can't load chunks here: \" .. reason)\n" +
                                "end\n" +
                                "print(\"Keeping chunks loaded: \" .. tostring(chunkloader.isActive()))")
                .guide("upgrades/chunkloader_upgrade"));
        add(UPGRADES, "crafting", doc -> doc.from(UpgradeCrafting.class)
                .summary("Lets a robot craft with the top left 3x3 of its inventory as the crafting grid: slots " +
                        "1 to 3, 5 to 7 and 9 to 11. What it crafts goes into the inventory; $(code)craft$() " +
                        "returns $(code)false, 0$() when the grid holds no recipe.")
                .example(
                        "local crafting = require(\"component\").crafting\n" +
                                "-- Lay out the recipe in slots 1-3, 5-7 and 9-11 first.\n" +
                                "local ok, crafted = crafting.craft(4)\n" +
                                "if ok then\n" +
                                "  print(\"Crafted \" .. crafted .. \" items\")\n" +
                                "else\n" +
                                "  print(\"That's not a recipe\")\n" +
                                "end")
                .guide("upgrades/crafting_upgrade"));
        add(UPGRADES, "database", doc -> doc.from(DatabaseUpgrade.class)
                .summary("Stores item descriptions, set up by hand or by inventory controllers and geolyzers, " +
                        "which other components compare items to or configure filters with. Its slots are " +
                        "numbered from 1; $(code)get$() and $(code)computeHash$() return nothing for an empty one.")
                .raises("get", ErrorMessage.INVALID_SLOT, "the slot isn't one of the database's.")
                .raises("computeHash", ErrorMessage.INVALID_SLOT, "the slot isn't one of the database's.")
                .raises("clear", ErrorMessage.INVALID_SLOT, "the slot isn't one of the database's.")
                .raises("copy", ErrorMessage.INVALID_SLOT, "either slot isn't one of its database's.")
                .raises("copy", ErrorMessage.NO_SUCH_COMPONENT, "there's no component with the address.")
                .raises("copy", ErrorMessage.NOT_A_DATABASE, "the component with the address isn't a database.")
                .raises("clone", ErrorMessage.NO_SUCH_COMPONENT, "there's no component with the address.")
                .raises("clone", ErrorMessage.NOT_A_DATABASE, "the component with the address isn't a database.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local sides = require(\"sides\")\n" +
                                "local db = component.database\n" +
                                "-- Remember the item in the first slot of the chest on top.\n" +
                                "component.inventory_controller.store(sides.top, 1, db.address, 1)\n" +
                                "local item = db.get(1)\n" +
                                "print(item and item.label or \"nothing there\")\n" +
                                "-- Find it again later by its hash.\n" +
                                "local hash = db.computeHash(1)\n" +
                                "print(\"Stored in slot \" .. db.indexOf(hash))")
                .guide("upgrades/database_upgrade"));
        add(UPGRADES, "experience", doc -> doc.from(UpgradeExperience.class)
                .summary("Gathers experience as the robot works, which makes it more efficient; feeding it " +
                        "enchanted items or bottles o' enchanting adds more. $(code)level$() has the progress " +
                        "to the next level after the point.")
                .fails("consume", ErrorMessage.MAX_LEVEL, "the upgrade is at its highest level.")
                .fails("consume", ErrorMessage.NO_ITEM, "the selected slot is empty.")
                .fails("consume", ErrorMessage.CANNOT_EXTRACT_EXPERIENCE,
                        "the selected item isn't enchanted or a bottle o' enchanting.")
                .fails("consume", ErrorMessage.CANNOT_CONSUME_ITEM, "the item can't be taken out of the slot.")
                .example(
                        "local experience = require(\"component\").experience\n" +
                                "local robot = require(\"robot\")\n" +
                                "print(\"Level \" .. experience.level())\n" +
                                "-- Feed it every enchanted item in the inventory.\n" +
                                "for slot = 1, robot.inventorySize() do\n" +
                                "  robot.select(slot)\n" +
                                "  while experience.consume() do end\n" +
                                "end\n" +
                                "print(\"Level \" .. experience.level())")
                .guide("upgrades/experience_upgrade"));
        add(UPGRADES, "generator", doc -> doc.from(UpgradeGenerator.class)
                .summary("Burns fuel from the robot's inventory for energy. Fuel is put in its queue from the " +
                        "selected slot, one kind at a time, and burnt an item at a time; $(code)insert$() and " +
                        "$(code)remove$() return $(code)true$() and how many items they moved.")
                .fails("insert", ErrorMessage.SELECTED_SLOT_EMPTY, "there's nothing in the selected slot.")
                .fails("insert", ErrorMessage.NOT_FUEL, "the selected item doesn't burn.")
                .fails("insert", ErrorMessage.DIFFERENT_FUEL_QUEUED, "the queue holds another kind of fuel.")
                .fails("insert", ErrorMessage.QUEUE_FULL, "the queue holds a full stack.")
                .failsWith("insert", "false", "no space in inventory for fuel containers",
                        "the fuel leaves containers behind, like lava buckets, and there's no room for them.")
                .failsWith("remove", "false", "queue is empty", "there's no fuel in the queue.")
                .failsWith("remove", "false",
                        "removing this fuel requires the appropriate container in the selected slot",
                        "the fuel is held in a container, like lava, and the selected slot doesn't have empty " +
                                "ones.")
                .failsWith("remove", "false", "no inventory space available for fuel",
                        "there's no room in the inventory.")
                .example(
                        "local generator = require(\"component\").generator\n" +
                                "local robot = require(\"robot\")\n" +
                                "robot.select(1) -- coal, say\n" +
                                "local ok, reason = generator.insert(16)\n" +
                                "if not ok then\n" +
                                "  print(\"Can't burn that: \" .. tostring(reason))\n" +
                                "end\n" +
                                "print(generator.count() .. \" items left to burn\")")
                .guide("upgrades/generator_upgrade"));
        add(UPGRADES, "inventory_controller", doc -> {
            doc.from("Computer, adapter", UpgradeInventoryController.class)
                    .from("Drone", AgentInventoryController.class)
                    .from("Robot", RobotInventoryController.class)
                    .value("Item stacks", "All the stacks of an inventory, from getAllStacks: call it to iterate, " +
                            "or use count and getAll.", ItemStackArrayValue.class)
                    .summary("Looks into inventories next to it, slot by slot, and, in robots and drones, moves " +
                            "items between them and its own inventory precisely. Sides are relative to robots' " +
                            "facing; slots are numbered from 1.")
                    .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                    .raises("dropIntoSlot", ErrorMessage.NO_INVENTORY, "there's no inventory on the side.")
                    .raises("suckFromSlot", ErrorMessage.NO_INVENTORY, "there's no inventory on the side.")
                    .failsWith("dropIntoSlot", "false", "inventory full/invalid slot",
                            "the slot can't take any of the selected stack.")
                    .failsWith("getItemInventorySize", "0", "no item inventory",
                            "the item in the slot has no inventory of its own.")
                    .failsWith("dropIntoItemInventory", "0", "no item inventory",
                            "the item in the slot has no inventory of its own.")
                    .failsWith("suckFromItemInventory", "0", "no item inventory",
                            "the item in the slot has no inventory of its own.");
            inventoryErrors(doc);
            doc.fails("getStackInInternalSlot", ErrorMessage.NOT_ENABLED_IN_CONFIG,
                    "the server turned off looking into inventories.");
            databaseErrors(doc, "storeInternal", "compareToDatabase");
            doc.example(
                    "local component = require(\"component\")\n" +
                            "local sides = require(\"sides\")\n" +
                            "local ic = component.inventory_controller\n" +
                            "-- List what's in the chest in front.\n" +
                            "local size = ic.getInventorySize(sides.front)\n" +
                            "for slot = 1, size or 0 do\n" +
                            "  local stack = ic.getStackInSlot(sides.front, slot)\n" +
                            "  if stack then\n" +
                            "    print(slot, stack.size .. \"x \" .. stack.label)\n" +
                            "  end\n" +
                            "end\n" +
                            "-- Robots and drones: take what's in its first slot.\n" +
                            "ic.suckFromSlot(sides.front, 1)")
                    .guide("upgrades/inventory_controller_upgrade");
        });
        add(UPGRADES, "tank_controller", doc -> {
            doc.from("Computer, adapter", UpgradeTankController.class)
                    .from("Robot, drone", AgentTankController.class)
                    .summary("Looks into fluid tanks next to it, and, in robots and drones, moves fluids between " +
                            "tank items in the selected slot and the selected tank. Amounts are in millibuckets; " +
                            "$(code)drain$() and $(code)fill$() return $(code)true$() and how much they moved.")
                    .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                    .fails("getFluidInTankInSlot", ErrorMessage.NOT_ENABLED_IN_CONFIG,
                            "the server turned off looking into tanks.")
                    .fails("getFluidInTankInSlot", ErrorMessage.NO_TANK, "the item in the slot holds no fluid.")
                    .fails("getFluidInInternalTank", ErrorMessage.NOT_ENABLED_IN_CONFIG,
                            "the server turned off looking into tanks.")
                    .fails("getFluidInInternalTank", ErrorMessage.NO_TANK, "there's no tank with the index.");
            tankErrors(doc);
            for (String method : List.of("getTankLevelInSlot", "getTankCapacityInSlot", "getFluidInTankInSlot")) {
                doc.raises(method, ErrorMessage.INVALID_SLOT, "the slot isn't one of the inventory's.");
            }
            for (String method : List.of("drain", "fill")) {
                doc.fails(method, ErrorMessage.NO_TANK_SELECTED, "the robot or drone has no tank upgrade selected.");
                doc.fails(method, ErrorMessage.NOTHING_SELECTED, "the selected slot is empty.");
                doc.fails(method, ErrorMessage.NOT_A_FLUID_CONTAINER, "the selected item holds no fluids.");
            }
            doc.fails("drain", ErrorMessage.INCOMPATIBLE_OR_NO_FLUID,
                    "the item is empty, or the tank can't take its fluid.")
                    .fails("fill", ErrorMessage.INCOMPATIBLE_OR_NO_SPACE,
                            "the tank is empty, or the item can't take its fluid.")
                    .example(
                            "local component = require(\"component\")\n" +
                                    "local sides = require(\"sides\")\n" +
                                    "local tc = component.tank_controller\n" +
                                    "-- What the tanks below hold.\n" +
                                    "for tank = 1, tc.getTankCount(sides.bottom) or 0 do\n" +
                                    "  local fluid = tc.getFluidInTank(sides.bottom, tank)\n" +
                                    "  print(tank, fluid.label or \"empty\", (fluid.amount or 0) .. \"/\" .. " +
                                    "fluid.capacity .. \" mB\")\n" +
                                    "end\n" +
                                    "-- Robots: empty the bucket in the selected slot into the selected tank.\n" +
                                    "print(tc.drain(1000))")
                    .guide("upgrades/tank_controller_upgrade");
        });
        add(UPGRADES, "leash", doc -> doc.from(UpgradeLeash.class)
                .summary("Lets a drone lead animals around on leashes, up to 8 at a time.")
                .raises("leash", ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .fails("leash", ErrorMessage.TOO_MANY_LEASHED_ENTITIES, "it already leads 8 animals.")
                .fails("leash", ErrorMessage.NO_UNLEASHED_ENTITY, "there's no animal on the side that can be leashed.")
                .example(
                        "-- A drone's EEPROM: take an animal below it for a walk.\n" +
                                "local drone = component.proxy(component.list(\"drone\")())\n" +
                                "local leash = component.proxy(component.list(\"leash\")())\n" +
                                "if leash.leash(0) then -- 0 is down\n" +
                                "  drone.move(8, 0, 0)\n" +
                                "  while drone.getOffset() > 0.5 do\n" +
                                "    computer.pullSignal(0.5)\n" +
                                "  end\n" +
                                "  leash.unleash()\n" +
                                "end")
                .guide("upgrades/leash_upgrade"));
        add(UPGRADES, "navigation", doc -> doc.from(UpgradeNavigation.class)
                .summary("Where the device is and which way it faces, relative to the center of the map it was " +
                        "made with, and the waypoints in range. Waypoints come as tables with " +
                        "$(code)position$() (relative to the device), $(code)label$(), $(code)redstone$() and " +
                        "$(code)address$().")
                .raises("getPosition", ErrorMessage.INVALID_MAP,
                        "the upgrade's map is gone, e.g. made in another dimension.")
                .raises("getRange", ErrorMessage.INVALID_MAP,
                        "the upgrade's map is gone, e.g. made in another dimension.")
                .fails("getPosition", ErrorMessage.OUT_OF_RANGE, "the device is outside the area of the map.")
                .fails("findWaypoints", ErrorMessage.NOT_ENOUGH_ENERGY, "the device can't pay for searching that far.")
                .example(
                        "local nav = require(\"component\").navigation\n" +
                                "local x, y, z = nav.getPosition()\n" +
                                "if x then\n" +
                                "  print(\"At\", x, y, z, \"facing side\", nav.getFacing())\n" +
                                "else\n" +
                                "  print(\"Off the map: \" .. y)\n" +
                                "end\n" +
                                "for _, waypoint in ipairs(nav.findWaypoints(64)) do\n" +
                                "  print(waypoint.label, table.unpack(waypoint.position))\n" +
                                "end")
                .guide("upgrades/navigation_upgrade", "extensions/waypoint"));
        add(UPGRADES, "piston", doc -> doc.from(UpgradePiston.class)
                .summary("Pushes the block in front of it, like a piston; returns $(code)false$() when there's " +
                        "nothing to push, it can't be moved, or there's not enough energy.")
                .raises("push", ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local sides = require(\"sides\")\n" +
                                "if component.piston.push() then\n" +
                                "  print(\"Pushed the block in front\")\n" +
                                "end\n" +
                                "component.piston.push(sides.top)")
                .guide("upgrades/piston_upgrade"));
        add(UPGRADES, "sign", doc -> doc.from("Computer, adapter", UpgradeSignInAdapter.class)
                .from("Robot, drone", UpgradeSignInRotatable.class)
                .summary("Reads and writes the text of a sign in front of it, or, in adapters, on a side. Lines " +
                        "are separated by $(code)\\n$(); $(code)setValue$() returns the text the sign ends up " +
                        "with.")
                .raises(null, ErrorMessage.INVALID_SIDE, "in adapters: the side isn't 0 to 5.")
                .fails(null, ErrorMessage.NO_SIGN, "there's no sign there.")
                .fails("setValue", ErrorMessage.NOT_ALLOWED,
                        "the sign is protected from the device's owner, e.g. by a claim.")
                .example(
                        "local sign = require(\"component\").sign\n" +
                                "-- In an adapter, give the side first: sign.getValue(sides.north)\n" +
                                "print(sign.getValue())\n" +
                                "sign.setValue(\"Hello\\nfrom a robot\")")
                .guide("upgrades/sign_upgrade"));
        add(UPGRADES, "tractor_beam", doc -> doc.from(UpgradeTractorBeam.class)
                .summary("Picks up items lying around the robot or drone, a stack at a time.")
                .example(
                        "local beam = require(\"component\").tractor_beam\n" +
                                "local stacks = 0\n" +
                                "while beam.suck() do\n" +
                                "  stacks = stacks + 1\n" +
                                "end\n" +
                                "print(\"Picked up \" .. stacks .. \" stacks\")")
                .guide("upgrades/tractor_beam_upgrade"));
        add(UPGRADES, "trading", doc -> doc.from(UpgradeTrading.class)
                .value("Trade", "One trade of a villager or wandering trader, from getTrades.", Trade.class)
                .summary("Trades with villagers and wandering traders nearby. Trading takes the items from, " +
                        "and puts the result in, the robot's or drone's inventory.")
                .failsWith("trade", "false", "trading requires an inventory upgrade to be installed",
                        "the device has no inventory.")
                .failsWith("trade", "false", "trader died", "the trader is gone.")
                .failsWith("trade", "false", "out of range", "the trader moved out of range.")
                .failsWith("trade", "false", "trade has become invalid", "the trader no longer has the trade.")
                .failsWith("trade", "false", "trade is disabled", "the trade is out of stock for now.")
                .failsWith("trade", "false", "not enough inventory space to trade",
                        "there's no room for what the trade gives.")
                .failsWith("trade", "false", "not enough items to trade",
                        "the inventory doesn't hold what the trade costs.")
                .example(
                        "local trading = require(\"component\").trading\n" +
                                "for _, trade in ipairs(trading.getTrades()) do\n" +
                                "  if trade.isEnabled() then\n" +
                                "    local wants = trade.getInput()\n" +
                                "    local gives = trade.getOutput()\n" +
                                "    print(wants.size .. \" \" .. wants.label .. \" -> \" ..\n" +
                                "      gives.size .. \" \" .. gives.label)\n" +
                                "  end\n" +
                                "end")
                .guide("upgrades/trading_upgrade"));
    }

    private static void blocks() {
        add(BLOCKS, "assembler", doc -> doc.from(AssemblerBlockEntity.class)
                .summary("An assembler: start assembling what's in it, and how far along it is. " +
                        "$(code)status$() returns $(code)\"busy\"$() and the progress in percent, or " +
                        "$(code)\"idle\"$() and whether what's in it makes a device; $(code)start$() returns " +
                        "$(code)false$() when it doesn't, or the assembler is busy.")
                .example(
                        "local assembler = require(\"component\").assembler\n" +
                                "local state, valid = assembler.status()\n" +
                                "if state == \"idle\" and not valid then\n" +
                                "  print(\"The parts in it don't make a device\")\n" +
                                "elseif assembler.start() then\n" +
                                "  repeat\n" +
                                "    os.sleep(1)\n" +
                                "    local _, progress = assembler.status()\n" +
                                "    print(math.floor(tonumber(progress) or 100) .. \"%\")\n" +
                                "  until assembler.status() == \"idle\"\n" +
                                "  print(\"Done\")\n" +
                                "end")
                .guide("assembly/assembler"));
        add(BLOCKS, "geolyzer", doc -> doc.from(Geolyzer.class)
                .summary("Scans the hardness of the blocks around it, and analyzes and stores the blocks next to " +
                        "it. A block, and an upgrade for robots, drones and tablets. $(code)scan$() returns " +
                        "hardness with some noise, more the further away, and 0 for air; without a size it " +
                        "scans a column of 64 from 32 below the geolyzer. $(code)analyze$() returns the " +
                        "block's $(code)name$(), $(code)hardness$(), $(code)harvestTool$(), " +
                        "$(code)harvestLevel$(), $(code)color$() and $(code)properties$(). $(code)detect$() " +
                        "returns whether the block is in the way, and what it is: $(code)\"entity\"$(), " +
                        "$(code)\"air\"$(), $(code)\"liquid\"$(), $(code)\"replaceable\"$() or " +
                        "$(code)\"solid\"$().")
                .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .raises("scan", ErrorMessage.VOLUME_TOO_LARGE, "the area holds more than 64 blocks.")
                .raises("scan", ErrorMessage.LOCATION_OUT_OF_BOUNDS, "part of the area is further away than the " +
                        "geolyzer's range.")
                .raises("store", ErrorMessage.INVALID_SLOT, "the slot isn't one of the database's.")
                .fails("analyze", ErrorMessage.NOT_ENABLED_IN_CONFIG, "the server turned off analyzing blocks.")
                .fails("scan", ErrorMessage.NOT_ENOUGH_ENERGY, "the computer can't pay for the scan.")
                .fails("analyze", ErrorMessage.NOT_ENOUGH_ENERGY, "the computer can't pay for the scan.")
                .fails("store", ErrorMessage.NOT_ENOUGH_ENERGY, "the computer can't pay for the scan.")
                .fails("scan", ErrorMessage.SCAN_CANCELED, "another mod, e.g. a claim's, stopped it.")
                .fails("analyze", ErrorMessage.SCAN_CANCELED, "another mod, e.g. a claim's, stopped it.")
                .fails("store", ErrorMessage.NO_ITEM_REPRESENTATION,
                        "the block has no item, e.g. air or fire.")
                .raises("store", ErrorMessage.NO_SUCH_COMPONENT, "there's no component with the address.")
                .raises("store", ErrorMessage.NOT_A_DATABASE, "the component with the address isn't a database.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local sides = require(\"sides\")\n" +
                                "local geolyzer = component.geolyzer\n" +
                                "-- The column 2 blocks east: index 33 is the geolyzer's level.\n" +
                                "local column = geolyzer.scan(2, 0)\n" +
                                "for i = 1, #column do\n" +
                                "  if column[i] > 2 then -- harder than dirt and stone, give or take\n" +
                                "    print(\"Something hard at y offset \" .. (i - 33))\n" +
                                "  end\n" +
                                "end\n" +
                                "local block = geolyzer.analyze(sides.top)\n" +
                                "print(block.name, block.hardness)")
                .guide("extensions/geolyzer"));
        add(BLOCKS, "motion_sensor", doc -> doc.from(MotionSensor.class)
                .summary("Notices living things moving in its sight. Its sensitivity is how far they have to " +
                        "move to be noticed, at least 0.2 blocks.")
                .signal("motion", "address, x, y, z[, name]", "Something moved, at that position relative " +
                        "to the sensor. The name is only there if the server's config gives player names.")
                .example(
                        "local event = require(\"event\")\n" +
                                "local sensor = require(\"component\").motion_sensor\n" +
                                "sensor.setSensitivity(0.5)\n" +
                                "while true do\n" +
                                "  local _, _, x, y, z, name = event.pull(\"motion\")\n" +
                                "  print((name or \"Something\") .. \" moved\", x, y, z)\n" +
                                "end")
                .guide("extensions/motion_sensor"));
        add(BLOCKS, "net_splitter", doc -> doc.from(NetSplitterBlockEntity.class)
                .summary("A net splitter: opens and closes its sides, connecting and separating the networks on " +
                        "them. Sides are tables indexed by side number, 0 to 5; $(code)setSides$() closes sides " +
                        "the table doesn't open.")
                .fails("open", ErrorMessage.INVALID_DIRECTION, "the side isn't 0 to 5.")
                .fails("close", ErrorMessage.INVALID_DIRECTION, "the side isn't 0 to 5.")
                .example(
                        "local splitter = require(\"component\").net_splitter\n" +
                                "local sides = require(\"sides\")\n" +
                                "splitter.open(sides.north)\n" +
                                "splitter.close(sides.south)\n" +
                                "for side, open in pairs(splitter.getSides()) do\n" +
                                "  print(sides[side], open and \"open\" or \"closed\")\n" +
                                "end")
                .guide("networking/net_splitter"));
        add(BLOCKS, "relay", doc -> doc.from(RelayBlockEntity.class)
                .summary("A relay, passing network messages between the networks around it: the range it " +
                        "relays wireless messages with, and whether it repeats them wirelessly. Both need a " +
                        "wireless network card in the relay; the range is capped by the card's.")
                .example(
                        "local relay = require(\"component\").relay\n" +
                                "relay.setStrength(64)\n" +
                                "relay.setRepeater(true)\n" +
                                "print(\"Relaying up to \" .. relay.getStrength() .. \" blocks\")")
                .guide("networking/relay"));
        add(BLOCKS, "robot", doc -> doc.from(RobotBlockEntity.class)
                .summary("A robot, seen from a computer next to it: start and stop it, and its name. Inside the " +
                        "robot, $(l:api:robot)robot$(/l) is the robot itself.")
                .fails("setName", ErrorMessage.IS_RUNNING, "the robot is running; stop it first.")
                .example(
                        "-- On a computer next to the robot.\n" +
                                "local robot = require(\"component\").robot\n" +
                                "if robot.isRunning() then\n" +
                                "  robot.stop()\n" +
                                "end\n" +
                                "robot.setName(\"Miner\")\n" +
                                "robot.start()\n" +
                                "print(robot.getName() .. \" is running: \" .. tostring(robot.isRunning()))")
                .guide("computers/robot"));
        add(BLOCKS, "transposer", doc -> {
            doc.from(Transposer.class)
                    .summary("Moves items and fluids between the inventories and tanks around it, and looks into " +
                            "them. Slots are numbered from 1; $(code)transferFluid$()'s source tank from 0. " +
                            "Transfers return how much they moved.")
                    .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                    .raises("transferItem", ErrorMessage.NO_INVENTORY,
                            "slots are given, and there's no inventory on one of the sides.")
                    .fails("transferItem", ErrorMessage.NO_INVENTORY, "there's no inventory on one of the sides.")
                    .fails("transferItem", ErrorMessage.NOT_ENOUGH_ENERGY, "the computer can't pay for the transfer.")
                    .fails("transferFluid", ErrorMessage.NOT_ENOUGH_ENERGY, "the computer can't pay for the transfer.");
            inventoryErrors(doc);
            tankErrors(doc);
            doc.example(
                    "local component = require(\"component\")\n" +
                            "local sides = require(\"sides\")\n" +
                            "local transposer = component.transposer\n" +
                            "-- Up to a stack from the chest on top into the one below.\n" +
                            "print(\"Moved\", transposer.transferItem(sides.top, sides.bottom))\n" +
                            "-- Slot 1 of the top chest into slot 5 of the one below.\n" +
                            "transposer.transferItem(sides.top, sides.bottom, 64, 1, 5)\n" +
                            "-- A bucket's worth from the tank north into the one south.\n" +
                            "print(transposer.transferFluid(sides.north, sides.south, 1000))")
                    .guide("extensions/transposer");
        });
        add(BLOCKS, "waypoint", doc -> doc.from(WaypointBlockEntity.class)
                .summary("A waypoint: its label, which $(l:api:navigation)navigation upgrades$(/l) see along " +
                        "with its position and the redstone it gets.")
                .example(
                        "local waypoint = require(\"component\").waypoint\n" +
                                "waypoint.setLabel(\"Home\")\n" +
                                "print(waypoint.getLabel())")
                .guide("extensions/waypoint"));
    }

    // ----------------------------------------------------------------------- //

    /** The errors of looking into the inventories on the device's sides, besides invalid sides. */
    private static void inventoryErrors(ComponentDoc.Builder doc) {
        doc.raises(null, ErrorMessage.INVALID_SLOT, "the slot isn't one of the inventory's.");
        for (String method : List.of("getInventorySize", "getSlotStackSize", "getSlotMaxStackSize",
                "compareStacks", "compareStackToDatabase", "areStacksEquivalent", "getStackInSlot",
                "getAllStacks", "getInventoryName", "store")) {
            doc.fails(method, ErrorMessage.NO_INVENTORY, "there's no inventory on the side.");
        }
        for (String method : List.of("getStackInSlot", "getAllStacks", "getInventoryName")) {
            doc.fails(method, ErrorMessage.NOT_ENABLED_IN_CONFIG, "the server turned off looking into inventories.");
        }
        databaseErrors(doc, "store", "compareStackToDatabase");
    }

    /** The errors of looking into the tanks on the device's sides, besides invalid sides. */
    private static void tankErrors(ComponentDoc.Builder doc) {
        for (String method : List.of("getTankLevel", "getTankCapacity", "getFluidInTank")) {
            doc.raises(method, ErrorMessage.INVALID_TANK_INDEX, "the block has no tank with the index.");
        }
        for (String method : List.of("getTankLevel", "getTankCapacity", "getFluidInTank", "getTankCount")) {
            doc.fails(method, ErrorMessage.NO_TANK, "there's no block with tanks on the side.");
        }
        doc.fails("getFluidInTank", ErrorMessage.NOT_ENABLED_IN_CONFIG, "the server turned off looking into tanks.");
    }

    /** The errors of methods taking a database's address. */
    private static void databaseErrors(ComponentDoc.Builder doc, String... methods) {
        for (String method : methods) {
            doc.raises(method, ErrorMessage.NO_SUCH_COMPONENT, "there's no component with the address.");
            doc.raises(method, ErrorMessage.NOT_A_DATABASE, "the component with the address isn't a database.");
        }
    }
}
