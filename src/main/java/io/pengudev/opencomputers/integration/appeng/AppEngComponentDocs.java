package io.pengudev.opencomputers.integration.appeng;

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
                        "its crafting CPUs, and what it can craft.")
                .guide("extensions/adapter"));
        add(GROUP, "me_interface", doc -> doc.from("Block", DriverBlockInterface.Environment.class)
                .from("Part", DriverPartInterface.Environment.class)
                .obtain(ADAPTER + "an ME interface, or one on a cable.")
                .summary("An ME interface: read and set which items it keeps in stock, by slot, from a database." +
                        NETWORK)
                .guide("extensions/adapter", "upgrades/database_upgrade"));
        add(GROUP, "me_pattern_provider", doc -> doc.from("Block", DriverBlockPatternProvider.Environment.class)
                .from("Part", DriverPartPatternProvider.Environment.class)
                .obtain(ADAPTER + "an ME pattern provider, or one on a cable.")
                .summary("An ME pattern provider: the patterns in it." + NETWORK)
                .guide("extensions/adapter"));
        add(GROUP, "me_exportbus", doc -> doc.from(DriverExportBus.Environment.class)
                .obtain(ADAPTER + "a block with an ME export bus on it.")
                .summary("An ME export bus: read and set what it exports, from a database, and export into a " +
                        "particular slot.")
                .guide("extensions/adapter", "upgrades/database_upgrade"));
        add(GROUP, "me_importbus", doc -> doc.from(DriverImportBus.Environment.class)
                .obtain(ADAPTER + "a block with an ME import bus on it.")
                .summary("An ME import bus: read and set what it imports, from a database.")
                .guide("extensions/adapter", "upgrades/database_upgrade"));
    }
}
