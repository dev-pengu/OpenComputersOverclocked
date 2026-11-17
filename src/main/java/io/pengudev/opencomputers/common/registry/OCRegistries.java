package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.Driver;
import io.pengudev.opencomputers.api.machine.Machine;

public final class OCRegistries {

    public static final OCRegistry.RLKeyed<Driver> DRIVERS = new OCRegistry.RLKeyed<>(Constants.resource("driver"));
    public static final OCRegistry.RLKeyed<Machine> MACHINES = new OCRegistry.RLKeyed<>(Constants.resource("machine"));

    public static void init() {}
}
