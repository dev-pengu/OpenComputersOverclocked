package io.pengudev.opencomputers.api.machine;

/**
 * Used by the machine to determine the result of a call to {@link Architecture#runThreaded(boolean)}
 * <br>
 * Do not implement this interface, use the predefined internal classes.
 */
public abstract class ExecutionResult {

  /**
   * Indicates the machine may sleep for the specified number of ticks. If signals are in the queue
   * or are pushed to queue while sleeping, the sleep will be interrupted
   */
  public static final class Sleep extends ExecutionResult {
    /**
     * The number of ticks to sleep
     */
    public final int ticks;

    public Sleep(int ticks) {
      this.ticks = ticks;
    }
  }

  /**
   * Indicates the computer should shutdown or reboot
   */
  public static final class Shutdown extends ExecutionResult {
    /**
     * Whether to reboot
     */
    public final boolean reboot;

    public Shutdown(boolean reboot) { this.reboot = reboot; }
  }

  /**
   * Indicates that a synchronized call should be performed. The architecture is expected to be in a
   * state that allows the next call to be to {@link Architecture#runSynchronized()} instead of
   * {@link Architecture#runThreaded(boolean)}. Avoids threading issues when interacting with other
   * objects in the world
   */
  public static final class SynchronizedCall extends ExecutionResult {}

  /**
   * Indicates that an error occurred and the computer should crash
   */
  public static final class Error extends ExecutionResult {
    /**
     * The error message
     */
    public final String message;

    public Error(String message) {
      this.message = message;
    }
  }
}
