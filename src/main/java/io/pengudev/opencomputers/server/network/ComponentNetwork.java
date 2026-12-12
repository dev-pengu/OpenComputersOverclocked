package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Network;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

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
 *
 * <p>
 * Reads are safe from any thread without locking, because machines look up components and check
 * whether they're adjacent from their worker threads, while the server thread changes the graph:
 * the address map is concurrent, and both each node's {@link NodeImpl#links neighbors} and the
 * network's {@link #nodeArray() node list} are arrays that are replaced on change, never modified.
 * The graph is stored as those arrays alone, without vertex or edge objects, to keep the memory
 * per node small.
 */
public final class ComponentNetwork implements Network {

    static final NodeImpl[] NO_NODES = new NodeImpl[0];

    private final Map<String, NodeImpl> data;
    private final List<PowerNode> connectors = new ArrayList<>();

    /** Changed whenever nodes join or leave, to tell outdated snapshots apart. Written on the server thread only. */
    private volatile int modCount;
    /** The nodes as of a {@link #modCount}, built when first needed after a change. */
    private volatile @Nullable Snapshot snapshot;

    private record Snapshot(int modCount, NodeImpl[] nodes) {}

    // Running total of all connector buffers in this network, updated by PowerBuffer as well.
    double globalBuffer;
    double globalBufferSize;

    /** Creates a new network holding only the specified node. */
    ComponentNetwork(NodeImpl node) {
        this.data = new ConcurrentHashMap<>(2);
        addNew(node);
        node.onConnect(node);
    }

