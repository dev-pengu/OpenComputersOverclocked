package io.pengudev.opencomputers.api.network.builder;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Visibility;

/**
 * Builder for connector nodes. These nodes can interact with the energy
 * stored in the network, i.e. increase or reduce it.
 */
public interface ConnectorBuilder extends Builder<Connector> {

    /**
     * Makes the node a component.
     * <br>
     * Nodes that are components can be accessed from computers, methods
     * declared in them marked using the {@link io.pengudev.opencomputers.api.machine.Callback} annotation can
     * be invoked from computers that can see the component.
     *
     * @param name       the name of the component.
     * @param visibility the visibility of the component.
     * @return a builder for a node that is also a component.
     * @see io.pengudev.opencomputers.api.network.Component
     */
    ComponentConnectorBuilder withComponent(String name, Visibility visibility);

    /**
     * Makes the node a component.
     * <br>
     * Like {@link #withComponent(String, Visibility)}, but with a default
     * visibility set to the <em>reachability</em> of the node.
     *
     * @param name the name of the component.
     * @return a builder for a node that is also a component.
     * @see io.pengudev.opencomputers.api.network.Component
     */
    ComponentConnectorBuilder withComponent(String name);
}
