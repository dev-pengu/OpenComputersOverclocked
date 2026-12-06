package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.Component;

/**
 * Implemented by node hosts that track the components they can see, i.e. machines. Notified when a component's
 * {@link Component#visibility() visibility} changes while it is in a network, so it can be added to or removed
 * from the host's component list without a reconnect.
 */
public interface ComponentAwareHost {

    void addComponent(Component component);

    void removeComponent(Component component);
}
