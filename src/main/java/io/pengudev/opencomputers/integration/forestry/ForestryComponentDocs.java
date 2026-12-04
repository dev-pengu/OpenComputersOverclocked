package io.pengudev.opencomputers.integration.forestry;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of Forestry's blocks. */
final class ForestryComponentDocs {

    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";

    private ForestryComponentDocs() {}

    static void register() {
        group("forestry", "Forestry", icon("forestry:apiary"));
        add("forestry", "bee_housing", doc -> doc.from(DriverBeeHousing.Environment.class)
                .obtain(ADAPTER + "a bee house, apiary or alveary.")
                .summary("Bee housing: its queen and drone with their genomes, whether they can breed, and the " +
                        "bee species and how they're bred.")
                .guide("extensions/adapter"));
        add("forestry", "forestry_analyzer", doc -> doc.from(DriverAnalyzer.Environment.class)
                .obtain(ADAPTER + "an analyzer.")
                .summary("An analyzer: whether it works, its progress, and what it's analyzing.")
                .guide("extensions/adapter"));
    }
}
