package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Forestry integration: adapters next to bee housings and analyzers read their bees and the bee breeding data, and
 * item tables show bees', trees' and butterflies' genomes and circuit boards' circuits. Only loaded with Forestry
 * present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModForestry implements ContentIntegration<ModForestry> {

    private static ModForestry INSTANCE;

    public static ModForestry instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModForestry();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        ForestryComponentDocs.register();
        drivers.add(new DriverBeeHousing());
        drivers.add(new DriverAnalyzer());
        drivers.add(new ConverterIndividual());
        drivers.add(new ConverterGenetics());
        drivers.add(new ConverterItemStack());
    }
}
