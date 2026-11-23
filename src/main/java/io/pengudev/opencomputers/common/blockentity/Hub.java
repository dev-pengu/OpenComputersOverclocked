package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

/**
 * A node on each side of a block, each in its own network, relaying network packets between them: queued, and
 * passed on a few at a time with a delay. Used by racks and relays.
 */
public final class Hub {

    /** What the hub's block does with its sides' events. */
    public interface Owner {

        /** The side's node joined a network. */
        default void onPlugConnected(Plug plug) {}

        /** A node left the side's network, or the side's node left it. */
        default void onPlugDisconnected(Plug plug, Node node) {}

        /** A packet arrived on the side; by default it's queued to be relayed. */
        void onPacket(Plug plug, Packet packet);

        /** A queued packet is due to be relayed, from the side it arrived on, if any. */
        void relay(@Nullable Direction source, Packet packet);
    }

    private static final String TAG_PLUGS = "oc:plugs";
    private static final String TAG_QUEUE = "oc:queue";
    private static final String TAG_COOLDOWN = "oc:relayCooldown";
    private static final int AVERAGE_CYCLES = 20;

    private final Owner owner;
    private final Predicate<Direction> hasSide;
    private final Plug[] plugs = new Plug[6];

    private record Queued(@Nullable Direction side, Packet packet) {}

    private final Deque<Queued> queue = new ArrayDeque<>();
    private int relayCooldown = -1;
    private final int[] packetsPerCycle = new int[AVERAGE_CYCLES];
    private int cycle;

    public int relayDelay;
    public int relayAmount;
    public int maxQueueSize;

    /**
     * @param hasSide whether the side has a node, e.g. not a rack's front
     * @param buffer  the energy buffer of the sides' nodes
     */
    public Hub(Owner owner, Predicate<Direction> hasSide, double buffer, int relayDelay, int relayAmount,
               int maxQueueSize) {
        this.owner = owner;
        this.hasSide = hasSide;
        this.relayDelay = relayDelay;
        this.relayAmount = relayAmount;
        this.maxQueueSize = maxQueueSize;
        for (Direction side : Direction.values()) {
            plugs[side.get3DDataValue()] = new Plug(side, buffer);
        }
    }

    /** A side's node. Nodes only exist on the server: on the client, it's null. */
    public final class Plug implements Environment {

        public final Direction side;
        public final Node node;

        Plug(Direction side, double buffer) {
            this.side = side;
            node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withConnector(buffer).create();
        }

        @Override
        public Node node() {
            return node;
        }

        public boolean isPrimary() {
            for (Plug plug : plugs) {
                if (plug.node != null && node != null && plug.node.network() == node.network()) {
                    return plug == this;
                }
            }
            return false;
        }

        @Override
        public void onMessage(Message message) {
            if (!isPrimary() || !message.name().equals("network.message") || message.data().length != 1 ||
                    !(message.data()[0] instanceof Packet packet)) {
                return;
            }
            for (Plug plug : plugs) {
                if (plug.node == message.source()) {
                    return;
                }
            }
            owner.onPacket(this, packet);
        }

        @Override
        public void onConnect(Node other) {
            if (other == node) {
                owner.onPlugConnected(this);
            }
        }

        @Override
        public void onDisconnect(Node other) {
            owner.onPlugDisconnected(this, other);
        }
    }

    public Plug plug(Direction side) {
        return plugs[side.get3DDataValue()];
    }

    public @Nullable Node sidedNode(Direction side) {
        return hasSide.test(side) ? plugs[side.get3DDataValue()].node : null;
    }

    public boolean isConnected() {
        for (Plug plug : plugs) {
            if (plug.node != null && plug.node.network() != null) {
                return true;
            }
        }
        return false;
    }

    public List<Connector> connectors() {
        List<Connector> result = new ArrayList<>();
        for (Direction side : Direction.values()) {
            if (sidedNode(side) instanceof Connector connector && connector.network() != null) {
                result.add(connector);
            }
        }
        return result;
    }

