package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * The network debugger's node: joins the network of the block used on, and logs nodes joining and leaving it, and
 * the messages sent to it.
 */
public final class NetworkDebugger implements Environment {

    public static final NetworkDebugger INSTANCE = new NetworkDebugger();

    private @Nullable Node node;

    private NetworkDebugger() {}

    @Override
    public synchronized Node node() {
        if (node == null) {
            node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).create();
        }
        return node;
    }

    public synchronized void reconnect(Node... nodes) {
        Node node = node();
        node.remove();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(node);
        for (Node other : nodes) {
            if (other != null) {
                node.connect(other);
            }
        }
    }

    public synchronized void disconnect() {
        node().remove();
    }

    @Override
    public void onConnect(Node node) {
        OpenComputers.log().info("[NETWORK DEBUGGER] New node in network: {}", nodeInfo(node));
    }

    @Override
    public void onDisconnect(Node node) {
        OpenComputers.log().info("[NETWORK DEBUGGER] Node removed from network: {}", nodeInfo(node));
    }

    @Override
    public void onMessage(Message message) {
        OpenComputers.log().info("[NETWORK DEBUGGER] Received message: {name = {}, source = {}, data = {}}.",
                message.name(), nodeInfo(message.source()), Arrays.deepToString(message.data()));
    }

    static String nodeInfo(Node node) {
        StringBuilder info = new StringBuilder("{address = ").append(node.address())
                .append(", reachability = ").append(node.reachability().name());
        if (node instanceof Component component) {
            info.append(", type = component, name = ").append(component.name())
                    .append(", visibility = ").append(component.visibility().name());
        }
        if (node instanceof Connector connector) {
            info.append(", type = connector, buffer = ").append(connector.localBuffer())
                    .append(", bufferSize = ").append(connector.localBufferSize());
        }
        return info.append('}').toString();
    }
}
