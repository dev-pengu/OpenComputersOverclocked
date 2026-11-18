package io.pengudev.opencomputers.api.machine;

import io.pengudev.opencomputers.api.network.Node;

/**
 * Used to provide some context to {@link Callback}s
 */
public interface Context {
  /**
   * The node through which the computer is attached to the component
   */
  Node node();

  /**
   * Tests whether a player is allowed to use the computer. If enabled in the config, computers can
   * be owned by players. With this, only players in the user list can trigger keyboard input, change
   * the computer's inventory, or break the computer block. The exceptions to this rule are Operators,
   * empty user list, and single player worlds.
   * @param player the name of the player to check for
   * @return whether the player with the specified name may use the computer
   */
  boolean canInteract(String player);

  /**
   * Whether the computer is currently in the running state
   */
  boolean isRunning();

  /**
   * Whether the computer is currently in a paused state
   */
  boolean isPaused();

  /**
   * Starts the computer
   * @return <tt>true</tt> if the computer switched to a running state
   */
  boolean start();

  /**
   * Pauses the computer for the specified duration
   * @param seconds the number of seconds to pause the computer for
   * @return <tt>true</tt> if the computer switched to the paused state
   */
  boolean pause(double seconds);

  /**
   * Stops the computer
   * @return <tt>true</tt> if the computer switched to the stopping state
   */
  boolean stop();

  /**
   * This method allows dynamic costs for direct calls. It will update the budget for direct calls
   * in the current context, and throw a {@link LimitReachedException} that should not be caught by
   * the callback function. It will be handled in the calling code and take care of switching states
   * as necessary
   */
  void consumeCallBudget(double callCost);

  /**
   * Push a signal into the computer. Signals are processed sequentially by the computer, and are
   * queued in a queue of limited length. If the queue is full and the signal could not be pushed
   * this will return <tt>false</tt>.
   * @param name the name of the signal to push
   * @param args additional arguments to pass along with the signal
   * @return <tt>true</tt> if the signal was queued; <tt>false</tt> otherwise
   */
  boolean signal(String name, Object... args);
}
