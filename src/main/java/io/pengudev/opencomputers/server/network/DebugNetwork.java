package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Packet;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/** The debug cards that are connected, by address, so they can message each other across worlds. */
public final class DebugNetwork {

    public interface DebugNode {

        String address();

        void receivePacket(Packet packet);
    }

    private static final Set<DebugNode> CARDS = Collections.newSetFromMap(new WeakHashMap<>());

    private DebugNetwork() {}

    public static synchronized void add(DebugNode card) {
        CARDS.add(card);
    }

    public static synchronized void remove(DebugNode card) {
        CARDS.remove(card);
    }

    public static synchronized Optional<DebugNode> getEndpoint(String address) {
        return CARDS.stream().filter(card -> address.equals(card.address())).findFirst();
    }
}
