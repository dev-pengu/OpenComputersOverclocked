package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Network;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.List;

/**
 * Plain network node. Created through {@link NetworkAPIImpl#newNode}; its address and network are managed by
 * {@link ComponentNetwork}.
 */
public class NodeImpl implements Node {

    private static final String TAG_ADDRESS = "address";

    private final Environment host;
    private final Visibility reachability;

    String address;
    volatile ComponentNetwork network;
    volatile NodeImpl[] links = ComponentNetwork.NO_NODES;

    NodeImpl(Environment host, Visibility reachability) {
        this.host = host;
        this.reachability = reachability;
    }

    @Override
    public Environment host() {
        return host;
    }

    @Override
    public Visibility reachability() {
        return reachability;
    }

    @Override
    public String address() {
        return address;
    }

    @Override
    public Network network() {
        return network;
    }

    // ----------------------------------------------------------------------- //

    /** Checked on every component call, so it allocates nothing and doesn't look anything up. */
    @Override
    public boolean isNeighborOf(Node other) {
        return other instanceof NodeImpl node && isInSameNetwork(other) && ComponentNetwork.areLinked(this, node);
    }

    @Override
    public boolean canBeReachedFrom(Node other) {
        return switch (reachability) {
            case None -> false;
            case Neighbors -> isNeighborOf(other);
            case Network -> isInSameNetwork(other);
        };
    }

    @Override
    public Iterable<Node> neighbors() {
        ComponentNetwork network = this.network;
        return network == null ? List.of() : network.neighbors(this);
    }

    @Override
    public Iterable<Node> reachableNodes() {
        ComponentNetwork network = this.network;
        return network == null ? List.of() : network.nodes(this);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void connect(Node node) {
        ComponentNetwork network = this.network;
        if (network != null) {
            network.connect(this, node);
        }
    }

    @Override
    public void disconnect(Node node) {
        ComponentNetwork network = this.network;
        if (network != null && network == node.network()) {
            network.disconnect(this, node);
        }
    }

    @Override
    public void remove() {
        ComponentNetwork network = this.network;
        if (network != null) {
            network.remove(this);
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void sendToAddress(String target, String name, Object... data) {
        ComponentNetwork network = this.network;
        if (network != null) {
            network.sendToAddress(this, target, name, data);
        }
    }

    @Override
    public void sendToNeighbors(String name, Object... data) {
        ComponentNetwork network = this.network;
        if (network != null) {
            network.sendToNeighbors(this, name, data);
        }
    }

    @Override
    public void sendToReachable(String name, Object... data) {
        ComponentNetwork network = this.network;
        if (network != null) {
            network.sendToReachable(this, name, data);
        }
    }

    @Override
    public void sendToVisible(String name, Object... data) {
        ComponentNetwork network = this.network;
        if (network != null) {
            network.sendToVisible(this, name, data);
        }
    }

    // ----------------------------------------------------------------------- //

    /** Forwards to the host, logging instead of propagating errors so one bad host can't break the network. */
    void onConnect(Node node) {
        try {
            host.onConnect(node);
        } catch (Throwable t) {
            OpenComputers.log().warn("A component of type '{}' threw an error while being connected to the " +
                    "component network.", host.getClass().getName(), t);
        }
    }

    /** Forwards to the host, logging instead of propagating errors so one bad host can't break the network. */
    void onDisconnect(Node node) {
        try {
            host.onDisconnect(node);
        } catch (Throwable t) {
            OpenComputers.log().warn("A component of type '{}' threw an error while being disconnected from the " +
                    "component network.", host.getClass().getName(), t);
        }
    }

    private boolean isInSameNetwork(Node other) {
        ComponentNetwork network = this.network;
        return network != null && other != null && network == other.network();
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        if (nbt.contains(TAG_ADDRESS, Tag.TAG_STRING)) {
            String newAddress = nbt.getString(TAG_ADDRESS);
            if (!newAddress.isEmpty() && !newAddress.equals(address)) {
                ComponentNetwork network = this.network;
                if (network != null) {
                    network.remap(this, newAddress);
                } else {
                    address = newAddress;
                }
            }
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        if (address != null) {
            nbt.putString(TAG_ADDRESS, address);
        }
    }

    @Override
    public String toString() {
        return "Node(" + address + ", " + host + ")";
    }
}
