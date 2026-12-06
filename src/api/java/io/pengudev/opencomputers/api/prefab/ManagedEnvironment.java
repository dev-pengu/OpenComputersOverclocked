package io.pengudev.opencomputers.api.prefab;

import io.pengudev.opencomputers.api.OpenComputersAPI;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import net.minecraft.nbt.CompoundTag;

/**
 * Simple base implementation of the <tt>ManagedEnvironment</tt> interface, so
 * unused methods don't clutter the implementing class.
 */
public abstract class ManagedEnvironment implements
    io.pengudev.opencomputers.api.network.ManagedEnvironment {

  // Should be initialized using setNode(api.Network.newNode()). See BlockEntityEnvironment.
  private Node _node;

  @Override
  public Node node() {
    return _node;
  }

  protected void setNode(Node value) {
    _node = value;
  }

  @Override
  public boolean canUpdate() {
    return false;
  }

  @Override
  public void update() {
  }

  @Override
  public void onConnect(final Node node) {
  }

  @Override
  public void onDisconnect(final Node node) {
  }

  @Override
  public void onMessage(final Message message) {
  }

  @Override
  public void load(CompoundTag nbt) {
    if (node() != null) {
      node().load(nbt.getCompound("node"));
    }
  }

  @Override
  public void save(CompoundTag nbt) {
    if (node() != null) {
      // Force joining a network when saving and we're not in one yet, so that
      // the address is embedded in the saved data that gets sent to the client,
      // so that that address can be used to associate components on server and
      // client (for example keyboard and screen/text buffer).
      if (node().address() == null) {
        OpenComputersAPI.get().network().joinNewNetwork(node());

        final CompoundTag nodeTag = new CompoundTag();
        node().save(nodeTag);
        nbt.put("node", nodeTag);

        node().remove();
      } else {
        final CompoundTag nodeTag = new CompoundTag();
        node().save(nodeTag);
        nbt.put("node", nodeTag);
      }
    }
  }
}
