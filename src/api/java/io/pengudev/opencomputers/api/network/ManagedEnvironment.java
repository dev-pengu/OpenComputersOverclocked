package io.pengudev.opencomputers.api.network;

import io.pengudev.opencomputers.api.Persistable;

/**
 * This kind of environment is managed by either a compatible inventory, such as a computer or a
 * floppy drive, or by an adapter block or similar.
 * <br>
 * This means its update and save/load methods will be called by their logical container. This is
 * required for item environments, and for block environments that cannot be directly integrated
 * into a block's block entity.
 * <br>
 * You should <em>not</em> implement this interface in your block entities or weird things may
 * happen
 */
public interface ManagedEnvironment extends Environment, Persistable {

  /**
   * Used to decide whether to put a component in the list of components that need updating
   * <br>
   * Return false here if you do not need updates to improve performance
   */
  boolean canUpdate();

  /**
   * This is called by the host of this managed environment once per tick
   */
  void update();
}
