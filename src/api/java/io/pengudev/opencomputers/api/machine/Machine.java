package io.pengudev.opencomputers.api.machine;

import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraftforge.energy.EnergyStorage;

/**
 * Interface allowing interactions with a Machine obtained via the factory method in the machine API
 */
public interface Machine extends ManagedEnvironment, Context {
  /**
   * The owner of the machine, usually a block entity hosting the machine
   */
  MachineHost host();

  /**
   * This must be called from the host when something relevant to the machine changes, such as
   * available memory
   */
  void onHostChanged();

  /**
   * The underlying architecture of the machine. This is what actually evaluates code running on the
   * machine. This may return <tt>null</tt>, for example when no CPU is installed
   */
  Architecture architecture();

  /**
   * The list of components attached to this machine. Maps address to component type/name
   */
  Map<String, String> components();

  /**
   * The number of connected components
   * <br>
   * This value can differ from <tt>components().size()</tt> since <tt>components()</tt> only counts
   * connected components
   */
  int componentCount();

  /**
   * The maximum number of components this machine can currently support
   */
  int maxComponents();

  /**
   * Gets the amount of energy this machine consumes per tick when it is running
   */
  double getCostPerTick();

  /**
   * Sets the amount of energy this machine consumes per tick when it is running
   * @param value the energy consumed per tick by the machine
   */
  void setCostPerTick(double value);

  /**
   * The address of the file system that holds the machine's temporary files (tmpfs). This may
   * return <tt>null</tt> if the creation of the file system failed or if the size of the tmpfs has
   * been set to zero
   */
  @Nullable String tmpAddress();

  /**
   * A string with the last error message. Set either when the machine crashes or when it fails to
   * start. When the machine is started, this is reset to <tt>null</tt>.
   */
  @Nullable String lastError();

  /**
   * The current world time. This is updated each time and provides a safe way to access the world
   * time for architecture. This is equivalent to <tt>owner().level().getGameTime()</tt>
   */
  long gameTime();

  /**
   * The time that has passed since the machine was started, in seconds. This is measured in world
   * time.
   */
  double upTime();

  /**
   * The time spent running the underlying architecture in execution threads, in seconds
   */
  double cpuTime();

  // ----------------------------------------------------------------------- //

  /**
   * Play a sound using the machine's built-in speaker. Used to emit beep codes.
   * @param frequency the frequency of the tone to generate
   * @param duration the duration of the tone to generate, in milliseconds
   */
  void beep(short frequency, short duration);

  /**
   * Utility method for playing beep codes. The passed pattern must consist of dots (<tt>.</tt>) and
   * dashes (<tt>-</tt>) where a dot is a short tone and a dash is a long tone.
   * @param pattern the beep pattern to play
   */
  void beep(String pattern);

  /**
   * Crashes the computer. Sets the error message in the machine and stops the machine.
   * @param message the message to set
   * @return <tt>true</tt> if the computer switched to the stopping state
   */
  boolean crash(String message);

  /**
   * Tries to pop a signal from the queue and returns it. Signals are stored in a FIFO queue of
   * limited size. This method is called by the architecture regularly to process the queue
   * @return a signal or <tt>null</tt> if the queue was empty
   */
  @Nullable Signal popSignal();

  /**
   * Get a list of all methods and their annotations of the specified object. The specified object
   * can be either a {@link Value} or a {@link io.pengudev.opencomputers.api.network.Environment}
   * @param value the value to get the method listing for
   * @return the methods that can be called on the object
   */
  Map<String, Callback> methods(Object value);

  /**
   * Makes the machine call a component callback
   * @param address the address of the component to call the method
   * @param method the name of the method to call
   * @param args the list of arguments to pass to the callback
   * @return a list of results returned by the callback, or <tt>null</tt>
   * @throws LimitReachedException when the called method supports direct calling, but the number of
   *                               calls in this tick has exceeded the allowed limit
   * @throws IllegalArgumentException if there is no such component
   * @throws Exception if the callback throws an exception
   */
  Object[] invoke(String address, String method, Object[] args) throws Exception;

  /**
   * Makes the machine call a value callback
   * @param value the value to call the method on
   * @param method the name of the method to call
   * @param args the list of arguments to pass to the callback
   * @return a list of results returned by the callback, or <tt>null</tt>
   * @throws LimitReachedException when the called method supports direct calling, but the number of
   *                               calls in this tick has exceeded the allowed limit
   * @throws IllegalArgumentException if there is no such component
   * @throws Exception if the callback throws an exception
   */
  Object[] invoke(Value value, String method, Object[] args) throws Exception;

  // ----------------------------------------------------------------------- //

  /**
   * The list of users registered on this machine
   */
  String[] users();

  /**
   * Add a player to the machine's list of users by username. The player is required to be online
   * @param name the name of the player to add as a user
   * @throws Exception if
   *                  <ul>
   *                    <li>There are already too many users</li>
   *                    <li>The player is already registered</li>
   *                    <li>The provided name is too long</li>
   *                    <li>The player is not online</li>
   *                  </ul>
   */
  void addUser(String name) throws Exception;

  /**
   * Removes a player as a user from this machine, by username. The player does not have to be
   * online for this action.
   * @param name the name of the player to remove
   * @return whether the player was removed from the user list
   */
  boolean removeUser(String name);
}
