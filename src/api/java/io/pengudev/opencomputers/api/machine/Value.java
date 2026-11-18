package io.pengudev.opencomputers.api.machine;

import io.pengudev.opencomputers.api.Persistable;
import javax.annotation.Nullable;

/**
 * Can be pushed to a machine like a primitive value. This is the only
 * non-primitive type that can be pushed to machines
 * <br>
 * There are a few limitations to keep in mind:
 * <ul>
 *   <li>Values <em>must</em> have a default constructor for loading</li>
 *   <li>Values must implement {@link io.pengudev.opencomputers.api.Persistable}</li>
 * </ul>
 */
public interface Value extends Persistable {
  /**
   * Called when the code running on a machine tries to index this value
   * @param context the context from which the method is called, usually the instance of the
   *                computer running the script that made the call
   * @param arguments the arguments passed to the method
   * @return the current value at the specified index, or <tt>null</tt>
   */
  @Nullable Object apply(Context context, Arguments arguments);

  /**
   * Called when the code running on a machine tries to assign this value at the specified index of
   * this value
   * @param context the context from which the method is called
   * @param arguments the arguments passed to the method
   */
  void unapply(Context context, Arguments arguments);

  /**
   * Called when the code running on a machine tries to call this value as a function. If the value
   * is not callable, throws an exception
   * @param context the context from which the method is called
   * @param arguments the arguments passed to the method
   * @return the result of the call
   * @throws RuntimeException if this value is not callable
   */
  Object[] call(Context context, Arguments arguments);

  /**
   * Called when the object's representation in the machine it was pushed to is garbage collected.
   * @param context the context for which the method is called
   */
  void dispose(Context context);
}
