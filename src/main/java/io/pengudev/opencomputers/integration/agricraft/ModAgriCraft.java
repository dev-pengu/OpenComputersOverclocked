package io.pengudev.opencomputers.integration.agricraft;

import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.eventbus.api.IEventBus;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * AgriCraft integration: item tables of seeds and the geolyzer's analysis of crops show the plant and its stats.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModAgriCraft implements ContentIntegration<ModAgriCraft> {

    private static ModAgriCraft INSTANCE;

    public static ModAgriCraft instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModAgriCraft();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        drivers.add(new ConverterSeeds());
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.register(GeolyzerHandlerAgriCraft.class);
    }
}
