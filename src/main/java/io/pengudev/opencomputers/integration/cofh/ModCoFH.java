package io.pengudev.opencomputers.integration.cofh;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

/**
 * CoFH Core integration (the Thermal series): adapters read and set their blocks' redstone control and read their
 * security.
 */
public final class ModCoFH {

    private ModCoFH() {}

    public static void register(DriverRegistry drivers) {
        CoFHComponentDocs.register();
        drivers.add(new DriverRedstoneControl());
        drivers.add(new DriverSecureTile());
    }
}
