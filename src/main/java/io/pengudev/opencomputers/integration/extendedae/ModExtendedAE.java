package io.pengudev.opencomputers.integration.extendedae;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

/**
 * ExtendedAE integration, on top of the AE2 one: its extended interfaces, pattern providers and buses already work
 * through the AE2 drivers; this adds its tag and mod buses' expressions. Only loaded with ExtendedAE (and AE2)
 * present.
 */
public final class ModExtendedAE {

    private ModExtendedAE() {}

    public static void register(DriverRegistry drivers) {
        ExtendedAEComponentDocs.register();
        drivers.add(new DriverFilterBus());
    }
}
