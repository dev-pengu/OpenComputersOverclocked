package io.pengudev.opencomputers.integration.agricraft;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.common.MinecraftForge;

/**
 * AgriCraft integration: item tables of seeds and the geolyzer's analysis of crops show the plant and its stats.
 */
public final class ModAgriCraft {

    private ModAgriCraft() {}

    public static void register(DriverRegistry drivers) {
        drivers.add(new ConverterSeeds());
        MinecraftForge.EVENT_BUS.register(GeolyzerHandlerAgriCraft.class);
    }
}
