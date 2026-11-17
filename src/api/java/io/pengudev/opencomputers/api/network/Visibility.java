package io.pengudev.opencomputers.api.network;

/**
 * Possible reachability values for nodes
 */
public enum Visibility {
  /**
   * Nodes neither send nor receive messages
   * <br>
   * Components cannot be seen nor reached
   */
  None,
  /**
   * Nodes receive messages only from nodes with which a direct connection exists. It can send
   * messages to all nodes visible to it.
   * <br>
   * Components can only be reached by computer(s) they are directly attached to.
   */
  Neighbors,
  /**
   * Nodes can receive messages from any node in the network, but can still only send messages to
   * all nodes visible to it.
   * <br>
   * Components are reachable by all computers in their network.
   */
  Network
}
