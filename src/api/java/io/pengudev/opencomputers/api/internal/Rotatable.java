package io.pengudev.opencomputers.api.internal;

import net.minecraft.core.Direction;

/**
 * This interface is implemented by the computer case and robot block entities
 * to allow item components to query the orientation of their host, i.e. to
 * allow getting the facing of the block entity passed to their drivers' factory method.
 * <br>
 * This interface is <em>not meant to be implemented</em>, just used.
 */
public interface Rotatable {
  /**
   * The current facing of a block entity
   */
  Direction facing();

  /**
   * Converts a facing relative to the block's <em>local</em> coordinate system to a <tt>global
   * orientation</tt>, using south as the standard orientation.
   * <br>
   * For example, if the block is facing east, calling this with south will return east, calling it
   * with west will return south and so on.
   * @param value the value to translate
   * @return the translated orientation
   */
  Direction toGlobal(Direction value);

  /**
   * Converts a <tt>global</tt> orientation to a facing relative to the block's <em>local</em>
   * coordinate system, using south as the standard orientation.
   * <br>
   * For example, if the block is facing east, calling this with south will return east, calling it
   * with est will return north an so on.
   * @param value the value to translate
   * @return the translated orientation
   */
  Direction toLocal(Direction value);
}
