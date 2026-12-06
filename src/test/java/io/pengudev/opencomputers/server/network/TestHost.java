package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;

import java.util.ArrayList;
import java.util.List;

/** An environment that records the connects, disconnects and messages it receives. */
public class TestHost implements Environment {

    final String label;
    Node node;
    final List<String> events = new ArrayList<>();
    final List<String> messages = new ArrayList<>();

    TestHost(String label) {
        this.label = label;
    }

    /** Creates a host with a plain node of the specified reachability. */
    static TestHost withNode(String label, Visibility reachability) {
        TestHost host = new TestHost(label);
        host.node = NetworkAPIImpl.INSTANCE.newNode(host, reachability).create();
        return host;
    }

    /** Number of times this host was told about the host with the specified label connecting. */
    long connects(String label) {
        return events.stream().filter(("+" + label)::equals).count();
    }

    /** Number of times this host was told about the host with the specified label disconnecting. */
    long disconnects(String label) {
        return events.stream().filter(("-" + label)::equals).count();
    }

    @Override
    public Node node() {
        return node;
    }

    @Override
    public void onConnect(Node node) {
        events.add("+" + labelOf(node));
    }

    @Override
    public void onDisconnect(Node node) {
        events.add("-" + labelOf(node));
    }

    @Override
    public void onMessage(Message message) {
        messages.add(message.name());
    }

    private static String labelOf(Node node) {
        return node.host() instanceof TestHost host ? host.label : String.valueOf(node.host());
    }

    @Override
    public String toString() {
        return label;
    }
}
