package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

/**
 * GregTech CEu Modern integration: adapters next to its machines read their energy, recipe progress and large
 * turbines and turn them on or off, and item tables show electric items' charge and data sticks' research.
 * Its recipe set is {@code RecipeSet.GREGTECH}. Only loaded with GregTech present.
 */
public final class ModGregTech {

    private ModGregTech() {}

    public static void register(DriverRegistry drivers) {
        drivers.add(new DriverEnergyContainer());
        drivers.add(new DriverEnergyInfo());
        drivers.add(new DriverWorkable());
        drivers.add(new DriverControllable());
        drivers.add(new DriverTurbine());
        drivers.add(new ConverterElectricItem());
        drivers.add(new ConverterDataStick());
    }
}
