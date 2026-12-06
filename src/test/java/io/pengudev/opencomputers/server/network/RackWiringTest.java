package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** A floppy in a drive that's wired, through a rack's side, to a server. */
@ExtendWith(ServerSideExtension.class)
class RackWiringTest {

    static final class Env implements Environment {

        Node node;
        final List<Node> connected = new ArrayList<>();

        @Override
        public Node node() {
            return node;
        }

        @Override
        public void onConnect(Node node) {
            connected.add(node);
        }

        @Override
        public void onDisconnect(Node node) {}

        @Override
        public void onMessage(Message message) {}
    }

    private static Env env(Visibility reachability, String component, Visibility visibility) {
        Env env = new Env();
        var builder = NetworkAPIImpl.INSTANCE.newNode(env, reachability);
        env.node = component == null ? builder.create() : builder.withComponent(component, visibility).create();
        return env;
    }

    @Test
    void theServerSeesTheFloppy() {
        Env plug = env(Visibility.Network, null, null);
        Env server = env(Visibility.Network, "computer", Visibility.Neighbors);
        Env drive = env(Visibility.Network, "disk_drive", Visibility.Network);
        Env floppy = env(Visibility.Network, "filesystem", Visibility.Neighbors);
        NetworkAPIImpl.INSTANCE.joinNewNetwork(plug.node);
        // The server and the drive start in their own networks.
        NetworkAPIImpl.INSTANCE.joinNewNetwork(server.node);
        NetworkAPIImpl.INSTANCE.joinNewNetwork(drive.node);
        drive.node.connect(floppy.node);
        ((Component) floppy.node).setVisibility(Visibility.Network);
        // Wired to the same side.
        plug.node.connect(server.node);
        plug.node.connect(drive.node);

        assertSame(server.node.network(), floppy.node.network());
        assertTrue(((Component) floppy.node).canBeSeenFrom(server.node));
        assertTrue(server.connected.contains(floppy.node), "the server is told about the floppy");
    }
}
