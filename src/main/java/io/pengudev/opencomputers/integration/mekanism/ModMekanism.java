package io.pengudev.opencomputers.integration.mekanism;

import io.pengudev.opencomputers.integration.computercraft.PeripheralExclusions;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import mekanism.common.Mekanism;
import mekanism.common.integration.computer.FactoryRegistry;
import mekanism.common.integration.computer.IComputerTile;

/**
 * Mekanism integration: adapters next to its machines, multiblock ports and transmitters get their computer
 * methods, the same Mekanism gives ComputerCraft, and chemical stacks (gases, infuse types, pigments, slurries) are
 * converted to tables.
 */
public final class ModMekanism {

    private ModMekanism() {}

    public static void register(DriverRegistry drivers) {
        // Mekanism only loads its computer methods with ComputerCraft or OpenComputers 2 present.
        if (!Mekanism.hooks.computerCompatEnabled()) {
            FactoryRegistry.load();
        }
        drivers.add(new DriverComputerTile());
        // With ComputerCraft, Mekanism also gives its tiles peripherals, with the same methods.
        PeripheralExclusions.add(blockEntity -> blockEntity instanceof IComputerTile tile &&
                !DriverComputerTile.name(tile).isEmpty());
        drivers.add(new ConverterChemicalStack());
    }
}