    /** Creates a network for a part split off another network. */
    private ComponentNetwork(List<NodeImpl> part) {
        this.data = new ConcurrentHashMap<>(part.size());
        for (NodeImpl node : part) {
            data.put(node.address, node);
            if (node instanceof PowerNode connector) {
                addConnector(connector);
            }
            node.network = this;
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
        if (!contains(remappedNode)) {
            throw new AssertionError("Node believes it belongs to a network it doesn't.");
        }
        NodeImpl[] neighbors = remappedNode.links;
        remappedNode.remove();
        remappedNode.address = newAddress;
        if (neighbors.length == 0) {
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
            // happens when a new node connects to multiple nodes of an existing network one after another.
            if (areLinked(a, b)) {
                return false; // That connection already exists.
            }
            link(a, b);
            if (a.reachability() == Visibility.Neighbors) {
                b.onConnect(a);
            }
            if (b.reachability() == Visibility.Neighbors) {
                a.onConnect(b);
            }
            return true;
        }
        return containsA ? add(a, b) : add(b, a);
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

        if (!areLinked(a, b)) {
            return false; // That connection doesn't exist.
        }
        unlink(a, b);
        handleSplit(new NodeImpl[] { a, b });
        if (a.reachability() == Visibility.Neighbors) {
            b.onDisconnect(a);
        }
        if (b.reachability() == Visibility.Neighbors) {
            a.onDisconnect(b);
        }
        return true;
    }

    @Override
    public boolean remove(Node node) {
        NodeImpl removed = asImpl(node, "node");
        if (!contains(removed)) {
            return false;
        }
        data.remove(removed.address);
        changed();
        if (removed instanceof PowerNode connector) {
            removeConnector(connector);
        }
        removed.network = null;
        NodeImpl[] neighbors = removed.links;
        for (NodeImpl neighbor : neighbors) {
            removeLink(neighbor, removed);
        }
        removed.links = NO_NODES;

        // Everything that was in the network with the node, read before splitting moves parts elsewhere.
        NodeImpl[] remaining = removed.reachability() == Visibility.Network ? nodeArray() : NO_NODES;
        handleSplit(neighbors);
        removed.onDisconnect(removed);
        switch (removed.reachability()) {
            case None -> {}
            case Neighbors -> {
                for (NodeImpl neighbor : neighbors) {
                    neighbor.onDisconnect(removed);
                }
            }
            case Network -> {
                for (NodeImpl other : remaining) {
                    other.onDisconnect(removed);
                }
            }
        }
        return true;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public @Nullable Node node(String address) {
        return address == null ? null : data.get(address);
    }

    @Override
    public Iterable<Node> nodes() {
        return view(nodeArray());
    }

    /** The nodes reachable from the specified node, i.e. the nodes the node may send messages to. */
    @Override
    public Iterable<Node> nodes(Node reference) {
        NodeImpl from = member(reference);
        List<Node> result = new ArrayList<>();
        for (NodeImpl node : nodeArray()) {
            if (reaches(from, node)) {
                result.add(node);
            }
        }
        return result;
    }

    @Override
    public Iterable<Node> neighbors(Node node) {
        return view(member(node).links);
    }

    /**
     * The nodes in this network, as an array that's shared and must not be modified. Rebuilt after
     * nodes join or leave, the first time it's needed.
     */
    NodeImpl[] nodeArray() {
        int count = modCount;
        Snapshot current = snapshot;
        if (current != null && current.modCount() == count) {
            return current.nodes();
        }
        NodeImpl[] nodes = data.values().toArray(NO_NODES);
        // If nodes changed meanwhile, the count no longer matches and the next call builds a new one.
        snapshot = new Snapshot(count, nodes);
        return nodes;
    }

    /**
     * Marks the node list as outdated. Server thread only: the field is volatile so that other threads
     * see the new count, not because several threads write it, so the increment needn't be atomic.
     */
    @SuppressWarnings("NonAtomicOperationOnVolatileField")
    private void changed() {
        modCount++;
    }

    private static List<Node> view(NodeImpl[] nodes) {
        return Collections.unmodifiableList(Arrays.asList(nodes));
    }

    /** Whether the node can be reached from the reference node, based on its reachability. */
    private static boolean reaches(NodeImpl reference, NodeImpl node) {
        if (node == reference) {
            return false;
        }
        return switch (node.reachability()) {
            case Network -> true;
            case Neighbors -> areLinked(node, reference);
            case None -> false;
        };
    }

    /** Nodes that can reach the reference node, based on its reachability. */
    private NodeImpl[] reaching(NodeImpl reference) {
        return switch (reference.reachability()) {
            case Network -> others(nodeArray(), reference, false);
            case Neighbors -> reference.links;
            case None -> NO_NODES;
        };
    }

    /** The nodes without the excluded one, which comes first instead if {@code excludedFirst} is set. */
    private static NodeImpl[] others(NodeImpl[] nodes, NodeImpl excluded, boolean excludedFirst) {
        int contained = 0;
        for (NodeImpl node : nodes) {
            if (node == excluded) {
                contained = 1;
                break;
            }
        }
        NodeImpl[] result = new NodeImpl[nodes.length - contained + (excludedFirst ? 1 : 0)];
        int index = 0;
        if (excludedFirst) {
            result[index++] = excluded;
        }
        for (NodeImpl node : nodes) {
            if (node != excluded) {
                result[index++] = node;
            }
        }
        return result;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void sendToAddress(Node source, String target, String name, Object... data) {
        checkSource(source);
        NodeImpl node = target == null ? null : this.data.get(target);
        if (node != null && node.canBeReachedFrom(source)) {
            node.host().onMessage(new NetworkMessage(source, name, data));
        }
    }

    // The send methods deliver while iterating the shared, immutable arrays, so handlers may change
    // the network without affecting the delivery, and sending allocates nothing but the message.

    @Override
    public void sendToNeighbors(Node source, String name, Object... data) {
        NodeImpl from = checkSource(source);
        NetworkMessage message = new NetworkMessage(source, name, data);
        for (NodeImpl neighbor : from.links) {
            if (neighbor.reachability() != Visibility.None) {
                neighbor.host().onMessage(message);
                if (message.isAborted()) {
                    break;
                }
            }
        }
    }

    @Override
    public void sendToReachable(Node source, String name, Object... data) {
        NodeImpl from = checkSource(source);
        NetworkMessage message = new NetworkMessage(source, name, data);
        for (NodeImpl node : nodeArray()) {
            if (reaches(from, node)) {
                node.host().onMessage(message);
                if (message.isAborted()) {
                    break;
                }
            }
        }
    }

    @Override
    public void sendToVisible(Node source, String name, Object... data) {
        NodeImpl from = checkSource(source);
        NetworkMessage message = new NetworkMessage(source, name, data);
        for (NodeImpl node : nodeArray()) {
            if (reaches(from, node) && node instanceof Component component && component.canBeSeenFrom(source)) {
                node.host().onMessage(message);
                if (message.isAborted()) {
                    break;
                }
            }
        }
    }

    private NodeImpl checkSource(Node source) {
        if (source == null || source.network() != this) {
            throw new IllegalArgumentException("Source node must be in this network.");
        }
        return (NodeImpl) source;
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

    /** The node as a member of this network; throws if it isn't one. */
    private NodeImpl member(Node node) {
        if (!(node instanceof NodeImpl impl) || !contains(impl)) {
            throw new IllegalArgumentException("Node must be in this network.");
        }
        return impl;
    }

    private boolean contains(NodeImpl node) {
        String address = node.address;
        return node.network == this && address != null && data.get(address) == node;
    }

    private void addNew(NodeImpl node) {
        if (node.address == null || data.containsKey(node.address)) {
            node.address = UUID.randomUUID().toString();
        }
        data.put(node.address, node);
        changed();
        if (node instanceof PowerNode connector) {
            addConnector(connector);
        }
        node.network = this;
    }

    /** A queued notification: each target's host gets {@code onConnect(node)}. */
    private record Connect(NodeImpl node, NodeImpl[] targets) {}

    private static final List<NodeImpl> JOINED_DURING_CONNECT = new ArrayList<>();
    private static int connectDepth;

    /** Connects {@code addedNode}, which is not in this network, to {@code oldNode}, which is. */
    private boolean add(NodeImpl oldNode, NodeImpl addedNode) {
        // Queue onConnect calls so that side effects of the callbacks can't interfere with the graph
        // update.
        List<Connect> connects = new ArrayList<>();

        if (addedNode.network == null) {
            // A new node joins this network.
            addNew(addedNode);
            link(oldNode, addedNode);
            NodeImpl[] onlyAdded = { addedNode };
            switch (addedNode.reachability()) {
                case None -> connects.add(new Connect(addedNode, onlyAdded));
                case Neighbors -> {
                    connects.add(new Connect(addedNode, others(addedNode.links, addedNode, true)));
                    for (NodeImpl node : reaching(addedNode)) {
                        connects.add(new Connect(node, onlyAdded));
                    }
                }
                case Network -> {
                    // Explicitly notify the added node itself first.
                    connects.add(new Connect(addedNode, others(nodeArray(), addedNode, true)));
                    for (NodeImpl node : reaching(addedNode)) {
                        connects.add(new Connect(node, onlyAdded));
                    }
                }
            }

            // The added node's host may add more (internal) nodes to the network when it gets connected,
            // e.g. a computer case connecting its cards. Notify it right away; the nodes it adds join
            // through nested calls of this method, which tell everything about them as above.
            connectDepth++;
            try {
                addedNode.onConnect(addedNode);
            } finally {
                connectDepth--;
            }
            JOINED_DURING_CONNECT.add(addedNode);
        } else {
            // The added node is in another network: merge that network into this one.
            ComponentNetwork otherNetwork = addedNode.network;
            ComponentNetwork mergedNetwork = readdressDuplicates(otherNetwork);

            // Re-addressing can kick the added node from its network (via onConnect callbacks), so make
            // sure it's still in the network we're about to merge. If it isn't, start over.
            if (addedNode.network != null && addedNode.network == mergedNetwork) {
                if (addedNode.reachability() == Visibility.Neighbors) {
                    connects.add(new Connect(addedNode, new NodeImpl[] { oldNode }));
                }
                if (oldNode.reachability() == Visibility.Neighbors) {
                    connects.add(new Connect(oldNode, new NodeImpl[] { addedNode }));
                }

                NodeImpl[] oldNodes = nodeArray();
                NodeImpl[] newNodes = mergedNetwork.nodeArray();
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
                    for (NodeImpl node : newNodes) {
                        if (node instanceof PowerNode connector) {
                            connector.power().distributor = this;
                        }
                        node.network = this;
                    }
                    mergedNetwork.data.clear();
                    mergedNetwork.connectors.clear();
                }
                changed();
                mergedNetwork.changed();

                link(oldNode, addedNode);
            } else {
                add(oldNode, addedNode);
            }
        }

        for (Connect connect : connects) {
            for (NodeImpl target : connect.targets()) {
                target.onConnect(connect.node());
            }
        }
        if (connectDepth == 0 && !JOINED_DURING_CONNECT.isEmpty()) {
            introduceNetworkNodes();
        }
        return true;
    }

    /**
     * Tells nodes that just joined about the network-visible nodes already in their network. Joining
     * tells everything about the new node, and a network-visible new node about everything, but a new
     * node that isn't network-visible (a cable, or a card a computer attaches when it's connected)
     * learns only about its neighbors that way. Without this, a case's graphics card would never hear
     * about a screen elsewhere in the network (MightyPirates/OpenComputers#2962).
     * <p>
     * Done once, after the outermost join, for all nodes that joined meanwhile, so a computer
     * attaching its cards costs (cards x network-visible nodes) notifications, rather than every node
     * being told about every node again for each card. Nodes may still hear about a node more than
     * once, e.g. one that joined after them, so hosts must handle repeated onConnect calls.
     */
    private static void introduceNetworkNodes() {
        NodeImpl[] joined = JOINED_DURING_CONNECT.toArray(NO_NODES);
        JOINED_DURING_CONNECT.clear();
        for (NodeImpl node : joined) {
            ComponentNetwork network = node.network;
            if (network == null || node.reachability() == Visibility.Network) {
                continue; // Gone again, or already told about everything when it joined.
            }
            for (NodeImpl other : network.nodeArray()) {
                if (other.reachability() == Visibility.Network) {
                    node.onConnect(other);
                }
            }
        }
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
        List<NodeImpl> duplicates = new ArrayList<>();
        for (Map.Entry<String, NodeImpl> entry : otherNetwork.data.entrySet()) {
            if (data.containsKey(entry.getKey())) {
                duplicates.add(entry.getValue());
            }
        }
        if (duplicates.isEmpty()) {
            return otherNetwork;
        }

        for (NodeImpl node : duplicates) {
            NodeImpl[] neighbors = node.links;

            String newAddress;
            do {
                newAddress = UUID.randomUUID().toString();
            } while (data.containsKey(newAddress) || otherNetwork.data.containsKey(newAddress));

            // This may split the other network, which is why the caller has to check which network the
            // added node is in afterwards.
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
        return duplicates.get(0).network;
    }

    /**
     * Splits this network if removing a node or an edge cut parts of the graph off: they become
     * networks of their own, and every node is told about the network-visible nodes now in another
     * network.
     *
     * @param seeds the nodes on the sides of the cut: the removed node's neighbors, or the ends of
     *              the removed edge
     */
    private void handleSplit(NodeImpl[] seeds) {
        List<List<NodeImpl>> cutOff = findCutOffParts(seeds);
        if (cutOff.isEmpty()) {
            return;
        }

        synchronized (this) {
            for (List<NodeImpl> part : cutOff) {
                for (NodeImpl node : part) {
                    data.remove(node.address);
                    if (node instanceof PowerNode connector) {
                        connectors.remove(connector);
                    }
                }
            }
            // Recomputed rather than subtracted, so rounding errors don't add up over many splits.
            globalBuffer = 0;
            globalBufferSize = 0;
            for (PowerNode connector : connectors) {
                globalBuffer += connector.power().localBuffer;
                globalBufferSize += connector.power().localBufferSize;
            }
        }
        changed();
        for (List<NodeImpl> part : cutOff) {
            new ComponentNetwork(part);
        }

        // This network keeps the rest, which is the first part.
        List<NodeImpl[]> parts = new ArrayList<>(cutOff.size() + 1);
        parts.add(nodeArray());
        for (List<NodeImpl> part : cutOff) {
            parts.add(part.toArray(NO_NODES));
        }
        List<NodeImpl[]> visibleNodes = new ArrayList<>(parts.size());
        for (NodeImpl[] part : parts) {
            List<NodeImpl> visible = new ArrayList<>();
            for (NodeImpl node : part) {
                if (node.reachability() == Visibility.Network) {
                    visible.add(node);
                }
            }
            visibleNodes.add(visible.toArray(NO_NODES));
        }

        for (int indexA = 0; indexA < parts.size(); indexA++) {
            for (int indexB = indexA + 1; indexB < parts.size(); indexB++) {
                for (NodeImpl visible : visibleNodes.get(indexA)) {
                    for (NodeImpl node : parts.get(indexB)) node.onDisconnect(visible);
                }
                for (NodeImpl visible : visibleNodes.get(indexB)) {
                    for (NodeImpl node : parts.get(indexA)) node.onDisconnect(visible);
                }
            }
        }
    }

    /** A breadth-first search from one side of a cut, which absorbs the searches it meets. */
    private static final class Search {

        final ArrayDeque<NodeImpl> frontier = new ArrayDeque<>();
        final List<NodeImpl> found = new ArrayList<>();
        @Nullable
        Search absorbedBy;

        Search(NodeImpl seed) {
            frontier.add(seed);
            found.add(seed);
        }

        Search root() {
            Search search = this;
            while (search.absorbedBy != null) {
                search = search.absorbedBy;
            }
            return search;
        }

        void absorb(Search other) {
            frontier.addAll(other.frontier);
            found.addAll(other.found);
            other.frontier.clear();
            other.found.clear();
            other.absorbedBy = this;
        }
    }

    /**
     * Finds the parts of the graph a cut separated from the rest. Searches from each side of the cut
     * in turns, one node per side and turn: sides that meet are connected, so they merge, and the
     * search ends once at most one side is still growing. Every side that stopped growing is a
     * complete part, and whatever the last side would still find stays in this network. So the cost
     * is the size of the parts cut off, not of the network: removing a node at the edge of a large
     * network looks at that node's few neighbors, not at the whole network.
     *
     * @return the parts to move to networks of their own; empty if the graph is still connected
     */
    private static List<List<NodeImpl>> findCutOffParts(NodeImpl[] seeds) {
        if (seeds.length < 2) {
            return List.of();
        }
        Map<NodeImpl, Search> owner = new IdentityHashMap<>();
        List<Search> searches = new ArrayList<>(seeds.length);
        for (NodeImpl seed : seeds) {
            if (!owner.containsKey(seed)) {
                Search search = new Search(seed);
                owner.put(seed, search);
                searches.add(search);
            }
        }
        int sides = searches.size();
        if (sides < 2) {
            return List.of();
        }

        int growing = sides;
        while (growing > 1) {
            growing = 0;
            for (Search search : searches) {
                if (search.absorbedBy != null || search.frontier.isEmpty()) {
                    continue;
                }
                NodeImpl node = search.frontier.poll();
                for (NodeImpl next : node.links) {
                    Search other = owner.get(next);
                    if (other == null) {
                        owner.put(next, search);
                        search.found.add(next);
                        search.frontier.add(next);
                    } else if ((other = other.root()) != search) {
                        search.absorb(other);
                        if (--sides == 1) {
                            return List.of(); // All sides are connected: nothing was cut off.
                        }
                    }
                }
                if (!search.frontier.isEmpty()) {
                    growing++;
                }
            }
        }

        Search remainder = null;
        for (Search search : searches) {
            if (search.absorbedBy == null && (remainder == null || !search.frontier.isEmpty() ||
                    (remainder.frontier.isEmpty() && search.found.size() > remainder.found.size()))) {
                remainder = search;
            }
        }
        List<List<NodeImpl>> parts = new ArrayList<>(sides - 1);
        for (Search search : searches) {
            if (search.absorbedBy == null && search != remainder) {
                parts.add(search.found);
            }
        }
        return parts;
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
    // Graph structure: each node's neighbors, as arrays replaced on change. Server thread only, except
    // areLinked, which reads.
    //
    // NodeImpl.links is volatile so that machines' worker threads, which only read it, see each new
    // array whole. Only the server thread writes it, so replacing it with a copy based on its current
    // value can't lose an update, and needn't be atomic. All writes go through addLink and removeLink,
    // so the inspection that flags such writes stays on for the rest of the class.

    /** Whether the two nodes are directly connected. Looks through the shorter neighbor list; allocates nothing. */
    static boolean areLinked(NodeImpl a, NodeImpl b) {
        NodeImpl[] linksA = a.links;
        NodeImpl[] linksB = b.links;
        NodeImpl[] shorter = linksA.length <= linksB.length ? linksA : linksB;
        NodeImpl wanted = shorter == linksA ? b : a;
        for (NodeImpl node : shorter) {
            if (node == wanted) {
                return true;
            }
        }
        return false;
    }

    private static void link(NodeImpl a, NodeImpl b) {
        addLink(a, b);
        addLink(b, a);
    }

    private static void unlink(NodeImpl a, NodeImpl b) {
        removeLink(a, b);
        removeLink(b, a);
    }

    /** Adds a neighbor to the node's side only. Server thread only; see above. */
    @SuppressWarnings("NonAtomicOperationOnVolatileField")
    private static void addLink(NodeImpl node, NodeImpl neighbor) {
        node.links = with(node.links, neighbor);
    }

    /** Removes a neighbor from the node's side only. Server thread only; see above. */
    @SuppressWarnings("NonAtomicOperationOnVolatileField")
    private static void removeLink(NodeImpl node, NodeImpl neighbor) {
        node.links = without(node.links, neighbor);
    }

    private static NodeImpl[] with(NodeImpl[] nodes, NodeImpl added) {
        NodeImpl[] result = Arrays.copyOf(nodes, nodes.length + 1);
        result[nodes.length] = added;
        return result;
    }

    private static NodeImpl[] without(NodeImpl[] nodes, NodeImpl removed) {
        for (int index = 0; index < nodes.length; index++) {
            if (nodes[index] == removed) {
                if (nodes.length == 1) {
                    return NO_NODES;
                }
                NodeImpl[] result = new NodeImpl[nodes.length - 1];
                System.arraycopy(nodes, 0, result, 0, index);
                System.arraycopy(nodes, index + 1, result, index, nodes.length - index - 1);
                return result;
            }
        }
        return nodes;
    }
}
