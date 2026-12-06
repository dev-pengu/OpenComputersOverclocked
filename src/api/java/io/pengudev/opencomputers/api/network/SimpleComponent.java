package io.pengudev.opencomputers.api.network;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * This interface can be used to easily convert block entities to components, without having to
 * implement {@link Environment} themselves. Simple implementation will provide no access to OC's
 * internal component network, since it won't have access to the node representing the block entity.
 * Use this only for simple cases, where the desire is to expose a couple of methods to the programs
 * running computers.
 * <br>
 * Classes implementing this interface will be expanded with the methods required for them to
 * function as native block components. If any of the methods already exist, this will fail! If
 * things don't work, check your logs first.
 * <br>
 * To expose methods to OC, tag them with {@link io.pengudev.opencomputers.api.machine.Callback}
 * and have them use the appropriate signature
 * <br>
 * Alternatively, implement {@link ManagedPeripheral} in addition to this interface, to make methods
 * available.
 */
public interface SimpleComponent {

  /**
   * The name the component should be made available as
   * <br>
   * This is the name seen in <tt>component.list()</tt> in Lua. Prefer short names and convention is
   * to use all lowercase, with underscores where necessary
   * @return the component's name
   */
  String getComponentName();

  /**
   * Used to skip logic injection for a class this is implemented by.
   */
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.TYPE)
  @interface SkipInjection {}
}
