package io.pengudev.opencomputers.server.driver;

import io.pengudev.opencomputers.api.internal.Adapter;
import io.pengudev.opencomputers.api.internal.Drone;
import io.pengudev.opencomputers.api.internal.Microcontroller;
import io.pengudev.opencomputers.api.internal.Robot;
import io.pengudev.opencomputers.api.internal.Tablet;

import static io.pengudev.opencomputers.common.registry.OCBlocks.*;
import static io.pengudev.opencomputers.common.registry.OCItems.*;

/**
 * The items that can't be put into some types of host, by the assembler or into their slots, e.g. graphics cards
 * into microcontrollers, which have no screen. Items already in a host still work, like the screen tablets are built
 * with, see {@link DriverRegistry#installedDriverFor}.
 */
public final class HostBlacklists {

    private HostBlacklists() {}

    public static void register(DriverRegistry registry) {
        registry.blacklistHost(Adapter.class,
                GEOLYZER.get(), MOTION_SENSOR.get(), KEYBOARD.get(), SCREEN_0.get(), TRANSPOSER.get(),
                CARPETED_CAPACITOR.get(), ANALYZER.get(), ANGEL_UPGRADE.get(), BATTERY_UPGRADE_0.get(),
                BATTERY_UPGRADE_1.get(),
                BATTERY_UPGRADE_2.get(), CHUNKLOADER_UPGRADE.get(), CRAFTING_UPGRADE.get(), EXPERIENCE_UPGRADE.get(),
                GENERATOR_UPGRADE.get(), HOVER_UPGRADE_0.get(), HOVER_UPGRADE_1.get(), INVENTORY_UPGRADE.get(),
                NAVIGATION_UPGRADE.get(), PISTON_UPGRADE.get(), SOLAR_GENERATOR_UPGRADE.get(), TANK_UPGRADE.get(),
                TRACTOR_BEAM_UPGRADE.get(), LEASH_UPGRADE.get(), TRADING_UPGRADE.get());
        registry.blacklistHost(Drone.class,
                KEYBOARD.get(), SCREEN_0.get(), TRANSPOSER.get(), CARPETED_CAPACITOR.get(), ANALYZER.get(), APU0.get(),
                APU1.get(),
                GRAPHICS_CARD_0.get(), GRAPHICS_CARD_1.get(), GRAPHICS_CARD_2.get(), NETWORK_CARD.get(),
                REDSTONE_CARD_0.get(), REDSTONE_CARD_1.get(), ANGEL_UPGRADE.get(), CRAFTING_UPGRADE.get(),
                HOVER_UPGRADE_0.get(), HOVER_UPGRADE_1.get());
        registry.blacklistHost(Microcontroller.class,
                KEYBOARD.get(), SCREEN_0.get(), CARPETED_CAPACITOR.get(), ANALYZER.get(), APU0.get(), APU1.get(),
                GRAPHICS_CARD_0.get(),
                GRAPHICS_CARD_1.get(), GRAPHICS_CARD_2.get(), ANGEL_UPGRADE.get(), CRAFTING_UPGRADE.get(),
                DATABASE_UPGRADE_0.get(), DATABASE_UPGRADE_1.get(), DATABASE_UPGRADE_2.get(),
                EXPERIENCE_UPGRADE.get(), GENERATOR_UPGRADE.get(), HOVER_UPGRADE_0.get(), HOVER_UPGRADE_1.get(),
                INVENTORY_UPGRADE.get(), INVENTORY_CONTROLLER_UPGRADE.get(), NAVIGATION_UPGRADE.get(),
                TANK_UPGRADE.get(), TANK_CONTROLLER_UPGRADE.get(), TRACTOR_BEAM_UPGRADE.get(), LEASH_UPGRADE.get(),
                TRADING_UPGRADE.get());
        registry.blacklistHost(Robot.class,
                TRANSPOSER.get(), CARPETED_CAPACITOR.get(), ANALYZER.get(), LEASH_UPGRADE.get());
        registry.blacklistHost(Tablet.class,
                SCREEN_0.get(), TRANSPOSER.get(), CARPETED_CAPACITOR.get(), NETWORK_CARD.get(), REDSTONE_CARD_0.get(),
                REDSTONE_CARD_1.get(),
                ANGEL_UPGRADE.get(), CHUNKLOADER_UPGRADE.get(), CRAFTING_UPGRADE.get(), DATABASE_UPGRADE_0.get(),
                DATABASE_UPGRADE_1.get(), DATABASE_UPGRADE_2.get(), EXPERIENCE_UPGRADE.get(),
                GENERATOR_UPGRADE.get(), HOVER_UPGRADE_0.get(), HOVER_UPGRADE_1.get(), INVENTORY_UPGRADE.get(),
                INVENTORY_CONTROLLER_UPGRADE.get(), TANK_UPGRADE.get(), TANK_CONTROLLER_UPGRADE.get(),
                LEASH_UPGRADE.get(), TRADING_UPGRADE.get());
    }
}
