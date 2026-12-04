package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.integration.ModIntegration;

/** The manual's blocks that let computers sense and act on the world. */
public final class ExtensionsPages {

    private ExtensionsPages() {}

    public static void define(ManualContentBuilder book) {
        book.category(
                "extensions",
                "Extensions",
                category -> category
                        .description("Blocks that let computers sense and act on the world around them.")
                        .icon(OCBlocks.REDSTONE_IO)
                        .entry(
                                "adapter",
                                "Adapter",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.ADAPTER,
                                                "The adapter allows $(l:getting_started/computers)computers$(/l) to interact with blocks " +
                                                        "from vanilla Minecraft or other mods. Supported blocks adjacent to the adapter will show up " +
                                                        "as components in $(l:getting_started/computers)computers$(/l) connected to the adapter.")
                                        .crafting(OCBlocks.ADAPTER)
                                        .text(
                                                "In addition to this, the adapter provides a slot for a few select upgrades.")
                                        .text(
                                                "For example, the $(l:upgrades/inventory_controller_upgrade)inventory controller " +
                                                        "upgrade$(/l) allows computers to query more information from an inventory adjacent to the " +
                                                        "adapter, similar to when the upgrade is installed in a device (such as a " +
                                                        "$(l:computers/robot)robot$(/l) or $(l:computers/drone)drone$(/l)), and a " +
                                                        "$(l:upgrades/tank_controller_upgrade)tank controller upgrade$(/l) provides similar " +
                                                        "functionality for fluid tanks next to the adapter.")
                                        .text(
                                                "Furthermore, you can insert a bound $(l:upgrades/mfu)MFU$(/l) to interact with blocks a few " +
                                                        "spaces away.")
                                        .text(
                                                "Blocks that store Forge Energy get the methods of $(o)energy_handler$(), such as " +
                                                        "$(o)getEnergyStored$() and $(o)getMaxEnergyStored$(), and item tables of items that " +
                                                        "do have $(o)energy$() and $(o)maxEnergy$().")
                                        .page(
                                                new ManualPage.Text(
                                                        "ComputerCraft peripherals next to the adapter show up as components " +
                                                                "too, named after their peripheral type (e.g. $(o)drive$() or $(o)monitor$()), with the " +
                                                                "same methods as in ComputerCraft. Their events arrive as signals.$(br2)Blocks that are " +
                                                                "OpenComputers components themselves are never shown twice, and ComputerCraft's generic " +
                                                                "inventory and tank peripherals are off unless enabled in the config.",
                                                        null,
                                                        null,
                                                        ModIntegration.COMPUTERCRAFT.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Create's blocks with computer support (gauges, speed " +
                                                                "controllers, sequenced gearshifts, nixie tubes, " +
                                                                "display links, train stations and signals, " +
                                                                "packagers, stock tickers, ...) show up as components " +
                                                                "named like $(o)create_speedometer$(), with the " +
                                                                "methods Create gives ComputerCraft. Their events " +
                                                                "arrive as signals, packages' as their address.",
                                                        null,
                                                        null,
                                                        ModIntegration.CREATE.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "While an adapter is next to one, the block is under " +
                                                                "computer control, as with ComputerCraft. A display " +
                                                                "link placed on an adapter, computer case, rack or " +
                                                                "microcontroller shows the text computers write to " +
                                                                "it ($(o)write$(), then $(o)update$()).",
                                                        null,
                                                        null,
                                                        ModIntegration.CREATE.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to Applied Energistics 2's ME controllers, interfaces and " +
                                                                "pattern providers, the adapter gives access to their " +
                                                                "network: stored items and fluids, CPUs, power, and " +
                                                                "requesting crafting. Interfaces' stocking config, " +
                                                                "pattern providers' patterns and import/export buses' " +
                                                                "config are available too, the buses' by the side of the " +
                                                                "cable they're on.",
                                                        null,
                                                        null,
                                                        ModIntegration.AE2.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "All parts on one cable show up as a single component with " +
                                                                "all of their methods, named after one of them (e.g. " +
                                                                "$(o)me_exportbus$() for a cable with both an import " +
                                                                "and an export bus).",
                                                        null,
                                                        null,
                                                        ModIntegration.AE2.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "ExtendedAE's extended interfaces, pattern providers and buses " +
                                                                "work like Applied Energistics 2's. Its tag and mod buses' " +
                                                                "expressions can be read and set as $(o)me_filter_bus$().",
                                                        null,
                                                        null,
                                                        ModIntegration.EXTENDEDAE.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to GregTech machines, the adapter reads their energy " +
                                                                "($(o)gt_energycontainer$()), their progress and turns " +
                                                                "them on or off ($(o)gt_machine$()), and reads large " +
                                                                "turbines ($(o)gt_turbine$()). Item tables of electric " +
                                                                "items show their charge, and those of data sticks " +
                                                                "their research.",
                                                        null,
                                                        null,
                                                        ModIntegration.GTCEU.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to Forestry bee housings (bee houses, apiaries and " +
                                                                "alvearies), the adapter reads their queen and drone and " +
                                                                "the bee breeding data ($(o)bee_housing$()), and next to " +
                                                                "analyzers, their progress ($(o)forestry_analyzer$()). " +
                                                                "Item tables of bees, trees and butterflies show their " +
                                                                "genome once analyzed, and those of circuit boards " +
                                                                "their circuits.",
                                                        null,
                                                        null,
                                                        ModIntegration.FORESTRY.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to EnderStorage's ender chests and tanks, the adapter " +
                                                                "reads and sets their frequency ($(o)ender_storage$()): " +
                                                                "a number from the three colors' wool indices (0 for " +
                                                                "white to 15 for black), left * 256 + middle * 16 + right. " +
                                                                "$(o)getFrequencyWithColor$() and " +
                                                                "$(o)setFrequencyWithColor$() use the three colors " +
                                                                "directly, as values of the colors API.",
                                                        null,
                                                        null,
                                                        ModIntegration.ENDERSTORAGE.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to Mekanism's machines, multiblock ports and " +
                                                                "transmitters, the adapter gives the same methods Mekanism " +
                                                                "gives ComputerCraft, named after the block, e.g. " +
                                                                "$(o)induction_port$(). $(o)help()$() lists them all.",
                                                        null,
                                                        null,
                                                        ModIntegration.MEKANISM.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to Thermal's machines, dynamos, devices and cells, the adapter " +
                                                                "reads and sets their redstone control ($(o)redstone_control$()) " +
                                                                "and reads their security ($(o)secure_tile$()).",
                                                        null,
                                                        null,
                                                        ModIntegration.COFH.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to Blood Magic's blood altars, the adapter reads their " +
                                                                "blood, tier, crafting progress and rune multipliers " +
                                                                "($(o)blood_altar$()); next to master ritual stones, their " +
                                                                "owner, ritual and its state ($(o)master_ritual_stone$()). " +
                                                                "Item tables of blood orbs show the orb and its owner's " +
                                                                "soul network.",
                                                        null,
                                                        null,
                                                        ModIntegration.BLOODMAGIC.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "Next to Railcraft's steam boilers, the adapter reads their heat and " +
                                                                "fire ($(o)boiler_firebox$()); next to steam turbines, their " +
                                                                "output and rotor ($(o)steam_turbine$()); next to world " +
                                                                "spikes, their type and owner ($(o)world_spike$()). " +
                                                                "Railcraft's crowbars also work as wrenches on this mod's blocks.",
                                                        null,
                                                        null,
                                                        ModIntegration.RAILCRAFT.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        "A TIS-3D serial port module facing an open side of the adapter " +
                                                                "exchanges values with computers through a " +
                                                                "$(o)serial_port$() component: $(o)write$() queues values for " +
                                                                "the module, and $(o)read$() returns values from it once " +
                                                                "$(o)setReading(true)$() was called. TIS-3D's manual " +
                                                                "describes it under serial protocols.",
                                                        null,
                                                        null,
                                                        ModIntegration.TIS3D.getManualFlag())))
                        .entry(
                                "geolyzer",
                                "Geolyzer",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.GEOLYZER,
                                                "The geolyzer can be used by $(l:getting_started/computers)computers$(/l) to scan the " +
                                                        "terrain surrounding the geolyzer for the blocks' approximate hardness.")
                                        .crafting(OCBlocks.GEOLYZER)
                                        .text(
                                                "This can be useful to generate maps of the area to display on $(l:io/hologram)hologram " +
                                                        "projectors$(/l) as well as to detect potentially valuable blocks (ores are usually harder " +
                                                        "than dirt and stone). Geolyzer scan results have a certain amount of noise added; in " +
                                                        "theory, multiple scans can be performed to determine a more accurate reading of a block's " +
                                                        "hardness level.")
                                        .text(
                                                "The geolyzer can also be installed in $(l:computers/robot)robots$(/l) and " +
                                                        "$(l:computers/tablet)tablets$(/l) as an upgrade to allow them to scan their surroundings. " +
                                                        "Performing a scan will consume some energy, though, so using it excessively will drain the " +
                                                        "device's batteries.")
                                        .page(
                                                new ManualPage.Text(
                                                        "Analyzing an AgriCraft crop tells how far it has grown " +
                                                                "($(o)growth$(), 0 to 1) and, under $(o)agricraft$(), its " +
                                                                "plant and stats. Item tables of AgriCraft seeds have the " +
                                                                "same $(o)agricraft$() table.",
                                                        null,
                                                        null,
                                                        ModIntegration.AGRICRAFT.getManualFlag())))
                        .entry(
                                "motion_sensor",
                                "Motion Sensor",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.MOTION_SENSOR,
                                                "The motion sensor allows $(l:getting_started/computers)computers$(/l) to detect movement of " +
                                                        "living entities. If an entity moves faster than a set threshold, a signal will be injected " +
                                                        "into $(l:getting_started/computers)computers$(/l) connected to the motion sensor.")
                                        .crafting(OCBlocks.MOTION_SENSOR)
                                        .text(
                                                "The threshold can be configured using the component API that the motion sensor exposes to " +
                                                        "connected computers.$(br2)Movement is only detected if it happens within a radius of eight " +
                                                        "blocks around the motion sensor, and if there is a direct line of sight from the block to " +
                                                        "the entity that moved."))
                        .entry(
                                "redstone_io",
                                "Redstone I/O",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.REDSTONE_IO,
                                                "The redstone I/O block can be used to remotely read and emit redstone signals. It behaves " +
                                                        "like a $(l:cards/redstone_card)redstone card$(/l) for the block's surroundings: it can read " +
                                                        "and emit analog redstone signals on each of its sides.")
                                        .crafting(OCBlocks.REDSTONE_IO)
                                        .text(
                                                "When providing a side to the methods of the component exposed by this block, the directions " +
                                                        "are the global principal directions of the world. The block's texture features subtle " +
                                                        "indentations corresponding to the numeric value of each side. Another way is to use the " +
                                                        "global values $(#0a6e6e)sides.north$(), $(#0a6e6e)sides.east$() and so on.")
                                        .text(
                                                "Like the $(l:cards/redstone_card)redstone cards$(/l), this block injects a signal into " +
                                                        "connected $(l:getting_started/computers)computers$(/l) when the state of a redstone signal " +
                                                        "changes. This block can also be configured to wake up connected " +
                                                        "$(l:getting_started/computers)computers$(/l) when a certain input strength is exceeded, " +
                                                        "allowing automated booting of $(l:getting_started/computers)computers$(/l).")
                                        .page(
                                                new ManualPage.Text(
                                                        "With More Red, this block also reads and emits bundled redstone through More Red's " +
                                                                "bundled and colored cables, like a tier two $(l:cards/redstone_card)redstone " +
                                                                "card$(/l).",
                                                        null,
                                                        null,
                                                        ModIntegration.MORERED.getManualFlag())))
                        .entry(
                                "transposer",
                                "Transposer",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.TRANSPOSER,
                                                "The transposer bridges the gap between redstone controlled hoppers and " +
                                                        "$(l:computers/robot)robots$(/l), allowing " +
                                                        "$(l:getting_started/computers)computer$(/l)-controlled transferral of items and fluids " +
                                                        "between adjacent blocks.")
                                        .crafting(OCBlocks.TRANSPOSER)
                                        .text(
                                                "$(o)Note that this block has no internal inventory.$()$(br2)Besides moving things around, " +
                                                        "it can also be used to inspect the contents of the adjacent inventories, like an " +
                                                        "$(l:extensions/adapter)adapter$(/l) with an " +
                                                        "$(l:upgrades/inventory_controller_upgrade)inventory controller upgrade$(/l) could, and the " +
                                                        "contents of adjacent tanks, like an adapter with a " +
                                                        "$(l:upgrades/tank_controller_upgrade)tank controller upgrade$(/l) could."))
                        .entry(
                                "waypoint",
                                "Waypoint",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.WAYPOINT,
                                                "The waypoint's use lies not in itself, but in how it can be used. " +
                                                        "$(l:upgrades/navigation_upgrade)Navigation upgrades$(/l) can detect waypoints, so devices " +
                                                        "with a navigation upgrade can use these waypoints to navigate the world.")
                                        .crafting(OCBlocks.WAYPOINT)
                                        .text(
                                                "This is particularly useful for writing easily reusable programs for devices such as " +
                                                        "$(l:computers/robot)robots$(/l) and $(l:computers/drone)drones$(/l).$(br2)Note that the " +
                                                        "actual position reported when queried by a navigation upgrade is $(o)the block in front of " +
                                                        "the waypoint$() (indicated by the particle effects).")
                                        .text(
                                                "This way you can place it next to and above a chest, and can refer to the waypoint's " +
                                                        "position as \"above the chest\", without having to take the waypoint's rotation into " +
                                                        "account in your program.")
                                        .text(
                                                "A waypoint has two properties that can be used when querying it via a navigation upgrade: " +
                                                        "the current level of redstone signal it is receiving, and an editable label. The label is a " +
                                                        "32-character long string that can be edited either via a GUI or via the component exposed " +
                                                        "by the waypoint block.")
                                        .text(
                                                "These two properties can then be used on the device to determine what to do with the " +
                                                        "waypoint. For example, a sorting program can be set to treat all blocks with a high " +
                                                        "redstone signal as inputs and those with a low signal as outputs.")));
    }
}
