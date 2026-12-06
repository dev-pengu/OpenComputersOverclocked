package io.pengudev.opencomputers.api.network;

/**
 * Interface for interacting with networks
 * Computers and components form ad-hoc "networks" when placed next to each
 * other. They allow computers to communicate with the components attached to
 * them (and nodes amongst each other) by using the network as an index
 * structure.
 * <br>
 * There are three types of nodes:
 * <ul>
 * <li>{@link Node}, the most basic form.</li>
 * <li>{@link Component}, used to expose callbacks to user code.</li>
 * <li>{@link Connector}, used for consuming of producing energy.</li>
 * </ul>
 * <br>
 * <em>Important</em>: do <em>not</em> implement this interface yourself and create instances of
 * your own network implementation. Always use the methods provided in the network API to create and
 * join networks
 */
public interface Network {

  /**
   * Adds a new node connection in the network. At least one of the two networks must already be in
   * the network.
   * @param nodeA the first node
   * @param nodeB the second node
   * @return <tt>true</tt> if a new connection between the two nodes was added; <tt>false</tt> if
   * the connection already existed.
   * @throws IllegalArgumentException if neither node is in this network
   */
  boolean connect(Node nodeA, Node nodeB);

  /**
   * Removes a node connection in the network. Both nodes must be part of this network.
   * @param nodeA the first node
   * @param nodeB the second node
   * @return <tt>true</tt> if the connection was cut; <tt>false</tt> if there was none
   * @throws IllegalArgumentException if the nodes are not in this network
   */
  boolean disconnect(Node nodeA, Node nodeB);

  /**
   * Removes a node from the network. This should be called by nodes when they are destroyed
   * @param node the node to remove from the network
   * @return <tt>true</tt> if the node was removed; <tt>false</tt> if it wasn't in the network
   */
  boolean remove(Node node);

  // ----------------------------------------------------------------------- //

  /**
   * Get the network node with the specified address
   * @param address the address of the node to get
   * @return the node with the address
   */
  Node node(String address);

  /**
   * The list of all nodes in this network
   */
  Iterable<Node> nodes();

  /**
   * The list of addressed nodes in the network reachable by the specified node
   * @param reference the node to get the visible other nodes for
   * @return the nodes visible to the specified node
   */
  Iterable<Node> nodes(Node reference);

  /**
   * The list of nodes the specified node is directly connected to
   * @param node the node to get the neighbors for
   * @return a list of nodes the node is directly connected to
   * @throws IllegalArgumentException if the specified node is not in the network
   */
  Iterable<Node> neighbors(Node node);

  // ----------------------------------------------------------------------- //

  /**
   * Sends a message to the node with the specified address. Messages should have a unique name to
   * allow differentiating them when handling them in a network node.
   * @param source the node that sends the message
   * @param target the id of the node to send the message to
   * @param name the name of the message
   * @param data the message to send
   * @throws IllegalArgumentException if the source node is not in this network.
   */
  void sendToAddress(Node source, String target, String name, Object... data);

  /**
   * Sends a message to all addressed, visible neighbors of the source node
   * @param source the node that sends the message
   * @param name the name of the message
   * @param data the message to send
   * @throws IllegalArgumentException if the source node is not in this network.
   */
  void sendToNeighbors(Node source, String name, Object... data);

  /**
   * Sends a message to all addressed nodes reachable to the source node
   * @param source the node that sends the message
   * @param name the name of the message
   * @param data the message to send
   * @throws IllegalArgumentException if the source node is not in this network.
   */
  void sendToReachable(Node source, String name, Object... data);

  /**
   * Sends a message to all addressed nodes visible to the source node
   * @param source the node that sends the message
   * @param name the name of the message
   * @param data the message to send
   * @throws IllegalArgumentException if the source node is not in this network.
   */
  void sendToVisible(Node source, String name, Object... data);
}
