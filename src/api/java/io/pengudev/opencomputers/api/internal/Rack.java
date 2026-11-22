package io.pengudev.opencomputers.api.internal;

import io.pengudev.opencomputers.api.component.RackMountable;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;

/**
 * This interface is implemented by the rack block entity.
 * <br>
 * It particularly allows {@link io.pengudev.opencomputers.api.component.RackMountable}s installed in the rack to flag
 * themselves as having changed, so their data gets resent to clients.
 * <br>
 * Server racks <em>do not</em> serve as environment for the computer nodes of
 * servers. That's what the {@link Server}s are for,
 * which are mountables that can be placed in the rack.
 * <br>
 * Another purpose is to allow identifying block entities as racks via the API,
 * i.e. without having to link against internal classes. This also means that
 * <em>you should not implement this</em>.
 */
public interface Rack extends SidedEnvironment, EnvironmentHost, Rotatable, Container {
  /**
   * Determine the index of the specified mountable
   * @param mountable the mountable in this rack to get the index of
   * @return the index in the rack, or <tt>-1</tt> if it's not in the rack
   */
  int indexOfMountable(RackMountable mountable);

  /**
   * The mountable in the specified slot. This can be <tt>null</tt>, when there is no mountable in
   * that slot
   * @param slot the slot in which to get the mountable
   * @return the mountable currently hosted in the specified slot
   */
  RackMountable getMountable(int slot);

  /**
   * Get the last data state provided by the mountable in the specified slot. This is also available
   * ont the client. This may be <tt>null</tt>
   * @param slot the slot of the mountable to get the data for
   * @return the data of the mountable in that slot, or <tt>null</tt>
   */
  CompoundTag getMountableData(int slot);

  /**
   * Mark the mountable in the specified slot as changed.
   * <br>
   * This will cause the mountable's {@link RackMountable#getData()} to be called in the next tick
   * and updated data to be sent to clients, where it can be used for state based rendering of the
   * mountable for example
   * @param slot the slot of the mountable to queue for updating
   */
  void markChanged(int slot);
}
