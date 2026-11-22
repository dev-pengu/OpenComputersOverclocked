package io.pengudev.opencomputers.server.driver;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;

import com.google.common.hash.Hasher;
import com.google.common.hash.Hashing;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Environment for a block driven by several block drivers. It is the single component computers see; its methods
 * are the combined methods of the wrapped environments, each call being forwarded to the environment that
 * declares the method.
 */
public final class CompoundBlockEnvironment implements ManagedEnvironment {

    private final String name;
    private final Map<String, ManagedEnvironment> environments;
    private final Node node;

    /**
     * @param environments the wrapped environments, keyed by the class name of the driver that created them
     */
    public CompoundBlockEnvironment(String name, Map<String, ManagedEnvironment> environments) {
        this.name = name;
        this.environments = Collections.unmodifiableMap(environments);
        // Use the highest reachability of the wrapped environments; the original took the "maximum" too.
        Visibility reachability = Visibility.None;
        for (ManagedEnvironment environment : environments.values()) {
            Node inner = environment.node();
            if (inner != null && inner.reachability().ordinal() > reachability.ordinal()) {
                reachability = inner.reachability();
            }
        }
        this.node = NetworkAPIImpl.INSTANCE.newNode(this, reachability).withComponent(name).create();
        // We are the wrapped components' only neighbor and handle all component interaction for them.
        for (ManagedEnvironment environment : environments.values()) {
            if (environment.node() instanceof Component component) {
                component.setVisibility(Visibility.Neighbors);
            }
        }
    }

    public String name() {
        return name;
    }

    /** The wrapped environments, in driver order. */
    public List<ManagedEnvironment> environments() {
        return List.copyOf(environments.values());
    }

    @Override
    public Node node() {
        return node;
    }

    @Override
    public boolean canUpdate() {
        return environments.values().stream().anyMatch(ManagedEnvironment::canUpdate);
    }

    @Override
    public void update() {
        for (ManagedEnvironment environment : environments.values()) {
            if (environment.canUpdate()) {
                environment.update();
            }
        }
    }

    @Override
    public void onMessage(Message message) {}

    @Override
    public void onConnect(Node node) {
        if (node == this.node) {
            for (ManagedEnvironment environment : environments.values()) {
                if (environment.node() != null) {
                    node.connect(environment.node());
                }
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        if (node == this.node) {
            for (ManagedEnvironment environment : environments.values()) {
                if (environment.node() != null) {
                    environment.node().remove();
                }
            }
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        // Ignore existing data if the set of drivers changed.
        if (nbt.contains("typeHash") && nbt.getLong("typeHash") != typeHash()) {
            return;
        }
        if (node != null) {
            node.load(nbt);
        }
        for (Map.Entry<String, ManagedEnvironment> entry : environments.entrySet()) {
            if (nbt.contains(entry.getKey())) {
                try {
                    entry.getValue().load(nbt.getCompound(entry.getKey()));
                } catch (Throwable t) {
                    OpenComputers.log()
                            .warn("A block component of type '{}' (provided by driver '{}') threw an error " +
                                    "while loading.", entry.getValue().getClass().getName(), entry.getKey(), t);
                }
            }
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        nbt.putLong("typeHash", typeHash());
        if (node != null) {
            node.save(nbt);
        }
        for (Map.Entry<String, ManagedEnvironment> entry : environments.entrySet()) {
            try {
                CompoundTag environmentNbt = new CompoundTag();
                entry.getValue().save(environmentNbt);
                nbt.put(entry.getKey(), environmentNbt);
            } catch (Throwable t) {
                OpenComputers.log().warn("A block component of type '{}' (provided by driver '{}') threw an error " +
                        "while saving.", entry.getValue().getClass().getName(), entry.getKey(), t);
            }
        }
    }

    private long typeHash() {
        Hasher hasher = Hashing.sha256().newHasher();
        environments.values().stream().map(environment -> environment.getClass().getName()).sorted()
                .forEach(name -> hasher.putString(name, StandardCharsets.UTF_8));
        return hasher.hash().asLong();
    }
}
