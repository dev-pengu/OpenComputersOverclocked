package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.module.DriverAPI;

/** Registers the drivers for the mod's own items. */
public final class ItemDrivers {

    private ItemDrivers() {}

    public static void register(DriverAPI drivers) {
        drivers.add(DriverAPU.INSTANCE);
        drivers.add(DriverCPU.INSTANCE);
        drivers.add(DriverDataCard.INSTANCE);
        drivers.add(DriverEEPROM.INSTANCE);
        drivers.add(DriverFileSystem.INSTANCE);
        drivers.add(DriverGraphicsCard.INSTANCE);
        drivers.add(DriverMemory.INSTANCE);

        drivers.add(DriverAPU.PROVIDER);
        drivers.add(DriverCPU.PROVIDER);
        drivers.add(DriverDataCard.PROVIDER);
        drivers.add(DriverEEPROM.PROVIDER);
        drivers.add(DriverFileSystem.PROVIDER);
        drivers.add(DriverGraphicsCard.PROVIDER);
        drivers.add(DriverMemory.PROVIDER);
    }
}
