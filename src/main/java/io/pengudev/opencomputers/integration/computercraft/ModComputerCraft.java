package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.common.util.LazyOptional;

import dan200.computercraft.api.ForgeComputerCraftAPI;
import dan200.computercraft.api.peripheral.IPeripheral;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * CC: Tweaked integration: CC peripherals next to adapters become components (their methods,
 * and the objects they return, callable from OC), CC disks work in OC's floppy slots, relays are modems for CC
 * computers, and bundled redstone works between CC and OC. Only loaded with CC: Tweaked present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModComputerCraft implements ContentIntegration<ModComputerCraft> {

    private static ModComputerCraft INSTANCE;

    public static ModComputerCraft instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModComputerCraft();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        BundledRedstoneProvider.register();
        drivers.add(DriverPeripheral.INSTANCE);
        drivers.add(DriverComputerCraftMedia.INSTANCE);
        ForgeComputerCraftAPI.registerPeripheralProvider(
                (level, pos, side) -> level.getBlockEntity(pos) instanceof RelayBlockEntity relay ?
                        LazyOptional.<IPeripheral>of(() -> new RelayPeripheral(relay)) : LazyOptional.empty());
    }
}
