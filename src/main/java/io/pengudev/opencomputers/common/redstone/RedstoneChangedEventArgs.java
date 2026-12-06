package io.pengudev.opencomputers.common.redstone;

import net.minecraft.core.Direction;

/**
 * A change of a redstone input, sent to a host's components as a {@code redstone.changed} message.
 *
 * @param side  the local side
 * @param color the color of a bundled signal, or -1
 */
public record RedstoneChangedEventArgs(Direction side, int oldValue, int newValue, int color) {}
