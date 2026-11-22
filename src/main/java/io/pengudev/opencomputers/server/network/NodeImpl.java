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

    // Both are assigned by the network this node is added to.
    String address;
    ComponentNetwork network;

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

    @Override
    public boolean isNeighborOf(Node other) {
        if (!isInSameNetwork(other)) {
            return false;
        }
        for (Node neighbor : network.neighbors(this)) {
            if (neighbor == other) {
                return true;
            }
        }
        return false;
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
        return network == null ? List.of() : network.neighbors(this);
    }

    @Override
    public Iterable<Node> reachableNodes() {
        return network == null ? List.of() : network.nodes(this);
    }

    // ----------------------------------------------------------------------- //

    // A node should be in a network before it connects to another node, but some mods create nodes and connect
    // them before the network is ready. Don't crash on that: the nodes get connected once the network is created.
    @Override
    public void connect(Node node) {
        if (network != null) {
            network.connect(this, node);
        }
    }

    @Override
    public void disconnect(Node node) {
        if (network != null && isInSameNetwork(node)) {
            network.disconnect(this, node);
        }
    }

    @Override
    public void remove() {
        if (network != null) {
            network.remove(this);
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void sendToAddress(String target, String name, Object... data) {
        if (network != null) {
            network.sendToAddress(this, target, name, data);
        }
    }

    @Override
    public void sendToNeighbors(String name, Object... data) {
        if (network != null) {
            network.sendToNeighbors(this, name, data);
        }
    }

    @Override
    public void sendToReachable(String name, Object... data) {
        if (network != null) {
            network.sendToReachable(this, name, data);
        }
    }

    @Override
    public void sendToVisible(String name, Object... data) {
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
        return network != null && other != null && network == other.network();
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        if (nbt.contains(TAG_ADDRESS, Tag.TAG_STRING)) {
            String newAddress = nbt.getString(TAG_ADDRESS);
            if (!newAddress.isEmpty() && !newAddress.equals(address)) {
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
