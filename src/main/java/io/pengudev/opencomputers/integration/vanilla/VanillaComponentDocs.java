package io.pengudev.opencomputers.integration.vanilla;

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
                .summary("A beacon: its pyramid's levels and the effects it gives.")
                .guide("extensions/adapter"));
        add(group, "brewing_stand", doc -> doc.from(DriverBrewingStand.Environment.class)
                .obtain(ADAPTER + "a brewing stand.")
                .summary("A brewing stand: how long its brewing has left.")
                .guide("extensions/adapter"));
        add(group, "command_block", doc -> doc.from(DriverCommandBlock.Environment.class)
                .obtain(ADAPTER + "a command block. Only works where the server allows it.")
                .summary("A command block: read and set its command, and run it.")
                .guide("extensions/adapter"));
        add(group, "comparator", doc -> doc.from(DriverComparator.Environment.class)
                .obtain(ADAPTER + "a redstone comparator.")
                .summary("A redstone comparator: the signal it puts out.")
                .guide("extensions/adapter"));
        add(group, "energy_handler", doc -> doc.from(DriverEnergyHandler.Environment.class)
                .obtain(ADAPTER + "any block storing Forge Energy (FE/RF).")
                .summary("Any block storing energy: how much it holds, and whether it gives or takes energy.")
                .guide("extensions/adapter"));
        add(group, "fluid_handler", doc -> doc.from(DriverFluidHandler.Environment.class)
                .obtain(ADAPTER + "any block with fluid tanks.")
                .summary("Any block with fluid tanks: what's in them, seen from a side.")
                .guide("extensions/adapter"));
        add(group, "fluid_tank", doc -> doc.from(DriverFluidTank.Environment.class)
                .obtain(ADAPTER + "a block that is a single fluid tank.")
                .summary("A single fluid tank: its fluid and capacity.")
                .guide("extensions/adapter"));
        add(group, "furnace", doc -> doc.from(DriverFurnace.Environment.class)
                .obtain(ADAPTER + "a furnace, smoker or blast furnace.")
                .summary("A furnace: how long its fuel burns and how far its smelting is.")
                .guide("extensions/adapter"));
        add(group, "inventory", doc -> doc.from(DriverInventory.Environment.class)
                .obtain(ADAPTER + "any block with an inventory, such as a chest.")
                .summary("Any block with an inventory: its slots and what's in them, comparing them, and moving " +
                        "items between slots. To move items into other inventories, use a " +
                        "$(l:api:transposer)transposer$(/l).")
                .guide("extensions/adapter"));
        add(group, "jukebox", doc -> doc.from(DriverJukebox.Environment.class)
                .obtain(ADAPTER + "a jukebox.")
                .summary("A jukebox: the record in it, playing and stopping it.")
                .guide("extensions/adapter"));
        add(group, "mob_spawner", doc -> doc.from(DriverMobSpawner.Environment.class)
                .obtain(ADAPTER + "a mob spawner.")
                .summary("A mob spawner: what it spawns.")
                .guide("extensions/adapter"));
        add(group, "note_block", doc -> doc.from(DriverNoteBlock.Environment.class)
                .obtain(ADAPTER + "a note block.")
                .summary("A note block: read and set its pitch, and play it.")
                .guide("extensions/adapter"));
    }
}
