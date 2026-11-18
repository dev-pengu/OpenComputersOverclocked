package io.pengudev.opencomputers.api.machine;

/**
 * A single signal that was queued on a machine
 */
public interface Signal {

  /**
   * The name of the signal
   */
  String name();

  /**
   * The list of arguments for the signal
   */
  Object[] args();
}
