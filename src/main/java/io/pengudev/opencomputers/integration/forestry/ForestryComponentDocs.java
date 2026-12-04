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
                .summary("Bee housing: its queen and drone with their genomes, whether they can breed, and the bee " +
                        "species and how they're bred. Bees are tables with $(code)displayName$(), $(code)ident$() and, " +
                        "once analyzed, their $(code)active$() and $(code)inactive$() genes; the queen and drone are nil " +
                        "when there's none.")
                .example(
                        "local housing = require(\"component\").bee_housing\n" +
                                "local queen = housing.getQueen()\n" +
                                "if queen then\n" +
                                "  print(\"Queen: \" .. queen.displayName .. \", can breed: \" .. tostring(housing.canBreed()))\n" +
                                "end\n" +
                                "-- How to breed Industrious bees.\n" +
                                "for _, mutation in ipairs(housing.getBeeParents(\"Industrious\")) do\n" +
                                "  print(mutation.allele1.name .. \" + \" .. mutation.allele2.name, mutation.chance .. \"%\")\n" +
                                "end")
                .guide("extensions/adapter"));
        add("forestry", "forestry_analyzer", doc -> doc.from(DriverAnalyzer.Environment.class)
                .obtain(ADAPTER + "an analyzer.")
                .summary("An analyzer: whether it works, its progress, and what it's analyzing.")
                .example(
                        "local analyzer = require(\"component\").forestry_analyzer\n" +
                                "local specimen = analyzer.getIndividualOnDisplay()\n" +
                                "if specimen then\n" +
                                "  print((\"Analyzing %s: %.0f%% left\"):format(specimen.displayName, analyzer.getProgress() * 100))\n" +
                                "end")
                .guide("extensions/adapter"));
    }
}
