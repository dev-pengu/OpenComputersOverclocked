package io.pengudev.opencomputers.api.prefab;

import io.pengudev.opencomputers.api.OpenComputersAPI;
import io.pengudev.opencomputers.api.module.NetworkAPI;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BlockEntities can implement the {@link io.pengudev.opencomputers.api.network.Environment}
 * interface to allow them to interact with the component network, by providing a {@link
 * io.pengudev.opencomputers.api.network.Node} and connecting it to said network. <br>
 * Nodes in such a network can communicate with each other, or just use the network as an index
 * structure to find other nodes connected to them. <br>
 *  * Note: Your block should extend {@link EntityBlockEnvironment}
 */
public abstract class BlockEntityEnvironment extends BlockEntity implements Environment {
  /**
   * This must be set in subclasses to the node that is used to represent this block entity. <br>
   * You must only create new nodes using the factory method in the network API. <br>
   * For example:
   *
   * <pre>
   * // The first parameters to newNode is the host() of the node, which will
   * // usually be this tile entity. The second one is it's reachability,
   * // which determines how other nodes in the same network can query this
   * // node.
   * node = Network.newNode(this, Visibility.Network)
   *       // This call allows the node to consume energy from the
   *       // component network it is in and act as a consumer, or to
   *       // inject energy into that network and act as a producer.
   *       // If you do not need energy remove this call.
   *       .withConnector()
   *       // This call marks the tile entity as a component. This means you
   *       // can mark methods in it using the {@link io.pengudev.opencomputers.api.machine.Callback}
   *       // annotation, making them callable from user code. The first
   *       // parameter is the name by which the component will be known in
   *       // the computer, in this case it could be accessed as
   *       // <tt>component.example</tt>. The second parameter is the
   *       // component's visibility. This is like the node's reachability,
   *       // but only applies to computers. For example, network cards can
   *       // only be <em>seen</em> by the computer they're installed in, but
   *       // can be <em>reached</em> by all other network cards in the same
   *       // network. If you do not need callbacks remove this call.
   *       .withComponent("example", Visibility.Neighbors)
   *       // Finalizes the construction of the node and returns it.
   *       .create();
   * </pre>
   */
  protected Node node;

  // See serverTick()
  protected boolean addedToNetwork = false;

  protected BlockEntityEnvironment(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
    super(type, pos, blockState);
  }

  // ----------------------------------------------------------------------- //

  @Override
  public Node node() {
    return node;
  }

  @Override
  public void onConnect(final Node node) {
    // This is called when the call to Network.joinOrCreateNetwork(this) in
    // updateEntity was successful, in which case `node == this`.
    // This is also called for any other node that gets connected to the
    // network our node is in, in which case `node` is the added node.
    // If our node is added to an existing network, this is called for each
    // node already in said network.
  }

  @Override
  public void onDisconnect(Node node) {
    // This is called when this node is removed from its network when the
    // tile entity is removed from the world (see onChunkUnload() and
    // invalidate()), in which case `node == this`.
    // This is also called for each other node that gets removed from the
    // network our node is in, in which case `node` is the removed node.
    // If a net-split occurs this is called for each node that is no longer
    // connected to our node.
  }

  @Override
  public void onMessage(final Message message) {
    // This is used to deliver messages sent via node.sendToXYZ. Handle
    // messages at your own discretion. If you do not wish to handle a
    // message you should *not* throw an exception, though.
  }

  // ----------------------------------------------------------------------- //

  /** Called every server tick by the block's ticker. Subclasses that override must call super. */
  public void serverTick() {
    // On the first update, try to add our node to nearby networks. We do
    // this in the tick logic, not in onLoad(), because we need to access
    // neighboring block entities, which isn't safe while the chunk is loading.
    if (!addedToNetwork) {
      addedToNetwork = true;
      // Note that joinOrCreateNetwork will try to connect each of our
      // sided nodes to their respective neighbor (sided) node.
      OpenComputersAPI.get().network().joinOrCreateNetwork(this);
    }
  }

  @Override
  public void onChunkUnloaded() {
    super.onChunkUnloaded();
    // Make sure to remove the node from its network when its environment,
    // meaning this tile entity, gets unloaded.
    if (node != null) node.remove();
  }

  @Override
  public void setRemoved() {
    super.setRemoved();
    // Make sure to remove the node from its network when its environment,
    // meaning this tile entity, gets unloaded.
    if (node != null) node.remove();
  }

  // ----------------------------------------------------------------------- //

  @Override
  public void load(CompoundTag tag) {
    super.load(tag);
    // The host check may be superfluous for you. It's just there to allow
    // some special cases, where getNode() returns some node managed by
    // some other instance (for example when you have multiple internal
    // nodes in this tile entity).
    if (node != null && node.host() == this) {
      // This restores the node's address, which is required for networks
      // to continue working without interruption across loads. If the
      // node is a power connector this is also required to restore the
      // internal energy buffer of the node.
      node.load(tag.getCompound("oc:node"));
    }
  }

  @Override
  protected void saveAdditional(CompoundTag tag) {
    super.saveAdditional(tag);
    // See load() regarding host check
    if (node != null && node.host() == this) {
      final CompoundTag nodeNbt = new CompoundTag();
      node.save(nodeNbt);
      tag.put("oc:node", nodeNbt);
    }
  }
}
