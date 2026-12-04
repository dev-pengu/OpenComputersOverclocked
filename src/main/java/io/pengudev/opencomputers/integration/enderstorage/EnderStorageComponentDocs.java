package io.pengudev.opencomputers.integration.enderstorage;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of EnderStorage's blocks. */
public final class EnderStorageComponentDocs {

    private EnderStorageComponentDocs() {}

    public static void register() {
        group("enderstorage", "EnderStorage", icon("enderstorage:ender_chest"));
        add("enderstorage", "ender_storage", doc -> doc.from(DriverFrequencyOwner.Environment.class)
                .obtain("Place an $(l:extensions/adapter)adapter$(/l) next to an ender chest or ender tank.")
                .summary("An ender chest or tank: read and set its frequency, as a number or as its three colours, " +
                        "and its owner.")
                .guide("extensions/adapter"));
    }
}
