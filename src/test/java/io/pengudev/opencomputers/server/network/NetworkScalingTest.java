package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static io.pengudev.opencomputers.server.network.TestHost.withNode;
import static org.junit.jupiter.api.Assertions.*;

/**
 * How many connect and disconnect notifications building and tearing down a base costs, so changes to the network
 * can be measured, and checks that every node still hears about every node it can reach.
 * <p>
 * The base is a line of cables (reachable by nobody, like real cables), each with a device reachable by the whole
 * network (like a screen or capacitor) and, every few cables, a computer that attaches internal components of
 * neighbor reachability when it gets connected, like a case attaching its cards. Blocks join one at a time, the way
 * block entities do when a chunk loads.
 * <p>
 * The bounds are in terms of the least that's needed: every node hearing once about every node visible to the whole
 * network. Before joins stopped re-telling every node about every node, loading this base in order cost about 40
 * times that.
 */
@ExtendWith(ServerSideExtension.class)
class NetworkScalingTest {

    private static final int CABLES = 64;
    private static final int COMPUTER_EVERY = 8;
    private static final int INTERNAL_COMPONENTS = 2;

    private final NetworkAPIImpl api = NetworkAPIImpl.INSTANCE;

    /** A host that attaches internal nodes to its own node when that's connected, like a computer case. */
    private static final class ComputerHost extends TestHost {

        final List<TestHost> internal = new ArrayList<>();
        private boolean attached;

        ComputerHost(String label) {
            super(label);
            node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).create();
            for (int i = 0; i < INTERNAL_COMPONENTS; i++) {
                internal.add(withNode(label + "/card" + i, Visibility.Neighbors));
            }
        }

