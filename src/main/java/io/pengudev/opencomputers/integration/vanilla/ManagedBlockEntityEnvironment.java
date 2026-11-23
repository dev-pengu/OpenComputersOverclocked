package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

/** An environment for a block next to an adapter, as a component with the name. */
public abstract class ManagedBlockEntityEnvironment<T> extends ManagedEnvironment {

    protected final T target;

    protected ManagedBlockEntityEnvironment(T target, String name) {
        this.target = target;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent(name).create());
    }
}
