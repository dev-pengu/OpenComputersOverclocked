package io.pengudev.opencomputers.api;

import java.util.EnumSet;

/**
 * Implemented on machines that have a "working" state
 */
public interface StateAware {

  /**
   * Get the current work state
   * <br>
   * An empty set indicates that no work can be performed
   * @return the current state
   */
  EnumSet<State> getCurrentState();

  /**
   * Possible working states
   */
  enum State {
    None,
    /**
     * Indicates that some work can be performed / energy can be consumed
     */
    Idle,
    /**
     * Indicates that some work is currently being performed / some energy is currently being
     * consumed
     */
    Working
  }
}
