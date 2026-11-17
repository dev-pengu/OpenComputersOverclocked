package io.pengudev.opencomputers.api.network;

import net.minecraft.core.Direction;

/**
 * Extended version of {@link SimpleComponent} which allows controlling connectivity based on side
 */
public interface SidedComponent extends SimpleComponent {

  /**
   * Whether this component can connect to a node on the specified side
   * <br>
   * The provided side is relative to the component
   * @param side the side to check for
   * @return whether the component may be connected to from the specified side
   */
  boolean canConnectNode(Direction side);
}
