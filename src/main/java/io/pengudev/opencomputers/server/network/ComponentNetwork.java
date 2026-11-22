package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Network;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import java.util.*;

/**
 * A connected graph of nodes. Every node is in at most one network, and a network always holds
 * exactly the nodes of one connected component of the graph: connecting nodes of two networks
 * merges them, and removing a node or an edge that splits the graph splits the network.
 *
 * <p>
 * Networks notify the hosts of their nodes about connects and disconnects according to the
 * nodes' {@link Visibility reachability}. They also act as the distributor for the energy buffers
 * of all connector nodes in them. Graph operations must happen on the server thread; the energy
 * methods are thread safe.
 */
public final class ComponentNetwork implements Network {

    private final Map<String, Vertex> data;
    private final List<PowerNode> connectors = new ArrayList<>();

    // Running total of all connector buffers in this network, updated by PowerBuffer as well.
    double globalBuffer;
    double globalBufferSize;

    /** Creates a new network holding only the specified node. */
    ComponentNetwork(NodeImpl node) {
        this.data = new LinkedHashMap<>();
        addNew(node);
        node.onConnect(node);
    }

    /** Creates a network for a part split off another network. */
    private ComponentNetwork(Map<String, Vertex> subGraph) {
        this.data = subGraph;
        for (Vertex vertex : data.values()) {
            if (vertex.node instanceof PowerNode connector) {
                addConnector(connector);
            }
            vertex.node.network = this;
        }
    }

    static boolean ignorePower() {
        return ConfigModules.get(PowerConfig.class).ignorePower;
    }

    // ----------------------------------------------------------------------- //

