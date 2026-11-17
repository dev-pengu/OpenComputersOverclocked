package io.pengudev.opencomputers.api;

/**
 * Implement this to be notified with proper lifecycle changes, instead of relying on other methods.
 */
public interface LifecycleAware {

  void onLifecycleStateChange(LifecycleState newState);

  /**
   * States an object can enter
   */
  enum LifecycleState {
    /**
     * Active immediately after construction of the object. Restoring state occurs during this phase
     */
    Constructing,
    /**
     * Active when object is being lazily set up. References and node connections are set up during
     * this phase
     */
    Initializing,
    /**
     * Active when object has finished setting up. Components are updated each tick during this
     * phase and it is considered general use lifetime.
     */
    Initialized,
    /**
     * Active when object begins cleaning up. References are torn down and nodes disconnected during
     * this phase
     */
    Disposing,
    /**
     * Active after object has been cleaned up, right before references by the managing container to
     * it are dropped.
     */
    Disposed
  }
}
