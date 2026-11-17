package io.pengudev.opencomputers.api.network;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Context;

/**
 * Can be used with an {@link Environment}. It allows providing method names in addition to those
 * defined via the {@link io.pengudev.opencomputers.api.machine.Callback} annotation and invoking
 * said methods.
 */
public interface ManagedPeripheral {

  /**
   * Get the list of methods provided by this environment, in addition to methods marked as callbacks
   */
  String[] methods();

  /**
   * Calls a method from the list provided by {@link #methods()}
   * @param method the name of the method to call
   * @param context the context from which the method is called
   * @param args the arguments to pass to the method
   * @return the result of calling the method. Same as for callbacks
   * @throws NoSuchMethodException if there is no method with the specified name
   */
  Object[] invoke(String method, Context context, Arguments args) throws Exception;
}
