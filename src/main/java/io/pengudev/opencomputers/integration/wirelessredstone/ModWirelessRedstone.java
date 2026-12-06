package io.pengudev.opencomputers.integration.wirelessredstone;

import io.pengudev.opencomputers.common.redstone.WirelessRedstone;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import rzk.wirelessredstone.ether.RedstoneEther;
import rzk.wirelessredstone.misc.Frequency;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Wireless Redstone (by Razzokk) integration: tier two redstone cards transmit and receive on its frequencies. Only
 * loaded with the mod present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModWirelessRedstone implements WirelessRedstone.System, ContentIntegration<ModWirelessRedstone> {

    private final Map<Object, Transmission> transmissions = new IdentityHashMap<>();

    private static ModWirelessRedstone INSTANCE;

    public static ModWirelessRedstone instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModWirelessRedstone();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        WirelessRedstone.addSystem(this);
    }

    @Override
    public boolean isValidFrequency(int frequency) {
        return Frequency.isValid(frequency);
    }

    @Override
    public void transmit(Object transmitter, ServerLevel level, int frequency) {
        Transmission current = transmissions.get(transmitter);
        if (current != null) {
            if (current.level == level && current.frequency == frequency) {
                return;
            }
            stopTransmitting(transmitter);
        }
        Transmission transmission = new Transmission(level, frequency, new ArmorStand(EntityType.ARMOR_STAND, level));
        transmissions.put(transmitter, transmission);
        RedstoneEther.getOrCreate(level).addRemote(level, transmission.marker, frequency);
    }

    @Override
    public void stopTransmitting(Object transmitter) {
        Transmission transmission = transmissions.remove(transmitter);
        if (transmission != null) {
            RedstoneEther ether = RedstoneEther.get(transmission.level);
            if (ether != null) {
                ether.removeRemote(transmission.level, transmission.marker, transmission.frequency);
            }
        }
    }

    @Override
    public boolean isActive(ServerLevel level, int frequency) {
        RedstoneEther ether = RedstoneEther.get(level);
        return ether != null && ether.isFrequencyActive(frequency);
    }

    private record Transmission(ServerLevel level, int frequency, LivingEntity marker) {}
}
