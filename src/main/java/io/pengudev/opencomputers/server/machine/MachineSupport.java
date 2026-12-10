package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.MachineHost;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Network;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import lombok.Getter;
import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * The machine of a {@link MachineHost} (a case, server, robot, drone, tablet or microcontroller), and what every host
 * does around it: creating it with the host's power cost, keeping its saved state until it exists, saving it under
 * the host's tag, noticing when it starts, stops or crashes, and connecting and removing its network.
 * <p>
 * Owned by the host rather than a base class, since the hosts are block entities, entities and plain objects alike.
 * Hosts keep what differs between them: their components, users, client sync and creative power.
 * <p>
 * Server side only, except {@link #load} and {@link #save}, which keep the state of a machine not created yet.
 */
public final class MachineSupport {

    private static final Function<MachineHost, Machine> CREATE_MACHINE = host -> MachineAPIImpl.INSTANCE.create(host);

    private final MachineHost host;
    private final Function<MachineHost, Machine> createMachine;
    private final String tagName;
    private @Nullable ToDoubleFunction<PowerConfig> costPerTick;
    private boolean ownsNoEnergy;

    private @Nullable Machine machine;
    private @Nullable CompoundTag pendingState;

    private boolean reported;
    @Getter
    private boolean running;
    private boolean errored;

    public MachineSupport(MachineHost host, String tagName) {
        this(host, tagName, CREATE_MACHINE);
    }

    MachineSupport(MachineHost host, String tagName, Function<MachineHost, Machine> createMachine) {
        this.host = host;
        this.tagName = tagName;
        this.createMachine = createMachine;
    }

    /**
     * The machine's power cost per tick, from the config when the machine is created, rather than the default
     * {@link PowerConfig#computerCost}. Pass a method reference, e.g. {@code power -> power.robotCost}.
     */
    public MachineSupport costPerTick(ToDoubleFunction<PowerConfig> cost) {
        this.costPerTick = cost;
        return this;
    }

    /**
     * Gives the machine's node no energy buffer of its own, for hosts that store energy in another node (a robot's,
     * drone's or microcontroller's). Applied when the node connects, after any saved state is loaded, so energy the
     * node held moves to the network rather than being stuck in a buffer of size zero.
     */
    public MachineSupport ownsNoEnergy() {
        this.ownsNoEnergy = true;
        return this;
    }

    // ----------------------------------------------------------------------- //

    /** The machine, or null if it wasn't {@link #create created} yet, or on the client. */
    public @Nullable Machine machine() {
        return machine;
    }

    /** The machine's node, or null without a machine. */
    public @Nullable Node node() {
        Machine machine = this.machine;
        return machine == null ? null : machine.node();
    }

    /**
     * Creates the machine if it doesn't exist yet, loading any state that was loaded for it before. Server side only.
     *
     * @return the machine
     */
    public Machine create() {
        Machine machine = this.machine;
        if (machine == null) {
            machine = createMachine.apply(host);
            if (costPerTick != null) {
                machine.setCostPerTick(costPerTick.applyAsDouble(ConfigModules.get(PowerConfig.class)));
            }
            this.machine = machine;
            if (pendingState != null) {
                machine.load(pendingState);
                pendingState = null;
            }
        }
        return machine;
    }

    /** Whether the node is the machine's: what hosts check before connecting their components to it. */
    public boolean isMachineNode(@Nullable Node node) {
        return node != null && node == node();
    }

    /**
     * For the host's {@link MachineHost#onMachineConnect}: prepares the machine's node if it's the one that
     * connected.
     *
     * @return whether it's the machine's node, so the host should connect its components to it
     */
    public boolean onMachineConnect(Node node) {
        if (!isMachineNode(node)) {
            return false;
        }
        if (ownsNoEnergy && node instanceof Connector connector) {
            connector.setLocalBufferSize(0);
        }
        return true;
    }

    /**
     * Puts the machine's node in a network of its own if it isn't in one, for hosts whose machine isn't connected to
     * neighboring blocks.
     *
     * @return whether it joined a new network, so the host should connect its own nodes to it
     */
    public boolean joinNetwork() {
        Node node = node();
        if (node == null || node.network() != null) {
            return false;
        }
        NetworkAPIImpl.INSTANCE.joinNewNetwork(node);
        return true;
    }

    /** Removes every node in the machine's network, e.g. when a robot or drone is removed from the world. */
    public void removeNetwork() {
        Node node = node();
        Network network = node == null ? null : node.network();
        if (network == null) {
            return;
        }
        // Copied first: removing nodes changes the network.
        List<Node> nodes = new ArrayList<>();
        network.nodes().forEach(nodes::add);
        nodes.forEach(Node::remove);
    }

    // ----------------------------------------------------------------------- //

    /**
     * Runs the machine's tick and notes whether it's running and crashed.
     *
     * @return whether that changed since the last update, or this is the first: hosts then update what clients see
     */
    public boolean update() {
        Machine machine = this.machine;
        if (machine == null) {
            return false;
        }
        machine.update();
        boolean nowRunning = machine.isRunning();
        boolean nowErrored = machine.lastError() != null;
        if (reported && running == nowRunning && errored == nowErrored) {
            return false;
        }
        reported = true;
        running = nowRunning;
        errored = nowErrored;
        return true;
    }

    /** Makes the next {@link #update} report the machine's state even if it didn't change, e.g. after a restart. */
    public void reportOnNextUpdate() {
        reported = false;
    }

    /** Whether the machine had crashed as of the last {@link #update}. */
    public boolean hasErrored() {
        return errored;
    }

    // ----------------------------------------------------------------------- //

    /** Loads the machine's state from the host's tag, or keeps it until the machine is created. */
    public void load(CompoundTag tag) {
        CompoundTag state = tag.getCompound(tagName);
        Machine machine = this.machine;
        if (machine != null) {
            machine.load(state);
            reportOnNextUpdate();
        } else {
            pendingState = state;
        }
    }

    /** Saves the machine's state into the host's tag, or the state loaded for it if it wasn't created yet. */
    public void save(CompoundTag tag) {
        Machine machine = this.machine;
        if (machine != null) {
            CompoundTag state = new CompoundTag();
            machine.save(state);
            tag.put(tagName, state);
        } else if (pendingState != null) {
            tag.put(tagName, pendingState);
        }
    }
}
