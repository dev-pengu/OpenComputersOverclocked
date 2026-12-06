package io.pengudev.opencomputers.api.event;

import io.pengudev.opencomputers.api.internal.Agent;

/**
 * This event is fired when a robot tries to place a block and has no point of reference, eg the
 * place would have to be placed in "thin air". Per default, this fails (because players can't do
 * this, either). This is primarily intended for the 'Angel Upgrade'
 */
public class RobotPlaceInAirEvent extends RobotEvent {
  private boolean isAllowed = false;

  public RobotPlaceInAirEvent(Agent agent) { super(agent); }

  /**
   * Whether the placment is allowed. Defaults to <tt>false</tt>
   */
  public boolean isAllowed() { return isAllowed; }

  /**
   * Set whether the placement is allowed, can be used to allow robots to place blocks in the
   * air
   */
  public void setAllowed(boolean value) { this.isAllowed = value; }
}