        @Override
        public void onConnect(Node node) {
            super.onConnect(node);
            if (node == this.node && !attached) {
                attached = true;
                for (TestHost card : internal) {
                    this.node.connect(card.node);
                }
            }
        }
    }

    /** A block of the base and the block it's attached to, which it connects to when it joins. */
    private record Block(TestHost host, TestHost attachedTo) {}

    private static final class Base {

        final List<Block> blocks = new ArrayList<>();
        final List<TestHost> hosts = new ArrayList<>();

        Base() {
            TestHost previous = null;
            for (int i = 0; i < CABLES; i++) {
                TestHost cable = withNode("cable" + i, Visibility.None);
                add(cable, previous);
                TestHost device = i % COMPUTER_EVERY == 0 ? new ComputerHost("computer" + i) :
                        withNode("device" + i, Visibility.Network);
                add(device, cable);
                if (device instanceof ComputerHost computer) {
                    hosts.addAll(computer.internal);
                }
                previous = cable;
            }
        }

        private void add(TestHost host, TestHost attachedTo) {
            blocks.add(new Block(host, attachedTo));
            hosts.add(host);
        }

        long connects() {
            return hosts.stream().mapToLong(host -> host.events.stream().filter(e -> e.startsWith("+")).count())
                    .sum();
        }

        long disconnects() {
            return hosts.stream().mapToLong(host -> host.events.stream().filter(e -> e.startsWith("-")).count())
                    .sum();
        }

        void clearEvents() {
            hosts.forEach(host -> host.events.clear());
        }
    }

    /** Joins the block like a block entity's first tick: to its neighbor's network if that's loaded. */
    private void join(Block block) {
        Node node = block.host().node;
        Node neighbor = block.attachedTo() == null ? null : block.attachedTo().node;
        if (neighbor != null && neighbor.network() != null) {
            neighbor.connect(node);
        }
        if (node.network() == null) {
            api.joinNewNetwork(node);
        }
    }

    /** Joins the blocks in the order, and once all are loaded, connects those whose neighbor wasn't loaded yet. */
    private void load(List<Block> order) {
        for (Block block : order) {
            join(block);
        }
        // Blocks that loaded before their neighbor connect when the neighbor loads; done here in one pass.
        for (Block block : order) {
            if (block.attachedTo() != null) {
                block.attachedTo().node.connect(block.host().node);
            }
        }
    }

    /**
     * Checks that every node was told about every other node it can reach: those reachable by the network, and
     * neighbors reachable by neighbors.
     */
    private static void assertEveryoneKnowsWhoTheyCanReach(Base base) {
        assertEveryoneKnowsWhoTheyCanReach(base, base.hosts);
    }

    /** Like {@link #assertEveryoneKnowsWhoTheyCanReach(Base)}, but only for pairs involving one of the hosts. */
    private static void assertEveryoneKnowsWhoTheyCanReach(Base base, List<TestHost> involving) {
        for (TestHost host : base.hosts) {
            for (TestHost other : base.hosts) {
                if (other == host || other.node.network() != host.node.network() ||
                        !(involving.contains(host) || involving.contains(other))) {
                    continue;
                }
                boolean reachable = other.node.reachability() == Visibility.Network ||
                        (other.node.reachability() == Visibility.Neighbors && other.node.isNeighborOf(host.node));
                if (reachable) {
                    assertTrue(host.connects(other.label) > 0, host.label + " was told about " + other.label);
                }
            }
        }
    }

    /** Every node hearing once about every node visible to the whole network: the least loading can cost. */
    private static long pairs(Base base) {
        long visible = base.hosts.stream().filter(host -> host.node.reachability() == Visibility.Network).count();
        return base.hosts.size() * visible;
    }

    private static void report(String scenario, Base base, long connects, long disconnects, long nanos) {
        System.out.printf("[network scaling] %-18s nodes=%4d connects=%8d disconnects=%8d time=%7.2fms%n",
                scenario, base.hosts.size(), connects, disconnects, nanos / 1e6);
    }

    @Test
    void loadingInOrderThenUnloading() {
        Base base = new Base();

        long start = System.nanoTime();
        load(base.blocks);
        long loading = System.nanoTime() - start;
        assertSame(base.hosts.get(0).node.network(), base.hosts.get(base.hosts.size() - 1).node.network());
        assertEveryoneKnowsWhoTheyCanReach(base);
        long connects = base.connects();

        base.clearEvents();
        start = System.nanoTime();
        for (Block block : base.blocks) {
            block.host().node.remove();
        }
        long unloading = System.nanoTime() - start;
        report("in order", base, connects, base.disconnects(), loading + unloading);
        assertTrue(connects <= 2 * pairs(base), "loading cost " + connects + " connects");
        assertTrue(base.disconnects() <= 2 * pairs(base), "unloading cost " + base.disconnects() + " disconnects");
    }

    @Test
    void loadingShuffledThenUnloadingShuffled() {
        Base base = new Base();
        List<Block> order = new ArrayList<>(base.blocks);
        Collections.shuffle(order, new Random(42));

        long start = System.nanoTime();
        load(order);
        long loading = System.nanoTime() - start;
        assertSame(base.hosts.get(0).node.network(), base.hosts.get(base.hosts.size() - 1).node.network());
        assertEveryoneKnowsWhoTheyCanReach(base);
        long connects = base.connects();

        base.clearEvents();
        Collections.shuffle(order, new Random(7));
        start = System.nanoTime();
        for (Block block : order) {
            block.host().node.remove();
        }
        long unloading = System.nanoTime() - start;
        report("shuffled", base, connects, base.disconnects(), loading + unloading);
        assertTrue(connects <= 2 * pairs(base), "loading cost " + connects + " connects");
        assertTrue(base.disconnects() <= 2 * pairs(base), "unloading cost " + base.disconnects() + " disconnects");
    }

    @Test
    void attachingOneDeviceToABuiltBase() {
        Base base = new Base();
        load(base.blocks);
        base.clearEvents();

        ComputerHost computer = new ComputerHost("late");
        base.hosts.add(computer);
        base.hosts.addAll(computer.internal);
        long start = System.nanoTime();
        base.blocks.get(0).host().node.connect(computer.node);
        long attaching = System.nanoTime() - start;

        List<TestHost> added = new ArrayList<>(computer.internal);
        added.add(computer);
        assertEveryoneKnowsWhoTheyCanReach(base, added);
        report("attach one", base, base.connects(), base.disconnects(), attaching);
        // Each new node hears about the others and they about it: proportional to the base, not its square.
        long bound = 2L * added.size() * base.hosts.size();
        assertTrue(base.connects() <= bound, "attaching cost " + base.connects() + " connects, bound " + bound);
    }
}
