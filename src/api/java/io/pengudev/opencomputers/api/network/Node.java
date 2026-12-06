package io.pengudev.opencomputers.api.network;

import io.pengudev.opencomputers.api.Persistable;

/**
 * A single node in a {@link Network} <br>
 * All nodes in a network have a unique address; the network will generate a unique address and
 * assign it to new nodes as they are added. <em>Important</em>: do not create your own
 * implementations of this interface. Use the factory methods in the network API to create new node
 * instances and store them in your environment.
 */
public interface Node extends Persistable {

  /** The environment hosting this node */
  Environment host();

  /**
   * The reachability of this node. <br>
   * Used by the network to determine which system messages to deliver.
   */
  Visibility reachability();

  /** The address of the node */
  String address();

  /** The network this node is currently in. */
  Network network();

  // ----------------------------------------------------------------------- //

  /**
   * Checks whether this node is a neighbor of the specified node
   *
   * @param other the node to check for
   * @return whether this node is directly connected to the other node
   */
  boolean isNeighborOf(Node other);

  /**
   * Checks whether this node can be reached from the specified node
   *
   * @param other the node to check for
   * @return whether this node can be reached from the specified node
   */
  boolean canBeReachedFrom(Node other);

  /**
   * Get the list of neighbor nodes
   *
   * @return the list of nodes directly connected to this node
   */
  Iterable<Node> neighbors();

  /**
   * Get the list of nodes reachable from this node, based on their {@link #reachability()}
   *
   * @return the list of nodes reachable from this node
   */
  Iterable<Node> reachableNodes();

  // ----------------------------------------------------------------------- //

  /**
   * Connects the specified node to this node
   *
   * @param node the node to connect to this node
   */
  void connect(Node node);

  /**
   * Disconnects the specified node from this node
   *
   * @param node the node to disconnect from this node
   */
  void disconnect(Node node);

  /** Removes this node from its network */
  void remove();

  // ----------------------------------------------------------------------- //

  /**
   * Send a message to a node with the specified address
   *
   * @param target the address of the node to send the message to
   * @param name the name of the message
   * @param data the data to send along with the message
   */
  void sendToAddress(String target, String name, Object... data);

  /**
   * Send a message to all neighbors of this node
   *
   * @param name the name of the message
   * @param data the data to send along with the message
   */
  void sendToNeighbors(String name, Object... data);

  /**
   * Send a message to all nodes reachable from this node
   *
   * @param name the name of the message
   * @param data the data to send along with the message
   */
  void sendToReachable(String name, Object... data);

  /**
   * Send a message to all nodes visible from this node
   *
   * @param name the name of the message
   * @param data the data to send along with the message
   */
  void sendToVisible(String name, Object... data);
}
