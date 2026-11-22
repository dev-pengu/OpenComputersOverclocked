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

    BlockPos redstonePosition();

    /** The global direction of the local side. */
    Direction toGlobal(Direction side);
}
