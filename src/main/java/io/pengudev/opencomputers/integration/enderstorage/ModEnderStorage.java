package io.pengudev.opencomputers.integration.enderstorage;

import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** EnderStorage integration: adapters read and set ender chests' and tanks' frequencies. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModEnderStorage implements ContentIntegration<ModEnderStorage> {

    private static ModEnderStorage INSTANCE;

    public static ModEnderStorage instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModEnderStorage();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        EnderStorageComponentDocs.register();
        drivers.add(new DriverFrequencyOwner());
    }
}
