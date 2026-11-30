package io.pengudev.opencomputers.common.redstone;

import io.pengudev.opencomputers.api.network.EnvironmentHost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Hosts that read and emit redstone signals, like computer cases, for redstone cards. Sides are local to the host:
 * {@link Direction#SOUTH} is its front, like OpenOS's {@code sides.front}.
 */
public interface RedstoneAware extends EnvironmentHost {

    /** The redstone input on the local side. */
    int getInput(Direction side);

    /** The redstone output on the local side. */
    int getOutput(Direction side);

    /** Sets the redstone output on the local side, in [0, 15]. Returns true if it changed. Server thread only. */
    boolean setOutput(Direction side, int value);

    /** The bundled input of the color on the local side, in [0, 15]. See {@link BundledRedstone}. */
    int getBundledInput(Direction side, int color);

    /** The bundled output of the color on the local side. */
    int getBundledOutput(Direction side, int color);

    /**
     * Sets the bundled outputs on the local side, by color, in [0, 15]; negative values leave a color as it is.
     * Returns true if any changed. Server thread only.
     */
    boolean setBundledOutput(Direction side, int[] values);

    BlockPos redstonePosition();

    /** The global direction of the local side. */
    Direction toGlobal(Direction side);
}
