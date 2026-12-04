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
                .guide("extensions/adapter"));
    }
}
