package io.pengudev.opencomputers.api.network;

/**
 * Interface for nodes that act as power connectors between their networks and some power producer
 * or consumer.
 * <br>
 * For each connector a buffer is managed. Its size is initialized via the factory function in the
 * network API, but can also be configured. Its current fill level can be queried and manipulated.
 * <br>
 * Each connector can take two roles: a <em>producer</em>, supplying power into the network, or it
 * a <em>consumer</em>, removing power from the network to power something, or both.
 * <br>
 * To feed power into the network, fill up the buffer, to consume, take power from the buffer. The
 * network will balance the power between buffers connected to it
 */
public interface Connector extends Node {

  /**
   * The energy stored in the local buffer
   */
  double localBuffer();

  /**
   * The size of the local buffer
   */
  double localBufferSize();

  /**
   * The accumulative energy stored across all buffers in the node's network
   */
  double globalBuffer();

  /**
   * The accumulative size of all buffers in the node's network
   */
  double globalBufferSize();

  /**
   * Try to apply the specified delta to the <em>global</em> buffer. Can be used to apply reactionary
   * changes, eg: energy required to refresh the display of a screen can be applied as the same
   * delta each tick. If the specified delta cannot be completely applied, the remaining amount will
   * be returned.
   * @param delta the amount of energy to consume or store
   * @return the remainder of the delta that could not be applied
   */
  double changeBuffer(double delta);

  /**
   * Similar to {@link #changeBuffer(double)}, but will only store/consume if the entirety of the
   * amount would be applied
   * @param delta the amount of energy to consume or store
   * @return <tt>true</tt> if the energy was successfully consumed/stored; <tt>false</tt> otherwise
   */
  boolean tryChangeBuffer(double delta);

  /**
   * Change the size of the connectors local buffer
   * <br>
   * If the size is reduced, any excess energy is distributed across the other buffers in the network.
   * Any remaining excess will be lost.
   * @param size the new size of the local buffer
   */
  void setLocalBufferSize(double size);
}
