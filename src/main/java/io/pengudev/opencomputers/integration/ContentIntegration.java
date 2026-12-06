package io.pengudev.opencomputers.integration;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.eventbus.api.IEventBus;

/**
 * An integration that adds content (drivers, converters, redstone or wrench interop, event listeners), as opposed to
 * one that only displays information. Its {@link ModIntegration} entry calls it only while the integration is
 * enabled, so it may use the other mod's classes freely.
 */
public interface ContentIntegration<T extends ContentIntegration<T>> {

    /** Registers drivers, converters and other hooks, during common setup (the registry locks at load complete). */
    default void registerDrivers(DriverRegistry drivers) {}

    /**
     * Registers event listeners, during mod construction: registry and setup events on the mod bus, gameplay events
     * (block interaction, capabilities, our API events) on the Forge bus.
     */
    default void registerEvents(IEventBus modBus, IEventBus forgeBus) {}
}
