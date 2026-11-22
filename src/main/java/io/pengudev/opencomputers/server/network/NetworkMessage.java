package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;

/** A message sent through a {@link ComponentNetwork}. */
final class NetworkMessage implements Message {

    private final Node source;
    private final String name;
    private final Object[] data;
    private boolean aborted;

    NetworkMessage(Node source, String name, Object[] data) {
        this.source = source;
        this.name = name;
        this.data = data;
    }

    @Override
    public Node source() {
        return source;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Object[] data() {
        return data;
    }

    @Override
    public void abort() {
        aborted = true;
    }

    boolean isAborted() {
        return aborted;
    }
}
