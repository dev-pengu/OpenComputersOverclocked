package io.pengudev.opencomputers.api.component;

import io.pengudev.opencomputers.api.StateAware;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Use this interface on environments provided by drivers for items that can be
 * installed in a server rack. The provided environment can be used for updating the part
 * in its installed state. The nodes provided by the getters in this interface are used to
 * access nodes provided by the environment, and connect the nodes to the corresponding buses as
 * defined by the rack's configuration
 * <br>
 * Note: mountables may implement the {@link io.pengudev.opencomputers.api.network.ComponentHost}
 * interface and {@link net.minecraft.world.Container}. In this case, if the contain a redstone card
 * and have a state of <tt>State.IsWorking</tt> the rack will visually connect to redstone, for
 * example. Same goes for abstract bus cards, and potentially others.
 */
public interface RackMountable extends ManagedEnvironment, StateAware {
  /**
   * Returns some data describing the state of the mountable. This is called on the server side to
   * synchronize data to the client after the rack's {@link io.pengudev.opencomputers.api.internal.Rack#markChanged(int)} method has been
   * called for the slot this mountable is in. It will then be passed on with the render event to
   * allow state specific rendering of the mountable in the rack
   * @return the data to synchronize to the clients
   */
  CompoundTag getData();

  /**
   * The number of connectables exposed by the environment
   */
  int getConnectableCount();

  /**
   * Returns the node at the specified index
   */
  RackBusConnectable getConnectableAt(int index);

  /**
   * Called when the server rak is activated by a player and hits the space occupied
   * by this mountable.
   * @param player the player activating the mountable
   * @param hitX the relative x coordinate of the activation on the mountable
   * @param hitY the relative y coordinate of the activation on the mountable
   * @return whether the activation was handled (eg GUI opened)
   */
  boolean onActivate(Player player, float hitX, float hitY);
}
