package io.pengudev.opencomputers.api.network;

import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import java.util.Collection;
import javax.annotation.Nullable;

/**
 * Components are nodes that can be addressed computers via drivers
 * <br>
 * Components form a sub-network in the overall network and some special rules apply.
 * For example, Components specify an additional kind of visibility and it may differ from real
 * network reachability
 */
public interface Component extends Node {
  /**
   * The name of the node. This is the value returned by <tt>component.type</tt>. It is expected for
   * multiple nodes to have the same name but for those nodes to have the same underlying type.
   */
  String name();

  /**
   * Get the visibility of this component
   */
  Visibility visibility();

  /**
   * Set the visibility of this component
   * @throws IllegalArgumentException if the specified value is more visible than the nodes
   *                                  reachability
   */
  void setVisibility(Visibility value);

  /**
   * Tests whether this component can be seen by the specified node, usually representing a computer
   * in the network
   * @param other the computer node to check for
   * @return <tt>true</tt> if the computer can see this node; <tt>false</tt> otherwise
   */
  boolean canBeSeenFrom(Node other);

  // ----------------------------------------------------------------------- //

  /**
   * The list of names of methods exposed by this component
   */
  Collection<String> methods();

  /**
   * Get the annotation information of a method
   * @param method the method to get the info for
   * @return the annotation of the specified method or <tt>null</tt>
   */
  @Nullable Callback annotation(String method);

  /**
   * Tries to call a function with the specified name on this component. The returned array may be
   * <tt>null</tt> if there is no return value
   * @param method the name of the method to call
   * @param context the context for which the method is called, usually the instance of the computer
   *                running the script the made the call
   * @param arguments the arguments passed to the method
   * @return the list of results, or <tt>null</tt> if there is no return value
   * @throws NoSuchMethodException if there is no method with that name
   */
  Object[] invoke(String method, Context context, Object... arguments) throws Exception;
}
