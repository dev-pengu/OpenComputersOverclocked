package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Packet;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The tunnels of linked cards: every card on a tunnel gets what the others on it send, at any distance and across
 * dimensions.
 */
public final class QuantumNetwork {

    /** An endpoint of a tunnel. */
    public interface QuantumNode {

        String tunnel();

        void receivePacket(Packet packet);
    }

    private static final Map<String, Set<QuantumNode>> TUNNELS = new HashMap<>();

    private QuantumNetwork() {}

    public static synchronized void add(QuantumNode node) {
        TUNNELS.computeIfAbsent(node.tunnel(), tunnel -> Collections.newSetFromMap(new WeakHashMap<>())).add(node);
    }

    public static synchronized void remove(QuantumNode node) {
        Set<QuantumNode> nodes = TUNNELS.get(node.tunnel());
        if (nodes != null) {
            nodes.remove(node);
            if (nodes.isEmpty()) {
                TUNNELS.remove(node.tunnel());
            }
        }
    }

    public static synchronized void clear() {
        TUNNELS.clear();
    }

    /** The endpoints of the tunnel, as a copy, so receivers may join or leave while they're sent to. */
    public static synchronized List<QuantumNode> endpoints(String tunnel) {
        Set<QuantumNode> nodes = TUNNELS.get(tunnel);
        return nodes == null ? List.of() : List.copyOf(nodes);
    }
}
