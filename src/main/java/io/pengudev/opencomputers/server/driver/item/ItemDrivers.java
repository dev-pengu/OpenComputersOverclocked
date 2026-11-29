package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.module.DriverAPI;
import io.pengudev.opencomputers.server.driver.BlockItemEnvironments;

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
        drivers.add(DriverInternetCard.INSTANCE);
        drivers.add(DriverLinkedCard.INSTANCE);
        drivers.add(DriverMemory.INSTANCE);
        drivers.add(DriverNetworkCard.INSTANCE);
        drivers.add(DriverRedstoneCard.INSTANCE);
        drivers.add(DriverServer.INSTANCE);
        drivers.add(DriverDiskDriveMountable.INSTANCE);
        drivers.add(DriverTerminalServer.INSTANCE);
        drivers.add(DriverComponentBus.INSTANCE);
        drivers.add(DriverTransposer.INSTANCE);
        drivers.add(DriverMotionSensor.INSTANCE);
        drivers.add(DriverDatabaseUpgrade.INSTANCE);
        drivers.add(DriverGeolyzer.INSTANCE);
        drivers.add(DriverDebugCard.INSTANCE);
        drivers.add(DriverWorldSensorCard.INSTANCE);
        drivers.add(DriverWirelessNetworkCard.INSTANCE);
        drivers.add(DriverScreen.INSTANCE);
        drivers.add(DriverKeyboard.INSTANCE);
        drivers.add(DriverTablet.INSTANCE);
        drivers.add(DriverBatteryUpgrade.INSTANCE);
        drivers.add(DriverSolarGeneratorUpgrade.INSTANCE);
        drivers.add(DriverNavigationUpgrade.INSTANCE);
        drivers.add(DriverSignUpgrade.INSTANCE);
        drivers.add(DriverPistonUpgrade.INSTANCE);
        drivers.add(DriverTractorBeamUpgrade.INSTANCE);
        drivers.add(DriverBarcodeReaderUpgrade.INSTANCE);
        drivers.add(DriverChunkloaderUpgrade.INSTANCE);
        drivers.add(DriverInventoryControllerUpgrade.INSTANCE);
        drivers.add(DriverTankControllerUpgrade.INSTANCE);
        drivers.add(DriverMfuUpgrade.INSTANCE);
        drivers.add(DriverContainer.INSTANCE);
        drivers.add(DriverFloppyContainer.INSTANCE);
        drivers.add(DriverInventoryUpgrade.INSTANCE);
        drivers.add(DriverTankUpgrade.INSTANCE);
        DriverAgentUpgrade.ALL.forEach(drivers::add);

        drivers.add(DriverAPU.PROVIDER);
        drivers.add(DriverCPU.PROVIDER);
        drivers.add(DriverDataCard.PROVIDER);
        drivers.add(DriverEEPROM.PROVIDER);
        drivers.add(DriverFileSystem.PROVIDER);
        drivers.add(DriverGraphicsCard.PROVIDER);
        drivers.add(DriverInternetCard.PROVIDER);
        drivers.add(DriverLinkedCard.PROVIDER);
        drivers.add(DriverMemory.PROVIDER);
        drivers.add(DriverNetworkCard.PROVIDER);
        drivers.add(DriverRedstoneCard.PROVIDER);
        drivers.add(DriverServer.PROVIDER);
        drivers.add(DriverDiskDriveMountable.PROVIDER);
        drivers.add(DriverTerminalServer.PROVIDER);
        drivers.add(DriverTransposer.PROVIDER);
        drivers.add(DriverMotionSensor.PROVIDER);
        drivers.add(DriverDatabaseUpgrade.PROVIDER);
        drivers.add(DriverGeolyzer.PROVIDER);
        drivers.add(DriverDebugCard.PROVIDER);
        drivers.add(DriverWorldSensorCard.PROVIDER);
        drivers.add(DriverWirelessNetworkCard.PROVIDER);
        drivers.add(DriverScreen.PROVIDER);
        drivers.add(DriverKeyboard.PROVIDER);
        drivers.add(DriverTablet.PROVIDER);
        drivers.add(DriverBatteryUpgrade.PROVIDER);
        drivers.add(DriverSolarGeneratorUpgrade.PROVIDER);
        drivers.add(DriverNavigationUpgrade.PROVIDER);
        drivers.add(DriverSignUpgrade.PROVIDER);
        drivers.add(DriverPistonUpgrade.PROVIDER);
        drivers.add(DriverTractorBeamUpgrade.PROVIDER);
        drivers.add(DriverBarcodeReaderUpgrade.PROVIDER);
        drivers.add(DriverChunkloaderUpgrade.PROVIDER);
        drivers.add(DriverInventoryControllerUpgrade.PROVIDER);
        drivers.add(DriverTankControllerUpgrade.PROVIDER);
        drivers.add(DriverMfuUpgrade.PROVIDER);
        drivers.add(DriverTankUpgrade.PROVIDER);
        drivers.add(DriverAgentUpgrade.PROVIDER);
        drivers.add(BlockItemEnvironments.INSTANCE);

        drivers.add(DriverServer.CONTAINER_PROVIDER);
        drivers.add(DriverDatabaseUpgrade.CONTAINER_PROVIDER);
    }
}
