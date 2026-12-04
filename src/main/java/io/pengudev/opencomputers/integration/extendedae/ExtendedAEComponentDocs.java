package io.pengudev.opencomputers.integration.extendedae;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of ExtendedAE's parts. */
final class ExtendedAEComponentDocs {

    private ExtendedAEComponentDocs() {}

    static void register() {
        group("extendedae", "ExtendedAE", icon("expatternprovider:tag_storage_bus"));
        add("extendedae", "me_filter_bus", doc -> doc.from(DriverFilterBus.Environment.class)
                .obtain("Place an $(l:extensions/adapter)adapter$(/l) next to a block with ExtendedAE's tag or mod " +
                        "storage, export or import bus on it.")
                .summary("ExtendedAE's tag and mod buses: read and set the tag or mod expression filtering them, " +
                        "on each side of the block.")
                .raises(null, "invalid side", "the side isn't 0 to 5.")
                .raises("getTagFilter", "no tag bus on that side", "the block has no tag bus on the side.")
                .raises("setTagFilter", "no tag bus on that side", "the block has no tag bus on the side.")
                .raises("getModFilter", "no mod bus on that side", "the block has no mod bus on the side.")
                .raises("setModFilter", "no mod bus on that side", "the block has no mod bus on the side.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local sides = require(\"sides\")\n" +
                                "local buses = component.me_filter_bus\n" +
                                "-- Let only ingots through the tag bus on the north side.\n" +
                                "buses.setTagFilter(sides.north, \"forge:ingots/*\")\n" +
                                "print(buses.getTagFilter(sides.north))")
                .guide("extensions/adapter"));
    }
}
