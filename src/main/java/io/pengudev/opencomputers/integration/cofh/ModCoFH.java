package io.pengudev.opencomputers.integration.cofh;

import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * CoFH Core integration (the Thermal series): adapters read and set their blocks' redstone control and read their
 * security.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)

public final class ModCoFH implements ContentIntegration<ModCoFH> {

    private static ModCoFH INSTANCE;

    public static ModCoFH instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModCoFH();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        CoFHComponentDocs.register();
        drivers.add(new DriverRedstoneControl());
        drivers.add(new DriverSecureTile());
    }
}
