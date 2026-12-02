package io.pengudev.opencomputers.server.component;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * What the world sensor card reads at a position. Without a space mod every world is ordinary; a space mod's
 * integration replaces these with its own via {@link WorldSensorCard#setConditions}.
 */
public interface WorldConditions {

    WorldConditions ORDINARY = new WorldConditions() {};

    /** Gravity relative to the overworld's. */
    default double gravity(Level level, BlockPos pos) {
        return 1;
    }

    default boolean hasBreathableAtmosphere(Level level, BlockPos pos) {
        return true;
    }

    /** @param gas the gas' name in lower case, e.g. {@code oxygen} or {@code nitrogen} */
    default boolean isGasPresent(Level level, BlockPos pos, String gas) {
        return true;
    }

    default double windLevel(Level level, BlockPos pos) {
        return 1;
    }
}
