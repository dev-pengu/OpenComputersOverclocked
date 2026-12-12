package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.Constants.ErrorMessage;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of Applied Energistics 2's blocks and parts. */
final class AppEngComponentDocs {

    static final String GROUP = "appeng";
    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";
    private static final String NETWORK = " The block (not the part) also reads the ME network's items, fluids, " +
            "energy and crafting, like $(l:api:me_controller)me_controller$(/l).";

    private AppEngComponentDocs() {}

    static void register() {
        group(GROUP, "Applied Energistics 2", icon("ae2:controller"));
        add(GROUP, "me_controller", doc -> doc.from(DriverController.Environment.class)
                .value("Craftable", "Something the network can craft, from getCraftables: request crafting it.",
                        Craftable.class)
                .value("Crafting status", "A crafting job, from Craftable.request: whether it's done or " +
                        "canceled.", CraftingStatus.class)
                .obtain(ADAPTER + "an ME controller.")
                .summary("An ME network, through its controller: the items and fluids stored in it, its energy, " +
                        "its crafting CPUs, and what it can craft. Filters are tables of fields stacks must have, " +
                        "e.g. $(code){label = \"Stick\"}$(); crafting requests return a status to poll.")
                .fails(null, ErrorMessage.NOT_CONNECTED_TO_NETWORK, "the block isn't on a powered ME network.")
                .raises("store", ErrorMessage.INVALID_SLOT, "the start slot isn't one of the database's.")
                .raises("store", ErrorMessage.NO_SUCH_COMPONENT, "there's no component with the address.")
                .raises("store", ErrorMessage.NOT_A_DATABASE, "the component with the address isn't a database.")
                .fails("request", ErrorMessage.NO_SUCH_CPU, "there's no crafting CPU with the name.")
                .fails("request", ErrorMessage.NO_NETWORK, "the network the craftable came from is gone.")
                .failsWith("isDone", "false", "computing", "the network is still working out how to craft it.")
                .failsWith("isCanceled", "false", "computing", "the network is still working out how to craft it.")
                .failsWith("isDone", "false", "request failed (<why>)", "the request couldn't start, e.g. " +
                        "$(code)missing resources$().")
                .example(
                        "local me = require(\"component\").me_controller\n" +
                                "print((\"Energy: %.0f / %.0f AE\"):format(me.getStoredPower(), me.getMaxStoredPower()))\n" +
                                "-- Craft 64 of the first craftable named \"Stick\".\n" +
                                "local stick = me.getCraftables({label = \"Stick\"})[1]\n" +
                                "if stick then\n" +
                                "  local status = stick.request(64)\n" +
                                "  repeat\n" +
                                "    os.sleep(1)\n" +
                                "    local done, reason = status.isDone()\n" +
                                "    if reason and reason ~= \"computing\" then\n" +
                                "      error(reason)\n" +
                                "    end\n" +
                                "  until done or status.isCanceled()\n" +
                                "end")
                .guide("extensions/adapter"));
        add(GROUP, "me_interface", doc -> doc.from("Block", DriverBlockInterface.Environment.class)
                .from("Part", DriverPartInterface.Environment.class)
                .obtain(ADAPTER + "an ME interface, or one on a cable.")
                .summary("An ME interface: read and set which items it keeps in stock, by slot, from a database." +
                        NETWORK)
                .fails(null, ErrorMessage.NOT_CONNECTED_TO_NETWORK, "the block isn't on a powered ME network.")
                .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .raises(null, ErrorMessage.NO_MATCHING_PART, "on a cable: the cable has no interface on the side.")
                .raises("getInterfaceConfiguration", ErrorMessage.INVALID_SLOT,
                        "the slot isn't one of its config slots.")
                .raises("setInterfaceConfiguration", ErrorMessage.INVALID_SLOT,
                        "the slot isn't one of its config slots.")
                .raises("setInterfaceConfiguration", ErrorMessage.INVALID_DATABASE_ENTRY,
                        "the entry isn't one of the database's.")
                .raises("setInterfaceConfiguration", ErrorMessage.NOT_ALLOWED_IN_SLOT,
                        "the slot can't hold that, e.g. fluids in an item slot.")
                .raises("setInterfaceConfiguration", ErrorMessage.NO_SUCH_COMPONENT,
                        "there's no component with the address.")
                .raises("setInterfaceConfiguration", ErrorMessage.NOT_A_DATABASE,
                        "the component with the address isn't a database.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local db = component.database\n" +
                                "local interface = component.me_interface\n" +
                                "-- Keep 32 of the item in database entry 1 in stock, in the first slot.\n" +
                                "interface.setInterfaceConfiguration(1, db.address, 1, 32)\n" +
                                "print(interface.getInterfaceConfiguration(1).label)\n" +
                                "-- Clear the slot again.\n" +
                                "interface.setInterfaceConfiguration(1)")
                .guide("extensions/adapter", "upgrades/database_upgrade"));
        add(GROUP, "me_pattern_provider", doc -> doc.from("Block", DriverBlockPatternProvider.Environment.class)
                .from("Part", DriverPartPatternProvider.Environment.class)
                .obtain(ADAPTER + "an ME pattern provider, or one on a cable.")
                .summary("An ME pattern provider: the patterns in it, by slot, each with its $(code)inputs$() and " +
                        "$(code)outputs$(). On a cable, give the side the part is on." + NETWORK)
                .fails(null, ErrorMessage.NOT_CONNECTED_TO_NETWORK, "the block isn't on a powered ME network.")
                .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .raises(null, ErrorMessage.NO_MATCHING_PART, "the block has no such part on the side.")
                .example(
                        "local provider = require(\"component\").me_pattern_provider\n" +
                                "for slot, pattern in pairs(provider.getPatterns()) do\n" +
                                "  local output = pattern.outputs[1]\n" +
                                "  print(slot, output and output.label)\n" +
                                "end")
                .guide("extensions/adapter"));
        add(GROUP, "me_exportbus", doc -> doc.from(DriverExportBus.Environment.class)
                .obtain(ADAPTER + "a block with an ME export bus on it.")
                .summary("An ME export bus: read and set what it exports, from a database, and export into a " +
                        "particular slot.")
                .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .raises(null, ErrorMessage.NO_MATCHING_PART, "the block has no such part on the side.")
                .raises("getExportConfiguration", ErrorMessage.INVALID_SLOT, "the slot isn't one of its config slots.")
                .raises("setExportConfiguration", ErrorMessage.INVALID_SLOT, "the slot isn't one of its config slots.")
                .raises("setExportConfiguration", ErrorMessage.INVALID_DATABASE_ENTRY,
                        "the entry isn't one of the database's.")
                .raises("setExportConfiguration", ErrorMessage.NOT_ALLOWED_IN_SLOT,
                        "the slot can't hold that, e.g. fluids in an item slot.")
                .raises("setExportConfiguration", ErrorMessage.NO_SUCH_COMPONENT,
                        "there's no component with the address.")
                .raises("setExportConfiguration", ErrorMessage.NOT_A_DATABASE,
                        "the component with the address isn't a database.")
                .raises("exportIntoSlot", ErrorMessage.INVALID_SLOT, "the slot isn't one of the inventory's.")
                .fails("exportIntoSlot", ErrorMessage.NO_INVENTORY, "there's no inventory in front of the bus.")
                .fails("exportIntoSlot", ErrorMessage.NOT_CONNECTED_TO_NETWORK,
                        "the bus isn't on a powered ME network.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local sides = require(\"sides\")\n" +
                                "local bus = component.me_exportbus\n" +
                                "-- Export the item in database entry 1 through the bus on the north side.\n" +
                                "bus.setExportConfiguration(sides.north, 1, component.database.address, 1)\n" +
                                "bus.exportIntoSlot(sides.north, 5) -- into slot 5 of what it faces")
                .guide("extensions/adapter", "upgrades/database_upgrade"));
        add(GROUP, "me_importbus", doc -> doc.from(DriverImportBus.Environment.class)
                .obtain(ADAPTER + "a block with an ME import bus on it.")
                .summary("An ME import bus: read and set what it imports, from a database.")
                .raises(null, ErrorMessage.INVALID_SIDE, "the side isn't 0 to 5.")
                .raises(null, ErrorMessage.NO_MATCHING_PART, "the block has no such part on the side.")
                .raises("getImportConfiguration", ErrorMessage.INVALID_SLOT, "the slot isn't one of its config slots.")
                .raises("setImportConfiguration", ErrorMessage.INVALID_SLOT, "the slot isn't one of its config slots.")
                .raises("setImportConfiguration", ErrorMessage.INVALID_DATABASE_ENTRY,
                        "the entry isn't one of the database's.")
                .raises("setImportConfiguration", ErrorMessage.NOT_ALLOWED_IN_SLOT,
                        "the slot can't hold that, e.g. fluids in an item slot.")
                .raises("setImportConfiguration", ErrorMessage.NO_SUCH_COMPONENT,
                        "there's no component with the address.")
                .raises("setImportConfiguration", ErrorMessage.NOT_A_DATABASE,
                        "the component with the address isn't a database.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local sides = require(\"sides\")\n" +
                                "local bus = component.me_importbus\n" +
                                "-- Only import the item in database entry 1.\n" +
                                "bus.setImportConfiguration(sides.up, 1, component.database.address, 1)\n" +
                                "print(bus.getImportConfiguration(sides.up, 1).label)")
                .guide("extensions/adapter", "upgrades/database_upgrade"));
    }
}
