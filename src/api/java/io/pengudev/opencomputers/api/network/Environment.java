package io.pengudev.opencomputers.api.network;

/**
 * The environment of a node
 * <br>
 * For blocks/bock entities this will usually be the block entity. For items, this will usually be
 * an object created when a component is added to a compatible inventory
 * <br>
 * Item environments are always managed, so you will always have to provide a driver for item that
 * should interact with the component network
 */
public interface Environment {

  /**
   * The node this environment wraps
   */
  Node node();

  /**
   * Called when a node is added to a network.
   * <br>
   * This is also called for the node itself, if it was added to the network.
   * <br>
   * Eg: if node A is added to a network with nodes B and C:
   * <ul>
   *   <li>A.onConnect(A)</li>
   *   <li>A.onConnect(B)</li>
   *   <li>A.onConnect(C)</li>
   *   <li>B.onConnect(A)</li>
   *   <li>C.onnConnect(A)</li>
   * </ul>
   */
  void onConnect(Node node);

  /**
   * Called when a node is removed from the network
   * <br>
   * This is also called for the node itself, when it has been removed from its network.
   * Eg: if node A is removed from a network with nodes A, B, and C
   * <ul>
   *   <li>A.onDisconnect(A)</li>
   *   <li>B.onDisconnect(A)</li>
   *   <li>C.onDisconnect(A)</li>
   * </ul>
   * @param node
   */
  void onDisconnect(Node node);

  /**
   * Generic message handler. Called when this environments {@link Node} receives a message that was
   * sent via one of the <tt>send</tt> methods in the {@link Network} or the <tt>Node</tt> itself
   * @param message the message to handle
   */
  void onMessage(Message message);
}
