package io.pengudev.opencomputers.api.network;

import net.minecraft.world.level.Level;

/**
 * Interface for wireless endpoints that can be registered with the internal wireless network
 * registry. Added to the wireless network via the network API.
 */
public interface WirelessEndpoint {

  /**
   * The X coordinate of the endpoint
   */
  int x();

  /**
   * The Y coordinate of the endpoint
   */
  int y();

  /**
   * The Z coordinate of the endpoint
   */
  int z();

  /**
   * The minecraft level this endpoint lives in
   */
  Level level();

  /**
   * Makes the endpoint receive a single packet
   * @param packet the packet to receive
   * @param sender the endpoint that sent the message. This is not necessarily the originating
   *               sender of the packet, just the last point it went through, such as an access point.
   */
  void receivePacket(Packet packet, WirelessEndpoint sender);
}
