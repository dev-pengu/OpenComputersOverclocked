package io.pengudev.opencomputers.integration.adastra;

import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.component.WorldSensorCard;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModAdAstra implements ContentIntegration<ModAdAstra> {

    private static ModAdAstra INSTANCE;

    public static ModAdAstra instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModAdAstra();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        WorldSensorCard.setConditions(new AdAstraWorldConditions());
    }
}