    /**
     * Changes the address of a node in this network, e.g. when it loads its saved address after it
     * was already added. Hosts don't expect their address to change, so the node is removed and
     * reconnected to its neighbors.
     */
    void remap(NodeImpl remappedNode, String newAddress) {
        Vertex vertex = data.get(remappedNode.address);
        if (vertex == null || vertex.node != remappedNode) {
            throw new AssertionError("Node believes it belongs to a network it doesn't.");
        }
        List<NodeImpl> neighbors = vertex.neighbors();
        remappedNode.remove();
        remappedNode.address = newAddress;
        if (neighbors.isEmpty()) {
            new ComponentNetwork(remappedNode);
        } else {
            for (NodeImpl neighbor : neighbors) {
                neighbor.connect(remappedNode);
            }
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean connect(Node nodeA, Node nodeB) {
        NodeImpl a = asImpl(nodeA, "nodeA");
        NodeImpl b = asImpl(nodeB, "nodeB");
        if (a == b) {
            throw new IllegalArgumentException("Cannot connect a node to itself.");
        }

        boolean containsA = contains(a);
        boolean containsB = contains(b);
        if (!containsA && !containsB) {
            throw new IllegalArgumentException(
                    "At least one of the nodes must already be in this network.");
        }

        if (containsA && containsB) {
            // Both nodes are in the network already, but there's a new connection between them. This
            // happens when
            // a new node connects to multiple nodes of an existing network one after another.
            Vertex vertexA = vertex(a);
            Vertex vertexB = vertex(b);
            if (vertexA.edgeTo(vertexB) != null) {
                return false; // That connection already exists.
            }
            new Edge(vertexA, vertexB);
            if (a.reachability() == Visibility.Neighbors) {
                b.onConnect(a);
            }
            if (b.reachability() == Visibility.Neighbors) {
                a.onConnect(b);
            }
            return true;
        }
        return containsA ? add(vertex(a), b) : add(vertex(b), a);
    }

    @Override
    public boolean disconnect(Node nodeA, Node nodeB) {
        NodeImpl a = asImpl(nodeA, "nodeA");
        NodeImpl b = asImpl(nodeB, "nodeB");
        if (a == b) {
            throw new IllegalArgumentException("Cannot disconnect a node from itself.");
        }
        if (!contains(a) || !contains(b)) {
            throw new IllegalArgumentException("Both of the nodes must be in this network.");
        }

        Edge edge = vertex(a).edgeTo(vertex(b));
        if (edge == null) {
            return false; // That connection doesn't exist.
        }
        handleSplit(edge.remove());
        if (edge.left.node.reachability() == Visibility.Neighbors) {
            edge.right.node.onDisconnect(edge.left.node);
        }
        if (edge.right.node.reachability() == Visibility.Neighbors) {
            edge.left.node.onDisconnect(edge.right.node);
        }
        return true;
    }

    @Override
    public boolean remove(Node node) {
        NodeImpl removed = asImpl(node, "node");
        Vertex entry = data.get(removed.address);
        if (entry == null || entry.node != removed) {
            return false;
        }
        data.remove(removed.address);
        if (removed instanceof PowerNode connector) {
            removeConnector(connector);
        }
        removed.network = null;
        // Neighbors must be read before removing the vertex, which unlinks its edges.
        List<NodeImpl> neighbors = entry.neighbors();
        List<Map<String, Vertex>> subGraphs = entry.remove();

        List<NodeImpl> targets = new ArrayList<>();
        targets.add(removed);
        switch (removed.reachability()) {
            case None -> {}
            case Neighbors -> targets.addAll(neighbors);
            case Network -> subGraphs.forEach(graph -> graph.values().forEach(v -> targets.add(v.node)));
        }
        handleSplit(subGraphs);
        for (NodeImpl target : targets) {
            target.onDisconnect(removed);
        }
        return true;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Node node(String address) {
        Vertex vertex = data.get(address);
        return vertex == null ? null : vertex.node;
    }

    @Override
    public Iterable<Node> nodes() {
        return List.copyOf(nodeList());
    }

    /** The nodes reachable from the specified node, i.e. the nodes the node may send messages to. */
    @Override
    public Iterable<Node> nodes(Node reference) {
        return List.copyOf(reachableNodes(reference));
    }

    @Override
    public Iterable<Node> neighbors(Node node) {
        Vertex vertex = node == null ? null : data.get(node.address());
        if (vertex == null || vertex.node != node) {
            throw new IllegalArgumentException("Node must be in this network.");
        }
        return List.copyOf(vertex.neighbors());
    }

    private List<NodeImpl> nodeList() {
        List<NodeImpl> nodes = new ArrayList<>(data.size());
        for (Vertex vertex : data.values()) {
            nodes.add(vertex.node);
        }
        return nodes;
    }

    private Set<Node> neighborSet(Node node) {
        Set<Node> set = Collections.newSetFromMap(new IdentityHashMap<>());
        neighbors(node).forEach(set::add);
        return set;
    }

    /** Nodes the reference node can reach, based on their reachability. */
    private List<NodeImpl> reachableNodes(Node reference) {
        Set<Node> referenceNeighbors = neighborSet(reference);
        List<NodeImpl> result = new ArrayList<>();
        for (NodeImpl node : nodeList()) {
            if (node != reference && (node.reachability() == Visibility.Network ||
                    (node.reachability() == Visibility.Neighbors && referenceNeighbors.contains(node)))) {
                result.add(node);
            }
        }
        return result;
    }

    /** Nodes that can reach the reference node, based on its reachability. */
    private List<NodeImpl> reachingNodes(Node reference) {
        List<NodeImpl> result = new ArrayList<>();
        switch (reference.reachability()) {
            case Network -> {
                for (NodeImpl node : nodeList()) {
                    if (node != reference) result.add(node);
                }
            }
            case Neighbors -> {
                Set<Node> referenceNeighbors = neighborSet(reference);
                for (NodeImpl node : nodeList()) {
                    if (node != reference && referenceNeighbors.contains(node)) result.add(node);
                }
            }
            case None -> {}
        }
        return result;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void sendToAddress(Node source, String target, String name, Object... data) {
        checkSource(source);
        Vertex vertex = this.data.get(target);
        if (vertex != null && vertex.node.canBeReachedFrom(source)) {
            send(source, List.of(vertex.node), name, data);
        }
    }

    @Override
    public void sendToNeighbors(Node source, String name, Object... data) {
        checkSource(source);
        List<Node> targets = new ArrayList<>();
        for (Node neighbor : neighbors(source)) {
            if (neighbor.reachability() != Visibility.None) {
                targets.add(neighbor);
            }
        }
        send(source, targets, name, data);
    }

    @Override
    public void sendToReachable(Node source, String name, Object... data) {
        checkSource(source);
        send(source, reachableNodes(source), name, data);
    }

    @Override
    public void sendToVisible(Node source, String name, Object... data) {
        checkSource(source);
        List<Node> targets = new ArrayList<>();
        for (NodeImpl node : reachableNodes(source)) {
            if (node instanceof Component component && component.canBeSeenFrom(source)) {
                targets.add(node);
            }
        }
        send(source, targets, name, data);
    }

    private void checkSource(Node source) {
        if (source == null || source.network() != this) {
            throw new IllegalArgumentException("Source node must be in this network.");
        }
    }

    private static void send(Node source, List<? extends Node> targets, String name, Object[] data) {
        NetworkMessage message = new NetworkMessage(source, name, data);
        for (Node target : targets) {
            target.host().onMessage(message);
            if (message.isAborted()) {
                break;
            }
        }
    }

    // ----------------------------------------------------------------------- //

    private static NodeImpl asImpl(Node node, String name) {
        if (node == null) {
            throw new NullPointerException(name);
        }
        if (!(node instanceof NodeImpl impl)) {
            throw new IllegalArgumentException("Nodes must be created through the network API.");
        }
        return impl;
    }

    private boolean contains(NodeImpl node) {
        if (node.network != this) {
            return false;
        }
        Vertex vertex = data.get(node.address);
        return vertex != null && vertex.node == node;
    }

    private Vertex vertex(NodeImpl node) {
        return data.get(node.address);
    }

    private Vertex addNew(NodeImpl node) {
        Vertex vertex = new Vertex(node);
        if (node.address == null || data.containsKey(node.address)) {
            node.address = UUID.randomUUID().toString();
        }
        data.put(node.address, vertex);
        if (node instanceof PowerNode connector) {
            addConnector(connector);
        }
        node.network = this;
        return vertex;
    }

    /** A queued notification: each target's host gets {@code onConnect(node)}. */
    private record Connect(NodeImpl node, List<NodeImpl> targets) {}

    /** Connects {@code addedNode}, which is not in this network, to {@code oldNode}, which is. */
    private boolean add(Vertex oldNode, NodeImpl addedNode) {
        // Queue onConnect calls so that side effects of the callbacks can't interfere with the graph
        // update.
        List<Connect> connects = new ArrayList<>();

        if (addedNode.network == null) {
            // A new node joins this network.
            Vertex newNode = addNew(addedNode);
            new Edge(oldNode, newNode);
            switch (addedNode.reachability()) {
                case None -> connects.add(new Connect(addedNode, List.of(addedNode)));
                case Neighbors -> {
                    List<NodeImpl> targets = new ArrayList<>();
                    targets.add(addedNode);
                    targets.addAll(newNode.neighbors());
                    connects.add(new Connect(addedNode, targets));
                    for (NodeImpl node : reachingNodes(addedNode)) {
                        connects.add(new Connect(node, List.of(addedNode)));
                    }
                }
                case Network -> {
                    // Explicitly notify the added node itself first.
                    List<NodeImpl> targets = new ArrayList<>();
                    targets.add(addedNode);
                    for (NodeImpl node : nodeList()) {
                        if (node != addedNode) targets.add(node);
                    }
                    connects.add(new Connect(addedNode, targets));
                    for (NodeImpl node : reachingNodes(addedNode)) {
                        connects.add(new Connect(node, List.of(addedNode)));
                    }
                }
            }

            // The added node's host may add more (internal) nodes to the network when it gets connected,
            // e.g. a
            // computer case connecting its components. Notify it right away, then make sure everything in
            // the
            // network, including those internal nodes, learns about every network-visible node. Without
            // this a
            // screen next to a case could miss the case's graphics card
            // (MightyPirates/OpenComputers#2962).
            // Hosts must therefore handle repeated onConnect calls for the same node.
            addedNode.onConnect(addedNode);
            List<NodeImpl> nodes = nodeList();
            for (NodeImpl node : nodes) {
                if (node.reachability() == Visibility.Network) {
                    connects.add(new Connect(node, nodes));
                }
            }
        } else {
            // The added node is in another network: merge that network into this one.
            ComponentNetwork otherNetwork = addedNode.network;
            ComponentNetwork mergedNetwork = readdressDuplicates(otherNetwork);

            // Re-addressing can kick the added node from its network (via onConnect callbacks), so make
            // sure it's
            // still in the network we're about to merge. If it isn't, start over.
            if (addedNode.network != null && addedNode.network == mergedNetwork) {
                if (addedNode.reachability() == Visibility.Neighbors) {
                    connects.add(new Connect(addedNode, List.of(oldNode.node)));
                }
                if (oldNode.node.reachability() == Visibility.Neighbors) {
                    connects.add(new Connect(oldNode.node, List.of(addedNode)));
                }

                List<NodeImpl> oldNodes = nodeList();
                List<NodeImpl> newNodes = mergedNetwork.nodeList();
                for (NodeImpl node : newNodes) {
                    if (node.reachability() == Visibility.Network) {
                        connects.add(new Connect(node, oldNodes));
                    }
                }
                for (NodeImpl node : oldNodes) {
                    if (node.reachability() == Visibility.Network) {
                        connects.add(new Connect(node, newNodes));
                    }
                }

                synchronized (this) {
                    data.putAll(mergedNetwork.data);
                    connectors.addAll(mergedNetwork.connectors);
                    globalBuffer += mergedNetwork.globalBuffer;
                    globalBufferSize += mergedNetwork.globalBufferSize;
                    for (Vertex vertex : mergedNetwork.data.values()) {
                        if (vertex.node instanceof PowerNode connector) {
                            connector.power().distributor = this;
                        }
                        vertex.node.network = this;
                    }
                    mergedNetwork.data.clear();
                    mergedNetwork.connectors.clear();
                }

                new Edge(oldNode, vertex(addedNode));
            } else {
                add(oldNode, addedNode);
            }
        }

        for (Connect connect : connects) {
            for (NodeImpl target : connect.targets()) {
                target.onConnect(connect.node());
            }
        }
        return true;
    }

    /**
     * Gives the nodes of the other network whose addresses are already used in this network new
     * addresses. This should never happen in normal operation, but can when NBT editing or cloning
     * blocks (e.g. with WorldEdit). Hosts don't expect their address to change, so the nodes are
     * removed and reconnected, which may break things slightly (a running computer will most likely
     * crash).
     *
     * @return the network to merge, which may differ from the passed one, as re-adding nodes can
     *         split it.
     */
    private ComponentNetwork readdressDuplicates(ComponentNetwork otherNetwork) {
        List<Vertex> duplicates = new ArrayList<>();
        for (Map.Entry<String, Vertex> entry : otherNetwork.data.entrySet()) {
            if (data.containsKey(entry.getKey())) {
                duplicates.add(entry.getValue());
            }
        }
        if (duplicates.isEmpty()) {
            return otherNetwork;
        }

        for (Vertex vertex : duplicates) {
            NodeImpl node = vertex.node;
            List<NodeImpl> neighbors = vertex.neighbors();

            String newAddress;
            do {
                newAddress = UUID.randomUUID().toString();
            } while (data.containsKey(newAddress) || otherNetwork.data.containsKey(newAddress));

            // This may split the other network, which is why the caller has to check which network the
            // added
            // node is in afterwards.
            node.remove();
            node.address = newAddress;
            new ComponentNetwork(node);

            if (newAddress.equals(node.address)) {
                for (NodeImpl neighbor : neighbors) {
                    if (neighbor.network != null) {
                        neighbor.connect(node);
                    }
                }
            } else {
                OpenComputers.log()
                        .error(
                                "Node {} changed its address while being re-addressed. Removing it from " +
                                        "the network.",
                                node);
                node.remove();
            }
        }
        return duplicates.get(0).node.network;
    }

    /** Splits this network if removing a node or an edge separated the graph into multiple parts. */
    private void handleSplit(List<Map<String, Vertex>> subGraphs) {
        if (subGraphs.size() <= 1) {
            return;
        }
        List<List<NodeImpl>> nodes = new ArrayList<>();
        List<List<NodeImpl>> visibleNodes = new ArrayList<>();
        for (Map<String, Vertex> graph : subGraphs) {
            List<NodeImpl> graphNodes = new ArrayList<>();
            List<NodeImpl> graphVisibleNodes = new ArrayList<>();
            for (Vertex vertex : graph.values()) {
                graphNodes.add(vertex.node);
                if (vertex.node.reachability() == Visibility.Network) {
                    graphVisibleNodes.add(vertex.node);
                }
            }
            nodes.add(graphNodes);
            visibleNodes.add(graphVisibleNodes);
        }

        // This network keeps the first part, the others become new networks.
        synchronized (this) {
            data.clear();
            connectors.clear();
            globalBuffer = 0;
            globalBufferSize = 0;
            data.putAll(subGraphs.get(0));
            for (Vertex vertex : data.values()) {
                if (vertex.node instanceof PowerNode connector) {
                    addConnector(connector);
                }
            }
        }
        for (int i = 1; i < subGraphs.size(); i++) {
            new ComponentNetwork(subGraphs.get(i));
        }

        for (int indexA = 0; indexA < subGraphs.size(); indexA++) {
            for (int indexB = indexA + 1; indexB < subGraphs.size(); indexB++) {
                for (NodeImpl visible : visibleNodes.get(indexA)) {
                    for (NodeImpl node : nodes.get(indexB)) node.onDisconnect(visible);
                }
                for (NodeImpl visible : visibleNodes.get(indexB)) {
                    for (NodeImpl node : nodes.get(indexA)) node.onDisconnect(visible);
                }
            }
        }
    }

    // ----------------------------------------------------------------------- //
    // Energy distribution

    synchronized void addConnector(PowerNode connector) {
        PowerBuffer power = connector.power();
        if (power.localBufferSize > 0) {
            assert !connectors.contains(connector);
            connectors.add(connector);
            globalBuffer += power.localBuffer;
            globalBufferSize += power.localBufferSize;
        }
        power.distributor = this;
    }

    synchronized void removeConnector(PowerNode connector) {
        PowerBuffer power = connector.power();
        if (power.localBufferSize > 0) {
            assert connectors.contains(connector);
            connectors.remove(connector);
            globalBuffer -= power.localBuffer;
            globalBufferSize -= power.localBufferSize;
        }
    }

    /**
     * Spreads the delta across the connector buffers in this network.
     *
     * @return the part of the delta that could not be applied
     */
    synchronized double changeBuffer(double delta) {
        if (delta == 0) {
            return 0;
        }
        if (ignorePower()) {
            return delta < 0 ? 0 : delta;
        }
        double oldBuffer = globalBuffer;
        globalBuffer = Math.min(Math.max(globalBuffer + delta, 0), globalBufferSize);
        if (globalBuffer == oldBuffer) {
            return delta;
        }
        if (delta < 0) {
            double remaining = -delta;
            for (PowerNode connector : connectors) {
                if (remaining <= 0) break;
                PowerBuffer power = connector.power();
                if (power.localBuffer > 0) {
                    if (power.localBuffer < remaining) {
                        remaining -= power.localBuffer;
                        power.localBuffer = 0;
                    } else {
                        power.localBuffer -= remaining;
                        remaining = 0;
                    }
                }
            }
            return -remaining;
        } else {
            double remaining = delta;
            for (PowerNode connector : connectors) {
                if (remaining <= 0) break;
                PowerBuffer power = connector.power();
                if (power.localBuffer < power.localBufferSize) {
                    double space = power.localBufferSize - power.localBuffer;
                    if (space < remaining) {
                        remaining -= space;
                        power.localBuffer = power.localBufferSize;
                    } else {
                        power.localBuffer += remaining;
                        remaining = 0;
                    }
                }
            }
            return remaining;
        }
    }

    // ----------------------------------------------------------------------- //
    // Graph structure

    private static final class Vertex {

        final NodeImpl node;
        final List<Edge> edges = new ArrayList<>();

        Vertex(NodeImpl node) {
            this.node = node;
        }

        Edge edgeTo(Vertex other) {
            for (Edge edge : edges) {
                if (edge.isBetween(this, other)) {
                    return edge;
                }
            }
            return null;
        }

        List<NodeImpl> neighbors() {
            List<NodeImpl> result = new ArrayList<>(edges.size());
            for (Edge edge : edges) {
                result.add(edge.other(this).node);
            }
            return result;
        }

        /** Unlinks this vertex from its neighbors and returns the graphs they now form. */
        List<Map<String, Vertex>> remove() {
            List<Vertex> neighbors = new ArrayList<>(edges.size());
            for (Edge edge : edges) {
                Vertex other = edge.other(this);
                other.edges.remove(edge);
                neighbors.add(other);
            }
            edges.clear();
            return searchGraphs(neighbors);
        }

        @Override
        public String toString() {
            return node + " [" + edges.size() + "]";
        }
    }

    private static final class Edge {

        final Vertex left;
        final Vertex right;

        Edge(Vertex left, Vertex right) {
            this.left = left;
            this.right = right;
            left.edges.add(this);
            right.edges.add(this);
        }

        Vertex other(Vertex side) {
            return side == left ? right : left;
        }

        boolean isBetween(Vertex a, Vertex b) {
            return (a == left && b == right) || (a == right && b == left);
        }

        /**
         * Unlinks this edge and returns the graphs its two ends now form (one, unless it was a bridge).
         */
        List<Map<String, Vertex>> remove() {
            left.edges.remove(this);
            right.edges.remove(this);
            return searchGraphs(List.of(left, right));
        }
    }

    /**
     * Collects the connected graphs containing the specified vertices, one graph per distinct graph.
     */
    private static List<Map<String, Vertex>> searchGraphs(List<Vertex> seeds) {
        Set<Vertex> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Map<String, Vertex>> graphs = new ArrayList<>();
        for (Vertex seed : seeds) {
            if (!seen.add(seed)) {
                continue;
            }
            Map<String, Vertex> graph = new LinkedHashMap<>();
            Deque<Vertex> queue = new ArrayDeque<>();
            queue.add(seed);
            while (!queue.isEmpty()) {
                Vertex vertex = queue.poll();
                graph.put(vertex.node.address, vertex);
                for (Edge edge : vertex.edges) {
                    Vertex other = edge.other(vertex);
                    if (seen.add(other)) {
                        queue.add(other);
                    }
                }
            }
            graphs.add(graph);
        }
        return graphs;
    }
}
