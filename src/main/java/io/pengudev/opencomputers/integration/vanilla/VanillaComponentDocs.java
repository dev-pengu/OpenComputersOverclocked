package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.manual.ComponentGroups;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;

/** Docs of the components adapters make of Minecraft's blocks, and of blocks with inventories, tanks or energy. */
final class VanillaComponentDocs {

    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";

    private VanillaComponentDocs() {}

    static void register() {
        String group = ComponentGroups.VANILLA;
        add(group, "beacon", doc -> doc.from(DriverBeacon.Environment.class)
                .obtain(ADAPTER + "a beacon.")
                .summary("A beacon: its pyramid's levels, 0 to 4, and the effects it gives, by name, or nothing " +
                        "when none is chosen.")
                .example(
                        "local beacon = require(\"component\").beacon\n" +
                                "print(\"Levels: \" .. beacon.getLevels())\n" +
                                "print(\"Primary: \" .. (beacon.getPrimaryEffect() or \"none\"))\n" +
                                "print(\"Secondary: \" .. (beacon.getSecondaryEffect() or \"none\"))")
                .guide("extensions/adapter"));
        add(group, "brewing_stand", doc -> doc.from(DriverBrewingStand.Environment.class)
                .obtain(ADAPTER + "a brewing stand.")
                .summary("A brewing stand: how many ticks its brewing has left, 0 when it isn't brewing. A " +
                        "brew takes 400 ticks, 20 seconds.")
                .example(
                        "local stand = require(\"component\").brewing_stand\n" +
                                "while stand.getBrewTime() > 0 do\n" +
                                "  os.sleep(1)\n" +
                                "end\n" +
                                "print(\"The potions are ready\")")
                .guide("extensions/adapter"));
        add(group, "command_block", doc -> doc.from(DriverCommandBlock.Environment.class)
                .obtain(ADAPTER + "a command block. Only works where the server allows it.")
                .summary("A command block: read and set its command, and run it. $(code)executeCommand$() " +
                        "returns how many times the command succeeded, and its output.")
                .fails("executeCommand", ErrorMessage.COMMAND_BLOCKS_DISABLED,
                        "the server has command blocks turned off.")
                .example(
                        "local block = require(\"component\").command_block\n" +
                                "block.setCommand(\"time set day\")\n" +
                                "local successes, output = block.executeCommand()\n" +
                                "print(successes, output)")
                .guide("extensions/adapter"));
        add(group, "comparator", doc -> doc.from(DriverComparator.Environment.class)
                .obtain(ADAPTER + "a redstone comparator.")
                .summary("A redstone comparator: the signal it puts out, 0 to 15. Next to a container that's " +
                        "how full it is.")
                .example(
                        "local comparator = require(\"component\").comparator\n" +
                                "print(\"Output: \" .. comparator.getOutputSignal() .. \"/15\")")
                .guide("extensions/adapter"));
        add(group, "energy_handler", doc -> doc.from(DriverEnergyHandler.Environment.class)
                .obtain(ADAPTER + "any block storing Forge Energy (FE/RF).")
                .summary("Any block storing energy: how much it holds, and whether it gives or takes energy. " +
                        "Without a side, or with one not 0 to 5, it's the block's own storage, or else the one " +
                        "facing the adapter; blocks without storage on a side read 0 and false.")
                .example(
                        "local cell = require(\"component\").energy_handler\n" +
                                "local stored, max = cell.getEnergyStored(), cell.getMaxEnergyStored()\n" +
                                "print((\"%d / %d FE (%.0f%%)\"):format(stored, max, stored / max * 100))")
                .guide("extensions/adapter"));
        add(group, "fluid_handler", doc -> doc.from(DriverFluidHandler.Environment.class)
                .obtain(ADAPTER + "any block with fluid tanks.")
                .summary("Any block with fluid tanks: what's in them, seen from a side. $(code)getTankInfo$() " +
                        "returns a table for each tank, with $(code)amount$(), $(code)capacity$(), and the " +
                        "fluid's $(code)name$() and $(code)label$() when there's any; as separate results, so " +
                        "wrap the call in braces to get a list, and nothing at all when there are no tanks.")
                .example(
                        "local handler = require(\"component\").fluid_handler\n" +
                                "local tanks = {handler.getTankInfo()}\n" +
                                "for i, tank in ipairs(tanks) do\n" +
                                "  print(i, tank.label or \"empty\", tank.amount .. \"/\" .. tank.capacity .. \" mB\")\n" +
                                "end")
                .guide("extensions/adapter"));
        add(group, "fluid_tank", doc -> doc.from(DriverFluidTank.Environment.class)
                .obtain(ADAPTER + "a block that is a single fluid tank.")
                .summary("A single fluid tank: its fluid and capacity, as a table with $(code)amount$(), " +
                        "$(code)capacity$(), and the fluid's $(code)name$() and $(code)label$() when there's any.")
                .example(
                        "local tank = require(\"component\").fluid_tank.getInfo()\n" +
                                "print(tank.label or \"empty\", tank.amount .. \"/\" .. tank.capacity .. \" mB\")")
                .guide("extensions/adapter"));
        add(group, "furnace", doc -> doc.from(DriverFurnace.Environment.class)
                .obtain(ADAPTER + "a furnace, smoker or blast furnace.")
                .summary("A furnace: how long its fuel burns and how far its smelting is, in ticks.")
                .example(
                        "local furnace = require(\"component\").furnace\n" +
                                "if furnace.isBurning() then\n" +
                                "  print(\"Fuel left: \" .. furnace.getBurnTime() .. \" of \" ..\n" +
                                "    furnace.getCurrentItemBurnTime() .. \" ticks\")\n" +
                                "  print(\"Cooking for \" .. furnace.getCookTime() .. \" ticks\")\n" +
                                "else\n" +
                                "  print(\"The furnace is out\")\n" +
                                "end")
                .guide("extensions/adapter"));
        add(group, "inventory", doc -> doc.from(DriverInventory.Environment.class)
                .obtain(ADAPTER + "any block with an inventory, such as a chest.")
                .summary("Any block with an inventory: its slots and what's in them, comparing them, and moving " +
                        "items between slots. Slots are numbered from 1. To move items into other inventories, " +
                        "use a $(l:api:transposer)transposer$(/l).")
                .raises(null, ErrorMessage.SLOT_INDEX_OUT_OF_BOUNDS, "the slot isn't one of the inventory's.")
                .fails(null, ErrorMessage.PERMISSION_DENIED, "the block is protected, e.g. by a claim, or locked.")
                .fails(null, ErrorMessage.INVENTORY_IS_GONE, "the block was removed or no longer has an inventory.")
                .fails("getStackInSlot", ErrorMessage.NOT_ENABLED_IN_CONFIG,
                        "the server turned off looking into inventories.")
                .fails("getAllStacks", ErrorMessage.NOT_ENABLED_IN_CONFIG,
                        "the server turned off looking into inventories.")
                .example(
                        "local chest = require(\"component\").inventory\n" +
                                "print(chest.getInventoryName() .. \", \" .. chest.getInventorySize() .. \" slots\")\n" +
                                "for slot = 1, chest.getInventorySize() do\n" +
                                "  local stack = chest.getStackInSlot(slot)\n" +
                                "  if stack then\n" +
                                "    print(slot, stack.size .. \"x \" .. stack.label)\n" +
                                "  end\n" +
                                "end\n" +
                                "-- Move the first slot's items to the second.\n" +
                                "chest.transferStack(1, 2)")
                .guide("extensions/adapter"));
        add(group, "jukebox", doc -> doc.from(DriverJukebox.Environment.class)
                .obtain(ADAPTER + "a jukebox.")
                .summary("A jukebox: the record in it, playing and stopping it. $(code)getRecord$() and " +
                        "$(code)play$() return nothing when it's empty.")
                .example(
                        "local jukebox = require(\"component\").jukebox\n" +
                                "local record = jukebox.getRecord()\n" +
                                "if record then\n" +
                                "  print(\"Now playing: \" .. record)\n" +
                                "  jukebox.play()\n" +
                                "  os.sleep(30)\n" +
                                "  jukebox.stop()\n" +
                                "end")
                .guide("extensions/adapter"));
        add(group, "mob_spawner", doc -> doc.from(DriverMobSpawner.Environment.class)
                .obtain(ADAPTER + "a mob spawner.")
                .summary("A mob spawner: what it spawns, by name, or nothing when it's empty.")
                .example(
                        "local spawner = require(\"component\").mob_spawner\n" +
                                "print(\"Spawns: \" .. (spawner.getSpawningMobName() or \"nothing\"))")
                .guide("extensions/adapter"));
        add(group, "note_block", doc -> doc.from(DriverNoteBlock.Environment.class)
                .obtain(ADAPTER + "a note block.")
                .summary("A note block: read and set its pitch, 1 to 25, and play it. $(code)trigger$() returns " +
                        "false when a block above it muffles it.")
                .raises("setPitch", ErrorMessage.INVALID_PITCH, "the pitch isn't 1 to 25.")
                .raises("trigger", ErrorMessage.INVALID_PITCH, "the pitch isn't 1 to 25.")
                .fails(null, ErrorMessage.NOTE_BLOCK_IS_GONE, "the note block was removed.")
                .example(
                        "local note = require(\"component\").note_block\n" +
                                "-- A rising scale.\n" +
                                "for _, pitch in ipairs({1, 3, 5, 6, 8, 10, 12, 13}) do\n" +
                                "  note.trigger(pitch)\n" +
                                "  os.sleep(0.25)\n" +
                                "end")
                .guide("extensions/adapter"));
    }
}
