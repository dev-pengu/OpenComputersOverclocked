package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

/**
 * Forestry integration: adapters next to bee housings and analyzers read their bees and the bee breeding data, and
 * item tables show bees', trees' and butterflies' genomes and circuit boards' circuits. Only loaded with Forestry
 * present.
 */
public final class ModForestry {

    private ModForestry() {}

    public static void register(DriverRegistry drivers) {
        ForestryComponentDocs.register();
        drivers.add(new DriverBeeHousing());
        drivers.add(new DriverAnalyzer());
        drivers.add(new ConverterIndividual());
        drivers.add(new ConverterGenetics());
        drivers.add(new ConverterItemStack());
    }
}
