package io.pengudev.opencomputers.integration.extendedae;

import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * ExtendedAE integration, on top of the AE2 one: its extended interfaces, pattern providers and buses already work
 * through the AE2 drivers; this adds its tag and mod buses' expressions. Only loaded with ExtendedAE (and AE2)
 * present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModExtendedAE implements ContentIntegration<ModExtendedAE> {

    private static ModExtendedAE INSTANCE;

    public static ModExtendedAE instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModExtendedAE();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        ExtendedAEComponentDocs.register();
        drivers.add(new DriverFilterBus());
    }
}
