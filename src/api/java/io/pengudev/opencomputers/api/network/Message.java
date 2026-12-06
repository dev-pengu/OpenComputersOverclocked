package io.pengudev.opencomputers.api.network;

public interface Message {

  /**
   * The node that sent the message
   */
  Node source();

  /**
   * The name of this message
   */
  String name();

  /**
   * The additional values passed along with the message
   */
  Object[] data();

  /**
   * Stop further propagation of a broadcast message
   */
  void abort();
}
