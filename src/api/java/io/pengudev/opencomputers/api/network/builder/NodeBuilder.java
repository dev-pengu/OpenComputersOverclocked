package io.pengudev.opencomputers.api.network.builder;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;

/**
 * Builder for basic nodes. These nodes merely allow network access and
 * take on no special role.
 */
public interface NodeBuilder extends Builder<Node> {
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
   * @see Component
   */
  ComponentBuilder withComponent(String name, Visibility visibility);

  /**
   * Makes the node a component.
   * <br>
   * Like {@link #withComponent(String, Visibility)}, but with a default
   * visibility set to the <em>reachability</em> of the node.
   *
   * @param name the name of the component.
   * @return a builder for a node that is also a component.
   * @see Component
   */
  ComponentBuilder withComponent(String name);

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
  ConnectorBuilder withConnector(double bufferSize);

  /**
   * Makes the node a connector.
   * <br>
   * Like {@link #withConnector(double)}, but with a default buffer size
   * of zero.
   *
   * @return a builder for a node that is also a connector.
   * @see io.pengudev.opencomputers.api.network.Connector
   */
  ConnectorBuilder withConnector();
}