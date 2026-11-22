package io.pengudev.opencomputers.api.module;

import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;
import io.pengudev.opencomputers.api.network.builder.NodeBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** API Module for interacting with the network system */
public interface NetworkAPI {
  /**
   * Tries to add a block entity's network node(s) at the specified coordinates to adjacent
   * networks.
   *
   * @param blockEntity the block entity to initialize
   */
  void joinOrCreateNetwork(final BlockEntity blockEntity);

  /**
   * Creates a new network with the specified node as its initial node.
   *
   * @param node the node to create the network for
   * @throws IllegalArgumentException if the node already is in a network
   */
  void joinNewNetwork(final Node node);

  /**
   * Makes a wireless endpoint join the wireless network defined by the mod.
   *
   * @param endpoint the endpoint to register with the network
   */
  void joinWirelessNetwork(final WirelessEndpoint endpoint);

  /**
   * Updates a wireless endpoint in the wireless network.
   *
   * @param endpoint the endpoint for which to update the position
   */
  void updateWirelessNetwork(final WirelessEndpoint endpoint);

  /**
   * Removes a wireless endpoint from the wireless network.
   *
   * @param endpoint the endpoint to remove from the wireless network
   */
  void leaveWirelessNetwork(final WirelessEndpoint endpoint);

  /**
   * Removes a wireless endpoint from the wireless network of a specific dimension.
   *
   * @param endpoint the endpoint to remove from the wireless network
   * @param dimension the dimension with the wireless network to remove the endpoint from
   */
  void leaveWirelessNetwork(final WirelessEndpoint endpoint, ResourceKey<Level> dimension);

  /**
   * Sends a packet via the wireless network.
   *
   * @param source the endpoint that is sending the message
   * @param strength the signal strength with which to send the packet
   * @param packet the packet to send
   */
  void sendWirelessPacket(
      final WirelessEndpoint source, final double strength, final Packet packet);

  /**
   * Factory function for creating new nodes.
   *
   * @param host the environment the node is created for.
   * @param reachability the reachability of the node.
   * @return a new node builder.
   */
  NodeBuilder newNode(final Environment host, final Visibility reachability);

  /**
   * Creates a new network packet as it would be sent or received by a network card.
   *
   * @param source the address of the sending node.
   * @param destination the address of the destination, or <tt>null</tt> for a broadcast.
   * @param port the port to send the packet to.
   * @param data the payload of the packet.
   * @return the new packet.
   */
  Packet newPacket(String source, String destination, int port, Object[] data);

  /**
   * Re-creates a network packet from a previously stored state.
   *
   * @param nbt the tag to load the packet from.
   * @return the loaded packet.
   */
  Packet newPacket(final CompoundTag nbt);
}
