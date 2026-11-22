package io.pengudev.opencomputers.api.internal;

import io.pengudev.opencomputers.api.machine.MachineHost;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import net.minecraft.world.Container;

/**
 * Marker interface for computer cases. This is implemented by computer case block entities. <br>
 * This should not be implemented outside of OC
 */
public interface Case
    extends Environment, EnvironmentHost, MachineHost, Colored, Rotatable, Tiered, Container {}