    // ----------------------------------------------------------------------- //

    public boolean tryEnqueue(@Nullable Direction side, Packet packet) {
        synchronized (queue) {
            if (packet.ttl() <= 0 || queue.size() >= maxQueueSize) {
                return false;
            }
            queue.add(new Queued(side, packet.hop()));
            if (relayCooldown < 0) {
                relayCooldown = relayDelay - 1;
            }
            return true;
        }
    }

    public void relayToOtherSides(@Nullable Direction source, Packet packet) {
        for (Direction side : Direction.values()) {
            Node node = sidedNode(side);
            if (side != source && node != null) {
                node.sendToReachable("network.message", packet);
            }
        }
    }

    public void tick(long gameTime) {
        if (relayCooldown > 0) {
            relayCooldown--;
            return;
        }
        relayCooldown = -1;
        List<Queued> due = new ArrayList<>();
        synchronized (queue) {
            if (queue.isEmpty()) {
                if (gameTime % Math.max(1, relayDelay) == 0) {
                    recordCycle(0);
                }
                return;
            }
            for (int i = 0; i < relayAmount && !queue.isEmpty(); i++) {
                due.add(queue.poll());
            }
            recordCycle(due.size());
            if (!queue.isEmpty()) {
                relayCooldown = relayDelay - 1;
            }
        }
        for (Queued queued : due) {
            owner.relay(queued.side(), queued.packet());
        }
    }

    private void recordCycle(int packets) {
        packetsPerCycle[cycle] = packets;
        cycle = (cycle + 1) % AVERAGE_CYCLES;
    }

    public int packetsPerCycleAverage() {
        int sum = 0;
        for (int packets : packetsPerCycle) {
            sum += packets;
        }
        return Math.round(sum / (float) AVERAGE_CYCLES);
    }

    public int queueSize() {
        synchronized (queue) {
            return queue.size();
        }
    }

    public void remove() {
        for (Plug plug : plugs) {
            if (plug.node != null) {
                plug.node.remove();
            }
        }
    }

    // ----------------------------------------------------------------------- //

    public void load(CompoundTag tag) {
        ListTag plugsTag = tag.getList(TAG_PLUGS, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(plugsTag.size(), plugs.length); i++) {
            if (plugs[i].node != null) {
                plugs[i].node.load(plugsTag.getCompound(i));
            }
        }
        synchronized (queue) {
            queue.clear();
            ListTag queueTag = tag.getList(TAG_QUEUE, Tag.TAG_COMPOUND);
            for (int i = 0; i < queueTag.size(); i++) {
                CompoundTag entry = queueTag.getCompound(i);
                Direction side = entry.contains("side") ? Direction.from3DDataValue(entry.getInt("side")) : null;
                queue.add(new Queued(side, NetworkAPIImpl.INSTANCE.newPacket(entry)));
            }
        }
        relayCooldown = tag.contains(TAG_COOLDOWN) ? tag.getInt(TAG_COOLDOWN) : -1;
    }

    public void save(CompoundTag tag) {
        ListTag plugsTag = new ListTag();
        for (Plug plug : plugs) {
            CompoundTag plugTag = new CompoundTag();
            if (plug.node != null) {
                plug.node.save(plugTag);
            }
            plugsTag.add(plugTag);
        }
        tag.put(TAG_PLUGS, plugsTag);
        ListTag queueTag = new ListTag();
        synchronized (queue) {
            for (Queued queued : queue) {
                CompoundTag entry = new CompoundTag();
                if (queued.side() != null) {
                    entry.putInt("side", queued.side().get3DDataValue());
                }
                queued.packet().save(entry);
                queueTag.add(entry);
            }
        }
        tag.put(TAG_QUEUE, queueTag);
        if (relayCooldown > 0) {
            tag.putInt(TAG_COOLDOWN, relayCooldown);
        }
    }
}
