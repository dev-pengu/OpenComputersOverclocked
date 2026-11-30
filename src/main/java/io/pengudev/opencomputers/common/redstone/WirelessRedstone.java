package io.pengudev.opencomputers.common.redstone;

import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Wireless redstone from other mods: on/off signals on numbered frequencies, per dimension. Integrations add a
 * {@link System}; with none, there is no wireless redstone, and tier two redstone cards have no wireless methods.
 * All calls are on the server thread.
 */
public final class WirelessRedstone {

    private static final List<System> SYSTEMS = new CopyOnWriteArrayList<>();

    private WirelessRedstone() {}

    public static void addSystem(System system) {
        SYSTEMS.add(system);
    }

    public static boolean isAvailable() {
        return !SYSTEMS.isEmpty();
    }

    public static boolean isValidFrequency(int frequency) {
        return SYSTEMS.stream().anyMatch(system -> system.isValidFrequency(frequency));
    }

    public static void transmit(Object transmitter, ServerLevel level, int frequency) {
        for (System system : SYSTEMS) {
            if (system.isValidFrequency(frequency)) {
                system.transmit(transmitter, level, frequency);
            } else {
                system.stopTransmitting(transmitter);
            }
        }
    }

    public static void stopTransmitting(Object transmitter) {
        SYSTEMS.forEach(system -> system.stopTransmitting(transmitter));
    }

    public static boolean isActive(ServerLevel level, int frequency) {
        return SYSTEMS.stream().anyMatch(system -> system.isValidFrequency(frequency) &&
                system.isActive(level, frequency));
    }

    public interface System {

        boolean isValidFrequency(int frequency);

        void transmit(Object transmitter, ServerLevel level, int frequency);

        void stopTransmitting(Object transmitter);

        boolean isActive(ServerLevel level, int frequency);
    }
}
