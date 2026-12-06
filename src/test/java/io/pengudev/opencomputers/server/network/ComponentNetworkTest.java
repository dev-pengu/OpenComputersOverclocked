package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.stream.StreamSupport;

import static io.pengudev.opencomputers.server.network.TestHost.withNode;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class ComponentNetworkTest {

    private final NetworkAPIImpl api = NetworkAPIImpl.INSTANCE;

    private static long size(Iterable<Node> nodes) {
        return StreamSupport.stream(nodes.spliterator(), false).count();
    }

    @Nested
    class Topology {

        @Test
        void joinNewNetworkAssignsAddressAndNotifiesSelf() {
            TestHost a = withNode("A", Visibility.Network);
            assertNull(a.node.network());

            api.joinNewNetwork(a.node);

            assertNotNull(a.node.network());
            assertNotNull(a.node.address());
            assertEquals(1, a.connects("A"));
        }

        @Test
        void connectingNodesPutsThemInOneNetwork() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);
            TestHost c = withNode("C", Visibility.Network);
            api.joinNewNetwork(a.node);

            a.node.connect(b.node);
            b.node.connect(c.node);

            assertSame(a.node.network(), b.node.network());
            assertSame(b.node.network(), c.node.network());
            assertEquals(3, size(a.node.network().nodes()));
            assertTrue(a.connects("B") >= 1 && a.connects("C") >= 1, "A saw B and C connect");
            assertTrue(c.connects("A") >= 1 && b.connects("C") >= 1, "C saw A, B saw C");
            assertTrue(a.node.isNeighborOf(b.node));
            assertFalse(a.node.isNeighborOf(c.node));
        }

        @Test
        void removingBridgeNodeSplitsNetwork() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);
            TestHost c = withNode("C", Visibility.Network);
            api.joinNewNetwork(a.node);
            a.node.connect(b.node);
            b.node.connect(c.node);

            b.node.remove();

            assertNull(b.node.network());
            assertNotNull(a.node.network());
            assertNotNull(c.node.network());
            assertNotSame(a.node.network(), c.node.network());
            assertEquals(1, a.disconnects("B"));
            assertEquals(1, c.disconnects("B"));
            assertEquals(1, b.disconnects("B"));
            assertEquals(1, a.disconnects("C"), "split is seen across the halves");
            assertEquals(1, c.disconnects("A"), "split is seen across the halves");
        }

        @Test
        void connectingTwoNetworksMergesThem() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);
            api.joinNewNetwork(a.node);
            api.joinNewNetwork(b.node);
            assertNotSame(a.node.network(), b.node.network());

            a.node.connect(b.node);

            assertSame(a.node.network(), b.node.network());
            assertEquals(2, size(a.node.network().nodes()));
            assertEquals(1, a.connects("B"));
            assertEquals(1, b.connects("A"));
        }

        @Test
        void disconnectingBridgeEdgeSplitsNetwork() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);
            api.joinNewNetwork(a.node);
            a.node.connect(b.node);

            a.node.disconnect(b.node);

            assertNotSame(a.node.network(), b.node.network());
            assertEquals(1, a.disconnects("B"));
            assertEquals(1, b.disconnects("A"));
        }

        @Test
        void disconnectingEdgeInCycleKeepsNetwork() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);
            TestHost c = withNode("C", Visibility.Network);
            api.joinNewNetwork(a.node);
            a.node.connect(b.node);
            b.node.connect(c.node);
            c.node.connect(a.node);

            a.node.disconnect(b.node);

            assertSame(a.node.network(), b.node.network());
            assertFalse(a.node.isNeighborOf(b.node));
            assertEquals(0, a.disconnects("B"));
        }

        @Test
        void connectingExistingEdgeAgainIsNoop() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);
            api.joinNewNetwork(a.node);
            a.node.connect(b.node);

            assertFalse(a.node.network().connect(a.node, b.node));
        }

        @Test
        void connectingNodeToItselfFails() {
            TestHost a = withNode("A", Visibility.Network);
            api.joinNewNetwork(a.node);

            assertThrows(IllegalArgumentException.class, () -> a.node.network().connect(a.node, a.node));
        }

        @Test
        void connectBeforeJoiningIsIgnored() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);

            assertDoesNotThrow(() -> a.node.connect(b.node));
            assertNull(a.node.network());
            assertNull(b.node.network());
        }
    }

    @Nested
    class Reachability {

        private TestHost hub, neighborsOnly, far, none;

        private void build() {
            hub = withNode("hub", Visibility.Network);
            neighborsOnly = withNode("nb", Visibility.Neighbors);
            far = withNode("far", Visibility.Network);
            none = withNode("none", Visibility.None);
            api.joinNewNetwork(hub.node);
            hub.node.connect(neighborsOnly.node);
            hub.node.connect(far.node);
            hub.node.connect(none.node);
        }

        @Test
        void neighborsNodeOnlyReachableFromNeighbors() {
            build();

            far.node.sendToReachable("ping");
            hub.node.sendToReachable("hello");

            assertTrue(hub.messages.contains("ping"));
            assertFalse(neighborsOnly.messages.contains("ping"), "not reachable from a non-neighbor");
            assertTrue(neighborsOnly.messages.contains("hello"), "reachable from a neighbor");
        }

        @Test
        void noneNodeIsNeverReached() {
            build();

            hub.node.sendToReachable("broadcast");
            hub.node.sendToNeighbors("neighbors");
            hub.node.sendToAddress(none.node.address(), "direct");

            assertTrue(none.messages.isEmpty());
        }

        @Test
        void onlyTheNoneNodeItselfSeesItConnect() {
            build();

            assertEquals(0, hub.connects("none"));
            assertEquals(0, far.connects("none"));
            assertEquals(0, neighborsOnly.connects("none"));
            assertTrue(none.connects("none") >= 1);
        }

        @Test
        void sendToAddressDeliversToReachableTarget() {
            build();

            far.node.sendToAddress(hub.node.address(), "direct");

            assertEquals(1, hub.messages.size());
            assertTrue(neighborsOnly.messages.isEmpty());
        }

        @Test
        void sendingFromNodeOutsideNetworkFails() {
            build();
            TestHost outsider = withNode("out", Visibility.Network);
            api.joinNewNetwork(outsider.node);

            assertThrows(IllegalArgumentException.class,
                    () -> hub.node.network().sendToReachable(outsider.node, "nope"));
        }
    }

    @Test
    void abortStopsMessageDelivery() {
        TestHost source = withNode("s", Visibility.Network);
        TestHost aborting = new TestHost("x1") {

            @Override
            public void onMessage(Message message) {
                super.onMessage(message);
                message.abort();
            }
        };
        aborting.node = api.newNode(aborting, Visibility.Network).create();
        TestHost other = withNode("x2", Visibility.Network);
        api.joinNewNetwork(source.node);
        source.node.connect(aborting.node);
        source.node.connect(other.node);

        source.node.sendToReachable("stop");

        assertTrue(aborting.messages.contains("stop") ^ other.messages.contains("stop"),
                "exactly one receiver got the message");
    }

    @Test
    void throwingHostDoesNotBreakNetwork() {
        TestHost a = withNode("A", Visibility.Network);
        TestHost broken = new TestHost("broken") {

            @Override
            public void onConnect(Node node) {
                throw new RuntimeException("boom (expected by test)");
            }
        };
        broken.node = api.newNode(broken, Visibility.Network).create();
        api.joinNewNetwork(a.node);

        assertDoesNotThrow(() -> a.node.connect(broken.node));
        assertSame(a.node.network(), broken.node.network());
        assertTrue(a.connects("broken") >= 1);
    }

    @Nested
    class Addresses {

        @Test
        void loadedAddressIsKeptWhenJoining() {
            TestHost original = withNode("orig", Visibility.Network);
            api.joinNewNetwork(original.node);
            CompoundTag tag = new CompoundTag();
            original.node.save(tag);

            TestHost restored = withNode("restored", Visibility.Network);
            restored.node.load(tag);
            api.joinNewNetwork(restored.node);

            assertEquals(original.node.address(), restored.node.address());
        }

        @Test
        void duplicateAddressIsReassignedOnMerge() {
            TestHost a = withNode("A", Visibility.Network);
            api.joinNewNetwork(a.node);
            String address = a.node.address();
            CompoundTag tag = new CompoundTag();
            a.node.save(tag);

            // A clone of A (e.g. copied with WorldEdit) in its own network.
            TestHost clone = withNode("clone", Visibility.Network);
            clone.node.load(tag);
            api.joinNewNetwork(clone.node);
            assertEquals(address, clone.node.address());

            a.node.connect(clone.node);

            assertSame(a.node.network(), clone.node.network());
            assertEquals(address, a.node.address(), "the node already in the network keeps its address");
            assertNotEquals(address, clone.node.address(), "the clone gets a new address");
            assertSame(clone.node, a.node.network().node(clone.node.address()));
        }

        @Test
        void loadingAddressWhileInNetworkRemapsNode() {
            TestHost a = withNode("A", Visibility.Network);
            TestHost b = withNode("B", Visibility.Network);
            api.joinNewNetwork(a.node);
            a.node.connect(b.node);
            String newAddress = "11111111-2222-3333-4444-555555555555";
            CompoundTag tag = new CompoundTag();
            tag.putString("address", newAddress);

            b.node.load(tag);

            assertEquals(newAddress, b.node.address());
            assertSame(a.node.network(), b.node.network());
            assertSame(b.node, a.node.network().node(newAddress));
            assertTrue(a.node.isNeighborOf(b.node));
        }

        @Test
        void loadingAddressWhileAloneRejoinsAndNotifies() {
            TestHost a = withNode("A", Visibility.Network);
            api.joinNewNetwork(a.node);
            String newAddress = "11111111-2222-3333-4444-555555555555";
            CompoundTag tag = new CompoundTag();
            tag.putString("address", newAddress);

            a.node.load(tag);

            assertEquals(newAddress, a.node.address());
            assertNotNull(a.node.network());
            assertEquals(1, a.disconnects("A"));
            assertEquals(2, a.connects("A"), "rejoining notifies the host again");
        }
    }
}
