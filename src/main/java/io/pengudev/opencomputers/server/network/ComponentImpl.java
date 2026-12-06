package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;
import io.pengudev.opencomputers.server.machine.Callbacks;
import io.pengudev.opencomputers.server.machine.Callbacks.CallbackHandle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** A node that computers can see and call methods on. */
public class ComponentImpl extends NodeImpl implements Component {

    private static final String TAG_VISIBILITY = "visibility";

    private final String name;
    private Visibility visibility = Visibility.None;
    private volatile Map<String, CallbackHandle> callbacks;

    ComponentImpl(Environment host, Visibility reachability, String name, Visibility visibility) {
        super(host, reachability);
        this.name = name;
        setVisibility(visibility);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Visibility visibility() {
        return visibility;
    }

    @Override
    public void setVisibility(Visibility value) {
        if (value.ordinal() > reachability().ordinal()) {
            throw new IllegalArgumentException("Trying to set computer visibility to '" + value + "' on a '" + name +
                    "' node with reachability '" + reachability() +
                    "'. It will be limited to the node's reachability.");
        }
        if (network != null) {
            switch (visibility) {
                case Neighbors -> {
                    switch (value) {
                        case Network -> addTo(reachableNodes());
                        case None -> removeFrom(neighbors());
                        default -> {}
                    }
                }
                case Network -> {
                    switch (value) {
                        case Neighbors -> {
                            Set<Node> neighborSet = new HashSet<>();
                            neighbors().forEach(neighborSet::add);
                            for (Node node : reachableNodes()) {
                                if (!neighborSet.contains(node)) {
                                    removeFrom(node);
                                }
                            }
                        }
                        case None -> removeFrom(reachableNodes());
                        default -> {}
                    }
                }
                case None -> {
                    switch (value) {
                        case Neighbors -> addTo(neighbors());
                        case Network -> addTo(reachableNodes());
                        default -> {}
                    }
                }
            }
        }
        visibility = value;
    }

    @Override
    public boolean canBeSeenFrom(Node other) {
        return switch (visibility) {
            case None -> false;
            case Network -> canBeReachedFrom(other);
            case Neighbors -> isNeighborOf(other);
        };
    }

    private void addTo(Iterable<Node> nodes) {
        for (Node node : nodes) {
            if (node.host() instanceof ComponentAwareHost host) {
                host.addComponent(this);
            }
        }
    }

    private void removeFrom(Iterable<Node> nodes) {
        for (Node node : nodes) {
            removeFrom(node);
        }
    }

    private void removeFrom(Node node) {
        if (node.host() instanceof ComponentAwareHost host) {
            host.removeComponent(this);
        }
    }

    // ----------------------------------------------------------------------- //

    private Map<String, CallbackHandle> callbacks() {
        Map<String, CallbackHandle> result = callbacks;
        if (result == null) {
            result = Callbacks.of(host());
            callbacks = result;
        }
        return result;
    }

    @Override
    public Collection<String> methods() {
        return callbacks().keySet();
    }

    @Override
    public @Nullable Callback annotation(String method) {
        CallbackHandle callback = callbacks().get(method);
        return callback == null ? null : callback.annotation();
    }

    /** Invokes the method, converting its results with the driver registry's converters. */
    @Override
    public Object[] invoke(String method, Context context, Object... arguments) throws Exception {
        CallbackHandle callback = callbacks().get(method);
        Object target = callback == null ? null : Callbacks.targetFor(host(), callback);
        if (target == null) {
            throw new NoSuchMethodException(method);
        }
        return DriverRegistry.INSTANCE.convert(callback.apply(target, context, new ArgumentsImpl(arguments)));
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        if (nbt.contains(TAG_VISIBILITY, Tag.TAG_INT)) {
            int ordinal = nbt.getInt(TAG_VISIBILITY);
            Visibility[] values = Visibility.values();
            if (ordinal >= 0 && ordinal < values.length) {
                visibility = values[ordinal];
            }
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putInt(TAG_VISIBILITY, visibility.ordinal());
    }

    @Override
    public String toString() {
        return super.toString() + "@" + name;
    }
}
