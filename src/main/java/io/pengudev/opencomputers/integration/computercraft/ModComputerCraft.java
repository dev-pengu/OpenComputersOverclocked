package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.common.util.LazyOptional;

import dan200.computercraft.api.ForgeComputerCraftAPI;
import dan200.computercraft.api.peripheral.IPeripheral;

/**
 * CC: Tweaked integration: CC peripherals next to adapters become components (their methods,
 * and the objects they return, callable from OC), CC disks work in OC's floppy slots, relays are modems for CC
 * computers, and bundled redstone works between CC and OC. Only loaded with CC: Tweaked present.
 */
public final class ModComputerCraft {

    private ModComputerCraft() {}

    public static void register(DriverRegistry drivers) {
        BundledRedstoneProvider.register();
        drivers.add(DriverPeripheral.INSTANCE);
        drivers.add(DriverComputerCraftMedia.INSTANCE);
        ForgeComputerCraftAPI.registerPeripheralProvider(
                (level, pos, side) -> level.getBlockEntity(pos) instanceof RelayBlockEntity relay ?
                        LazyOptional.<IPeripheral>of(() -> new RelayPeripheral(relay)) : LazyOptional.empty());
    }
}
