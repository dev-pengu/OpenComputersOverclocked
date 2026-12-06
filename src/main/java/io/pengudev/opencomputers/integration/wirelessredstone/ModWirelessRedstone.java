package io.pengudev.opencomputers.integration.wirelessredstone;

import io.pengudev.opencomputers.common.redstone.WirelessRedstone;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

import rzk.wirelessredstone.ether.RedstoneEther;
import rzk.wirelessredstone.misc.Frequency;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Wireless Redstone (by Razzokk) integration: tier two redstone cards transmit and receive on its frequencies. Only
 * loaded with the mod present.
 */
public final class ModWirelessRedstone implements WirelessRedstone.System {

    private final Map<Object, Transmission> transmissions = new IdentityHashMap<>();

    private ModWirelessRedstone() {}

    public static void register() {
        WirelessRedstone.addSystem(new ModWirelessRedstone());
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
