package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

/**
 * The drivers for vanilla's blocks, used by adapters, and the converters for its things.
 */
public final class ModVanilla {

    private ModVanilla() {}

    public static void register(DriverRegistry registry) {
        registry.add(new DriverBeacon());
        registry.add(new DriverBrewingStand());
        registry.add(new DriverComparator());
        registry.add(new DriverFurnace());
        registry.add(new DriverMobSpawner());
        registry.add(new DriverNoteBlock());
        registry.add(new DriverJukebox());
        registry.add(new DriverCommandBlock());
        registry.add(new DriverInventory());
        registry.add(new DriverFluidHandler());
        registry.add(new DriverFluidTank());
        registry.add(new DriverEnergyHandler());

        registry.add(VanillaConverters.ITEM_STACK);
        registry.add(VanillaConverters.FLUID_STACK);
        registry.add(VanillaConverters.ENERGY_ITEM);
        registry.add(VanillaConverters.FLUID_TANK_INFO);
        registry.add(VanillaConverters.NBT);
        registry.add(VanillaConverters.LEVEL);

        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(GeolyzerHandler.class);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(RobotToolWear.class);
    }
}
