package io.pengudev.opencomputers.api.network;

import net.minecraft.nbt.CompoundTag;

/**
 * Represent messages sent using a network card or wireless network card and can be relayed by the
 * switch and access point blocks.
 * <br>
 * <em>Important</em>: do <em>not</em> implement this interface. Use the factory methods in the
 * network API instead
 */
public interface Packet {

  /**
   * The address of the originating sender of this packet
   */
  String source();

  /**
   * The address of the destination of the packet. <tt>null</tt> for broadcast packets
   */
  String destination();

  /**
   * The port this packet is being sent to
   */
  int port();

  /**
   * The payload of the packet. It is best to use simple types to allow persisting the packet.
   */
  Object[] data();

  /**
   * The size of the packet's payload
   */
  int size();

  /**
   * the remaining 'time to live' for this packet. When a packet with a TTL of 0 is received it will
   * not be relayed by switches and access points.
   */
  int ttl();

  /**
   * Generates a copy of the packet, with a reduced ttl
   */
  Packet hop();

  /**
   * Saves the packet's data to the specified compound tag.
   * <br>
   * Restore a packet saved to NBT using the factory method in the network API
   * @param nbt the nbt to save the packet to
   */
  void save(CompoundTag nbt);
}
