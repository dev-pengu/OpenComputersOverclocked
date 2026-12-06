package io.pengudev.opencomputers.api.internal;

import io.pengudev.opencomputers.api.machine.MachineHost;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.EnvironmentHost;

/**
 * This interface is implemented as a marker by microcontrollers.
 * <br>
 * This is implemented by microcontroller block entities. That means you can
 * use this to check for microcontrollers by using:
 * <pre>
 *     if (tileEntity instanceof Microcontroller) {
 * </pre>
 * <br>
 * The only purpose is to allow identifying block entities as microcontrollers
 * via the API, i.e. without having to link against internal classes. This
 * also means that <em>you should not implement this</em>.
 */
public interface Microcontroller extends Environment, EnvironmentHost, MachineHost, Rotatable, Tiered {}
