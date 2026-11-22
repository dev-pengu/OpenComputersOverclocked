package io.pengudev.opencomputers.api.network.builder;

import io.pengudev.opencomputers.api.network.Component;

/**
 * Builder for component nodes. These node can be interacted with from
 * computers in the same network, that can <em>see</em> the component.
 */
public interface ComponentBuilder extends Builder<Component> {

    /**
     * Makes the node a connector.
     * <br>
     * A connector node can feed power into the network and extract power
     * from the network. This is used both for passive energy drain (such
     * as running screens and computers) and for active power consumption
     * (such as wireless message sending or robot actions).
     *
     * @param bufferSize the size of the local energy buffer.
     * @return a builder for a node that is also a connector.
     * @see io.pengudev.opencomputers.api.network.Connector
     */
    ComponentConnectorBuilder withConnector(double bufferSize);

    /**
     * Makes the node a connector.
     * <br>
     * Like {@link #withConnector(double)}, but with a default buffer size
     * of zero.
     *
     * @return a builder for a node that is also a connector.
     * @see io.pengudev.opencomputers.api.network.Connector
     */
    ComponentConnectorBuilder withConnector();
}
